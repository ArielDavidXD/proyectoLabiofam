package cu.labiofam.client.ui.dialogs;

import cu.labiofam.client.service.ApiClient;
import cu.labiofam.client.controller.CatalogoController;
import cu.labiofam.client.model.CentroFormulario;
import cu.labiofam.client.model.CentroCatalogo;
import cu.labiofam.client.model.Producto;
import cu.labiofam.client.theme.Theme;
import cu.labiofam.client.ui.common.ModalDialog;
import cu.labiofam.client.ui.common.NoConnectionDialog;
import cu.labiofam.client.ui.common.UIHelper;
import cu.labiofam.shared.enums.ProductiveUnitType;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.util.*;
import java.util.List;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

public class CentroDialog extends JDialog {
    private final CatalogoController controller = new CatalogoController();
    private final boolean isEdit;
    private final Long centerId;

    private final JTextField txtName = UIHelper.createTextField();
    private final JComboBox<ProductiveUnitType> cmbUnitType = UIHelper.createComboBox();
    private final JPanel productCheckPanel = new JPanel();
    private final List<JCheckBox> productCheckBoxes = new ArrayList<>();

    private final JLabel lblErrName = createErrorLabel();
    private final JLabel lblErrType = createErrorLabel();
    private final JLabel lblErrProducts = createErrorLabel();
    private boolean saved = false;

    public CentroDialog(Window owner, CentroCatalogo editData) {
        super(owner, editData == null ? "Nuevo centro" : "Modificar centro", Dialog.ModalityType.APPLICATION_MODAL);
        this.isEdit = editData != null;
        this.centerId = isEdit ? editData.id() : null;
        setResizable(false);

        JPanel content = new JPanel(new BorderLayout());
        content.setBackground(Theme.WHITE);

        JPanel top = new JPanel(new BorderLayout());
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Theme.BLUE_PRIMARY);
        header.setBorder(new EmptyBorder(12, 20, 12, 20));
        JLabel title = new JLabel(isEdit ? "Modificar centro" : "Nuevo centro");
        title.setFont(Theme.FONT_SUBTITLE);
        title.setForeground(Theme.WHITE);
        header.add(title, BorderLayout.WEST);

        JPanel stripe = new JPanel();
        stripe.setBackground(Theme.YELLOW_ACCENT);
        stripe.setPreferredSize(new Dimension(580, 4));

        top.add(header, BorderLayout.NORTH);
        top.add(stripe, BorderLayout.SOUTH);
        content.add(top, BorderLayout.NORTH);

        JPanel body = new JPanel();
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setBackground(Theme.WHITE);
        body.setBorder(new EmptyBorder(16, 30, 10, 30));

        for (ProductiveUnitType type : ProductiveUnitType.values()) cmbUnitType.addItem(type);

        addFormField(body, "Nombre del centro", txtName, lblErrName);
        addFormField(body, "Tipo de unidad productiva", cmbUnitType, lblErrType);

        JLabel lblProds = UIHelper.createLabel("Productos que fabrica");
        lblProds.setAlignmentX(Component.LEFT_ALIGNMENT);
        body.add(lblProds);
        body.add(Box.createVerticalStrut(4));

        productCheckPanel.setLayout(new BoxLayout(productCheckPanel, BoxLayout.Y_AXIS));
        productCheckPanel.setBackground(Theme.WHITE);

        loadProducts(editData != null ? editData.productoIds() : null);
        UIHelper.styleYearComboBox(cmbUnitType);

        JScrollPane scrollProds = new JScrollPane(productCheckPanel);
        scrollProds.setPreferredSize(new Dimension(520, 140));
        scrollProds.setMaximumSize(new Dimension(520, 140));
        scrollProds.setBorder(Theme.BORDER_DEFAULT);
        scrollProds.setAlignmentX(Component.LEFT_ALIGNMENT);
        body.add(scrollProds);

        lblErrProducts.setAlignmentX(Component.LEFT_ALIGNMENT);
        body.add(lblErrProducts);

        if (isEdit) {
            txtName.setText(editData.nombre());
            ProductiveUnitType existingType = ProductiveUnitType.fromCode(editData.tipoUnidadProductiva());
            if (existingType != null) cmbUnitType.setSelectedItem(existingType);
        }

        content.add(body, BorderLayout.CENTER);

        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 14));
        btnPanel.setBackground(Theme.WHITE);
        btnPanel.setBorder(new EmptyBorder(0, 20, 10, 20));

        JButton btnCancel = UIHelper.createSecondaryButton("Cancelar");
        JButton btnSave = UIHelper.createPrimaryButton("Guardar");

        btnCancel.addActionListener(e -> dispose());
        btnSave.addActionListener(e -> handleSave());

        btnPanel.add(btnCancel);
        btnPanel.add(btnSave);
        content.add(btnPanel, BorderLayout.SOUTH);

        setContentPane(content);
        setSize(580, 520);
        setLocationRelativeTo(owner);

        getRootPane().setDefaultButton(btnSave);
        getRootPane().registerKeyboardAction(
            e -> btnCancel.doClick(),
            KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
            JComponent.WHEN_IN_FOCUSED_WINDOW
        );
    }

    private void loadProducts(List<?> selectedIds) {
        productCheckPanel.removeAll();
        productCheckBoxes.clear();
        Set<Long> set = new HashSet<>();
        if (selectedIds != null) {
            for (Object o : selectedIds) set.add(((Number) o).longValue());
        }

        try {
            List<Producto> prods = controller.listarProductos();
            if (prods != null) {
                for (Producto p : prods) {
                    boolean act = p.activo();
                    long pid = p.id();
                    if (act || set.contains(pid)) {
                        String label = p.nombre() + " (" + p.unidad() + ")" + (act ? "" : " (inactivo)");
                        JCheckBox cb = new JCheckBox(label);
                        cb.setFont(Theme.FONT_REGULAR);
                        cb.setBackground(Theme.WHITE);
                        cb.setFocusPainted(false);
                        cb.setEnabled(true);
                        cb.setAlignmentX(Component.LEFT_ALIGNMENT);
                        cb.putClientProperty("productId", pid);
                        if (set.contains(pid)) cb.setSelected(true);
                        productCheckBoxes.add(cb);
                        productCheckPanel.add(cb);
                    }
                }
            }
        } catch (Exception ignored) {}

        if (productCheckBoxes.isEmpty()) {
            JLabel lblEmpty = new JLabel("No hay productos registrados.");
            lblEmpty.setFont(Theme.FONT_HINT);
            lblEmpty.setForeground(Theme.TEXT_SECONDARY);
            productCheckPanel.add(lblEmpty);
        }
        productCheckPanel.revalidate();
        productCheckPanel.repaint();
    }

    private void addFormField(JPanel parent, String labelText, JComponent field, JLabel errorLabel) {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBackground(Theme.WHITE);
        p.setMaximumSize(new Dimension(520, 84));
        p.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel l = UIHelper.createLabel(labelText);
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        field.setAlignmentX(Component.LEFT_ALIGNMENT);
        errorLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        field.setMaximumSize(new Dimension(520, 32));
        field.setPreferredSize(new Dimension(520, 32));

        p.add(l);
        p.add(Box.createVerticalStrut(2));
        p.add(field);
        p.add(errorLabel);
        p.add(Box.createVerticalStrut(4));

        parent.add(p);
    }

    private JLabel createErrorLabel() {
        JLabel l = new JLabel();
        l.setFont(Theme.FONT_HINT);
        l.setForeground(Theme.RED_TEXT);
        l.setVisible(false);
        return l;
    }

    private void handleSave() {
        clearErrors();

        ProductiveUnitType unitType = (ProductiveUnitType) cmbUnitType.getSelectedItem();

        List<Long> selectedProductIds = new ArrayList<>();
        for (JCheckBox cb : productCheckBoxes) {
            if (cb.isSelected()) {
                selectedProductIds.add((Long) cb.getClientProperty("productId"));
            }
        }

        CentroFormulario form = new CentroFormulario(txtName.getText(), unitType == null ? null : unitType.code(), selectedProductIds);
        Map<String, String> errors = controller.validarCentro(form);
        UIHelper.setFieldError(txtName, lblErrName, errors.get("nombre"));
        UIHelper.setFieldError(cmbUnitType, lblErrType, errors.get("tipo"));
        showProductsError(errors.get("productos"));
        if (!errors.isEmpty()) return;

        try {
            controller.guardarCentro(centerId, form);
            saved = true;
            ModalDialog.showInfo(this, isEdit ? "Centro modificado correctamente." : "Centro guardado correctamente.");
            dispose();
        } catch (ApiClient.NoConnectionException ex) {
            if (NoConnectionDialog.prompt(this, true)) {
                handleSave();
            }
        } catch (ApiClient.ApiException ex) {
            if (ex.getStatusCode() == 409) {
                UIHelper.setFieldError(txtName, lblErrName, "Ya existe un centro con ese nombre.");
            } else {
                ModalDialog.showError(this, ex.getMessage());
            }
        }
    }

    private void showProductsError(String message) {
        lblErrProducts.setText(message == null ? "" : message);
        lblErrProducts.setVisible(message != null && !message.isBlank());
    }

    private void clearErrors() {
        UIHelper.setFieldError(txtName, lblErrName, null);
        UIHelper.setFieldError(cmbUnitType, lblErrType, null);
        showProductsError(null);
    }

    public boolean isSaved() { return saved; }
}
