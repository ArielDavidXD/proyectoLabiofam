package cu.labiofam.client.ui.dialogs;

import cu.labiofam.client.service.ApiClient;
import cu.labiofam.client.controller.CatalogoController;
import cu.labiofam.client.controller.PlanController;
import cu.labiofam.client.model.MetaProduccionFormulario;
import cu.labiofam.client.model.Producto;
import cu.labiofam.client.model.MetaProduccion;
import cu.labiofam.client.theme.Theme;
import cu.labiofam.client.ui.common.ModalDialog;
import cu.labiofam.client.ui.common.NoConnectionDialog;
import cu.labiofam.client.ui.common.UIHelper;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.time.LocalDate;
import java.util.*;
import java.util.List;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

public class MetaProduccionDialog extends JDialog {
    private final CatalogoController catalogoController = new CatalogoController();
    private final PlanController planController = new PlanController();
    private final boolean isEdit;
    private final Long metaId;

    private final JComboBox<Producto> cmbProduct = UIHelper.createComboBox();
    private final JComboBox<Integer> cmbYear = UIHelper.createComboBox();
    private final JTextField txtUnit = UIHelper.createTextField();
    private final JTextField txtTarget = UIHelper.createTextField();
    private final JComboBox<String> cmbDestination = UIHelper.createComboBox(new String[]{
        "Autoabastecimiento Municipal", "Balance Nacional (INCA)", "Exportación"
    });

    private final JLabel lblErrProduct = createErrorLabel();
    private final JLabel lblErrYear = createErrorLabel();
    private final JLabel lblErrTarget = createErrorLabel();
    private boolean saved = false;

    public MetaProduccionDialog(Window owner, MetaProduccion editData) {
        super(owner, editData == null ? "Nueva meta de producción" : "Modificar meta de producción", Dialog.ModalityType.APPLICATION_MODAL);
        this.isEdit = editData != null;
        this.metaId = isEdit ? editData.id() : null;
        setResizable(false);

        JPanel content = new JPanel(new BorderLayout());
        content.setBackground(Theme.WHITE);

        JPanel top = new JPanel(new BorderLayout());
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Theme.BLUE_PRIMARY);
        header.setBorder(new EmptyBorder(12, 20, 12, 20));
        JLabel title = new JLabel(isEdit ? "Modificar meta de producción" : "Nueva meta de producción");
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

        loadProducts();

        int curYear = LocalDate.now().getYear();
        for (int y = 2021; y <= 2030; y++) cmbYear.addItem(y);
        cmbYear.setSelectedItem(curYear);
        UIHelper.styleYearComboBox(cmbYear);
        UIHelper.styleYearComboBox(cmbProduct);
        UIHelper.styleYearComboBox(cmbDestination);
        cmbProduct.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                setText(value instanceof Producto p ? p.nombre() : "");
                return this;
            }
        });

        txtUnit.setEditable(false);
        txtUnit.setBackground(new Color(0xF0, 0xF0, 0xF2));

        cmbProduct.addActionListener(e -> {
            Producto pi = (Producto) cmbProduct.getSelectedItem();
            if (pi != null) txtUnit.setText(pi.unidad());
            else txtUnit.setText("");
        });
        if (cmbProduct.getItemCount() > 0) cmbProduct.setSelectedIndex(0);

        addFormField(body, "Producto", cmbProduct, lblErrProduct);
        addFormField(body, "Año", cmbYear, lblErrYear);
        addFormField(body, "Unidad", txtUnit, null);
        addFormField(body, "Meta de cantidad", txtTarget, lblErrTarget);
        addFormField(body, "Destino", cmbDestination, null);

        if (isEdit) {
            cmbProduct.setEnabled(false);
            cmbYear.setEnabled(false);

            cmbYear.setSelectedItem(editData.year());

            Long targetId = editData.productId();
            if (targetId != null) {
                for (int i = 0; i < cmbProduct.getItemCount(); i++) {
                    if (cmbProduct.getItemAt(i).id() == targetId) {
                        cmbProduct.setSelectedIndex(i);
                        break;
                    }
                }
            }

            txtTarget.setText(editData.target() != null ? editData.target().toPlainString() : "");

            if (editData.destination() != null) cmbDestination.setSelectedItem(editData.destination());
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
        setSize(580, 480);
        setLocationRelativeTo(owner);

        getRootPane().setDefaultButton(btnSave);
        getRootPane().registerKeyboardAction(
            e -> btnCancel.doClick(),
            KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
            JComponent.WHEN_IN_FOCUSED_WINDOW
        );
    }

    private void loadProducts() {
        cmbProduct.removeAllItems();
        try {
            List<Producto> prods = catalogoController.listarProductos();
            if (prods != null) {
                for (Producto product : prods) {
                    if (product.activo() || isEdit) cmbProduct.addItem(product);
                }
            }
        } catch (Exception ignored) {}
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
        if (errorLabel != null) errorLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        field.setMaximumSize(new Dimension(520, 32));
        field.setPreferredSize(new Dimension(520, 32));

        p.add(l);
        p.add(Box.createVerticalStrut(2));
        p.add(field);
        if (errorLabel != null) p.add(errorLabel);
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
        UIHelper.setFieldError(txtTarget, lblErrTarget, null);
        UIHelper.setFieldError(cmbYear, lblErrYear, null);

        Producto product = (Producto) cmbProduct.getSelectedItem();
        if (product == null) {
            ModalDialog.showWarning(this, "No hay productos registrados. Regístrelos en Catálogos.");
            return;
        }

        int year = (Integer) cmbYear.getSelectedItem();
        String dest = (String) cmbDestination.getSelectedItem();

        MetaProduccionFormulario form = new MetaProduccionFormulario(product.id(), year, txtTarget.getText(), dest);
        Map<String, String> errors = planController.validarMetaProduccion(form);
        UIHelper.setFieldError(txtTarget, lblErrTarget, errors.get("meta"));
        if (!errors.isEmpty()) return;

        try {
            if (!isEdit) {
                if (planController.existeMetaProduccion(year, product.id())) {
                    UIHelper.setFieldError(cmbYear, lblErrYear,
                        "Ya existe una meta para " + product.nombre() + " en el año " + year + ".");
                    return;
                }
                planController.guardarMetaProduccion(null, form);
                saved = true;
                ModalDialog.showInfo(this, "Meta guardada correctamente.");
            } else {
                planController.guardarMetaProduccion(metaId, form);
                saved = true;
                ModalDialog.showInfo(this, "Meta modificada correctamente.");
            }
            dispose();
        } catch (ApiClient.NoConnectionException ex) {
            if (NoConnectionDialog.prompt(this, true)) {
                handleSave();
            }
        } catch (ApiClient.ApiException ex) {
            if (ex.getStatusCode() == 409) {
                UIHelper.setFieldError(cmbYear, lblErrYear,
                    "Ya existe una meta para " + product.nombre() + " en el año " + year + ".");
            } else {
                ModalDialog.showError(this, ex.getMessage());
            }
        }
    }

    public boolean isSaved() { return saved; }
}
