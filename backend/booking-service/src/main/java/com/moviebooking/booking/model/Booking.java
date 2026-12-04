package com.moviebooking.booking.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * One purchase. The movie title, customer name and prices are copied in at booking time,
 * so the receipt stays correct even if the movie is renamed or prices change later,
 * and this service never needs to read another service's database.
 */
@Entity
@Table(name = "bookings")
public class Booking {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 50)
    private String username;

    @Column(name = "customer_name", nullable = false, length = 100)
    private String customerName;

    @Column(name = "movie_id", nullable = false)
    private Long movieId;

    @Column(name = "movie_title", nullable = false, length = 150)
    private String movieTitle;

    @Column(name = "booked_at", nullable = false)
    private Instant bookedAt;

    @Column(name = "premium_tickets", nullable = false)
    private int premiumTickets;

    @Column(name = "normal_tickets", nullable = false)
    private int normalTickets;

    @Column(name = "premium_price", nullable = false, precision = 10, scale = 2)
    private BigDecimal premiumPrice;

    @Column(name = "normal_price", nullable = false, precision = 10, scale = 2)
    private BigDecimal normalPrice;

    @Column(name = "total", nullable = false, precision = 10, scale = 2)
    private BigDecimal total;

    protected Booking() {
    }

    public Booking(String username, String customerName, Long movieId, String movieTitle, Instant bookedAt,
                   int premiumTickets, int normalTickets, BigDecimal premiumPrice, BigDecimal normalPrice) {
        this.username = username;
        this.customerName = customerName;
        this.movieId = movieId;
        this.movieTitle = movieTitle;
        this.bookedAt = bookedAt;
        this.premiumTickets = premiumTickets;
        this.normalTickets = normalTickets;
        this.premiumPrice = premiumPrice;
        this.normalPrice = normalPrice;
        this.total = premiumPrice.multiply(BigDecimal.valueOf(premiumTickets))
                .add(normalPrice.multiply(BigDecimal.valueOf(normalTickets)));
    }

    public Long getId() { return id; }
    public String getUsername() { return username; }
    public String getCustomerName() { return customerName; }
    public Long getMovieId() { return movieId; }
    public String getMovieTitle() { return movieTitle; }
    public Instant getBookedAt() { return bookedAt; }
    public int getPremiumTickets() { return premiumTickets; }
    public int getNormalTickets() { return normalTickets; }
    public BigDecimal getPremiumPrice() { return premiumPrice; }
    public BigDecimal getNormalPrice() { return normalPrice; }
    public BigDecimal getTotal() { return total; }
}
