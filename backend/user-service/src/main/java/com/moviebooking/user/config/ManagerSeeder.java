package com.moviebooking.user.config;

import com.moviebooking.user.model.Role;
import com.moviebooking.user.model.UserAccount;
import com.moviebooking.user.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/**
 * Nobody can sign up as a manager, so the first manager account is created at start-up
 * from settings (MANAGER_USERNAME, MANAGER_PASSWORD, MANAGER_EMAIL). Skipped if it already exists.
 * Runs before the web server opens, so nobody can try to log in before the account exists.
 */
@Component
public class ManagerSeeder implements SmartInitializingSingleton {

    private static final Logger log = LoggerFactory.getLogger(ManagerSeeder.class);

    private final UserRepository repository;
    private final PasswordEncoder passwordEncoder;
    private final String username;
    private final String password;
    private final String email;

    public ManagerSeeder(UserRepository repository, PasswordEncoder passwordEncoder,
                         @Value("${app.seed.manager.username:}") String username,
                         @Value("${app.seed.manager.password:}") String password,
                         @Value("${app.seed.manager.email:}") String email) {
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
        this.username = username;
        this.password = password;
        this.email = email;
    }

    @Override
    public void afterSingletonsInstantiated() {
        if (!StringUtils.hasText(username) || !StringUtils.hasText(password) || !StringUtils.hasText(email)) {
            log.info("No manager seed settings given, skipping manager account creation");
            return;
        }
        if (repository.existsById(username)) {
            return;
        }
        repository.save(new UserAccount(username, email, passwordEncoder.encode(password), "Manager", Role.MANAGER));
        log.info("Created manager account '{}'", username);
    }
}
