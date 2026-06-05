package com.ajaros.cinema.application;

import com.ajaros.cinema.domain.Seat;
import com.ajaros.cinema.domain.Showing;
import com.ajaros.cinema.repository.SeatRepository;
import com.ajaros.cinema.repository.ShowingRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Read side of the flow: browse showings (WF-1) and the seat map (WF-2). */
@Service
public class RepertoireService {

    private final ShowingRepository showingRepo;
    private final SeatRepository seatRepo;
    private final BookingService bookingService;

    public RepertoireService(ShowingRepository showingRepo,
                             SeatRepository seatRepo,
                             BookingService bookingService) {
        this.showingRepo = showingRepo;
        this.seatRepo = seatRepo;
        this.bookingService = bookingService;
    }

    @Transactional(readOnly = true)
    public List<Showing> listShowings() {
        return showingRepo.findAllByOrderByStartTimeAsc();
    }

    @Transactional(readOnly = true)
    public Showing getShowing(UUID showingId) {
        return showingRepo.findById(showingId)
                .orElseThrow(() -> new NotFoundException("Showing not found: " + showingId));
    }

    /** Number of currently bookable seats for a showing. */
    @Transactional(readOnly = true)
    public int freeSeats(Showing showing) {
        long total = seatRepo.countByHallId(showing.getHall().getId());
        return (int) (total - bookingService.occupiedSeatIds(showing.getId()).size());
    }

    /** A seat plus whether it is currently bookable, for the interactive map. */
    public record SeatAvailability(Seat seat, boolean available) {
    }

    @Transactional(readOnly = true)
    public List<SeatAvailability> seatMap(UUID showingId) {
        Showing showing = getShowing(showingId);
        Set<UUID> occupied = bookingService.occupiedSeatIds(showingId);
        return seatRepo.findByHallIdOrderByRowLabelAscNumberAsc(showing.getHall().getId()).stream()
                .map(seat -> new SeatAvailability(seat, !occupied.contains(seat.getId())))
                .toList();
    }
}
