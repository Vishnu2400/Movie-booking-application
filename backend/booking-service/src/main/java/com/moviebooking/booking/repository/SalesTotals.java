package com.moviebooking.booking.repository;

import java.math.BigDecimal;

public record SalesTotals(long bookings, long premiumTickets, long normalTickets, BigDecimal revenue) {

    /** JPQL sum() of ints comes back as Long and of decimals as BigDecimal; this constructor accepts them. */
    public SalesTotals(Long bookings, Long premiumTickets, Long normalTickets, BigDecimal revenue) {
        this(bookings == null ? 0 : bookings.longValue(),
                premiumTickets == null ? 0 : premiumTickets.longValue(),
                normalTickets == null ? 0 : normalTickets.longValue(),
                revenue == null ? BigDecimal.ZERO : revenue);
    }
}
