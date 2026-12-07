package com.example.demo.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.demo.model.AccountStatus;
import com.example.demo.model.Role;
import com.example.demo.model.User;

public interface UserRepository extends JpaRepository<User, Long> {

	/**
	 * Este método hace:
	 * SELECT * FROM users WHERE username = ?
	 */
    Optional<User> findByUsername(String username);

    boolean existsByUsername(String username);

    boolean existsByEmail(String email);

    List<User> findByRole(Role role);

    List<User> findByRoleAndAccountStatus(Role role, AccountStatus accountStatus);
}