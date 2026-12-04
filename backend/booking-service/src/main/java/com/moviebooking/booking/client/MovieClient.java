package com.moviebooking.booking.client;

import com.moviebooking.booking.error.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.Duration;
import java.util.Map;

/** Talks to movie-service over HTTP. This is the only way booking-service learns about movies. */
@Component
public class MovieClient {

    private final RestClient restClient;

    public MovieClient(RestClient.Builder builder, @Value("${app.movie-service.url}") String baseUrl) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(3));
        factory.setReadTimeout(Duration.ofSeconds(5));
        this.restClient = builder.baseUrl(baseUrl).requestFactory(factory).build();
    }

    public MovieInfo getMovie(long movieId) {
        try {
            MovieInfo movie = restClient.get().uri("/api/movies/{id}", movieId).retrieve().body(MovieInfo.class);
            if (movie == null) {
                throw new ApiException(HttpStatus.BAD_GATEWAY, "Movie service sent an empty reply");
            }
            return movie;
        } catch (HttpClientErrorException.NotFound e) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Movie " + movieId + " not found");
        } catch (RestClientException e) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "Movie service is not available right now, please try again");
        }
    }

    /** Returns null if movie-service can't be reached, so the dashboard still shows the sales numbers. */
    public Long countMovies() {
        try {
            Map<?, ?> body = restClient.get().uri("/api/movies/count").retrieve().body(Map.class);
            return body != null && body.get("count") instanceof Number n ? n.longValue() : null;
        } catch (RestClientException e) {
            return null;
        }
    }
}
