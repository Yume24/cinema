package com.ajaros.cinema.domain;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Sala — a cinema auditorium that owns its seats. */
@Entity
@Getter
@Setter
@NoArgsConstructor
public class Hall {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    private String name;

    @OneToMany(mappedBy = "hall", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("rowLabel, number")
    private List<Seat> seats = new ArrayList<>();

    public Hall(String name) {
        this.name = name;
    }

    public Seat addSeat(String rowLabel, int number, SeatType type) {
        Seat seat = new Seat(this, rowLabel, number, type);
        seats.add(seat);
        return seat;
    }
}
