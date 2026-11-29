package com.urbanfarming.gui;

import com.urbanfarming.model.SensorReading;

import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Stroke;
import java.awt.geom.GeneralPath;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.function.ToDoubleFunction;

/**
 * Lightweight responsive Swing chart plotting recent historical Temperature (C),
 * Humidity (%), and Soil Moisture (%) readings for a selected crop.
 */
public class SensorChartPanel extends JPanel {

    private static final Color TEMP_COLOR = new Color(234, 88, 12);
    private static final Color HUMIDITY_COLOR = new Color(14, 165, 233);
    private static final Color MOISTURE_COLOR = new Color(22, 163, 74);
    private static final Color MOISTURE_FILL = new Color(22, 163, 74, 28);
    private static final DateTimeFormatter AXIS_FMT = DateTimeFormatter.ofPattern("HH:mm");

    private List<SensorReading> readings = List.of();
    private String cropTitle = "Selected Crop";

    public SensorChartPanel() {
        setOpaque(false);
        setPreferredSize(new Dimension(560, 235));
        setMinimumSize(new Dimension(340, 200));
    }

    public void setReadings(String cropTitle, List<SensorReading> cropReadings) {
        this.cropTitle = (cropTitle != null && !cropTitle.isBlank()) ? cropTitle : "Selected Crop";
        if (cropReadings == null || cropReadings.isEmpty()) {
            this.readings = List.of();
        } else {
            List<SensorReading> sorted = new ArrayList<>(cropReadings);
            sorted.sort(Comparator.comparing(SensorReading::getRecordedAt));
            int maxPoints = 20;
            if (sorted.size() > maxPoints) {
                sorted = sorted.subList(sorted.size() - maxPoints, sorted.size());
            }
            this.readings = Collections.unmodifiableList(sorted);
        }
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();

        g2.setFont(UiTheme.FONT_SECTION);
        g2.setColor(UiTheme.TEXT_PRIMARY);
        g2.drawString("Historical Microclimate Trends — " + cropTitle, 8, 19);

        drawLegend(g2, w);

        int padLeft = 44;
        int padRight = 18;
        int padTop = 38;
        int padBottom = 32;
        int plotW = Math.max(40, w - padLeft - padRight);
        int plotH = Math.max(40, h - padTop - padBottom);

        g2.setColor(new Color(249, 251, 250));
        g2.fillRoundRect(padLeft, padTop, plotW, plotH, 10, 10);

        Stroke defaultStroke = g2.getStroke();
        Stroke dashed = new BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER,
                10f, new float[]{4f, 4f}, 0f);
        g2.setFont(UiTheme.FONT_CAPTION);

        for (int tick = 0; tick <= 100; tick += 25) {
            int y = padTop + plotH - (int) Math.round((tick / 100.0) * plotH);
            g2.setStroke(tick == 0 ? defaultStroke : dashed);
            g2.setColor(new Color(224, 232, 227));
            g2.drawLine(padLeft, y, padLeft + plotW, y);
            g2.setColor(UiTheme.TEXT_SECONDARY);
            g2.drawString(String.valueOf(tick), 10, y + 4);
        }
        g2.setStroke(defaultStroke);

        if (readings.isEmpty()) {
            g2.setFont(UiTheme.FONT_BODY);
            g2.setColor(UiTheme.TEXT_SECONDARY);
            String msg = "No historical readings recorded yet for " + cropTitle + ".";
            FontMetrics fm = g2.getFontMetrics();
            int msgX = padLeft + Math.max(8, (plotW - fm.stringWidth(msg)) / 2);
            int msgY = padTop + plotH / 2;
            g2.drawString(msg, msgX, msgY);
            g2.dispose();
            return;
        }

        int count = readings.size();
        int[] xs = new int[count];
        for (int i = 0; i < count; i++) {
            xs[i] = count == 1
                    ? padLeft + plotW / 2
                    : padLeft + (int) Math.round((i * 1.0 / (count - 1)) * plotW);
        }

        drawSeries(g2, xs, padTop, plotH, MOISTURE_COLOR, MOISTURE_FILL, SensorReading::getSoilMoisturePercent);
        drawSeries(g2, xs, padTop, plotH, HUMIDITY_COLOR, null, SensorReading::getHumidityPercent);
        drawSeries(g2, xs, padTop, plotH, TEMP_COLOR, null, SensorReading::getTemperatureCelsius);

        // X-axis timestamp labels
        g2.setColor(UiTheme.TEXT_SECONDARY);
        g2.setFont(UiTheme.FONT_CAPTION);
        drawXLabel(g2, xs[0], h - 10, readings.get(0));
        if (count > 2) {
            int mid = count / 2;
            drawXLabel(g2, xs[mid], h - 10, readings.get(mid));
        }
        if (count > 1) {
            drawXLabel(g2, xs[count - 1], h - 10, readings.get(count - 1));
        }

        g2.dispose();
    }

    private void drawLegend(Graphics2D g2, int width) {
        g2.setFont(UiTheme.FONT_CAPTION);
        String[] labels = {"Temp (C)", "Humidity (%)", "Moisture (%)"};
        Color[] colors = {TEMP_COLOR, HUMIDITY_COLOR, MOISTURE_COLOR};
        int x = Math.max(240, width - 290);
        for (int i = 0; i < labels.length; i++) {
            g2.setColor(new Color(colors[i].getRed(), colors[i].getGreen(), colors[i].getBlue(), 24));
            g2.fillRoundRect(x - 4, 6, 86, 18, 8, 8);
            g2.setColor(colors[i]);
            g2.fillOval(x + 2, 11, 8, 8);
            g2.setColor(UiTheme.TEXT_PRIMARY);
            g2.drawString(labels[i], x + 14, 19);
            x += 94;
        }
    }

    private void drawSeries(Graphics2D g2, int[] xs, int padTop, int plotH,
                            Color lineColor, Color fillColor,
                            ToDoubleFunction<SensorReading> extractor) {
        int count = readings.size();
        int[] ys = new int[count];
        for (int i = 0; i < count; i++) {
            double clamped = Math.max(0.0, Math.min(100.0, extractor.applyAsDouble(readings.get(i))));
            ys[i] = padTop + plotH - (int) Math.round((clamped / 100.0) * plotH);
        }

        if (fillColor != null && count > 1) {
            GeneralPath area = new GeneralPath();
            area.moveTo(xs[0], padTop + plotH);
            for (int i = 0; i < count; i++) {
                area.lineTo(xs[i], ys[i]);
            }
            area.lineTo(xs[count - 1], padTop + plotH);
            area.closePath();
            g2.setColor(fillColor);
            g2.fill(area);
        }

        g2.setColor(lineColor);
        g2.setStroke(new BasicStroke(2.3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        if (count > 1) {
            g2.drawPolyline(xs, ys, count);
        }
        for (int i = 0; i < count; i++) {
            g2.setColor(Color.WHITE);
            g2.fillOval(xs[i] - 4, ys[i] - 4, 8, 8);
            g2.setColor(lineColor);
            g2.fillOval(xs[i] - 3, ys[i] - 3, 6, 6);
        }
    }

    private void drawXLabel(Graphics2D g2, int x, int y, SensorReading reading) {
        if (reading.getRecordedAt() == null) {
            return;
        }
        String text = AXIS_FMT.format(reading.getRecordedAt());
        FontMetrics fm = g2.getFontMetrics();
        int tx = Math.max(4, Math.min(getWidth() - fm.stringWidth(text) - 4, x - fm.stringWidth(text) / 2));
        g2.drawString(text, tx, y);
    }
}
