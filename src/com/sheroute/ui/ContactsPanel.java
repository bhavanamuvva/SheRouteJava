package com.sheroute.ui;

import com.sheroute.dao.ContactDao;
import com.sheroute.model.EmergencyContact;
import com.sheroute.model.User;
import com.sheroute.service.ValidationService;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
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
 * Java Swing Trusted Contacts Screen (CRUD backed by MySQL {@code emergency_contacts}).
 */
public class ContactsPanel extends JPanel {
    private final User currentUser;
    private final ContactDao contactDao;
    private final Runnable onContactsChanged;

    private JTextField nameField;
    private JTextField phoneField;
    private JTextField relationField;
    private DefaultTableModel tableModel;
    private JTable contactsTable;
    private List<EmergencyContact> contacts = new ArrayList<>();

    public ContactsPanel(User currentUser, ContactDao contactDao, Runnable onContactsChanged) {
        this.currentUser = currentUser;
        this.contactDao = contactDao;
        this.onContactsChanged = onContactsChanged;

        setLayout(new BorderLayout(14, 14));
        setBackground(Theme.BG);
        setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));
        initComponents();
        loadContacts();
    }

    private void initComponents() {
        JPanel formCard = Theme.createCardPanel();
        formCard.setLayout(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 8, 6, 8);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        nameField = new JTextField(16);
        phoneField = new JTextField(14);
        relationField = new JTextField(14);

        gbc.gridx = 0; gbc.gridy = 0;
        formCard.add(Theme.createLabel("Contact Name:", Theme.BODY_FONT, Theme.TEXT_DARK), gbc);
        gbc.gridx = 1; gbc.weightx = 0.35;
        formCard.add(nameField, gbc);

        gbc.gridx = 2; gbc.weightx = 0.0;
        formCard.add(Theme.createLabel("Phone Number:", Theme.BODY_FONT, Theme.TEXT_DARK), gbc);
        gbc.gridx = 3; gbc.weightx = 0.3;
        formCard.add(phoneField, gbc);

        gbc.gridx = 4; gbc.weightx = 0.0;
        formCard.add(Theme.createLabel("Relationship:", Theme.BODY_FONT, Theme.TEXT_DARK), gbc);
        gbc.gridx = 5; gbc.weightx = 0.3;
        formCard.add(relationField, gbc);

        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btnPanel.setOpaque(false);

        JButton addBtn = Theme.createPrimaryButton("Add Contact");
        addBtn.addActionListener(e -> handleAdd());
        JButton updateBtn = Theme.createSecondaryButton("Update Selected");
        updateBtn.addActionListener(e -> handleUpdate());
        JButton deleteBtn = Theme.createAccentButton("Delete Selected");
        deleteBtn.addActionListener(e -> handleDelete());

        btnPanel.add(addBtn);
        btnPanel.add(updateBtn);
        btnPanel.add(deleteBtn);

        gbc.gridx = 0; gbc.gridy = 1; gbc.gridwidth = 6;
        formCard.add(btnPanel, gbc);
        add(formCard, BorderLayout.NORTH);

        JPanel tableCard = Theme.createCardPanel();
        tableCard.setLayout(new BorderLayout(0, 10));
        tableCard.add(Theme.createLabel("Trusted Emergency Contacts", Theme.SUBTITLE_FONT, Theme.TEXT_DARK), BorderLayout.NORTH);

        tableModel = new DefaultTableModel(new Object[]{"ID", "Contact Name", "Phone Number", "Relationship"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        contactsTable = new JTable(tableModel);
        contactsTable.setRowHeight(26);
        contactsTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        contactsTable.setFont(Theme.BODY_FONT);
        contactsTable.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 12));
        contactsTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                populateFieldsFromSelection();
            }
        });

        tableCard.add(new JScrollPane(contactsTable), BorderLayout.CENTER);
        add(tableCard, BorderLayout.CENTER);
    }

    private void populateFieldsFromSelection() {
        int row = contactsTable.getSelectedRow();
        if (row >= 0 && row < contacts.size()) {
            EmergencyContact c = contacts.get(row);
            nameField.setText(c.getContactName());
            phoneField.setText(c.getPhoneNumber());
            relationField.setText(c.getRelationship());
        }
    }

    public final void loadContacts() {
        try {
            contacts = contactDao.findByUserId(currentUser.getUserId());
            tableModel.setRowCount(0);
            for (EmergencyContact c : contacts) {
                tableModel.addRow(new Object[]{
                        c.getContactId(),
                        c.getContactName(),
                        c.getPhoneNumber(),
                        c.getRelationship()
                });
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Failed to load contacts: " + e.getMessage(),
                    "JDBC Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void handleAdd() {
        String name = ValidationService.safeTrim(nameField.getText());
        String phone = ValidationService.safeTrim(phoneField.getText());
        String relation = ValidationService.safeTrim(relationField.getText());

        String error = ValidationService.validateContact(name, phone, relation);
        if (error != null) {
            JOptionPane.showMessageDialog(this, error, "Validation Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        try {
            contactDao.addContact(currentUser.getUserId(), name, phone, relation);
            clearFields();
            loadContacts();
            onContactsChanged.run();
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Failed to add contact: " + e.getMessage(),
                    "JDBC Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void handleUpdate() {
        int row = contactsTable.getSelectedRow();
        if (row < 0 || row >= contacts.size()) {
            JOptionPane.showMessageDialog(this, "Select a contact row to update.", "No Selection", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String name = ValidationService.safeTrim(nameField.getText());
        String phone = ValidationService.safeTrim(phoneField.getText());
        String relation = ValidationService.safeTrim(relationField.getText());

        String error = ValidationService.validateContact(name, phone, relation);
        if (error != null) {
            JOptionPane.showMessageDialog(this, error, "Validation Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        EmergencyContact selected = contacts.get(row);
        try {
            contactDao.updateContact(selected.getContactId(), currentUser.getUserId(), name, phone, relation);
            loadContacts();
            onContactsChanged.run();
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Failed to update contact: " + e.getMessage(),
                    "JDBC Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void handleDelete() {
        int row = contactsTable.getSelectedRow();
        if (row < 0 || row >= contacts.size()) {
            JOptionPane.showMessageDialog(this, "Select a contact row to delete.", "No Selection", JOptionPane.WARNING_MESSAGE);
            return;
        }

        EmergencyContact selected = contacts.get(row);
        int confirm = JOptionPane.showConfirmDialog(this,
                "Delete trusted contact '" + selected.getContactName() + "'?",
                "Confirm Delete", JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }

        try {
            contactDao.deleteContact(selected.getContactId(), currentUser.getUserId());
            clearFields();
            loadContacts();
            onContactsChanged.run();
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Failed to delete contact: " + e.getMessage(),
                    "JDBC Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void clearFields() {
        nameField.setText("");
        phoneField.setText("");
        relationField.setText("");
    }
}
