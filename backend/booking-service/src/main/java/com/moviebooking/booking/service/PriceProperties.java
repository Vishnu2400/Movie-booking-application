package com.moviebooking.booking.service;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.math.BigDecimal;

/** Ticket prices. The old app had $25 premium and $15 normal hard-coded in the screen code. */
@ConfigurationProperties(prefix = "app.prices")
public record PriceProperties(BigDecimal premium, BigDecimal normal, int maxTicketsPerType) {
}
