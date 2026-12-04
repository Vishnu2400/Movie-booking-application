package com.moviebooking.user.web;

import com.moviebooking.user.dto.ForgotPasswordRequest;
import com.moviebooking.user.dto.LoginRequest;
import com.moviebooking.user.dto.LoginResponse;
import com.moviebooking.user.dto.MessageResponse;
import com.moviebooking.user.dto.RegisterRequest;
import com.moviebooking.user.dto.UserResponse;
import com.moviebooking.user.model.Role;
import com.moviebooking.user.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Public endpoints: no token needed. */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UserService userService;

    public AuthController(UserService userService) {
        this.userService = userService;
    }

    /** Customer sign up. Always creates a USER account. */
    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse register(@Valid @RequestBody RegisterRequest request) {
        return UserResponse.from(userService.register(request, Role.USER));
    }

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        return userService.login(request);
    }

    @PostMapping("/forgot-password")
    public MessageResponse forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        userService.resetForgottenPassword(request);
        return new MessageResponse("Password updated. You can log in with the new password now.");
    }
}
