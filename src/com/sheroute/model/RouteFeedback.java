package com.sheroute.model;

import java.sql.Timestamp;

/**
 * Represents community route feedback stored in the MySQL {@code route_feedback} table.
 */
public class RouteFeedback {
    private int feedbackId;
    private int userId;
    private String routeId;
    private String routeName;
    private int routeRating;
    private String experienceSummary;
    private String brokenStreetlights; // none, some, many
    private boolean hasRouteProblem;
    private String problemDetails;
    private Timestamp createdAt;

    public RouteFeedback() {
    }

    public int getFeedbackId() {
        return feedbackId;
    }

    public void setFeedbackId(int feedbackId) {
        this.feedbackId = feedbackId;
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public String getRouteId() {
        return routeId;
    }

    public void setRouteId(String routeId) {
        this.routeId = routeId;
    }

    public String getRouteName() {
        return routeName;
    }

    public void setRouteName(String routeName) {
        this.routeName = routeName;
    }

    public int getRouteRating() {
        return routeRating;
    }

    public void setRouteRating(int routeRating) {
        this.routeRating = routeRating;
    }

    public String getExperienceSummary() {
        return experienceSummary;
    }

    public void setExperienceSummary(String experienceSummary) {
        this.experienceSummary = experienceSummary;
    }

    public String getBrokenStreetlights() {
        return brokenStreetlights;
    }

    public void setBrokenStreetlights(String brokenStreetlights) {
        this.brokenStreetlights = brokenStreetlights;
    }

    public boolean isHasRouteProblem() {
        return hasRouteProblem;
    }

    public void setHasRouteProblem(boolean hasRouteProblem) {
        this.hasRouteProblem = hasRouteProblem;
    }

    public String getProblemDetails() {
        return problemDetails;
    }

    public void setProblemDetails(String problemDetails) {
        this.problemDetails = problemDetails;
    }

    public Timestamp getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Timestamp createdAt) {
        this.createdAt = createdAt;
    }
}
