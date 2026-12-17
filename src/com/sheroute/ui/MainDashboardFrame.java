package com.sheroute.ui;

import com.sheroute.dao.ContactDao;
import com.sheroute.dao.FeedbackDao;
import com.sheroute.dao.LocationDao;
import com.sheroute.dao.RouteDao;
import com.sheroute.model.User;
import com.sheroute.service.SafetyComparisonService;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Modern Web-Style Application Frame with SheRoute Logo and a straight vertical left sidebar menu.
 */
public class MainDashboardFrame extends JFrame {
    private final User currentUser;
    private CardLayout cardLayout;
    private JPanel contentArea;
    private final Map<String, JButton> navButtons = new LinkedHashMap<>();

    private DashboardPanel dashboardPanel;
    private RouteSearchPanel searchPanel;
    private LiveLocationPanel liveLocationPanel;

    public MainDashboardFrame(User currentUser) {
        this.currentUser = currentUser;
        setTitle("SheRoute — Safety-Aware Route Finder (Vijayawada ↔ Guntur)");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1200, 760);
        setMinimumSize(new Dimension(980, 640));
        setLocationRelativeTo(null);
        initComponents();
    }

    private void initComponents() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Theme.BG);

        // Straight Vertical Left Sidebar (Logo + Vertical Menu + User Footer)
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setPreferredSize(new Dimension(235, 0));
        sidebar.setBackground(Color.WHITE);
        sidebar.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, Theme.BORDER));

        // Top Logo inside Sidebar
        JPanel logoBox = new JPanel(new BorderLayout());
        logoBox.setBackground(Color.WHITE);
        logoBox.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER),
                BorderFactory.createEmptyBorder(14, 14, 14, 14)
        ));
        logoBox.add(new SheRouteLogoPanel(false, true), BorderLayout.CENTER);
        sidebar.add(logoBox, BorderLayout.NORTH);

        // Straight Vertical Menu Items
        JPanel navList = new JPanel();
        navList.setLayout(new BoxLayout(navList, BoxLayout.Y_AXIS));
        navList.setBackground(Color.WHITE);
        navList.setBorder(BorderFactory.createEmptyBorder(14, 12, 14, 12));

        // Bottom User Info & Sign Out
        JPanel userFooter = new JPanel();
        userFooter.setLayout(new BoxLayout(userFooter, BoxLayout.Y_AXIS));
        userFooter.setBackground(new Color(0xF9, 0xF6, 0xFC));
        userFooter.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.BORDER),
                BorderFactory.createEmptyBorder(12, 14, 14, 14)
        ));
        JLabel userNameLbl = Theme.createLabel(currentUser.getFullName(), new Font("Segoe UI", Font.BOLD, 13), Theme.TEXT_DARK);
        JLabel userEmailLbl = Theme.createLabel(currentUser.getEmail(), Theme.SMALL_FONT, Theme.TEXT_MUTED);
        userNameLbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        userEmailLbl.setAlignmentX(Component.LEFT_ALIGNMENT);

        JButton logoutBtn = Theme.createSecondaryButton("Sign Out");
        logoutBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        logoutBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        logoutBtn.addActionListener(e -> {
            new LoginFrame().setVisible(true);
            dispose();
        });

        userFooter.add(userNameLbl);
        userFooter.add(Box.createVerticalStrut(2));
        userFooter.add(userEmailLbl);
        userFooter.add(Box.createVerticalStrut(10));
        userFooter.add(logoutBtn);
        sidebar.add(userFooter, BorderLayout.SOUTH);

        // CardLayout Content Area
        cardLayout = new CardLayout();
        contentArea = new JPanel(cardLayout);
        contentArea.setBackground(Theme.BG);

        ContactDao contactDao = new ContactDao();
        RouteDao routeDao = new RouteDao();
        FeedbackDao feedbackDao = new FeedbackDao();
        LocationDao locationDao = new LocationDao();
        SafetyComparisonService comparisonService = new SafetyComparisonService();

        dashboardPanel = new DashboardPanel(
                currentUser,
                contactDao,
                routeDao,
                () -> switchPage("SEARCH"),
                () -> switchPage("CONTACTS")
        );

        liveLocationPanel = new LiveLocationPanel(currentUser, locationDao, contactDao);

        searchPanel = new RouteSearchPanel(
                currentUser,
                routeDao,
                feedbackDao,
                comparisonService,
                () -> dashboardPanel.refreshData(),
                chosenRoute -> {
                    liveLocationPanel.setActiveRouteForTracking(
                            chosenRoute,
                            searchPanel.getStartLabel(),
                            searchPanel.getDestLabel()
                    );
                    liveLocationPanel.handleStartTravel();
                    switchPage("LIVE");
                },
                () -> liveLocationPanel.handleEndTravel()
        );

        ContactsPanel contactsPanel = new ContactsPanel(
                currentUser,
                contactDao,
                () -> dashboardPanel.refreshData()
        );
        EmergencySosPanel sosPanel = new EmergencySosPanel(currentUser, contactDao, routeDao);
        FeedbackPanel feedbackPanel = new FeedbackPanel(currentUser, routeDao, feedbackDao);

        contentArea.add(dashboardPanel, "DASHBOARD");
        contentArea.add(searchPanel, "SEARCH");
        contentArea.add(liveLocationPanel, "LIVE");
        contentArea.add(contactsPanel, "CONTACTS");
        contentArea.add(sosPanel, "SOS");
        contentArea.add(feedbackPanel, "FEEDBACK");

        addNavButton(navList, "DASHBOARD", "Dashboard");
        addNavButton(navList, "SEARCH", "Search & GeoMap");
        addNavButton(navList, "LIVE", "Live Location");
        addNavButton(navList, "CONTACTS", "Trusted Contacts");
        addNavButton(navList, "SOS", "Emergency SOS");
        addNavButton(navList, "FEEDBACK", "Route Feedback");
        sidebar.add(navList, BorderLayout.CENTER);

        switchPage("DASHBOARD");
        root.add(sidebar, BorderLayout.WEST);
        root.add(contentArea, BorderLayout.CENTER);
        setContentPane(root);
    }

    private void addNavButton(JPanel navList, String key, String label) {
        JButton btn = new JButton(label);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btn.setHorizontalAlignment(SwingConstants.LEFT);
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));
        btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        btn.setAlignmentX(Component.LEFT_ALIGNMENT);
        btn.addActionListener(e -> switchPage(key));
        navButtons.put(key, btn);
        navList.add(btn);
        navList.add(Box.createVerticalStrut(6));
    }

    private void switchPage(String key) {
        cardLayout.show(contentArea, key);
        for (Map.Entry<String, JButton> entry : navButtons.entrySet()) {
            boolean active = entry.getKey().equals(key);
            JButton btn = entry.getValue();
            if (active) {
                btn.setBackground(Theme.PRIMARY);
                btn.setForeground(Color.WHITE);
            } else {
                btn.setBackground(new Color(0xF6, 0xF2, 0xFA));
                btn.setForeground(Theme.TEXT_DARK);
            }
        }
    }
}
