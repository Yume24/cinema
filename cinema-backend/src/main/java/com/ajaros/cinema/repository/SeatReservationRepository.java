package com.ajaros.cinema.repository;

import com.ajaros.cinema.domain.ReservationStatus;
import com.ajaros.cinema.domain.SeatReservation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public interface SeatReservationRepository extends JpaRepository<SeatReservation, UUID> {

    List<SeatReservation> findByShowingId(UUID showingId);

    /** Expired temporary holds, used by the lazy/scheduled release sweep. */
    List<SeatReservation> findByStatusAndExpiresAtBefore(ReservationStatus status, LocalDateTime cutoff);
}
