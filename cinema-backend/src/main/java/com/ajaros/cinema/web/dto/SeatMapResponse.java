package com.ajaros.cinema.web.dto;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/** The hall layout plus per-seat availability for one showing. */
public record SeatMapResponse(
        UUID showingId,
        String movieTitle,
        String hallName,
        LocalDateTime startTime,
        String version,
        List<SeatDto> seats) {
}
