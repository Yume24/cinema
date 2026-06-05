package com.ajaros.cinema.web;

import com.ajaros.cinema.application.BookingService;
import com.ajaros.cinema.domain.Order;
import com.ajaros.cinema.domain.SeatReservation;
import com.ajaros.cinema.web.dto.BookingRequest;
import com.ajaros.cinema.web.dto.BookingResponse;
import com.ajaros.cinema.web.dto.HeldSeat;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

/** Temporary seat blocking (WF-3) — the core of the POC. */
@RestController
@RequestMapping("/api/bookings")
public class BookingController {

    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @PostMapping
    public ResponseEntity<BookingResponse> block(@Valid @RequestBody BookingRequest request) {
        Order order = bookingService.blockSeats(request.showingId(), request.seatIds());

        LocalDateTime expiresAt = order.getReservations().stream()
                .map(SeatReservation::getExpiresAt)
                .findFirst()
                .orElse(null);
        long expiresInSeconds = expiresAt == null
                ? 0
                : Math.max(0, Duration.between(LocalDateTime.now(), expiresAt).getSeconds());
        List<HeldSeat> seats = order.getReservations().stream()
                .map(r -> new HeldSeat(
                        r.getSeat().getId(),
                        r.getSeat().label(),
                        r.getShowing().priceFor(r.getSeat().getType())))
                .toList();

        BookingResponse body = new BookingResponse(
                order.getId(), expiresAt, expiresInSeconds, order.getTotal(), seats);
        return ResponseEntity.status(HttpStatus.CREATED).body(body);
    }
}
