package com.sheroute.ui;

import com.sheroute.dao.ContactDao;
import com.sheroute.dao.RouteDao;
import com.sheroute.model.EmergencyContact;
import com.sheroute.model.User;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.sql.SQLException;
import java.util.List;

/**
 * Dedicated Java Swing Emergency SOS Screen:
 * Prepares emergency alert draft for trusted contacts, logs simulated SOS to MySQL {@code sos_logs},
 * and displays recent SOS audit history.
 */
public class EmergencySosPanel extends JPanel {
    private final User currentUser;
    private final ContactDao contactDao;
    private final RouteDao routeDao;

    private JTextField latField;
    private JTextField lngField;
    private JTextField noteField;
    private JLabel contactsSummaryLabel;
    private JTextArea alertPreviewArea;
    private DefaultTableModel sosTableModel;

    public EmergencySosPanel(User currentUser, ContactDao contactDao, RouteDao routeDao) {
        this.currentUser = currentUser;
        this.contactDao = contactDao;
        this.routeDao = routeDao;

        setLayout(new BorderLayout(14, 14));
        setBackground(Theme.BG);
        setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));
        initComponents();
        refreshData();
    }

    private void initComponents() {
        JPanel topCard = Theme.createCardPanel();
        topCard.setLayout(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 8, 6, 8);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        contactsSummaryLabel = Theme.createLabel("Trusted Contacts Ready: 0", Theme.SUBTITLE_FONT, Theme.PRIMARY);
        gbc.gridx = 0; gbc.gridy = 0; gbc.gridwidth = 6;
        topCard.add(contactsSummaryLabel, gbc);

        latField = new JTextField("28.6315", 10);
        lngField = new JTextField("77.2167", 10);
        noteField = new JTextField("Need immediate assistance on my route.", 24);

        gbc.gridwidth = 1;
        gbc.gridx = 0; gbc.gridy = 1; gbc.weightx = 0.0;
        topCard.add(Theme.createLabel("Latitude:", Theme.BODY_FONT, Theme.TEXT_DARK), gbc);
        gbc.gridx = 1; gbc.weightx = 0.2;
        topCard.add(latField, gbc);

        gbc.gridx = 2; gbc.weightx = 0.0;
        topCard.add(Theme.createLabel("Longitude:", Theme.BODY_FONT, Theme.TEXT_DARK), gbc);
        gbc.gridx = 3; gbc.weightx = 0.2;
        topCard.add(lngField, gbc);

        gbc.gridx = 4; gbc.weightx = 0.0;
        topCard.add(Theme.createLabel("Emergency Note:", Theme.BODY_FONT, Theme.TEXT_DARK), gbc);
        gbc.gridx = 5; gbc.weightx = 0.5;
        topCard.add(noteField, gbc);

        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        btnRow.setOpaque(false);
        JButton refreshBtn = Theme.createSecondaryButton("Refresh");
        refreshBtn.addActionListener(e -> refreshData());

        JButton sosBtn = new JButton("ACTIVATE SIMULATED SOS");
        sosBtn.setBackground(Theme.DANGER);
        sosBtn.setForeground(Color.WHITE);
        sosBtn.setFont(new Font("Segoe UI", Font.BOLD, 13));
        sosBtn.setFocusPainted(false);
        sosBtn.setBorder(BorderFactory.createEmptyBorder(9, 18, 9, 18));
        sosBtn.addActionListener(e -> handleTriggerSos());

        btnRow.add(refreshBtn);
        btnRow.add(sosBtn);
        gbc.gridx = 0; gbc.gridy = 2; gbc.gridwidth = 6;
        topCard.add(btnRow, gbc);

        add(topCard, BorderLayout.NORTH);

        // Center: Alert Draft Preview
        JPanel previewCard = Theme.createCardPanel();
        previewCard.setLayout(new BorderLayout(0, 6));
        previewCard.add(Theme.createLabel("Emergency Alert Draft (Demonstration Mode)", Theme.SUBTITLE_FONT, Theme.DANGER), BorderLayout.NORTH);
        alertPreviewArea = new JTextArea(4, 60);
        alertPreviewArea.setEditable(false);
        alertPreviewArea.setLineWrap(true);
        alertPreviewArea.setWrapStyleWord(true);
        alertPreviewArea.setFont(Theme.BODY_FONT);
        alertPreviewArea.setBackground(new Color(0xFF, 0xF5, 0xF5));
        alertPreviewArea.setText("Click 'ACTIVATE SIMULATED SOS' to log an emergency event to MySQL (sos_logs) and generate an alert draft for your trusted contacts.");
        previewCard.add(new JScrollPane(alertPreviewArea), BorderLayout.CENTER);

        // Bottom: SOS Audit Log Table
        JPanel logCard = Theme.createCardPanel();
        logCard.setLayout(new BorderLayout(0, 8));
        logCard.add(Theme.createLabel("SOS Event Audit Log (MySQL sos_logs)", Theme.SUBTITLE_FONT, Theme.TEXT_DARK), BorderLayout.NORTH);
        sosTableModel = new DefaultTableModel(
                new Object[]{"SOS ID", "Coordinates", "Note", "Contacts Notified", "Status", "Timestamp"}, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable table = new JTable(sosTableModel);
        table.setRowHeight(25);
        table.setFont(Theme.BODY_FONT);
        table.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 12));
        logCard.add(new JScrollPane(table), BorderLayout.CENTER);

        JPanel centerStack = new JPanel(new BorderLayout(0, 12));
        centerStack.setOpaque(false);
        centerStack.add(previewCard, BorderLayout.NORTH);
        centerStack.add(logCard, BorderLayout.CENTER);
        add(centerStack, BorderLayout.CENTER);
    }

    public final void refreshData() {
        try {
            List<EmergencyContact> contacts = contactDao.findByUserId(currentUser.getUserId());
            contactsSummaryLabel.setText("Trusted Contacts Ready to Notify: " + contacts.size()
                    + (contacts.isEmpty() ? " (Add contacts in the Trusted Contacts tab)" : ""));

            sosTableModel.setRowCount(0);
            for (String[] row : routeDao.findRecentSosLogs(currentUser.getUserId(), 15)) {
                sosTableModel.addRow(row);
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Failed to load SOS data: " + e.getMessage(),
                    "JDBC Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void handleTriggerSos() {
        int confirm = JOptionPane.showConfirmDialog(
                this,
                "Trigger Simulated SOS Alert?\nThis will record an entry in MySQL sos_logs and prepare an alert draft.",
                "Confirm SOS Alert",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE
        );
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }

        Double lat = parseDoubleOrNull(latField.getText());
        Double lng = parseDoubleOrNull(lngField.getText());
        String note = noteField.getText() == null ? "" : noteField.getText().trim();

        try {
            List<EmergencyContact> contacts = contactDao.findByUserId(currentUser.getUserId());
            routeDao.logSimulatedSos(currentUser.getUserId(), lat, lng, note, contacts.size());

            StringBuilder draft = new StringBuilder();
            draft.append("[SIMULATED SOS ALERT] From: ").append(currentUser.getFullName())
                    .append(" (").append(currentUser.getPhone()).append(")\n");
            draft.append("Location: ").append(lat != null && lng != null ? lat + ", " + lng : "Not specified").append("\n");
            draft.append("Note: ").append(note.isEmpty() ? "Emergency assistance requested" : note).append("\n");
            draft.append("Recipients (").append(contacts.size()).append("): ");
            if (contacts.isEmpty()) {
                draft.append("None saved");
            } else {
                for (int i = 0; i < contacts.size(); i++) {
                    if (i > 0) draft.append(", ");
                    draft.append(contacts.get(i).getContactName()).append(" (").append(contacts.get(i).getPhoneNumber()).append(")");
                }
            }
            alertPreviewArea.setText(draft.toString());
            refreshData();
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Error logging SOS: " + e.getMessage(),
                    "JDBC Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private Double parseDoubleOrNull(String text) {
        try {
            return text == null || text.trim().isEmpty() ? null : Double.parseDouble(text.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
