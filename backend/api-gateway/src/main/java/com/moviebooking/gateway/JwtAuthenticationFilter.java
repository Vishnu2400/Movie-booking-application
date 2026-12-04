package com.moviebooking.gateway;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import javax.crypto.SecretKey;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;

/**
 * Runs on every request before it is sent on to a service.
 * <ol>
 *   <li>Removes any X-User-* headers the caller sent, so nobody can pretend to be someone else.</li>
 *   <li>Lets public requests through (login, sign up, browsing movies).</li>
 *   <li>For everything else, checks the JWT and adds X-User-Name / X-User-Role / X-User-Full-Name.</li>
 * </ol>
 * The services only trust these headers, and they are not reachable from outside the Docker network.
 */
@Component
public class JwtAuthenticationFilter implements GlobalFilter, Ordered {

    static final String USER_HEADER = "X-User-Name";
    static final String ROLE_HEADER = "X-User-Role";
    static final String FULL_NAME_HEADER = "X-User-Full-Name";

    private record PublicRoute(HttpMethod method, String pattern) {
    }

    private static final List<PublicRoute> PUBLIC_ROUTES = List.of(
            new PublicRoute(HttpMethod.POST, "/api/auth/register"),
            new PublicRoute(HttpMethod.POST, "/api/auth/login"),
            new PublicRoute(HttpMethod.POST, "/api/auth/forgot-password"),
            new PublicRoute(HttpMethod.GET, "/api/movies"),
            new PublicRoute(HttpMethod.GET, "/api/movies/**"),
            new PublicRoute(HttpMethod.GET, "/api/bookings/prices"),
            new PublicRoute(HttpMethod.GET, "/actuator/health"));

    private final AntPathMatcher matcher = new AntPathMatcher();
    private final SecretKey key;

    public JwtAuthenticationFilter(@Value("${app.jwt.secret}") String secret) {
        byte[] bytes = secret.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < 32) {
            throw new IllegalStateException("app.jwt.secret (JWT_SECRET) must be at least 32 characters long");
        }
        this.key = Keys.hmacShaKeyFor(bytes);
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();

        // Step 1: never pass on identity headers that came from the outside.
        ServerHttpRequest.Builder builder = request.mutate().headers(h -> {
            h.remove(USER_HEADER);
            h.remove(ROLE_HEADER);
            h.remove(FULL_NAME_HEADER);
        });

        // Step 2: public requests (and CORS pre-flight checks) need no token.
        if (request.getMethod() == HttpMethod.OPTIONS || isPublic(request)) {
            return chain.filter(exchange.mutate().request(builder.build()).build());
        }

        // Step 3: check the token.
        String header = request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (header == null || !header.startsWith("Bearer ")) {
            return reject(exchange, "You need to log in first");
        }
        Claims claims;
        try {
            claims = Jwts.parser().verifyWith(key).build()
                    .parseSignedClaims(header.substring(7).trim())
                    .getPayload();
        } catch (JwtException | IllegalArgumentException e) {
            return reject(exchange, "Your login is not valid or has expired, please log in again");
        }

        String username = claims.getSubject();
        String role = claims.get("role", String.class);
        String name = claims.get("name", String.class);
        if (username == null || role == null) {
            return reject(exchange, "Your login is not valid, please log in again");
        }

        ServerHttpRequest authed = builder.headers(h -> {
            h.set(USER_HEADER, username);
            h.set(ROLE_HEADER, role);
            h.set(FULL_NAME_HEADER, URLEncoder.encode(name == null ? username : name, StandardCharsets.UTF_8));
        }).build();
        return chain.filter(exchange.mutate().request(authed).build());
    }

    private boolean isPublic(ServerHttpRequest request) {
        String path = request.getPath().pathWithinApplication().value();
        return PUBLIC_ROUTES.stream()
                .anyMatch(r -> r.method() == request.getMethod() && matcher.match(r.pattern(), path));
    }

    private Mono<Void> reject(ServerWebExchange exchange, String message) {
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(HttpStatus.UNAUTHORIZED);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        String json = "{\"timestamp\":\"" + Instant.now() + "\",\"status\":401,\"error\":\"Unauthorized\","
                + "\"message\":\"" + message + "\"}";
        DataBuffer buffer = response.bufferFactory().wrap(json.getBytes(StandardCharsets.UTF_8));
        return response.writeWith(Mono.just(buffer));
    }

    /** Run before the routing filters. */
    @Override
    public int getOrder() {
        return -100;
    }
}
