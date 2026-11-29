package com.urbanfarming.gui;

import com.urbanfarming.exceptions.DatabaseException;
import com.urbanfarming.exceptions.InvalidSensorReadingException;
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
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Modernized Swing panel displaying live sensor telemetry cards, historical trend charts,
 * manual vs simulated reading distinction, and highlighted irrigation recommendations.
 */
public class MonitoringPanel extends JPanel {

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter SHORT_FMT = DateTimeFormatter.ofPattern("MM-dd HH:mm");

    private final CropService cropService;
    private final MonitoringService monitoringService;
    private final IrrigationService irrigationService;
    private final Runnable onDataChanged;

    private final JComboBox<Crop> cropCombo = new JComboBox<>();
    private final JLabel activeCropImageLabel = new JLabel();
    private final JTextField tempField = new JTextField("23.5", 6);
    private final JTextField humidityField = new JTextField("62.0", 6);
    private final JTextField moistureField = new JTextField("48.0", 6);
    private final JTextField lightField = new JTextField("15000", 7);

    private final JTextField waterLitersField = new JTextField("2.5", 6);
    private final JComboBox<String> methodCombo = new JComboBox<>(
            new String[]{"Drip Irrigation", "Sprinkler", "Manual Watering"});
    private final JTextField irrigationNotesField = new JTextField(14);

    private final StatCard tempCard = new StatCard("TEMPERATURE", new Color(234, 88, 12), UiIcons.Kind.THERMOMETER);
    private final StatCard humidityCard = new StatCard("HUMIDITY", new Color(14, 165, 233), UiIcons.Kind.HUMIDITY);
    private final StatCard moistureCard = new StatCard("SOIL MOISTURE", UiTheme.PRIMARY_GREEN, UiIcons.Kind.MOISTURE);
    private final StatCard lightCard = new StatCard("LIGHT INTENSITY", new Color(202, 138, 4), UiIcons.Kind.LIGHT);

    private final RoundedPanel recommendationBanner = new RoundedPanel(
            new BorderLayout(10, 0), 12, UiTheme.SOFT_GREEN_BG, UiTheme.BORDER_SUBTLE);
    private final JLabel recommendationLabel = new JLabel("Select a crop to view irrigation status.");

    private final SensorChartPanel chartPanel = new SensorChartPanel();
    private final DefaultTableModel readingTableModel;
    private final DefaultTableModel irrigationTableModel;
    private final JTable irrigationTable;
    private List<IrrigationRecord> currentIrrigationRecords = new ArrayList<>();

    public MonitoringPanel(CropService cropService,
                           MonitoringService monitoringService,
                           IrrigationService irrigationService,
                           Runnable onDataChanged) {
        this.cropService = cropService;
        this.monitoringService = monitoringService;
        this.irrigationService = irrigationService;
        this.onDataChanged = onDataChanged;

        setLayout(new BorderLayout());
        setBackground(UiTheme.BG_CANVAS);

        cropCombo.setFont(UiTheme.FONT_BODY);
        cropCombo.addActionListener(e -> updateSelectedCropTelemetry());

        UiTheme.ScrollablePanel page = new UiTheme.ScrollablePanel(new BorderLayout(14, 14));
        page.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));
        page.add(buildHeaderBar(), BorderLayout.NORTH);

        JPanel stack = new JPanel();
        stack.setOpaque(false);
        stack.setLayout(new BoxLayout(stack, BoxLayout.Y_AXIS));

        JPanel telemetryRow = buildTelemetryCardsRow();
        telemetryRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 118));

        recommendationBanner.setBorder(BorderFactory.createEmptyBorder(10, 16, 10, 16));
        recommendationBanner.setMaximumSize(new Dimension(Integer.MAX_VALUE, 54));
        recommendationLabel.setIcon(UiIcons.badge(UiIcons.Kind.IRRIGATION, 16, UiTheme.PRIMARY_GREEN, UiTheme.SOFT_GREEN_BG));
        recommendationLabel.setIconTextGap(10);
        recommendationLabel.setFont(UiTheme.FONT_BODY_BOLD);
        recommendationLabel.setForeground(UiTheme.PRIMARY_GREEN);
        recommendationBanner.add(recommendationLabel, BorderLayout.CENTER);

        JPanel formsRow = buildFormsRow();
        formsRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 210));

        RoundedPanel chartCard = new RoundedPanel(new BorderLayout());
        chartCard.setPreferredSize(new Dimension(600, 260));
        chartCard.setMinimumSize(new Dimension(320, 220));
        chartCard.add(chartPanel, BorderLayout.CENTER);

        readingTableModel = new DefaultTableModel(
                new String[]{"ID", "Crop", "Source", "Temp (C)", "Humidity (%)", "Moisture (%)", "Light (lux)", "Recorded At"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable readingTable = new JTable(readingTableModel);
        UiTheme.styleTable(readingTable);
        readingTable.getColumnModel().getColumn(0).setMaxWidth(45);
        readingTable.getColumnModel().getColumn(2).setMaxWidth(90);
        readingTable.getColumnModel().getColumn(2).setCellRenderer(new ReadingSourceRenderer());

        irrigationTableModel = new DefaultTableModel(
                new String[]{"ID", "Crop", "Water (L)", "Method", "Status", "Irrigated At", "Notes"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        irrigationTable = new JTable(irrigationTableModel);
        UiTheme.styleTable(irrigationTable);
        irrigationTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        irrigationTable.getColumnModel().getColumn(0).setMaxWidth(45);
        irrigationTable.getColumnModel().getColumn(4).setMaxWidth(110);
        irrigationTable.getColumnModel().getColumn(4).setCellRenderer(new IrrigationStatusRenderer());

        RoundedPanel readingCard = wrapTable("Sensor Readings History", readingTable);
        readingCard.setPreferredSize(new Dimension(600, 250));
        RoundedPanel irrigationCard = wrapTable("Irrigation Recommendations & History", irrigationTable);
        irrigationCard.setPreferredSize(new Dimension(600, 250));

        stack.add(telemetryRow);
        stack.add(Box.createVerticalStrut(12));
        stack.add(recommendationBanner);
        stack.add(Box.createVerticalStrut(12));
        stack.add(formsRow);
        stack.add(Box.createVerticalStrut(14));
        stack.add(chartCard);
        stack.add(Box.createVerticalStrut(14));
        stack.add(readingCard);
        stack.add(Box.createVerticalStrut(14));
        stack.add(irrigationCard);

        page.add(stack, BorderLayout.CENTER);
        add(UiTheme.createPageScrollPane(page), BorderLayout.CENTER);

        refreshCrops();
        refreshTables();
    }

    private JPanel buildHeaderBar() {
        RoundedPanel header = new RoundedPanel(new BorderLayout(12, 6));
        JPanel titleBox = new JPanel();
        titleBox.setOpaque(false);
        titleBox.setLayout(new BoxLayout(titleBox, BoxLayout.Y_AXIS));

        JLabel title = new JLabel("Microclimate Monitoring & Smart Irrigation");
        title.setFont(UiTheme.FONT_TITLE);
        title.setForeground(UiTheme.TEXT_PRIMARY);

        JLabel subtitle = new JLabel("Record manual or simulated sensor telemetry, analyze trends, and manage irrigation");
        subtitle.setFont(UiTheme.FONT_BODY);
        subtitle.setForeground(UiTheme.TEXT_SECONDARY);

        titleBox.add(title);
        titleBox.add(Box.createVerticalStrut(2));
        titleBox.add(subtitle);

        JPanel rightControls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 2));
        rightControls.setOpaque(false);
        activeCropImageLabel.setPreferredSize(new Dimension(36, 36));
        JLabel cropLabel = new JLabel("Active Crop:");
        cropLabel.setFont(UiTheme.FONT_BODY_BOLD);
        cropLabel.setForeground(UiTheme.TEXT_PRIMARY);
        JButton refreshBtn = UiTheme.createSecondaryButton("Refresh");
        refreshBtn.addActionListener(e -> refreshTables());

        rightControls.add(activeCropImageLabel);
        rightControls.add(cropLabel);
        rightControls.add(cropCombo);
        rightControls.add(refreshBtn);

        header.add(titleBox, BorderLayout.CENTER);
        header.add(rightControls, BorderLayout.EAST);
        return header;
    }

    private JPanel buildTelemetryCardsRow() {
        JPanel row = new JPanel(new GridLayout(1, 4, 12, 12));
        row.setOpaque(false);
        row.add(tempCard);
        row.add(humidityCard);
        row.add(moistureCard);
        row.add(lightCard);
        return row;
    }

    private JPanel buildFormsRow() {
        JPanel row = new JPanel(new GridLayout(1, 2, 14, 12));
        row.setOpaque(false);

        RoundedPanel sensorCard = new RoundedPanel(new BorderLayout(8, 10));
        sensorCard.add(UiTheme.createSectionTitle("Record Sensor Reading"), BorderLayout.NORTH);

        JPanel sensorGrid = new JPanel(new GridBagLayout());
        sensorGrid.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 4, 5, 8);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        for (JTextField f : new JTextField[]{tempField, humidityField, moistureField, lightField, waterLitersField, irrigationNotesField}) {
            UiTheme.styleTextField(f);
        }

        gbc.gridy = 0;
        gbc.gridx = 0; sensorGrid.add(label("Temp (C):"), gbc);
        gbc.gridx = 1; gbc.weightx = 0.5; sensorGrid.add(tempField, gbc);
        gbc.gridx = 2; gbc.weightx = 0; sensorGrid.add(label("Humidity (%):"), gbc);
        gbc.gridx = 3; gbc.weightx = 0.5; sensorGrid.add(humidityField, gbc);

        gbc.gridy = 1;
        gbc.gridx = 0; gbc.weightx = 0; sensorGrid.add(label("Moisture (%):"), gbc);
        gbc.gridx = 1; gbc.weightx = 0.5; sensorGrid.add(moistureField, gbc);
        gbc.gridx = 2; gbc.weightx = 0; sensorGrid.add(label("Light (lux):"), gbc);
        gbc.gridx = 3; gbc.weightx = 0.5; sensorGrid.add(lightField, gbc);

        JPanel sensorButtons = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        sensorButtons.setOpaque(false);
        JButton recordBtn = UiTheme.createPrimaryButton("Record Reading");
        JButton simulateBtn = UiTheme.createSecondaryButton("Simulate Reading");
        recordBtn.addActionListener(e -> handleRecordReading());
        simulateBtn.addActionListener(e -> handleSimulateReading());
        sensorButtons.add(recordBtn);
        sensorButtons.add(simulateBtn);

        sensorCard.add(sensorGrid, BorderLayout.CENTER);
        sensorCard.add(sensorButtons, BorderLayout.SOUTH);

        RoundedPanel irrigationCard = new RoundedPanel(new BorderLayout(8, 10));
        JLabel irrHeader = UiTheme.createSectionTitle("Irrigation Actions");
        irrHeader.setIcon(UiIcons.of(UiIcons.Kind.IRRIGATION, 16, UiTheme.PRIMARY_GREEN));
        irrHeader.setIconTextGap(8);
        irrigationCard.add(irrHeader, BorderLayout.NORTH);

        JPanel irrGrid = new JPanel(new GridBagLayout());
        irrGrid.setOpaque(false);
        GridBagConstraints igbc = new GridBagConstraints();
        igbc.insets = new Insets(5, 4, 5, 8);
        igbc.fill = GridBagConstraints.HORIZONTAL;

        igbc.gridy = 0;
        igbc.gridx = 0; irrGrid.add(label("Water (L):"), igbc);
        igbc.gridx = 1; igbc.weightx = 0.35; irrGrid.add(waterLitersField, igbc);
        igbc.gridx = 2; igbc.weightx = 0; irrGrid.add(label("Method:"), igbc);
        igbc.gridx = 3; igbc.weightx = 0.65;
        methodCombo.setFont(UiTheme.FONT_BODY);
        irrGrid.add(methodCombo, igbc);

        igbc.gridy = 1;
        igbc.gridx = 0; igbc.weightx = 0; irrGrid.add(label("Notes:"), igbc);
        igbc.gridx = 1; igbc.gridwidth = 3; igbc.weightx = 1.0; irrGrid.add(irrigationNotesField, igbc);

        JPanel irrButtons = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        irrButtons.setOpaque(false);
        JButton recommendBtn = UiTheme.createSecondaryButton("Check Irrigation Need");
        JButton logIrrigationBtn = UiTheme.createPrimaryButton("Log Completed Watering");
        JButton completeSelectedBtn = UiTheme.createSecondaryButton("Mark Selected Completed");
        recommendBtn.addActionListener(e -> handleEvaluateIrrigation());
        logIrrigationBtn.addActionListener(e -> handleLogIrrigation());
        completeSelectedBtn.addActionListener(e -> handleCompleteSelectedIrrigation());

        irrButtons.add(recommendBtn);
        irrButtons.add(logIrrigationBtn);
        irrButtons.add(completeSelectedBtn);

        irrigationCard.add(irrGrid, BorderLayout.CENTER);
        irrigationCard.add(irrButtons, BorderLayout.SOUTH);

        row.add(sensorCard);
        row.add(irrigationCard);
        return row;
    }

    private RoundedPanel wrapTable(String title, JTable table) {
        RoundedPanel card = new RoundedPanel(new BorderLayout(6, 8));
        card.add(UiTheme.createSectionTitle(title), BorderLayout.NORTH);
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(new Color(230, 236, 232)));
        scroll.getViewport().setBackground(Color.WHITE);
        card.add(scroll, BorderLayout.CENTER);
        return card;
    }

    private JLabel label(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setFont(UiTheme.FONT_BODY);
        lbl.setForeground(UiTheme.TEXT_SECONDARY);
        return lbl;
    }

    private void handleRecordReading() {
        Crop selected = (Crop) cropCombo.getSelectedItem();
        if (selected == null) {
            showError("No Crop Selected", "Add and select a crop first.");
            return;
        }
        try {
            SensorReading reading = new SensorReading(
                    selected.getId(),
                    Double.parseDouble(tempField.getText().trim()),
                    Double.parseDouble(humidityField.getText().trim()),
                    Double.parseDouble(moistureField.getText().trim()),
                    Double.parseDouble(lightField.getText().trim()),
                    false,
                    LocalDateTime.now()
            );
            monitoringService.recordReading(reading);
            irrigationService.evaluateIrrigationNeed(selected.getId());
            refreshTables();
            notifyDataChanged();
        } catch (NumberFormatException ex) {
            showError("Invalid Input", "Enter valid numeric values for all sensor fields.");
        } catch (InvalidSensorReadingException | DatabaseException ex) {
            showError("Sensor Reading Error", ex.getMessage());
        }
    }

    private void handleSimulateReading() {
        Crop selected = (Crop) cropCombo.getSelectedItem();
        if (selected == null) {
            showError("No Crop Selected", "Add and select a crop first.");
            return;
        }
        try {
            monitoringService.generateSimulatedReading(selected.getId());
            irrigationService.evaluateIrrigationNeed(selected.getId());
            refreshTables();
            notifyDataChanged();
        } catch (InvalidSensorReadingException | DatabaseException ex) {
            showError("Simulation Error", ex.getMessage());
        }
    }

    private void handleEvaluateIrrigation() {
        Crop selected = (Crop) cropCombo.getSelectedItem();
        if (selected == null) {
            showError("No Crop Selected", "Select a crop first.");
            return;
        }
        try {
            Optional<IrrigationRecord> rec = irrigationService.evaluateIrrigationNeed(selected.getId());
            refreshTables();
            notifyDataChanged();
            if (rec.isPresent()) {
                JOptionPane.showMessageDialog(this,
                        String.format("Recommendation: %.2f L via %s.%n%s",
                                rec.get().getWaterAmountLiters(),
                                rec.get().getMethod(),
                                rec.get().getNotes()),
                        "Irrigation Recommended", JOptionPane.INFORMATION_MESSAGE);
            } else {
                JOptionPane.showMessageDialog(this,
                        "Soil moisture is currently within optimal range (or no sensor reading exists yet).",
                        "No Irrigation Needed", JOptionPane.INFORMATION_MESSAGE);
            }
        } catch (DatabaseException ex) {
            showError("Irrigation Evaluation Error", ex.getMessage());
        }
    }

    private void handleLogIrrigation() {
        Crop selected = (Crop) cropCombo.getSelectedItem();
        if (selected == null) {
            showError("No Crop Selected", "Select a crop first.");
            return;
        }
        try {
            double liters = Double.parseDouble(waterLitersField.getText().trim());
            String method = (String) methodCombo.getSelectedItem();
            IrrigationRecord record = new IrrigationRecord(
                    selected.getId(),
                    liters,
                    method,
                    IrrigationStatus.COMPLETED,
                    LocalDateTime.now(),
                    irrigationNotesField.getText().trim()
            );
            irrigationService.recordIrrigation(record);
            irrigationNotesField.setText("");
            refreshTables();
            notifyDataChanged();
        } catch (IllegalArgumentException | DatabaseException ex) {
            showError("Unable to Log Irrigation", ex.getMessage());
        }
    }

    private void handleCompleteSelectedIrrigation() {
        int row = irrigationTable.getSelectedRow();
        if (row < 0 || row >= currentIrrigationRecords.size()) {
            showError("No Selection", "Select an irrigation record to mark completed.");
            return;
        }
        try {
            IrrigationRecord selected = currentIrrigationRecords.get(row);
            irrigationService.markIrrigationCompleted(selected.getId());
            refreshTables();
            notifyDataChanged();
        } catch (DatabaseException ex) {
            showError("Update Error", ex.getMessage());
        }
    }

    public final void refreshCrops() {
        try {
            Crop previouslySelected = (Crop) cropCombo.getSelectedItem();
            Integer prevId = previouslySelected != null ? previouslySelected.getId() : null;
            cropCombo.removeAllItems();
            for (Crop crop : cropService.getAllCrops()) {
                cropCombo.addItem(crop);
                if (prevId != null && prevId == crop.getId()) {
                    cropCombo.setSelectedItem(crop);
                }
            }
            updateSelectedCropTelemetry();
        } catch (DatabaseException ex) {
            showError("Database Error", ex.getMessage());
        }
    }

    public final void refreshTables() {
        try {
            Map<Integer, String> cropNames = new HashMap<>();
            for (Crop crop : cropService.getAllCrops()) {
                cropNames.put(crop.getId(), crop.toString());
            }

            List<SensorReading> readings = monitoringService.getAllReadings();
            readingTableModel.setRowCount(0);
            for (SensorReading sr : readings) {
                readingTableModel.addRow(new Object[]{
                        sr.getId(),
                        cropNames.getOrDefault(sr.getCropId(), "Crop #" + sr.getCropId()),
                        sr.isSimulated() ? "Simulated" : "Manual",
                        String.format("%.1f", sr.getTemperatureCelsius()),
                        String.format("%.1f", sr.getHumidityPercent()),
                        String.format("%.1f", sr.getSoilMoisturePercent()),
                        String.format("%.0f", sr.getLightIntensityLux()),
                        sr.getRecordedAt() != null ? TIME_FMT.format(sr.getRecordedAt()) : ""
                });
            }

            currentIrrigationRecords = irrigationService.getAllIrrigationRecords();
            irrigationTableModel.setRowCount(0);
            for (IrrigationRecord ir : currentIrrigationRecords) {
                irrigationTableModel.addRow(new Object[]{
                        ir.getId(),
                        cropNames.getOrDefault(ir.getCropId(), "Crop #" + ir.getCropId()),
                        String.format("%.2f", ir.getWaterAmountLiters()),
                        ir.getMethod(),
                        ir.getStatus().getLabel(),
                        ir.getIrrigatedAt() != null ? TIME_FMT.format(ir.getIrrigatedAt()) : "",
                        ir.getNotes()
                });
            }

            updateSelectedCropTelemetry();
        } catch (DatabaseException ex) {
            showError("Database Error", ex.getMessage());
        }
    }

    private void updateSelectedCropTelemetry() {
        Crop selected = (Crop) cropCombo.getSelectedItem();
        if (selected == null) {
            activeCropImageLabel.setIcon(ImageAssets.getCropIcon("", 34));
            tempCard.updateMetric("--", "Select or register a crop");
            humidityCard.updateMetric("--", "Select or register a crop");
            moistureCard.updateMetric("--", "Select or register a crop");
            lightCard.updateMetric("--", "Select or register a crop");
            chartPanel.setReadings("No Crop Selected", List.of());
            updateRecommendationBanner(null, List.of());
            return;
        }
        activeCropImageLabel.setIcon(ImageAssets.getCropIcon(selected.getName(), 34));
        try {
            List<SensorReading> cropReadings = monitoringService.getReadingsForCrop(selected.getId());
            chartPanel.setReadings(selected.toString(), cropReadings);

            if (cropReadings.isEmpty()) {
                tempCard.updateMetric("--", String.format("Optimal: %.1f - %.1f °C",
                        selected.getOptimalTempMin(), selected.getOptimalTempMax()));
                humidityCard.updateMetric("--", String.format("Optimal: %.1f - %.1f%%",
                        selected.getOptimalHumidityMin(), selected.getOptimalHumidityMax()));
                moistureCard.updateMetric("--", String.format("Optimal: %.1f - %.1f%%",
                        selected.getOptimalMoistureMin(), selected.getOptimalMoistureMax()));
                lightCard.updateMetric("--", "No readings recorded yet");
            } else {
                SensorReading latest = cropReadings.get(0);
                String srcTag = latest.isSimulated() ? "Simulated" : "Manual";
                tempCard.updateMetric(String.format("%.1f °C", latest.getTemperatureCelsius()),
                        String.format("Optimal: %.1f - %.1f °C",
                                selected.getOptimalTempMin(), selected.getOptimalTempMax()));
                humidityCard.updateMetric(String.format("%.1f%%", latest.getHumidityPercent()),
                        String.format("Optimal: %.1f - %.1f%%",
                                selected.getOptimalHumidityMin(), selected.getOptimalHumidityMax()));
                moistureCard.updateMetric(String.format("%.1f%%", latest.getSoilMoisturePercent()),
                        String.format("Optimal: %.1f - %.1f%%",
                                selected.getOptimalMoistureMin(), selected.getOptimalMoistureMax()));
                lightCard.updateMetric(String.format("%,.0f lx", latest.getLightIntensityLux()),
                        latest.getRecordedAt() != null
                                ? srcTag + " • " + SHORT_FMT.format(latest.getRecordedAt())
                                : srcTag);
            }

            List<IrrigationRecord> cropIrr = irrigationService.getIrrigationHistory(selected.getId());
            updateRecommendationBanner(selected, cropIrr);
        } catch (DatabaseException ex) {
            showError("Database Error", ex.getMessage());
        }
    }

    private void updateRecommendationBanner(Crop crop, List<IrrigationRecord> cropIrr) {
        if (crop == null) {
            recommendationBanner.setCardColors(UiTheme.BG_SURFACE_ALT, UiTheme.BORDER_SUBTLE);
            recommendationLabel.setForeground(UiTheme.TEXT_SECONDARY);
            recommendationLabel.setText("Register or select a crop to view irrigation recommendations.");
            return;
        }
        Optional<IrrigationRecord> pending = cropIrr.stream()
                .filter(r -> r.getStatus() == IrrigationStatus.RECOMMENDED)
                .findFirst();
        if (pending.isPresent()) {
            IrrigationRecord rec = pending.get();
            recommendationBanner.setCardColors(UiTheme.WARNING_BG, new Color(245, 158, 11));
            recommendationLabel.setIcon(UiIcons.badge(UiIcons.Kind.IRRIGATION, 16, UiTheme.WARNING_FG, Color.WHITE));
            recommendationLabel.setForeground(UiTheme.WARNING_FG);
            recommendationLabel.setText(String.format(
                    "Irrigation Recommended for %s: %.2f L via %s — %s",
                    crop.getName(), rec.getWaterAmountLiters(), rec.getMethod(), rec.getNotes()));
        } else {
            recommendationBanner.setCardColors(UiTheme.SOFT_GREEN_BG, UiTheme.BORDER_SUBTLE);
            recommendationLabel.setIcon(UiIcons.badge(UiIcons.Kind.IRRIGATION, 16, UiTheme.PRIMARY_GREEN, Color.WHITE));
            recommendationLabel.setForeground(UiTheme.PRIMARY_GREEN);
            recommendationLabel.setText("No pending irrigation needed for " + crop.getName() + ".");
        }
    }

    private void notifyDataChanged() {
        if (onDataChanged != null) {
            onDataChanged.run();
        }
    }

    private void showError(String title, String message) {
        JOptionPane.showMessageDialog(this, message, title, JOptionPane.ERROR_MESSAGE);
    }

    private static class ReadingSourceRenderer extends DefaultTableCellRenderer {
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

    private static class IrrigationStatusRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                                                       boolean isSelected, boolean hasFocus,
                                                       int row, int column) {
            Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            if (!isSelected && value != null) {
                String status = value.toString();
                if ("Recommended".equalsIgnoreCase(status)) {
                    c.setBackground(UiTheme.WARNING_BG);
                    c.setForeground(UiTheme.WARNING_FG);
                } else if ("Completed".equalsIgnoreCase(status)) {
                    c.setBackground(UiTheme.SOFT_GREEN_BG);
                    c.setForeground(UiTheme.PRIMARY_GREEN);
                } else {
                    c.setBackground(new Color(241, 245, 249));
                    c.setForeground(UiTheme.TEXT_SECONDARY);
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
