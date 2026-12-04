package com.moviebooking.movie.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record MovieRequest(
        @NotBlank @Size(max = 150) String title,
        @NotBlank @Size(max = 60) String genre,
        @NotNull LocalDate releaseDate,
        @NotNull @Min(1) @Max(600) Integer durationMinutes) {
}
