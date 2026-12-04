package com.moviebooking.user.web;

import com.moviebooking.user.dto.ChangePasswordRequest;
import com.moviebooking.user.dto.MessageResponse;
import com.moviebooking.user.dto.UserResponse;
import com.moviebooking.user.service.UserService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Endpoints for the logged-in person, whatever their role. */
@RestController
@RequestMapping("/api/users/me")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public UserResponse me(@RequestHeader(CurrentUser.USER_HEADER) String username) {
        return UserResponse.from(userService.get(username));
    }

    @PutMapping("/password")
    public MessageResponse changePassword(@RequestHeader(CurrentUser.USER_HEADER) String username,
                                          @Valid @RequestBody ChangePasswordRequest request) {
        userService.changePassword(username, request);
        return new MessageResponse("Password changed");
    }
}
