package com.moviebooking.booking.web;

import com.moviebooking.booking.error.ApiException;
import org.springframework.http.HttpStatus;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

/**
 * Who is calling. The API gateway checks the JWT and passes these values on as headers.
 * Services are not reachable from outside, so only the gateway can set them.
 */
public record CurrentUser(String username, String role, String fullName) {

    public static final String USER_HEADER = "X-User-Name";
    public static final String ROLE_HEADER = "X-User-Role";
    /** URL-encoded by the gateway, because headers can't safely carry every character a name may have. */
    public static final String FULL_NAME_HEADER = "X-User-Full-Name";

    public static CurrentUser of(String username, String role, String encodedFullName) {
        String name = encodedFullName == null ? username : URLDecoder.decode(encodedFullName, StandardCharsets.UTF_8);
        return new CurrentUser(username, role, name);
    }

    public boolean hasRole(String... allowed) {
        return Arrays.stream(allowed).anyMatch(r -> r.equalsIgnoreCase(role));
    }

    public void requireRole(String... allowed) {
        if (!hasRole(allowed)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You do not have permission to do this");
        }
    }
}
