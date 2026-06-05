package com.ajaros.cinema.web.dto;

import java.util.List;
import java.util.UUID;

/** Result of a successful payment: the order status and issued tickets. */
public record PaymentResponse(UUID orderId, String status, List<TicketDto> tickets) {
}
