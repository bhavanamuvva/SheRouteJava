package com.sheroute.ui;

import com.sheroute.dao.FeedbackDao;
import com.sheroute.dao.RouteDao;
import com.sheroute.model.RouteComparisonResult;
import com.sheroute.model.RouteSafetyData;
import com.sheroute.model.User;
import com.sheroute.service.SafetyComparisonService;
import com.sheroute.service.ValidationService;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Java Swing Search & Compare Screen with integrated RouteMapPanel.
 */
public class RouteSearchPanel extends JPanel {
    private final User currentUser;
    private final RouteDao routeDao;
    private final FeedbackDao feedbackDao;
    private final SafetyComparisonService comparisonService;
    private final Runnable onJourneySaved;
    private final java.util.function.Consumer<RouteComparisonResult> onStartLiveTravel;
    private final Runnable onEndTravel;

    private JComboBox<String> startCombo;
    private JComboBox<String> destCombo;
    private JComboBox<String> aloneCombo;
    private JComboBox<SafetyComparisonService.RoutePreference> preferenceCombo;
    private JTextField filterKeywordField;
    private JLabel aloneWarningLabel;
    private DefaultTableModel resultsTableModel;
    private JTable resultsTable;
    private RouteMapPanel mapPanel;
    private JTextArea comparisonSummaryArea;

    private List<RouteComparisonResult> lastResults = new ArrayList<>();

    public RouteSearchPanel(User currentUser, RouteDao routeDao, FeedbackDao feedbackDao,
                             SafetyComparisonService comparisonService, Runnable onJourneySaved,
                             java.util.function.Consumer<RouteComparisonResult> onStartLiveTravel,
                             Runnable onEndTravel) {
        this.currentUser = currentUser;
        this.routeDao = routeDao;
        this.feedbackDao = feedbackDao;
        this.comparisonService = comparisonService;
        this.onJourneySaved = onJourneySaved;
        this.onStartLiveTravel = onStartLiveTravel;
        this.onEndTravel = onEndTravel;

        setLayout(new BorderLayout(12, 12));
        setBackground(Theme.BG);
        setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));
        initComponents();
    }

    private void initComponents() {
        // Search Form Card
        JPanel formCard = Theme.createCardPanel();
        formCard.setLayout(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 8, 6, 8);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        String[] presets = SafetyComparisonService.getPresetLocationNames();
        startCombo = new JComboBox<>(presets);
        startCombo.setEditable(true);
        startCombo.setSelectedItem("Vijayawada Railway Station");

        destCombo = new JComboBox<>(presets);
        destCombo.setEditable(true);
        destCombo.setSelectedItem("Guntur Junction Railway Station");

        aloneCombo = new JComboBox<>(new String[]{"Yes (Alone)", "No (With Someone)"});
        aloneCombo.addActionListener(e -> updateAloneWarning());

        preferenceCombo = new JComboBox<>(SafetyComparisonService.RoutePreference.values());
        filterKeywordField = new JTextField(12);

        gbc.gridx = 0; gbc.gridy = 0; gbc.weightx = 0.0;
        formCard.add(Theme.createLabel("Start Location:", Theme.BODY_FONT, Theme.TEXT_DARK), gbc);
        gbc.gridx = 1; gbc.weightx = 0.35;
        formCard.add(startCombo, gbc);

        gbc.gridx = 2; gbc.weightx = 0.0;
        formCard.add(Theme.createLabel("Destination:", Theme.BODY_FONT, Theme.TEXT_DARK), gbc);
        gbc.gridx = 3; gbc.weightx = 0.35;
        formCard.add(destCombo, gbc);

        gbc.gridx = 4; gbc.weightx = 0.0;
        formCard.add(Theme.createLabel("Filter:", Theme.BODY_FONT, Theme.TEXT_DARK), gbc);
        gbc.gridx = 5; gbc.weightx = 0.2;
        formCard.add(filterKeywordField, gbc);

        // Second row: Are you alone? + Route Preference (Safest / Fastest / Safe & Fastest) + Search button
        gbc.gridx = 0; gbc.gridy = 1; gbc.weightx = 0.0;
        formCard.add(Theme.createLabel("Are you alone?", Theme.BODY_FONT, Theme.TEXT_DARK), gbc);
        gbc.gridx = 1; gbc.weightx = 0.35;
        formCard.add(aloneCombo, gbc);

        gbc.gridx = 2; gbc.weightx = 0.0;
        formCard.add(Theme.createLabel("Route Option:", Theme.BODY_FONT, Theme.TEXT_DARK), gbc);
        gbc.gridx = 3; gbc.weightx = 0.35;
        formCard.add(preferenceCombo, gbc);

        JButton searchBtn = Theme.createPrimaryButton("Search & Compare");
        searchBtn.addActionListener(e -> handleSearch());
        gbc.gridx = 4; gbc.gridwidth = 2; gbc.weightx = 0.2;
        formCard.add(searchBtn, gbc);

        // Warning banner for solo travel on unsafe paths
        aloneWarningLabel = new JLabel(" ");
        aloneWarningLabel.setFont(new Font("Segoe UI", Font.BOLD, 13));
        aloneWarningLabel.setForeground(Theme.DANGER);
        aloneWarningLabel.setVisible(false);
        gbc.gridx = 0; gbc.gridy = 2; gbc.gridwidth = 6; gbc.weightx = 1.0;
        formCard.add(aloneWarningLabel, gbc);

        add(formCard, BorderLayout.NORTH);

        // Center SplitPane: Table on Left, RouteMapPanel on Right
        JPanel tableCard = Theme.createCardPanel();
        tableCard.setLayout(new BorderLayout(0, 8));
        tableCard.add(Theme.createLabel("Route Alternatives (Ranked Safest First)",
                Theme.SUBTITLE_FONT, Theme.TEXT_DARK), BorderLayout.NORTH);

        resultsTableModel = new DefaultTableModel(
                new Object[]{"Rank", "Route Name", "Dist (km)", "Time (min)", "Lighting", "Concerns", "Score", "Assessment"}, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        resultsTable = new JTable(resultsTableModel);
        resultsTable.setRowHeight(26);
        resultsTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        resultsTable.setFont(Theme.BODY_FONT);
        resultsTable.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 12));
        resultsTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && resultsTable.getSelectedRow() >= 0) {
                mapPanel.setSelectedIndex(resultsTable.getSelectedRow());
                updateAloneWarning();
            }
        });
        tableCard.add(new JScrollPane(resultsTable), BorderLayout.CENTER);

        JPanel actionRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actionRow.setOpaque(false);
        JButton saveBtn = Theme.createAccentButton("Select & Save Journey");
        saveBtn.addActionListener(e -> handleSaveSelectedJourney());
        JButton startLiveBtn = Theme.createPrimaryButton("Start Live Travel");
        startLiveBtn.addActionListener(e -> handleStartLiveTravel());
        JButton endLiveBtn = Theme.createSecondaryButton("End Travel");
        endLiveBtn.setForeground(Theme.DANGER);
        endLiveBtn.addActionListener(e -> {
            if (onEndTravel != null) onEndTravel.run();
        });
        actionRow.add(saveBtn);
        actionRow.add(startLiveBtn);
        actionRow.add(endLiveBtn);
        tableCard.add(actionRow, BorderLayout.SOUTH);

        JPanel mapCard = Theme.createCardPanel();
        mapCard.setLayout(new BorderLayout(0, 8));
        mapCard.add(Theme.createLabel("Route Map Preview", Theme.SUBTITLE_FONT, Theme.PRIMARY), BorderLayout.NORTH);
        mapPanel = new RouteMapPanel();
        mapCard.add(mapPanel, BorderLayout.CENTER);

        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, tableCard, mapCard);
        splitPane.setResizeWeight(0.58);
        splitPane.setDividerSize(8);
        splitPane.setBorder(null);
        add(splitPane, BorderLayout.CENTER);

        // Bottom Comparison Summary Box
        JPanel summaryCard = Theme.createCardPanel();
        summaryCard.setLayout(new BorderLayout(0, 6));
        summaryCard.add(Theme.createLabel("Core Java Comparison Analysis", Theme.SUBTITLE_FONT, Theme.PRIMARY), BorderLayout.NORTH);

        comparisonSummaryArea = new JTextArea(4, 60);
        comparisonSummaryArea.setEditable(false);
        comparisonSummaryArea.setLineWrap(true);
        comparisonSummaryArea.setWrapStyleWord(true);
        comparisonSummaryArea.setFont(Theme.BODY_FONT);
        comparisonSummaryArea.setBackground(new Color(0xFB, 0xF9, 0xFD));
        comparisonSummaryArea.setText("Enter any start location and destination (preset or custom city/landmark), then click 'Search & Compare'.");
        summaryCard.add(new JScrollPane(comparisonSummaryArea), BorderLayout.CENTER);

        add(summaryCard, BorderLayout.SOUTH);
    }

    private void handleSearch() {
        String start = ValidationService.safeTrim(String.valueOf(startCombo.getSelectedItem()));
        String dest = ValidationService.safeTrim(String.valueOf(destCombo.getSelectedItem()));
        String keyword = filterKeywordField.getText();

        String error = ValidationService.validateRouteSearch(start, dest);
        if (error != null) {
            JOptionPane.showMessageDialog(this, error, "Input Validation", JOptionPane.WARNING_MESSAGE);
            return;
        }

        try {
            List<RouteSafetyData> safetyRows = routeDao.findRouteSafetyData(keyword);
            if (safetyRows.isEmpty()) {
                resultsTableModel.setRowCount(0);
                lastResults.clear();
                mapPanel.setRoutes(lastResults, 0, start, dest);
                comparisonSummaryArea.setText("No routes matched your filter keyword in route_safety_data.");
                return;
            }

            Map<String, FeedbackDao.FeedbackStats> feedbackStats = feedbackDao.getAggregatedStatsByRoute();
            SafetyComparisonService.RoutePreference pref =
                    (SafetyComparisonService.RoutePreference) preferenceCombo.getSelectedItem();
            lastResults = comparisonService.compareRoutes(start, dest, safetyRows, feedbackStats, pref);

            resultsTableModel.setRowCount(0);
            for (int i = 0; i < lastResults.size(); i++) {
                RouteComparisonResult r = lastResults.get(i);
                RouteSafetyData s = r.getSafetyData();
                String rank = r.isRecommended() ? "#1 (" + pref + ")" : "#" + (i + 1);
                resultsTableModel.addRow(new Object[]{
                        rank,
                        s.getRouteName(),
                        String.format("%.2f", r.getDistanceKm()),
                        r.getEstimatedMinutes(),
                        (int) r.getLightingComponent() + "/100",
                        s.getReportedConcerns(),
                        String.format("%.1f", r.getIndicativeScore()),
                        r.getRatingLabel()
                });
            }
            if (!lastResults.isEmpty()) {
                resultsTable.setRowSelectionInterval(0, 0);
            }
            mapPanel.setRoutes(lastResults, 0, start, dest);
            comparisonSummaryArea.setText(comparisonService.buildComparisonSummary(lastResults));
            updateAloneWarning();
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Database query error: " + e.getMessage(),
                    "JDBC Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private boolean isTravelingAlone() {
        return aloneCombo != null && aloneCombo.getSelectedIndex() == 0;
    }

    private void updateAloneWarning() {
        int row = resultsTable.getSelectedRow();
        if (row < 0 || row >= lastResults.size()) {
            aloneWarningLabel.setVisible(false);
            return;
        }
        RouteComparisonResult selected = lastResults.get(row);
        if (comparisonService.isChosenPathUnsafeWhenAlone(isTravelingAlone(), selected)) {
            aloneWarningLabel.setText("WARNING: Your choosing path is not safe! You are traveling alone — consider the Safest route.");
            aloneWarningLabel.setVisible(true);
        } else {
            aloneWarningLabel.setVisible(false);
        }
    }

    public String getStartLabel() {
        return ValidationService.safeTrim(String.valueOf(startCombo.getSelectedItem()));
    }

    public String getDestLabel() {
        return ValidationService.safeTrim(String.valueOf(destCombo.getSelectedItem()));
    }

    private void handleStartLiveTravel() {
        int row = resultsTable.getSelectedRow();
        if (row < 0 || row >= lastResults.size()) {
            JOptionPane.showMessageDialog(this, "Please search and select a route row first.",
                    "No Route Selected", JOptionPane.WARNING_MESSAGE);
            return;
        }
        RouteComparisonResult chosen = lastResults.get(row);
        if (onStartLiveTravel != null) {
            onStartLiveTravel.accept(chosen);
        }
    }

    private void handleSaveSelectedJourney() {
        int row = resultsTable.getSelectedRow();
        if (row < 0 || row >= lastResults.size()) {
            JOptionPane.showMessageDialog(this, "Please search and select a route row first.",
                    "No Route Selected", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String start = ValidationService.safeTrim(String.valueOf(startCombo.getSelectedItem()));
        String dest = ValidationService.safeTrim(String.valueOf(destCombo.getSelectedItem()));
        RouteComparisonResult chosen = lastResults.get(row);

        if (comparisonService.isChosenPathUnsafeWhenAlone(isTravelingAlone(), chosen)) {
            int proceed = JOptionPane.showConfirmDialog(
                    this,
                    "Your choosing path is not safe!\n"
                            + "Route: " + chosen.getSafetyData().getRouteName()
                            + " (Safety Score: " + String.format("%.1f", chosen.getIndicativeScore()) + "/100)\n\n"
                            + "Since you are traveling alone, we recommend selecting the Safest route.\n"
                            + "Do you still want to save this route?",
                    "Solo Travel Safety Warning",
                    JOptionPane.YES_NO_OPTION,
                    JOptionPane.WARNING_MESSAGE
            );
            if (proceed != JOptionPane.YES_OPTION) {
                return;
            }
        }

        try {
            routeDao.saveJourney(
                    currentUser.getUserId(),
                    start,
                    dest,
                    chosen.getDistanceKm(),
                    chosen.getEstimatedMinutes(),
                    chosen.getSafetyData().getRouteName()
            );
            JOptionPane.showMessageDialog(this,
                    "Journey saved to MySQL!\nRoute: " + chosen.getSafetyData().getRouteName(),
                    "Journey Saved", JOptionPane.INFORMATION_MESSAGE);
            onJourneySaved.run();
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Failed to save journey: " + e.getMessage(),
                    "JDBC Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}
