package com.ajaros.cinema.web.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/** Result of a successful seat block: the order, its hold deadline and seats. */
public record BookingResponse(
        UUID orderId,
        LocalDateTime expiresAt,
        long expiresInSeconds,
        BigDecimal total,
        List<HeldSeat> seats) {
}
