package com.moviebooking.booking.dto;

import com.moviebooking.booking.model.Booking;

import java.math.BigDecimal;
import java.time.Instant;

public record BookingResponse(Long bookingId, String username, String customerName, Long movieId,
                              String movieTitle, Instant bookedAt, int premiumTickets, int normalTickets,
                              BigDecimal premiumPrice, BigDecimal normalPrice, BigDecimal total) {

    public static BookingResponse from(Booking b) {
        return new BookingResponse(b.getId(), b.getUsername(), b.getCustomerName(), b.getMovieId(),
                b.getMovieTitle(), b.getBookedAt(), b.getPremiumTickets(), b.getNormalTickets(),
                b.getPremiumPrice(), b.getNormalPrice(), b.getTotal());
    }
}
