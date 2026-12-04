package com.moviebooking.booking.dto;

import java.math.BigDecimal;

/** The manager dashboard. moviesAvailable is null if movie-service could not be reached. */
public record SummaryResponse(long totalBookings, long premiumTicketsSold, long normalTicketsSold,
                              BigDecimal totalRevenue, Long moviesAvailable) {
}
