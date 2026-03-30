package com.example.MovieSeatLockingTechniques.controller;

import com.example.MovieSeatLockingTechniques.service.SeatCancellationService;
import com.example.MovieSeatLockingTechniques.service.SeatReservationService;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/seats")
@RequiredArgsConstructor
public class SeatController {

    private final SeatReservationService service;

    private final SeatCancellationService seatCancellationService;

    @PostMapping("/{id}/book/optimistic")
    public ResponseEntity<String> bookOptimistic(@PathVariable Long id) {
        String result = service.bookSeatOptimistic(id);     // takes result as String from the service layer
        if (result.contains("failed") || result.contains("already booked")) {
            return ResponseEntity.status(409).body(result); // 409 Conflict
        }
        return ResponseEntity.ok(result);
    }

    @PostMapping("/{id}/book/pessimistic")
    public ResponseEntity<String> bookPessimistic(@PathVariable Long id) {
        String result = service.bookSeatPessimistic(id);        // no need to check "failed", because parallel requests are force to wait in pessimistic locking
        if (result.contains("already booked")) {                // it serializes access, preventing multiple transactions (requests are queued/blocked)
            return ResponseEntity.status(409).body(result);     // it shows error - 409 only if seat is already booked
        }
        return ResponseEntity.ok(result);
    }

    // We are not deleting the records (row).
    // We are only updating the status (to AVAILABLE).

    @PatchMapping("/{id}/cancel")       // soft deletion - can be done by user
    public ResponseEntity<String> cancelSeatBooking(@PathVariable Long id) {
        try {
            String message = seatCancellationService.cancelBookingOptimistic(id);

            if (message.contains("successfully")) {
                return ResponseEntity.ok(message); // 200 OK - validation successful
            } else {
                return ResponseEntity.badRequest().body(message); // 400 Bad Request - validation failed
            }

        } catch (EntityNotFoundException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(e.getMessage()); // 404 - no seatId found in database
        } catch (Exception e) {
            // Handles Pessimistic lock timeout or any other server error
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Kuch galat ho gaya!");
        }
    }
}
