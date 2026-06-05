package com.ajaros.cinema.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

/** Film — title, runtime and category. */
@Entity
@Getter
@Setter
@NoArgsConstructor
public class Movie {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    private String title;
    private int durationMin;
    private String category;

    public Movie(String title, int durationMin, String category) {
        this.title = title;
        this.durationMin = durationMin;
        this.category = category;
    }
}
