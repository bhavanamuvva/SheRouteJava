package com.sheroute.ui;

import com.sheroute.dao.ContactDao;
import com.sheroute.dao.LocationDao;
import com.sheroute.model.EmergencyContact;
import com.sheroute.model.RouteComparisonResult;
import com.sheroute.model.User;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.Timer;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.sql.SQLException;
import java.util.Collections;
import java.util.List;

/**
 * Live Travel & Location Sharing Screen:
 * Starts an active travel session in MySQL {@code location_sharing},
 * streams live coordinates onto the OpenStreetMap GeoMap, and lets the user End Travel.
 */
public class LiveLocationPanel extends JPanel {
    private final User currentUser;
    private final LocationDao locationDao;
    private final ContactDao contactDao;

    private JLabel statusBadge;
    private JTextField latField;
    private JTextField lngField;
    private JButton startBtn;
    private JButton simulateStepBtn;
    private JButton endTravelBtn;
    private RouteMapPanel liveMapPanel;

    private Timer simulationTimer;
    private List<double[]> activeWaypoints = Collections.emptyList();
    private int waypointIndex = 0;

    public LiveLocationPanel(User currentUser, LocationDao locationDao, ContactDao contactDao) {
        this.currentUser = currentUser;
        this.locationDao = locationDao;
        this.contactDao = contactDao;

        setLayout(new BorderLayout(14, 14));
        setBackground(Theme.BG);
        setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));
        initComponents();
        refreshSessionState();
    }

    private void initComponents() {
        JPanel topCard = Theme.createCardPanel();
        topCard.setLayout(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 8, 6, 8);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        statusBadge = new JLabel("Status: Not Traveling (Sharing Stopped)");
        statusBadge.setFont(Theme.SUBTITLE_FONT);
        statusBadge.setForeground(Theme.TEXT_MUTED);
        gbc.gridx = 0; gbc.gridy = 0; gbc.gridwidth = 6;
        topCard.add(statusBadge, gbc);

        latField = new JTextField("16.5186", 12);
        lngField = new JTextField("80.6197", 12);

        gbc.gridwidth = 1;
        gbc.gridx = 0; gbc.gridy = 1; gbc.weightx = 0.0;
        topCard.add(Theme.createLabel("Current Latitude:", Theme.BODY_FONT, Theme.TEXT_DARK), gbc);
        gbc.gridx = 1; gbc.weightx = 0.25;
        topCard.add(latField, gbc);

        gbc.gridx = 2; gbc.weightx = 0.0;
        topCard.add(Theme.createLabel("Current Longitude:", Theme.BODY_FONT, Theme.TEXT_DARK), gbc);
        gbc.gridx = 3; gbc.weightx = 0.25;
        topCard.add(lngField, gbc);

        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btnRow.setOpaque(false);

        startBtn = Theme.createPrimaryButton("Start Live Travel");
        startBtn.addActionListener(e -> handleStartTravel());

        simulateStepBtn = Theme.createSecondaryButton("Auto-Move Along Route");
        simulateStepBtn.addActionListener(e -> toggleAutoMove());

        JButton updateBtn = Theme.createSecondaryButton("Update Coordinates");
        updateBtn.addActionListener(e -> handleUpdateCoords());

        endTravelBtn = new JButton("End Travel");
        endTravelBtn.setBackground(Theme.DANGER);
        endTravelBtn.setForeground(Color.WHITE);
        endTravelBtn.setFont(new Font("Segoe UI", Font.BOLD, 13));
        endTravelBtn.setFocusPainted(false);
        endTravelBtn.setBorder(BorderFactory.createEmptyBorder(8, 16, 8, 16));
        endTravelBtn.addActionListener(e -> handleEndTravel());

        btnRow.add(startBtn);
        btnRow.add(updateBtn);
        btnRow.add(simulateStepBtn);
        btnRow.add(endTravelBtn);

        gbc.gridx = 0; gbc.gridy = 2; gbc.gridwidth = 6;
        topCard.add(btnRow, gbc);
        add(topCard, BorderLayout.NORTH);

        JPanel mapCard = Theme.createCardPanel();
        mapCard.setLayout(new BorderLayout(0, 8));
        mapCard.add(Theme.createLabel("Live Location GeoMap (OpenStreetMap)", Theme.SUBTITLE_FONT, Theme.PRIMARY), BorderLayout.NORTH);
        liveMapPanel = new RouteMapPanel();
        mapCard.add(liveMapPanel, BorderLayout.CENTER);
        add(mapCard, BorderLayout.CENTER);
    }

    public void setActiveRouteForTracking(RouteComparisonResult route, String startLabel, String destLabel) {
        if (route != null && !route.getWaypoints().isEmpty()) {
            this.activeWaypoints = route.getWaypoints();
            this.waypointIndex = 0;
            double[] first = activeWaypoints.get(0);
            latField.setText(String.format("%.6f", first[0]));
            lngField.setText(String.format("%.6f", first[1]));
            liveMapPanel.setRoutes(List.of(route), 0, startLabel, destLabel);
            liveMapPanel.setLiveLocation(first[0], first[1]);
        }
    }

    public final void refreshSessionState() {
        try {
            LocationDao.LiveSession session = locationDao.getActiveSession(currentUser.getUserId());
            if (session != null) {
                statusBadge.setText("Status: ACTIVE TRAVEL — Live location sharing to trusted contacts");
                statusBadge.setForeground(Theme.TEAL);
                latField.setText(String.format("%.6f", session.latitude));
                lngField.setText(String.format("%.6f", session.longitude));
                liveMapPanel.setLiveLocation(session.latitude, session.longitude);
                endTravelBtn.setEnabled(true);
            } else {
                statusBadge.setText("Status: Travel Ended / Not Sharing");
                statusBadge.setForeground(Theme.TEXT_MUTED);
                liveMapPanel.setLiveLocation(null, null);
                endTravelBtn.setEnabled(false);
            }
        } catch (SQLException e) {
            statusBadge.setText("Status error: " + e.getMessage());
            statusBadge.setForeground(Theme.DANGER);
        }
    }

    public void handleStartTravel() {
        try {
            double lat = Double.parseDouble(latField.getText().trim());
            double lng = Double.parseDouble(lngField.getText().trim());
            List<EmergencyContact> contacts = contactDao.findByUserId(currentUser.getUserId());
            StringBuilder ids = new StringBuilder("[");
            for (int i = 0; i < contacts.size(); i++) {
                if (i > 0) ids.append(",");
                ids.append(contacts.get(i).getContactId());
            }
            ids.append("]");

            locationDao.startTravel(currentUser.getUserId(), lat, lng, ids.toString());
            refreshSessionState();
            JOptionPane.showMessageDialog(this,
                    "Live travel started! Your coordinates are now active in MySQL (location_sharing).",
                    "Travel Started", JOptionPane.INFORMATION_MESSAGE);
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Please enter valid numeric latitude and longitude.",
                    "Invalid Coordinates", JOptionPane.WARNING_MESSAGE);
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Database error: " + ex.getMessage(),
                    "JDBC Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void handleUpdateCoords() {
        try {
            double lat = Double.parseDouble(latField.getText().trim());
            double lng = Double.parseDouble(lngField.getText().trim());
            locationDao.updateLiveCoordinates(currentUser.getUserId(), lat, lng);
            liveMapPanel.setLiveLocation(lat, lng);
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Invalid numeric coordinates.", "Validation", JOptionPane.WARNING_MESSAGE);
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Database error: " + ex.getMessage(), "JDBC Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void toggleAutoMove() {
        if (simulationTimer != null && simulationTimer.isRunning()) {
            simulationTimer.stop();
            simulateStepBtn.setText("Auto-Move Along Route");
            return;
        }
        if (activeWaypoints.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Search and select a route in 'Search & GeoMap' first, or update coordinates manually.",
                    "No Active Route", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        handleStartTravelQuiet();
        simulateStepBtn.setText("Pause Auto-Move");
        simulationTimer = new Timer(1500, e -> {
            if (waypointIndex >= activeWaypoints.size()) {
                simulationTimer.stop();
                simulateStepBtn.setText("Auto-Move Along Route");
                JOptionPane.showMessageDialog(this, "You have reached your destination! Click 'End Travel' to stop sharing.",
                        "Destination Reached", JOptionPane.INFORMATION_MESSAGE);
                return;
            }
            double[] pt = activeWaypoints.get(waypointIndex++);
            latField.setText(String.format("%.6f", pt[0]));
            lngField.setText(String.format("%.6f", pt[1]));
            liveMapPanel.setLiveLocation(pt[0], pt[1]);
            try {
                locationDao.updateLiveCoordinates(currentUser.getUserId(), pt[0], pt[1]);
            } catch (SQLException ignored) {
            }
        });
        simulationTimer.start();
    }

    private void handleStartTravelQuiet() {
        try {
            double lat = Double.parseDouble(latField.getText().trim());
            double lng = Double.parseDouble(lngField.getText().trim());
            locationDao.startTravel(currentUser.getUserId(), lat, lng, "[]");
            refreshSessionState();
        } catch (Exception ignored) {
        }
    }

    public void handleEndTravel() {
        if (simulationTimer != null && simulationTimer.isRunning()) {
            simulationTimer.stop();
            simulateStepBtn.setText("Auto-Move Along Route");
        }
        try {
            locationDao.stopTravel(currentUser.getUserId());
            refreshSessionState();
            JOptionPane.showMessageDialog(this,
                    "Travel ended. Live location sharing is now stopped in MySQL.",
                    "Travel Ended", JOptionPane.INFORMATION_MESSAGE);
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Database error: " + ex.getMessage(),
                    "JDBC Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}
