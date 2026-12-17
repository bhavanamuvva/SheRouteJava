package com.sheroute.service;

import java.util.regex.Pattern;

/**
 * Core Java input validation service for authentication, contacts, and route search.
 */
public final class ValidationService {
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
    private static final Pattern PHONE_PATTERN = Pattern.compile("^[+\\d\\s()-]{7,20}$");

    private ValidationService() {
    }

    public static String validateRegistration(String fullName, String email, String phone, String password, String confirmPassword) {
        String name = safeTrim(fullName);
        String cleanEmail = safeTrim(email).toLowerCase();
        String cleanPhone = safeTrim(phone);
        String pwd = password == null ? "" : password;
        String confirm = confirmPassword == null ? "" : confirmPassword;

        if (name.length() < 2) {
            return "Full name must be at least 2 characters.";
        }
        if (!EMAIL_PATTERN.matcher(cleanEmail).matches()) {
            return "Please enter a valid email address.";
        }
        if (!PHONE_PATTERN.matcher(cleanPhone).matches()) {
            return "Please enter a valid phone number (7-20 digits/symbols).";
        }
        if (pwd.length() < 6) {
            return "Password must be at least 6 characters long.";
        }
        if (!pwd.equals(confirm)) {
            return "Passwords do not match.";
        }
        return null;
    }

    public static String validateLogin(String email, String password) {
        String cleanEmail = safeTrim(email).toLowerCase();
        if (!EMAIL_PATTERN.matcher(cleanEmail).matches()) {
            return "Please enter a valid email address.";
        }
        if (password == null || password.isEmpty()) {
            return "Password is required.";
        }
        return null;
    }

    public static String validateContact(String contactName, String phoneNumber, String relationship) {
        if (safeTrim(contactName).length() < 2) {
            return "Contact name must be at least 2 characters.";
        }
        if (!PHONE_PATTERN.matcher(safeTrim(phoneNumber)).matches()) {
            return "Please enter a valid contact phone number.";
        }
        if (safeTrim(relationship).length() < 2) {
            return "Relationship must be at least 2 characters.";
        }
        return null;
    }

    public static String validateRouteSearch(String startLocation, String destination) {
        String start = safeTrim(startLocation);
        String dest = safeTrim(destination);
        if (start.length() < 2) {
            return "Please enter a valid start location.";
        }
        if (dest.length() < 2) {
            return "Please enter a valid destination.";
        }
        if (start.equalsIgnoreCase(dest)) {
            return "Start location and destination cannot be the same.";
        }
        return null;
    }

    public static String safeTrim(String value) {
        return value == null ? "" : value.trim();
    }
}
