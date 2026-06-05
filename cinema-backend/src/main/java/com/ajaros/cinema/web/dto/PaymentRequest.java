package com.ajaros.cinema.web.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

/** Guest checkout details + chosen (cosmetic) payment method (WF-4). */
public record PaymentRequest(
        @NotBlank String customerName,
        @NotBlank @Email String customerEmail,
        String method) {
}
