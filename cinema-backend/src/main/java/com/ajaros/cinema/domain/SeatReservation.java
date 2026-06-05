package com.ajaros.cinema.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * RezerwacjaMiejsca — links a seat to a showing for one order.
 *
 * <p>The {@code UNIQUE(showing_id, seat_id)} constraint is the heart of the
 * no-double-booking guarantee: two concurrent holds on the same seat cannot
 * both commit. Released holds are deleted (not kept), so the constraint only
 * ever protects live BLOCKED/CONFIRMED rows.
 */
@Entity
@Table(uniqueConstraints = @UniqueConstraint(
        name = "uq_reservation_showing_seat",
        columnNames = {"showing_id", "seat_id"}))
@Getter
@Setter
@NoArgsConstructor
public class SeatReservation {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(optional = false)
    private Showing showing;

    @ManyToOne(optional = false)
    private Seat seat;

    @ManyToOne(optional = false)
    private Order order;

    @Enumerated(EnumType.STRING)
    private ReservationStatus status = ReservationStatus.BLOCKED;

    /** When a BLOCKED hold expires and the seat becomes free again. */
    private LocalDateTime expiresAt;

    public SeatReservation(Showing showing, Seat seat, Order order, LocalDateTime expiresAt) {
        this.showing = showing;
        this.seat = seat;
        this.order = order;
        this.expiresAt = expiresAt;
    }
}
