package com.moviebooking.booking;

import com.moviebooking.booking.client.MovieClient;
import com.moviebooking.booking.client.MovieInfo;
import com.moviebooking.booking.error.ApiException;
import com.moviebooking.booking.repository.BookingRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class BookingServiceIntegrationTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    BookingRepository repository;

    /** Stands in for the real movie-service, so this test runs on its own. */
    @MockBean
    MovieClient movieClient;

    @BeforeEach
    void setUp() {
        repository.deleteAll();
        when(movieClient.getMovie(1L)).thenReturn(new MovieInfo(1L, "RRR"));
        when(movieClient.getMovie(99L)).thenThrow(new ApiException(HttpStatus.NOT_FOUND, "Movie 99 not found"));
        when(movieClient.countMovies()).thenReturn(8L);
    }

    private MockHttpServletRequestBuilder as(MockHttpServletRequestBuilder b, String user, String role) {
        return b.header("X-User-Name", user).header("X-User-Role", role)
                .header("X-User-Full-Name", URLEncoder.encode("Full " + user + " Ñame", StandardCharsets.UTF_8));
    }

    private ResultActions book(String user, long movieId, int premium, int normal) throws Exception {
        return mvc.perform(as(post("/api/bookings"), user, "USER").contentType(MediaType.APPLICATION_JSON)
                .content("{\"movieId\":%d,\"premiumTickets\":%d,\"normalTickets\":%d}".formatted(movieId, premium, normal)));
    }

    @Test
    void bookingWorksOutTotalAndCopiesMovieTitle() throws Exception {
        book("alice", 1, 2, 3)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.movieTitle").value("RRR"))
                .andExpect(jsonPath("$.customerName").value("Full alice Ñame"))
                .andExpect(jsonPath("$.total").value(95.00)); // 2 x 25 + 3 x 15
    }

    @Test
    void invalidBookingsAreRejected() throws Exception {
        book("alice", 1, 0, 0).andExpect(status().isBadRequest());
        book("alice", 1, 11, 0).andExpect(status().isBadRequest());
        book("alice", 1, -1, 2).andExpect(status().isBadRequest());
        book("alice", 99, 1, 0).andExpect(status().isNotFound());
        org.assertj.core.api.Assertions.assertThat(repository.count()).isZero();
    }

    @Test
    void onlyCustomersCanBook() throws Exception {
        mvc.perform(as(post("/api/bookings"), "admin1", "ADMIN").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"movieId\":1,\"premiumTickets\":1,\"normalTickets\":0}"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/bookings").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"movieId\":1,\"premiumTickets\":1,\"normalTickets\":0}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void myBookingsAndLatestReceipt() throws Exception {
        mvc.perform(as(get("/api/bookings/me/latest"), "bob", "USER")).andExpect(status().isNotFound());

        book("bob", 1, 1, 0).andExpect(status().isCreated());
        book("bob", 1, 0, 2).andExpect(status().isCreated());
        book("carol", 1, 1, 1).andExpect(status().isCreated());

        mvc.perform(as(get("/api/bookings/me"), "bob", "USER"))
                .andExpect(jsonPath("$.length()").value(2));
        mvc.perform(as(get("/api/bookings/me/latest"), "bob", "USER"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.normalTickets").value(2))
                .andExpect(jsonPath("$.total").value(30.00));
    }

    @Test
    void customersCannotSeeOtherPeoplesBookings() throws Exception {
        String res = book("dave", 1, 1, 0).andReturn().getResponse().getContentAsString();
        long id = new com.fasterxml.jackson.databind.ObjectMapper().readTree(res).get("bookingId").asLong();

        mvc.perform(as(get("/api/bookings/" + id), "dave", "USER")).andExpect(status().isOk());
        mvc.perform(as(get("/api/bookings/" + id), "eve", "USER")).andExpect(status().isNotFound());
        mvc.perform(as(get("/api/bookings/" + id), "admin1", "ADMIN")).andExpect(status().isOk());
        mvc.perform(as(get("/api/bookings"), "eve", "USER")).andExpect(status().isForbidden());
    }

    @Test
    void staffSeeAllBookingsAndSummary() throws Exception {
        book("alice", 1, 2, 3);
        book("bob", 1, 1, 0);

        mvc.perform(as(get("/api/bookings"), "admin1", "ADMIN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));

        mvc.perform(as(get("/api/bookings/summary"), "manager", "MANAGER"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalBookings").value(2))
                .andExpect(jsonPath("$.premiumTicketsSold").value(3))
                .andExpect(jsonPath("$.normalTicketsSold").value(3))
                .andExpect(jsonPath("$.totalRevenue").value(120.00))
                .andExpect(jsonPath("$.moviesAvailable").value(8));
    }

    @Test
    void summaryWorksWithNoBookings() throws Exception {
        mvc.perform(as(get("/api/bookings/summary"), "manager", "MANAGER"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalBookings").value(0))
                .andExpect(jsonPath("$.totalRevenue").value(0));
    }

    @Test
    void pricesArePublic() throws Exception {
        mvc.perform(get("/api/bookings/prices"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.premium").value(25.00))
                .andExpect(jsonPath("$.normal").value(15.00));
    }
}
