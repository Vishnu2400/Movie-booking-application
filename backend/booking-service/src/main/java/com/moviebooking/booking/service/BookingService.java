package com.moviebooking.booking.service;

import com.moviebooking.booking.client.MovieClient;
import com.moviebooking.booking.client.MovieInfo;
import com.moviebooking.booking.dto.BookingRequest;
import com.moviebooking.booking.dto.SummaryResponse;
import com.moviebooking.booking.error.ApiException;
import com.moviebooking.booking.model.Booking;
import com.moviebooking.booking.repository.BookingRepository;
import com.moviebooking.booking.repository.SalesTotals;
import com.moviebooking.booking.web.CurrentUser;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
public class BookingService {

    private final BookingRepository repository;
    private final MovieClient movieClient;
    private final PriceProperties prices;

    public BookingService(BookingRepository repository, MovieClient movieClient, PriceProperties prices) {
        this.repository = repository;
        this.movieClient = movieClient;
        this.prices = prices;
    }

    public Booking book(CurrentUser user, BookingRequest request) {
        int premium = request.premiumTickets();
        int normal = request.normalTickets();
        int max = prices.maxTicketsPerType();
        if (premium > max || normal > max) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "You can book at most " + max + " tickets of each type");
        }
        if (premium + normal == 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Please choose at least one ticket");
        }
        // Ask movie-service first (outside any DB transaction) so we never save a booking for a movie that doesn't exist.
        MovieInfo movie = movieClient.getMovie(request.movieId());
        return repository.save(new Booking(user.username(), user.fullName(), movie.id(), movie.title(),
                Instant.now(), premium, normal, prices.premium(), prices.normal()));
    }

    @Transactional(readOnly = true)
    public List<Booking> forUser(String username) {
        return repository.findByUsernameOrderByBookedAtDescIdDesc(username);
    }

    @Transactional(readOnly = true)
    public Booking latestForUser(String username) {
        return repository.findFirstByUsernameOrderByBookedAtDescIdDesc(username)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "You have no bookings yet"));
    }

    @Transactional(readOnly = true)
    public Booking get(CurrentUser user, long id) {
        Booking booking = repository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Booking " + id + " not found"));
        // Customers may only see their own bookings. Hide others as "not found" so IDs can't be probed.
        if (!user.hasRole("ADMIN", "MANAGER") && !booking.getUsername().equals(user.username())) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Booking " + id + " not found");
        }
        return booking;
    }

    @Transactional(readOnly = true)
    public List<Booking> all(Long movieId) {
        return movieId == null
                ? repository.findAllByOrderByBookedAtDescIdDesc()
                : repository.findByMovieIdOrderByBookedAtDescIdDesc(movieId);
    }

    @Transactional(readOnly = true)
    public SummaryResponse summary() {
        SalesTotals totals = repository.salesTotals();
        return new SummaryResponse(totals.bookings(), totals.premiumTickets(), totals.normalTickets(),
                totals.revenue(), movieClient.countMovies());
    }
}
