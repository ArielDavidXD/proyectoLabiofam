package cu.labiofam.client.ui.common;

import cu.labiofam.client.theme.Theme;
import java.awt.*;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.border.Border;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableModel;
import javax.swing.text.AbstractDocument;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;
import javax.swing.text.JTextComponent;

public final class UIHelper {
    private static BufferedImage cachedLogo;

    private UIHelper() {}

    public static JButton createPrimaryButton(String text) {
        JButton btn = new JButton(text) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getBackground());
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 6, 6);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        btn.setFont(Theme.FONT_BUTTON);
        btn.setBackground(Theme.BLUE_PRIMARY);
        btn.setForeground(Theme.WHITE);
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setContentAreaFilled(false);
        btn.setOpaque(false);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btn.setBorder(new EmptyBorder(8, 18, 8, 18));
        return btn;
    }

    public static JButton createSecondaryButton(String text) {
        JButton btn = new JButton(text) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getBackground());
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 6, 6);
                g2.dispose();
                super.paintComponent(g);
                g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(Theme.BLUE_PRIMARY);
                g2.setStroke(new BasicStroke(1f));
                g2.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 6, 6);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        btn.setFont(Theme.FONT_BUTTON);
        btn.setBackground(Theme.WHITE);
        btn.setForeground(Theme.BLUE_PRIMARY);
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setContentAreaFilled(false);
        btn.setOpaque(false);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btn.setBorder(new EmptyBorder(8, 18, 8, 18));
        return btn;
    }

    public static JLabel createTitle(String text) {
        JLabel label = new JLabel(text);
        label.setFont(Theme.FONT_TITLE);
        label.setForeground(Theme.BLUE_PRIMARY);
        return label;
    }

    public static JLabel createSubtitle(String text) {
        JLabel label = new JLabel(text);
        label.setFont(Theme.FONT_SUBTITLE);
        label.setForeground(Theme.BLUE_PRIMARY);
        return label;
    }

    public static JLabel createLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(Theme.FONT_LABEL);
        label.setForeground(Theme.TEXT_PRIMARY);
        return label;
    }

    public static JTextField createTextField() {
        JTextField tf = new JTextField();
        tf.setFont(Theme.FONT_REGULAR);
        tf.setForeground(Theme.TEXT_PRIMARY);
        tf.setBackground(Theme.WHITE);
        tf.setBorder(Theme.BORDER_FIELD_PADDING);
        return tf;
    }

    public static JPasswordField createPasswordField() {
        JPasswordField pf = new JPasswordField();
        pf.setFont(Theme.FONT_REGULAR);
        pf.setForeground(Theme.TEXT_PRIMARY);
        pf.setBackground(Theme.WHITE);
        pf.setBorder(Theme.BORDER_FIELD_PADDING);
        pf.setEchoChar('●');
        return pf;
    }

    public static <T> JComboBox<T> createComboBox(T[] items) {
        JComboBox<T> cb = new OutlinedComboBox<>(items);
        styleYearComboBox(cb);
        return cb;
    }

    public static <T> JComboBox<T> createComboBox() {
        JComboBox<T> cb = new OutlinedComboBox<>();
        styleYearComboBox(cb);
        return cb;
    }

    private static final class OutlinedComboBox<T> extends JComboBox<T> {
        OutlinedComboBox() {}
        OutlinedComboBox(T[] items) { super(items); }

        @Override public void paint(Graphics g) {
            super.paint(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setColor(Theme.GRAY_BORDER);
            g2.setStroke(new BasicStroke(1f));
            g2.drawRect(0, 0, getWidth() - 1, getHeight() - 1);
            g2.dispose();
        }
    }

    public static void styleYearComboBox(JComboBox<?> combo) {
        combo.setFont(Theme.FONT_REGULAR);
        combo.setBackground(Theme.WHITE);
        combo.setForeground(Theme.TEXT_PRIMARY);
        combo.setBorder(BorderFactory.createEmptyBorder(1, 1, 1, 1));
        Dimension preferred = combo.getPreferredSize();
        combo.setPreferredSize(new Dimension(Math.max(108, preferred.width), 36));
        combo.setMinimumSize(new Dimension(108, 36));
    }

    public static String formatDateTime(Object value) {
        if (value == null) return "—";
        try {
            java.time.Instant instant;
            if (value instanceof Number n) instant = java.time.Instant.ofEpochMilli(n.longValue());
            else {
                String raw = value.toString().trim();
                if (raw.matches("\\d{10,}")) instant = java.time.Instant.ofEpochMilli(Long.parseLong(raw));
                else {
                    try { instant = java.time.Instant.parse(raw); }
                    catch (java.time.format.DateTimeParseException ignored) {
                        instant = java.time.LocalDateTime.parse(raw.replace(' ', 'T'))
                            .atZone(java.time.ZoneId.systemDefault()).toInstant();
                    }
                }
            }
            return java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")
                .withZone(java.time.ZoneId.systemDefault()).format(instant);
        } catch (RuntimeException ex) {
            return value.toString();
        }
    }

    public static JTable createTable(TableModel model) {
        JTable table = new JTable(model) {
            @Override public String getToolTipText(MouseEvent event) {
                int row = rowAtPoint(event.getPoint());
                int column = columnAtPoint(event.getPoint());
                if (row < 0 || column < 0) return null;
                Object value = getValueAt(row, column);
                if (value == null) return null;
                Component renderer = prepareRenderer(getCellRenderer(row, column), row, column);
                int cellWidth = getCellRect(row, column, false).width;
                return renderer.getPreferredSize().width > cellWidth - 8
                    ? tableTooltip(value.toString()) : null;
            }
        };
        table.setFont(Theme.FONT_REGULAR);
        table.setForeground(Theme.TEXT_PRIMARY);
        table.setBackground(Theme.WHITE);
        table.setRowHeight(28);
        table.setGridColor(new Color(0xEAEAEA));
        table.setSelectionBackground(Theme.LIGHT_YELLOW);
        table.setSelectionForeground(Theme.TEXT_PRIMARY);
        table.setFillsViewportHeight(true);

        JTableHeader header = table.getTableHeader();
        header.setFont(Theme.FONT_TABLE_HEADER);
        header.setBackground(Theme.LIGHT_BLUE);
        header.setForeground(Theme.BLUE_PRIMARY);
        header.setPreferredSize(new Dimension(header.getWidth(), 32));
        header.setBorder(new MatteBorder(0, 0, 2, 0, Theme.BLUE_PRIMARY));
        header.setReorderingAllowed(false);

        DefaultTableCellRenderer headerRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int r, int c) {
                JLabel l = (JLabel) super.getTableCellRendererComponent(t, v, s, f, r, c);
                l.setFont(Theme.FONT_TABLE_HEADER);
                l.setBackground(Theme.LIGHT_BLUE);
                l.setForeground(Theme.BLUE_PRIMARY);
                l.setBorder(new CompoundBorder(
                    new MatteBorder(0, 0, 2, 0, Theme.BLUE_PRIMARY),
                    new EmptyBorder(4, 8, 4, 8)
                ));
                return l;
            }
        };
        table.getTableHeader().setDefaultRenderer(headerRenderer);
        JTableHeader tooltipHeader = new JTableHeader(table.getColumnModel()) {
            @Override public String getToolTipText(MouseEvent event) {
                int column = columnAtPoint(event.getPoint());
                if (column < 0) return null;
                int modelColumn = table.convertColumnIndexToModel(column);
                String title = table.getModel().getColumnName(modelColumn);
                int width = getColumnModel().getColumn(column).getWidth();
                return getFontMetrics(getFont()).stringWidth(title) > width - 12
                    ? tableTooltip(title) : null;
            }
        };
        tooltipHeader.setFont(Theme.FONT_TABLE_HEADER);
        tooltipHeader.setBackground(Theme.LIGHT_BLUE);
        tooltipHeader.setForeground(Theme.BLUE_PRIMARY);
        tooltipHeader.setPreferredSize(new Dimension(tooltipHeader.getWidth(), 32));
        tooltipHeader.setBorder(new MatteBorder(0, 0, 2, 0, Theme.BLUE_PRIMARY));
        tooltipHeader.setReorderingAllowed(false);
        tooltipHeader.setDefaultRenderer(headerRenderer);
        tooltipHeader.setToolTipText("");
        table.setTableHeader(tooltipHeader);
        table.setToolTipText("");
        table.putClientProperty("labiofam.rowDetailsEnabled", Boolean.TRUE);
        table.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseClicked(MouseEvent event) {
                if (event.getClickCount() != 2 || !javax.swing.SwingUtilities.isLeftMouseButton(event)
                        || Boolean.FALSE.equals(table.getClientProperty("labiofam.rowDetailsEnabled"))) return;
                int row = table.rowAtPoint(event.getPoint());
                int column = table.columnAtPoint(event.getPoint());
                if (row < 0 || column < 0 || table.isCellEditable(row, column)) return;
                showTableRowDetails(table, row);
            }
        });

        return table;
    }

    /** Keeps existing purpose-specific double-click actions when a view already provides one. */
    public static void setTableRowDetailsEnabled(JTable table, boolean enabled) {
        table.putClientProperty("labiofam.rowDetailsEnabled", enabled);
    }

    private static String tableTooltip(String value) {
        return "<html><div style='width:440px'>" + escapeHtml(value).replace("\n", "<br>") + "</div></html>";
    }

    private static void showTableRowDetails(JTable table, int viewRow) {
        int row = table.convertRowIndexToModel(viewRow);
        TableModel model = table.getModel();
        JPanel fields = new JPanel();
        fields.setLayout(new BoxLayout(fields, BoxLayout.Y_AXIS));
        fields.setBackground(Theme.WHITE);
        fields.setBorder(new EmptyBorder(16, 18, 16, 18));

        for (int column = 0; column < model.getColumnCount(); column++) {
            Object rawValue = model.getValueAt(row, column);
            String value = rawValue == null || rawValue.toString().isBlank() ? "—" : rawValue.toString();
            JPanel field = new JPanel(new BorderLayout(0, 4));
            field.setBackground(Theme.WHITE);
            field.setBorder(new MatteBorder(0, 0, 1, 0, Theme.GRAY_BORDER));
            JLabel label = new JLabel(model.getColumnName(column));
            label.setFont(Theme.FONT_HINT);
            label.setForeground(Theme.TEXT_SECONDARY);
            JLabel text = new JLabel(tableTooltip(value));
            text.setFont(Theme.FONT_BOLD);
            text.setForeground(Theme.TEXT_PRIMARY);
            field.add(label, BorderLayout.NORTH);
            field.add(text, BorderLayout.CENTER);
            field.setAlignmentX(Component.LEFT_ALIGNMENT);
            fields.add(field);
            fields.add(Box.createVerticalStrut(8));
        }

        JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(table),
                "Detalle de la fila seleccionada", Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        JPanel content = new JPanel(new BorderLayout(0, 8));
        content.setBackground(Theme.WHITE);
        JScrollPane scroll = new JScrollPane(fields);
        scroll.setBorder(null);
        content.add(scroll, BorderLayout.CENTER);
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 8));
        footer.setBackground(Theme.WHITE);
        JButton close = createPrimaryButton("Cerrar");
        close.addActionListener(e -> dialog.dispose());
        footer.add(close);
        content.add(footer, BorderLayout.SOUTH);
        dialog.setContentPane(content);
        dialog.setSize(640, 500);
        dialog.setLocationRelativeTo(table);
        dialog.getRootPane().setDefaultButton(close);
        dialog.setVisible(true);
    }

    public static void alignTableColumn(JTable table, int colIndex, int alignment) {
        DefaultTableCellRenderer renderer = new DefaultTableCellRenderer();
        renderer.setHorizontalAlignment(alignment);
        table.getColumnModel().getColumn(colIndex).setCellRenderer(renderer);
    }

    public static ImageIcon getLogoIcon(int targetHeight) {
        if (cachedLogo == null) {
            try {
                File f = new File("logo_labiofam.jpg");
                if (f.exists()) {
                    cachedLogo = trimLogoMargins(ImageIO.read(f));
                } else {
                    f = new File("..\\logo_labiofam.jpg");
                    if (f.exists()) cachedLogo = trimLogoMargins(ImageIO.read(f));
                }
            } catch (Exception ignored) {}
        }
        if (cachedLogo == null) return null;
        int origW = cachedLogo.getWidth();
        int origH = cachedLogo.getHeight();
        int targetWidth = (int) Math.round((double) origW * targetHeight / origH);
        Image scaled = cachedLogo.getScaledInstance(targetWidth, targetHeight, Image.SCALE_SMOOTH);
        return new ImageIcon(scaled);
    }

    private static BufferedImage trimLogoMargins(BufferedImage image) {
        if (image == null) return null;

        int minX = image.getWidth();
        int minY = image.getHeight();
        int maxX = -1;
        int maxY = -1;
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                Color pixel = new Color(image.getRGB(x, y));
                if (Math.min(pixel.getRed(), Math.min(pixel.getGreen(), pixel.getBlue())) < 220) {
                    minX = Math.min(minX, x);
                    minY = Math.min(minY, y);
                    maxX = Math.max(maxX, x);
                    maxY = Math.max(maxY, y);
                }
            }
        }
        if (maxX < minX || maxY < minY) return image;

        int margin = 10;
        int x = Math.max(0, minX - margin);
        int y = Math.max(0, minY - margin);
        int right = Math.min(image.getWidth(), maxX + margin + 1);
        int bottom = Math.min(image.getHeight(), maxY + margin + 1);
        return image.getSubimage(x, y, right - x, bottom - y);
    }

    public static void setFieldError(JComponent comp, JLabel errorLabel, String errorMsg) {
        if (errorMsg != null && !errorMsg.isBlank()) {
            comp.setBorder(Theme.BORDER_FIELD_ERROR_PADDING);
            if (errorLabel != null) {
                int width = comp.getWidth();
                if (width <= 0) {
                    Dimension max = comp.getMaximumSize();
                    width = max.width > 0 && max.width < 10000
                        ? max.width : comp.getPreferredSize().width;
                }
                errorLabel.setText(wrapMessage(errorMsg, Math.max(180, width - 12), errorLabel.getFont()));
                errorLabel.setVisible(true);
            }
        } else {
            comp.setBorder(Theme.BORDER_FIELD_PADDING);
            if (errorLabel != null) {
                errorLabel.setText("");
                errorLabel.setVisible(false);
            }
        }
    }

    /** Limita la cantidad de caracteres que se pueden escribir o pegar en un campo. */
    public static void limitLength(JTextComponent component, int maxLength) {
        if (!(component.getDocument() instanceof AbstractDocument document)) return;
        document.setDocumentFilter(new DocumentFilter() {
            @Override
            public void insertString(FilterBypass fb, int offset, String string, AttributeSet attr)
                throws BadLocationException {
                replace(fb, offset, 0, string, attr);
            }

            @Override
            public void replace(FilterBypass fb, int offset, int length, String text, AttributeSet attrs)
                throws BadLocationException {
                String value = text == null ? "" : text;
                int available = maxLength - (fb.getDocument().getLength() - length);
                if (available <= 0) return;
                if (value.length() > available) value = value.substring(0, available);
                super.replace(fb, offset, length, value, attrs);
            }
        });
    }

    public static String wrapMessage(String message, int width, Font font) {
        if (message == null) message = "";
        FontMetrics metrics = new JLabel().getFontMetrics(font);
        int maxWidth = Math.max(180, width);
        StringBuilder html = new StringBuilder("<html>");
        String[] paragraphs = message.split("\\R", -1);
        for (int p = 0; p < paragraphs.length; p++) {
            if (p > 0) html.append("<br>");
            StringBuilder line = new StringBuilder();
            for (String word : paragraphs[p].split("\\s+")) {
                if (word.isEmpty()) continue;
                String candidate = line.isEmpty() ? word : line + " " + word;
                if (!line.isEmpty() && metrics.stringWidth(candidate) > maxWidth) {
                    html.append(escapeHtml(line.toString())).append("<br>");
                    line.setLength(0);
                }
                if (line.isEmpty() && metrics.stringWidth(word) > maxWidth) {
                    for (int i = 0; i < word.length(); i++) {
                        String next = line.toString() + word.charAt(i);
                        if (!line.isEmpty() && metrics.stringWidth(next) > maxWidth) {
                            html.append(escapeHtml(line.toString())).append("<br>");
                            line.setLength(0);
                        }
                        line.append(word.charAt(i));
                    }
                } else {
                    if (!line.isEmpty()) line.append(' ');
                    line.append(word);
                }
            }
            html.append(escapeHtml(line.toString()));
        }
        return html.append("</html>").toString();
    }

    private static String escapeHtml(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
