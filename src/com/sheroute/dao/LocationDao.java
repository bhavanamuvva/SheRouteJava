package com.sheroute.dao;

import com.sheroute.db.DatabaseConfig;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;

/**
 * JDBC Data Access Object for the {@code location_sharing} table (Live Travel & Location Sharing).
 */
public class LocationDao {

    public static class LiveSession {
        public final int sharingId;
        public final double latitude;
        public final double longitude;
        public final String status;
        public final String sharedWithContacts;
        public final Timestamp updatedAt;

        public LiveSession(int sharingId, double latitude, double longitude, String status,
                           String sharedWithContacts, Timestamp updatedAt) {
            this.sharingId = sharingId;
            this.latitude = latitude;
            this.longitude = longitude;
            this.status = status;
            this.sharedWithContacts = sharedWithContacts;
            this.updatedAt = updatedAt;
        }
    }

    public void startTravel(int userId, double latitude, double longitude, String sharedWithContacts) throws SQLException {
        stopTravel(userId);
        String sql = "INSERT INTO location_sharing (user_id, latitude, longitude, sharing_status, shared_with_contacts) "
                + "VALUES (?, ?, ?, 'active', ?)";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            stmt.setDouble(2, latitude);
            stmt.setDouble(3, longitude);
            stmt.setString(4, sharedWithContacts);
            stmt.executeUpdate();
        }
    }

    public void updateLiveCoordinates(int userId, double latitude, double longitude) throws SQLException {
        String sql = "UPDATE location_sharing SET latitude = ?, longitude = ?, updated_at = CURRENT_TIMESTAMP "
                + "WHERE user_id = ? AND sharing_status = 'active'";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setDouble(1, latitude);
            stmt.setDouble(2, longitude);
            stmt.setInt(3, userId);
            stmt.executeUpdate();
        }
    }

    public void stopTravel(int userId) throws SQLException {
        String sql = "UPDATE location_sharing SET sharing_status = 'stopped', updated_at = CURRENT_TIMESTAMP "
                + "WHERE user_id = ? AND sharing_status = 'active'";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            stmt.executeUpdate();
        }
    }

    public LiveSession getActiveSession(int userId) throws SQLException {
        String sql = "SELECT sharing_id, latitude, longitude, sharing_status, shared_with_contacts, updated_at "
                + "FROM location_sharing WHERE user_id = ? AND sharing_status = 'active' "
                + "ORDER BY updated_at DESC LIMIT 1";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return new LiveSession(
                            rs.getInt("sharing_id"),
                            rs.getDouble("latitude"),
                            rs.getDouble("longitude"),
                            rs.getString("sharing_status"),
                            rs.getString("shared_with_contacts"),
                            rs.getTimestamp("updated_at")
                    );
                }
                return null;
            }
        }
    }
}
