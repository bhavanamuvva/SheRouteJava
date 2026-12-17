package com.sheroute.service;

import com.sheroute.dao.UserDao;
import com.sheroute.model.User;

import java.sql.SQLException;
import java.util.Locale;

/**
 * Core Java authentication service coordinating input validation,
 * password hashing/verification, and JDBC user persistence.
 */
public class AuthService {
    private final UserDao userDao;

    public AuthService(UserDao userDao) {
        this.userDao = userDao;
    }

    public User login(String email, String password) throws AuthException {
        String error = ValidationService.validateLogin(email, password);
        if (error != null) {
            throw new AuthException(error);
        }

        String normalizedEmail = ValidationService.safeTrim(email).toLowerCase(Locale.ROOT);
        try {
            User user = userDao.findByEmail(normalizedEmail);
            if (user == null || !PasswordUtils.verifyPassword(password, user.getPasswordHash())) {
                throw new AuthException("Invalid email or password.");
            }
            return user;
        } catch (SQLException e) {
            throw new AuthException("Database error during login: " + e.getMessage(), e);
        }
    }

    public User register(String fullName, String email, String phone, String password, String confirmPassword) throws AuthException {
        String error = ValidationService.validateRegistration(fullName, email, phone, password, confirmPassword);
        if (error != null) {
            throw new AuthException(error);
        }

        String normalizedEmail = ValidationService.safeTrim(email).toLowerCase(Locale.ROOT);
        try {
            if (userDao.findByEmail(normalizedEmail) != null) {
                throw new AuthException("An account with this email already exists.");
            }
            String hash = PasswordUtils.hashPassword(password);
            return userDao.createUser(
                    ValidationService.safeTrim(fullName),
                    normalizedEmail,
                    ValidationService.safeTrim(phone),
                    hash
            );
        } catch (SQLException e) {
            throw new AuthException("Database error during registration: " + e.getMessage(), e);
        }
    }

    public static class AuthException extends Exception {
        public AuthException(String message) {
            super(message);
        }

        public AuthException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
