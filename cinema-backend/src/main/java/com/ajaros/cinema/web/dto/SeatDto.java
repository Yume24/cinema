package com.ajaros.cinema.web.dto;

import com.ajaros.cinema.domain.SeatType;

import java.math.BigDecimal;
import java.util.UUID;

/** A seat on the interactive hall map (WF-2). */
public record SeatDto(
        UUID id,
        String rowLabel,
        int number,
        String label,
        SeatType type,
        BigDecimal price,
        boolean available) {
}
