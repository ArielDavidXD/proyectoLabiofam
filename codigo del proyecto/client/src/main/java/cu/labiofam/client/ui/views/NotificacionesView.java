package cu.labiofam.client.ui.views;

import cu.labiofam.client.service.ApiClient;
import cu.labiofam.client.controller.NotificacionController;
import cu.labiofam.client.model.Notificacion;
import cu.labiofam.client.theme.Theme;
import cu.labiofam.client.ui.common.ModalDialog;
import cu.labiofam.client.ui.common.NoConnectionDialog;
import cu.labiofam.client.ui.common.UIHelper;
import java.awt.*;
import java.util.*;
import java.util.List;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

public class NotificacionesView extends JPanel {
    private final NotificacionController controller = new NotificacionController();
    private final JComboBox<String> cmbState = UIHelper.createComboBox(new String[]{"No leídas", "Todas", "Leídas"});
    private final DefaultTableModel tableModel;
    private final JTable table;
    private final List<Notificacion> notifList = new ArrayList<>();

    // Detail Panel components
    private final JPanel pnlDetail = new JPanel();
    private final JLabel lblDetailType = new JLabel();
    private final JLabel lblDetailElement = new JLabel();
    private final JLabel lblDetailPeriod = new JLabel();
    private final JLabel lblDetailActual = new JLabel();
    private final JLabel lblDetailTarget = new JLabel();
    private final JLabel lblDetailCompliance = new JLabel();
    private final JLabel lblDetailDate = new JLabel();
    private final JLabel lblDetailPlaceholder = new JLabel("Seleccione una notificación de la tabla.");

    private Runnable onNotificationReadListener;

    public NotificacionesView() {
        setLayout(new BorderLayout(0, 16));
        setBackground(Theme.BG_MAIN);
        setBorder(new EmptyBorder(24, 30, 24, 30));

        // Top bar
        JPanel top = new JPanel(new BorderLayout());
        top.setBackground(Theme.BG_MAIN);
        top.add(UIHelper.createTitle("Notificaciones de desviación"), BorderLayout.WEST);

        JPanel pnlFilter = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        pnlFilter.setBackground(Theme.BG_MAIN);
        pnlFilter.add(UIHelper.createLabel("Estado:"));
        pnlFilter.add(cmbState);
        cmbState.addActionListener(e -> loadData());
        top.add(pnlFilter, BorderLayout.EAST);
        add(top, BorderLayout.NORTH);

        // Center split: Table on top/left, Detail on bottom/right
        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT);
        split.setResizeWeight(0.6);
        split.setBorder(null);

        String[] cols = {"Tipo", "Elemento", "Año", "Mes", "Real acumulado", "Meta", "Cumplimiento (%)", "Fecha", "Estado"};
        tableModel = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        table = UIHelper.createTable(tableModel);
        UIHelper.alignTableColumn(table, 2, SwingConstants.CENTER);
        UIHelper.alignTableColumn(table, 3, SwingConstants.CENTER);
        UIHelper.alignTableColumn(table, 4, SwingConstants.RIGHT);
        UIHelper.alignTableColumn(table, 5, SwingConstants.RIGHT);
        UIHelper.alignTableColumn(table, 6, SwingConstants.RIGHT);

        table.getColumnModel().getColumn(8).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object val, boolean sel, boolean foc, int row, int col) {
                JLabel l = (JLabel) super.getTableCellRendererComponent(t, val, sel, foc, row, col);
                String st = val != null ? val.toString() : "";
                l.setText(st);
                l.setFont(Theme.FONT_BOLD);
                if ("No leída".equals(st)) {
                    l.setForeground(Theme.BLUE_PRIMARY);
                } else {
                    l.setForeground(Theme.TEXT_SECONDARY);
                }
                return l;
            }
        });

        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) onSelectionChanged();
        });

        JScrollPane scrollTable = new JScrollPane(table);
        scrollTable.setBorder(Theme.BORDER_DEFAULT);
        scrollTable.getViewport().setBackground(Theme.WHITE);
        split.setTopComponent(scrollTable);

        // Detail Card
        setupDetailPanel();
        split.setBottomComponent(pnlDetail);

        add(split, BorderLayout.CENTER);
        SwingUtilities.invokeLater(() -> split.setDividerLocation(0.60));
    }

    public void setOnNotificationReadListener(Runnable listener) {
        this.onNotificationReadListener = listener;
    }

    private void setupDetailPanel() {
        pnlDetail.setLayout(new BorderLayout());
        pnlDetail.setBackground(Theme.WHITE);
        pnlDetail.setMinimumSize(new Dimension(0, 150));
        pnlDetail.setBorder(BorderFactory.createCompoundBorder(
            Theme.BORDER_DEFAULT,
            new EmptyBorder(16, 20, 16, 20)
        ));

        lblDetailPlaceholder.setFont(Theme.FONT_REGULAR);
        lblDetailPlaceholder.setForeground(Theme.TEXT_SECONDARY);
        lblDetailPlaceholder.setHorizontalAlignment(SwingConstants.CENTER);
        pnlDetail.add(lblDetailPlaceholder, BorderLayout.CENTER);
    }

    public void loadData() {
        String filter = switch (cmbState.getSelectedIndex()) {
            case 1 -> "TODAS";
            case 2 -> "LEIDAS";
            default -> "NO_LEIDAS";
        };

        try {
            List<Notificacion> list = controller.listar(filter);
            notifList.clear();
            tableModel.setRowCount(0);
            clearDetail();

            if (list != null) {
                notifList.addAll(list);
                for (Notificacion n : list) {
                    String displayType = "EXCESO_AGUA".equals(n.type()) ? "Exceso de agua" : "Meta de producción no alcanzada";

                    tableModel.addRow(new Object[]{
                        displayType,
                        n.element(),
                        n.year(),
                        n.month(),
                        Theme.formatNumber(n.actual(), 2),
                        Theme.formatNumber(n.target(), 2),
                        Theme.formatNumber(n.compliance(), 2) + " %",
                        UIHelper.formatDateTime(n.date()),
                        n.read() ? "Leída" : "No leída"
                    });
                }
            }
        } catch (ApiClient.NoConnectionException ex) {
            if (NoConnectionDialog.prompt(SwingUtilities.getWindowAncestor(this), true)) {
                loadData();
            }
        } catch (ApiClient.ApiException ex) {
            ModalDialog.showError(this, ex.getMessage());
        }
    }

    private void onSelectionChanged() {
        int viewRow = table.getSelectedRow();
        int row = viewRow < 0 ? -1 : table.convertRowIndexToModel(viewRow);
        if (row < 0 || row >= notifList.size()) {
            clearDetail();
            return;
        }

        Notificacion item = notifList.get(row);
        long id = item.id();
        boolean wasUnread = !item.read();

        showDetail(item);
        try {
            // Opening marks it as read on the server
            Notificacion full = controller.abrir(id);
            if (full != null) {
                showDetail(full);
                if (wasUnread) {
                    notifList.set(row, full);
                    tableModel.setValueAt("Leída", row, 8);
                    if (onNotificationReadListener != null) {
                        onNotificationReadListener.run();
                    }
                }
            }
        } catch (Exception ignored) {
            showDetail(item);
        }
    }

    private void showDetail(Notificacion d) {
        pnlDetail.removeAll();

        JPanel form = new JPanel(new GridLayout(2, 4, 16, 8));
        form.setBackground(Theme.WHITE);

        String displayType = "EXCESO_AGUA".equals(d.type()) ? "Exceso de consumo de agua" : "Meta de producción no alcanzada";

        form.add(createDetailItem("Tipo:", displayType));
        form.add(createDetailItem("Elemento:", valueOrDash(d.element())));
        form.add(createDetailItem("Período:", d.month() + "/" + d.year()));
        form.add(createDetailItem("Fecha detección:", UIHelper.formatDateTime(d.date())));

        form.add(createDetailItem("Real acumulado:", Theme.formatNumber(d.actual(), 2)));
        form.add(createDetailItem("Meta asignada:", Theme.formatNumber(d.target(), 2)));
        form.add(createDetailItem("Cumplimiento:", Theme.formatNumber(d.compliance(), 2) + " %"));
        form.add(createDetailItem("Estado:", d.read() ? "Leída" : "No leída"));

        pnlDetail.add(form, BorderLayout.CENTER);
        pnlDetail.revalidate();
        pnlDetail.repaint();
    }

    private JPanel createDetailItem(String label, String value) {
        JPanel p = new JPanel(new BorderLayout(0, 2));
        p.setBackground(Theme.WHITE);
        p.add(UIHelper.createLabel(label), BorderLayout.NORTH);
        JLabel l = new JLabel(value != null ? value : "—");
        l.setFont(Theme.FONT_BOLD);
        l.setForeground(Theme.TEXT_PRIMARY);
        p.add(l, BorderLayout.CENTER);
        return p;
    }

    private String valueOrDash(Object value) {
        return value == null || value.toString().isBlank() ? "—" : value.toString();
    }

    private void clearDetail() {
        pnlDetail.removeAll();
        pnlDetail.add(lblDetailPlaceholder, BorderLayout.CENTER);
        pnlDetail.revalidate();
        pnlDetail.repaint();
    }
}
