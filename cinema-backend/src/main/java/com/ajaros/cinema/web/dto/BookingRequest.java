package com.ajaros.cinema.web.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;
import java.util.UUID;

/** Request to temporarily block the chosen seats (WF-3). */
public record BookingRequest(
        @NotNull UUID showingId,
        @NotEmpty List<UUID> seatIds) {
}
