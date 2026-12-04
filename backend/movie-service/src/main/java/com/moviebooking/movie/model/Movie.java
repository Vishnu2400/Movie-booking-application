package com.moviebooking.movie.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDate;

@Entity
@Table(name = "movies")
public class Movie {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String title;

    @Column(nullable = false, length = 60)
    private String genre;

    @Column(name = "release_date", nullable = false)
    private LocalDate releaseDate;

    @Column(name = "duration_minutes", nullable = false)
    private int durationMinutes;

    /** File name of the poster inside the poster folder, or null if there is none yet. */
    @Column(name = "poster_file", length = 200)
    private String posterFile;

    protected Movie() {
    }

    public Movie(String title, String genre, LocalDate releaseDate, int durationMinutes) {
        update(title, genre, releaseDate, durationMinutes);
    }

    public final void update(String title, String genre, LocalDate releaseDate, int durationMinutes) {
        this.title = title;
        this.genre = genre;
        this.releaseDate = releaseDate;
        this.durationMinutes = durationMinutes;
    }

    public Long getId() { return id; }
    public String getTitle() { return title; }
    public String getGenre() { return genre; }
    public LocalDate getReleaseDate() { return releaseDate; }
    public int getDurationMinutes() { return durationMinutes; }
    public String getPosterFile() { return posterFile; }
    public void setPosterFile(String posterFile) { this.posterFile = posterFile; }
}
