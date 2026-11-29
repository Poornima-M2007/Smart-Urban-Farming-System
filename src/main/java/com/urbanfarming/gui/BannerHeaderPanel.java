package com.urbanfarming.gui;

import javax.swing.BorderFactory;
import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.Optional;

/**
 * Rounded hero banner panel that renders a decorative rooftop greenhouse/urban farming
 * image with aspect-preserving cover scaling and a readable dark-green overlay gradient.
 */
public class BannerHeaderPanel extends JPanel {

    private final int cornerRadius;

    public BannerHeaderPanel(LayoutManager layout) {
        this(layout, 14);
    }

    public BannerHeaderPanel(LayoutManager layout, int cornerRadius) {
        super(layout);
        this.cornerRadius = cornerRadius;
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(20, 22, 20, 22));
        setPreferredSize(new Dimension(600, 142));
        setMinimumSize(new Dimension(320, 128));
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();

        // Base fallback gradient
        g2.setPaint(new GradientPaint(0, 0, new Color(18, 48, 37), w, h, new Color(34, 102, 72)));
        g2.fillRoundRect(0, 0, w - 1, h - 1, cornerRadius, cornerRadius);

        Optional<BufferedImage> bannerOpt = ImageAssets.getDashboardBanner();
        if (bannerOpt.isPresent()) {
            ImageAssets.drawCoverImage(g2, bannerOpt.get(), w, h, cornerRadius);
            // Left-to-right readability overlay so white title text remains crisp
            g2.setPaint(new GradientPaint(
                    0, 0, new Color(14, 38, 29, 225),
                    w * 0.78f, 0, new Color(16, 46, 35, 75)));
            g2.fillRoundRect(0, 0, w - 1, h - 1, cornerRadius, cornerRadius);
        }

        g2.setColor(new Color(22, 90, 62, 160));
        g2.setStroke(new BasicStroke(1f));
        g2.drawRoundRect(0, 0, w - 1, h - 1, cornerRadius, cornerRadius);

        g2.dispose();
        super.paintComponent(g);
    }
}
