package com.ajaros.cinema.repository;

import com.ajaros.cinema.domain.Hall;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface HallRepository extends JpaRepository<Hall, UUID> {
}
