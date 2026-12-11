package com.devtrack.dao;

import com.devtrack.model.User;
import com.devtrack.model.enums.Role;

import java.util.List;
import java.util.Optional;

/**
 * Data access operations for user accounts.
 */
public interface UserDao {

    User create(User user);

    Optional<User> findById(long id);

    Optional<User> findByUsername(String username);

    Optional<User> findByEmail(String email);

    List<User> findAll();

    List<User> findActiveByRole(Role role);

    boolean update(User user);

    boolean updateActiveStatus(long userId, boolean active);

    long countUsers();
}
