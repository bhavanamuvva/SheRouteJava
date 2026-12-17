package com.sheroute.model;

import java.sql.Timestamp;

/**
 * Represents route safety context from the {@code route_safety_data} table.
 */
public class RouteSafetyData {
    private int safetyId;
    private String routeId;
    private String routeName;
    private String lightingInformation;
    private int lightingScore;
    private int reportedConcerns;
    private String concernSummary;
    private int nearbyPoliceStations;
    private int nearbyHospitals;
    private int publicFacilities;
    private String dataSourceLabel;
    private Timestamp updatedAt;

    public RouteSafetyData() {
    }

    public int getSafetyId() {
        return safetyId;
    }

    public void setSafetyId(int safetyId) {
        this.safetyId = safetyId;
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

    public String getLightingInformation() {
        return lightingInformation;
    }

    public void setLightingInformation(String lightingInformation) {
        this.lightingInformation = lightingInformation;
    }

    public int getLightingScore() {
        return lightingScore;
    }

    public void setLightingScore(int lightingScore) {
        this.lightingScore = lightingScore;
    }

    public int getReportedConcerns() {
        return reportedConcerns;
    }

    public void setReportedConcerns(int reportedConcerns) {
        this.reportedConcerns = reportedConcerns;
    }

    public String getConcernSummary() {
        return concernSummary;
    }

    public void setConcernSummary(String concernSummary) {
        this.concernSummary = concernSummary;
    }

    public int getNearbyPoliceStations() {
        return nearbyPoliceStations;
    }

    public void setNearbyPoliceStations(int nearbyPoliceStations) {
        this.nearbyPoliceStations = nearbyPoliceStations;
    }

    public int getNearbyHospitals() {
        return nearbyHospitals;
    }

    public void setNearbyHospitals(int nearbyHospitals) {
        this.nearbyHospitals = nearbyHospitals;
    }

    public int getPublicFacilities() {
        return publicFacilities;
    }

    public void setPublicFacilities(int publicFacilities) {
        this.publicFacilities = publicFacilities;
    }

    public String getDataSourceLabel() {
        return dataSourceLabel;
    }

    public void setDataSourceLabel(String dataSourceLabel) {
        this.dataSourceLabel = dataSourceLabel;
    }

    public Timestamp getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Timestamp updatedAt) {
        this.updatedAt = updatedAt;
    }
}
