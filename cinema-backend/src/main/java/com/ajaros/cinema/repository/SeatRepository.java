package com.ajaros.cinema.repository;

import com.ajaros.cinema.domain.Seat;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface SeatRepository extends JpaRepository<Seat, UUID> {

    List<Seat> findByHallIdOrderByRowLabelAscNumberAsc(UUID hallId);

    long countByHallId(UUID hallId);
}
