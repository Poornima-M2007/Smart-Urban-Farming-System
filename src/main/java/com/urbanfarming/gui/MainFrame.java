package com.urbanfarming.gui;

import com.urbanfarming.alerts.AlertMonitorScheduler;
import com.urbanfarming.alerts.AlertService;
import com.urbanfarming.exceptions.DatabaseException;
import com.urbanfarming.model.AlertSeverity;
import com.urbanfarming.reports.ReportGenerator;
import com.urbanfarming.service.CropService;
import com.urbanfarming.service.IrrigationService;
import com.urbanfarming.service.MonitoringService;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Main Smart Agriculture Dashboard window integrating Sidebar navigation,
 * Dashboard Home, Crop Management, Microclimate Monitoring, Irrigation,
 * Alerts, and Report Export modules.
 */
public class MainFrame extends JFrame {

    private static final String VIEW_DASHBOARD = "DASHBOARD";
    private static final String VIEW_CROPS = "CROPS";
    private static final String VIEW_MONITORING = "MONITORING";
    private static final String VIEW_ALERTS = "ALERTS";

    private final AlertService alertService;
    private final AlertMonitorScheduler scheduler;

    private final DashboardPanel dashboardPanel;
    private final CropPanel cropPanel;
    private final MonitoringPanel monitoringPanel;
    private final AlertsReportsPanel alertsReportsPanel;

    private final CardLayout cardLayout = new CardLayout();
    private final JPanel contentDeck = new JPanel(cardLayout);
    private final Map<String, JButton> navButtons = new LinkedHashMap<>();
    private final Map<String, UiIcons.Kind> navIconKinds = new LinkedHashMap<>();

    private final JLabel statusLabel = new JLabel("Ready");
    private final JLabel sidebarMonitorLabel = new JLabel("Auto-Monitor: Stopped");
    private String activeView = VIEW_DASHBOARD;

    public MainFrame(CropService cropService,
                     MonitoringService monitoringService,
                     IrrigationService irrigationService,
                     AlertService alertService,
                     AlertMonitorScheduler scheduler,
                     List<ReportGenerator> reportGenerators) {
        super("Smart Urban Farming and Microclimate Monitoring System");
        this.alertService = alertService;
        this.scheduler = scheduler;

        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setSize(1260, 800);
        setMinimumSize(new Dimension(920, 620));
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        dashboardPanel = new DashboardPanel(
                cropService, monitoringService, irrigationService, alertService,
                this::showView
        );

        alertsReportsPanel = new AlertsReportsPanel(
                cropService, monitoringService, irrigationService,
                alertService, scheduler, reportGenerators,
                () -> {
                    dashboardPanel.refreshData();
                    updateStatusBar();
                }
        );

        monitoringPanel = new MonitoringPanel(
                cropService, monitoringService, irrigationService,
                () -> {
                    alertsReportsPanel.refreshAlerts();
                    dashboardPanel.refreshData();
                    updateStatusBar();
                }
        );

        cropPanel = new CropPanel(
                cropService,
                () -> {
                    monitoringPanel.refreshCrops();
                    monitoringPanel.refreshTables();
                    alertsReportsPanel.refreshAlerts();
                    dashboardPanel.refreshData();
                    updateStatusBar();
                }
        );

        contentDeck.setBackground(UiTheme.BG_CANVAS);
        contentDeck.add(dashboardPanel, VIEW_DASHBOARD);
        contentDeck.add(cropPanel, VIEW_CROPS);
        contentDeck.add(monitoringPanel, VIEW_MONITORING);
        contentDeck.add(alertsReportsPanel, VIEW_ALERTS);

        add(buildSidebar(), BorderLayout.WEST);
        add(contentDeck, BorderLayout.CENTER);
        add(buildStatusBar(), BorderLayout.SOUTH);

        showView(VIEW_DASHBOARD);
        wireRealtimeCallbacks();
        updateStatusBar();

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                scheduler.stop();
            }
        });
    }

    private JPanel buildSidebar() {
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setBackground(UiTheme.SIDEBAR_BG);
        sidebar.setPreferredSize(new Dimension(240, 0));
        sidebar.setBorder(BorderFactory.createEmptyBorder(20, 14, 16, 14));

        JPanel brandPanel = new JPanel();
        brandPanel.setOpaque(false);
        brandPanel.setLayout(new BoxLayout(brandPanel, BoxLayout.Y_AXIS));
        brandPanel.setBorder(BorderFactory.createEmptyBorder(0, 8, 22, 6));

        JLabel brandTitle = new JLabel("UrbanFarm IoT", UiIcons.of(UiIcons.Kind.CROP, 18, UiTheme.ACCENT_MINT), SwingConstants.LEFT);
        brandTitle.setIconTextGap(10);
        brandTitle.setFont(new Font("Segoe UI", Font.BOLD, 18));
        brandTitle.setForeground(UiTheme.SIDEBAR_TEXT);

        JLabel brandSubtitle = new JLabel("Microclimate Monitor");
        brandSubtitle.setFont(UiTheme.FONT_CAPTION);
        brandSubtitle.setForeground(UiTheme.SIDEBAR_MUTED);
        brandSubtitle.setBorder(BorderFactory.createEmptyBorder(0, 28, 0, 0));

        brandPanel.add(brandTitle);
        brandPanel.add(Box.createVerticalStrut(3));
        brandPanel.add(brandSubtitle);

        JPanel navList = new JPanel();
        navList.setOpaque(false);
        navList.setLayout(new BoxLayout(navList, BoxLayout.Y_AXIS));

        addNavButton(navList, VIEW_DASHBOARD, "Dashboard Home", UiIcons.Kind.DASHBOARD);
        navList.add(Box.createVerticalStrut(6));
        addNavButton(navList, VIEW_CROPS, "Crop Management", UiIcons.Kind.CROP);
        navList.add(Box.createVerticalStrut(6));
        addNavButton(navList, VIEW_MONITORING, "Monitoring & Irrigation", UiIcons.Kind.MONITORING);
        navList.add(Box.createVerticalStrut(6));
        addNavButton(navList, VIEW_ALERTS, "Alerts & Reports", UiIcons.Kind.ALERTS);

        JPanel footer = new JPanel();
        footer.setOpaque(false);
        footer.setLayout(new BoxLayout(footer, BoxLayout.Y_AXIS));
        footer.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(40, 76, 62)),
                BorderFactory.createEmptyBorder(12, 8, 0, 6)));

        JLabel dbBadge = new JLabel("MySQL JDBC: Connected");
        dbBadge.setFont(UiTheme.FONT_CAPTION);
        dbBadge.setForeground(UiTheme.ACCENT_MINT);

        sidebarMonitorLabel.setFont(UiTheme.FONT_CAPTION);
        sidebarMonitorLabel.setForeground(UiTheme.SIDEBAR_MUTED);

        footer.add(dbBadge);
        footer.add(Box.createVerticalStrut(4));
        footer.add(sidebarMonitorLabel);

        sidebar.add(brandPanel, BorderLayout.NORTH);
        sidebar.add(navList, BorderLayout.CENTER);
        sidebar.add(footer, BorderLayout.SOUTH);
        return sidebar;
    }

    private void addNavButton(JPanel container, String viewKey, String label, UiIcons.Kind iconKind) {
        JButton btn = new JButton(label);
        btn.setFont(UiTheme.FONT_BODY_BOLD);
        btn.setIconTextGap(12);
        btn.setHorizontalAlignment(SwingConstants.LEFT);
        btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        btn.setPreferredSize(new Dimension(212, 44));
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setOpaque(true);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setBorder(BorderFactory.createEmptyBorder(8, 14, 8, 12));

        btn.addActionListener(e -> showView(viewKey));
        btn.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                if (!viewKey.equals(activeView)) {
                    btn.setBackground(UiTheme.SIDEBAR_HOVER);
                }
            }

            @Override
            public void mouseExited(MouseEvent e) {
                if (!viewKey.equals(activeView)) {
                    btn.setBackground(UiTheme.SIDEBAR_BG);
                }
            }
        });

        navButtons.put(viewKey, btn);
        navIconKinds.put(viewKey, iconKind);
        container.add(btn);
    }

    public void showView(String viewKey) {
        activeView = viewKey;
        cardLayout.show(contentDeck, viewKey);
        for (Map.Entry<String, JButton> entry : navButtons.entrySet()) {
            boolean isActive = entry.getKey().equals(viewKey);
            JButton btn = entry.getValue();
            Color fg = isActive ? Color.WHITE : UiTheme.SIDEBAR_MUTED;
            btn.setBackground(isActive ? UiTheme.SIDEBAR_ACTIVE : UiTheme.SIDEBAR_BG);
            btn.setForeground(fg);
            btn.setIcon(UiIcons.of(navIconKinds.get(entry.getKey()), 16, isActive ? UiTheme.ACCENT_MINT : fg));
        }
        switch (viewKey) {
            case VIEW_DASHBOARD -> dashboardPanel.refreshData();
            case VIEW_CROPS -> cropPanel.refreshData();
            case VIEW_MONITORING -> {
                monitoringPanel.refreshCrops();
                monitoringPanel.refreshTables();
            }
            case VIEW_ALERTS -> {
                alertsReportsPanel.refreshAlerts();
                alertsReportsPanel.handlePreviewReport();
            }
            default -> {
            }
        }
    }

    private JPanel buildStatusBar() {
        JPanel statusBar = new JPanel(new BorderLayout());
        statusBar.setBackground(Color.WHITE);
        statusBar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, UiTheme.BORDER_SUBTLE),
                BorderFactory.createEmptyBorder(6, 16, 6, 16)));
        statusLabel.setFont(UiTheme.FONT_CAPTION);
        statusLabel.setForeground(UiTheme.TEXT_SECONDARY);
        statusBar.add(statusLabel, BorderLayout.WEST);
        return statusBar;
    }

    private void wireRealtimeCallbacks() {
        alertService.addListener(alert -> SwingUtilities.invokeLater(() -> {
            alertsReportsPanel.refreshAlerts();
            dashboardPanel.refreshData();
            updateStatusBar();
        }));

        scheduler.setOnCycleComplete(() -> SwingUtilities.invokeLater(() -> {
            monitoringPanel.refreshTables();
            alertsReportsPanel.refreshAlerts();
            dashboardPanel.refreshData();
            updateStatusBar();
        }));

        scheduler.setOnError(ex -> SwingUtilities.invokeLater(
                () -> statusLabel.setText("Background monitor warning: " + ex.getMessage())));
    }

    private void updateStatusBar() {
        try {
            Map<AlertSeverity, Long> counts = alertService.getUnacknowledgedCountBySeverity();
            long critical = counts.getOrDefault(AlertSeverity.CRITICAL, 0L);
            long warning = counts.getOrDefault(AlertSeverity.WARNING, 0L);
            long info = counts.getOrDefault(AlertSeverity.INFO, 0L);
            statusLabel.setText(String.format(
                    "Active Alerts -> Critical: %d  |  Warning: %d  |  Info: %d",
                    critical, warning, info));
            sidebarMonitorLabel.setText(scheduler.isRunning()
                    ? "Auto-Monitor: Running"
                    : "Auto-Monitor: Stopped");
            sidebarMonitorLabel.setForeground(scheduler.isRunning()
                    ? UiTheme.ACCENT_MINT
                    : UiTheme.SIDEBAR_MUTED);
        } catch (DatabaseException ex) {
            statusLabel.setText("Status unavailable: " + ex.getMessage());
        }
    }
}
