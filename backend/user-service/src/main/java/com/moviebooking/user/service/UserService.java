package com.moviebooking.user.service;

import com.moviebooking.user.dto.ChangePasswordRequest;
import com.moviebooking.user.dto.ForgotPasswordRequest;
import com.moviebooking.user.dto.LoginRequest;
import com.moviebooking.user.dto.LoginResponse;
import com.moviebooking.user.dto.RegisterRequest;
import com.moviebooking.user.dto.UpdateAdminRequest;
import com.moviebooking.user.error.ApiException;
import com.moviebooking.user.model.Role;
import com.moviebooking.user.model.UserAccount;
import com.moviebooking.user.repository.UserRepository;
import com.moviebooking.user.security.JwtService;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class UserService {

    private final UserRepository repository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public UserService(UserRepository repository, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional
    public UserAccount register(RegisterRequest request, Role role) {
        String username = request.username().trim();
        if (repository.existsById(username)) {
            throw new ApiException(HttpStatus.CONFLICT, "Username '" + username + "' is already taken");
        }
        if (repository.existsByEmailIgnoreCase(request.email().trim())) {
            throw new ApiException(HttpStatus.CONFLICT, "An account with this email already exists");
        }
        UserAccount user = new UserAccount(username, request.email().trim(),
                passwordEncoder.encode(request.password()), request.fullName().trim(), role);
        return repository.save(user);
    }

    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {
        UserAccount user = repository.findById(request.username().trim())
                .filter(u -> passwordEncoder.matches(request.password(), u.getPasswordHash()))
                .filter(u -> request.role() == null || request.role() == u.getRole())
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid username, password or role"));
        return new LoginResponse(jwtService.createToken(user), "Bearer", jwtService.getExpirationSeconds(),
                user.getUsername(), user.getFullName(), user.getRole());
    }

    @Transactional(readOnly = true)
    public UserAccount get(String username) {
        return repository.findById(username)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User '" + username + "' not found"));
    }

    @Transactional
    public void changePassword(String username, ChangePasswordRequest request) {
        UserAccount user = get(username);
        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Current password is wrong");
        }
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
    }

    @Transactional
    public void resetForgottenPassword(ForgotPasswordRequest request) {
        UserAccount user = repository.findById(request.username().trim())
                .filter(u -> u.getEmail().equalsIgnoreCase(request.email().trim()))
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Username and email do not match"));
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
    }

    // ----- Admin accounts (used by the manager) -----

    @Transactional(readOnly = true)
    public List<UserAccount> listAdmins() {
        return repository.findByRoleOrderByUsernameAsc(Role.ADMIN);
    }

    @Transactional(readOnly = true)
    public UserAccount getAdmin(String username) {
        UserAccount user = get(username);
        if (user.getRole() != Role.ADMIN) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Admin '" + username + "' not found");
        }
        return user;
    }

    @Transactional
    public UserAccount updateAdmin(String username, UpdateAdminRequest request) {
        UserAccount admin = getAdmin(username);
        String email = request.email().trim();
        if (!admin.getEmail().equalsIgnoreCase(email) && repository.existsByEmailIgnoreCase(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "An account with this email already exists");
        }
        admin.setEmail(email);
        admin.setFullName(request.fullName().trim());
        if (request.password() != null && !request.password().isBlank()) {
            admin.setPasswordHash(passwordEncoder.encode(request.password()));
        }
        return admin;
    }

    @Transactional
    public void deleteAdmin(String username) {
        repository.delete(getAdmin(username));
    }
}
