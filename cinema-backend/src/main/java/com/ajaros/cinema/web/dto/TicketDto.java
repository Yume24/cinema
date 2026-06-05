package com.ajaros.cinema.web.dto;

/** An issued ticket: the seat it admits and its QR payload (WF-5). */
public record TicketDto(String seatLabel, String qrCode) {
}
