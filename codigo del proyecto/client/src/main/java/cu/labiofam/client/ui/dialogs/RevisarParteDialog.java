package cu.labiofam.client.ui.dialogs;

import cu.labiofam.client.service.ApiClient;
import cu.labiofam.client.controller.RevisionController;
import cu.labiofam.client.theme.Theme;
import cu.labiofam.client.ui.common.ModalDialog;
import cu.labiofam.client.ui.common.NoConnectionDialog;
import cu.labiofam.client.ui.common.UIHelper;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

public class RevisarParteDialog extends JDialog {
    private final RevisionController controller = new RevisionController();
    private final long partId;
    private final String status;
    private final String partDesc;
    private boolean changed = false;

    private static final String[] MONTH_NAMES = {
        "Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio",
        "Julio", "Agosto", "Septiembre", "Octubre", "Noviembre", "Diciembre"
    };

    public RevisarParteDialog(Window owner, Map<String, Object> part) {
        super(owner, "Revisar parte mensual", Dialog.ModalityType.APPLICATION_MODAL);
        this.partId = ((Number) part.get("id")).longValue();
        this.status = (String) part.get("status");
        int month = ((Number) part.get("month")).intValue();
        int year = ((Number) part.get("year")).intValue();
        String mName = (month >= 1 && month <= 12) ? MONTH_NAMES[month - 1] : String.valueOf(month);
        this.partDesc = part.get("center") + " – " + mName + " de " + year;

        setResizable(true);

        JPanel content = new JPanel(new BorderLayout());
        content.setBackground(Theme.BG_MAIN);

        // Header
        JPanel top = new JPanel(new BorderLayout());
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Theme.BLUE_PRIMARY);
        header.setBorder(new EmptyBorder(12, 24, 12, 24));
        JLabel title = new JLabel("Revisar parte – " + partDesc);
        title.setFont(Theme.FONT_SUBTITLE);
        title.setForeground(Theme.WHITE);
        header.add(title, BorderLayout.WEST);

        JPanel stripe = new JPanel();
        stripe.setBackground(Theme.YELLOW_ACCENT);
        stripe.setPreferredSize(new Dimension(860, 4));

        top.add(header, BorderLayout.NORTH);
        top.add(stripe, BorderLayout.SOUTH);
        content.add(top, BorderLayout.NORTH);

        // Center Area
        JPanel main = new JPanel();
        main.setLayout(new BoxLayout(main, BoxLayout.Y_AXIS));
        main.setBackground(Theme.BG_MAIN);
        main.setBorder(new EmptyBorder(16, 24, 16, 24));

        // Info Card
        JPanel cardInfo = new JPanel(new GridLayout(2, 3, 16, 8));
        cardInfo.setBackground(Theme.WHITE);
        cardInfo.setBorder(new EmptyBorder(12, 16, 12, 16));

        cardInfo.add(createHeaderItem("Centro:", (String) part.get("center")));
        cardInfo.add(createHeaderItem("Período:", mName + " de " + year));
        cardInfo.add(createHeaderItem("Estado:", status));

        String sentInfo = (part.get("sentBy") != null ? part.get("sentBy") : "Responsable")
            + "\n" + UIHelper.formatDateTime(part.get("sentAt"));
        cardInfo.add(createHeaderItem("Enviado por:", sentInfo));

        if ("APROBADO".equals(status)) {
            String appInfo = (part.get("approvedBy") != null ? part.get("approvedBy") : "Especialista")
                + "\n" + UIHelper.formatDateTime(part.get("approvedAt"));
            cardInfo.add(createHeaderItem("Aprobado por:", appInfo));
        } else {
            cardInfo.add(createHeaderItem("Revisión:", "Pendiente de revisión"));
        }

        boolean atypicalWater = Boolean.parseBoolean(String.valueOf(part.get("atypicalWater")));
        String waterText = Theme.formatNumber(part.get("waterM3"), 2) + " m³" + (atypicalWater ? "  (Atípico)" : "");
        JLabel lblWaterVal = new JLabel(waterText);
        lblWaterVal.setFont(Theme.FONT_BOLD);
        if (atypicalWater) lblWaterVal.setForeground(Theme.OCHRE);
        else lblWaterVal.setForeground(Theme.TEXT_PRIMARY);

        JPanel pnlWater = new JPanel(new BorderLayout(0, 4));
        pnlWater.setBackground(Theme.WHITE);
        pnlWater.add(UIHelper.createLabel("Agua consumida:"), BorderLayout.NORTH);
        pnlWater.add(lblWaterVal, BorderLayout.CENTER);
        cardInfo.add(pnlWater);

        main.add(cardInfo);
        main.add(Box.createVerticalStrut(14));

        // Products Table
        String[] cols = {"Producto", "Unidad", "Cantidad producida", "Valor (miles de pesos)", "Observación"};
        DefaultTableModel tableModel = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable table = UIHelper.createTable(tableModel);
        UIHelper.alignTableColumn(table, 2, SwingConstants.RIGHT);
        UIHelper.alignTableColumn(table, 3, SwingConstants.RIGHT);

        List<Boolean> atypicalRows = new ArrayList<>();
        List<?> lines = (List<?>) part.get("lines");
        if (lines != null) {
            for (Object o : lines) {
                Map<String, Object> l = (Map<String, Object>) o;
                boolean isAtypical = Boolean.parseBoolean(String.valueOf(l.get("atypical")));
                atypicalRows.add(isAtypical);
                tableModel.addRow(new Object[]{
                    l.get("product"),
                    l.get("unit"),
                    Theme.formatNumber(l.get("quantity"), 2),
                    Theme.formatNumber(l.get("value"), 2),
                    isAtypical ? "Atípico" : "—"
                });
            }
        }

        // Custom renderer for atypical rows
        DefaultTableCellRenderer atypicalRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object val, boolean sel, boolean foc, int row, int col) {
                JLabel l = (JLabel) super.getTableCellRendererComponent(t, val, sel, foc, row, col);
                boolean isAtypical = row < atypicalRows.size() && atypicalRows.get(row);
                if (sel) {
                    l.setBackground(Theme.LIGHT_YELLOW);
                    l.setForeground(Theme.TEXT_PRIMARY);
                } else if (isAtypical) {
                    l.setBackground(Theme.LIGHT_ORANGE);
                    l.setForeground(col == 4 ? Theme.OCHRE : Theme.TEXT_PRIMARY);
                    if (col == 4) l.setFont(Theme.FONT_BOLD);
                } else {
                    l.setBackground(Theme.WHITE);
                    l.setForeground(Theme.TEXT_PRIMARY);
                }
                return l;
            }
        };

        for (int c = 0; c < table.getColumnCount(); c++) {
            table.getColumnModel().getColumn(c).setCellRenderer(atypicalRenderer);
        }

        JScrollPane scrollTable = new JScrollPane(table);
        scrollTable.setPreferredSize(new Dimension(800, 180));
        scrollTable.setBorder(Theme.BORDER_DEFAULT);
        scrollTable.getViewport().setBackground(Theme.WHITE);
        main.add(scrollTable);
        main.add(Box.createVerticalStrut(14));

        // Observations Card
        JPanel cardObs = new JPanel(new BorderLayout(0, 4));
        cardObs.setBackground(Theme.WHITE);
        cardObs.setBorder(new EmptyBorder(12, 16, 12, 16));
        cardObs.add(UIHelper.createLabel("Observaciones del centro:"), BorderLayout.NORTH);

        String obs = (String) part.get("observations");
        JLabel lblObs = new JLabel(obs != null && !obs.isBlank() ? obs : "Sin observaciones");
        lblObs.setFont(Theme.FONT_REGULAR);
        lblObs.setForeground(Theme.TEXT_PRIMARY);
        cardObs.add(lblObs, BorderLayout.CENTER);
        main.add(cardObs);

        content.add(main, BorderLayout.CENTER);

        // Buttons
        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 14));
        btnPanel.setBackground(Theme.BG_MAIN);
        btnPanel.setBorder(new EmptyBorder(0, 24, 12, 24));

        JButton btnVolver = UIHelper.createSecondaryButton("Volver");
        btnVolver.addActionListener(e -> dispose());
        btnPanel.add(btnVolver);

        if ("ENVIADO".equals(status)) {
            JButton btnDevolver = UIHelper.createSecondaryButton("Devolver");
            JButton btnAprobar = UIHelper.createPrimaryButton("Aprobar");

            btnDevolver.addActionListener(e -> onDevolver());
            btnAprobar.addActionListener(e -> onAprobar());

            btnPanel.add(btnDevolver);
            btnPanel.add(btnAprobar);
        } else if ("APROBADO".equals(status)) {
            JButton btnReabrir = UIHelper.createSecondaryButton("Reabrir");
            btnReabrir.addActionListener(e -> onReabrir());
            btnPanel.add(btnReabrir);
        }

        content.add(btnPanel, BorderLayout.SOUTH);

        setContentPane(content);
        setSize(880, 600);
        setLocationRelativeTo(owner);
    }

    private JPanel createHeaderItem(String label, String value) {
        JPanel p = new JPanel(new BorderLayout(0, 2));
        p.setBackground(Theme.WHITE);
        p.add(UIHelper.createLabel(label), BorderLayout.NORTH);
        JLabel val = new JLabel(value == null ? "—" : "<html><div style='width:220px'>" + escapeHtml(value).replace("\n", "<br>") + "</div></html>");
        val.setFont(Theme.FONT_BOLD);
        val.setForeground(Theme.TEXT_PRIMARY);
        p.add(val, BorderLayout.CENTER);
        return p;
    }

    private String escapeHtml(String value) {
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private void onAprobar() {
        if (!ModalDialog.showConfirm(this, "¿Desea aprobar el parte de " + partDesc + "?")) {
            return;
        }
        try {
            Map<String, Object> resp = controller.aprobar(partId);
            changed = true;

            List<Map<String, Object>> notifs = (List<Map<String, Object>>) resp.get("notifications");
            if (notifs != null && !notifs.isEmpty()) {
                AvisoDesviacionDialog aviso = new AvisoDesviacionDialog(this, notifs);
                aviso.setVisible(true);
            }

            ModalDialog.showInfo(this, "Parte aprobado correctamente.");
            dispose();
        } catch (ApiClient.NoConnectionException ex) {
            if (NoConnectionDialog.prompt(this, true)) {
                onAprobar();
            }
        } catch (ApiClient.ApiException ex) {
            ModalDialog.showError(this, ex.getMessage());
        }
    }

    private void onDevolver() {
        DevolverParteDialog dlg = new DevolverParteDialog(this, partId, partDesc, false);
        dlg.setVisible(true);
        if (dlg.isExecuted()) {
            changed = true;
            dispose();
        }
    }

    private void onReabrir() {
        DevolverParteDialog dlg = new DevolverParteDialog(this, partId, partDesc, true);
        dlg.setVisible(true);
        if (dlg.isExecuted()) {
            changed = true;
            dispose();
        }
    }

    public boolean isChanged() { return changed; }
}
