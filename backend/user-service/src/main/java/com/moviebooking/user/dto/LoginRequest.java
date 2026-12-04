package com.moviebooking.user.dto;

import com.moviebooking.user.model.Role;
import jakarta.validation.constraints.NotBlank;

/** role is optional. If it is sent, the account must have that role (like the old login screen). */
public record LoginRequest(@NotBlank String username, @NotBlank String password, Role role) {
}
