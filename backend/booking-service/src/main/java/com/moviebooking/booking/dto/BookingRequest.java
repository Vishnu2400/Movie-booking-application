package com.moviebooking.booking.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record BookingRequest(@NotNull Long movieId,
                             @NotNull @Min(0) Integer premiumTickets,
                             @NotNull @Min(0) Integer normalTickets) {
}
