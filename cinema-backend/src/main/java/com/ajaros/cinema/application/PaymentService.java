package com.ajaros.cinema.application;

import com.ajaros.cinema.domain.Order;
import com.ajaros.cinema.domain.OrderStatus;
import com.ajaros.cinema.domain.ReservationStatus;
import com.ajaros.cinema.domain.SeatReservation;
import com.ajaros.cinema.domain.Ticket;
import com.ajaros.cinema.repository.OrderRepository;
import com.ajaros.cinema.repository.TicketRepository;
import com.ajaros.cinema.web.dto.TicketDto;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Mocked payment + ticket issuing (spec WF-4/WF-5). The external payment
 * operator is faked: the charge always succeeds. On success the order becomes
 * PAID, its holds are CONFIRMED, and one QR ticket is minted per seat.
 */
@Service
public class PaymentService {

    private final OrderRepository orderRepo;
    private final TicketRepository ticketRepo;

    public PaymentService(OrderRepository orderRepo, TicketRepository ticketRepo) {
        this.orderRepo = orderRepo;
        this.ticketRepo = ticketRepo;
    }

    @Transactional
    public List<TicketDto> pay(UUID orderId, String customerName, String customerEmail, String method) {
        Order order = orderRepo.findById(orderId)
                .orElseThrow(() -> new NotFoundException("Order not found: " + orderId));

        if (order.getStatus() == OrderStatus.PAID) {
            // already paid — idempotent
            return ticketRepo.findByReservationOrderId(orderId).stream()
                    .map(t -> new TicketDto(t.getReservation().getSeat().label(), t.getQrCode()))
                    .toList();
        }
        if (order.getStatus() != OrderStatus.AWAITING_PAYMENT || order.getReservations().isEmpty()) {
            throw new ReservationExpiredException("This order can no longer be paid; the seat hold has expired");
        }

        LocalDateTime now = LocalDateTime.now();
        boolean anyExpired = order.getReservations().stream()
                .anyMatch(r -> r.getStatus() == ReservationStatus.BLOCKED
                        && r.getExpiresAt() != null && r.getExpiresAt().isBefore(now));
        if (anyExpired) {
            throw new ReservationExpiredException("The seat hold expired before payment");
        }

        // --- mocked external charge: always OK ---
        order.setCustomerName(customerName);
        order.setCustomerEmail(customerEmail);
        order.setStatus(OrderStatus.PAID);

        List<Ticket> tickets = new ArrayList<>();
        for (SeatReservation reservation : order.getReservations()) {
            reservation.setStatus(ReservationStatus.CONFIRMED);
            reservation.setExpiresAt(null); // confirmed holds never expire
            tickets.add(new Ticket(reservation, UUID.randomUUID().toString()));
        }
        ticketRepo.saveAll(tickets);
        orderRepo.save(order);

        // Map inside the transaction so seat labels are loaded eagerly.
        return tickets.stream()
                .map(t -> new TicketDto(t.getReservation().getSeat().label(), t.getQrCode()))
                .toList();
    }
}
