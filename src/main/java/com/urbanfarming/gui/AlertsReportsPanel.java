package com.urbanfarming.gui;

import com.urbanfarming.alerts.AlertMonitorScheduler;
import com.urbanfarming.alerts.AlertService;
import com.urbanfarming.exceptions.DatabaseException;
import com.urbanfarming.model.Alert;
import com.urbanfarming.model.AlertSeverity;
import com.urbanfarming.model.Crop;
import com.urbanfarming.reports.FarmReportData;
import com.urbanfarming.reports.ReportGenerator;
import com.urbanfarming.service.CropService;
import com.urbanfarming.service.IrrigationService;
import com.urbanfarming.service.MonitoringService;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.ListSelectionModel;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.io.File;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Modernized Swing panel for managing color-coded alerts, controlling the background
 * monitoring scheduler, and previewing/exporting formatted TXT and CSV reports.
 */
public class AlertsReportsPanel extends JPanel {

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final CropService cropService;
    private final MonitoringService monitoringService;
    private final IrrigationService irrigationService;
    private final AlertService alertService;
    private final AlertMonitorScheduler scheduler;
    private final List<ReportGenerator> reportGenerators;
    private final Runnable onAlertsUpdated;

    private final JCheckBox unacknowledgedOnlyBox = new JCheckBox("Unacknowledged Only", false);
    private final JComboBox<String> severityFilterCombo = new JComboBox<>(
            new String[]{"All Severities", "CRITICAL", "WARNING", "INFO"});
    private final JSpinner intervalSpinner = new JSpinner(new SpinnerNumberModel(10, 2, 300, 1));
    private final JCheckBox simulateReadingsBox = new JCheckBox("Simulate Readings", true);
    private final JButton toggleMonitorButton = UiTheme.createPrimaryButton("Start Auto-Monitor");
    private final JLabel monitorStatusLabel = new JLabel("Monitor: Stopped");
    private final JLabel alertCountSummaryLabel = new JLabel("Active -> Critical: 0 | Warning: 0 | Info: 0");

    private final JComboBox<String> reportFormatCombo = new JComboBox<>();
    private final DefaultTableModel alertTableModel;
    private final JTable alertTable;
    private final JTextArea reportPreviewArea = new JTextArea();

    private List<Alert> displayedAlerts = new ArrayList<>();

    public AlertsReportsPanel(CropService cropService,
                              MonitoringService monitoringService,
                              IrrigationService irrigationService,
                              AlertService alertService,
                              AlertMonitorScheduler scheduler,
                              List<ReportGenerator> reportGenerators,
                              Runnable onAlertsUpdated) {
        this.cropService = cropService;
        this.monitoringService = monitoringService;
        this.irrigationService = irrigationService;
        this.alertService = alertService;
        this.scheduler = scheduler;
        this.reportGenerators = reportGenerators;
        this.onAlertsUpdated = onAlertsUpdated;

        setLayout(new BorderLayout());
        setBackground(UiTheme.BG_CANVAS);

        for (ReportGenerator gen : reportGenerators) {
            reportFormatCombo.addItem(gen.getFormatName());
        }

        UiTheme.ScrollablePanel page = new UiTheme.ScrollablePanel(new BorderLayout(14, 14));
        page.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));
        page.add(buildHeaderCard(), BorderLayout.NORTH);

        JPanel stack = new JPanel();
        stack.setOpaque(false);
        stack.setLayout(new BoxLayout(stack, BoxLayout.Y_AXIS));

        alertTableModel = new DefaultTableModel(
                new String[]{"ID", "Crop", "Type", "Severity", "Message", "Ack", "Created At"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        alertTable = new JTable(alertTableModel);
        UiTheme.styleTable(alertTable);
        alertTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        alertTable.getColumnModel().getColumn(0).setMaxWidth(45);
        alertTable.getColumnModel().getColumn(3).setMaxWidth(105);
        alertTable.getColumnModel().getColumn(3).setCellRenderer(new SeverityRenderer());
        alertTable.getColumnModel().getColumn(5).setMaxWidth(60);

        reportPreviewArea.setEditable(false);
        reportPreviewArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        reportPreviewArea.setBackground(new Color(249, 251, 250));
        reportPreviewArea.setForeground(UiTheme.TEXT_PRIMARY);
        reportPreviewArea.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));

        RoundedPanel alertTableCard = new RoundedPanel(new BorderLayout(8, 8));
        alertTableCard.setPreferredSize(new Dimension(600, 250));
        alertTableCard.setMinimumSize(new Dimension(320, 210));
        JPanel alertHeader = new JPanel(new BorderLayout());
        alertHeader.setOpaque(false);
        JLabel alertSectionTitle = UiTheme.createSectionTitle("Microclimate & System Alerts");
        alertSectionTitle.setIcon(UiIcons.of(UiIcons.Kind.ALERTS, 16, UiTheme.WARNING_FG));
        alertSectionTitle.setIconTextGap(8);
        alertHeader.add(alertSectionTitle, BorderLayout.WEST);
        alertCountSummaryLabel.setFont(UiTheme.FONT_BODY_BOLD);
        alertCountSummaryLabel.setForeground(UiTheme.TEXT_SECONDARY);
        alertHeader.add(alertCountSummaryLabel, BorderLayout.EAST);

        JScrollPane alertScroll = new JScrollPane(alertTable);
        alertScroll.setBorder(BorderFactory.createLineBorder(new Color(230, 236, 232)));
        alertScroll.getViewport().setBackground(Color.WHITE);
        alertTableCard.add(alertHeader, BorderLayout.NORTH);
        alertTableCard.add(alertScroll, BorderLayout.CENTER);

        RoundedPanel reportCard = buildReportSectionCard();

        stack.add(buildControlCards());
        stack.add(Box.createVerticalStrut(14));
        stack.add(alertTableCard);
        stack.add(Box.createVerticalStrut(14));
        stack.add(reportCard);

        page.add(stack, BorderLayout.CENTER);
        add(UiTheme.createPageScrollPane(page), BorderLayout.CENTER);

        refreshAlerts();
        handlePreviewReport();
    }

    private JPanel buildHeaderCard() {
        RoundedPanel header = new RoundedPanel(new BorderLayout(12, 4));
        JPanel titleBox = new JPanel();
        titleBox.setOpaque(false);
        titleBox.setLayout(new BoxLayout(titleBox, BoxLayout.Y_AXIS));

        JLabel title = new JLabel("Alerts, Auto-Monitoring & Reports");
        title.setFont(UiTheme.FONT_TITLE);
        title.setForeground(UiTheme.TEXT_PRIMARY);

        JLabel subtitle = new JLabel("Inspect color-coded alerts, run scheduled monitoring, and export formatted TXT/CSV reports");
        subtitle.setFont(UiTheme.FONT_BODY);
        subtitle.setForeground(UiTheme.TEXT_SECONDARY);

        titleBox.add(title);
        titleBox.add(Box.createVerticalStrut(2));
        titleBox.add(subtitle);

        header.add(titleBox, BorderLayout.CENTER);
        return header;
    }

    private JPanel buildControlCards() {
        RoundedPanel container = new RoundedPanel(new GridLayout(2, 1, 8, 8));
        container.setMaximumSize(new Dimension(Integer.MAX_VALUE, 120));

        // Row 1: Alert filtering & acknowledgment
        JPanel row1 = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 2));
        row1.setOpaque(false);
        JButton ackBtn = UiTheme.createPrimaryButton("Acknowledge Selected");
        JButton refreshBtn = UiTheme.createSecondaryButton("Refresh Alerts");

        unacknowledgedOnlyBox.setOpaque(false);
        unacknowledgedOnlyBox.setFont(UiTheme.FONT_BODY);
        severityFilterCombo.setFont(UiTheme.FONT_BODY);

        unacknowledgedOnlyBox.addActionListener(e -> refreshAlerts());
        severityFilterCombo.addActionListener(e -> refreshAlerts());
        ackBtn.addActionListener(e -> handleAcknowledgeAlert());
        refreshBtn.addActionListener(e -> refreshAlerts());

        row1.add(UiTheme.createSectionTitle("Alert Controls:"));
        row1.add(unacknowledgedOnlyBox);
        row1.add(severityFilterCombo);
        row1.add(ackBtn);
        row1.add(refreshBtn);

        // Row 2: Background auto-monitor scheduler
        JPanel row2 = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 2));
        row2.setOpaque(false);
        simulateReadingsBox.setOpaque(false);
        simulateReadingsBox.setFont(UiTheme.FONT_BODY);
        toggleMonitorButton.addActionListener(e -> handleToggleScheduler());
        monitorStatusLabel.setFont(UiTheme.FONT_BODY_BOLD);
        monitorStatusLabel.setForeground(UiTheme.TEXT_SECONDARY);

        row2.add(UiTheme.createSectionTitle("Background Monitor:"));
        row2.add(new JLabel("Interval (s):"));
        row2.add(intervalSpinner);
        row2.add(simulateReadingsBox);
        row2.add(toggleMonitorButton);
        row2.add(monitorStatusLabel);

        container.add(row1);
        container.add(row2);
        return container;
    }

    private RoundedPanel buildReportSectionCard() {
        RoundedPanel reportCard = new RoundedPanel(new BorderLayout(8, 10));
        reportCard.setPreferredSize(new Dimension(600, 310));
        reportCard.setMinimumSize(new Dimension(320, 250));

        JPanel topBar = new JPanel(new BorderLayout(10, 4));
        topBar.setOpaque(false);
        JLabel reportSectionTitle = UiTheme.createSectionTitle("Farm Report Preview & Export");
        reportSectionTitle.setIcon(UiIcons.of(UiIcons.Kind.REPORT, 16, UiTheme.PRIMARY_GREEN));
        reportSectionTitle.setIconTextGap(8);
        topBar.add(reportSectionTitle, BorderLayout.WEST);

        JPanel exportControls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        exportControls.setOpaque(false);
        JLabel fmtLabel = new JLabel("Format:");
        fmtLabel.setFont(UiTheme.FONT_BODY);
        fmtLabel.setForeground(UiTheme.TEXT_SECONDARY);
        reportFormatCombo.setFont(UiTheme.FONT_BODY);

        JButton previewBtn = UiTheme.createSecondaryButton("Preview Report");
        JButton exportBtn = UiTheme.createPrimaryButton("Export Report...");
        previewBtn.addActionListener(e -> handlePreviewReport());
        exportBtn.addActionListener(e -> handleExportReport());

        exportControls.add(fmtLabel);
        exportControls.add(reportFormatCombo);
        exportControls.add(previewBtn);
        exportControls.add(exportBtn);
        topBar.add(exportControls, BorderLayout.EAST);

        JScrollPane reportScroll = new JScrollPane(reportPreviewArea);
        reportScroll.setBorder(BorderFactory.createLineBorder(new Color(230, 236, 232)));

        reportCard.add(topBar, BorderLayout.NORTH);
        reportCard.add(reportScroll, BorderLayout.CENTER);
        return reportCard;
    }

    private void handleAcknowledgeAlert() {
        int row = alertTable.getSelectedRow();
        if (row < 0 || row >= displayedAlerts.size()) {
            showError("No Selection", "Select an alert row to acknowledge.");
            return;
        }
        try {
            Alert selected = displayedAlerts.get(row);
            alertService.acknowledgeAlert(selected.getId());
            refreshAlerts();
            handlePreviewReport();
            if (onAlertsUpdated != null) {
                onAlertsUpdated.run();
            }
        } catch (DatabaseException ex) {
            showError("Alert Update Error", ex.getMessage());
        }
    }

    private void handleToggleScheduler() {
        if (scheduler.isRunning()) {
            scheduler.stop();
            toggleMonitorButton.setText("Start Auto-Monitor");
            toggleMonitorButton.setBackground(UiTheme.PRIMARY_GREEN);
            monitorStatusLabel.setText("Monitor: Stopped");
            monitorStatusLabel.setForeground(UiTheme.TEXT_SECONDARY);
        } else {
            int interval = (Integer) intervalSpinner.getValue();
            boolean simulate = simulateReadingsBox.isSelected();
            scheduler.start(interval, simulate);
            toggleMonitorButton.setText("Stop Auto-Monitor");
            toggleMonitorButton.setBackground(new Color(185, 28, 28));
            monitorStatusLabel.setText("Monitor: Running (" + interval + "s)");
            monitorStatusLabel.setForeground(UiTheme.PRIMARY_GREEN);
        }
        if (onAlertsUpdated != null) {
            onAlertsUpdated.run();
        }
    }

    public final void handlePreviewReport() {
        ReportGenerator generator = getSelectedGenerator();
        if (generator == null) {
            return;
        }
        try {
            FarmReportData data = collectReportData();
            reportPreviewArea.setText(generator.generateContent(data));
            reportPreviewArea.setCaretPosition(0);
        } catch (DatabaseException ex) {
            showError("Report Preview Error", ex.getMessage());
        }
    }

    private void handleExportReport() {
        ReportGenerator generator = getSelectedGenerator();
        if (generator == null) {
            return;
        }
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File("urban-farming-report." + generator.getFileExtension()));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        Path targetPath = chooser.getSelectedFile().toPath();

        SwingWorker<Path, Void> worker = new SwingWorker<>() {
            @Override
            protected Path doInBackground() throws Exception {
                FarmReportData data = collectReportData();
                return generator.exportReport(targetPath, data);
            }

            @Override
            protected void done() {
                try {
                    Path savedPath = get();
                    JOptionPane.showMessageDialog(AlertsReportsPanel.this,
                            "Report exported to:\n" + savedPath.toAbsolutePath(),
                            "Export Complete", JOptionPane.INFORMATION_MESSAGE);
                } catch (Exception ex) {
                    showError("Export Failed", ex.getMessage());
                }
            }
        };
        worker.execute();
    }

    private ReportGenerator getSelectedGenerator() {
        int idx = reportFormatCombo.getSelectedIndex();
        if (idx < 0 || idx >= reportGenerators.size()) {
            return null;
        }
        return reportGenerators.get(idx);
    }

    private FarmReportData collectReportData() throws DatabaseException {
        return new FarmReportData(
                "Smart Urban Farming and Microclimate Monitoring System",
                LocalDateTime.now(),
                cropService.getAllCrops(),
                monitoringService.getAllReadings(),
                irrigationService.getAllIrrigationRecords(),
                alertService.getAllAlerts()
        );
    }

    public final void refreshAlerts() {
        try {
            Map<Integer, String> cropNames = new HashMap<>();
            for (Crop crop : cropService.getAllCrops()) {
                cropNames.put(crop.getId(), crop.toString());
            }

            List<Alert> rawAlerts = unacknowledgedOnlyBox.isSelected()
                    ? alertService.getUnacknowledgedAlerts()
                    : alertService.getAllAlerts();

            String severityFilter = (String) severityFilterCombo.getSelectedItem();
            displayedAlerts = new ArrayList<>();
            alertTableModel.setRowCount(0);

            for (Alert alert : rawAlerts) {
                boolean matchesSeverity = severityFilter == null
                        || "All Severities".equals(severityFilter)
                        || alert.getSeverity().name().equals(severityFilter);
                if (matchesSeverity) {
                    displayedAlerts.add(alert);
                    alertTableModel.addRow(new Object[]{
                            alert.getId(),
                            cropNames.getOrDefault(alert.getCropId(), "Crop #" + alert.getCropId()),
                            alert.getAlertType().getLabel(),
                            alert.getSeverity(),
                            alert.getMessage(),
                            alert.isAcknowledged() ? "Yes" : "No",
                            alert.getCreatedAt() != null ? TIME_FMT.format(alert.getCreatedAt()) : ""
                    });
                }
            }

            Map<AlertSeverity, Long> counts = alertService.getUnacknowledgedCountBySeverity();
            alertCountSummaryLabel.setText(String.format(
                    "Active -> Critical: %d  |  Warning: %d  |  Info: %d",
                    counts.getOrDefault(AlertSeverity.CRITICAL, 0L),
                    counts.getOrDefault(AlertSeverity.WARNING, 0L),
                    counts.getOrDefault(AlertSeverity.INFO, 0L)));
        } catch (DatabaseException ex) {
            showError("Database Error", ex.getMessage());
        }
    }

    private void showError(String title, String message) {
        JOptionPane.showMessageDialog(this, message, title, JOptionPane.ERROR_MESSAGE);
    }

    private static class SeverityRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                                                       boolean isSelected, boolean hasFocus,
                                                       int row, int column) {
            Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            if (!isSelected && value instanceof AlertSeverity severity) {
                switch (severity) {
                    case CRITICAL -> {
                        c.setBackground(UiTheme.CRITICAL_BG);
                        c.setForeground(UiTheme.CRITICAL_FG);
                    }
                    case WARNING -> {
                        c.setBackground(UiTheme.WARNING_BG);
                        c.setForeground(UiTheme.WARNING_FG);
                    }
                    case INFO -> {
                        c.setBackground(UiTheme.INFO_BG);
                        c.setForeground(UiTheme.INFO_FG);
                    }
                }
            } else if (!isSelected) {
                c.setBackground(Color.WHITE);
                c.setForeground(UiTheme.TEXT_PRIMARY);
            }
            if (c instanceof JLabel lbl) {
                lbl.setHorizontalAlignment(CENTER);
                lbl.setFont(UiTheme.FONT_BODY_BOLD);
            }
            return c;
        }
    }
}
