package cu.labiofam.client.ui.views;

import cu.labiofam.client.service.ApiClient;
import cu.labiofam.client.controller.ParteController;
import cu.labiofam.client.theme.Theme;
import cu.labiofam.client.ui.common.BannerPanel;
import cu.labiofam.client.ui.common.ModalDialog;
import cu.labiofam.client.ui.common.NoConnectionDialog;
import cu.labiofam.client.ui.common.UIHelper;
import cu.labiofam.client.ui.dialogs.ParteMensualDialog;
import java.awt.*;
import java.time.LocalDate;
import java.util.*;
import java.util.List;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

public class MisPartesView extends JPanel {
    private final ParteController controller = new ParteController();
    private final BannerPanel bannerRequests = new BannerPanel();
    private final JComboBox<Integer> cmbYear = UIHelper.createComboBox();
    private final DefaultTableModel tableModel;
    private final JTable table;
    private final List<Map<String, Object>> partsList = new ArrayList<>();

    private static final String[] MONTH_NAMES = {
        "Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio",
        "Julio", "Agosto", "Septiembre", "Octubre", "Noviembre", "Diciembre"
    };

    public MisPartesView() {
        setLayout(new BorderLayout(0, 16));
        setBackground(Theme.BG_MAIN);
        setBorder(new EmptyBorder(24, 30, 24, 30));

        JPanel top = new JPanel();
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        top.setBackground(Theme.BG_MAIN);

        JPanel pnlTitle = new JPanel(new BorderLayout());
        pnlTitle.setBackground(Theme.BG_MAIN);
        pnlTitle.add(UIHelper.createTitle("Mis partes"), BorderLayout.WEST);

        // Filter Año
        JPanel pnlYear = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        pnlYear.setBackground(Theme.BG_MAIN);
        pnlYear.add(UIHelper.createLabel("Año:"));
        int curYear = LocalDate.now().getYear();
        for (int y = 2021; y <= curYear; y++) cmbYear.addItem(y);
        cmbYear.setSelectedItem(curYear);
        UIHelper.styleYearComboBox(cmbYear);
        cmbYear.addActionListener(e -> loadData());
        pnlYear.add(cmbYear);
        pnlTitle.add(pnlYear, BorderLayout.EAST);

        top.add(pnlTitle);
        top.add(Box.createVerticalStrut(10));
        top.add(bannerRequests);
        add(top, BorderLayout.NORTH);

        // Center Table
        String[] columns = {"Mes", "Estado", "Agua consumida (m³)", "Observaciones", "Enviado en"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        table = UIHelper.createTable(tableModel);
        UIHelper.alignTableColumn(table, 2, SwingConstants.RIGHT);

        table.getColumnModel().getColumn(1).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object val, boolean sel, boolean foc, int row, int col) {
                JLabel l = (JLabel) super.getTableCellRendererComponent(t, val, sel, foc, row, col);
                String st = val != null ? val.toString() : "";
                l.setText(st);
                l.setFont(Theme.FONT_BOLD);
                switch (st) {
                    case "APROBADO" -> l.setForeground(Theme.GREEN_TEXT);
                    case "DEVUELTO" -> l.setForeground(Theme.RED_TEXT);
                    case "ENVIADO" -> l.setForeground(Theme.BLUE_PRIMARY);
                    default -> l.setForeground(Theme.GRAY_INACTIVE);
                }
                return l;
            }
        });

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(Theme.BORDER_DEFAULT);
        scroll.getViewport().setBackground(Theme.WHITE);
        add(scroll, BorderLayout.CENTER);

        // Bottom buttons
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        bottom.setBackground(Theme.BG_MAIN);

        JButton btnOpen = UIHelper.createSecondaryButton("Abrir");
        JButton btnNew = UIHelper.createPrimaryButton("Nuevo parte");

        btnOpen.addActionListener(e -> onOpen());
        btnNew.addActionListener(e -> onNew());

        bottom.add(btnOpen);
        bottom.add(btnNew);
        add(bottom, BorderLayout.SOUTH);
    }

    public void loadData() {
        loadPendingRequests();

        int year = (Integer) cmbYear.getSelectedItem();
        try {
            List<Map<String, Object>> list = controller.listar(year);
            partsList.clear();
            tableModel.setRowCount(0);
            if (list != null) {
                partsList.addAll(list);
                for (Map<String, Object> p : list) {
                    int m = ((Number) p.get("month")).intValue();
                    String mName = (m >= 1 && m <= 12) ? MONTH_NAMES[m - 1] : String.valueOf(m);
                    tableModel.addRow(new Object[]{
                        mName,
                        p.get("status"),
                        Theme.formatNumber(p.get("waterM3"), 2),
                        p.get("observations") != null ? p.get("observations") : "—",
                        UIHelper.formatDateTime(p.get("sentAt"))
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

    private void loadPendingRequests() {
        try {
            List<Map<String, Object>> reqs = controller.solicitudesPendientes();
            if (reqs != null && !reqs.isEmpty()) {
                StringBuilder sb = new StringBuilder("Solicitud pendiente: reclamado para ");
                for (int i = 0; i < reqs.size(); i++) {
                    Map<String, Object> r = reqs.get(i);
                    int m = ((Number) r.get("month")).intValue();
                    int y = ((Number) r.get("year")).intValue();
                    if (i > 0) sb.append(", ");
                    sb.append(MONTH_NAMES[m - 1]).append(" de ").append(y);
                }
                bannerRequests.showBanner(BannerPanel.Type.WARNING, sb.toString());
            } else {
                bannerRequests.hideBanner();
            }
        } catch (Exception ignored) {}
    }

    private void onNew() {
        ParteMensualDialog dialog = new ParteMensualDialog(SwingUtilities.getWindowAncestor(this), null);
        dialog.setVisible(true);
        if (dialog.isSavedOrSent()) {
            loadData();
        }
    }

    private void onOpen() {
        int row = table.getSelectedRow();
        if (row < 0) {
            ModalDialog.showWarning(this, "Seleccione un parte de la tabla.");
            return;
        }
        Map<String, Object> item = partsList.get(row);
        long id = ((Number) item.get("id")).longValue();

        try {
            Map<String, Object> fullPart = controller.obtener(id);
            ParteMensualDialog dialog = new ParteMensualDialog(SwingUtilities.getWindowAncestor(this), fullPart);
            dialog.setVisible(true);
            if (dialog.isSavedOrSent()) {
                loadData();
            }
        } catch (ApiClient.NoConnectionException ex) {
            if (NoConnectionDialog.prompt(SwingUtilities.getWindowAncestor(this), true)) {
                onOpen();
            }
        } catch (ApiClient.ApiException ex) {
            ModalDialog.showError(this, ex.getMessage());
        }
    }
}
