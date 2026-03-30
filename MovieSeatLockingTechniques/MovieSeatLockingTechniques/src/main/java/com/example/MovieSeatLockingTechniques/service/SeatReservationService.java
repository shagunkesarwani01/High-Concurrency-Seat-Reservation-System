package com.example.MovieSeatLockingTechniques.service;

import com.example.MovieSeatLockingTechniques.entity.Seat;
import com.example.MovieSeatLockingTechniques.repository.SeatRepository;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@Data
public class SeatReservationService {

    private final SeatRepository seatRepository;

    @Transactional          // preserves ATOMICITY (ACID properties) or roll back (in case of failure)
    public String bookSeatOptimistic(Long seatId) {
        try {
            Seat seat = seatRepository.findById(seatId)     // fetches seat data
                    .orElseThrow(() -> new IllegalArgumentException("Seat not found"));

            if (seat.getStatus() == Seat.SeatStatus.BOOKED) {       // checks if seat is already booked
                return "Seat is already booked.";                   // if booked, return (method exit)
            }
            seat.setStatus(Seat.SeatStatus.BOOKED);                 // else set status to "BOOKED"

            seatRepository.saveAndFlush(seat); // Hibernate checks the version here (whether version is same as the start of the method call)
            return "Seat booked successfully (Optimistic).";

        } catch (ObjectOptimisticLockingFailureException e) {       // if there is version mismatch, then hibernate will throw
            log.warn("Optimistic lock failure for seat {}", seatId);    // ObjectOptimisticLockingFailureException
            return "Booking failed: Another user just booked this seat!";   //exception message
        }
    }

    @Transactional
    public String bookSeatPessimistic(Long seatId) {        // puts "row-level" lock on the database
        // This physically locks the row in MySQL until the method finishes.
        Seat seat = seatRepository.findByIdPessimistic(seatId)
                .orElseThrow(() -> new IllegalArgumentException("Seat not found"));

        if (seat.getStatus() == Seat.SeatStatus.BOOKED) {       // checks if seat is already booked
            return "Seat is already booked.";                   // if booked, return (method exit)
        }
        seat.setStatus(Seat.SeatStatus.BOOKED);                 // else set status to "BOOKED"

        seatRepository.save(seat);                  // calls pessimistic lock in repository and execute the MySQL Query on the database
        return "Seat booked successfully (Pessimistic).";
    }
}

/*
Optimistic Locking
Exception Handling: Humne try-catch lagaya hai taaki agar "Version mismatch" ho,
toh user ko ek dhang ka message dikhe: "Another user just booked this seat!"

Pessimistic Locking
Isme try-catch ki zarurat nahi padti (locking ke liye), kyunki database khud hi queue manage karta hai.

Jab tak yeh method khatam nahi hota, koi doosra user us seat ko read ya update nahi kar sakta—unhe line mein wait karna padega.
Benefit: : Isme booking fail hone ke chances kam hote hain (user ko wait karna padega par error nahi aayega),
lekin agar bheed zyada ho toh system slow ho sakta hai.

 - Optimistic tab use karein jab aapko lagta hai ki "Double booking" ke chances kam hain (e.g., normal movie tickets).

 - Pessimistic tab use karein jab seat ki demand bahut zyada ho (e.g., Tatkal ticket booking ya Flash sale) aur
 aap nahi chahte ki user ko error dikhe, bhale hi use 2 second wait karna pade.
 */

/*
save() vs saveAndFlush()
 - saveAndFlush() Spring Data JPA ka ek bahut important method hai, khaas karke jab aap Optimistic Locking (@Version) use kar rahe honge.
Isko samajhne ke liye pehle save() aur flush() ka antar samajhna zaroori hai:

 - In Spring Data JPA and Hibernate, the primary difference is that
save() stages changes in the persistence context, while saveAndFlush() immediately forces those changes to be synchronized with the database.
Both methods are typically used within a transaction, and the changes are not visible to other transactions until the transaction is committed
(unless a "dirty read" isolation level is used).

1. save(): Yeh turant database mein data nahi bhejta. Hibernate isse apne "Persistence Context" (ek tarah ka temporary memory/buffer) mein rakh leta hai. Database mein SQL query tab chalti hai jab transaction commit hota hai.

2. saveAndFlush(): Yeh do kaam ek saath karta hai.
Pehle data ko save karta hai aur phir turant database ko bolta hai: "Abhi ke abhi saari changes push karo (Flush)!"

 - Jab aap saveAndFlush() call karte hain, Hibernate turant UPDATE query chalti hai.

 - SQL query kuch aisi hoti hai:
   UPDATE seats SET status = 'BOOKED', version = 1 WHERE id = 1 AND version = 0;

 - Agar kisi aur ne version badal diya hai, toh yeh query 0 rows update karegi.

 - Kyuki humne Flush kiya hai, Hibernate ko turant pata chal jayega ki 0 rows update hui hain aur woh wahin par ObjectOptimisticLockingFailureException phenk dega.
 */