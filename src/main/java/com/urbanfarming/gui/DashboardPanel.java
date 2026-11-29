package com.urbanfarming.gui;

import com.urbanfarming.alerts.AlertService;
import com.urbanfarming.exceptions.DatabaseException;
import com.urbanfarming.model.Alert;
import com.urbanfarming.model.AlertSeverity;
import com.urbanfarming.model.Crop;
import com.urbanfarming.model.IrrigationRecord;
import com.urbanfarming.model.IrrigationStatus;
import com.urbanfarming.model.SensorReading;
import com.urbanfarming.service.CropService;
import com.urbanfarming.service.IrrigationService;
import com.urbanfarming.service.MonitoringService;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Smart Agriculture Dashboard home view summarizing live farm KPIs, microclimate
 * averages, soil moisture status, historical trend charts, recent readings, and alerts.
 */
public class DashboardPanel extends JPanel {

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("MM-dd HH:mm");

    private final CropService cropService;
    private final MonitoringService monitoringService;
    private final IrrigationService irrigationService;
    private final AlertService alertService;
    private final Consumer<String> onNavigate;

    private final StatCard totalCropsCard = new StatCard("REGISTERED CROPS", UiTheme.PRIMARY_GREEN, UiIcons.Kind.CROP);
    private final StatCard totalReadingsCard = new StatCard("SENSOR READINGS", new Color(14, 116, 144), UiIcons.Kind.MONITORING);
    private final StatCard activeAlertsCard = new StatCard("ACTIVE ALERTS", new Color(217, 119, 6), UiIcons.Kind.ALERTS);
    private final StatCard waterUsedCard = new StatCard("WATER CONSUMPTION", new Color(2, 132, 199), UiIcons.Kind.IRRIGATION);

    private final StatCard avgTempCard = new StatCard("TEMPERATURE SUMMARY", new Color(234, 88, 12), UiIcons.Kind.THERMOMETER);
    private final StatCard avgHumidityCard = new StatCard("HUMIDITY SUMMARY", new Color(14, 165, 233), UiIcons.Kind.HUMIDITY);

    private final JLabel moistureAvgLabel = new JLabel("--");
    private final JLabel moistureStatusLabel = new JLabel("Awaiting sensor readings");
    private final JProgressBar moistureBar = new JProgressBar(0, 100);

    private final JComboBox<Crop> chartCropCombo = new JComboBox<>();
    private final SensorChartPanel chartPanel = new SensorChartPanel();

    private final DefaultTableModel recentReadingsModel;
    private final DefaultTableModel recentAlertsModel;

    private boolean updatingCombo = false;

    public DashboardPanel(CropService cropService,
                          MonitoringService monitoringService,
                          IrrigationService irrigationService,
                          AlertService alertService,
                          Consumer<String> onNavigate) {
        this.cropService = cropService;
        this.monitoringService = monitoringService;
        this.irrigationService = irrigationService;
        this.alertService = alertService;
        this.onNavigate = onNavigate;

        setLayout(new BorderLayout());
        setBackground(UiTheme.BG_CANVAS);

        UiTheme.ScrollablePanel page = new UiTheme.ScrollablePanel(new BorderLayout(14, 14));
        page.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));

        page.add(buildHeaderCard(), BorderLayout.NORTH);

        JPanel stack = new JPanel();
        stack.setOpaque(false);
        stack.setLayout(new BoxLayout(stack, BoxLayout.Y_AXIS));

        JPanel kpiRow = new JPanel(new GridLayout(1, 4, 14, 14));
        kpiRow.setOpaque(false);
        kpiRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 115));
        kpiRow.add(totalCropsCard);
        kpiRow.add(totalReadingsCard);
        kpiRow.add(activeAlertsCard);
        kpiRow.add(waterUsedCard);

        JPanel microRow = new JPanel(new GridLayout(1, 3, 14, 14));
        microRow.setOpaque(false);
        microRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 130));
        microRow.add(avgTempCard);
        microRow.add(avgHumidityCard);
        microRow.add(buildSoilMoistureCard());

        JPanel chartCard = buildChartCard();

        recentReadingsModel = new DefaultTableModel(
                new String[]{"Crop", "Source", "Temp (C)", "Humidity (%)", "Moisture (%)", "Recorded"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable recentReadingsTable = new JTable(recentReadingsModel);
        UiTheme.styleTable(recentReadingsTable);
        recentReadingsTable.getColumnModel().getColumn(1).setMaxWidth(90);
        recentReadingsTable.getColumnModel().getColumn(1).setCellRenderer(new SourceBadgeRenderer());

        recentAlertsModel = new DefaultTableModel(
                new String[]{"Severity", "Crop", "Message", "Status"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable recentAlertsTable = new JTable(recentAlertsModel);
        UiTheme.styleTable(recentAlertsTable);
        recentAlertsTable.getColumnModel().getColumn(0).setCellRenderer(new SeverityBadgeRenderer());
        recentAlertsTable.getColumnModel().getColumn(0).setMaxWidth(95);
        recentAlertsTable.getColumnModel().getColumn(3).setMaxWidth(85);

        JPanel tablesRow = new JPanel(new GridLayout(1, 2, 14, 14));
        tablesRow.setOpaque(false);
        tablesRow.setPreferredSize(new Dimension(600, 260));
        tablesRow.add(wrapTableCard("Recent Sensor Readings", recentReadingsTable, "Open Monitoring", "MONITORING"));
        tablesRow.add(wrapTableCard("Recent Alerts", recentAlertsTable, "Open Alerts", "ALERTS"));

        stack.add(kpiRow);
        stack.add(Box.createVerticalStrut(14));
        stack.add(microRow);
        stack.add(Box.createVerticalStrut(14));
        stack.add(chartCard);
        stack.add(Box.createVerticalStrut(14));
        stack.add(tablesRow);

        page.add(stack, BorderLayout.CENTER);
        add(UiTheme.createPageScrollPane(page), BorderLayout.CENTER);

        chartCropCombo.setFont(UiTheme.FONT_BODY);
        chartCropCombo.addActionListener(e -> {
            if (!updatingCombo) {
                refreshChart();
            }
        });

        refreshData();
    }

    private JPanel buildHeaderCard() {
        BannerHeaderPanel header = new BannerHeaderPanel(new BorderLayout(16, 10));

        JPanel titleBox = new JPanel();
        titleBox.setOpaque(false);
        titleBox.setLayout(new BoxLayout(titleBox, BoxLayout.Y_AXIS));

        JLabel eyebrow = new JLabel("ROOFTOP GREENHOUSE & MICROCLIMATE TELEMETRY");
        eyebrow.setFont(UiTheme.FONT_CAPTION);
        eyebrow.setForeground(UiTheme.SIDEBAR_MUTED);

        JLabel title = new JLabel("Smart Urban Farming & Microclimate Dashboard");
        title.setFont(new java.awt.Font("Segoe UI", java.awt.Font.BOLD, 22));
        title.setForeground(Color.WHITE);

        JLabel subtitle = new JLabel("Real-time monitoring across urban crop beds, irrigation demand, and threshold alerts");
        subtitle.setFont(UiTheme.FONT_BODY);
        subtitle.setForeground(new Color(220, 244, 231));

        titleBox.add(eyebrow);
        titleBox.add(Box.createVerticalStrut(4));
        titleBox.add(title);
        titleBox.add(Box.createVerticalStrut(4));
        titleBox.add(subtitle);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 8));
        actions.setOpaque(false);

        JButton addCropBtn = UiTheme.createSecondaryButton("Manage Crops");
        JButton recordBtn = UiTheme.createSecondaryButton("Record Reading");
        JButton refreshBtn = UiTheme.createPrimaryButton("Refresh Dashboard");

        addCropBtn.addActionListener(e -> navigate("CROPS"));
        recordBtn.addActionListener(e -> navigate("MONITORING"));
        refreshBtn.addActionListener(e -> refreshData());

        actions.add(addCropBtn);
        actions.add(recordBtn);
        actions.add(refreshBtn);

        header.add(titleBox, BorderLayout.CENTER);
        header.add(actions, BorderLayout.EAST);
        return header;
    }

    private JPanel buildSoilMoistureCard() {
        RoundedPanel card = new RoundedPanel(new BorderLayout(0, 6));
        card.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));

        JPanel accent = new JPanel();
        accent.setBackground(UiTheme.ACCENT_MINT);
        accent.setPreferredSize(new Dimension(4, 40));

        JPanel content = new JPanel();
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 6));

        JLabel title = new JLabel("SOIL MOISTURE MONITORING");
        title.setFont(UiTheme.FONT_CAPTION);
        title.setForeground(UiTheme.TEXT_SECONDARY);

        moistureAvgLabel.setFont(UiTheme.FONT_KPI);
        moistureAvgLabel.setForeground(UiTheme.TEXT_PRIMARY);

        moistureBar.setStringPainted(true);
        moistureBar.setForeground(UiTheme.PRIMARY_GREEN);
        moistureBar.setBackground(new Color(229, 236, 232));
        moistureBar.setBorderPainted(false);

        moistureStatusLabel.setFont(UiTheme.FONT_CAPTION);
        moistureStatusLabel.setForeground(UiTheme.TEXT_SECONDARY);

        content.add(title);
        content.add(Box.createVerticalStrut(2));
        content.add(moistureAvgLabel);
        content.add(Box.createVerticalStrut(4));
        content.add(moistureBar);
        content.add(Box.createVerticalStrut(3));
        content.add(moistureStatusLabel);

        JLabel iconLbl = new JLabel(UiIcons.badge(UiIcons.Kind.MOISTURE, 16, UiTheme.PRIMARY_GREEN, UiTheme.SOFT_GREEN_BG));
        iconLbl.setVerticalAlignment(JLabel.TOP);

        card.add(accent, BorderLayout.WEST);
        card.add(content, BorderLayout.CENTER);
        card.add(iconLbl, BorderLayout.EAST);
        return card;
    }

    private JPanel buildChartCard() {
        RoundedPanel card = new RoundedPanel(new BorderLayout(8, 8));
        card.setPreferredSize(new Dimension(600, 285));
        card.setMinimumSize(new Dimension(320, 240));

        JPanel top = new JPanel(new BorderLayout(8, 0));
        top.setOpaque(false);
        top.add(UiTheme.createSectionTitle("Microclimate Trend Overview"), BorderLayout.WEST);

        JPanel cropSelect = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        cropSelect.setOpaque(false);
        JLabel lbl = new JLabel("Crop Trend:");
        lbl.setFont(UiTheme.FONT_BODY);
        lbl.setForeground(UiTheme.TEXT_SECONDARY);
        cropSelect.add(lbl);
        cropSelect.add(chartCropCombo);
        top.add(cropSelect, BorderLayout.EAST);

        card.add(top, BorderLayout.NORTH);
        card.add(chartPanel, BorderLayout.CENTER);
        return card;
    }

    private JPanel wrapTableCard(String heading, JTable table, String actionLabel, String targetView) {
        RoundedPanel card = new RoundedPanel(new BorderLayout(8, 10));

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(UiTheme.createSectionTitle(heading), BorderLayout.WEST);

        JButton navBtn = UiTheme.createSecondaryButton(actionLabel);
        navBtn.addActionListener(e -> navigate(targetView));
        top.add(navBtn, BorderLayout.EAST);

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(new Color(230, 236, 232)));
        scroll.getViewport().setBackground(Color.WHITE);

        card.add(top, BorderLayout.NORTH);
        card.add(scroll, BorderLayout.CENTER);
        return card;
    }

    public final void refreshData() {
        try {
            List<Crop> crops = cropService.getAllCrops();
            List<SensorReading> allReadings = monitoringService.getAllReadings();
            Map<Integer, SensorReading> latestByCrop = monitoringService.getLatestReadingsByCrop();
            List<IrrigationRecord> irrigationRecords = irrigationService.getAllIrrigationRecords();
            List<Alert> allAlerts = alertService.getAllAlerts();
            List<Alert> activeAlerts = alertService.getUnacknowledgedAlerts();
            Map<AlertSeverity, Long> activeBySeverity = alertService.getUnacknowledgedCountBySeverity();

            Map<Integer, String> cropNames = new HashMap<>();
            for (Crop crop : crops) {
                cropNames.put(crop.getId(), crop.toString());
            }

            // KPI 1: Crops
            totalCropsCard.updateMetric(String.valueOf(crops.size()),
                    crops.isEmpty() ? "Register a crop zone to begin" : "Active monitored crop zones");

            // KPI 2: Readings (Manual vs Simulated breakdown)
            long simCount = allReadings.stream().filter(SensorReading::isSimulated).count();
            long manualCount = allReadings.size() - simCount;
            totalReadingsCard.updateMetric(String.valueOf(allReadings.size()),
                    String.format("Manual: %d | Simulated: %d", manualCount, simCount));

            // KPI 3: Active Alerts
            long critical = activeBySeverity.getOrDefault(AlertSeverity.CRITICAL, 0L);
            long warning = activeBySeverity.getOrDefault(AlertSeverity.WARNING, 0L);
            activeAlertsCard.setAccentColor(critical > 0
                    ? UiTheme.CRITICAL_FG
                    : (warning > 0 ? UiTheme.WARNING_FG : UiTheme.PRIMARY_GREEN));
            activeAlertsCard.updateMetric(String.valueOf(activeAlerts.size()),
                    String.format("Critical: %d | Warning: %d", critical, warning));

            // KPI 4: Water Consumption
            double completedLiters = irrigationRecords.stream()
                    .filter(r -> r.getStatus() == IrrigationStatus.COMPLETED)
                    .mapToDouble(IrrigationRecord::getWaterAmountLiters)
                    .sum();
            long pendingRecs = irrigationRecords.stream()
                    .filter(r -> r.getStatus() == IrrigationStatus.RECOMMENDED)
                    .count();
            waterUsedCard.updateMetric(String.format("%.1f L", completedLiters),
                    pendingRecs + " pending recommendation(s)");

            // Microclimate Summaries from latest reading per crop
            if (latestByCrop.isEmpty()) {
                avgTempCard.updateMetric("--", "No sensor readings recorded yet");
                avgHumidityCard.updateMetric("--", "No sensor readings recorded yet");
                moistureAvgLabel.setText("--");
                moistureBar.setValue(0);
                moistureBar.setString("No telemetry");
                moistureStatusLabel.setText("Record a sensor reading to monitor soil moisture");
            } else {
                double minTemp = Double.MAX_VALUE;
                double maxTemp = -Double.MAX_VALUE;
                double sumTemp = 0;
                double minHum = Double.MAX_VALUE;
                double maxHum = -Double.MAX_VALUE;
                double sumHum = 0;
                double sumMoist = 0;

                for (SensorReading sr : latestByCrop.values()) {
                    double t = sr.getTemperatureCelsius();
                    double h = sr.getHumidityPercent();
                    minTemp = Math.min(minTemp, t);
                    maxTemp = Math.max(maxTemp, t);
                    sumTemp += t;
                    minHum = Math.min(minHum, h);
                    maxHum = Math.max(maxHum, h);
                    sumHum += h;
                    sumMoist += sr.getSoilMoisturePercent();
                }

                int n = latestByCrop.size();
                avgTempCard.updateMetric(String.format("%.1f °C", sumTemp / n),
                        String.format("Range: %.1f - %.1f °C (%d crop(s))", minTemp, maxTemp, n));
                avgHumidityCard.updateMetric(String.format("%.1f%%", sumHum / n),
                        String.format("Range: %.1f%% - %.1f%%", minHum, maxHum));

                double avgMoist = sumMoist / n;
                long dryCount = crops.stream()
                        .filter(c -> latestByCrop.containsKey(c.getId())
                                && latestByCrop.get(c.getId()).getSoilMoisturePercent() < c.getOptimalMoistureMin())
                        .count();
                moistureAvgLabel.setText(String.format("%.1f%% avg", avgMoist));
                moistureBar.setValue((int) Math.round(Math.max(0, Math.min(100, avgMoist))));
                moistureBar.setString(String.format("%.1f%%", avgMoist));
                moistureStatusLabel.setText(dryCount == 0
                        ? "All reporting crops within moisture floor"
                        : dryCount + " crop(s) below optimal soil moisture");
            }

            // Update Chart crop dropdown preserving selection
            updatingCombo = true;
            try {
                Crop prev = (Crop) chartCropCombo.getSelectedItem();
                Integer prevId = prev != null ? prev.getId() : null;
                chartCropCombo.removeAllItems();
                for (Crop crop : crops) {
                    chartCropCombo.addItem(crop);
                    if (prevId != null && prevId == crop.getId()) {
                        chartCropCombo.setSelectedItem(crop);
                    }
                }
            } finally {
                updatingCombo = false;
            }
            refreshChart();

            // Recent Sensor Readings (latest 8)
            recentReadingsModel.setRowCount(0);
            allReadings.stream().limit(8).forEach(sr -> recentReadingsModel.addRow(new Object[]{
                    cropNames.getOrDefault(sr.getCropId(), "Crop #" + sr.getCropId()),
                    sr.isSimulated() ? "Simulated" : "Manual",
                    String.format("%.1f", sr.getTemperatureCelsius()),
                    String.format("%.1f", sr.getHumidityPercent()),
                    String.format("%.1f", sr.getSoilMoisturePercent()),
                    sr.getRecordedAt() != null ? TIME_FMT.format(sr.getRecordedAt()) : ""
            }));

            // Recent Alerts (latest 8)
            recentAlertsModel.setRowCount(0);
            allAlerts.stream().limit(8).forEach(alert -> recentAlertsModel.addRow(new Object[]{
                    alert.getSeverity(),
                    cropNames.getOrDefault(alert.getCropId(), "Crop #" + alert.getCropId()),
                    alert.getMessage(),
                    alert.isAcknowledged() ? "Ack" : "Active"
            }));
        } catch (DatabaseException ex) {
            JOptionPane.showMessageDialog(this,
                    "Unable to refresh dashboard data: " + ex.getMessage(),
                    "Dashboard Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void refreshChart() {
        Crop selected = (Crop) chartCropCombo.getSelectedItem();
        if (selected == null) {
            chartPanel.setReadings("No Crops Registered", List.of());
            return;
        }
        try {
            List<SensorReading> readings = monitoringService.getReadingsForCrop(selected.getId());
            chartPanel.setReadings(selected.toString(), readings);
        } catch (DatabaseException ex) {
            chartPanel.setReadings(selected.toString(), List.of());
        }
    }

    private void navigate(String viewName) {
        if (onNavigate != null) {
            onNavigate.accept(viewName);
        }
    }

    private static class SourceBadgeRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                                                       boolean isSelected, boolean hasFocus,
                                                       int row, int column) {
            Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            if (!isSelected && value != null) {
                boolean simulated = "Simulated".equalsIgnoreCase(value.toString());
                c.setBackground(simulated ? UiTheme.INFO_BG : UiTheme.SOFT_GREEN_BG);
                c.setForeground(simulated ? UiTheme.INFO_FG : UiTheme.PRIMARY_GREEN);
            }
            if (c instanceof JLabel lbl) {
                lbl.setHorizontalAlignment(CENTER);
                lbl.setFont(UiTheme.FONT_CAPTION);
            }
            return c;
        }
    }

    private static class SeverityBadgeRenderer extends DefaultTableCellRenderer {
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
            }
            if (c instanceof JLabel lbl) {
                lbl.setHorizontalAlignment(CENTER);
                lbl.setFont(UiTheme.FONT_BODY_BOLD);
            }
            return c;
        }
    }
}
