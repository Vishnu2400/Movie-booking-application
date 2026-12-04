package com.moviebooking.movie.web;

import com.moviebooking.movie.error.ApiException;
import org.springframework.http.HttpStatus;

import java.util.Arrays;

/**
 * Who is calling. The API gateway checks the JWT and passes these values on as headers.
 * Services are not reachable from outside, so only the gateway can set them.
 */
public record CurrentUser(String username, String role) {

    public static final String USER_HEADER = "X-User-Name";
    public static final String ROLE_HEADER = "X-User-Role";

    public void requireRole(String... allowed) {
        if (Arrays.stream(allowed).noneMatch(r -> r.equalsIgnoreCase(role))) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You do not have permission to do this");
        }
    }
}
