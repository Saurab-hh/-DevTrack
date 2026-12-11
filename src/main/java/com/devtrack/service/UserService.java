package com.devtrack.service;

import com.devtrack.dao.UserDao;
import com.devtrack.exception.EntityNotFoundException;
import com.devtrack.exception.ValidationException;
import com.devtrack.model.User;
import com.devtrack.model.enums.Role;
import com.devtrack.util.InputValidator;
import com.devtrack.util.PasswordHasher;

import java.util.List;

/**
 * User administration and lookup service.
 */
public class UserService {

    private final UserDao userDao;
    private final AuthorizationService authz;

    public UserService(UserDao userDao, AuthorizationService authz) {
        this.userDao = userDao;
        this.authz = authz;
    }

    /**
     * Creates a new user account. Restricted to Admins unless bootstrapping the very first user.
     */
    public User createUser(User actor, String username, String email, String fullName, String plainPassword, Role role) {
        if (userDao.countUsers() > 0) {
            authz.requireAdmin(actor);
        }

        String validUsername = InputValidator.validateUsername(username);
        String validEmail = InputValidator.validateEmail(email);
        String validName = InputValidator.requireNonBlank(fullName, "Full name", 100);
        Role validRole = InputValidator.requireNonNull(role, "Role");

        if (userDao.findByUsername(validUsername).isPresent()) {
            throw new ValidationException("Username '" + validUsername + "' is already taken.");
        }
        if (userDao.findByEmail(validEmail).isPresent()) {
            throw new ValidationException("Email '" + validEmail + "' is already registered.");
        }

        User user = new User();
        user.setUsername(validUsername);
        user.setEmail(validEmail);
        user.setFullName(validName);
        user.setPasswordHash(PasswordHasher.hash(plainPassword));
        user.setRole(validRole);
        user.setActive(true);
        return userDao.create(user);
    }

    public User updateUser(User actor, long userId, String email, String fullName, Role role, boolean active) {
        authz.requireAdmin(actor);
        User existing = userDao.findById(userId)
                .orElseThrow(() -> new EntityNotFoundException("User not found."));

        if (actor.getId() == userId && !active) {
            throw new ValidationException("You cannot deactivate your own active admin account.");
        }

        String validEmail = InputValidator.validateEmail(email);
        String validName = InputValidator.requireNonBlank(fullName, "Full name", 100);
        Role validRole = InputValidator.requireNonNull(role, "Role");

        userDao.findByEmail(validEmail).ifPresent(other -> {
            if (other.getId() != userId) {
                throw new ValidationException("Email '" + validEmail + "' is already used by another user.");
            }
        });

        existing.setEmail(validEmail);
        existing.setFullName(validName);
        existing.setRole(validRole);
        existing.setActive(active);
        userDao.update(existing);
        return existing;
    }

    public List<User> getAllUsers(User actor) {
        authz.requireAdmin(actor);
        return userDao.findAll();
    }

    public List<User> getActiveDevelopers(User actor) {
        authz.requireAuthenticated(actor);
        return userDao.findActiveByRole(Role.DEVELOPER);
    }

    public boolean hasAnyUsers() {
        return userDao.countUsers() > 0;
    }
}
