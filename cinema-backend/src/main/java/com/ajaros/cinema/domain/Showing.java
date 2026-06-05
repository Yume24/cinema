package com.ajaros.cinema.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/** Seans — a screening of a movie in a hall at a given time, with a base price. */
@Entity
@Getter
@Setter
@NoArgsConstructor
public class Showing {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(optional = false)
    private Movie movie;

    @ManyToOne(optional = false)
    private Hall hall;

    private LocalDateTime startTime;

    /** e.g. "2D dubbing", "3D napisy". */
    private String version;

    private BigDecimal basePrice;

    public Showing(Movie movie, Hall hall, LocalDateTime startTime, String version, BigDecimal basePrice) {
        this.movie = movie;
        this.hall = hall;
        this.startTime = startTime;
        this.version = version;
        this.basePrice = basePrice;
    }

    /** Price for a seat of the given type (VIP carries a surcharge). */
    public BigDecimal priceFor(SeatType type) {
        return type == SeatType.VIP
                ? basePrice.multiply(BigDecimal.valueOf(1.5))
                : basePrice;
    }
}
