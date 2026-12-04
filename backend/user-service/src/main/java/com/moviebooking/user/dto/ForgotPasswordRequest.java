package com.moviebooking.user.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** The email must match the account, so nobody can reset a password with just a username. */
public record ForgotPasswordRequest(@NotBlank String username,
                                    @NotBlank @Email String email,
                                    @NotBlank @Size(min = 6, max = 100) String newPassword) {
}
