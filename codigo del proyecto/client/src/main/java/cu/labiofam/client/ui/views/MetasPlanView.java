package cu.labiofam.client.ui.views;

import cu.labiofam.client.service.ApiClient;
import cu.labiofam.client.controller.CatalogoController;
import cu.labiofam.client.controller.PlanController;
import cu.labiofam.client.model.MetaAgua;
import cu.labiofam.client.model.MetaProduccion;
import cu.labiofam.client.model.Producto;
import cu.labiofam.client.theme.Theme;
import cu.labiofam.client.ui.common.BannerPanel;
import cu.labiofam.client.ui.common.ModalDialog;
import cu.labiofam.client.ui.common.NoConnectionDialog;
import cu.labiofam.client.ui.common.UIHelper;
import cu.labiofam.client.ui.dialogs.MetaAguaDialog;
import cu.labiofam.client.ui.dialogs.MetaProduccionDialog;
import java.awt.*;
import java.time.LocalDate;
import java.util.*;
import java.util.List;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;

public class MetasPlanView extends JPanel {
    private final PlanController controller = new PlanController();
    private final CatalogoController catalogoController = new CatalogoController();
    private final BannerPanel banner = new BannerPanel();
    private final JTabbedPane tabbedPane = new JTabbedPane();

    // Tab Producción
    private final JComboBox<Integer> cmbProdYear = UIHelper.createComboBox();
    private final DefaultTableModel modelProd;
    private final JTable tableProd;
    private final List<MetaProduccion> prodList = new ArrayList<>();

    // Tab Agua
    private final JComboBox<Integer> cmbWaterYear = UIHelper.createComboBox();
    private final DefaultTableModel modelWater;
    private final JTable tableWater;
    private final List<MetaAgua> waterList = new ArrayList<>();

    public MetasPlanView() {
        setLayout(new BorderLayout(0, 16));
        setBackground(Theme.BG_MAIN);
        setBorder(new EmptyBorder(24, 30, 24, 30));

        JPanel top = new JPanel(new BorderLayout(0, 10));
        top.setBackground(Theme.BG_MAIN);
        top.add(UIHelper.createTitle("Metas del plan"), BorderLayout.WEST);
        top.add(banner, BorderLayout.SOUTH);
        add(top, BorderLayout.NORTH);

        tabbedPane.setFont(Theme.FONT_BOLD);
        tabbedPane.setBackground(Theme.WHITE);

        // Tab 1: Producción
        JPanel pnlProd = new JPanel(new BorderLayout(0, 12));
        pnlProd.setBackground(Theme.BG_MAIN);
        pnlProd.setBorder(new EmptyBorder(12, 0, 0, 0));

        JPanel filterProd = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 4));
        filterProd.setBackground(Theme.BG_MAIN);
        filterProd.add(UIHelper.createLabel("Año:"));
        setupYearCombo(cmbProdYear, e -> loadProduction());
        filterProd.add(cmbProdYear);
        pnlProd.add(filterProd, BorderLayout.NORTH);

        String[] colsProd = {"Producto", "Año", "Unidad", "Meta de cantidad", "Destino", "Meta de valor (miles de pesos)"};
        modelProd = new DefaultTableModel(colsProd, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        tableProd = UIHelper.createTable(modelProd);
        tableProd.getColumnModel().getColumn(5).setMinWidth(225);
        tableProd.getColumnModel().getColumn(5).setPreferredWidth(250);
        UIHelper.alignTableColumn(tableProd, 1, SwingConstants.CENTER);
        UIHelper.alignTableColumn(tableProd, 3, SwingConstants.RIGHT);
        UIHelper.alignTableColumn(tableProd, 5, SwingConstants.RIGHT);

        JScrollPane scrollProd = new JScrollPane(tableProd);
        scrollProd.setBorder(Theme.BORDER_DEFAULT);
        scrollProd.getViewport().setBackground(Theme.WHITE);
        pnlProd.add(scrollProd, BorderLayout.CENTER);

        JPanel btnPanelProd = createButtonPanel(e -> onNewProd(), e -> onEditProd(), e -> onDeleteProd());
        pnlProd.add(btnPanelProd, BorderLayout.SOUTH);

        tabbedPane.addTab("Producción", pnlProd);

        // Tab 2: Agua
        JPanel pnlWater = new JPanel(new BorderLayout(0, 12));
        pnlWater.setBackground(Theme.BG_MAIN);
        pnlWater.setBorder(new EmptyBorder(12, 0, 0, 0));

        JPanel filterWater = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 4));
        filterWater.setBackground(Theme.BG_MAIN);
        filterWater.add(UIHelper.createLabel("Año:"));
        setupYearCombo(cmbWaterYear, e -> loadWater());
        filterWater.add(cmbWaterYear);
        pnlWater.add(filterWater, BorderLayout.NORTH);

        String[] colsWater = {"Tipo de unidad productiva", "Año", "Unidad", "Meta anual (m³)"};
        modelWater = new DefaultTableModel(colsWater, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        tableWater = UIHelper.createTable(modelWater);
        UIHelper.alignTableColumn(tableWater, 1, SwingConstants.CENTER);
        UIHelper.alignTableColumn(tableWater, 3, SwingConstants.RIGHT);

        JScrollPane scrollWater = new JScrollPane(tableWater);
        scrollWater.setBorder(Theme.BORDER_DEFAULT);
        scrollWater.getViewport().setBackground(Theme.WHITE);
        pnlWater.add(scrollWater, BorderLayout.CENTER);

        JPanel btnPanelWater = createButtonPanel(e -> onNewWater(), e -> onEditWater(), e -> onDeleteWater());
        pnlWater.add(btnPanelWater, BorderLayout.SOUTH);

        tabbedPane.addTab("Agua", pnlWater);

        tabbedPane.addChangeListener(e -> {
            if (tabbedPane.getSelectedIndex() == 0) loadProduction();
            else loadWater();
        });

        add(tabbedPane, BorderLayout.CENTER);
    }

    private void setupYearCombo(JComboBox<Integer> cb, java.awt.event.ActionListener l) {
        int cur = LocalDate.now().getYear();
        for (int y = 2021; y <= 2030; y++) cb.addItem(y);
        cb.setSelectedItem(cur);
        UIHelper.styleYearComboBox(cb);
        cb.addActionListener(l);
    }

    private JPanel createButtonPanel(java.awt.event.ActionListener onNew, java.awt.event.ActionListener onEdit, java.awt.event.ActionListener onDelete) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        p.setBackground(Theme.BG_MAIN);

        JButton btnDelete = UIHelper.createSecondaryButton("Eliminar");
        JButton btnEdit = UIHelper.createSecondaryButton("Modificar");
        JButton btnNew = UIHelper.createPrimaryButton("Nueva meta");

        btnDelete.addActionListener(onDelete);
        btnEdit.addActionListener(onEdit);
        btnNew.addActionListener(onNew);

        p.add(btnDelete);
        p.add(btnEdit);
        p.add(btnNew);
        return p;
    }

    public void loadData() {
        if (tabbedPane.getSelectedIndex() == 0) loadProduction();
        else loadWater();
    }

    private void loadProduction() {
        int year = (Integer) cmbProdYear.getSelectedItem();
        try {
            List<MetaProduccion> list = controller.metasProduccion(year);
            prodList.clear();
            modelProd.setRowCount(0);
            if (list != null) {
                prodList.addAll(list);
                for (MetaProduccion m : list) {
                    modelProd.addRow(new Object[]{
                        m.product(),
                        m.year(),
                        m.unit(),
                        Theme.formatNumber(m.target(), 2),
                        m.destination(),
                        Theme.formatNumber(m.value(), 2)
                    });
                }
            }
        } catch (ApiClient.NoConnectionException ex) {
            if (NoConnectionDialog.prompt(SwingUtilities.getWindowAncestor(this), true)) {
                loadProduction();
            }
        } catch (ApiClient.ApiException ex) {
            ModalDialog.showError(this, ex.getMessage());
        }
    }

    private void loadWater() {
        int year = (Integer) cmbWaterYear.getSelectedItem();
        try {
            List<MetaAgua> list = controller.metasAgua(year);
            waterList.clear();
            modelWater.setRowCount(0);
            if (list != null) {
                waterList.addAll(list);
                for (MetaAgua m : list) {
                    modelWater.addRow(new Object[]{
                        m.element(),
                        m.year(),
                        m.unit(),
                        Theme.formatNumber(m.target(), 2)
                    });
                }
            }
        } catch (ApiClient.NoConnectionException ex) {
            if (NoConnectionDialog.prompt(SwingUtilities.getWindowAncestor(this), true)) {
                loadWater();
            }
        } catch (ApiClient.ApiException ex) {
            ModalDialog.showError(this, ex.getMessage());
        }
    }

    private void onNewProd() {
        try {
            List<Producto> products = catalogoController.listarProductos();
            boolean hasActive = products != null && products.stream().anyMatch(Producto::activo);
            if (!hasActive) {
                ModalDialog.showWarning(this, "No hay productos registrados. Regístrelos en Catálogos.");
                return;
            }
        } catch (ApiClient.NoConnectionException ex) {
            if (!NoConnectionDialog.prompt(SwingUtilities.getWindowAncestor(this), true)) return;
            onNewProd();
            return;
        } catch (ApiClient.ApiException ex) {
            ModalDialog.showError(this, ex.getMessage());
            return;
        }
        MetaProduccionDialog dlg = new MetaProduccionDialog(SwingUtilities.getWindowAncestor(this), null);
        dlg.setVisible(true);
        if (dlg.isSaved()) {
            loadProduction();
            banner.showBanner(BannerPanel.Type.CONFIRMATION, "Meta de producción guardada correctamente.");
        }
    }

    private void onEditProd() {
        int row = tableProd.getSelectedRow();
        if (row < 0) {
            ModalDialog.showWarning(this, "Seleccione una meta de la tabla.");
            return;
        }
        MetaProduccionDialog dlg = new MetaProduccionDialog(SwingUtilities.getWindowAncestor(this), prodList.get(row));
        dlg.setVisible(true);
        if (dlg.isSaved()) {
            loadProduction();
            banner.showBanner(BannerPanel.Type.CONFIRMATION, "Meta de producción modificada correctamente.");
        }
    }

    private void onDeleteProd() {
        int row = tableProd.getSelectedRow();
        if (row < 0) {
            ModalDialog.showWarning(this, "Seleccione una meta de la tabla.");
            return;
        }
        MetaProduccion item = prodList.get(row);
        long id = item.id();
        String elem = item.product();
        int yr = item.year();

        if (ModalDialog.showConfirm(this, "¿Desea eliminar la meta de " + elem + " del año " + yr + "?")) {
            try {
                controller.eliminarMetaProduccion(id);
                loadProduction();
                banner.showBanner(BannerPanel.Type.CONFIRMATION, "Meta eliminada correctamente.");
            } catch (ApiClient.NoConnectionException ex) {
                if (NoConnectionDialog.prompt(SwingUtilities.getWindowAncestor(this), true)) {
                    onDeleteProd();
                }
            } catch (ApiClient.ApiException ex) {
                ModalDialog.showError(this, ex.getMessage());
            }
        }
    }

    private void onNewWater() {
        MetaAguaDialog dlg = new MetaAguaDialog(SwingUtilities.getWindowAncestor(this), null);
        dlg.setVisible(true);
        if (dlg.isSaved()) {
            loadWater();
            banner.showBanner(BannerPanel.Type.CONFIRMATION, "Meta de agua guardada correctamente.");
        }
    }

    private void onEditWater() {
        int row = tableWater.getSelectedRow();
        if (row < 0) {
            ModalDialog.showWarning(this, "Seleccione una meta de la tabla.");
            return;
        }
        MetaAguaDialog dlg = new MetaAguaDialog(SwingUtilities.getWindowAncestor(this), waterList.get(row));
        dlg.setVisible(true);
        if (dlg.isSaved()) {
            loadWater();
            banner.showBanner(BannerPanel.Type.CONFIRMATION, "Meta de agua modificada correctamente.");
        }
    }

    private void onDeleteWater() {
        int row = tableWater.getSelectedRow();
        if (row < 0) {
            ModalDialog.showWarning(this, "Seleccione una meta de la tabla.");
            return;
        }
        MetaAgua item = waterList.get(row);
        long id = item.id();
        String elem = item.element();
        int yr = item.year();

        if (ModalDialog.showConfirm(this, "¿Desea eliminar la meta de agua de " + elem + " del año " + yr + "?")) {
            try {
                controller.eliminarMetaAgua(id);
                loadWater();
                banner.showBanner(BannerPanel.Type.CONFIRMATION, "Meta eliminada correctamente.");
            } catch (ApiClient.NoConnectionException ex) {
                if (NoConnectionDialog.prompt(SwingUtilities.getWindowAncestor(this), true)) {
                    onDeleteWater();
                }
            } catch (ApiClient.ApiException ex) {
                ModalDialog.showError(this, ex.getMessage());
            }
        }
    }
}
