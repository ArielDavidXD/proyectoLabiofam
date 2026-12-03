package cu.labiofam.client.ui.views;

import cu.labiofam.client.service.ApiClient;
import cu.labiofam.client.controller.ReporteController;
import cu.labiofam.client.controller.AutenticacionController;
import cu.labiofam.client.model.FilaComparacion;
import cu.labiofam.client.model.FilaReporte;
import cu.labiofam.client.model.FiltrosReporte;
import cu.labiofam.client.model.OpcionFiltro;
import cu.labiofam.client.model.Reporte;
import cu.labiofam.client.theme.Theme;
import cu.labiofam.client.ui.common.BarChartPanel;
import cu.labiofam.client.ui.common.ModalDialog;
import cu.labiofam.client.ui.common.NoConnectionDialog;
import cu.labiofam.client.ui.common.UIHelper;
import java.awt.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.List;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

public class ReportesView extends JPanel {
    private final ReporteController controller = new ReporteController();
    private final AutenticacionController authController = new AutenticacionController();
    private final JComboBox<String> cmbReportType = UIHelper.createComboBox(new String[]{
        "R-03 Cumplimiento",
        "R-01 Producción",
        "R-02 Agua por centro"
    });
    private final JComboBox<Integer> cmbYear = UIHelper.createComboBox();
    private final JComboBox<String> cmbMonth = UIHelper.createComboBox();
    private final JComboBox<OpcionFiltro> cmbProduct = UIHelper.createComboBox();
    private final JComboBox<OpcionFiltro> cmbCenter = UIHelper.createComboBox();

    private final JButton btnGenerate = UIHelper.createPrimaryButton("Generar");

    // Report display container
    private final JPanel pnlReportArea = new JPanel();
    private final JLabel lblReportHeaderTitle = new JLabel();
    private final JLabel lblReportHeaderCriteria = new JLabel();
    private final JLabel lblReportHeaderMeta = new JLabel();

    private final DefaultTableModel reportTableModel = new DefaultTableModel() {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JTable reportTable = UIHelper.createTable(reportTableModel);
    private final DefaultTableModel waterReportTableModel = new DefaultTableModel() {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JTable waterReportTable = UIHelper.createTable(waterReportTableModel);
    private final BarChartPanel chartPanel = new BarChartPanel();
    private final BarChartPanel waterChartPanel = new BarChartPanel();
    private final JPanel pnlContent = new JPanel();
    private final JPanel pnlMainTableSection = new JPanel(new BorderLayout(0, 6));
    private final JPanel pnlWaterTableSection = new JPanel(new BorderLayout(0, 6));
    private final JPanel pnlMainChartSection = new JPanel(new BorderLayout(0, 6));
    private final JPanel pnlWaterChartSection = new JPanel(new BorderLayout(0, 6));
    private final JLabel lblMainTableTitle = new JLabel();
    private final JLabel lblWaterTableTitle = new JLabel("Cumplimiento de consumo de agua por tipo de unidad productiva");
    private final JLabel lblMainChartTitle = new JLabel("Gráfico de cumplimiento del plan de producción");
    private final JLabel lblWaterChartTitle = new JLabel("Gráfico de cumplimiento del consumo de agua");

    private static final String[] MONTH_NAMES = {
        "Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio",
        "Julio", "Agosto", "Septiembre", "Octubre", "Noviembre", "Diciembre"
    };

    public ReportesView() {
        setLayout(new BorderLayout(0, 16));
        setBackground(Theme.BG_MAIN);
        setBorder(new EmptyBorder(24, 30, 24, 30));

        JPanel top = new JPanel(new BorderLayout(0, 10));
        top.setBackground(Theme.BG_MAIN);
        top.add(UIHelper.createTitle("Reportes estadísticos"), BorderLayout.NORTH);

        // Keep all report criteria and the Generate action on one compact row.
        JPanel filterArea = new JPanel();
        filterArea.setLayout(new BoxLayout(filterArea, BoxLayout.Y_AXIS));
        filterArea.setBackground(Theme.WHITE);
        filterArea.setBorder(new EmptyBorder(8, 10, 8, 10));
        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 4));
        filters.setBackground(Theme.WHITE);

        setupCombos();
        cmbReportType.setPreferredSize(new Dimension(170, 36));
        cmbReportType.setMinimumSize(new Dimension(170, 36));

        filters.add(UIHelper.createLabel("Tipo:"));
        filters.add(cmbReportType);
        filters.add(UIHelper.createLabel("Año:"));
        filters.add(cmbYear);
        filters.add(UIHelper.createLabel("Hasta el mes:"));
        filters.add(cmbMonth);
        filters.add(UIHelper.createLabel("Producto:"));
        filters.add(cmbProduct);
        filters.add(UIHelper.createLabel("Centro:"));
        filters.add(cmbCenter);
        btnGenerate.addActionListener(e -> onGenerate());
        filters.add(btnGenerate);

        filterArea.add(filters);
        top.add(filterArea, BorderLayout.CENTER);
        add(top, BorderLayout.NORTH);

        // Report Area
        pnlReportArea.setLayout(new BorderLayout(0, 12));
        pnlReportArea.setBackground(Theme.WHITE);
        pnlReportArea.setBorder(BorderFactory.createCompoundBorder(
            Theme.BORDER_DEFAULT,
            new EmptyBorder(20, 24, 20, 24)
        ));

        // Report Header
        JPanel pnlHeader = new JPanel();
        pnlHeader.setLayout(new BoxLayout(pnlHeader, BoxLayout.Y_AXIS));
        pnlHeader.setBackground(Theme.WHITE);

        JLabel lblOrg = new JLabel("LABIOFAM · Pinar del Río");
        lblOrg.setFont(Theme.FONT_BOLD);
        lblOrg.setForeground(Theme.BLUE_PRIMARY);

        lblReportHeaderTitle.setFont(Theme.FONT_TITLE);
        lblReportHeaderTitle.setForeground(Theme.BLUE_PRIMARY);

        lblReportHeaderCriteria.setFont(Theme.FONT_REGULAR);
        lblReportHeaderCriteria.setForeground(Theme.TEXT_SECONDARY);

        lblReportHeaderMeta.setFont(Theme.FONT_HINT);
        lblReportHeaderMeta.setForeground(Theme.TEXT_SECONDARY);

        pnlHeader.add(lblOrg);
        pnlHeader.add(Box.createVerticalStrut(4));
        pnlHeader.add(lblReportHeaderTitle);
        pnlHeader.add(Box.createVerticalStrut(4));
        pnlHeader.add(lblReportHeaderCriteria);
        pnlHeader.add(Box.createVerticalStrut(2));
        pnlHeader.add(lblReportHeaderMeta);
        pnlHeader.add(Box.createVerticalStrut(10));

        pnlReportArea.add(pnlHeader, BorderLayout.NORTH);

        // Report content is stacked so R-03 can place production, chart, and water separately.
        pnlContent.setLayout(new BoxLayout(pnlContent, BoxLayout.Y_AXIS));
        pnlContent.setBackground(Theme.WHITE);
        pnlContent.setBorder(new EmptyBorder(0, 0, 12, 0));

        JScrollPane scrollTable = new JScrollPane(reportTable);
        scrollTable.setBorder(Theme.BORDER_DEFAULT);
        scrollTable.getViewport().setBackground(Theme.WHITE);
        scrollTable.setPreferredSize(new Dimension(900, 220));
        scrollTable.setMinimumSize(new Dimension(0, 150));
        scrollTable.setAlignmentX(Component.LEFT_ALIGNMENT);

        JScrollPane scrollWaterTable = new JScrollPane(waterReportTable);
        scrollWaterTable.setBorder(Theme.BORDER_DEFAULT);
        scrollWaterTable.getViewport().setBackground(Theme.WHITE);
        scrollWaterTable.setPreferredSize(new Dimension(900, 200));
        scrollWaterTable.setMinimumSize(new Dimension(0, 150));
        scrollWaterTable.setAlignmentX(Component.LEFT_ALIGNMENT);

        styleReportSectionTitle(lblMainTableTitle);
        styleReportSectionTitle(lblWaterTableTitle);
        styleReportSectionTitle(lblMainChartTitle);
        styleReportSectionTitle(lblWaterChartTitle);
        pnlMainTableSection.setBackground(Theme.WHITE);
        pnlWaterTableSection.setBackground(Theme.WHITE);
        pnlMainChartSection.setBackground(Theme.WHITE);
        pnlWaterChartSection.setBackground(Theme.WHITE);
        pnlMainTableSection.setAlignmentX(Component.LEFT_ALIGNMENT);
        pnlWaterTableSection.setAlignmentX(Component.LEFT_ALIGNMENT);
        pnlMainChartSection.setAlignmentX(Component.LEFT_ALIGNMENT);
        pnlWaterChartSection.setAlignmentX(Component.LEFT_ALIGNMENT);
        pnlMainTableSection.add(lblMainTableTitle, BorderLayout.NORTH);
        pnlMainTableSection.add(scrollTable, BorderLayout.CENTER);
        pnlWaterTableSection.add(lblWaterTableTitle, BorderLayout.NORTH);
        pnlWaterTableSection.add(scrollWaterTable, BorderLayout.CENTER);
        pnlMainTableSection.setPreferredSize(new Dimension(900, 260));
        pnlWaterTableSection.setPreferredSize(new Dimension(900, 240));

        chartPanel.setPreferredSize(new Dimension(900, 300));
        chartPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        waterChartPanel.setPreferredSize(new Dimension(900, 300));
        waterChartPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        pnlMainChartSection.add(lblMainChartTitle, BorderLayout.NORTH);
        pnlMainChartSection.add(chartPanel, BorderLayout.CENTER);
        pnlWaterChartSection.add(lblWaterChartTitle, BorderLayout.NORTH);
        pnlWaterChartSection.add(waterChartPanel, BorderLayout.CENTER);
        pnlMainChartSection.setPreferredSize(new Dimension(900, 330));
        pnlWaterChartSection.setPreferredSize(new Dimension(900, 330));
        pnlContent.add(pnlMainTableSection);
        pnlContent.add(pnlMainChartSection);
        pnlContent.add(pnlWaterTableSection);
        pnlContent.add(pnlWaterChartSection);
        pnlReportArea.add(pnlContent, BorderLayout.CENTER);

        JScrollPane scrollArea = new JScrollPane(pnlReportArea);
        scrollArea.setBorder(null);
        scrollArea.getViewport().setBackground(Theme.BG_MAIN);
        add(scrollArea, BorderLayout.CENTER);

        clearReportArea();
    }

    private void setupCombos() {
        int curYear = LocalDate.now().getYear();
        for (int y = 2021; y <= 2030; y++) cmbYear.addItem(y);
        cmbYear.setSelectedItem(curYear);
        UIHelper.styleYearComboBox(cmbYear);
        UIHelper.styleYearComboBox(cmbReportType);
        UIHelper.styleYearComboBox(cmbMonth);
        UIHelper.styleYearComboBox(cmbProduct);
        UIHelper.styleYearComboBox(cmbCenter);

        updateMonths();
        cmbYear.addActionListener(e -> {
            updateMonths();
            onCriteriaChanged();
        });

        cmbMonth.addActionListener(e -> onCriteriaChanged());

        cmbReportType.addActionListener(e -> {
            updateFilterEnables();
            onCriteriaChanged();
        });

        updateFilterEnables();
    }

    private void updateMonths() {
        cmbMonth.removeAllItems();
        int y = (Integer) cmbYear.getSelectedItem();
        int curY = LocalDate.now().getYear();
        int curM = LocalDate.now().getMonthValue();
        int max = (y < curY) ? 12 : (y == curY ? curM - 1 : 0);
        for (int m = 1; m <= max; m++) cmbMonth.addItem(MONTH_NAMES[m - 1]);
        if (max > 0) cmbMonth.setSelectedIndex(max - 1);
    }

    private void updateFilterEnables() {
        int idx = cmbReportType.getSelectedIndex();
        // R-03: idx 0 -> neither
        // R-01: idx 1 -> product and center
        // R-02: idx 2 -> center only
        cmbProduct.setEnabled(idx == 1);
        cmbCenter.setEnabled(idx == 1 || idx == 2);
    }

    private void onCriteriaChanged() {
    }

    private void clearReportArea() {
        lblReportHeaderTitle.setText("Seleccione los criterios y pulse Generar.");
        lblReportHeaderCriteria.setText("");
        lblReportHeaderMeta.setText("");
        reportTableModel.setRowCount(0);
        reportTableModel.setColumnCount(0);
        waterReportTableModel.setRowCount(0);
        waterReportTableModel.setColumnCount(0);
        chartPanel.setItems(Collections.emptyList());
        waterChartPanel.setItems(Collections.emptyList());
        chartPanel.setVisible(false);
        waterChartPanel.setVisible(false);
        pnlMainChartSection.setVisible(false);
        pnlWaterTableSection.setVisible(false);
        pnlWaterChartSection.setVisible(false);
    }

    public void loadData() {
        loadFilterOptions();
        clearReportArea();
    }

    private void loadFilterOptions() {
        cmbProduct.removeAllItems();
        cmbProduct.addItem(new OpcionFiltro(null, "Todos"));

        cmbCenter.removeAllItems();
        cmbCenter.addItem(new OpcionFiltro(null, "Todos"));

        try {
            FiltrosReporte resp = controller.filtros();
            if (resp != null) {
                for (OpcionFiltro product : resp.productos()) cmbProduct.addItem(product);
                for (OpcionFiltro center : resp.centros()) cmbCenter.addItem(center);
            }
        } catch (ApiClient.NoConnectionException ex) {
            if (NoConnectionDialog.prompt(SwingUtilities.getWindowAncestor(this), true)) {
                loadFilterOptions();
            }
        } catch (ApiClient.ApiException ex) {
            ModalDialog.showError(this, ex.getMessage());
        }
    }

    private void onGenerate() {
        if (cmbMonth.getSelectedItem() == null) return;
        int repIdx = cmbReportType.getSelectedIndex();
        String type = repIdx == 1 ? "R-01" : (repIdx == 2 ? "R-02" : "R-03");

        int year = (Integer) cmbYear.getSelectedItem();
        int month = cmbMonth.getSelectedIndex() + 1;

        OpcionFiltro prodItem = (OpcionFiltro) cmbProduct.getSelectedItem();
        OpcionFiltro centerItem = (OpcionFiltro) cmbCenter.getSelectedItem();

        try {
            Reporte report = controller.generar(type, year, month,
                prodItem == null ? null : prodItem.id(),
                centerItem == null ? null : centerItem.id());
            boolean empty = "R-03".equals(type)
                ? report.produccion().isEmpty() && report.agua().isEmpty()
                : report.filas().isEmpty();
            if (empty) {
                ModalDialog.showWarning(this, "No existen datos aprobados que cumplan los criterios seleccionados. Modifique los criterios.");
                clearReportArea();
                return;
            }

            renderReport(report);
        } catch (ApiClient.NoConnectionException ex) {
            if (NoConnectionDialog.prompt(SwingUtilities.getWindowAncestor(this), true)) {
                onGenerate();
            }
        } catch (ApiClient.ApiException ex) {
            ModalDialog.showError(this, ex.getMessage());
        }
    }

    private void styleReportSectionTitle(JLabel label) {
        label.setFont(Theme.FONT_BOLD);
        label.setForeground(Theme.BLUE_PRIMARY);
        label.setBorder(new EmptyBorder(4, 0, 2, 0));
    }

    private void renderReport(Reporte report) {
        String type = report.tipo();
        int year = report.anio();
        int month = report.mes();
        String mName = MONTH_NAMES[month - 1];
        String titleStr;
        switch (type) {
            case "R-01" -> titleStr = "Reporte R-01: Producción acumulada por producto";
            case "R-02" -> titleStr = "Reporte R-02: Consumo de agua por centro";
            default -> titleStr = "Reporte R-03: Cumplimiento del plan de producción y agua";
        }
        lblReportHeaderTitle.setText(titleStr);
        lblReportHeaderCriteria.setText("Criterios: Año " + year + " hasta " + mName);

        String nowStr = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").format(LocalDateTime.now());
        String fullName = authController.sesionActual().nombreCompleto();
        String userStr = fullName != null ? fullName : "Directivo";
        lblReportHeaderMeta.setText("Generado: " + nowStr + " | Usuario: " + userStr);

        reportTableModel.setRowCount(0);
        reportTableModel.setColumnCount(0);
        waterReportTableModel.setRowCount(0);
        waterReportTableModel.setColumnCount(0);
        pnlWaterTableSection.setVisible(false);
        pnlWaterChartSection.setVisible(false);
        pnlMainChartSection.setVisible(false);

        if ("R-01".equals(type)) {
            lblMainTableTitle.setText("Producción mensual por bioproducto");
            // Columns: Producto, Unidad, Mes 1..Month, Total
            Vector<String> colNames = new Vector<>();
            colNames.add("Producto");
            colNames.add("Unidad");
            for (int m = 1; m <= month; m++) colNames.add(MONTH_NAMES[m - 1].substring(0, 3));
            colNames.add("Total");

            reportTableModel.setColumnIdentifiers(colNames);

            for (FilaReporte r : report.filas()) {
                Vector<Object> rowData = new Vector<>();
                rowData.add(r.element());
                rowData.add(r.unit());
                for (int m = 1; m <= month; m++) {
                    rowData.add(Theme.formatNumber(r.monthlyValues().get(m - 1), 2));
                }
                rowData.add(Theme.formatNumber(r.total(), 2));
                reportTableModel.addRow(rowData);
            }
            for (int c = 2; c < colNames.size(); c++) UIHelper.alignTableColumn(reportTable, c, SwingConstants.RIGHT);
            chartPanel.setVisible(false);

        } else if ("R-02".equals(type)) {
            lblMainTableTitle.setText("Consumo mensual de agua por centro");
            // Columns: Centro, Mes 1..Month, Total (m³)
            Vector<String> colNames = new Vector<>();
            colNames.add("Centro");
            for (int m = 1; m <= month; m++) colNames.add(MONTH_NAMES[m - 1].substring(0, 3));
            colNames.add("Total (m³)");

            reportTableModel.setColumnIdentifiers(colNames);

            List<BarChartPanel.BarItem> chartItems = new ArrayList<>();
            for (FilaReporte r : report.filas()) {
                Vector<Object> rowData = new Vector<>();
                String centerName = r.element();
                rowData.add(centerName);
                for (int m = 1; m <= month; m++) {
                    rowData.add(Theme.formatNumber(r.monthlyValues().get(m - 1), 2));
                }
                Object tot = r.total();
                rowData.add(Theme.formatNumber(tot, 2));
                reportTableModel.addRow(rowData);

                if (tot != null) {
                    try {
                        double v = Double.parseDouble(tot.toString());
                        chartItems.add(new BarChartPanel.BarItem(centerName, v, Theme.formatNumber(v, 1) + " m³", true));
                    } catch (Exception ignored) {}
                }
            }
            for (int c = 1; c < colNames.size(); c++) UIHelper.alignTableColumn(reportTable, c, SwingConstants.RIGHT);

            chartPanel.setPercentage(false);
            chartPanel.setReferenceLine(false, 0);
            chartPanel.setItems(chartItems);
            sizeChartSection(pnlMainChartSection, chartPanel);
            chartPanel.setVisible(true);
            pnlMainChartSection.setVisible(true);

        } else {
            // R-03: separate production and water tables with the compliance chart between them.
            String[] cols = {"Elemento", "Unidad", "Real acumulado", "Meta anual", "Meta acumulada al mes", "Desviación", "Cumplimiento (%)", "Estado"};
            reportTableModel.setColumnIdentifiers(cols);
            waterReportTableModel.setColumnIdentifiers(cols);
            lblMainTableTitle.setText("Cumplimiento del plan de producción por bioproducto");
            pnlWaterTableSection.setVisible(true);

            List<BarChartPanel.BarItem> productionChartItems = new ArrayList<>();
            List<BarChartPanel.BarItem> waterChartItems = new ArrayList<>();
            addComplianceRows(reportTableModel, report.produccion(), productionChartItems);
            addComplianceRows(waterReportTableModel, report.agua(), waterChartItems);
            for (int c = 2; c <= 6; c++) UIHelper.alignTableColumn(reportTable, c, SwingConstants.RIGHT);
            for (int c = 2; c <= 6; c++) UIHelper.alignTableColumn(waterReportTable, c, SwingConstants.RIGHT);

            chartPanel.setPercentage(true);
            chartPanel.setReferenceLine(true, 100.0);
            chartPanel.setItems(productionChartItems);
            sizeChartSection(pnlMainChartSection, chartPanel);
            chartPanel.setVisible(true);
            waterChartPanel.setPercentage(true);
            waterChartPanel.setReferenceLine(true, 100.0);
            waterChartPanel.setItems(waterChartItems);
            sizeChartSection(pnlWaterChartSection, waterChartPanel);
            waterChartPanel.setVisible(true);
            pnlMainChartSection.setVisible(true);
            pnlWaterChartSection.setVisible(true);
        }

        revalidate();
        repaint();
    }

    private void addComplianceRows(DefaultTableModel model, List<FilaComparacion> rows,
                                  List<BarChartPanel.BarItem> chartItems) {
        for (FilaComparacion row : rows) {
            String state = String.valueOf(row.state());
            Object compliance = row.compliance();
            model.addRow(new Object[]{
                row.element(),
                row.unit(),
                Theme.formatNumber(row.actual(), 2),
                Theme.formatNumber(row.annualTarget(), 2),
                Theme.formatNumber(row.periodTarget(), 2),
                Theme.formatNumber(row.deviation(), 2),
                compliance != null ? Theme.formatNumber(compliance, 2) + " %" : "—",
                row.state() != null ? row.state() : "—"
            });

            if (compliance != null) {
                try {
                    double value = Double.parseDouble(compliance.toString());
                    boolean favorable = "CUMPLIDO".equalsIgnoreCase(state) || "DENTRO_DE_LA_META".equalsIgnoreCase(state);
                    chartItems.add(new BarChartPanel.BarItem(String.valueOf(row.element()), value,
                            Theme.formatNumber(value, 1) + " %", favorable));
                } catch (Exception ignored) {}
            }
        }
    }

    private void sizeChartSection(JPanel section, BarChartPanel chart) {
        Dimension chartSize = chart.getPreferredSize();
        section.setPreferredSize(new Dimension(900, Math.max(330, chartSize.height + 50)));
    }

}
