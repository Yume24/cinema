package com.ajaros.cinema.application;

import com.ajaros.cinema.domain.Order;
import com.ajaros.cinema.domain.OrderStatus;
import com.ajaros.cinema.domain.ReservationStatus;
import com.ajaros.cinema.domain.Seat;
import com.ajaros.cinema.domain.SeatReservation;
import com.ajaros.cinema.domain.Showing;
import com.ajaros.cinema.repository.OrderRepository;
import com.ajaros.cinema.repository.SeatRepository;
import com.ajaros.cinema.repository.SeatReservationRepository;
import com.ajaros.cinema.repository.ShowingRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Owns the temporary seat-hold logic — the heart of the POC.
 *
 * <p>No-double-booking is enforced at the database level by the unique
 * {@code (showing_id, seat_id)} constraint on {@link SeatReservation}: two
 * concurrent {@link #blockSeats} calls for the same seat cannot both commit;
 * the loser's flush fails and is translated into a {@link SeatTakenException}
 * (HTTP 409). Expired holds are deleted so a seat becomes bookable again.
 */
@Service
public class BookingService {

    private final ShowingRepository showingRepo;
    private final SeatRepository seatRepo;
    private final SeatReservationRepository reservationRepo;
    private final OrderRepository orderRepo;
    private final int holdSeconds;

    public BookingService(ShowingRepository showingRepo,
                          SeatRepository seatRepo,
                          SeatReservationRepository reservationRepo,
                          OrderRepository orderRepo,
                          @Value("${cinema.reservation.hold-seconds:120}") int holdSeconds) {
        this.showingRepo = showingRepo;
        this.seatRepo = seatRepo;
        this.reservationRepo = reservationRepo;
        this.orderRepo = orderRepo;
        this.holdSeconds = holdSeconds;
    }

    /**
     * Temporarily blocks the given seats for a new order.
     *
     * @return the created order (status AWAITING_PAYMENT) with its held reservations
     * @throws SeatTakenException if any seat is already held or sold
     */
    @Transactional
    public Order blockSeats(UUID showingId, List<UUID> seatIds) {
        if (seatIds == null || seatIds.isEmpty()) {
            throw new IllegalArgumentException("No seats selected");
        }
        Showing showing = showingRepo.findById(showingId)
                .orElseThrow(() -> new NotFoundException("Showing not found: " + showingId));

        // Lazy release: free any holds on this showing that have already expired,
        // so their seats can be re-booked even before the scheduled sweep runs.
        releaseExpired();

        LocalDateTime expiresAt = LocalDateTime.now().plusSeconds(holdSeconds);
        Order order = new Order();
        order.setStatus(OrderStatus.AWAITING_PAYMENT);
        BigDecimal total = BigDecimal.ZERO;

        for (UUID seatId : new HashSet<>(seatIds)) {
            Seat seat = seatRepo.findById(seatId)
                    .orElseThrow(() -> new NotFoundException("Seat not found: " + seatId));
            order.getReservations().add(new SeatReservation(showing, seat, order, expiresAt));
            total = total.add(showing.priceFor(seat.getType()));
        }
        order.setTotal(total);

        try {
            // Flush now so the unique constraint is checked inside this call.
            orderRepo.saveAndFlush(order);
        } catch (DataIntegrityViolationException e) {
            throw new SeatTakenException("One or more selected seats are no longer available");
        }
        return order;
    }

    /** Seat ids currently occupied (sold or held by a live, non-expired block). */
    @Transactional(readOnly = true)
    public Set<UUID> occupiedSeatIds(UUID showingId) {
        LocalDateTime now = LocalDateTime.now();
        return reservationRepo.findByShowingId(showingId).stream()
                .filter(r -> r.getStatus() == ReservationStatus.CONFIRMED
                        || (r.getExpiresAt() != null && r.getExpiresAt().isAfter(now)))
                .map(r -> r.getSeat().getId())
                .collect(Collectors.toSet());
    }

    /**
     * Releases every expired temporary hold (deletes the reservation rows and
     * cancels the orphaned order). Runs lazily before each booking and on a timer.
     */
    @Transactional
    public int releaseExpired() {
        List<SeatReservation> expired = reservationRepo
                .findByStatusAndExpiresAtBefore(ReservationStatus.BLOCKED, LocalDateTime.now());
        Set<Order> touched = new HashSet<>();
        for (SeatReservation r : expired) {
            Order order = r.getOrder();
            order.getReservations().remove(r); // orphanRemoval deletes the row on flush
            touched.add(order);
        }
        for (Order order : touched) {
            if (order.getReservations().isEmpty() && order.getStatus() == OrderStatus.AWAITING_PAYMENT) {
                order.setStatus(OrderStatus.CANCELLED);
            }
        }
        orderRepo.saveAll(touched);
        // Flush the orphan-removal DELETEs now: when releaseExpired runs lazily
        // inside blockSeats, the freed seat is about to be re-inserted in the same
        // transaction. Without this flush Hibernate would order that INSERT before
        // the DELETE and trip the unique (showing, seat) constraint — a spurious 409.
        orderRepo.flush();
        return expired.size();
    }
}
