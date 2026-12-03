package cu.labiofam.client.ui.views;

import cu.labiofam.client.service.ApiClient;
import cu.labiofam.client.controller.CatalogoController;
import cu.labiofam.client.controller.PlanController;
import cu.labiofam.client.model.FilaComparacion;
import cu.labiofam.client.model.Producto;
import cu.labiofam.client.theme.Theme;
import cu.labiofam.client.ui.common.BarChartPanel;
import cu.labiofam.client.ui.common.ModalDialog;
import cu.labiofam.client.ui.common.NoConnectionDialog;
import cu.labiofam.client.ui.common.UIHelper;
import cu.labiofam.shared.enums.ProductiveUnitType;
import java.awt.*;
import java.time.LocalDate;
import java.util.*;
import java.util.List;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

public class ComparacionView extends JPanel {
    private final CatalogoController catalogoController = new CatalogoController();
    private final PlanController planController = new PlanController();
    private final JComboBox<String> cmbType = UIHelper.createComboBox(new String[]{"Producción", "Agua"});
    private final JComboBox<Integer> cmbYear = UIHelper.createComboBox();
    private final JComboBox<String> cmbMonth = UIHelper.createComboBox();
    private final JComboBox<ElementItem> cmbElement = UIHelper.createComboBox();
    private final JButton btnCompare = UIHelper.createPrimaryButton("Comparar");
    private final JLabel lblMonthHint = new JLabel();

    private final DefaultTableModel tableModel;
    private final JTable table;
    private final BarChartPanel chartPanel = new BarChartPanel();

    private static final String[] MONTH_NAMES = {
        "Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio",
        "Julio", "Agosto", "Septiembre", "Octubre", "Noviembre", "Diciembre"
    };

    private static class ElementItem {
        final String id;
        final String name;
        ElementItem(String id, String name) { this.id = id; this.name = name; }
        @Override public String toString() { return name; }
    }

    public ComparacionView() {
        setLayout(new BorderLayout(0, 16));
        setBackground(Theme.BG_MAIN);
        setBorder(new EmptyBorder(24, 30, 24, 30));

        JPanel top = new JPanel(new BorderLayout(0, 10));
        top.setBackground(Theme.BG_MAIN);
        top.add(UIHelper.createTitle("Comparación real vs. plan"), BorderLayout.NORTH);

        // Filters bar
        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 6));
        filters.setBackground(Theme.WHITE);
        filters.setBorder(new EmptyBorder(10, 14, 10, 14));

        setupCombos();

        filters.add(UIHelper.createLabel("Tipo:"));
        filters.add(cmbType);
        filters.add(UIHelper.createLabel("Año:"));
        filters.add(cmbYear);
        filters.add(UIHelper.createLabel("Hasta el mes:"));
        filters.add(cmbMonth);
        lblMonthHint.setFont(Theme.FONT_HINT);
        lblMonthHint.setForeground(Theme.TEXT_SECONDARY);
        lblMonthHint.setVisible(false);
        filters.add(lblMonthHint);
        filters.add(UIHelper.createLabel("Elemento:"));
        filters.add(cmbElement);

        btnCompare.addActionListener(e -> onCompare());
        filters.add(btnCompare);

        top.add(filters, BorderLayout.CENTER);
        add(top, BorderLayout.NORTH);

        // Center: Split with Table on top, Chart below
        JPanel center = new JPanel(new GridLayout(2, 1, 0, 14));
        center.setBackground(Theme.BG_MAIN);

        String[] cols = {"Elemento", "Unidad", "Real acumulado", "Meta anual", "Meta acumulada al mes", "Desviación", "Cumplimiento (%)", "Estado"};
        tableModel = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        table = UIHelper.createTable(tableModel);
        for (int c = 2; c <= 6; c++) UIHelper.alignTableColumn(table, c, SwingConstants.RIGHT);

        table.getColumnModel().getColumn(7).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object val, boolean sel, boolean foc, int row, int col) {
                JLabel l = (JLabel) super.getTableCellRendererComponent(t, val, sel, foc, row, col);
                String st = val != null ? val.toString() : "";
                l.setText(st);
                l.setFont(Theme.FONT_BOLD);
                if ("Cumplido".equals(st) || "Dentro de la meta".equals(st)) {
                    l.setForeground(Theme.GREEN_TEXT);
                } else if ("Incumplido".equals(st) || "Excedido".equals(st)) {
                    l.setForeground(Theme.RED_TEXT);
                } else {
                    l.setForeground(Theme.GRAY_INACTIVE);
                }
                return l;
            }
        });

        JScrollPane scrollTable = new JScrollPane(table);
        scrollTable.setBorder(Theme.BORDER_DEFAULT);
        scrollTable.getViewport().setBackground(Theme.WHITE);
        center.add(scrollTable);

        JScrollPane scrollChart = new JScrollPane(chartPanel);
        scrollChart.setBorder(Theme.BORDER_DEFAULT);
        scrollChart.getViewport().setBackground(Theme.WHITE);
        center.add(scrollChart);

        add(center, BorderLayout.CENTER);
    }

    private void setupCombos() {
        int curYear = LocalDate.now().getYear();
        for (int y = 2021; y <= 2030; y++) cmbYear.addItem(y);
        cmbYear.setSelectedItem(curYear);
        UIHelper.styleYearComboBox(cmbYear);
        UIHelper.styleYearComboBox(cmbType);
        UIHelper.styleYearComboBox(cmbMonth);
        UIHelper.styleYearComboBox(cmbElement);

        updateMonths();
        cmbYear.addActionListener(e -> {
            updateMonths();
            onCompare();
        });

        cmbType.addActionListener(e -> updateElements());
        updateElements();
    }

    private void updateMonths() {
        cmbMonth.removeAllItems();
        int y = (Integer) cmbYear.getSelectedItem();
        int curY = LocalDate.now().getYear();
        int curM = LocalDate.now().getMonthValue();
        int max = (y < curY) ? 12 : (y == curY ? curM - 1 : 0);
        for (int m = 1; m <= max; m++) cmbMonth.addItem(MONTH_NAMES[m - 1]);
        if (max > 0) cmbMonth.setSelectedIndex(max - 1);
        boolean available = max > 0;
        cmbMonth.setEnabled(available);
        btnCompare.setEnabled(available);
        lblMonthHint.setText(available ? "" : "No hay meses cerrados disponibles para este año.");
        lblMonthHint.setVisible(!available);
    }

    private void updateElements() {
        cmbElement.removeAllItems();
        cmbElement.addItem(new ElementItem(null, "Todos"));

        String type = (String) cmbType.getSelectedItem();
        if ("Producción".equals(type)) {
            try {
                List<Producto> list = catalogoController.listarProductos();
                if (list != null) {
                    for (Producto item : list) {
                        if (item.activo()) cmbElement.addItem(new ElementItem(String.valueOf(item.id()), item.nombre()));
                    }
                }
            } catch (Exception ignored) {}
        } else {
            for (ProductiveUnitType unitType : ProductiveUnitType.values()) {
                cmbElement.addItem(new ElementItem(unitType.code(), unitType.label()));
            }
        }
    }

    public void loadData() {
        updateElements();
        onCompare();
    }

    private void onCompare() {
        if (cmbMonth.getSelectedItem() == null) {
            tableModel.setRowCount(0);
            chartPanel.setItems(Collections.emptyList());
            return;
        }
        String type = "Producción".equals(cmbType.getSelectedItem()) ? "production" : "water";
        int year = (Integer) cmbYear.getSelectedItem();
        int month = cmbMonth.getSelectedIndex() + 1;

        ElementItem elem = (ElementItem) cmbElement.getSelectedItem();
        try {
            List<FilaComparacion> rows = planController.comparar(type, year, month,
                elem != null ? elem.id : null);
            tableModel.setRowCount(0);
            List<BarChartPanel.BarItem> chartItems = new ArrayList<>();

            if (rows != null) {
                for (FilaComparacion r : rows) {
                    String state = r.state();
                    Object compObj = r.compliance();
                    String compStr = compObj != null ? Theme.formatNumber(compObj, 2) + " %" : "—";

                    tableModel.addRow(new Object[]{
                        r.element(),
                        r.unit(),
                        Theme.formatNumber(r.actual(), 2),
                        Theme.formatNumber(r.annualTarget(), 2),
                        Theme.formatNumber(r.periodTarget(), 2),
                        Theme.formatNumber(r.deviation(), 2),
                        compStr,
                        state != null ? state : "—"
                    });

                    if (compObj != null) {
                        try {
                            double compVal = Double.parseDouble(compObj.toString());
                            boolean favorable = "Cumplido".equals(state) || "Dentro de la meta".equals(state);
                            chartItems.add(new BarChartPanel.BarItem(
                                r.element(),
                                compVal,
                                Theme.formatNumber(compVal, 1) + " %",
                                favorable
                            ));
                        } catch (Exception ignored) {}
                    }
                }
            }

            chartPanel.setReferenceLine(true, 100.0);
            chartPanel.setPercentage(true);
            chartPanel.setItems(chartItems);

        } catch (ApiClient.NoConnectionException ex) {
            if (NoConnectionDialog.prompt(SwingUtilities.getWindowAncestor(this), true)) {
                onCompare();
            }
        } catch (ApiClient.ApiException ex) {
            ModalDialog.showError(this, ex.getMessage());
        }
    }
}
