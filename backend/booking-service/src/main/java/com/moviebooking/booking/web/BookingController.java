package com.moviebooking.booking.web;

import com.moviebooking.booking.dto.BookingRequest;
import com.moviebooking.booking.dto.BookingResponse;
import com.moviebooking.booking.dto.PriceResponse;
import com.moviebooking.booking.dto.SummaryResponse;
import com.moviebooking.booking.service.BookingService;
import com.moviebooking.booking.service.PriceProperties;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/bookings")
public class BookingController {

    private final BookingService bookingService;
    private final PriceProperties prices;

    public BookingController(BookingService bookingService, PriceProperties prices) {
        this.bookingService = bookingService;
        this.prices = prices;
    }

    /** Public: lets a screen show prices and work out totals before buying. */
    @GetMapping("/prices")
    public PriceResponse prices() {
        return new PriceResponse(prices.premium(), prices.normal(), prices.maxTicketsPerType());
    }

    // ----- Customers -----

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BookingResponse book(@RequestHeader(CurrentUser.USER_HEADER) String user,
                                @RequestHeader(CurrentUser.ROLE_HEADER) String role,
                                @RequestHeader(value = CurrentUser.FULL_NAME_HEADER, required = false) String name,
                                @Valid @RequestBody BookingRequest request) {
        CurrentUser current = CurrentUser.of(user, role, name);
        current.requireRole("USER");
        return BookingResponse.from(bookingService.book(current, request));
    }

    @GetMapping("/me")
    public List<BookingResponse> mine(@RequestHeader(CurrentUser.USER_HEADER) String user) {
        return bookingService.forUser(user).stream().map(BookingResponse::from).toList();
    }

    /** The receipt for the most recent booking, like the old "My Bookings" screen. */
    @GetMapping("/me/latest")
    public BookingResponse latest(@RequestHeader(CurrentUser.USER_HEADER) String user) {
        return BookingResponse.from(bookingService.latestForUser(user));
    }

    // ----- Staff -----

    @GetMapping
    public List<BookingResponse> all(@RequestHeader(CurrentUser.USER_HEADER) String user,
                                     @RequestHeader(CurrentUser.ROLE_HEADER) String role,
                                     @RequestParam(required = false) Long movieId) {
        CurrentUser.of(user, role, null).requireRole("ADMIN", "MANAGER");
        return bookingService.all(movieId).stream().map(BookingResponse::from).toList();
    }

    @GetMapping("/summary")
    public SummaryResponse summary(@RequestHeader(CurrentUser.USER_HEADER) String user,
                                   @RequestHeader(CurrentUser.ROLE_HEADER) String role) {
        CurrentUser.of(user, role, null).requireRole("MANAGER", "ADMIN");
        return bookingService.summary();
    }

    /** Owner, admin or manager. */
    @GetMapping("/{id}")
    public BookingResponse get(@RequestHeader(CurrentUser.USER_HEADER) String user,
                               @RequestHeader(CurrentUser.ROLE_HEADER) String role,
                               @PathVariable long id) {
        return BookingResponse.from(bookingService.get(CurrentUser.of(user, role, null), id));
    }
}
