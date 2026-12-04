package com.moviebooking.booking.repository;

import com.moviebooking.booking.model.Booking;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    List<Booking> findByUsernameOrderByBookedAtDescIdDesc(String username);

    Optional<Booking> findFirstByUsernameOrderByBookedAtDescIdDesc(String username);

    List<Booking> findAllByOrderByBookedAtDescIdDesc();

    List<Booking> findByMovieIdOrderByBookedAtDescIdDesc(Long movieId);

    @Query("""
            select new com.moviebooking.booking.repository.SalesTotals(
                count(b), coalesce(sum(b.premiumTickets), 0), coalesce(sum(b.normalTickets), 0),
                coalesce(sum(b.total), 0))
            from Booking b
            """)
    SalesTotals salesTotals();
}
