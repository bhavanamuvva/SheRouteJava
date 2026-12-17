package com.sheroute.ui;

import com.sheroute.dao.ContactDao;
import com.sheroute.dao.RouteDao;
import com.sheroute.model.Journey;
import com.sheroute.model.User;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.sql.SQLException;
import java.text.SimpleDateFormat;
import java.util.List;

/**
 * Java Swing Dashboard Screen: summary metrics, recent journeys, and quick actions.
 */
public class DashboardPanel extends JPanel {
    private final User currentUser;
    private final ContactDao contactDao;
    private final RouteDao routeDao;
    private final Runnable onNavigateSearch;
    private final Runnable onNavigateContacts;

    private JLabel contactsCountLabel;
    private JLabel journeysCountLabel;
    private JLabel routesCountLabel;
    private DefaultTableModel journeysTableModel;

    public DashboardPanel(User currentUser, ContactDao contactDao, RouteDao routeDao,
                          Runnable onNavigateSearch, Runnable onNavigateContacts) {
        this.currentUser = currentUser;
        this.contactDao = contactDao;
        this.routeDao = routeDao;
        this.onNavigateSearch = onNavigateSearch;
        this.onNavigateContacts = onNavigateContacts;

        setLayout(new BorderLayout(16, 16));
        setBackground(Theme.BG);
        setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));
        initComponents();
        refreshData();
    }

    private void initComponents() {
        // Top Welcome + Quick Actions
        JPanel topPanel = new JPanel(new BorderLayout(12, 12));
        topPanel.setOpaque(false);

        JPanel welcomeBox = new JPanel();
        welcomeBox.setLayout(new BoxLayout(welcomeBox, BoxLayout.Y_AXIS));
        welcomeBox.setOpaque(false);
        welcomeBox.add(Theme.createLabel("Welcome back, " + currentUser.getFullName(), Theme.TITLE_FONT, Theme.TEXT_DARK));
        welcomeBox.add(Box.createVerticalStrut(4));
        welcomeBox.add(Theme.createLabel("Account: " + currentUser.getEmail() + "  |  Phone: " + currentUser.getPhone(),
                Theme.SMALL_FONT, Theme.TEXT_MUTED));
        topPanel.add(welcomeBox, BorderLayout.WEST);

        JPanel quickActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        quickActions.setOpaque(false);
        JButton searchBtn = Theme.createPrimaryButton("Search & Compare Routes");
        searchBtn.addActionListener(e -> onNavigateSearch.run());
        JButton contactsBtn = Theme.createSecondaryButton("Manage Contacts");
        contactsBtn.addActionListener(e -> onNavigateContacts.run());
        JButton sosBtn = new JButton("Simulated SOS Alert");
        sosBtn.setBackground(Theme.DANGER);
        sosBtn.setForeground(Color.WHITE);
        sosBtn.setFont(new Font("Segoe UI", Font.BOLD, 13));
        sosBtn.setFocusPainted(false);
        sosBtn.setBorder(BorderFactory.createEmptyBorder(8, 14, 8, 14));
        sosBtn.addActionListener(e -> triggerSimulatedSos());

        quickActions.add(searchBtn);
        quickActions.add(contactsBtn);
        quickActions.add(sosBtn);
        topPanel.add(quickActions, BorderLayout.EAST);

        // Summary Metric Cards
        JPanel statsGrid = new JPanel(new GridLayout(1, 3, 14, 0));
        statsGrid.setOpaque(false);

        contactsCountLabel = new JLabel("0");
        journeysCountLabel = new JLabel("0");
        routesCountLabel = new JLabel("0");

        statsGrid.add(buildMetricCard("Trusted Contacts", contactsCountLabel, "Saved in MySQL emergency_contacts", Theme.PRIMARY));
        statsGrid.add(buildMetricCard("Saved Journeys", journeysCountLabel, "Logged in MySQL journeys", Theme.ACCENT));
        statsGrid.add(buildMetricCard("Monitored Routes", routesCountLabel, "Available in route_safety_data", Theme.TEAL));

        JPanel northContainer = new JPanel(new BorderLayout(0, 14));
        northContainer.setOpaque(false);
        northContainer.add(topPanel, BorderLayout.NORTH);
        northContainer.add(statsGrid, BorderLayout.CENTER);
        add(northContainer, BorderLayout.NORTH);

        // Recent Journeys Table
        JPanel tableCard = Theme.createCardPanel();
        tableCard.setLayout(new BorderLayout(0, 10));

        JPanel tableHeader = new JPanel(new BorderLayout());
        tableHeader.setOpaque(false);
        tableHeader.add(Theme.createLabel("Recent Saved Journeys", Theme.SUBTITLE_FONT, Theme.TEXT_DARK), BorderLayout.WEST);
        JButton refreshBtn = Theme.createSecondaryButton("Refresh");
        refreshBtn.addActionListener(e -> refreshData());
        tableHeader.add(refreshBtn, BorderLayout.EAST);
        tableCard.add(tableHeader, BorderLayout.NORTH);

        journeysTableModel = new DefaultTableModel(
                new Object[]{"ID", "Start Location", "Destination", "Selected Route", "Distance (km)", "Est. Time (min)", "Created At"}, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        JTable table = new JTable(journeysTableModel);
        table.setRowHeight(26);
        table.setFont(Theme.BODY_FONT);
        table.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 12));
        tableCard.add(new JScrollPane(table), BorderLayout.CENTER);

        add(tableCard, BorderLayout.CENTER);
    }

    private JPanel buildMetricCard(String title, JLabel valueLabel, String caption, Color accentColor) {
        JPanel card = Theme.createCardPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));

        JLabel titleLbl = Theme.createLabel(title, Theme.SUBTITLE_FONT, Theme.TEXT_MUTED);
        valueLabel.setFont(new Font("Segoe UI", Font.BOLD, 28));
        valueLabel.setForeground(accentColor);
        JLabel capLbl = Theme.createLabel(caption, Theme.SMALL_FONT, Theme.TEXT_MUTED);

        card.add(titleLbl);
        card.add(Box.createVerticalStrut(6));
        card.add(valueLabel);
        card.add(Box.createVerticalStrut(4));
        card.add(capLbl);
        return card;
    }

    public final void refreshData() {
        try {
            int contactCount = contactDao.countByUserId(currentUser.getUserId());
            int journeyCount = routeDao.countJourneysByUserId(currentUser.getUserId());
            int routeCount = routeDao.countMonitoredRoutes();

            contactsCountLabel.setText(String.valueOf(contactCount));
            journeysCountLabel.setText(String.valueOf(journeyCount));
            routesCountLabel.setText(String.valueOf(routeCount));

            journeysTableModel.setRowCount(0);
            List<Journey> journeys = routeDao.findRecentJourneys(currentUser.getUserId(), 15);
            SimpleDateFormat fmt = new SimpleDateFormat("yyyy-MM-dd HH:mm");
            for (Journey j : journeys) {
                journeysTableModel.addRow(new Object[]{
                        j.getJourneyId(),
                        j.getStartLocation(),
                        j.getDestination(),
                        j.getSelectedRoute(),
                        String.format("%.2f", j.getDistanceKm()),
                        j.getEstimatedTimeMin(),
                        j.getCreatedAt() != null ? fmt.format(j.getCreatedAt()) : ""
                });
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Failed to load dashboard data: " + e.getMessage(),
                    "Database Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void triggerSimulatedSos() {
        String note = JOptionPane.showInputDialog(this,
                "Enter an optional note for this simulated SOS log:",
                "Confirm Simulated SOS Alert",
                JOptionPane.WARNING_MESSAGE);
        if (note == null) {
            return;
        }
        try {
            int contactCount = contactDao.countByUserId(currentUser.getUserId());
            routeDao.logSimulatedSos(currentUser.getUserId(), note.trim(), contactCount);
            JOptionPane.showMessageDialog(this,
                    "Simulated SOS alert logged to MySQL (sos_logs).\nTrusted contacts on file: " + contactCount,
                    "SOS Logged",
                    JOptionPane.INFORMATION_MESSAGE);
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Error logging SOS: " + e.getMessage(),
                    "Database Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}
