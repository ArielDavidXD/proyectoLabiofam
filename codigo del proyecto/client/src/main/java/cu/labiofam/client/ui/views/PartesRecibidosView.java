package cu.labiofam.client.ui.views;

import cu.labiofam.client.service.ApiClient;
import cu.labiofam.client.controller.CatalogoController;
import cu.labiofam.client.controller.RevisionController;
import cu.labiofam.client.model.CentroCatalogo;
import cu.labiofam.client.theme.Theme;
import cu.labiofam.client.ui.common.BannerPanel;
import cu.labiofam.client.ui.common.ModalDialog;
import cu.labiofam.client.ui.common.NoConnectionDialog;
import cu.labiofam.client.ui.common.UIHelper;
import cu.labiofam.client.ui.dialogs.RevisarParteDialog;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.util.*;
import java.util.List;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

public class PartesRecibidosView extends JPanel {
    private final CatalogoController catalogoController = new CatalogoController();
    private final RevisionController revisionController = new RevisionController();
    private final BannerPanel banner = new BannerPanel();
    private final JTabbedPane tabbedPane = new JTabbedPane();

    // Tab 1: Partes
    private final JComboBox<Integer> cmbYear = UIHelper.createComboBox();
    private final JComboBox<String> cmbMonth = UIHelper.createComboBox();
    private final JComboBox<CenterFilterItem> cmbCenter = UIHelper.createComboBox();
    private final JComboBox<String> cmbState = UIHelper.createComboBox(new String[]{"Todos", "Enviado", "Aprobado", "Devuelto"});
    private final DefaultTableModel modelPartes;
    private final JTable tablePartes;
    private final List<Map<String, Object>> partesList = new ArrayList<>();

    // Tab 2: Seguimiento
    private final JComboBox<Integer> cmbFollowYear = UIHelper.createComboBox();
    private final JComboBox<String> cmbFollowMonth = UIHelper.createComboBox();
    private final DefaultTableModel modelFollow;
    private final JTable tableFollow;
    private final List<Map<String, Object>> followList = new ArrayList<>();
    private final JButton btnReclamar = UIHelper.createPrimaryButton("Reclamar parte");

    private static final String[] MONTH_NAMES = {
        "Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio",
        "Julio", "Agosto", "Septiembre", "Octubre", "Noviembre", "Diciembre"
    };

    private static class CenterFilterItem {
        final Long id;
        final String name;
        CenterFilterItem(Long id, String name) { this.id = id; this.name = name; }
        @Override public String toString() { return name; }
    }

    public PartesRecibidosView() {
        setLayout(new BorderLayout(0, 16));
        setBackground(Theme.BG_MAIN);
        setBorder(new EmptyBorder(24, 30, 24, 30));

        JPanel top = new JPanel(new BorderLayout(0, 10));
        top.setBackground(Theme.BG_MAIN);
        top.add(UIHelper.createTitle("Partes recibidos"), BorderLayout.WEST);
        top.add(banner, BorderLayout.SOUTH);
        add(top, BorderLayout.NORTH);

        tabbedPane.setFont(Theme.FONT_BOLD);
        tabbedPane.setBackground(Theme.WHITE);

        // --- TAB 1: PARTES ---
        JPanel pnlTab1 = new JPanel(new BorderLayout(0, 12));
        pnlTab1.setBackground(Theme.BG_MAIN);
        pnlTab1.setBorder(new EmptyBorder(12, 0, 0, 0));

        // Filters bar
        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 4));
        filters.setBackground(Theme.BG_MAIN);

        setupFilters();

        filters.add(UIHelper.createLabel("Año:"));
        filters.add(cmbYear);
        filters.add(UIHelper.createLabel("Mes:"));
        filters.add(cmbMonth);
        filters.add(UIHelper.createLabel("Centro:"));
        filters.add(cmbCenter);
        filters.add(UIHelper.createLabel("Estado:"));
        filters.add(cmbState);
        pnlTab1.add(filters, BorderLayout.NORTH);

        // Table
        String[] colsPartes = {"Centro", "Año", "Mes", "Estado", "Agua (m³)", "Desv.", "Enviado en"};
        modelPartes = new DefaultTableModel(colsPartes, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        tablePartes = UIHelper.createTable(modelPartes);
        UIHelper.alignTableColumn(tablePartes, 4, SwingConstants.RIGHT);
        UIHelper.alignTableColumn(tablePartes, 5, SwingConstants.CENTER);

        tablePartes.getColumnModel().getColumn(3).setCellRenderer(new DefaultTableCellRenderer() {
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

        tablePartes.getColumnModel().getColumn(5).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object val, boolean sel, boolean foc, int row, int col) {
                JLabel l = (JLabel) super.getTableCellRendererComponent(t, val, sel, foc, row, col);
                l.setHorizontalAlignment(SwingConstants.CENTER);
                String s = val != null ? val.toString() : "";
                if ("▲".equals(s)) {
                    l.setForeground(Theme.RED_TEXT);
                    l.setFont(Theme.FONT_BOLD);
                } else {
                    l.setForeground(Theme.TEXT_SECONDARY);
                }
                return l;
            }
        });

        UIHelper.setTableRowDetailsEnabled(tablePartes, false);
        tablePartes.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) onRevisar();
            }
        });

        JScrollPane scrollPartes = new JScrollPane(tablePartes);
        scrollPartes.setBorder(Theme.BORDER_DEFAULT);
        scrollPartes.getViewport().setBackground(Theme.WHITE);
        pnlTab1.add(scrollPartes, BorderLayout.CENTER);

        JPanel btnPanelPartes = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        btnPanelPartes.setBackground(Theme.BG_MAIN);
        JButton btnRevisar = UIHelper.createPrimaryButton("Revisar");
        btnRevisar.addActionListener(e -> onRevisar());
        btnPanelPartes.add(btnRevisar);
        pnlTab1.add(btnPanelPartes, BorderLayout.SOUTH);

        tabbedPane.addTab("Partes", pnlTab1);

        // --- TAB 2: SEGUIMIENTO ---
        JPanel pnlTab2 = new JPanel(new BorderLayout(0, 12));
        pnlTab2.setBackground(Theme.BG_MAIN);
        pnlTab2.setBorder(new EmptyBorder(12, 0, 0, 0));

        JPanel followFilters = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 4));
        followFilters.setBackground(Theme.BG_MAIN);
        followFilters.add(UIHelper.createLabel("Año:"));
        followFilters.add(cmbFollowYear);
        followFilters.add(UIHelper.createLabel("Mes:"));
        followFilters.add(cmbFollowMonth);
        pnlTab2.add(followFilters, BorderLayout.NORTH);

        setupFollowFilters();

        String[] colsFollow = {"Centro", "Estado del parte", "Solicitud pendiente"};
        modelFollow = new DefaultTableModel(colsFollow, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        tableFollow = UIHelper.createTable(modelFollow);

        tableFollow.getColumnModel().getColumn(1).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object val, boolean sel, boolean foc, int row, int col) {
                JLabel l = (JLabel) super.getTableCellRendererComponent(t, val, sel, foc, row, col);
                String st = val != null ? val.toString() : "";
                l.setFont(Theme.FONT_BOLD);
                if ("Sin enviar".equals(st)) {
                    l.setForeground(Theme.OCHRE);
                    l.setBackground(Theme.LIGHT_YELLOW);
                } else if ("Aprobado".equals(st)) {
                    l.setForeground(Theme.GREEN_TEXT);
                    l.setBackground(Theme.WHITE);
                } else if ("Devuelto".equals(st)) {
                    l.setForeground(Theme.RED_TEXT);
                    l.setBackground(Theme.WHITE);
                } else {
                    l.setForeground(Theme.BLUE_PRIMARY);
                    l.setBackground(Theme.WHITE);
                }
                return l;
            }
        });

        tableFollow.getSelectionModel().addListSelectionListener(e -> updateReclamarButtonState());

        JScrollPane scrollFollow = new JScrollPane(tableFollow);
        scrollFollow.setBorder(Theme.BORDER_DEFAULT);
        scrollFollow.getViewport().setBackground(Theme.WHITE);
        pnlTab2.add(scrollFollow, BorderLayout.CENTER);

        JPanel btnPanelFollow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        btnPanelFollow.setBackground(Theme.BG_MAIN);
        btnReclamar.addActionListener(e -> onReclamar());
        btnPanelFollow.add(btnReclamar);
        pnlTab2.add(btnPanelFollow, BorderLayout.SOUTH);

        tabbedPane.addTab("Seguimiento de entregas", pnlTab2);
        tabbedPane.addChangeListener(e -> {
            if (tabbedPane.getSelectedIndex() == 0) loadPartes();
            else loadFollow();
        });

        add(tabbedPane, BorderLayout.CENTER);
    }

    private void setupFilters() {
        int curYear = LocalDate.now().getYear();
        for (int y = 2021; y <= curYear; y++) cmbYear.addItem(y);
        cmbYear.setSelectedItem(curYear);
        UIHelper.styleYearComboBox(cmbYear);

        cmbMonth.addItem("Todos");
        for (String m : MONTH_NAMES) cmbMonth.addItem(m);
        cmbMonth.setSelectedItem("Todos");

        cmbState.setSelectedItem("Enviado");

        java.awt.event.ActionListener refresh = e -> loadPartes();
        cmbYear.addActionListener(refresh);
        cmbMonth.addActionListener(refresh);
        cmbCenter.addActionListener(refresh);
        cmbState.addActionListener(refresh);
        UIHelper.styleYearComboBox(cmbMonth);
        UIHelper.styleYearComboBox(cmbCenter);
        UIHelper.styleYearComboBox(cmbState);
    }

    private void setupFollowFilters() {
        int curYear = LocalDate.now().getYear();
        for (int y = 2021; y <= curYear; y++) cmbFollowYear.addItem(y);
        cmbFollowYear.setSelectedItem(curYear);
        UIHelper.styleYearComboBox(cmbFollowYear);

        updateFollowMonths();
        cmbFollowYear.addActionListener(e -> {
            updateFollowMonths();
            loadFollow();
        });
        cmbFollowMonth.addActionListener(e -> loadFollow());
        UIHelper.styleYearComboBox(cmbFollowMonth);
    }

    private void updateFollowMonths() {
        cmbFollowMonth.removeAllItems();
        int y = (Integer) cmbFollowYear.getSelectedItem();
        int curY = LocalDate.now().getYear();
        int curM = LocalDate.now().getMonthValue();
        int max = (y < curY) ? 12 : (y == curY ? curM - 1 : 0);
        for (int m = 1; m <= max; m++) cmbFollowMonth.addItem(MONTH_NAMES[m - 1]);
        if (max > 0) cmbFollowMonth.setSelectedIndex(max - 1);
    }

    private void loadCenters() {
        cmbCenter.removeAllItems();
        cmbCenter.addItem(new CenterFilterItem(null, "Todos"));
        try {
            List<CentroCatalogo> centers = catalogoController.listarCentros();
            if (centers != null) {
                for (CentroCatalogo center : centers) {
                    if (center.activo()) cmbCenter.addItem(new CenterFilterItem(center.id(), center.nombre()));
                }
            }
        } catch (Exception ignored) {}
    }

    public void loadData() {
        loadCenters();
        if (tabbedPane.getSelectedIndex() == 0) loadPartes();
        else loadFollow();
    }

    private void loadPartes() {
        int year = (Integer) cmbYear.getSelectedItem();
        int mIdx = cmbMonth.getSelectedIndex();
        Integer month = mIdx > 0 ? mIdx : null;

        CenterFilterItem cItem = (CenterFilterItem) cmbCenter.getSelectedItem();
        Long centerId = cItem != null ? cItem.id : null;

        String sSel = (String) cmbState.getSelectedItem();
        String state = sSel != null && !"Todos".equals(sSel) ? sSel.toUpperCase(Locale.ROOT) : "TODOS";

        try {
            List<Map<String, Object>> list = revisionController.listarPartes(year, month, centerId, state);
            partesList.clear();
            modelPartes.setRowCount(0);
            if (list != null) {
                partesList.addAll(list);
                for (Map<String, Object> p : list) {
                    int m = ((Number) p.get("month")).intValue();
                    String mName = (m >= 1 && m <= 12) ? MONTH_NAMES[m - 1] : String.valueOf(m);
                    boolean dev = Boolean.parseBoolean(String.valueOf(p.get("deviation")));
                    modelPartes.addRow(new Object[]{
                        p.get("center"),
                        p.get("year"),
                        mName,
                        p.get("status"),
                        Theme.formatNumber(p.get("waterM3"), 2),
                        dev ? "▲" : "—",
                        UIHelper.formatDateTime(p.get("sentAt"))
                    });
                }
            }
        } catch (ApiClient.NoConnectionException ex) {
            if (NoConnectionDialog.prompt(SwingUtilities.getWindowAncestor(this), true)) {
                loadPartes();
            }
        } catch (ApiClient.ApiException ex) {
            ModalDialog.showError(this, ex.getMessage());
        }
    }

    private void loadFollow() {
        if (cmbFollowMonth.getSelectedItem() == null) return;
        int y = (Integer) cmbFollowYear.getSelectedItem();
        int m = cmbFollowMonth.getSelectedIndex() + 1;

        try {
            List<Map<String, Object>> list = revisionController.seguimiento(y, m);
            followList.clear();
            modelFollow.setRowCount(0);
            if (list != null) {
                followList.addAll(list);
                for (Map<String, Object> row : list) {
                    String st = (String) row.get("status");
                    String displaySt = "SIN_ENVIAR".equals(st) ? "Sin enviar" :
                                       "ENVIADO".equals(st) ? "Enviado" :
                                       "APROBADO".equals(st) ? "Aprobado" : "Devuelto";

                    boolean req = Boolean.parseBoolean(String.valueOf(row.get("requestPending")));
                    String reqStr = req ? "Sí (" + UIHelper.formatDateTime(row.get("requestDate")) + ")" : "—";

                    modelFollow.addRow(new Object[]{
                        row.get("center"),
                        displaySt,
                        reqStr
                    });
                }
            }
            updateReclamarButtonState();
        } catch (ApiClient.NoConnectionException ex) {
            if (NoConnectionDialog.prompt(SwingUtilities.getWindowAncestor(this), true)) {
                loadFollow();
            }
        } catch (ApiClient.ApiException ex) {
            ModalDialog.showError(this, ex.getMessage());
        }
    }

    private void updateReclamarButtonState() {
        int row = tableFollow.getSelectedRow();
        if (row < 0 || row >= followList.size()) {
            btnReclamar.setEnabled(false);
            return;
        }
        Map<String, Object> item = followList.get(row);
        String st = (String) item.get("status");
        boolean req = Boolean.parseBoolean(String.valueOf(item.get("requestPending")));
        btnReclamar.setEnabled("SIN_ENVIAR".equals(st) && !req);
    }

    private void onRevisar() {
        int row = tablePartes.getSelectedRow();
        if (row < 0) {
            ModalDialog.showWarning(this, "Seleccione un parte de la tabla.");
            return;
        }
        Map<String, Object> item = partesList.get(row);
        long id = ((Number) item.get("id")).longValue();

        try {
            Map<String, Object> fullPart = revisionController.obtenerParte(id);
            RevisarParteDialog dialog = new RevisarParteDialog(SwingUtilities.getWindowAncestor(this), fullPart);
            dialog.setVisible(true);
            if (dialog.isChanged()) {
                loadPartes();
            }
        } catch (ApiClient.NoConnectionException ex) {
            if (NoConnectionDialog.prompt(SwingUtilities.getWindowAncestor(this), true)) {
                onRevisar();
            }
        } catch (ApiClient.ApiException ex) {
            ModalDialog.showError(this, ex.getMessage());
        }
    }

    private void onReclamar() {
        int row = tableFollow.getSelectedRow();
        if (row < 0) {
            ModalDialog.showWarning(this, "Seleccione un centro de la tabla.");
            return;
        }
        Map<String, Object> item = followList.get(row);
        long centerId = ((Number) item.get("centerId")).longValue();
        String centerName = (String) item.get("center");
        int y = (Integer) cmbFollowYear.getSelectedItem();
        int m = cmbFollowMonth.getSelectedIndex() + 1;

        try {
            revisionController.reclamar(centerId, y, m);
            loadFollow();
            banner.showBanner(BannerPanel.Type.CONFIRMATION, "Solicitud enviada a " + centerName + ".");
        } catch (ApiClient.NoConnectionException ex) {
            if (NoConnectionDialog.prompt(SwingUtilities.getWindowAncestor(this), true)) {
                onReclamar();
            }
        } catch (ApiClient.ApiException ex) {
            ModalDialog.showError(this, ex.getMessage());
        }
    }
}
