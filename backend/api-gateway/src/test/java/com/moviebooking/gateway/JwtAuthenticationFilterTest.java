package com.moviebooking.gateway;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

class JwtAuthenticationFilterTest {

    private static final String SECRET = "test-secret-test-secret-test-secret-123";
    private final JwtAuthenticationFilter filter = new JwtAuthenticationFilter(SECRET);

    /** Records the request that would be sent on to the service. */
    private static class CapturingChain implements GatewayFilterChain {
        final AtomicReference<ServerWebExchange> passed = new AtomicReference<>();

        @Override
        public Mono<Void> filter(ServerWebExchange exchange) {
            passed.set(exchange);
            return Mono.empty();
        }
    }

    private static String token(String secret, long expiresInMillis) {
        return Jwts.builder().subject("alice").claim("role", "USER").claim("name", "Alice Ñ")
                .expiration(new Date(System.currentTimeMillis() + expiresInMillis))
                .signWith(Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8)))
                .compact();
    }

    @Test
    void publicRoutesNeedNoTokenAndSpoofedHeadersAreRemoved() {
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/movies/5").header("X-User-Role", "ADMIN").build());
        CapturingChain chain = new CapturingChain();

        filter.filter(exchange, chain).block();

        assertThat(chain.passed.get()).isNotNull();
        assertThat(chain.passed.get().getRequest().getHeaders().containsKey("X-User-Role")).isFalse();
    }

    @Test
    void protectedRouteWithoutTokenIs401() {
        MockServerWebExchange exchange = MockServerWebExchange.from(MockServerHttpRequest.post("/api/bookings").build());
        CapturingChain chain = new CapturingChain();

        filter.filter(exchange, chain).block();

        assertThat(chain.passed.get()).isNull();
        assertThat(exchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void writeToMoviesNeedsToken() {
        MockServerWebExchange exchange = MockServerWebExchange.from(MockServerHttpRequest.post("/api/movies").build());
        CapturingChain chain = new CapturingChain();

        filter.filter(exchange, chain).block();

        assertThat(exchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void validTokenAddsIdentityHeadersAndOverridesSpoofedOnes() {
        MockServerWebExchange exchange = MockServerWebExchange.from(MockServerHttpRequest.get("/api/bookings/me")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token(SECRET, 60_000))
                .header("X-User-Role", "MANAGER")
                .build());
        CapturingChain chain = new CapturingChain();

        filter.filter(exchange, chain).block();

        HttpHeaders headers = chain.passed.get().getRequest().getHeaders();
        assertThat(headers.get("X-User-Name")).containsExactly("alice");
        assertThat(headers.get("X-User-Role")).containsExactly("USER");
        assertThat(headers.getFirst("X-User-Full-Name")).isEqualTo("Alice+%C3%91");
    }

    @Test
    void tokenSignedWithOtherSecretIsRejected() {
        MockServerWebExchange exchange = MockServerWebExchange.from(MockServerHttpRequest.get("/api/bookings/me")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token("another-secret-another-secret-12345", 60_000))
                .build());
        CapturingChain chain = new CapturingChain();

        filter.filter(exchange, chain).block();

        assertThat(chain.passed.get()).isNull();
        assertThat(exchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void expiredTokenIsRejected() {
        MockServerWebExchange exchange = MockServerWebExchange.from(MockServerHttpRequest.get("/api/bookings/me")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token(SECRET, -60_000))
                .build());
        CapturingChain chain = new CapturingChain();

        filter.filter(exchange, chain).block();

        assertThat(exchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }
}
