package com.moviebooking.booking.dto;

import java.math.BigDecimal;

public record PriceResponse(BigDecimal premium, BigDecimal normal, int maxTicketsPerType) {
}
