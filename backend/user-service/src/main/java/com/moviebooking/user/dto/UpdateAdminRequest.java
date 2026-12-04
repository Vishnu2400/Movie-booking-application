package com.moviebooking.user.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** password is optional: leave it out to keep the current one. */
public record UpdateAdminRequest(@NotBlank @Email @Size(max = 120) String email,
                                 @NotBlank @Size(max = 100) String fullName,
                                 @Size(min = 6, max = 100) String password) {
}
