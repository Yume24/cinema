package com.ajaros.cinema.config;

import com.ajaros.cinema.domain.Hall;
import com.ajaros.cinema.domain.Movie;
import com.ajaros.cinema.domain.SeatType;
import com.ajaros.cinema.domain.Showing;
import com.ajaros.cinema.repository.HallRepository;
import com.ajaros.cinema.repository.MovieRepository;
import com.ajaros.cinema.repository.ShowingRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Set;

/** Seeds demo halls, movies and showings so the POC has something to book. */
@Component
public class DataSeeder implements CommandLineRunner {

    private final HallRepository hallRepo;
    private final MovieRepository movieRepo;
    private final ShowingRepository showingRepo;

    public DataSeeder(HallRepository hallRepo, MovieRepository movieRepo, ShowingRepository showingRepo) {
        this.hallRepo = hallRepo;
        this.movieRepo = movieRepo;
        this.showingRepo = showingRepo;
    }

    @Override
    public void run(String... args) {
        if (showingRepo.count() > 0) {
            return;
        }

        Hall main = buildHall("Sala 1 — Główna", 7, 12, Set.of("F", "G"));
        Hall cosy = buildHall("Sala 2 — Kameralna", 5, 8, Set.of("A"));
        hallRepo.save(main);
        hallRepo.save(cosy);

        Movie dune = movieRepo.save(new Movie("Diuna: Część druga", 166, "Sci-Fi"));
        Movie oppenheimer = movieRepo.save(new Movie("Oppenheimer", 180, "Dramat"));
        Movie inside = movieRepo.save(new Movie("W głowie się nie mieści 2", 96, "Animacja"));

        LocalDate today = LocalDate.now();
        showingRepo.save(new Showing(dune, main, at(today, 18, 0), "2D · napisy", money("28.00")));
        showingRepo.save(new Showing(dune, cosy, at(today, 21, 0), "2D · dubbing", money("26.00")));
        showingRepo.save(new Showing(oppenheimer, main, at(today, 20, 30), "2D · napisy", money("30.00")));
        showingRepo.save(new Showing(inside, cosy, at(today, 16, 0), "2D · dubbing", money("24.00")));
        showingRepo.save(new Showing(inside, main, at(today.plusDays(1), 12, 30), "3D · dubbing", money("32.00")));
    }

    /** Builds a hall grid; {@code vipRows} get VIP seats, seats A1/A2 are accessible. */
    private Hall buildHall(String name, int rowCount, int seatsPerRow, Set<String> vipRows) {
        Hall hall = new Hall(name);
        for (int r = 0; r < rowCount; r++) {
            String rowLabel = String.valueOf((char) ('A' + r));
            for (int n = 1; n <= seatsPerRow; n++) {
                SeatType type;
                if (rowLabel.equals("A") && n <= 2) {
                    type = SeatType.ACCESSIBLE;
                } else if (vipRows.contains(rowLabel)) {
                    type = SeatType.VIP;
                } else {
                    type = SeatType.STANDARD;
                }
                hall.addSeat(rowLabel, n, type);
            }
        }
        return hall;
    }

    private LocalDateTime at(LocalDate date, int hour, int minute) {
        return LocalDateTime.of(date, LocalTime.of(hour, minute));
    }

    private BigDecimal money(String value) {
        return new BigDecimal(value);
    }
}
