package com.urbanfarming.gui;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;

/**
 * Reusable KPI summary card displaying a title, primary metric value,
 * descriptive subtitle, colored accent bar, and optional vector icon badge.
 */
public class StatCard extends RoundedPanel {

    private final JPanel accentBar = new JPanel();
    private final JLabel titleLabel = new JLabel();
    private final JLabel valueLabel = new JLabel("--");
    private final JLabel subtitleLabel = new JLabel();
    private final JLabel iconLabel = new JLabel();

    public StatCard(String title, Color accentColor) {
        this(title, accentColor, null);
    }

    public StatCard(String title, Color accentColor, UiIcons.Kind iconKind) {
        super(new BorderLayout(0, 6));
        setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));

        accentBar.setBackground(accentColor);
        accentBar.setPreferredSize(new Dimension(4, 40));

        JPanel content = new JPanel();
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 6));

        titleLabel.setText(title);
        titleLabel.setFont(UiTheme.FONT_CAPTION);
        titleLabel.setForeground(UiTheme.TEXT_SECONDARY);

        valueLabel.setFont(UiTheme.FONT_KPI);
        valueLabel.setForeground(UiTheme.TEXT_PRIMARY);

        subtitleLabel.setFont(UiTheme.FONT_CAPTION);
        subtitleLabel.setForeground(UiTheme.TEXT_SECONDARY);

        content.add(titleLabel);
        content.add(Box.createVerticalStrut(3));
        content.add(valueLabel);
        content.add(Box.createVerticalStrut(3));
        content.add(subtitleLabel);

        add(accentBar, BorderLayout.WEST);
        add(content, BorderLayout.CENTER);

        if (iconKind != null) {
            iconLabel.setIcon(UiIcons.badge(iconKind, 16, accentColor, softTint(accentColor)));
            iconLabel.setVerticalAlignment(JLabel.TOP);
            add(iconLabel, BorderLayout.EAST);
        }
    }

    public void updateMetric(String value, String subtitle) {
        valueLabel.setText(value);
        subtitleLabel.setText(subtitle != null ? subtitle : "");
    }

    public void setAccentColor(Color accentColor) {
        accentBar.setBackground(accentColor);
    }

    private static Color softTint(Color c) {
        int r = Math.min(255, (c.getRed() + 255 * 4) / 5);
        int g = Math.min(255, (c.getGreen() + 255 * 4) / 5);
        int b = Math.min(255, (c.getBlue() + 255 * 4) / 5);
        return new Color(r, g, b);
    }
}
