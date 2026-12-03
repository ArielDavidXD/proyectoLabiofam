package cu.labiofam.client.ui.common;

import cu.labiofam.client.theme.Theme;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Insets;
import java.awt.font.FontRenderContext;
import java.awt.font.LineBreakMeasurer;
import java.awt.font.TextAttribute;
import java.text.AttributedString;
import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;

public class BannerPanel extends JPanel {
    public enum Type { ERROR, WARNING, CONFIRMATION, INFO }

    private final JTextArea label;
    private Timer autoHideTimer;

    public BannerPanel() {
        setLayout(new BorderLayout());
        setVisible(false);
        label = new JTextArea();
        label.setFont(Theme.FONT_BOLD);
        label.setForeground(Theme.TEXT_PRIMARY);
        label.setLineWrap(true);
        label.setWrapStyleWord(true);
        label.setEditable(false);
        label.setFocusable(false);
        label.setOpaque(false);
        label.setBorder(null);
        label.setMargin(new Insets(0, 0, 0, 0));
        add(label, BorderLayout.CENTER);
    }

    public void showBanner(Type type, String message) {
        if (autoHideTimer != null && autoHideTimer.isRunning()) {
            autoHideTimer.stop();
        }

        switch (type) {
            case ERROR -> {
                setBackground(Theme.RED_BG);
                label.setForeground(Theme.RED_TEXT);
                setBorder(new CompoundBorder(
                    new MatteBorder(1, 1, 1, 1, Theme.RED_TEXT),
                    new EmptyBorder(8, 16, 8, 16)
                ));
            }
            case WARNING -> {
                setBackground(Theme.LIGHT_YELLOW);
                label.setForeground(Theme.OCHRE);
                setBorder(new CompoundBorder(
                    new MatteBorder(1, 1, 1, 1, Theme.YELLOW_ACCENT),
                    new EmptyBorder(8, 16, 8, 16)
                ));
            }
            case CONFIRMATION -> {
                setBackground(Theme.GREEN_BG);
                label.setForeground(Theme.GREEN_TEXT);
                setBorder(new CompoundBorder(
                    new MatteBorder(1, 1, 1, 1, Theme.GREEN_TEXT),
                    new EmptyBorder(8, 16, 8, 16)
                ));
                autoHideTimer = new Timer(5000, e -> setVisible(false));
                autoHideTimer.setRepeats(false);
                autoHideTimer.start();
            }
            case INFO -> {
                setBackground(Theme.LIGHT_BLUE);
                label.setForeground(Theme.BLUE_PRIMARY);
                setBorder(new CompoundBorder(
                    new MatteBorder(1, 1, 1, 1, Theme.BLUE_PRIMARY),
                    new EmptyBorder(8, 16, 8, 16)
                ));
            }
        }
        int width = getWidth();
        if (width <= 0 || width >= 10000) {
            width = getMaximumSize().width;
        }
        if (width <= 0 || width >= 10000) width = 640;
        Insets insets = getInsets();
        int textWidth = Math.max(180, width - insets.left - insets.right);
        label.setText(message == null ? "" : message);
        FontRenderContext frc = label.getFontMetrics(label.getFont()).getFontRenderContext();
        int lines = 0;
        for (String paragraph : label.getText().split("\\R", -1)) {
            if (paragraph.isEmpty()) {
                lines++;
                continue;
            }
            AttributedString text = new AttributedString(paragraph);
            text.addAttribute(TextAttribute.FONT, label.getFont());
            LineBreakMeasurer breaker = new LineBreakMeasurer(text.getIterator(), frc);
            while (breaker.getPosition() < paragraph.length()) {
                breaker.nextLayout(textWidth);
                lines++;
            }
        }
        int textHeight = Math.max(1, lines) * label.getFontMetrics(label.getFont()).getHeight();
        label.setPreferredSize(new Dimension(textWidth, textHeight));
        setVisible(true);
        revalidate();
        repaint();
    }

    public void hideBanner() {
        if (autoHideTimer != null && autoHideTimer.isRunning()) {
            autoHideTimer.stop();
        }
        setVisible(false);
    }
}
