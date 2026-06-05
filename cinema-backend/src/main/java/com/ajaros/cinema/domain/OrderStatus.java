package com.ajaros.cinema.domain;

/** Order lifecycle — mirrors spec enum StatusZamowienia. */
public enum OrderStatus {
    CREATED,
    AWAITING_PAYMENT,
    PAID,
    CANCELLED
}
