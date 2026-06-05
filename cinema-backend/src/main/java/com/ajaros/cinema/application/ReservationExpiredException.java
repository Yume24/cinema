package com.ajaros.cinema.application;

/**
 * The temporary seat hold expired before payment — surfaced as HTTP 409.
 * Maps to spec alternative flow 4a ("Timeout blokady → miejsca zwolnione").
 */
public class ReservationExpiredException extends RuntimeException {
    public ReservationExpiredException(String message) {
        super(message);
    }
}
