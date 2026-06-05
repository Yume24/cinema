package com.ajaros.cinema.repository;

import com.ajaros.cinema.domain.Ticket;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface TicketRepository extends JpaRepository<Ticket, UUID> {

    List<Ticket> findByReservationOrderId(UUID orderId);
}
