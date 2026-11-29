package com.urbanfarming.gui;

import javax.swing.BorderFactory;
import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.RenderingHints;

/**
 * Lightweight rounded-corner card container with a subtle border.
 */
public class RoundedPanel extends JPanel {

    private final int cornerRadius;
    private Color cardBackground;
    private Color borderColor;

    public RoundedPanel(LayoutManager layout) {
        this(layout, 14, UiTheme.BG_CARD, UiTheme.BORDER_SUBTLE);
    }

    public RoundedPanel(LayoutManager layout, int cornerRadius, Color cardBackground, Color borderColor) {
        super(layout);
        this.cornerRadius = cornerRadius;
        this.cardBackground = cardBackground;
        this.borderColor = borderColor;
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));
    }

    public void setCardColors(Color background, Color border) {
        this.cardBackground = background;
        this.borderColor = border;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();
        g2.setColor(cardBackground);
        g2.fillRoundRect(0, 0, w - 1, h - 1, cornerRadius, cornerRadius);

        if (borderColor != null) {
            g2.setColor(borderColor);
            g2.setStroke(new BasicStroke(1f));
            g2.drawRoundRect(0, 0, w - 1, h - 1, cornerRadius, cornerRadius);
        }
        g2.dispose();
        super.paintComponent(g);
    }
}
