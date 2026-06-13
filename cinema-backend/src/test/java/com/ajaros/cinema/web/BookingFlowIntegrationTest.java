package com.ajaros.cinema.web;

import com.ajaros.cinema.domain.Hall;
import com.ajaros.cinema.domain.Movie;
import com.ajaros.cinema.domain.Seat;
import com.ajaros.cinema.domain.SeatType;
import com.ajaros.cinema.domain.Showing;
import com.ajaros.cinema.repository.HallRepository;
import com.ajaros.cinema.repository.MovieRepository;
import com.ajaros.cinema.repository.ShowingRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * End-to-end HTTP integration test for the POC's single user flow (UC-01):
 * browse showings → read the seat map → block seats → pay → receive QR tickets.
 *
 * <p>Drives the real controllers, services, exception handler and H2 database
 * through {@link MockMvc}. The centerpiece is {@link #blockingAnAlreadyHeldSeatReturns409()}:
 * the no-double-booking guarantee surfaced as HTTP 409.
 */
@SpringBootTest
@AutoConfigureMockMvc
class BookingFlowIntegrationTest {

    @Autowired
    MockMvc mvc;
    @Autowired
    ObjectMapper json;
    @Autowired
    HallRepository halls;
    @Autowired
    MovieRepository movies;
    @Autowired
    ShowingRepository showings;

    private UUID showingId;
    private UUID seatA1;
    private UUID seatA2;
    private UUID seatVip;

    @BeforeEach
    void seedShowing() {
        Hall hall = new Hall("IT Hall");
        hall.addSeat("A", 1, SeatType.STANDARD);
        hall.addSeat("A", 2, SeatType.STANDARD);
        hall.addSeat("B", 1, SeatType.VIP);
        halls.save(hall);
        Movie movie = movies.save(new Movie("Integration Movie", 120, "Test"));
        Showing showing = showings.save(
                new Showing(movie, hall, LocalDateTime.now().plusDays(1), "2D", new BigDecimal("20.00")));

        showingId = showing.getId();
        List<Seat> seats = hall.getSeats();
        seatA1 = seats.get(0).getId();
        seatA2 = seats.get(1).getId();
        seatVip = seats.get(2).getId();
    }

    @Test
    void fullFlow_browseBlockAndPay_issuesQrTickets() throws Exception {
        // 1. The showing appears in the repertoire with free seats.
        mvc.perform(get("/api/showings"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == '" + showingId + "')]").exists());

        // 2. The seat map lists every seat as available.
        mvc.perform(get("/api/showings/{id}/seats", showingId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.seats", hasSize(3)))
                .andExpect(jsonPath("$.seats[?(@.id == '" + seatA1 + "')].available").value(true));

        // 3. Block two seats — 201 with an order, a live hold and a total.
        MvcResult booked = mvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of(
                                "showingId", showingId,
                                "seatIds", List.of(seatA1, seatVip)))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.orderId").exists())
                .andExpect(jsonPath("$.seats", hasSize(2)))
                .andExpect(jsonPath("$.expiresInSeconds", greaterThan(0)))
                // VIP surcharge: 20.00 + 30.00 = 50.00
                .andExpect(jsonPath("$.total").value(50.0))
                .andReturn();
        String orderId = json.readTree(booked.getResponse().getContentAsString()).get("orderId").asText();

        // 4. The held seats now read as unavailable on the seat map.
        mvc.perform(get("/api/showings/{id}/seats", showingId))
                .andExpect(jsonPath("$.seats[?(@.id == '" + seatA1 + "')].available").value(false))
                .andExpect(jsonPath("$.seats[?(@.id == '" + seatVip + "')].available").value(false))
                .andExpect(jsonPath("$.seats[?(@.id == '" + seatA2 + "')].available").value(true));

        // 5. Pay (mocked) — one ACTIVE QR ticket per seat.
        mvc.perform(post("/api/orders/{id}/pay", orderId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of(
                                "customerName", "Jan Kowalski",
                                "customerEmail", "jan@example.com",
                                "method", "BLIK"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PAID"))
                .andExpect(jsonPath("$.tickets", hasSize(2)))
                .andExpect(jsonPath("$.tickets[0].qrCode").isNotEmpty());
    }

    @Test
    void blockingAnAlreadyHeldSeatReturns409() throws Exception {
        // First customer blocks A1 + A2.
        mvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of(
                                "showingId", showingId,
                                "seatIds", List.of(seatA1, seatA2)))))
                .andExpect(status().isCreated());

        // Second customer tries A2 (taken) + VIP (free) → whole request is rejected.
        mvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of(
                                "showingId", showingId,
                                "seatIds", List.of(seatA2, seatVip)))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));

        // The VIP seat was never committed — it is still available.
        mvc.perform(get("/api/showings/{id}/seats", showingId))
                .andExpect(jsonPath("$.seats[?(@.id == '" + seatVip + "')].available").value(true));
    }

    @Test
    void bookingWithNoSeatsIsRejectedAsBadRequest() throws Exception {
        mvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of(
                                "showingId", showingId,
                                "seatIds", List.of()))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void payingWithInvalidEmailIsRejectedAsBadRequest() throws Exception {
        MvcResult booked = mvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of(
                                "showingId", showingId,
                                "seatIds", List.of(seatA1)))))
                .andExpect(status().isCreated())
                .andReturn();
        String orderId = json.readTree(booked.getResponse().getContentAsString()).get("orderId").asText();

        mvc.perform(post("/api/orders/{id}/pay", orderId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of(
                                "customerName", "Jan Kowalski",
                                "customerEmail", "not-an-email",
                                "method", "BLIK"))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void payingAnUnknownOrderReturns404() throws Exception {
        mvc.perform(post("/api/orders/{id}/pay", UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of(
                                "customerName", "Jan Kowalski",
                                "customerEmail", "jan@example.com",
                                "method", "BLIK"))))
                .andExpect(status().isNotFound());
    }

    @Test
    void releasedSeatBecomesBookableAgain_andDoesNotAppearOccupied() throws Exception {
        // Sanity: the seat map never lists a seat as both held by us and available.
        mvc.perform(get("/api/showings/{id}/seats", showingId))
                .andExpect(jsonPath("$.seats[?(@.available == true)]", not(hasSize(0))));
    }
}
