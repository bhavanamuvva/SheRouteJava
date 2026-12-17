package com.sheroute.model;

import java.util.Collections;
import java.util.List;

/**
 * Holds a route's safety data together with Core Java computed distance, travel time,
 * route waypoints, and weighted safety score breakdown for side-by-side comparison.
 */
public class RouteComparisonResult {
    private final RouteSafetyData safetyData;
    private final double distanceKm;
    private final int estimatedMinutes;
    private final double lightingComponent;
    private final double concernComponent;
    private final double emergencyAccessComponent;
    private final double publicPlacesComponent;
    private final double indicativeScore;
    private final String ratingLabel;
    private final List<double[]> waypoints;
    private final String geometrySource;
    private boolean recommended;

    public RouteComparisonResult(
            RouteSafetyData safetyData,
            double distanceKm,
            int estimatedMinutes,
            double lightingComponent,
            double concernComponent,
            double emergencyAccessComponent,
            double publicPlacesComponent,
            double indicativeScore,
            String ratingLabel,
            List<double[]> waypoints,
            String geometrySource) {
        this.safetyData = safetyData;
        this.distanceKm = distanceKm;
        this.estimatedMinutes = estimatedMinutes;
        this.lightingComponent = lightingComponent;
        this.concernComponent = concernComponent;
        this.emergencyAccessComponent = emergencyAccessComponent;
        this.publicPlacesComponent = publicPlacesComponent;
        this.indicativeScore = indicativeScore;
        this.ratingLabel = ratingLabel;
        this.waypoints = waypoints != null ? waypoints : Collections.emptyList();
        this.geometrySource = geometrySource != null ? geometrySource : "Sample Demonstration Geometry";
    }

    public RouteSafetyData getSafetyData() {
        return safetyData;
    }

    public double getDistanceKm() {
        return distanceKm;
    }

    public int getEstimatedMinutes() {
        return estimatedMinutes;
    }

    public double getLightingComponent() {
        return lightingComponent;
    }

    public double getConcernComponent() {
        return concernComponent;
    }

    public double getEmergencyAccessComponent() {
        return emergencyAccessComponent;
    }

    public double getPublicPlacesComponent() {
        return publicPlacesComponent;
    }

    public double getIndicativeScore() {
        return indicativeScore;
    }

    public String getRatingLabel() {
        return ratingLabel;
    }

    public boolean isRecommended() {
        return recommended;
    }

    public void setRecommended(boolean recommended) {
        this.recommended = recommended;
    }

    public List<double[]> getWaypoints() {
        return waypoints;
    }

    public String getGeometrySource() {
        return geometrySource;
    }
}
