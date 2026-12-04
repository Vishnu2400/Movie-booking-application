package com.moviebooking.movie.repository;

import com.moviebooking.movie.model.Movie;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MovieRepository extends JpaRepository<Movie, Long> {

    List<Movie> findAllByOrderByTitleAsc();

    List<Movie> findByTitleContainingIgnoreCaseOrderByTitleAsc(String title);

    List<Movie> findByGenreIgnoreCaseOrderByTitleAsc(String genre);
}
