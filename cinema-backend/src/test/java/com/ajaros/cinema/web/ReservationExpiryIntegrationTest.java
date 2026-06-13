package com.ajaros.cinema.web;

import com.ajaros.cinema.domain.Hall;
import com.ajaros.cinema.domain.Movie;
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
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Proves the configurable-hold-timer behaviour (WF-3 / alt-flow 4a) over HTTP.
 *
 * <p>The hold duration is forced to {@code -1s} so every block is born already
 * expired. That lets us assert, without sleeping, that (a) an expired hold can
 * no longer be paid (409) and (b) its seat is released and becomes bookable again.
 */
@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "cinema.reservation.hold-seconds=-1",
        // disable the background sweeper so the lazy release path is what we exercise
        "cinema.reservation.sweep-millis=3600000"
})
class ReservationExpiryIntegrationTest {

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

    @BeforeEach
    void seedShowing() {
        Hall hall = new Hall("Expiry Hall");
        hall.addSeat("A", 1, SeatType.STANDARD);
        halls.save(hall);
        Movie movie = movies.save(new Movie("Expiry Movie", 90, "Test"));
        Showing showing = showings.save(
                new Showing(movie, hall, LocalDateTime.now().plusDays(1), "2D", new BigDecimal("20.00")));
        showingId = showing.getId();
        seatA1 = hall.getSeats().get(0).getId();
    }

    @Test
    void expiredHoldCannotBePaidAndFreesTheSeat() throws Exception {
        // Block the seat — succeeds, but the hold is already in the past.
        MvcResult booked = mvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of(
                                "showingId", showingId,
                                "seatIds", List.of(seatA1)))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.expiresInSeconds").value(0))
                .andReturn();
        String orderId = json.readTree(booked.getResponse().getContentAsString()).get("orderId").asText();

        // Paying an expired hold is rejected with 409.
        mvc.perform(post("/api/orders/{id}/pay", orderId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of(
                                "customerName", "Jan Kowalski",
                                "customerEmail", "jan@example.com",
                                "method", "BLIK"))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));

        // The seat shows free again on the map (expired holds don't occupy a seat)...
        mvc.perform(get("/api/showings/{id}/seats", showingId))
                .andExpect(jsonPath("$.seats[?(@.id == '" + seatA1 + "')].available").value(true));

        // ...and another customer can block it (the expired hold is released on demand).
        mvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of(
                                "showingId", showingId,
                                "seatIds", List.of(seatA1)))))
                .andExpect(status().isCreated());
    }
}
