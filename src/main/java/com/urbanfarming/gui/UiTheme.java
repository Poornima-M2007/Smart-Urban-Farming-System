package com.urbanfarming.gui;

import com.formdev.flatlaf.FlatLightLaf;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.Scrollable;
import javax.swing.ScrollPaneConstants;
import javax.swing.UIManager;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Insets;
import java.awt.LayoutManager;
import java.awt.Rectangle;

/**
 * Centralized color palette, typography, and Swing component styling helpers
 * for the Smart Urban Farming Dashboard.
 */
public final class UiTheme {

    // Sophisticated Green, White & Soft-Neutral Palette
    public static final Color SIDEBAR_BG = new Color(18, 43, 34);
    public static final Color SIDEBAR_HOVER = new Color(29, 68, 54);
    public static final Color SIDEBAR_ACTIVE = new Color(33, 94, 70);
    public static final Color SIDEBAR_TEXT = new Color(236, 253, 245);
    public static final Color SIDEBAR_MUTED = new Color(172, 214, 195);

    public static final Color BG_CANVAS = new Color(244, 247, 245);
    public static final Color BG_CARD = Color.WHITE;
    public static final Color BG_SURFACE_ALT = new Color(248, 250, 249);
    public static final Color BORDER_SUBTLE = new Color(218, 228, 222);

    public static final Color PRIMARY_GREEN = new Color(22, 121, 76);
    public static final Color PRIMARY_GREEN_HOVER = new Color(17, 98, 61);
    public static final Color ACCENT_MINT = new Color(16, 185, 129);
    public static final Color SOFT_GREEN_BG = new Color(230, 245, 237);

    public static final Color TEXT_PRIMARY = new Color(24, 38, 31);
    public static final Color TEXT_SECONDARY = new Color(92, 110, 100);

    public static final Color INFO_BG = new Color(224, 242, 254);
    public static final Color INFO_FG = new Color(7, 89, 133);
    public static final Color WARNING_BG = new Color(254, 243, 199);
    public static final Color WARNING_FG = new Color(146, 64, 14);
    public static final Color CRITICAL_BG = new Color(254, 226, 226);
    public static final Color CRITICAL_FG = new Color(153, 27, 27);

    public static final Font FONT_TITLE = new Font("Segoe UI", Font.BOLD, 20);
    public static final Font FONT_SECTION = new Font("Segoe UI", Font.BOLD, 14);
    public static final Font FONT_KPI = new Font("Segoe UI", Font.BOLD, 22);
    public static final Font FONT_BODY = new Font("Segoe UI", Font.PLAIN, 13);
    public static final Font FONT_BODY_BOLD = new Font("Segoe UI", Font.BOLD, 13);
    public static final Font FONT_CAPTION = new Font("Segoe UI", Font.PLAIN, 11);

    private UiTheme() {
    }

    public static void configureLookAndFeel() {
        try {
            FlatLightLaf.setup();
            UIManager.put("defaultFont", FONT_BODY);
            UIManager.put("Button.arc", 10);
            UIManager.put("Component.arc", 10);
            UIManager.put("TextComponent.arc", 8);
            UIManager.put("Component.focusColor", ACCENT_MINT);
            UIManager.put("Component.focusedBorderColor", PRIMARY_GREEN);
            UIManager.put("ScrollBar.width", 10);
            UIManager.put("ScrollBar.thumbArc", 999);
            UIManager.put("Table.selectionBackground", SOFT_GREEN_BG);
            UIManager.put("Table.selectionForeground", TEXT_PRIMARY);
        } catch (Exception ignored) {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignoredFallback) {
                // Keep default Swing L&F
            }
        }
    }

    public static JButton createPrimaryButton(String text) {
        JButton button = new JButton(text);
        applyBaseButtonStyle(button, PRIMARY_GREEN, Color.WHITE);
        return button;
    }

    public static JButton createSecondaryButton(String text) {
        JButton button = new JButton(text);
        applyBaseButtonStyle(button, new Color(233, 240, 236), TEXT_PRIMARY);
        return button;
    }

    public static JButton createDangerButton(String text) {
        JButton button = new JButton(text);
        applyBaseButtonStyle(button, CRITICAL_BG, CRITICAL_FG);
        return button;
    }

    private static void applyBaseButtonStyle(JButton button, Color bg, Color fg) {
        button.setFont(FONT_BODY_BOLD);
        button.setBackground(bg);
        button.setForeground(fg);
        button.setFocusPainted(false);
        button.setBorderPainted(false);
        button.setOpaque(true);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setMargin(new Insets(7, 14, 7, 14));
        Dimension pref = button.getPreferredSize();
        button.setPreferredSize(new Dimension(Math.max(pref.width, 108), 34));
    }

    public static void styleTextField(JTextField field) {
        field.setFont(FONT_BODY);
        field.setPreferredSize(new Dimension(Math.max(field.getPreferredSize().width, 90), 32));
        field.setMinimumSize(new Dimension(70, 32));
    }

    public static JLabel createSectionTitle(String text) {
        JLabel label = new JLabel(text);
        label.setFont(FONT_SECTION);
        label.setForeground(TEXT_PRIMARY);
        return label;
    }

    public static JScrollPane createPageScrollPane(JComponent content) {
        JScrollPane scroll = new JScrollPane(content);
        scroll.setBorder(null);
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED);
        scroll.getVerticalScrollBar().setUnitIncrement(18);
        scroll.getViewport().setBackground(BG_CANVAS);
        return scroll;
    }

    /**
     * Scrollable page container that stretches horizontally to the viewport width
     * while allowing vertical scrolling when window height is reduced.
     */
    public static class ScrollablePanel extends JPanel implements Scrollable {
        public ScrollablePanel(LayoutManager layout) {
            super(layout);
            setBackground(BG_CANVAS);
        }

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) {
            return 18;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) {
            return Math.max(visibleRect.height - 32, 32);
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return false;
        }
    }

    public static void styleTable(JTable table) {
        table.setFont(FONT_BODY);
        table.setRowHeight(32);
        table.setShowVerticalLines(false);
        table.setShowHorizontalLines(true);
        table.setGridColor(new Color(235, 240, 237));
        table.setIntercellSpacing(new Dimension(8, 2));
        table.setFillsViewportHeight(true);
        table.setSelectionBackground(SOFT_GREEN_BG);
        table.setSelectionForeground(TEXT_PRIMARY);

        JTableHeader header = table.getTableHeader();
        if (header != null) {
            header.setFont(FONT_BODY_BOLD);
            header.setBackground(new Color(241, 246, 243));
            header.setForeground(TEXT_PRIMARY);
            header.setPreferredSize(new Dimension(header.getPreferredSize().width, 35));
            header.setReorderingAllowed(false);
        }

        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable tbl, Object value,
                                                           boolean isSelected, boolean hasFocus,
                                                           int row, int column) {
                Component c = super.getTableCellRendererComponent(tbl, value, isSelected, hasFocus, row, column);
                if (!isSelected) {
                    c.setBackground(row % 2 == 0 ? Color.WHITE : BG_SURFACE_ALT);
                    c.setForeground(TEXT_PRIMARY);
                }
                if (c instanceof JLabel lbl) {
                    lbl.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
                }
                return c;
            }
        });
    }
}
