package com.example.MovieSeatLockingTechniques.repository;

import com.example.MovieSeatLockingTechniques.entity.Seat;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface SeatRepository extends JpaRepository<Seat, Long> {     // bridge between database and spring boot application

    // Optimistic Locking: Relies on the @Version field in the entity.
    Optional<Seat> findById(Long id);

    // Pessimistic Locking: Instructs MySQL to apply a "SELECT ... FOR UPDATE" lock.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM Seat s WHERE s.id = :id")     // executes a query on MySQL database when method is invoked
    Optional<Seat> findByIdPessimistic(@Param("id") Long id);
}

/*
1. Optimistic Locking
Kaise kaam karta hai: Yeh database mein koi "lock" nahi lagata. Sabko seat dekhne aur select karne deta hai.

Twist: Jab koi "Save" button dabata hai, tab Hibernate version check karta hai. Agar version match nahi hua (matlab kisi aur ne pehle book kar liya), toh error (OptimisticLockException) de deta hai.

Benefit: Yeh bahut fast hai kyunki database par load nahi padta.

2. @Lock(LockModeType.PESSIMISTIC_WRITE)
Pessimistic Locking

Kaise kaam karta hai: Jaise hi User A ne is method se seat ka data nikala, database us row ko lock kar deta hai.
Ab jab tak User A ka transaction khatam nahi hota, User B us seat ko touch bhi nahi kar sakta (use wait karna padega).

Kuch Zaroori Points:
1. Optional<Seat>: Yeh isliye hai taaki agar ID galat ho, toh NullPointerException na aaye,
balki hum check kar sakein ki .isPresent() hai ya nahi.

2. @Param("id"): Yeh Query ke :id ko method ke Long id se connect karta hai.
 */