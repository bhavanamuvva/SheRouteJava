package com.sheroute.service;

import com.sheroute.dao.FeedbackDao;
import com.sheroute.model.RouteComparisonResult;
import com.sheroute.model.RouteSafetyData;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Core Java application logic for geocoding arbitrary destinations (Nominatim),
 * fetching live or fallback route geometries (OSRM + curved fallback),
 * incorporating community feedback, and comparing routes by safety score.
 */
public class SafetyComparisonService {

    public enum RoutePreference {
        SAFEST("Safest"),
        FASTEST("Fastest"),
        SAFE_AND_FASTEST("Safe & Fastest");

        private final String label;

        RoutePreference(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    private static final Map<String, double[]> PRESET_COORDINATES = new LinkedHashMap<>();
    private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(3))
            .build();

    private static final Pattern NOMINATIM_LAT = Pattern.compile("\"lat\"\\s*:\\s*\"(-?\\d+(?:\\.\\d+)?)\"");
    private static final Pattern NOMINATIM_LON = Pattern.compile("\"lon\"\\s*:\\s*\"(-?\\d+(?:\\.\\d+)?)\"");
    private static final Pattern OSRM_COORD_PAIR = Pattern.compile("\\[\\s*(-?\\d+(?:\\.\\d+)?)\\s*,\\s*(-?\\d+(?:\\.\\d+)?)\\s*\\]");
    private static final Pattern OSRM_DIST_DUR = Pattern.compile("\"distance\"\\s*:\\s*(\\d+(?:\\.\\d+)?)\\s*,\\s*\"duration\"\\s*:\\s*(\\d+(?:\\.\\d+)?)");

    static {
        // Vijayawada to Guntur corridor locations
        PRESET_COORDINATES.put("vijayawada railway station", new double[]{16.5186, 80.6197});
        PRESET_COORDINATES.put("benz circle, vijayawada", new double[]{16.4997, 80.6561});
        PRESET_COORDINATES.put("kanaka durga temple, vijayawada", new double[]{16.5151, 80.6061});
        PRESET_COORDINATES.put("prakasam barrage, vijayawada", new double[]{16.5062, 80.6054});
        PRESET_COORDINATES.put("mangalagiri town", new double[]{16.4307, 80.5683});
        PRESET_COORDINATES.put("kl university, vaddeswaram", new double[]{16.4419, 80.6226});
        PRESET_COORDINATES.put("acharya nagarjuna university", new double[]{16.3772, 80.5269});
        PRESET_COORDINATES.put("guntur junction railway station", new double[]{16.3008, 80.4428});
        PRESET_COORDINATES.put("brodipet, guntur", new double[]{16.3067, 80.4365});
        PRESET_COORDINATES.put("guntur medical college", new double[]{16.3036, 80.4393});
    }

    public static String[] getPresetLocationNames() {
        return new String[]{
                "Vijayawada Railway Station",
                "Benz Circle, Vijayawada",
                "Kanaka Durga Temple, Vijayawada",
                "Prakasam Barrage, Vijayawada",
                "Mangalagiri Town",
                "KL University, Vaddeswaram",
                "Acharya Nagarjuna University",
                "Guntur Junction Railway Station",
                "Brodipet, Guntur",
                "Guntur Medical College"
        };
    }

    private static class OsrmRoute {
        final double distanceKm;
        final int durationMin;
        final List<double[]> waypoints;

        OsrmRoute(double distanceKm, int durationMin, List<double[]> waypoints) {
            this.distanceKm = distanceKm;
            this.durationMin = durationMin;
            this.waypoints = waypoints;
        }
    }

    public List<RouteComparisonResult> compareRoutes(
            String startLocation,
            String destination,
            List<RouteSafetyData> routeRecords,
            Map<String, FeedbackDao.FeedbackStats> feedbackStatsMap) {
        return compareRoutes(startLocation, destination, routeRecords, feedbackStatsMap, RoutePreference.SAFEST);
    }

    public List<RouteComparisonResult> compareRoutes(
            String startLocation,
            String destination,
            List<RouteSafetyData> routeRecords,
            Map<String, FeedbackDao.FeedbackStats> feedbackStatsMap,
            RoutePreference preference) {

        double[] startCoords = geocodePlace(startLocation, null);
        double[] endCoords = geocodePlace(destination, startCoords);

        List<OsrmRoute> osrmRoutes = fetchOsrmRoutes(startCoords, endCoords);
        double baseDistanceKm = Math.max(1.2, Math.round(haversineKm(
                startCoords[0], startCoords[1], endCoords[0], endCoords[1]) * 100.0) / 100.0);

        List<RouteComparisonResult> results = new ArrayList<>();
        double[] bendFactors = {0.16, -0.14, 0.04};

        for (int i = 0; i < routeRecords.size(); i++) {
            RouteSafetyData data = routeRecords.get(i);

            double distanceKm;
            int estimatedMinutes;
            List<double[]> waypoints;
            String geometrySource;

            if (osrmRoutes != null && i < osrmRoutes.size()) {
                OsrmRoute osrm = osrmRoutes.get(i);
                distanceKm = osrm.distanceKm;
                estimatedMinutes = osrm.durationMin;
                waypoints = osrm.waypoints;
                geometrySource = "OpenStreetMap / OSRM Live Routing";
            } else {
                double routeFactor = switch (i % 3) {
                    case 0 -> 1.12;
                    case 1 -> 1.05;
                    default -> 0.92;
                };
                distanceKm = Math.round(baseDistanceKm * routeFactor * 100.0) / 100.0;
                estimatedMinutes = Math.max(4, (int) Math.round((distanceKm / 4.8) * 60.0));
                waypoints = buildCurvedWaypoints(startCoords, endCoords, bendFactors[i % bendFactors.length]);
                geometrySource = "Sample Demonstration Geometry (Offline Fallback)";
            }

            FeedbackDao.FeedbackStats stats = feedbackStatsMap != null ? feedbackStatsMap.get(data.getRouteId()) : null;
            int brokenLights = stats != null ? stats.brokenStreetlightReports : 0;
            int problemReports = stats != null ? stats.problemReports : 0;

            double baseLighting = Math.min(100.0, Math.max(0.0, data.getLightingScore()));
            double lightingComponent = Math.max(0.0, baseLighting - Math.min(30.0, brokenLights * 10.0));

            double concernComponent = Math.max(0.0, 100.0 - (data.getReportedConcerns() + problemReports) * 15.0);
            double emergencyAccessComponent = Math.min(
                    100.0,
                    data.getNearbyPoliceStations() * 20.0 + data.getNearbyHospitals() * 15.0
            );
            double publicPlacesComponent = Math.min(100.0, data.getPublicFacilities() * 5.0);

            double indicativeScore = Math.round((
                    lightingComponent * 0.35
                            + concernComponent * 0.25
                            + emergencyAccessComponent * 0.25
                            + publicPlacesComponent * 0.15
            ) * 10.0) / 10.0;

            String ratingLabel;
            if (indicativeScore >= 75.0) {
                ratingLabel = "High Safety Context";
            } else if (indicativeScore >= 55.0) {
                ratingLabel = "Moderate Safety Context";
            } else {
                ratingLabel = "Use Caution";
            }

            results.add(new RouteComparisonResult(
                    data,
                    distanceKm,
                    estimatedMinutes,
                    lightingComponent,
                    concernComponent,
                    emergencyAccessComponent,
                    publicPlacesComponent,
                    indicativeScore,
                    ratingLabel,
                    waypoints,
                    geometrySource
            ));
        }

        RoutePreference pref = preference != null ? preference : RoutePreference.SAFEST;
        if (pref == RoutePreference.FASTEST) {
            results.sort(Comparator.comparingInt(RouteComparisonResult::getEstimatedMinutes)
                    .thenComparingDouble(RouteComparisonResult::getDistanceKm));
        } else if (pref == RoutePreference.SAFE_AND_FASTEST) {
            int maxMin = results.stream().mapToInt(RouteComparisonResult::getEstimatedMinutes).max().orElse(1);
            int minMin = results.stream().mapToInt(RouteComparisonResult::getEstimatedMinutes).min().orElse(1);
            double span = Math.max(1.0, maxMin - minMin);
            results.sort((a, b) -> {
                double speedA = 100.0 - ((a.getEstimatedMinutes() - minMin) / span) * 100.0;
                double speedB = 100.0 - ((b.getEstimatedMinutes() - minMin) / span) * 100.0;
                double combinedA = a.getIndicativeScore() * 0.6 + speedA * 0.4;
                double combinedB = b.getIndicativeScore() * 0.6 + speedB * 0.4;
                return Double.compare(combinedB, combinedA);
            });
        } else {
            results.sort(Comparator.comparingDouble(RouteComparisonResult::getIndicativeScore).reversed());
        }

        if (!results.isEmpty()) {
            results.get(0).setRecommended(true);
        }
        return results;
    }

    public boolean isChosenPathUnsafeWhenAlone(boolean isAlone, RouteComparisonResult chosenRoute) {
        if (!isAlone || chosenRoute == null) {
            return false;
        }
        return chosenRoute.getIndicativeScore() < 75.0
                || chosenRoute.getSafetyData().getReportedConcerns() >= 2
                || chosenRoute.getLightingComponent() < 70.0;
    }

    public String buildComparisonSummary(List<RouteComparisonResult> rankedRoutes) {
        if (rankedRoutes == null || rankedRoutes.isEmpty()) {
            return "No route safety records available to compare.";
        }
        RouteComparisonResult best = rankedRoutes.get(0);
        StringBuilder sb = new StringBuilder();
        sb.append(String.format(
                "Recommended Safest Route: %s (Score: %.1f/100 - %s)%n",
                best.getSafetyData().getRouteName(),
                best.getIndicativeScore(),
                best.getRatingLabel()
        ));
        sb.append(String.format(
                "Breakdown -> Lighting: %.0f | Low Concerns: %.0f | Emergency Access: %.0f | Public Facilities: %.0f%n",
                best.getLightingComponent(),
                best.getConcernComponent(),
                best.getEmergencyAccessComponent(),
                best.getPublicPlacesComponent()
        ));
        sb.append("Routing Source: ").append(best.getGeometrySource()).append("\n");

        if (rankedRoutes.size() > 1) {
            RouteComparisonResult lowest = rankedRoutes.get(rankedRoutes.size() - 1);
            double scoreDiff = best.getIndicativeScore() - lowest.getIndicativeScore();
            long timeDiff = best.getEstimatedMinutes() - lowest.getEstimatedMinutes();
            sb.append(String.format(
                    "Comparison vs %s: +%.1f safety points (%s%d min travel time difference).",
                    lowest.getSafetyData().getRouteName(),
                    scoreDiff,
                    timeDiff >= 0 ? "+" : "",
                    timeDiff
            ));
        }
        return sb.toString();
    }

    private double[] geocodePlace(String place, double[] fallbackStartCoords) {
        String normalized = ValidationService.safeTrim(place).toLowerCase(Locale.ROOT);
        for (Map.Entry<String, double[]> entry : PRESET_COORDINATES.entrySet()) {
            if (normalized.contains(entry.getKey())) {
                return entry.getValue();
            }
        }

        // Try OpenStreetMap Nominatim for any destination not in preset/database
        try {
            String encoded = URLEncoder.encode(ValidationService.safeTrim(place), StandardCharsets.UTF_8);
            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create("https://nominatim.openstreetmap.org/search?format=json&limit=1&q=" + encoded))
                    .header("User-Agent", "SheRoute-JavaSwing/1.0")
                    .timeout(Duration.ofSeconds(3))
                    .GET()
                    .build();
            HttpResponse<String> resp = HTTP_CLIENT.send(req, HttpResponse.BodyHandlers.ofString());
            if (resp.statusCode() == 200) {
                String body = resp.body();
                Matcher latM = NOMINATIM_LAT.matcher(body);
                Matcher lonM = NOMINATIM_LON.matcher(body);
                if (latM.find() && lonM.find()) {
                    return new double[]{
                            Double.parseDouble(latM.group(1)),
                            Double.parseDouble(lonM.group(1))
                    };
                }
            }
        } catch (Exception ignored) {
            // Offline or timeout: fall back cleanly to deterministic coordinates
        }

        double baseLat = fallbackStartCoords != null ? fallbackStartCoords[0] : 16.5062;
        double baseLng = fallbackStartCoords != null ? fallbackStartCoords[1] : 80.6480;
        int hash = Math.abs(normalized.hashCode());
        double latOffset = ((hash % 40) - 20) * 0.0011;
        double lngOffset = (((hash / 40) % 40) - 20) * 0.0011;
        if (Math.abs(latOffset) < 0.005) latOffset = 0.014;
        if (Math.abs(lngOffset) < 0.005) lngOffset = 0.018;
        return new double[]{baseLat + latOffset, baseLng + lngOffset};
    }

    private List<OsrmRoute> fetchOsrmRoutes(double[] start, double[] end) {
        try {
            String url = String.format(
                    Locale.ROOT,
                    "https://router.project-osrm.org/route/v1/foot/%.6f,%.6f;%.6f,%.6f?alternatives=true&overview=full&geometries=geojson",
                    start[1], start[0], end[1], end[0]
            );
            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(4))
                    .GET()
                    .build();
            HttpResponse<String> resp = HTTP_CLIENT.send(req, HttpResponse.BodyHandlers.ofString());
            if (resp.statusCode() != 200 || !resp.body().contains("\"code\":\"Ok\"")) {
                return null;
            }

            String body = resp.body();
            String[] routeChunks = body.split("\"geometry\"\\s*:\\s*\\{\\s*\"coordinates\"\\s*:");
            if (routeChunks.length < 2) {
                return null;
            }

            List<OsrmRoute> parsed = new ArrayList<>();
            for (int i = 1; i < routeChunks.length && parsed.size() < 3; i++) {
                String chunk = routeChunks[i];
                int endArr = chunk.indexOf("]]");
                if (endArr < 0) continue;
                String coordsSection = chunk.substring(0, endArr + 2);

                List<double[]> waypoints = new ArrayList<>();
                Matcher cm = OSRM_COORD_PAIR.matcher(coordsSection);
                while (cm.find()) {
                    double lng = Double.parseDouble(cm.group(1));
                    double lat = Double.parseDouble(cm.group(2));
                    waypoints.add(new double[]{lat, lng});
                }
                if (waypoints.size() < 2) continue;

                double distKm = 2.0;
                int durMin = 20;
                Matcher dm = OSRM_DIST_DUR.matcher(chunk.substring(endArr));
                if (dm.find()) {
                    distKm = Math.round((Double.parseDouble(dm.group(1)) / 1000.0) * 100.0) / 100.0;
                    durMin = Math.max(3, (int) Math.round(Double.parseDouble(dm.group(2)) / 60.0));
                }
                parsed.add(new OsrmRoute(distKm, durMin, waypoints));
            }
            return parsed.isEmpty() ? null : parsed;
        } catch (Exception ignored) {
            return null;
        }
    }

    private List<double[]> buildCurvedWaypoints(double[] start, double[] end, double bendFactor) {
        List<double[]> points = new ArrayList<>();
        int steps = 14;
        double dLat = end[0] - start[0];
        double dLng = end[1] - start[1];
        double perpLat = -dLng * bendFactor;
        double perpLng = dLat * bendFactor;

        for (int i = 0; i <= steps; i++) {
            double t = (double) i / steps;
            double curve = Math.sin(Math.PI * t);
            points.add(new double[]{
                    start[0] + dLat * t + perpLat * curve,
                    start[1] + dLng * t + perpLng * curve
            });
        }
        return points;
    }

    private double haversineKm(double lat1, double lng1, double lat2, double lng2) {
        final double earthRadiusKm = 6371.0;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        return earthRadiusKm * 2.0 * Math.atan2(Math.sqrt(a), Math.sqrt(1.0 - a));
    }
}
