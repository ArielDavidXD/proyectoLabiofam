package cu.labiofam.client.ui.views;

import cu.labiofam.client.service.ApiClient;
import cu.labiofam.client.controller.CatalogoController;
import cu.labiofam.client.model.CentroCatalogo;
import cu.labiofam.client.model.Producto;
import cu.labiofam.client.theme.Theme;
import cu.labiofam.client.ui.common.BannerPanel;
import cu.labiofam.client.ui.common.ModalDialog;
import cu.labiofam.client.ui.common.NoConnectionDialog;
import cu.labiofam.client.ui.common.UIHelper;
import cu.labiofam.client.ui.dialogs.CentroDialog;
import cu.labiofam.client.ui.dialogs.ProductoDialog;
import java.awt.*;
import java.util.*;
import java.util.List;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

public class CatalogosView extends JPanel {
    private final CatalogoController controller = new CatalogoController();
    private final BannerPanel banner = new BannerPanel();
    private final JTabbedPane tabbedPane = new JTabbedPane();

    // Centros
    private final DefaultTableModel modelCentros;
    private final JTable tableCentros;
    private final List<CentroCatalogo> centrosList = new ArrayList<>();

    // Productos
    private final DefaultTableModel modelProductos;
    private final JTable tableProductos;
    private final List<Producto> productosList = new ArrayList<>();

    public CatalogosView() {
        setLayout(new BorderLayout(0, 16));
        setBackground(Theme.BG_MAIN);
        setBorder(new EmptyBorder(24, 30, 24, 30));

        JPanel top = new JPanel(new BorderLayout(0, 10));
        top.setBackground(Theme.BG_MAIN);
        top.add(UIHelper.createTitle("Catálogos"), BorderLayout.WEST);
        top.add(banner, BorderLayout.SOUTH);
        add(top, BorderLayout.NORTH);

        tabbedPane.setFont(Theme.FONT_BOLD);
        tabbedPane.setBackground(Theme.WHITE);

        // 1. Tab Centros
        String[] colsCentros = {"Nombre", "Tipo de unidad productiva", "Estado"};
        modelCentros = new DefaultTableModel(colsCentros, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        tableCentros = UIHelper.createTable(modelCentros);
        setupStatusRenderer(tableCentros, 2);
        JPanel pnlCentros = createTabPanel(tableCentros, e -> onNewCentro(), e -> onEditCentro(), e -> onToggleCentro());
        tabbedPane.addTab("Centros", pnlCentros);

        // 2. Tab Productos
        String[] colsProductos = {"Nombre", "Unidad", "Precio unitario", "Origen", "Estado"};
        modelProductos = new DefaultTableModel(colsProductos, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        tableProductos = UIHelper.createTable(modelProductos);
        UIHelper.alignTableColumn(tableProductos, 2, SwingConstants.RIGHT);
        setupStatusRenderer(tableProductos, 4);
        JPanel pnlProductos = createTabPanel(tableProductos, e -> onNewProducto(), e -> onEditProducto(), e -> onToggleProducto());
        tabbedPane.addTab("Productos", pnlProductos);

        add(tabbedPane, BorderLayout.CENTER);
    }

    private JPanel createTabPanel(JTable table, java.awt.event.ActionListener onNew, java.awt.event.ActionListener onEdit, java.awt.event.ActionListener onToggle) {
        JPanel p = new JPanel(new BorderLayout(0, 12));
        p.setBackground(Theme.BG_MAIN);
        p.setBorder(new EmptyBorder(12, 0, 0, 0));

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(Theme.BORDER_DEFAULT);
        scroll.getViewport().setBackground(Theme.WHITE);
        p.add(scroll, BorderLayout.CENTER);

        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        btnPanel.setBackground(Theme.BG_MAIN);

        JButton btnToggle = UIHelper.createSecondaryButton("Activar/Desactivar");
        JButton btnEdit = UIHelper.createSecondaryButton("Modificar");
        JButton btnNew = UIHelper.createPrimaryButton("Nuevo");

        btnToggle.addActionListener(onToggle);
        btnEdit.addActionListener(onEdit);
        btnNew.addActionListener(onNew);

        btnPanel.add(btnToggle);
        btnPanel.add(btnEdit);
        btnPanel.add(btnNew);

        p.add(btnPanel, BorderLayout.SOUTH);
        return p;
    }

    private void setupStatusRenderer(JTable table, int colIndex) {
        table.getColumnModel().getColumn(colIndex).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object val, boolean sel, boolean foc, int row, int col) {
                JLabel l = (JLabel) super.getTableCellRendererComponent(t, val, sel, foc, row, col);
                String text = val != null ? val.toString() : "";
                l.setText(text);
                l.setFont(Theme.FONT_BOLD);
                if ("Activo".equals(text)) {
                    l.setForeground(Theme.GREEN_TEXT);
                } else {
                    l.setForeground(Theme.GRAY_INACTIVE);
                }
                return l;
            }
        });
    }

    public void loadData() {
        loadCentros();
        loadProductos();
    }

    private void loadCentros() {
        try {
            List<CentroCatalogo> list = controller.listarCentros();
            centrosList.clear();
            modelCentros.setRowCount(0);
            if (list != null) {
                centrosList.addAll(list);
                for (CentroCatalogo c : list) {
                    modelCentros.addRow(new Object[]{
                        c.nombre(),
                        productiveUnitLabel(c.tipoUnidadProductiva()),
                        c.activo() ? "Activo" : "Inactivo"
                    });
                }
            }
        } catch (Exception ignored) {}
    }

    private void loadProductos() {
        try {
            List<Producto> list = controller.listarProductos();
            productosList.clear();
            modelProductos.setRowCount(0);
            if (list != null) {
                productosList.addAll(list);
                for (Producto p : list) {
                    modelProductos.addRow(new Object[]{
                        p.nombre(),
                        p.unidad(),
                        Theme.formatNumber(p.precio(), 4),
                        p.origen(),
                        p.activo() ? "Activo" : "Inactivo"
                    });
                }
            }
        } catch (Exception ignored) {}
    }

    // Centros handlers
    private void onNewCentro() {
        CentroDialog dialog = new CentroDialog(SwingUtilities.getWindowAncestor(this), null);
        dialog.setVisible(true);
        if (dialog.isSaved()) {
            loadCentros();
            banner.showBanner(BannerPanel.Type.CONFIRMATION, "Centro guardado correctamente.");
        }
    }

    private void onEditCentro() {
        int row = tableCentros.getSelectedRow();
        if (row < 0) {
            ModalDialog.showWarning(this, "Seleccione un elemento de la tabla.");
            return;
        }
        CentroDialog dialog = new CentroDialog(SwingUtilities.getWindowAncestor(this), centrosList.get(row));
        dialog.setVisible(true);
        if (dialog.isSaved()) {
            loadCentros();
            banner.showBanner(BannerPanel.Type.CONFIRMATION, "Centro modificado correctamente.");
        }
    }

    private void onToggleCentro() {
        int row = tableCentros.getSelectedRow();
        if (row < 0) {
            ModalDialog.showWarning(this, "Seleccione un elemento de la tabla.");
            return;
        }
        CentroCatalogo item = centrosList.get(row);
        toggleElement("centros", item.id(), item.activo(), item.nombre(), "el centro");
    }

    // Productos handlers
    private void onNewProducto() {
        ProductoDialog dialog = new ProductoDialog(SwingUtilities.getWindowAncestor(this), null);
        dialog.setVisible(true);
        if (dialog.isSaved()) {
            loadProductos();
            banner.showBanner(BannerPanel.Type.CONFIRMATION, "Producto guardado correctamente.");
        }
    }

    private void onEditProducto() {
        int row = tableProductos.getSelectedRow();
        if (row < 0) {
            ModalDialog.showWarning(this, "Seleccione un elemento de la tabla.");
            return;
        }
        ProductoDialog dialog = new ProductoDialog(SwingUtilities.getWindowAncestor(this), productosList.get(row));
        dialog.setVisible(true);
        if (dialog.isSaved()) {
            loadProductos();
            banner.showBanner(BannerPanel.Type.CONFIRMATION, "Producto modificado correctamente.");
        }
    }

    private void onToggleProducto() {
        int row = tableProductos.getSelectedRow();
        if (row < 0) {
            ModalDialog.showWarning(this, "Seleccione un elemento de la tabla.");
            return;
        }
        Producto item = productosList.get(row);
        toggleElement("productos", item.id(), item.activo(), item.nombre(), "el producto");
    }

    private void toggleElement(String kind, long id, boolean current, String name, String label) {
        boolean target = !current;
        String action = target ? "activar" : "desactivar";

        if (ModalDialog.showConfirm(this, "¿Desea " + action + " " + label + " «" + name + "»?")) {
            try {
                controller.cambiarEstado(kind, id, target);
                loadData();
                String typeName = kind.equals("centros") ? "Centro" : "Producto";
                String msg = target ? typeName + " activado correctamente." : typeName + " desactivado correctamente.";
                banner.showBanner(BannerPanel.Type.CONFIRMATION, msg);
            } catch (ApiClient.NoConnectionException ex) {
                if (NoConnectionDialog.prompt(SwingUtilities.getWindowAncestor(this), true)) {
                    toggleElement(kind, id, current, name, label);
                }
            } catch (ApiClient.ApiException ex) {
                ModalDialog.showError(this, ex.getMessage());
            }
        }
    }

    private String productiveUnitLabel(Object code) {
        cu.labiofam.shared.enums.ProductiveUnitType type = cu.labiofam.shared.enums.ProductiveUnitType.fromCode(String.valueOf(code));
        return type == null ? String.valueOf(code) : type.label();
    }
}
