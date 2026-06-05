package com.ajaros.cinema.web.dto;

import java.math.BigDecimal;
import java.util.UUID;

/** A seat currently held by an order, with its price. */
public record HeldSeat(UUID seatId, String label, BigDecimal price) {
}
