package com.ajaros.cinema.application;

/**
 * One or more requested seats are already held or sold — surfaced as HTTP 409.
 * Maps to spec alternative flow 3a ("Miejsce zajęte → wybór innego").
 */
public class SeatTakenException extends RuntimeException {
    public SeatTakenException(String message) {
        super(message);
    }
}
