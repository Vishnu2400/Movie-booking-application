package com.moviebooking.movie;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class MovieServiceIntegrationTest {

    private static final String RRR = """
            {"title":"RRR","genre":"Action","releaseDate":"2022-03-25","durationMinutes":182}
            """;

    @Autowired
    MockMvc mvc;

    @Autowired
    ObjectMapper json;

    private MockHttpServletRequestBuilder admin(MockHttpServletRequestBuilder b) {
        return b.header("X-User-Name", "admin1").header("X-User-Role", "ADMIN");
    }

    private long createMovie(String body) throws Exception {
        String res = mvc.perform(admin(post("/api/movies")).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return json.readTree(res).get("id").asLong();
    }

    @Test
    void adminCanCreateUpdateAndDeleteMovie() throws Exception {
        long id = createMovie(RRR);

        mvc.perform(get("/api/movies/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("RRR"))
                .andExpect(jsonPath("$.durationMinutes").value(182))
                .andExpect(jsonPath("$.posterUrl").doesNotExist());

        mvc.perform(admin(put("/api/movies/" + id)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"RRR (Hindi)\",\"genre\":\"Action\",\"releaseDate\":\"2022-03-25\",\"durationMinutes\":187}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("RRR (Hindi)"));

        mvc.perform(admin(delete("/api/movies/" + id))).andExpect(status().isNoContent());
        mvc.perform(get("/api/movies/" + id)).andExpect(status().isNotFound());
    }

    @Test
    void customersCannotChangeMovies() throws Exception {
        mvc.perform(post("/api/movies").header("X-User-Name", "alice").header("X-User-Role", "USER")
                        .contentType(MediaType.APPLICATION_JSON).content(RRR))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/movies").contentType(MediaType.APPLICATION_JSON).content(RRR))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void invalidMovieIsRejected() throws Exception {
        mvc.perform(admin(post("/api/movies")).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"\",\"genre\":\"Action\",\"durationMinutes\":0}"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/movies/abc")).andExpect(status().isBadRequest());
    }

    @Test
    void searchAndCount() throws Exception {
        createMovie("{\"title\":\"Salaar\",\"genre\":\"Action\",\"releaseDate\":\"2023-12-22\",\"durationMinutes\":175}");
        createMovie("{\"title\":\"Chhichhore\",\"genre\":\"Comedy\",\"releaseDate\":\"2019-09-06\",\"durationMinutes\":143}");

        mvc.perform(get("/api/movies").param("search", "salaar"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].title").value("Salaar"));
        mvc.perform(get("/api/movies").param("genre", "comedy"))
                .andExpect(jsonPath("$[0].title").value("Chhichhore"));
        mvc.perform(get("/api/movies/count")).andExpect(jsonPath("$.count").isNumber());
    }

    @Test
    void posterUploadAndDownload() throws Exception {
        long id = createMovie(RRR);
        byte[] fakePng = {(byte) 0x89, 'P', 'N', 'G', 1, 2, 3};

        mvc.perform(admin(multipart(HttpMethod.PUT, "/api/movies/" + id + "/poster")
                        .file(new MockMultipartFile("file", "poster.png", "image/png", fakePng))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.posterUrl").value("/api/movies/" + id + "/poster"));

        mvc.perform(get("/api/movies/" + id + "/poster"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_PNG))
                .andExpect(content().bytes(fakePng));

        mvc.perform(admin(multipart(HttpMethod.PUT, "/api/movies/" + id + "/poster")
                        .file(new MockMultipartFile("file", "virus.exe", "application/octet-stream", new byte[]{1}))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void posterOfMovieWithoutPosterIs404() throws Exception {
        long id = createMovie(RRR);
        mvc.perform(get("/api/movies/" + id + "/poster")).andExpect(status().isNotFound());
    }
}
