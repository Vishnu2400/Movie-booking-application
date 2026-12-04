package com.moviebooking.movie.service;

import com.moviebooking.movie.dto.MovieRequest;
import com.moviebooking.movie.error.ApiException;
import com.moviebooking.movie.model.Movie;
import com.moviebooking.movie.repository.MovieRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Service
public class MovieService {

    private final MovieRepository repository;
    private final PosterStorage posters;

    public MovieService(MovieRepository repository, PosterStorage posters) {
        this.repository = repository;
        this.posters = posters;
    }

    @Transactional(readOnly = true)
    public List<Movie> list(String search, String genre) {
        if (StringUtils.hasText(search)) {
            return repository.findByTitleContainingIgnoreCaseOrderByTitleAsc(search.trim());
        }
        if (StringUtils.hasText(genre)) {
            return repository.findByGenreIgnoreCaseOrderByTitleAsc(genre.trim());
        }
        return repository.findAllByOrderByTitleAsc();
    }

    @Transactional(readOnly = true)
    public Movie get(long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Movie " + id + " not found"));
    }

    @Transactional(readOnly = true)
    public long count() {
        return repository.count();
    }

    @Transactional
    public Movie create(MovieRequest r) {
        return repository.save(new Movie(r.title().trim(), r.genre().trim(), r.releaseDate(), r.durationMinutes()));
    }

    @Transactional
    public Movie update(long id, MovieRequest r) {
        Movie movie = get(id);
        movie.update(r.title().trim(), r.genre().trim(), r.releaseDate(), r.durationMinutes());
        return movie;
    }

    @Transactional
    public void delete(long id) {
        Movie movie = get(id);
        repository.delete(movie);
        posters.delete(movie.getPosterFile());
    }

    @Transactional
    public Movie setPoster(long id, MultipartFile file) {
        Movie movie = get(id);
        String old = movie.getPosterFile();
        movie.setPosterFile(posters.save(id, file));
        posters.delete(old);
        return movie;
    }
}
