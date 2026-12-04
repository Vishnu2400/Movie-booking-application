package com.moviebooking.user.dto;

import com.moviebooking.user.model.Role;

public record LoginResponse(String token, String tokenType, long expiresInSeconds,
                            String username, String fullName, Role role) {
}
