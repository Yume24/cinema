package com.ajaros.cinema.web;

import com.ajaros.cinema.application.RepertoireService;
import com.ajaros.cinema.domain.Showing;
import com.ajaros.cinema.web.dto.SeatDto;
import com.ajaros.cinema.web.dto.SeatMapResponse;
import com.ajaros.cinema.web.dto.ShowingSummary;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/** Read endpoints for browsing showings (WF-1) and the seat map (WF-2). */
@RestController
@RequestMapping("/api/showings")
public class ShowingController {

    private final RepertoireService repertoire;

    public ShowingController(RepertoireService repertoire) {
        this.repertoire = repertoire;
    }

    @GetMapping
    public List<ShowingSummary> list(@RequestParam(required = false) String movie) {
        return repertoire.listShowings().stream()
                .filter(s -> movie == null || s.getMovie().getTitle().toLowerCase().contains(movie.toLowerCase()))
                .map(s -> new ShowingSummary(
                        s.getId(),
                        s.getMovie().getTitle(),
                        s.getMovie().getDurationMin(),
                        s.getMovie().getCategory(),
                        s.getHall().getName(),
                        s.getStartTime(),
                        s.getVersion(),
                        s.getBasePrice(),
                        repertoire.freeSeats(s)))
                .toList();
    }

    @GetMapping("/{id}/seats")
    public SeatMapResponse seats(@PathVariable UUID id) {
        Showing showing = repertoire.getShowing(id);
        List<SeatDto> seats = repertoire.seatMap(id).stream()
                .map(a -> new SeatDto(
                        a.seat().getId(),
                        a.seat().getRowLabel(),
                        a.seat().getNumber(),
                        a.seat().label(),
                        a.seat().getType(),
                        showing.priceFor(a.seat().getType()),
                        a.available()))
                .toList();
        return new SeatMapResponse(
                showing.getId(),
                showing.getMovie().getTitle(),
                showing.getHall().getName(),
                showing.getStartTime(),
                showing.getVersion(),
                seats);
    }
}
