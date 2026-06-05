package com.ajaros.cinema.application;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Periodically releases expired seat holds (spec alt-flow 4a, timer expiry). */
@Component
public class ReservationSweeper {

    private final BookingService bookingService;

    public ReservationSweeper(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @Scheduled(fixedDelayString = "${cinema.reservation.sweep-millis:15000}")
    public void sweep() {
        bookingService.releaseExpired();
    }
}
