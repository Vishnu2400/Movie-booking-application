package com.moviebooking.gateway;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import reactor.core.publisher.Mono;

import java.net.ConnectException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ServiceUnavailableFilterTest {

    private final ServiceUnavailableFilter filter = new ServiceUnavailableFilter();

    @Test
    void connectionRefusedBecomes503() {
        MockServerWebExchange exchange = MockServerWebExchange.from(MockServerHttpRequest.get("/api/movies").build());

        filter.filter(exchange, ex -> Mono.error(new RuntimeException(new ConnectException("Connection refused")))).block();

        assertThat(exchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
    }

    @Test
    void unknownHostBecomes503() {
        MockServerWebExchange exchange = MockServerWebExchange.from(MockServerHttpRequest.get("/api/movies").build());

        filter.filter(exchange, ex -> Mono.error(new java.net.UnknownHostException("booking-service"))).block();

        assertThat(exchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
    }

    @Test
    void otherErrorsAreLeftAlone() {
        MockServerWebExchange exchange = MockServerWebExchange.from(MockServerHttpRequest.get("/api/movies").build());

        assertThatThrownBy(() -> filter.filter(exchange, ex -> Mono.error(new IllegalStateException("boom"))).block())
                .isInstanceOf(IllegalStateException.class);
    }
}
