package com.moviebooking.movie.dto;

import com.moviebooking.movie.model.Movie;

import java.time.LocalDate;

public record MovieResponse(Long id, String title, String genre, LocalDate releaseDate,
                            int durationMinutes, String posterUrl) {

    public static MovieResponse from(Movie m) {
        String poster = m.getPosterFile() == null ? null : "/api/movies/" + m.getId() + "/poster";
        return new MovieResponse(m.getId(), m.getTitle(), m.getGenre(), m.getReleaseDate(),
                m.getDurationMinutes(), poster);
    }
}
