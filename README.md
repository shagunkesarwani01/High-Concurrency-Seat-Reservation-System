# High-Concurrency Seat Reservation System

## 🚀 Introduction
* A robust backend service designed to handle high-frequency concurrent booking requests.
* This project simulates a high-traffic ticketing system (e.g., booking a movie/concert seat) where thousands of users attempt to book the exact same resource at the exact same millisecond.
* Also, this project implements and benchmarks different database concurrency control mechanisms **(Optimistic vs. Pessimistic locking)** to ensure strict data integrity and prevent double-booking under extreme load.
* It evaluates relational database transaction isolation, locking algorithms, and framework-level proxy behaviors under extreme concurrent load.

## 🚀 Key Features & Concepts Proved
* **Optimistic Locking (`@Version`):** Implemented version-based concurrency control to maintain high throughput and sub-second latency while gracefully rejecting 99.9% of collision requests.
* **Pessimistic Locking (`SELECT ... FOR UPDATE`):** Implemented row-level database locks to guarantee strict serializability, forcing threads into a queue and preventing data anomalies at the cost of severe latency degradation.
* **Multithreaded Stress Testing:** Orchestrated 1,000 parallel threads using `ExecutorService` and `CountDownLatch` to intentionally induce millisecond-precision race conditions.
* **Framework Profiling (The AOP Trap):** Investigated and resolved silent thread crashes caused by Spring's AOP Proxy intercepting `UnexpectedRollbackException` events during high-frequency collisions.

## 🚀 Tech Stack
* **Language:** Java 21
* **Framework:** Spring Boot 3.5.12, Spring Data JPA
* **Database:** MySQL 8.0.45
* **Connection Pool:** HikariCP (Configured for 50 max connections to simulate bottlenecks)
* **Testing:** JUnit 5, Mockito
