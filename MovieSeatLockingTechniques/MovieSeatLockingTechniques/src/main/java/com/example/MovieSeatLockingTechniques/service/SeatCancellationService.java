package com.example.MovieSeatLockingTechniques.service;

import com.example.MovieSeatLockingTechniques.entity.Seat;
import com.example.MovieSeatLockingTechniques.repository.SeatRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.Data;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Data
public class SeatCancellationService {

    private final SeatRepository seatRepository;

    @Transactional
    public String cancelBookingOptimistic(Long seatId) {
        try {
        // 1. Fetch seat (Optimistic locking will be applied with version check)
        Seat seat = seatRepository.findById(seatId)
                .orElseThrow(() -> new EntityNotFoundException("Seat nahi mili"));

        // 2. Check seat status
        if (seat.getStatus() == Seat.SeatStatus.AVAILABLE) {
            return "Seat is already available!";
        }

        // 3. Update Status
        seat.setStatus(Seat.SeatStatus.AVAILABLE);      // else if seat was BOOKED, then change its status

        // 4. Save and Flush
        seatRepository.saveAndFlush(seat);              // save to database
        return "Booking cancelled successfully!";

        } catch (ObjectOptimisticLockingFailureException e) {
            // A version mismatch occurred, meaning another process updated this row between our 'read' and 'write' operations.
            // We will Fetch the most recent (fresh) data directly from the database to see the current state.

            Seat freshSeat = seatRepository.findById(seatId)
                    .orElseThrow(() -> new EntityNotFoundException("Seat was deleted from the system."));;

            if (freshSeat.getStatus() == Seat.SeatStatus.AVAILABLE) {
                // If someone else already canceled our seat (like duplicate requests by us or by admin/customer support)
                return "Booking was already cancelled by another process. Success!";
            } else {
                // If the version changed because of a different update (e.g., seat metadata change like seatId),
                // but the seat is still BOOKED, we must inform the user to retry.
                return "Cancellation failed due to concurrent update. Please try again.";
            }
        }
    }

    @Transactional
    public void deleteSeatPermanently(Long seatId) {        // to be done by ADMIN only
        if (!seatRepository.existsById(seatId)) {
            throw new EntityNotFoundException("Seat Not Found");
        }
        seatRepository.deleteById(seatId);
    }
}

