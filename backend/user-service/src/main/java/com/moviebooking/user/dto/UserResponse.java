package com.moviebooking.user.dto;

import com.moviebooking.user.model.Role;
import com.moviebooking.user.model.UserAccount;

import java.time.Instant;

public record UserResponse(String username, String email, String fullName, Role role, Instant createdAt) {

    public static UserResponse from(UserAccount u) {
        return new UserResponse(u.getUsername(), u.getEmail(), u.getFullName(), u.getRole(), u.getCreatedAt());
    }
}
