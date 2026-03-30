package com.example.MovieSeatLockingTechniques.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "seats")      // tells hibernate that class data (entities) are saved in a table 'seats'
@Data
public class Seat {

    @Id                                                         // id (column) is the primary key
    @GeneratedValue(strategy = GenerationType.IDENTITY)         // used in JPA to specify that the PK values for an entity should be
    private Long id;                                            // generated (and incremented) automatically by the database

    @Column(nullable = false)
    private String movieName;

    @Column(nullable = false, unique = true)
    private String seatNumber;                                  // same seat number cannot be saved twice (unique)

    @Enumerated(EnumType.STRING)                                // enum used to avoid wrong (or inconsistent) state/values like "RESERVED"
    @Column(nullable = false)
    private SeatStatus status;                                  // tells AVAILABLE or BOOKED

    // CRITICAL: This enables Optimistic Locking
    @Version                        // all users are able to "view" the resource (when version = 0)
    private Long version;           // once booked, it changes to version = 1 for that particular seatId
                                    // solves double (or multiple) booking problem without slowing down the database

    public enum SeatStatus {
        AVAILABLE, BOOKED
    }

    // 1. The empty constructor required by Hibernate
    public Seat() {                 // for creating objects during data retrieval from database, otherwise code will crash
    }

    // 2. The exact 5-argument constructor your JUnit test is looking for
    public Seat(Long id, String movieName, String seatNumber, SeatStatus status, Long version) {
        this.id = id;
        this.movieName = movieName;
        this.seatNumber = seatNumber;
        this.status = status;
        this.version = version;
    }
}


/*
Hibernate (JPA) ko empty constructor ki zarurat kyun padti hai:

1. Reflection ka Khel
Hibernate jab database se ek row uthata hai (maan lo id=1, movieName='Pushpa'),
toh use us data ko aapki Seat class ke object mein bharna hota hai.
Hibernate yeh kaam Java Reflection API ke zariye karta hai.

Woh sabse pehle Class.newInstance() ya Constructor.newInstance() call karta hai.
Yeh call tabhi kaam karti hai jab class mein ek no-argument constructor (empty constructor) maujood ho.

2. Object Creation vs Data Population
Hibernate ka process kuch aisa hota hai:

Step 1: Woh empty constructor use karke ek "khali" object banata hai: new Seat().

Step 2: Phir woh Reflection use karke aapke private fields (id, movieName, etc.) mein database se laayi gayi values set karta hai.

Agar aapne sirf 5-argument wala constructor likha aur empty wala nahi,
toh Hibernate confuse ho jayega kyunki use nahi pata ki un 5 arguments mein kya pass karna hai initial object banane ke liye.
 */


/*
Java Reflection ek aisi "superpower" hai jo program ko allow karti hai ki woh runtime par apni hi
class ki information (fields, methods, constructors) ko dekh sake aur unhe modify kar sake.

Reflection Kaise Kaam Karta Hai?
Jab aap Java code compile karte hain, toh .class file banti hai. Is file mein class ki saari jaankari hoti hai (methods, fields, constructors).
Reflection isi jaankari ko runtime par nikaalta hai.

Hibernate ke liye Reflection ek tool ki tarah hai. Chalo samajhte hain ki Hibernate ise kyun aur kaise use karta hai:

1. Private Fields ko Access Karna
Aapne notice kiya hoga ki Seat class mein saare fields private hain.
Normal Java rules ke hisaab se, koi doosri class in fields ko direct touch nahi kar sakti.

Lekin Hibernate ko toh database se laya hua data in fields mein bharna hi padega. Woh Reflection ka use karke Java ke "security guard" ko bypass karta hai:

Woh field ki information nikaalta hai.
field.setAccessible(true) call karta hai.
Aur bina setter method ke bhi value set kar deta hai.

2. Runtime par Object Banana
Jab aap repository.findById(1) call karte ho, Hibernate ko pata nahi hota ki aap Seat maang rahe ho ya User.
Woh Reflection se class ka naam padhta hai aur: Empty Constructor dhundta hai.

Constructor.newInstance() call karke ek naya object memory mein create karta hai.
Phir database ke columns (jaise movie_name) ko class ke fields (movieName) se map karke data bhar deta hai.

3. Annotations ko Read Karna (@Id, @Version)
Reflection ke bina Hibernate ko kaise pata chalega ki version waali field hi locking ke liye use karni hai?

Woh class ko scan karta hai.
Check karta hai ki kis field ke upar @Version likha hai.
Agar use woh annotation mil jati hai, toh woh samajh jata hai ki "Oh, is field ko mujhe har update par +1 increment karna hai!"
 */