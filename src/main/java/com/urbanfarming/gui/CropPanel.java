package com.urbanfarming.gui;

import com.urbanfarming.exceptions.DatabaseException;
import com.urbanfarming.model.Crop;
import com.urbanfarming.service.CropService;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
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
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

/**
 * Modernized Swing panel for registering, editing, filtering, and removing crops
 * with grouped optimal microclimate threshold inputs and clear status feedback.
 */
public class CropPanel extends JPanel {

    private final CropService cropService;
    private final Runnable onCropsChanged;

    private final JTextField nameField = new JTextField(14);
    private final JTextField varietyField = new JTextField(14);
    private final JTextField tempMinField = new JTextField("18.0", 7);
    private final JTextField tempMaxField = new JTextField("28.0", 7);
    private final JTextField humidityMinField = new JTextField("50.0", 7);
    private final JTextField humidityMaxField = new JTextField("75.0", 7);
    private final JTextField moistureMinField = new JTextField("40.0", 7);
    private final JTextField moistureMaxField = new JTextField("70.0", 7);
    private final JTextField plantedDateField = new JTextField(LocalDate.now().toString(), 11);
    private final JTextField notesField = new JTextField(18);
    private final JTextField searchField = new JTextField(16);

    private final RoundedPanel feedbackBanner = new RoundedPanel(new BorderLayout(), 10, UiTheme.SOFT_GREEN_BG, UiTheme.BORDER_SUBTLE);
    private final JLabel feedbackLabel = new JLabel("Ready to register or select a crop to edit.");
    private final JLabel cropPreviewImageLabel = new JLabel();
    private final JLabel cropPreviewCaptionLabel = new JLabel("Crop Preview", SwingConstants.CENTER);

    private final DefaultTableModel tableModel;
    private final JTable cropTable;
    private List<Crop> allCrops = new ArrayList<>();
    private List<Crop> displayedCrops = new ArrayList<>();
    private Integer selectedCropId = null;

    public CropPanel(CropService cropService, Runnable onCropsChanged) {
        this.cropService = cropService;
        this.onCropsChanged = onCropsChanged;

        setLayout(new BorderLayout());
        setBackground(UiTheme.BG_CANVAS);

        UiTheme.ScrollablePanel page = new UiTheme.ScrollablePanel(new BorderLayout(14, 14));
        page.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));
        page.add(buildHeaderCard(), BorderLayout.NORTH);

        JPanel body = new JPanel();
        body.setOpaque(false);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));

        String[] columns = {
                "Photo", "ID", "Name", "Variety", "Temp (C)", "Humidity (%)", "Soil Moisture (%)", "Planted", "Notes"
        };
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        cropTable = new JTable(tableModel);
        UiTheme.styleTable(cropTable);
        cropTable.setRowHeight(44);
        cropTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        cropTable.getColumnModel().getColumn(0).setMaxWidth(56);
        cropTable.getColumnModel().getColumn(0).setMinWidth(52);
        cropTable.getColumnModel().getColumn(0).setCellRenderer(new CropThumbnailRenderer());
        cropTable.getColumnModel().getColumn(1).setMaxWidth(50);
        cropTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                populateFormFromSelection();
            }
        });

        nameField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                updateCropPreviewImage(nameField.getText());
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                updateCropPreviewImage(nameField.getText());
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                updateCropPreviewImage(nameField.getText());
            }
        });

        body.add(buildFormCard());
        body.add(Box.createVerticalStrut(14));
        body.add(buildTableCard());

        page.add(body, BorderLayout.CENTER);
        add(UiTheme.createPageScrollPane(page), BorderLayout.CENTER);

        updateCropPreviewImage("");
        refreshData();
    }

    private JPanel buildHeaderCard() {
        RoundedPanel header = new RoundedPanel(new BorderLayout(12, 4));
        JPanel titleBox = new JPanel();
        titleBox.setOpaque(false);
        titleBox.setLayout(new BoxLayout(titleBox, BoxLayout.Y_AXIS));

        JLabel title = new JLabel("Crop & Threshold Management");
        title.setFont(UiTheme.FONT_TITLE);
        title.setForeground(UiTheme.TEXT_PRIMARY);

        JLabel subtitle = new JLabel("Register crops and configure optimal temperature, humidity, and soil moisture ranges");
        subtitle.setFont(UiTheme.FONT_BODY);
        subtitle.setForeground(UiTheme.TEXT_SECONDARY);

        titleBox.add(title);
        titleBox.add(Box.createVerticalStrut(2));
        titleBox.add(subtitle);

        JButton refreshBtn = UiTheme.createSecondaryButton("Refresh List");
        refreshBtn.addActionListener(e -> refreshData());

        header.add(titleBox, BorderLayout.CENTER);
        header.add(refreshBtn, BorderLayout.EAST);
        return header;
    }

    private JPanel buildFormCard() {
        RoundedPanel card = new RoundedPanel(new BorderLayout(10, 12));
        styleInputs();

        JPanel topRow = new JPanel(new BorderLayout(10, 6));
        topRow.setOpaque(false);
        topRow.add(UiTheme.createSectionTitle("Crop Registration & Optimal Thresholds"), BorderLayout.WEST);

        feedbackBanner.setBorder(BorderFactory.createEmptyBorder(6, 12, 6, 12));
        feedbackLabel.setFont(UiTheme.FONT_CAPTION);
        feedbackLabel.setForeground(UiTheme.PRIMARY_GREEN);
        feedbackBanner.add(feedbackLabel, BorderLayout.CENTER);
        topRow.add(feedbackBanner, BorderLayout.EAST);

        // Two logical form groups side-by-side
        JPanel groupsRow = new JPanel(new GridLayout(1, 2, 16, 12));
        groupsRow.setOpaque(false);

        // Group 1: Crop Identity + Live Image Preview
        RoundedPanel identityOuter = new RoundedPanel(new BorderLayout(12, 8), 10, UiTheme.BG_SURFACE_ALT, UiTheme.BORDER_SUBTLE);
        JPanel identityFields = new JPanel(new GridBagLayout());
        identityFields.setOpaque(false);
        GridBagConstraints g1 = new GridBagConstraints();
        g1.insets = new Insets(5, 6, 5, 8);
        g1.anchor = GridBagConstraints.WEST;
        g1.fill = GridBagConstraints.HORIZONTAL;

        g1.gridx = 0; g1.gridy = 0; g1.gridwidth = 2;
        identityFields.add(UiTheme.createSectionTitle("1. Crop Profile"), g1);
        g1.gridwidth = 1;

        addPair(identityFields, g1, 1, "Crop Name *", nameField);
        addPair(identityFields, g1, 2, "Variety", varietyField);
        addPair(identityFields, g1, 3, "Planted (YYYY-MM-DD)", plantedDateField);
        addPair(identityFields, g1, 4, "Notes", notesField);

        JPanel previewBox = new JPanel();
        previewBox.setOpaque(false);
        previewBox.setLayout(new BoxLayout(previewBox, BoxLayout.Y_AXIS));
        previewBox.setBorder(BorderFactory.createEmptyBorder(8, 4, 4, 4));
        cropPreviewImageLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        cropPreviewImageLabel.setPreferredSize(new Dimension(88, 88));
        cropPreviewCaptionLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        cropPreviewCaptionLabel.setFont(UiTheme.FONT_CAPTION);
        cropPreviewCaptionLabel.setForeground(UiTheme.TEXT_SECONDARY);
        previewBox.add(cropPreviewImageLabel);
        previewBox.add(Box.createVerticalStrut(4));
        previewBox.add(cropPreviewCaptionLabel);

        identityOuter.add(identityFields, BorderLayout.CENTER);
        identityOuter.add(previewBox, BorderLayout.EAST);

        // Group 2: Optimal Environmental Thresholds
        RoundedPanel thresholdGroup = new RoundedPanel(new BorderLayout(8, 8), 10, UiTheme.BG_SURFACE_ALT, UiTheme.BORDER_SUBTLE);
        JPanel thresholdFields = new JPanel(new GridBagLayout());
        thresholdFields.setOpaque(false);
        GridBagConstraints g2 = new GridBagConstraints();
        g2.insets = new Insets(5, 6, 5, 8);
        g2.anchor = GridBagConstraints.WEST;
        g2.fill = GridBagConstraints.HORIZONTAL;

        g2.gridx = 0; g2.gridy = 0; g2.gridwidth = 4;
        thresholdFields.add(UiTheme.createSectionTitle("2. Optimal Microclimate Thresholds"), g2);
        g2.gridwidth = 1;

        addMinMaxRow(thresholdFields, g2, 1, "Temperature (C)", tempMinField, tempMaxField);
        addMinMaxRow(thresholdFields, g2, 2, "Humidity (%)", humidityMinField, humidityMaxField);
        addMinMaxRow(thresholdFields, g2, 3, "Soil Moisture (%)", moistureMinField, moistureMaxField);

        // Quick-select crop visual badges for Tomato, Cabbage, Potato
        JPanel presetsStrip = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        presetsStrip.setOpaque(false);
        JLabel presetLbl = new JLabel("Featured Crops:");
        presetLbl.setFont(UiTheme.FONT_CAPTION);
        presetLbl.setForeground(UiTheme.TEXT_SECONDARY);
        presetsStrip.add(presetLbl);
        presetsStrip.add(createCropPresetButton("Tomato", 18, 27, 55, 75, 45, 70));
        presetsStrip.add(createCropPresetButton("Cabbage", 15, 22, 60, 80, 50, 75));
        presetsStrip.add(createCropPresetButton("Potato", 14, 24, 55, 75, 45, 70));

        thresholdGroup.add(thresholdFields, BorderLayout.CENTER);
        thresholdGroup.add(presetsStrip, BorderLayout.SOUTH);

        groupsRow.add(identityOuter);
        groupsRow.add(thresholdGroup);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 2));
        buttons.setOpaque(false);

        JButton addButton = UiTheme.createPrimaryButton("Add Crop");
        JButton updateButton = UiTheme.createSecondaryButton("Update Selected");
        JButton deleteButton = UiTheme.createDangerButton("Delete Selected");
        JButton clearButton = UiTheme.createSecondaryButton("Clear Form");

        addButton.addActionListener(e -> handleAddCrop());
        updateButton.addActionListener(e -> handleUpdateCrop());
        deleteButton.addActionListener(e -> handleDeleteCrop());
        clearButton.addActionListener(e -> clearForm());

        buttons.add(addButton);
        buttons.add(updateButton);
        buttons.add(deleteButton);
        buttons.add(clearButton);

        card.add(topRow, BorderLayout.NORTH);
        card.add(groupsRow, BorderLayout.CENTER);
        card.add(buttons, BorderLayout.SOUTH);
        return card;
    }

    private JPanel buildTableCard() {
        RoundedPanel card = new RoundedPanel(new BorderLayout(8, 10));
        card.setPreferredSize(new Dimension(600, 310));
        card.setMinimumSize(new Dimension(320, 260));

        JPanel toolbar = new JPanel(new BorderLayout(8, 0));
        toolbar.setOpaque(false);
        toolbar.add(UiTheme.createSectionTitle("Registered Crops"), BorderLayout.WEST);

        JPanel searchPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        searchPanel.setOpaque(false);
        JLabel filterLbl = new JLabel("Filter:");
        filterLbl.setFont(UiTheme.FONT_BODY);
        filterLbl.setForeground(UiTheme.TEXT_SECONDARY);
        UiTheme.styleTextField(searchField);
        searchField.setToolTipText("Filter crops by name or variety");
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                applyFilter();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                applyFilter();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                applyFilter();
            }
        });
        searchPanel.add(filterLbl);
        searchPanel.add(searchField);
        toolbar.add(searchPanel, BorderLayout.EAST);

        JScrollPane scroll = new JScrollPane(cropTable);
        scroll.setBorder(BorderFactory.createLineBorder(new Color(230, 236, 232)));
        scroll.getViewport().setBackground(Color.WHITE);

        card.add(toolbar, BorderLayout.NORTH);
        card.add(scroll, BorderLayout.CENTER);
        return card;
    }

    private void addPair(JPanel panel, GridBagConstraints gbc, int row, String labelText, JTextField field) {
        gbc.gridy = row;
        gbc.gridx = 0;
        gbc.weightx = 0;
        panel.add(makeFieldLabel(labelText), gbc);
        gbc.gridx = 1;
        gbc.weightx = 1.0;
        panel.add(field, gbc);
    }

    private void addMinMaxRow(JPanel panel, GridBagConstraints gbc, int row, String labelText,
                              JTextField minField, JTextField maxField) {
        gbc.gridy = row;
        gbc.gridx = 0;
        gbc.weightx = 0;
        panel.add(makeFieldLabel(labelText + " Min:"), gbc);
        gbc.gridx = 1;
        gbc.weightx = 0.5;
        panel.add(minField, gbc);
        gbc.gridx = 2;
        gbc.weightx = 0;
        panel.add(makeFieldLabel("Max:"), gbc);
        gbc.gridx = 3;
        gbc.weightx = 0.5;
        panel.add(maxField, gbc);
    }

    private void styleInputs() {
        for (JTextField field : new JTextField[]{
                nameField, varietyField, tempMinField, tempMaxField,
                humidityMinField, humidityMaxField, moistureMinField,
                moistureMaxField, plantedDateField, notesField
        }) {
            UiTheme.styleTextField(field);
        }
    }

    private JLabel makeFieldLabel(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setFont(UiTheme.FONT_BODY);
        lbl.setForeground(UiTheme.TEXT_SECONDARY);
        return lbl;
    }

    private void handleAddCrop() {
        try {
            Crop crop = readCropFromForm();
            Crop saved = cropService.addCrop(crop);
            clearForm();
            setFeedback("Added crop: " + saved.getName(), false);
            refreshData();
            notifyCropsChanged();
        } catch (NumberFormatException ex) {
            showValidationError("Please enter valid numeric values for temperature, humidity, and moisture thresholds.");
        } catch (IllegalArgumentException | DateTimeParseException | DatabaseException ex) {
            showValidationError(ex.getMessage());
        }
    }

    private void handleUpdateCrop() {
        if (selectedCropId == null) {
            showValidationError("Select a crop row from the table first to update.");
            return;
        }
        try {
            Crop crop = readCropFromForm();
            crop.setId(selectedCropId);
            cropService.updateCrop(crop);
            setFeedback("Updated crop #" + selectedCropId + " (" + crop.getName() + ")", false);
            refreshData();
            notifyCropsChanged();
        } catch (NumberFormatException ex) {
            showValidationError("Please enter valid numeric values for temperature, humidity, and moisture thresholds.");
        } catch (IllegalArgumentException | DateTimeParseException | DatabaseException ex) {
            showValidationError(ex.getMessage());
        }
    }

    private void handleDeleteCrop() {
        if (selectedCropId == null) {
            showValidationError("Select a crop row from the table first to delete.");
            return;
        }
        int choice = JOptionPane.showConfirmDialog(this,
                "Delete selected crop and its associated readings, irrigation records, and alerts?",
                "Confirm Delete", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (choice != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            cropService.removeCrop(selectedCropId);
            clearForm();
            setFeedback("Deleted selected crop.", false);
            refreshData();
            notifyCropsChanged();
        } catch (DatabaseException ex) {
            showError("Unable to delete crop", ex.getMessage());
        }
    }

    private Crop readCropFromForm() {
        double tempMin = Double.parseDouble(tempMinField.getText().trim());
        double tempMax = Double.parseDouble(tempMaxField.getText().trim());
        double humMin = Double.parseDouble(humidityMinField.getText().trim());
        double humMax = Double.parseDouble(humidityMaxField.getText().trim());
        double moistMin = Double.parseDouble(moistureMinField.getText().trim());
        double moistMax = Double.parseDouble(moistureMaxField.getText().trim());
        LocalDate planted = plantedDateField.getText().isBlank()
                ? LocalDate.now()
                : LocalDate.parse(plantedDateField.getText().trim());

        return new Crop(
                nameField.getText().trim(),
                varietyField.getText().trim(),
                tempMin, tempMax,
                humMin, humMax,
                moistMin, moistMax,
                planted,
                notesField.getText().trim()
        );
    }

    private void populateFormFromSelection() {
        int row = cropTable.getSelectedRow();
        if (row < 0 || row >= displayedCrops.size()) {
            return;
        }
        Crop crop = displayedCrops.get(row);
        selectedCropId = crop.getId();
        nameField.setText(crop.getName());
        varietyField.setText(crop.getVariety() != null ? crop.getVariety() : "");
        tempMinField.setText(String.valueOf(crop.getOptimalTempMin()));
        tempMaxField.setText(String.valueOf(crop.getOptimalTempMax()));
        humidityMinField.setText(String.valueOf(crop.getOptimalHumidityMin()));
        humidityMaxField.setText(String.valueOf(crop.getOptimalHumidityMax()));
        moistureMinField.setText(String.valueOf(crop.getOptimalMoistureMin()));
        moistureMaxField.setText(String.valueOf(crop.getOptimalMoistureMax()));
        plantedDateField.setText(crop.getPlantedDate() != null ? crop.getPlantedDate().toString() : "");
        notesField.setText(crop.getNotes() != null ? crop.getNotes() : "");
        setFeedback("Editing Crop #" + crop.getId() + " (" + crop.getName() + ")", false);
    }

    private void clearForm() {
        selectedCropId = null;
        cropTable.clearSelection();
        nameField.setText("");
        varietyField.setText("");
        tempMinField.setText("18.0");
        tempMaxField.setText("28.0");
        humidityMinField.setText("50.0");
        humidityMaxField.setText("75.0");
        moistureMinField.setText("40.0");
        moistureMaxField.setText("70.0");
        plantedDateField.setText(LocalDate.now().toString());
        notesField.setText("");
        setFeedback("Ready to register a new crop.", false);
    }

    public final void refreshData() {
        try {
            allCrops = cropService.getAllCrops();
            applyFilter();
        } catch (DatabaseException ex) {
            showError("Database Error", ex.getMessage());
        }
    }

    private void applyFilter() {
        String query = searchField.getText() != null ? searchField.getText().trim().toLowerCase() : "";
        displayedCrops = new ArrayList<>();
        tableModel.setRowCount(0);

        for (Crop c : allCrops) {
            boolean matches = query.isEmpty()
                    || (c.getName() != null && c.getName().toLowerCase().contains(query))
                    || (c.getVariety() != null && c.getVariety().toLowerCase().contains(query));
            if (matches) {
                displayedCrops.add(c);
                tableModel.addRow(new Object[]{
                        c.getName(),
                        c.getId(),
                        c.getName(),
                        c.getVariety(),
                        String.format("%.1f - %.1f", c.getOptimalTempMin(), c.getOptimalTempMax()),
                        String.format("%.1f - %.1f", c.getOptimalHumidityMin(), c.getOptimalHumidityMax()),
                        String.format("%.1f - %.1f", c.getOptimalMoistureMin(), c.getOptimalMoistureMax()),
                        c.getPlantedDate(),
                        c.getNotes()
                });
            }
        }
    }

    private JButton createCropPresetButton(String cropName,
                                           double tMin, double tMax,
                                           double hMin, double hMax,
                                           double mMin, double mMax) {
        JButton btn = UiTheme.createSecondaryButton(cropName);
        btn.setIcon(ImageAssets.getCropIcon(cropName, 20));
        btn.setIconTextGap(6);
        btn.setPreferredSize(new Dimension(112, 30));
        btn.setToolTipText("Fill recommended thresholds for " + cropName);
        btn.addActionListener(e -> {
            selectedCropId = null;
            cropTable.clearSelection();
            nameField.setText(cropName);
            tempMinField.setText(String.valueOf(tMin));
            tempMaxField.setText(String.valueOf(tMax));
            humidityMinField.setText(String.valueOf(hMin));
            humidityMaxField.setText(String.valueOf(hMax));
            moistureMinField.setText(String.valueOf(mMin));
            moistureMaxField.setText(String.valueOf(mMax));
            setFeedback("Loaded recommended profile for " + cropName + ".", false);
        });
        return btn;
    }

    private void updateCropPreviewImage(String cropName) {
        cropPreviewImageLabel.setIcon(ImageAssets.getCropIcon(cropName, 84));
        if (cropName == null || cropName.isBlank()) {
            cropPreviewCaptionLabel.setText("Crop Preview");
        } else {
            cropPreviewCaptionLabel.setText(cropName.trim());
        }
    }

    private static class CropThumbnailRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                                                       boolean isSelected, boolean hasFocus,
                                                       int row, int column) {
            JLabel lbl = (JLabel) super.getTableCellRendererComponent(table, "", isSelected, hasFocus, row, column);
            lbl.setHorizontalAlignment(CENTER);
            lbl.setIcon(ImageAssets.getCropIcon(value != null ? value.toString() : "", 34));
            if (!isSelected) {
                lbl.setBackground(row % 2 == 0 ? Color.WHITE : UiTheme.BG_SURFACE_ALT);
            }
            return lbl;
        }
    }

    private void setFeedback(String message, boolean isError) {
        feedbackLabel.setText(message);
        if (isError) {
            feedbackBanner.setCardColors(UiTheme.CRITICAL_BG, new Color(252, 165, 165));
            feedbackLabel.setForeground(UiTheme.CRITICAL_FG);
        } else {
            feedbackBanner.setCardColors(UiTheme.SOFT_GREEN_BG, UiTheme.BORDER_SUBTLE);
            feedbackLabel.setForeground(UiTheme.PRIMARY_GREEN);
        }
    }

    private void showValidationError(String message) {
        setFeedback(message, true);
        showError("Validation Error", message);
    }

    private void notifyCropsChanged() {
        if (onCropsChanged != null) {
            onCropsChanged.run();
        }
    }

    private void showError(String title, String message) {
        JOptionPane.showMessageDialog(this, message, title, JOptionPane.ERROR_MESSAGE);
    }
}
