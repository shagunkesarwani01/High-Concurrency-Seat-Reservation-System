package com.example.MovieSeatLockingTechniques;

import com.example.MovieSeatLockingTechniques.entity.Seat;
import com.example.MovieSeatLockingTechniques.repository.SeatRepository;
import com.example.MovieSeatLockingTechniques.service.SeatReservationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
class ConcurrencyApplicationTests {

    @Autowired
    private SeatReservationService seatService;

    @Autowired
    private SeatRepository seatRepository;

    private Long testSeatId;

    @BeforeEach
    void setUp() {
        seatRepository.deleteAll();
        Seat seat = new Seat(null, "Inception", "A1", Seat.SeatStatus.AVAILABLE, 0L);
        seat = seatRepository.save(seat);
        testSeatId = seat.getId();
    }

    @Test
    void testOptimisticLockingWith1000Threads() throws InterruptedException {
        int threadCount = 1000;
        ExecutorService executorService = Executors.newFixedThreadPool(threadCount);
        CountDownLatch latch = new CountDownLatch(1);
        CountDownLatch doneLatch = new CountDownLatch(threadCount);

        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failCount = new AtomicInteger(0);

        for (int i = 0; i < threadCount; i++) {
            executorService.submit(() -> {
                try {
                    latch.await(); // Wait until all threads are ready

                    try {
                        String result = seatService.bookSeatOptimistic(testSeatId);
                        if (result.contains("successfully")) {
                            successCount.incrementAndGet();
                        } else {
                            failCount.incrementAndGet(); // Handled gracefully by your catch block
                        }
                    } catch (Exception springProxyException) {
                        // Catch the threads that get killed by Spring's UnexpectedRollbackException
                        failCount.incrementAndGet();
                    }

                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } finally {
                    doneLatch.countDown();
                }
            });
        }

        latch.countDown(); // Release all threads simultaneously
        doneLatch.await(); // Wait for all threads to finish
        executorService.shutdown();

        System.out.println("\n=================================================");
        System.out.println("          OPTIMISTIC LOCK TEST RESULTS           ");
        System.out.println("=================================================");
        System.out.println("Total Threads Fired  : " + threadCount);
        System.out.println("Successful Bookings  : " + successCount.get());
        System.out.println("Failed/Locked Out    : " + failCount.get());
        System.out.println("=================================================\n");

        // ASSERTIONS
        Seat finalSeat = seatRepository.findById(testSeatId).orElseThrow();
        assertEquals(Seat.SeatStatus.BOOKED, finalSeat.getStatus());
        assertEquals(1, successCount.get(), "Only ONE thread should successfully book the seat.");
        assertEquals(999, failCount.get(), "999 threads should fail due to locking/already booked status.");
    }

// =========================================================================================================================================

    @Test
    void testPessimisticLockingWith1000Threads() throws InterruptedException {
        int threadCount = 1000;
        ExecutorService executorService = Executors.newFixedThreadPool(threadCount);
        CountDownLatch latch = new CountDownLatch(1);
        CountDownLatch doneLatch = new CountDownLatch(threadCount);

        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger alreadyBookedCount = new AtomicInteger(0);
        AtomicInteger errorCount = new AtomicInteger(0);

        long startTime = System.currentTimeMillis();

        for (int i = 0; i < threadCount; i++) {
            executorService.submit(() -> {
                try {
                    latch.await(); // Wait until all threads are ready

                    try {
                        String result = seatService.bookSeatPessimistic(testSeatId);
                        if (result.contains("successfully")) {
                            successCount.incrementAndGet();
                        } else if (result.contains("already booked")) {
                            // These threads waited in line, read the DB, and saw it was booked
                            alreadyBookedCount.incrementAndGet();
                        } else {
                            errorCount.incrementAndGet();
                        }
                    } catch (Exception e) {
                        // Catch lock acquisition timeouts or connection pool exhaustion
                        errorCount.incrementAndGet();
                    }

                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } finally {
                    doneLatch.countDown();
                }
            });
        }

        latch.countDown(); // Release all 1000 threads simultaneously
        doneLatch.await(); // Wait for all threads to finish
        executorService.shutdown();

        long duration = System.currentTimeMillis() - startTime;

        // ==========================================
        // CONSOLE OUTPUT LOGIC
        // ==========================================
        System.out.println("\n=================================================");
        System.out.println("         PESSIMISTIC LOCK TEST RESULTS           ");
        System.out.println("=================================================");
        System.out.println("Total Threads Fired  : " + threadCount);
        System.out.println("Successful Bookings  : " + successCount.get());
        System.out.println("Gracefully Rejected  : " + alreadyBookedCount.get() + " (Waited in line)");
        System.out.println("Errors / Timeouts    : " + errorCount.get());
        System.out.println("Total Time Taken     : " + duration + " ms");
        System.out.println("=================================================\n");

        // ASSERTIONS
        Seat finalSeat = seatRepository.findById(testSeatId).orElseThrow();
        assertEquals(Seat.SeatStatus.BOOKED, finalSeat.getStatus());
        assertEquals(1, successCount.get(), "Only ONE thread should successfully book the seat.");
        assertEquals(threadCount, successCount.get() + alreadyBookedCount.get() + errorCount.get(), "All threads accounted for.");
    }
}