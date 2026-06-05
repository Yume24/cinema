package com.ajaros.cinema;

import com.ajaros.cinema.application.BookingService;
import com.ajaros.cinema.application.SeatTakenException;
import com.ajaros.cinema.domain.Hall;
import com.ajaros.cinema.domain.Movie;
import com.ajaros.cinema.domain.Order;
import com.ajaros.cinema.domain.SeatType;
import com.ajaros.cinema.domain.Showing;
import com.ajaros.cinema.repository.HallRepository;
import com.ajaros.cinema.repository.MovieRepository;
import com.ajaros.cinema.repository.ShowingRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Verifies the POC's headline invariant: a seat already held for a showing
 * cannot be blocked a second time — enforced by the unique (showing, seat)
 * database constraint and surfaced as {@link SeatTakenException}.
 */
@SpringBootTest
class BookingServiceTest {

    @Autowired
    BookingService booking;
    @Autowired
    HallRepository halls;
    @Autowired
    MovieRepository movies;
    @Autowired
    ShowingRepository showings;

    @Test
    void secondBlockOnSameSeatIsRejected() {
        Hall hall = new Hall("Test Hall");
        hall.addSeat("A", 1, SeatType.STANDARD);
        hall.addSeat("A", 2, SeatType.STANDARD);
        halls.save(hall);
        Movie movie = movies.save(new Movie("Test Movie", 100, "Test"));
        Showing showing = showings.save(
                new Showing(movie, hall, LocalDateTime.now().plusDays(1), "2D", new BigDecimal("20.00")));

        UUID seatA1 = hall.getSeats().get(0).getId();
        UUID seatA2 = hall.getSeats().get(1).getId();

        // First hold on A1 succeeds.
        Order first = booking.blockSeats(showing.getId(), List.of(seatA1));
        assertEquals(1, first.getReservations().size());

        // Second hold on the same seat is rejected at the DB level.
        assertThrows(SeatTakenException.class,
                () -> booking.blockSeats(showing.getId(), List.of(seatA1)));

        // A different seat is unaffected.
        Order other = booking.blockSeats(showing.getId(), List.of(seatA2));
        assertEquals(1, other.getReservations().size());
    }
}
