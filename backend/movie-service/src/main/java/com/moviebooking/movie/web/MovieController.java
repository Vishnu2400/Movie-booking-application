package com.moviebooking.movie.web;

import com.moviebooking.movie.dto.MovieRequest;
import com.moviebooking.movie.dto.MovieResponse;
import com.moviebooking.movie.error.ApiException;
import com.moviebooking.movie.model.Movie;
import com.moviebooking.movie.service.MovieService;
import com.moviebooking.movie.service.PosterStorage;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.time.Duration;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/movies")
public class MovieController {

    private final MovieService movieService;
    private final PosterStorage posters;

    public MovieController(MovieService movieService, PosterStorage posters) {
        this.movieService = movieService;
        this.posters = posters;
    }

    // ----- Public (anyone can browse movies) -----

    @GetMapping
    public List<MovieResponse> list(@RequestParam(required = false) String search,
                                    @RequestParam(required = false) String genre) {
        return movieService.list(search, genre).stream().map(MovieResponse::from).toList();
    }

    @GetMapping("/count")
    public Map<String, Long> count() {
        return Map.of("count", movieService.count());
    }

    @GetMapping("/{id}")
    public MovieResponse get(@PathVariable long id) {
        return MovieResponse.from(movieService.get(id));
    }

    @GetMapping("/{id}/poster")
    public ResponseEntity<Resource> poster(@PathVariable long id) {
        Movie movie = movieService.get(id);
        if (movie.getPosterFile() == null) {
            throw new ApiException(HttpStatus.NOT_FOUND, "This movie has no poster yet");
        }
        return ResponseEntity.ok()
                .contentType(posters.mediaTypeOf(movie.getPosterFile()))
                .cacheControl(CacheControl.maxAge(Duration.ofHours(1)))
                .body(posters.load(movie.getPosterFile()));
    }

    // ----- Admin only -----

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MovieResponse create(@RequestHeader(CurrentUser.USER_HEADER) String user,
                                @RequestHeader(CurrentUser.ROLE_HEADER) String role,
                                @Valid @RequestBody MovieRequest request) {
        new CurrentUser(user, role).requireRole("ADMIN");
        return MovieResponse.from(movieService.create(request));
    }

    @PutMapping("/{id}")
    public MovieResponse update(@RequestHeader(CurrentUser.USER_HEADER) String user,
                                @RequestHeader(CurrentUser.ROLE_HEADER) String role,
                                @PathVariable long id,
                                @Valid @RequestBody MovieRequest request) {
        new CurrentUser(user, role).requireRole("ADMIN");
        return MovieResponse.from(movieService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@RequestHeader(CurrentUser.USER_HEADER) String user,
                       @RequestHeader(CurrentUser.ROLE_HEADER) String role,
                       @PathVariable long id) {
        new CurrentUser(user, role).requireRole("ADMIN");
        movieService.delete(id);
    }

    /** Upload or replace the poster. Send as multipart/form-data with a field named "file". */
    @PutMapping(path = "/{id}/poster", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public MovieResponse uploadPoster(@RequestHeader(CurrentUser.USER_HEADER) String user,
                                      @RequestHeader(CurrentUser.ROLE_HEADER) String role,
                                      @PathVariable long id,
                                      @RequestPart("file") MultipartFile file) {
        new CurrentUser(user, role).requireRole("ADMIN");
        return MovieResponse.from(movieService.setPoster(id, file));
    }
}
