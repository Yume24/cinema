package com.ajaros.cinema.repository;

import com.ajaros.cinema.domain.Showing;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ShowingRepository extends JpaRepository<Showing, UUID> {

    List<Showing> findAllByOrderByStartTimeAsc();
}
