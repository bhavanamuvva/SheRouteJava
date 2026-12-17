package com.sheroute.dao;

import com.sheroute.db.DatabaseConfig;
import com.sheroute.model.User;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * JDBC Data Access Object for the {@code users} table.
 */
public class UserDao {

    public User findByEmail(String email) throws SQLException {
        String sql = "SELECT user_id, full_name, email, phone, password, created_at FROM users WHERE email = ? LIMIT 1";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, email);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return new User(
                            rs.getInt("user_id"),
                            rs.getString("full_name"),
                            rs.getString("email"),
                            rs.getString("phone"),
                            rs.getString("password"),
                            rs.getTimestamp("created_at")
                    );
                }
                return null;
            }
        }
    }

    public User createUser(String fullName, String email, String phone, String passwordHash) throws SQLException {
        String sql = "INSERT INTO users (full_name, email, phone, password) VALUES (?, ?, ?, ?)";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setString(1, fullName);
            stmt.setString(2, email);
            stmt.setString(3, phone);
            stmt.setString(4, passwordHash);
            stmt.executeUpdate();

            try (ResultSet keys = stmt.getGeneratedKeys()) {
                if (keys.next()) {
                    int userId = keys.getInt(1);
                    return new User(userId, fullName, email, phone, passwordHash, null);
                }
            }
            return findByEmail(email);
        }
    }
}
