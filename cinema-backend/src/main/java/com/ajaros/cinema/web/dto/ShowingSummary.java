package com.ajaros.cinema.web.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/** A showing as listed on the repertoire screen (WF-1). */
public record ShowingSummary(
        UUID id,
        String movieTitle,
        int durationMin,
        String category,
        String hallName,
        LocalDateTime startTime,
        String version,
        BigDecimal basePrice,
        int freeSeats) {
}
