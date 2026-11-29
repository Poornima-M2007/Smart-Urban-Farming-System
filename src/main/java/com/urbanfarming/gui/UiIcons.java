package com.urbanfarming.gui;

import javax.swing.Icon;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.GeneralPath;

/**
 * Minimalist anti-aliased vector icons for navigation, KPI cards, and section headers.
 */
public final class UiIcons {

    public enum Kind {
        DASHBOARD,
        CROP,
        MONITORING,
        ALERTS,
        THERMOMETER,
        HUMIDITY,
        MOISTURE,
        LIGHT,
        WATER,
        IRRIGATION,
        REPORT
    }

    private UiIcons() {
    }

    public static Icon of(Kind kind, int size, Color color) {
        return new VectorIcon(kind, size, color, null);
    }

    public static Icon badge(Kind kind, int iconSize, Color fg, Color badgeBg) {
        return new VectorIcon(kind, iconSize, fg, badgeBg);
    }

    private static class VectorIcon implements Icon {
        private final Kind kind;
        private final int size;
        private final Color fg;
        private final Color badgeBg;

        VectorIcon(Kind kind, int size, Color fg, Color badgeBg) {
            this.kind = kind;
            this.size = size;
            this.fg = fg;
            this.badgeBg = badgeBg;
        }

        @Override
        public int getIconWidth() {
            return badgeBg != null ? size + 14 : size;
        }

        @Override
        public int getIconHeight() {
            return badgeBg != null ? size + 14 : size;
        }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int drawX = x;
            int drawY = y;
            if (badgeBg != null) {
                int box = size + 14;
                g2.setColor(badgeBg);
                g2.fillRoundRect(x, y, box, box, 10, 10);
                drawX = x + 7;
                drawY = y + 7;
            }

            g2.translate(drawX, drawY);
            g2.setColor(fg);
            g2.setStroke(new BasicStroke(Math.max(1.5f, size / 10f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

            int s = size;
            switch (kind) {
                case DASHBOARD -> {
                    int b = Math.max(4, s / 2 - 2);
                    g2.drawRoundRect(1, 1, b, b, 2, 2);
                    g2.drawRoundRect(s - b - 1, 1, b, b, 2, 2);
                    g2.drawRoundRect(1, s - b - 1, b, b, 2, 2);
                    g2.drawRoundRect(s - b - 1, s - b - 1, b, b, 2, 2);
                }
                case CROP -> {
                    GeneralPath leaf = new GeneralPath();
                    leaf.moveTo(s * 0.2, s * 0.8);
                    leaf.quadTo(s * 0.15, s * 0.25, s * 0.85, s * 0.15);
                    leaf.quadTo(s * 0.75, s * 0.85, s * 0.2, s * 0.8);
                    g2.draw(leaf);
                    g2.drawLine((int) (s * 0.2), (int) (s * 0.8), (int) (s * 0.65), (int) (s * 0.35));
                }
                case MONITORING -> {
                    GeneralPath pulse = new GeneralPath();
                    pulse.moveTo(1, s * 0.55);
                    pulse.lineTo(s * 0.28, s * 0.55);
                    pulse.lineTo(s * 0.42, s * 0.2);
                    pulse.lineTo(s * 0.58, s * 0.82);
                    pulse.lineTo(s * 0.72, s * 0.45);
                    pulse.lineTo(s - 1, s * 0.45);
                    g2.draw(pulse);
                }
                case ALERTS -> {
                    GeneralPath bell = new GeneralPath();
                    bell.moveTo(s * 0.25, s * 0.7);
                    bell.lineTo(s * 0.25, s * 0.45);
                    bell.quadTo(s * 0.25, s * 0.15, s * 0.5, s * 0.15);
                    bell.quadTo(s * 0.75, s * 0.15, s * 0.75, s * 0.45);
                    bell.lineTo(s * 0.75, s * 0.7);
                    bell.closePath();
                    g2.draw(bell);
                    g2.drawLine((int) (s * 0.16), (int) (s * 0.72), (int) (s * 0.84), (int) (s * 0.72));
                    g2.drawLine((int) (s * 0.42), (int) (s * 0.86), (int) (s * 0.58), (int) (s * 0.86));
                }
                case THERMOMETER -> {
                    int cx = s / 2;
                    g2.drawRoundRect(cx - 2, 2, 4, s - 7, 3, 3);
                    g2.fillOval(cx - 4, s - 7, 8, 8);
                }
                case HUMIDITY, WATER -> {
                    GeneralPath drop = new GeneralPath();
                    drop.moveTo(s * 0.5, s * 0.12);
                    drop.quadTo(s * 0.85, s * 0.52, s * 0.78, s * 0.72);
                    drop.quadTo(s * 0.70, s * 0.90, s * 0.5, s * 0.90);
                    drop.quadTo(s * 0.30, s * 0.90, s * 0.22, s * 0.72);
                    drop.quadTo(s * 0.15, s * 0.52, s * 0.5, s * 0.12);
                    g2.draw(drop);
                }
                case MOISTURE -> {
                    g2.drawArc(2, (int) (s * 0.15), s - 4, (int) (s * 0.45), 0, 180);
                    g2.drawLine(2, (int) (s * 0.62), s - 2, (int) (s * 0.62));
                    g2.drawLine(4, (int) (s * 0.82), s - 4, (int) (s * 0.82));
                }
                case LIGHT -> {
                    int r = Math.max(3, s / 4);
                    int cx = s / 2;
                    int cy = s / 2;
                    g2.drawOval(cx - r, cy - r, r * 2, r * 2);
                    g2.drawLine(cx, 1, cx, 3);
                    g2.drawLine(cx, s - 3, cx, s - 1);
                    g2.drawLine(1, cy, 3, cy);
                    g2.drawLine(s - 3, cy, s - 1, cy);
                }
                case IRRIGATION -> {
                    g2.drawLine(2, (int) (s * 0.28), s - 2, (int) (s * 0.28));
                    g2.drawLine(s / 2, (int) (s * 0.14), s / 2, (int) (s * 0.28));
                    g2.drawLine((int) (s * 0.28), (int) (s * 0.45), (int) (s * 0.20), (int) (s * 0.85));
                    g2.drawLine(s / 2, (int) (s * 0.45), s / 2, (int) (s * 0.88));
                    g2.drawLine((int) (s * 0.72), (int) (s * 0.45), (int) (s * 0.80), (int) (s * 0.85));
                }
                case REPORT -> {
                    g2.drawRoundRect(2, 1, s - 4, s - 2, 2, 2);
                    g2.drawLine(5, (int) (s * 0.35), s - 5, (int) (s * 0.35));
                    g2.drawLine(5, (int) (s * 0.56), s - 5, (int) (s * 0.56));
                    g2.drawLine(5, (int) (s * 0.76), (int) (s * 0.65), (int) (s * 0.76));
                }
            }
            g2.dispose();
        }
    }
}
