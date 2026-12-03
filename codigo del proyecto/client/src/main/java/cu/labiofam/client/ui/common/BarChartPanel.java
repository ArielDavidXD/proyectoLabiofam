package cu.labiofam.client.ui.common;

import cu.labiofam.client.theme.Theme;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JPanel;

/** Gráfico de barras horizontales para conservar legibles los nombres largos. */
public class BarChartPanel extends JPanel {
    public static class BarItem {
        public final String label;
        public final double value;
        public final String displayValue;
        public final boolean favorable;

        public BarItem(String label, double value, String displayValue, boolean favorable) {
            this.label = label;
            this.value = value;
            this.displayValue = displayValue;
            this.favorable = favorable;
        }
    }

    private final List<BarItem> items = new ArrayList<>();
    private boolean isPercentage = true;
    private double referenceLineValue = 100.0;
    private boolean showReferenceLine = true;

    public BarChartPanel() {
        setBackground(Theme.WHITE);
        setPreferredSize(new Dimension(760, 260));
        setToolTipText("");
    }

    public void setReferenceLine(boolean show, double val) {
        showReferenceLine = show;
        referenceLineValue = val;
        repaint();
    }

    public void setPercentage(boolean value) {
        isPercentage = value;
        repaint();
    }

    public void setItems(List<BarItem> newItems) {
        items.clear();
        if (newItems != null) items.addAll(newItems);
        int height = Math.max(260, 74 + items.size() * 38);
        setPreferredSize(new Dimension(760, height));
        revalidate();
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();
        int labelW = Math.min(320, Math.max(220, w / 3));
        int plotLeft = labelW + 18;
        int plotRight = w - 70;
        int plotTop = 28;
        int plotBottom = h - 28;
        int plotW = plotRight - plotLeft;
        int plotH = plotBottom - plotTop;
        if (plotW <= 0 || plotH <= 0) {
            g2.dispose();
            return;
        }

        if (items.isEmpty()) {
            g2.setFont(Theme.FONT_REGULAR);
            g2.setColor(Theme.TEXT_SECONDARY);
            String msg = "No hay datos para mostrar en el gráfico.";
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(msg, (w - fm.stringWidth(msg)) / 2, h / 2);
            g2.dispose();
            return;
        }

        double maxVal = showReferenceLine ? Math.max(referenceLineValue, 120.0) : 10.0;
        for (BarItem item : items) if (Double.isFinite(item.value) && item.value > maxVal) maxVal = item.value;
        double step = Math.ceil(maxVal / 4.0 / 10.0) * 10.0;
        if (step <= 0) step = 25.0;
        maxVal = step * 4.0;

        g2.setFont(Theme.FONT_HINT);
        FontMetrics fm = g2.getFontMetrics();
        for (int i = 0; i <= 4; i++) {
            double value = step * i;
            int x = plotLeft + (int) Math.round((value / maxVal) * plotW);
            g2.setColor(new Color(0xE0, 0xE0, 0xE5));
            g2.drawLine(x, plotTop, x, plotBottom);
            String label = isPercentage ? (int) value + " %" : Theme.formatNumber(value, 0);
            g2.setColor(Theme.TEXT_SECONDARY);
            g2.drawString(label, x - fm.stringWidth(label) / 2, h - 8);
        }

        if (showReferenceLine && referenceLineValue <= maxVal) {
            int x = plotLeft + (int) Math.round((referenceLineValue / maxVal) * plotW);
            g2.setColor(Theme.OCHRE);
            g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, new float[]{4f, 4f}, 0f));
            g2.drawLine(x, plotTop, x, plotBottom);
            g2.setStroke(new BasicStroke(1f));
            String ref = "100 % (Meta)";
            g2.drawString(ref, Math.min(x + 4, w - fm.stringWidth(ref) - 2), plotTop - 8);
        }

        int rowH = plotH / items.size();
        int barH = Math.max(8, Math.min(22, rowH - 10));
        for (int i = 0; i < items.size(); i++) {
            BarItem item = items.get(i);
            int centerY = plotTop + i * rowH + rowH / 2;
            String label = item.label == null ? "" : item.label;
            g2.setColor(Theme.TEXT_PRIMARY);
            g2.setFont(Theme.FONT_HINT);
            String visibleLabel = fitLabel(label, fm, labelW - 10);
            g2.drawString(visibleLabel, 4, centerY + fm.getAscent() / 2 - 1);
            g2.setColor(item.favorable ? Theme.BLUE_PRIMARY : Theme.RED_TEXT);
            int barW = (int) Math.round(Math.max(0, item.value) / maxVal * plotW);
            g2.fillRoundRect(plotLeft, centerY - barH / 2, Math.max(0, barW), barH, 4, 4);
            String value = item.displayValue != null ? item.displayValue
                    : (isPercentage ? Math.round(item.value) + " %" : Theme.formatNumber(item.value, 1));
            g2.setColor(Theme.TEXT_PRIMARY);
            int valueX = Math.min(plotLeft + barW + 5, w - fm.stringWidth(value) - 3);
            g2.drawString(value, valueX, centerY + fm.getAscent() / 2 - 1);
        }
        g2.dispose();
    }

    private String fitLabel(String label, FontMetrics fm, int maxWidth) {
        if (fm.stringWidth(label) <= maxWidth) return label;
        String suffix = "…";
        int end = label.length();
        while (end > 0 && fm.stringWidth(label.substring(0, end) + suffix) > maxWidth) end--;
        return label.substring(0, end) + suffix;
    }

    @Override
    public String getToolTipText(java.awt.event.MouseEvent event) {
        int labelW = Math.min(320, Math.max(220, getWidth() / 3));
        int plotTop = 28;
        int plotBottom = getHeight() - 28;
        int rowH = items.isEmpty() ? 0 : (plotBottom - plotTop) / items.size();
        if (rowH <= 0 || event.getX() > labelW) return null;
        int row = (event.getY() - plotTop) / rowH;
        if (row < 0 || row >= items.size()) return null;
        return items.get(row).label;
    }
}
