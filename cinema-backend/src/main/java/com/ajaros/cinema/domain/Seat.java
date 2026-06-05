package com.ajaros.cinema.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

/** Miejsce — a single seat in a hall, identified by row label + number. */
@Entity
@Getter
@Setter
@NoArgsConstructor
public class Seat {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(optional = false)
    private Hall hall;

    private String rowLabel;
    private int number;

    @Enumerated(EnumType.STRING)
    private SeatType type;

    public Seat(Hall hall, String rowLabel, int number, SeatType type) {
        this.hall = hall;
        this.rowLabel = rowLabel;
        this.number = number;
        this.type = type;
    }

    /** Human-readable label, e.g. "B7". */
    public String label() {
        return rowLabel + number;
    }
}
