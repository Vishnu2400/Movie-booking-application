package com.moviebooking.user;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class UserServiceIntegrationTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    ObjectMapper json;

    private MockHttpServletRequestBuilder asUser(MockHttpServletRequestBuilder b, String user, String role) {
        return b.header("X-User-Name", user).header("X-User-Role", role);
    }

    private void register(String username, String email, String password) throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"%s","email":"%s","password":"%s","fullName":"Test Person"}
                                """.formatted(username, email, password)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("USER"))
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    private String loginBody(String username, String password, String role) {
        return role == null
                ? "{\"username\":\"%s\",\"password\":\"%s\"}".formatted(username, password)
                : "{\"username\":\"%s\",\"password\":\"%s\",\"role\":\"%s\"}".formatted(username, password, role);
    }

    @Test
    void signUpThenLoginGivesTokenWithRole() throws Exception {
        register("alice", "alice@example.com", "secret123");

        String body = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody("alice", "secret123", "USER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("USER"))
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andReturn().getResponse().getContentAsString();
        JsonNode node = json.readTree(body);
        // A JWT has three parts separated by dots.
        org.assertj.core.api.Assertions.assertThat(node.get("token").asText().split("\\.")).hasSize(3);

        mvc.perform(asUser(get("/api/users/me"), "alice", "USER"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("alice@example.com"));
    }

    @Test
    void loginFailsForWrongPasswordOrWrongRole() throws Exception {
        register("bob", "bob@example.com", "secret123");
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody("bob", "wrong-password", null)))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody("bob", "secret123", "ADMIN")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void duplicateUsernameOrEmailIsRejected() throws Exception {
        register("carol", "carol@example.com", "secret123");
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"carol\",\"email\":\"other@example.com\",\"password\":\"secret123\",\"fullName\":\"C\"}"))
                .andExpect(status().isConflict());
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"carol2\",\"email\":\"CAROL@example.com\",\"password\":\"secret123\",\"fullName\":\"C\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void badSignUpDataGivesClearError() throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"x\",\"email\":\"not-an-email\",\"password\":\"1\",\"fullName\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").isNotEmpty());
    }

    @Test
    void forgotPasswordNeedsMatchingEmail() throws Exception {
        register("dave", "dave@example.com", "secret123");
        mvc.perform(post("/api/auth/forgot-password").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"dave\",\"email\":\"someone@else.com\",\"newPassword\":\"newpass123\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/auth/forgot-password").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"dave\",\"email\":\"dave@example.com\",\"newPassword\":\"newpass123\"}"))
                .andExpect(status().isOk());
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody("dave", "newpass123", null)))
                .andExpect(status().isOk());
    }

    @Test
    void changePasswordChecksCurrentPassword() throws Exception {
        register("erin", "erin@example.com", "secret123");
        mvc.perform(asUser(put("/api/users/me/password"), "erin", "USER").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"currentPassword\":\"nope\",\"newPassword\":\"newpass123\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(asUser(put("/api/users/me/password"), "erin", "USER").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"currentPassword\":\"secret123\",\"newPassword\":\"newpass123\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void seededManagerCanLogIn() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody("manager", "manager123", "MANAGER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("MANAGER"));
    }

    @Test
    void onlyManagerCanManageAdmins() throws Exception {
        String admin = "{\"username\":\"admin1\",\"email\":\"admin1@example.com\",\"password\":\"adminpass\",\"fullName\":\"Admin One\"}";

        mvc.perform(asUser(post("/api/admins"), "someone", "USER").contentType(MediaType.APPLICATION_JSON).content(admin))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/admins").contentType(MediaType.APPLICATION_JSON).content(admin))
                .andExpect(status().isUnauthorized());

        mvc.perform(asUser(post("/api/admins"), "manager", "MANAGER").contentType(MediaType.APPLICATION_JSON).content(admin))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("ADMIN"));

        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody("admin1", "adminpass", "ADMIN")))
                .andExpect(status().isOk());

        mvc.perform(asUser(put("/api/admins/admin1"), "manager", "MANAGER").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"admin1@new.com\",\"fullName\":\"Admin Renamed\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Admin Renamed"));
        // Password was left out, so the old one still works.
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody("admin1", "adminpass", null)))
                .andExpect(status().isOk());

        mvc.perform(asUser(get("/api/admins"), "manager", "MANAGER"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].username").value(hasItem("admin1")))
                .andExpect(jsonPath("$[*].username").value(not(hasItem("manager"))));

        mvc.perform(asUser(delete("/api/admins/admin1"), "manager", "MANAGER"))
                .andExpect(status().isNoContent());
        mvc.perform(asUser(get("/api/admins/admin1"), "manager", "MANAGER"))
                .andExpect(status().isNotFound());
    }

    @Test
    void managerCannotDeleteACustomerThroughAdminEndpoint() throws Exception {
        register("frank", "frank@example.com", "secret123");
        mvc.perform(asUser(delete("/api/admins/frank"), "manager", "MANAGER"))
                .andExpect(status().isNotFound());
    }
}
