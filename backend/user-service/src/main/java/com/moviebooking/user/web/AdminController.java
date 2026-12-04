package com.moviebooking.user.web;

import com.moviebooking.user.dto.RegisterRequest;
import com.moviebooking.user.dto.UpdateAdminRequest;
import com.moviebooking.user.dto.UserResponse;
import com.moviebooking.user.model.Role;
import com.moviebooking.user.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Manager only: create, view, update and delete admin accounts. */
@RestController
@RequestMapping("/api/admins")
public class AdminController {

    private final UserService userService;

    public AdminController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public List<UserResponse> list(@RequestHeader(CurrentUser.USER_HEADER) String user,
                                   @RequestHeader(CurrentUser.ROLE_HEADER) String role) {
        new CurrentUser(user, role).requireRole("MANAGER");
        return userService.listAdmins().stream().map(UserResponse::from).toList();
    }

    @GetMapping("/{username}")
    public UserResponse get(@RequestHeader(CurrentUser.USER_HEADER) String user,
                            @RequestHeader(CurrentUser.ROLE_HEADER) String role,
                            @PathVariable String username) {
        new CurrentUser(user, role).requireRole("MANAGER");
        return UserResponse.from(userService.getAdmin(username));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse create(@RequestHeader(CurrentUser.USER_HEADER) String user,
                               @RequestHeader(CurrentUser.ROLE_HEADER) String role,
                               @Valid @RequestBody RegisterRequest request) {
        new CurrentUser(user, role).requireRole("MANAGER");
        return UserResponse.from(userService.register(request, Role.ADMIN));
    }

    @PutMapping("/{username}")
    public UserResponse update(@RequestHeader(CurrentUser.USER_HEADER) String user,
                               @RequestHeader(CurrentUser.ROLE_HEADER) String role,
                               @PathVariable String username,
                               @Valid @RequestBody UpdateAdminRequest request) {
        new CurrentUser(user, role).requireRole("MANAGER");
        return UserResponse.from(userService.updateAdmin(username, request));
    }

    @DeleteMapping("/{username}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@RequestHeader(CurrentUser.USER_HEADER) String user,
                       @RequestHeader(CurrentUser.ROLE_HEADER) String role,
                       @PathVariable String username) {
        new CurrentUser(user, role).requireRole("MANAGER");
        userService.deleteAdmin(username);
    }
}
