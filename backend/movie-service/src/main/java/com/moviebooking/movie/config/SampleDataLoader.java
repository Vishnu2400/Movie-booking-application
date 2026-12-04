package com.moviebooking.movie.config;

import com.moviebooking.movie.model.Movie;
import com.moviebooking.movie.repository.MovieRepository;
import com.moviebooking.movie.service.PosterStorage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.util.StringUtils;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

/**
 * Fills an empty movie table with a few sample movies, using the poster images
 * from the repo's images/ folder when they are available. Turn off with SEED_SAMPLE_DATA=false.
 * Runs before the web server opens, so the first request already sees the movies.
 */
@Component
public class SampleDataLoader implements SmartInitializingSingleton {

    private static final Logger log = LoggerFactory.getLogger(SampleDataLoader.class);

    private record Sample(String title, String genre, LocalDate releaseDate, int minutes, String posterFile) {
    }

    private static final List<Sample> SAMPLES = List.of(
            new Sample("RRR", "Action", LocalDate.of(2022, 3, 25), 182, "RRR.jpg"),
            new Sample("Salaar", "Action", LocalDate.of(2023, 12, 22), 175, "Salaar.jpg"),
            new Sample("Baahubali", "Action", LocalDate.of(2015, 7, 10), 159, "Baahubali.jpg"),
            new Sample("Animal", "Crime Drama", LocalDate.of(2023, 12, 1), 201, "Animal.jpg"),
            new Sample("Avatar", "Sci-Fi", LocalDate.of(2009, 12, 18), 162, "Avatar movie.jpg"),
            new Sample("Spectre", "Action", LocalDate.of(2015, 11, 6), 148, "james bond spectra.jpg"),
            new Sample("Chhichhore", "Comedy Drama", LocalDate.of(2019, 9, 6), 143, "chichore.jpg"),
            new Sample("Guntur Kaaram", "Action", LocalDate.of(2024, 1, 12), 159, "guntur karam.jpg"));

    private final MovieRepository repository;
    private final PosterStorage posters;
    private final TransactionTemplate tx;
    private final boolean enabled;
    private final String seedPosterDir;

    public SampleDataLoader(MovieRepository repository, PosterStorage posters, TransactionTemplate tx,
                            @Value("${app.seed.enabled:false}") boolean enabled,
                            @Value("${app.seed.posters-dir:}") String seedPosterDir) {
        this.repository = repository;
        this.posters = posters;
        this.tx = tx;
        this.enabled = enabled;
        this.seedPosterDir = seedPosterDir;
    }

    @Override
    public void afterSingletonsInstantiated() {
        if (enabled) {
            tx.executeWithoutResult(status -> load());
        }
    }

    private void load() {
        if (repository.count() > 0) {
            return;
        }
        for (Sample s : SAMPLES) {
            Movie movie = repository.save(new Movie(s.title(), s.genre(), s.releaseDate(), s.minutes()));
            if (StringUtils.hasText(seedPosterDir)) {
                Path source = Path.of(seedPosterDir, s.posterFile());
                if (Files.isRegularFile(source)) {
                    try {
                        movie.setPosterFile(posters.copyFrom(movie.getId(), source));
                    } catch (Exception e) {
                        log.warn("Could not copy sample poster {}: {}", source, e.toString());
                    }
                }
            }
        }
        log.info("Loaded {} sample movies", SAMPLES.size());
    }
}
