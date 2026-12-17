package com.sheroute.dao;

import com.sheroute.db.DatabaseConfig;
import com.sheroute.model.RouteFeedback;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * JDBC Data Access Object for the {@code route_feedback} table.
 */
public class FeedbackDao {

    public static class FeedbackStats {
        public final int brokenStreetlightReports;
        public final int problemReports;

        public FeedbackStats(int brokenStreetlightReports, int problemReports) {
            this.brokenStreetlightReports = brokenStreetlightReports;
            this.problemReports = problemReports;
        }
    }

    public void submitFeedback(RouteFeedback fb) throws SQLException {
        String sql = "INSERT INTO route_feedback "
                + "(user_id, route_id, route_name, route_rating, experience_summary, broken_streetlights, has_route_problem, problem_details) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, fb.getUserId());
            stmt.setString(2, fb.getRouteId());
            stmt.setString(3, fb.getRouteName());
            stmt.setInt(4, fb.getRouteRating());
            stmt.setString(5, fb.getExperienceSummary());
            stmt.setString(6, fb.getBrokenStreetlights());
            stmt.setBoolean(7, fb.isHasRouteProblem());
            stmt.setString(8, fb.getProblemDetails());
            stmt.executeUpdate();
        }
    }

    public List<RouteFeedback> findRecentFeedback(int limit) throws SQLException {
        String sql = "SELECT feedback_id, user_id, route_id, route_name, route_rating, experience_summary, "
                + "broken_streetlights, has_route_problem, problem_details, created_at "
                + "FROM route_feedback ORDER BY created_at DESC LIMIT ?";
        List<RouteFeedback> list = new ArrayList<>();
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, limit);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    RouteFeedback fb = new RouteFeedback();
                    fb.setFeedbackId(rs.getInt("feedback_id"));
                    fb.setUserId(rs.getInt("user_id"));
                    fb.setRouteId(rs.getString("route_id"));
                    fb.setRouteName(rs.getString("route_name"));
                    fb.setRouteRating(rs.getInt("route_rating"));
                    fb.setExperienceSummary(rs.getString("experience_summary"));
                    fb.setBrokenStreetlights(rs.getString("broken_streetlights"));
                    fb.setHasRouteProblem(rs.getBoolean("has_route_problem"));
                    fb.setProblemDetails(rs.getString("problem_details"));
                    fb.setCreatedAt(rs.getTimestamp("created_at"));
                    list.add(fb);
                }
            }
        }
        return list;
    }

    public Map<String, FeedbackStats> getAggregatedStatsByRoute() throws SQLException {
        String sql = "SELECT route_id, "
                + "SUM(CASE WHEN broken_streetlights IN ('some', 'many') THEN 1 ELSE 0 END) AS broken_count, "
                + "SUM(CASE WHEN has_route_problem = TRUE THEN 1 ELSE 0 END) AS problem_count "
                + "FROM route_feedback GROUP BY route_id";
        Map<String, FeedbackStats> map = new HashMap<>();
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                map.put(
                        rs.getString("route_id"),
                        new FeedbackStats(rs.getInt("broken_count"), rs.getInt("problem_count"))
                );
            }
        }
        return map;
    }
}
