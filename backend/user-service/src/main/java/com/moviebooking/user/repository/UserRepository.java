package com.moviebooking.user.repository;

import com.moviebooking.user.model.Role;
import com.moviebooking.user.model.UserAccount;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface UserRepository extends JpaRepository<UserAccount, String> {

    boolean existsByEmailIgnoreCase(String email);

    List<UserAccount> findByRoleOrderByUsernameAsc(Role role);
}
