package com.sheroute.ui;

import com.sheroute.model.RouteComparisonResult;

import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Real OpenStreetMap GeoMap panel using Web Mercator slippy-map tiles,
 * asynchronous tile caching, route polyline overlays, and live location marker.
 */
public class RouteMapPanel extends JPanel {
    private static final int TILE_SIZE = 256;
    private static final Color[] ROUTE_COLORS = {
            new Color(0x54, 0x21, 0x6D), // Deep Plum
            new Color(0xE9, 0x4B, 0x91), // Rose Pink
            new Color(0x0D, 0x94, 0x88)  // Safe Teal
    };

    private static final HttpClient TILE_HTTP = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(4))
            .build();
    private static final Map<String, BufferedImage> TILE_CACHE = new ConcurrentHashMap<>();
    private static final Set<String> IN_FLIGHT_TILES = ConcurrentHashMap.newKeySet();
    private static final ExecutorService TILE_EXECUTOR = Executors.newFixedThreadPool(4);

    private List<RouteComparisonResult> routes = Collections.emptyList();
    private int selectedIndex = 0;
    private String startLabel = "Vijayawada";
    private String destLabel = "Guntur";

    private Double liveLat = null;
    private Double liveLng = null;

    // Default center: Vijayawada - Guntur corridor
    private double centerLat = 16.4100;
    private double centerLng = 80.5300;
    private int zoom = 11;

    public RouteMapPanel() {
        setPreferredSize(new Dimension(440, 360));
        setBackground(new Color(0xEA, 0xE6, 0xEE));
        setBorder(BorderFactory.createLineBorder(Theme.BORDER, 1));
    }

    public void setRoutes(List<RouteComparisonResult> routes, int selectedIndex, String startLabel, String destLabel) {
        this.routes = routes != null ? routes : Collections.emptyList();
        this.selectedIndex = selectedIndex;
        this.startLabel = startLabel != null ? startLabel : "Start";
        this.destLabel = destLabel != null ? destLabel : "Destination";
        fitBoundsToRoutes();
        repaint();
    }

    public void setSelectedIndex(int selectedIndex) {
        this.selectedIndex = selectedIndex;
        repaint();
    }

    public void setLiveLocation(Double lat, Double lng) {
        this.liveLat = lat;
        this.liveLng = lng;
        if (lat != null && lng != null && routes.isEmpty()) {
            this.centerLat = lat;
            this.centerLng = lng;
            this.zoom = 13;
        }
        repaint();
    }

    private void fitBoundsToRoutes() {
        if (routes.isEmpty()) {
            return;
        }
        double minLat = Double.MAX_VALUE, maxLat = -Double.MAX_VALUE;
        double minLng = Double.MAX_VALUE, maxLng = -Double.MAX_VALUE;
        for (RouteComparisonResult r : routes) {
            for (double[] pt : r.getWaypoints()) {
                minLat = Math.min(minLat, pt[0]);
                maxLat = Math.max(maxLat, pt[0]);
                minLng = Math.min(minLng, pt[1]);
                maxLng = Math.max(maxLng, pt[1]);
            }
        }
        if (minLat == Double.MAX_VALUE) {
            return;
        }
        centerLat = (minLat + maxLat) / 2.0;
        centerLng = (minLng + maxLng) / 2.0;

        int viewW = Math.max(300, getWidth());
        int viewH = Math.max(260, getHeight() - 80);
        for (int z = 15; z >= 6; z--) {
            double x1 = lonToWorldX(minLng, z);
            double x2 = lonToWorldX(maxLng, z);
            double y1 = latToWorldY(maxLat, z);
            double y2 = latToWorldY(minLat, z);
            if (Math.abs(x2 - x1) < viewW * 0.78 && Math.abs(y2 - y1) < viewH * 0.72) {
                zoom = z;
                return;
            }
        }
        zoom = 11;
    }

    private double lonToWorldX(double lon, int z) {
        return ((lon + 180.0) / 360.0) * (TILE_SIZE * (1 << z));
    }

    private double latToWorldY(double lat, int z) {
        double rad = Math.toRadians(lat);
        double n = Math.log(Math.tan(Math.PI / 4.0 + rad / 2.0));
        return ((1.0 - n / Math.PI) / 2.0) * (TILE_SIZE * (1 << z));
    }

    private void requestTileAsync(int z, int x, int y) {
        String key = z + "/" + x + "/" + y;
        if (TILE_CACHE.containsKey(key) || !IN_FLIGHT_TILES.add(key)) {
            return;
        }
        TILE_EXECUTOR.submit(() -> {
            try {
                String url = "https://tile.openstreetmap.org/" + z + "/" + x + "/" + y + ".png";
                HttpRequest req = HttpRequest.newBuilder()
                        .uri(URI.create(url))
                        .header("User-Agent", "SheRoute-JavaSwing/1.0 (Educational Safety App)")
                        .timeout(Duration.ofSeconds(5))
                        .GET()
                        .build();
                HttpResponse<java.io.InputStream> resp = TILE_HTTP.send(req, HttpResponse.BodyHandlers.ofInputStream());
                if (resp.statusCode() == 200) {
                    BufferedImage img = ImageIO.read(resp.body());
                    if (img != null) {
                        TILE_CACHE.put(key, img);
                        SwingUtilities.invokeLater(this::repaint);
                    }
                }
            } catch (Exception ignored) {
                // Offline fallback: grid remains visible
            } finally {
                IN_FLIGHT_TILES.remove(key);
            }
        });
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();
        int mapCenterY = (h - 68) / 2;
        int mapCenterX = w / 2;

        double centerWorldX = lonToWorldX(centerLng, zoom);
        double centerWorldY = latToWorldY(centerLat, zoom);
        double topLeftWorldX = centerWorldX - mapCenterX;
        double topLeftWorldY = centerWorldY - mapCenterY;

        int maxTile = (1 << zoom) - 1;
        int startTileX = (int) Math.floor(topLeftWorldX / TILE_SIZE);
        int endTileX = (int) Math.floor((topLeftWorldX + w) / TILE_SIZE);
        int startTileY = (int) Math.floor(topLeftWorldY / TILE_SIZE);
        int endTileY = (int) Math.floor((topLeftWorldY + h) / TILE_SIZE);

        // Draw OSM tiles (or subtle fallback grid when loading/offline)
        for (int tx = startTileX; tx <= endTileX; tx++) {
            for (int ty = startTileY; ty <= endTileY; ty++) {
                if (ty < 0 || ty > maxTile) continue;
                int wrappedX = ((tx % (1 << zoom)) + (1 << zoom)) % (1 << zoom);
                int screenX = (int) Math.round(tx * TILE_SIZE - topLeftWorldX);
                int screenY = (int) Math.round(ty * TILE_SIZE - topLeftWorldY);

                String key = zoom + "/" + wrappedX + "/" + ty;
                BufferedImage tile = TILE_CACHE.get(key);
                if (tile != null) {
                    g2.drawImage(tile, screenX, screenY, null);
                } else {
                    g2.setColor(new Color(0xEC, 0xE8, 0xF2));
                    g2.fillRect(screenX, screenY, TILE_SIZE, TILE_SIZE);
                    g2.setColor(new Color(0xDD, 0xD6, 0xE6));
                    g2.drawRect(screenX, screenY, TILE_SIZE, TILE_SIZE);
                    requestTileAsync(zoom, wrappedX, ty);
                }
            }
        }

        // Draw routes on top of GeoMap
        if (!routes.isEmpty()) {
            for (int pass = 0; pass < 2; pass++) {
                for (int i = 0; i < routes.size(); i++) {
                    boolean isSel = (i == selectedIndex);
                    if ((pass == 0 && isSel) || (pass == 1 && !isSel)) {
                        continue;
                    }
                    List<double[]> pts = routes.get(i).getWaypoints();
                    if (pts.size() < 2) continue;

                    Path2D path = new Path2D.Double();
                    for (int j = 0; j < pts.size(); j++) {
                        double[] pt = pts.get(j);
                        double x = lonToWorldX(pt[1], zoom) - topLeftWorldX;
                        double y = latToWorldY(pt[0], zoom) - topLeftWorldY;
                        if (j == 0) path.moveTo(x, y);
                        else path.lineTo(x, y);
                    }

                    Color c = ROUTE_COLORS[i % ROUTE_COLORS.length];
                    if (isSel) {
                        g2.setColor(new Color(255, 255, 255, 210));
                        g2.setStroke(new BasicStroke(7.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                        g2.draw(path);
                    }
                    g2.setColor(isSel ? c : new Color(c.getRed(), c.getGreen(), c.getBlue(), 150));
                    g2.setStroke(new BasicStroke(isSel ? 4.2f : 2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g2.draw(path);
                }
            }

            // Start & Destination Pins
            List<double[]> refPts = routes.get(0).getWaypoints();
            if (!refPts.isEmpty()) {
                double[] startPt = refPts.get(0);
                double[] endPt = refPts.get(refPts.size() - 1);
                drawPin(g2,
                        (int) (lonToWorldX(startPt[1], zoom) - topLeftWorldX),
                        (int) (latToWorldY(startPt[0], zoom) - topLeftWorldY),
                        Theme.TEAL, "Start: " + startLabel, w);
                drawPin(g2,
                        (int) (lonToWorldX(endPt[1], zoom) - topLeftWorldX),
                        (int) (latToWorldY(endPt[0], zoom) - topLeftWorldY),
                        Theme.DANGER, "Dest: " + destLabel, w);
            }
        }

        // Draw Live Location marker if active
        if (liveLat != null && liveLng != null) {
            int lx = (int) (lonToWorldX(liveLng, zoom) - topLeftWorldX);
            int ly = (int) (latToWorldY(liveLat, zoom) - topLeftWorldY);
            g2.setColor(new Color(37, 99, 235, 65));
            g2.fillOval(lx - 16, ly - 16, 32, 32);
            g2.setColor(Color.WHITE);
            g2.fillOval(lx - 8, ly - 8, 16, 16);
            g2.setColor(new Color(37, 99, 235));
            g2.fillOval(lx - 6, ly - 6, 12, 12);
            drawLabelPill(g2, lx + 12, ly + 4, "LIVE YOU", new Color(37, 99, 235));
        }

        // Legend Bar
        int legendY = h - 66;
        g2.setColor(new Color(255, 255, 255, 238));
        g2.fillRoundRect(10, legendY, w - 20, 56, 10, 10);
        g2.setColor(Theme.BORDER);
        g2.drawRoundRect(10, legendY, w - 20, 56, 10, 10);

        g2.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        if (routes.isEmpty()) {
            g2.setColor(Theme.TEXT_MUTED);
            g2.drawString("OpenStreetMap GeoMap (Vijayawada - Guntur). Search a route to plot paths.", 20, legendY + 24);
        } else {
            int ly = legendY + 18;
            for (int i = 0; i < Math.min(3, routes.size()); i++) {
                RouteComparisonResult r = routes.get(i);
                g2.setColor(ROUTE_COLORS[i % ROUTE_COLORS.length]);
                g2.fillRect(20, ly - 8, 14, 4);
                g2.setColor(i == selectedIndex ? Theme.TEXT_DARK : Theme.TEXT_MUTED);
                String label = String.format("%s (%.1f/100)%s",
                        r.getSafetyData().getRouteName(),
                        r.getIndicativeScore(),
                        i == selectedIndex ? " [Selected]" : "");
                g2.drawString(label, 42, ly);
                ly += 15;
            }
        }

        // OSM Attribution
        g2.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        g2.setColor(Theme.TEXT_MUTED);
        g2.drawString("© OpenStreetMap", w - 104, legendY + 50);

        g2.dispose();
    }

    private void drawPin(Graphics2D g2, int x, int y, Color color, String text, int panelWidth) {
        g2.setColor(Color.WHITE);
        g2.fillOval(x - 8, y - 8, 16, 16);
        g2.setColor(color);
        g2.fillOval(x - 6, y - 6, 12, 12);
        int tx = Math.min(x + 10, panelWidth - 150);
        drawLabelPill(g2, tx, y + 4, text, color);
    }

    private void drawLabelPill(Graphics2D g2, int x, int y, String text, Color borderColor) {
        g2.setFont(new Font("Segoe UI", Font.BOLD, 11));
        int textW = g2.getFontMetrics().stringWidth(text);
        g2.setColor(new Color(255, 255, 255, 235));
        g2.fillRoundRect(x - 4, y - 12, textW + 8, 16, 6, 6);
        g2.setColor(borderColor);
        g2.drawRoundRect(x - 4, y - 12, textW + 8, 16, 6, 6);
        g2.setColor(Theme.TEXT_DARK);
        g2.drawString(text, x, y);
    }
}
