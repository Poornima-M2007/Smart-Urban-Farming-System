package com.urbanfarming.gui;

import javax.imageio.ImageIO;
import javax.swing.ImageIcon;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Loads, caches, and scales decorative image assets from {@code /images/} on the classpath
 * so images render reliably both in IDE runs and packaged JAR builds.
 */
public final class ImageAssets {

    private static final String BANNER_FILE = "dashboard-banner.png";
    private static final String TOMATO_FILE = "crop-tomato.png";
    private static final String CABBAGE_FILE = "crop-cabbage.png";
    private static final String POTATO_FILE = "crop-potato.png";
    private static final String DEFAULT_CROP_FILE = "crop-default.png";

    private static final Map<String, BufferedImage> IMAGE_CACHE = new ConcurrentHashMap<>();
    private static final Map<String, ImageIcon> SCALED_ICON_CACHE = new ConcurrentHashMap<>();

    private ImageAssets() {
    }

    public static Optional<BufferedImage> getDashboardBanner() {
        return loadImage(BANNER_FILE);
    }

    public static Optional<BufferedImage> getCropImage(String cropName) {
        return loadImage(resolveCropAssetName(cropName));
    }

    public static ImageIcon getCropIcon(String cropName, int size) {
        String assetName = resolveCropAssetName(cropName);
        String cacheKey = assetName + "@" + size;
        return SCALED_ICON_CACHE.computeIfAbsent(cacheKey, k -> {
            Optional<BufferedImage> src = loadImage(assetName);
            if (src.isEmpty()) {
                return new ImageIcon(new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB));
            }
            return new ImageIcon(scaleContain(src.get(), size, size));
        });
    }

    public static String resolveCropAssetName(String cropName) {
        if (cropName == null || cropName.isBlank()) {
            return DEFAULT_CROP_FILE;
        }
        String lower = cropName.toLowerCase(Locale.ROOT);
        if (lower.contains("tomato")) {
            return TOMATO_FILE;
        }
        if (lower.contains("cabbage")) {
            return CABBAGE_FILE;
        }
        if (lower.contains("potato")) {
            return POTATO_FILE;
        }
        return DEFAULT_CROP_FILE;
    }

    public static void drawCoverImage(Graphics2D g2, BufferedImage image, int width, int height, int cornerRadius) {
        if (image == null || width <= 0 || height <= 0) {
            return;
        }
        Shape oldClip = g2.getClip();
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        g2.clip(new RoundRectangle2D.Float(0, 0, width - 1, height - 1, cornerRadius, cornerRadius));

        double imgAspect = (double) image.getWidth() / image.getHeight();
        double targetAspect = (double) width / height;

        int drawW;
        int drawH;
        if (targetAspect > imgAspect) {
            drawW = width;
            drawH = (int) Math.ceil(width / imgAspect);
        } else {
            drawH = height;
            drawW = (int) Math.ceil(height * imgAspect);
        }
        int x = (width - drawW) / 2;
        int y = (height - drawH) / 2;
        g2.drawImage(image, x, y, drawW, drawH, null);
        g2.setClip(oldClip);
    }

    private static BufferedImage scaleContain(BufferedImage src, int maxW, int maxH) {
        double scale = Math.min((double) maxW / src.getWidth(), (double) maxH / src.getHeight());
        int w = Math.max(1, (int) Math.round(src.getWidth() * scale));
        int h = Math.max(1, (int) Math.round(src.getHeight() * scale));

        BufferedImage out = new BufferedImage(maxW, maxH, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = out.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.drawImage(src, (maxW - w) / 2, (maxH - h) / 2, w, h, null);
        g2.dispose();
        return out;
    }

    private static Optional<BufferedImage> loadImage(String fileName) {
        BufferedImage cached = IMAGE_CACHE.get(fileName);
        if (cached != null) {
            return Optional.of(cached);
        }
        String resourcePath = "/images/" + fileName;
        try (InputStream in = ImageAssets.class.getResourceAsStream(resourcePath)) {
            if (in == null) {
                return Optional.empty();
            }
            BufferedImage img = ImageIO.read(in);
            if (img != null) {
                IMAGE_CACHE.putIfAbsent(fileName, img);
                return Optional.of(img);
            }
            return Optional.empty();
        } catch (IOException e) {
            return Optional.empty();
        }
    }
}
