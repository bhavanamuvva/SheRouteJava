package com.sheroute.dao;

import com.sheroute.db.DatabaseConfig;
import com.sheroute.model.Journey;
import com.sheroute.model.RouteSafetyData;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * JDBC Data Access Object for {@code route_safety_data}, {@code journeys}, and {@code sos_logs}.
 */
public class RouteDao {

    public List<RouteSafetyData> findRouteSafetyData(String keywordFilter) throws SQLException {
        String trimmed = keywordFilter == null ? "" : keywordFilter.trim();
        boolean hasFilter = !trimmed.isEmpty();

        String sql = hasFilter
                ? "SELECT safety_id, route_id, route_name, lighting_information, lighting_score, reported_concerns, "
                  + "concern_summary, nearby_police_stations, nearby_hospitals, public_facilities, data_source_label, updated_at "
                  + "FROM route_safety_data "
                  + "WHERE LOWER(route_name) LIKE ? OR LOWER(lighting_information) LIKE ? OR LOWER(concern_summary) LIKE ? "
                  + "ORDER BY lighting_score DESC"
                : "SELECT safety_id, route_id, route_name, lighting_information, lighting_score, reported_concerns, "
                  + "concern_summary, nearby_police_stations, nearby_hospitals, public_facilities, data_source_label, updated_at "
                  + "FROM route_safety_data ORDER BY lighting_score DESC";

        List<RouteSafetyData> list = new ArrayList<>();
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            if (hasFilter) {
                String pattern = "%" + trimmed.toLowerCase() + "%";
                stmt.setString(1, pattern);
                stmt.setString(2, pattern);
                stmt.setString(3, pattern);
            }
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    RouteSafetyData item = new RouteSafetyData();
                    item.setSafetyId(rs.getInt("safety_id"));
                    item.setRouteId(rs.getString("route_id"));
                    item.setRouteName(rs.getString("route_name"));
                    item.setLightingInformation(rs.getString("lighting_information"));
                    item.setLightingScore(rs.getInt("lighting_score"));
                    item.setReportedConcerns(rs.getInt("reported_concerns"));
                    item.setConcernSummary(rs.getString("concern_summary"));
                    item.setNearbyPoliceStations(rs.getInt("nearby_police_stations"));
                    item.setNearbyHospitals(rs.getInt("nearby_hospitals"));
                    item.setPublicFacilities(rs.getInt("public_facilities"));
                    item.setDataSourceLabel(rs.getString("data_source_label"));
                    item.setUpdatedAt(rs.getTimestamp("updated_at"));
                    list.add(item);
                }
            }
        }
        return list;
    }

    public int countMonitoredRoutes() throws SQLException {
        String sql = "SELECT COUNT(*) AS total FROM route_safety_data";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            return rs.next() ? rs.getInt("total") : 0;
        }
    }

    public void saveJourney(int userId, String startLocation, String destination, double distanceKm, int estimatedTimeMin, String selectedRoute) throws SQLException {
        String sql = "INSERT INTO journeys (user_id, start_location, destination, distance, estimated_time, selected_route) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            stmt.setString(2, startLocation);
            stmt.setString(3, destination);
            stmt.setDouble(4, distanceKm);
            stmt.setInt(5, estimatedTimeMin);
            stmt.setString(6, selectedRoute);
            stmt.executeUpdate();
        }
    }

    public List<Journey> findRecentJourneys(int userId, int limit) throws SQLException {
        String sql = "SELECT journey_id, user_id, start_location, destination, distance, estimated_time, selected_route, created_at "
                + "FROM journeys WHERE user_id = ? ORDER BY created_at DESC LIMIT ?";
        List<Journey> journeys = new ArrayList<>();
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            stmt.setInt(2, limit);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    Journey journey = new Journey();
                    journey.setJourneyId(rs.getInt("journey_id"));
                    journey.setUserId(rs.getInt("user_id"));
                    journey.setStartLocation(rs.getString("start_location"));
                    journey.setDestination(rs.getString("destination"));
                    journey.setDistanceKm(rs.getDouble("distance"));
                    journey.setEstimatedTimeMin(rs.getInt("estimated_time"));
                    journey.setSelectedRoute(rs.getString("selected_route"));
                    journey.setCreatedAt(rs.getTimestamp("created_at"));
                    journeys.add(journey);
                }
            }
        }
        return journeys;
    }

    public int countJourneysByUserId(int userId) throws SQLException {
        String sql = "SELECT COUNT(*) AS total FROM journeys WHERE user_id = ?";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() ? rs.getInt("total") : 0;
            }
        }
    }

    public void logSimulatedSos(int userId, String note, int notifiedContactsCount) throws SQLException {
        logSimulatedSos(userId, null, null, note, notifiedContactsCount);
    }

    public void logSimulatedSos(int userId, Double latitude, Double longitude, String note, int notifiedContactsCount) throws SQLException {
        String sql = "INSERT INTO sos_logs (user_id, latitude, longitude, note, notified_contacts_count, status) "
                + "VALUES (?, ?, ?, ?, ?, 'simulated_alert')";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            if (latitude != null) {
                stmt.setDouble(2, latitude);
            } else {
                stmt.setNull(2, java.sql.Types.DECIMAL);
            }
            if (longitude != null) {
                stmt.setDouble(3, longitude);
            } else {
                stmt.setNull(3, java.sql.Types.DECIMAL);
            }
            stmt.setString(4, note);
            stmt.setInt(5, notifiedContactsCount);
            stmt.executeUpdate();
        }
    }

    public List<String[]> findRecentSosLogs(int userId, int limit) throws SQLException {
        String sql = "SELECT sos_id, latitude, longitude, note, notified_contacts_count, status, created_at "
                + "FROM sos_logs WHERE user_id = ? ORDER BY created_at DESC LIMIT ?";
        List<String[]> rows = new ArrayList<>();
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            stmt.setInt(2, limit);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    String lat = rs.getObject("latitude") != null ? rs.getString("latitude") : "-";
                    String lng = rs.getObject("longitude") != null ? rs.getString("longitude") : "-";
                    rows.add(new String[]{
                            String.valueOf(rs.getInt("sos_id")),
                            lat + ", " + lng,
                            rs.getString("note") != null ? rs.getString("note") : "",
                            String.valueOf(rs.getInt("notified_contacts_count")),
                            rs.getString("status"),
                            String.valueOf(rs.getTimestamp("created_at"))
                    });
                }
            }
        }
        return rows;
    }
}
