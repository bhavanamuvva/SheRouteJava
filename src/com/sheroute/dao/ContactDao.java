package com.sheroute.dao;

import com.sheroute.db.DatabaseConfig;
import com.sheroute.model.EmergencyContact;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * JDBC Data Access Object for the {@code emergency_contacts} table.
 */
public class ContactDao {

    public List<EmergencyContact> findByUserId(int userId) throws SQLException {
        String sql = "SELECT contact_id, user_id, contact_name, phone_number, relationship, created_at "
                + "FROM emergency_contacts WHERE user_id = ? ORDER BY created_at DESC";
        List<EmergencyContact> contacts = new ArrayList<>();
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    contacts.add(new EmergencyContact(
                            rs.getInt("contact_id"),
                            rs.getInt("user_id"),
                            rs.getString("contact_name"),
                            rs.getString("phone_number"),
                            rs.getString("relationship"),
                            rs.getTimestamp("created_at")
                    ));
                }
            }
        }
        return contacts;
    }

    public int countByUserId(int userId) throws SQLException {
        String sql = "SELECT COUNT(*) AS total FROM emergency_contacts WHERE user_id = ?";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() ? rs.getInt("total") : 0;
            }
        }
    }

    public EmergencyContact addContact(int userId, String contactName, String phoneNumber, String relationship) throws SQLException {
        String sql = "INSERT INTO emergency_contacts (user_id, contact_name, phone_number, relationship) VALUES (?, ?, ?, ?)";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setInt(1, userId);
            stmt.setString(2, contactName);
            stmt.setString(3, phoneNumber);
            stmt.setString(4, relationship);
            stmt.executeUpdate();

            int id = 0;
            try (ResultSet keys = stmt.getGeneratedKeys()) {
                if (keys.next()) {
                    id = keys.getInt(1);
                }
            }
            return new EmergencyContact(id, userId, contactName, phoneNumber, relationship, null);
        }
    }

    public boolean updateContact(int contactId, int userId, String contactName, String phoneNumber, String relationship) throws SQLException {
        String sql = "UPDATE emergency_contacts SET contact_name = ?, phone_number = ?, relationship = ? "
                + "WHERE contact_id = ? AND user_id = ?";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, contactName);
            stmt.setString(2, phoneNumber);
            stmt.setString(3, relationship);
            stmt.setInt(4, contactId);
            stmt.setInt(5, userId);
            return stmt.executeUpdate() > 0;
        }
    }

    public boolean deleteContact(int contactId, int userId) throws SQLException {
        String sql = "DELETE FROM emergency_contacts WHERE contact_id = ? AND user_id = ?";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, contactId);
            stmt.setInt(2, userId);
            return stmt.executeUpdate() > 0;
        }
    }
}
