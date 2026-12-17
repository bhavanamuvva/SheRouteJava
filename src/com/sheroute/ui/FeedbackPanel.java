package com.sheroute.ui;

import com.sheroute.dao.FeedbackDao;
import com.sheroute.dao.RouteDao;
import com.sheroute.model.RouteFeedback;
import com.sheroute.model.RouteSafetyData;
import com.sheroute.model.User;
import com.sheroute.service.ValidationService;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Dedicated Java Swing Community Route Feedback Screen backed by MySQL {@code route_feedback}.
 */
public class FeedbackPanel extends JPanel {
    private final User currentUser;
    private final RouteDao routeDao;
    private final FeedbackDao feedbackDao;

    private JComboBox<String> routeCombo;
    private JComboBox<Integer> ratingCombo;
    private JComboBox<String> lightsCombo;
    private JTextField experienceField;
    private JCheckBox problemCheck;
    private JTextField problemDetailsField;
    private DefaultTableModel tableModel;

    private List<RouteSafetyData> availableRoutes = new ArrayList<>();

    public FeedbackPanel(User currentUser, RouteDao routeDao, FeedbackDao feedbackDao) {
        this.currentUser = currentUser;
        this.routeDao = routeDao;
        this.feedbackDao = feedbackDao;

        setLayout(new BorderLayout(14, 14));
        setBackground(Theme.BG);
        setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));
        initComponents();
        loadData();
    }

    private void initComponents() {
        JPanel formCard = Theme.createCardPanel();
        formCard.setLayout(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 8, 6, 8);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        routeCombo = new JComboBox<>();
        ratingCombo = new JComboBox<>(new Integer[]{5, 4, 3, 2, 1});
        lightsCombo = new JComboBox<>(new String[]{"none", "some", "many"});
        experienceField = new JTextField(24);
        problemCheck = new JCheckBox("Report a route problem");
        problemCheck.setOpaque(false);
        problemDetailsField = new JTextField(20);

        gbc.gridx = 0; gbc.gridy = 0;
        formCard.add(Theme.createLabel("Route:", Theme.BODY_FONT, Theme.TEXT_DARK), gbc);
        gbc.gridx = 1; gbc.weightx = 0.4;
        formCard.add(routeCombo, gbc);

        gbc.gridx = 2; gbc.weightx = 0.0;
        formCard.add(Theme.createLabel("Rating (1-5):", Theme.BODY_FONT, Theme.TEXT_DARK), gbc);
        gbc.gridx = 3; gbc.weightx = 0.15;
        formCard.add(ratingCombo, gbc);

        gbc.gridx = 4; gbc.weightx = 0.0;
        formCard.add(Theme.createLabel("Broken Streetlights:", Theme.BODY_FONT, Theme.TEXT_DARK), gbc);
        gbc.gridx = 5; gbc.weightx = 0.2;
        formCard.add(lightsCombo, gbc);

        gbc.gridx = 0; gbc.gridy = 1; gbc.weightx = 0.0;
        formCard.add(Theme.createLabel("Experience Summary:", Theme.BODY_FONT, Theme.TEXT_DARK), gbc);
        gbc.gridx = 1; gbc.gridwidth = 3; gbc.weightx = 0.6;
        formCard.add(experienceField, gbc);

        gbc.gridx = 4; gbc.gridwidth = 1; gbc.weightx = 0.0;
        formCard.add(problemCheck, gbc);
        gbc.gridx = 5; gbc.weightx = 0.3;
        formCard.add(problemDetailsField, gbc);

        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btnRow.setOpaque(false);
        JButton refreshBtn = Theme.createSecondaryButton("Refresh");
        refreshBtn.addActionListener(e -> loadData());
        JButton submitBtn = Theme.createPrimaryButton("Submit Feedback");
        submitBtn.addActionListener(e -> handleSubmit());
        btnRow.add(refreshBtn);
        btnRow.add(submitBtn);

        gbc.gridx = 0; gbc.gridy = 2; gbc.gridwidth = 6;
        formCard.add(btnRow, gbc);
        add(formCard, BorderLayout.NORTH);

        JPanel tableCard = Theme.createCardPanel();
        tableCard.setLayout(new BorderLayout(0, 8));
        tableCard.add(Theme.createLabel("Recent Community Route Feedback (Affects Live Safety Scores)",
                Theme.SUBTITLE_FONT, Theme.TEXT_DARK), BorderLayout.NORTH);

        tableModel = new DefaultTableModel(
                new Object[]{"ID", "Route Name", "Rating", "Broken Lights", "Problem?", "Experience Summary", "Date"}, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        JTable table = new JTable(tableModel);
        table.setRowHeight(26);
        table.setFont(Theme.BODY_FONT);
        table.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 12));
        tableCard.add(new JScrollPane(table), BorderLayout.CENTER);
        add(tableCard, BorderLayout.CENTER);
    }

    public final void loadData() {
        try {
            availableRoutes = routeDao.findRouteSafetyData("");
            routeCombo.removeAllItems();
            for (RouteSafetyData r : availableRoutes) {
                routeCombo.addItem(r.getRouteName());
            }

            tableModel.setRowCount(0);
            for (RouteFeedback fb : feedbackDao.findRecentFeedback(25)) {
                tableModel.addRow(new Object[]{
                        fb.getFeedbackId(),
                        fb.getRouteName(),
                        fb.getRouteRating() + " / 5",
                        fb.getBrokenStreetlights(),
                        fb.isHasRouteProblem() ? "Yes: " + ValidationService.safeTrim(fb.getProblemDetails()) : "No",
                        fb.getExperienceSummary(),
                        fb.getCreatedAt()
                });
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Failed to load feedback: " + e.getMessage(),
                    "JDBC Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void handleSubmit() {
        int idx = routeCombo.getSelectedIndex();
        if (idx < 0 || idx >= availableRoutes.size()) {
            JOptionPane.showMessageDialog(this, "No route selected.", "Validation", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String summary = ValidationService.safeTrim(experienceField.getText());
        if (summary.length() < 3) {
            JOptionPane.showMessageDialog(this, "Please enter a brief experience summary.", "Validation", JOptionPane.WARNING_MESSAGE);
            return;
        }

        RouteSafetyData selectedRoute = availableRoutes.get(idx);
        RouteFeedback fb = new RouteFeedback();
        fb.setUserId(currentUser.getUserId());
        fb.setRouteId(selectedRoute.getRouteId());
        fb.setRouteName(selectedRoute.getRouteName());
        fb.setRouteRating((Integer) ratingCombo.getSelectedItem());
        fb.setBrokenStreetlights(String.valueOf(lightsCombo.getSelectedItem()));
        fb.setExperienceSummary(summary);
        fb.setHasRouteProblem(problemCheck.isSelected());
        fb.setProblemDetails(problemCheck.isSelected() ? ValidationService.safeTrim(problemDetailsField.getText()) : null);

        try {
            feedbackDao.submitFeedback(fb);
            experienceField.setText("");
            problemDetailsField.setText("");
            problemCheck.setSelected(false);
            loadData();
            JOptionPane.showMessageDialog(this, "Feedback saved to MySQL! Safety scores will reflect your report.",
                    "Feedback Submitted", JOptionPane.INFORMATION_MESSAGE);
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Failed to submit feedback: " + e.getMessage(),
                    "JDBC Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}
