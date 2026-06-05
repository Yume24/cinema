package com.ajaros.cinema.domain;

/**
 * Seat reservation lifecycle — mirrors spec enum StatusRezerwacji.
 * A released reservation row is deleted rather than kept, so the unique
 * (showing, seat) constraint only ever guards live holds.
 */
public enum ReservationStatus {
    BLOCKED,
    CONFIRMED
}
