package com.devtrack.service;

import com.devtrack.dao.UserDao;
import com.devtrack.exception.AuthenticationException;
import com.devtrack.model.User;
import com.devtrack.util.InputValidator;
import com.devtrack.util.PasswordHasher;

/**
 * Handles user authentication and active session management.
 */
public class AuthService {

    private final UserDao userDao;
    private User currentUser;

    public AuthService(UserDao userDao) {
        this.userDao = userDao;
    }

    /**
     * Authenticates a user using BCrypt password verification.
     */
    public User login(String username, String plainPassword) {
        String cleanUsername = InputValidator.requireNonBlank(username, "Username", 50);
        if (plainPassword == null || plainPassword.isBlank()) {
            throw new AuthenticationException("Username and password are required.");
        }

        User user = userDao.findByUsername(cleanUsername)
                .orElseThrow(() -> new AuthenticationException("Invalid username or password."));

        if (!user.isActive()) {
            throw new AuthenticationException("Account is deactivated. Contact an administrator.");
        }

        if (!PasswordHasher.matches(plainPassword, user.getPasswordHash())) {
            throw new AuthenticationException("Invalid username or password.");
        }

        this.currentUser = user;
        return user;
    }

    public void logout() {
        this.currentUser = null;
    }

    public User getCurrentUser() {
        return currentUser;
    }

    public boolean isLoggedIn() {
        return currentUser != null;
    }
}
