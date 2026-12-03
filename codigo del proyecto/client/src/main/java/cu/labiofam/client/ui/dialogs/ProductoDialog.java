package cu.labiofam.client.ui.dialogs;

import cu.labiofam.client.service.ApiClient;
import cu.labiofam.client.controller.CatalogoController;
import cu.labiofam.client.model.ProductoFormulario;
import cu.labiofam.client.model.Producto;
import cu.labiofam.client.theme.Theme;
import cu.labiofam.client.ui.common.ModalDialog;
import cu.labiofam.client.ui.common.NoConnectionDialog;
import cu.labiofam.client.ui.common.UIHelper;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.util.HashMap;
import java.util.Map;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

public class ProductoDialog extends JDialog {
    private final CatalogoController controller = new CatalogoController();
    private final boolean isEdit;
    private final Long productId;
    private final boolean hasParts;

    private final JTextField txtName = UIHelper.createTextField();
    private final JComboBox<String> cmbUnit = UIHelper.createComboBox(new String[]{
        "t", "kg", "L", "millones", "unidades"
    });
    private final JTextField txtPrice = UIHelper.createTextField();
    private final JComboBox<String> cmbOrigin = UIHelper.createComboBox(new String[]{
        "Producción local", "Otra provincia"
    });

    private final JLabel lblErrName = createErrorLabel();
    private final JLabel lblErrUnit = createErrorLabel();
    private final JLabel lblErrPrice = createErrorLabel();
    private final JLabel lblErrOrigin = createErrorLabel();

    private boolean saved = false;

    public ProductoDialog(Window owner, Producto editData) {
        super(owner, editData == null ? "Nuevo producto" : "Modificar producto", Dialog.ModalityType.APPLICATION_MODAL);
        this.isEdit = editData != null;
        this.productId = isEdit ? editData.id() : null;
        this.hasParts = isEdit && editData.tienePartes();
        setResizable(false);

        JPanel content = new JPanel(new BorderLayout());
        content.setBackground(Theme.WHITE);

        JPanel top = new JPanel(new BorderLayout());
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Theme.BLUE_PRIMARY);
        header.setBorder(new EmptyBorder(12, 20, 12, 20));
        JLabel title = new JLabel(isEdit ? "Modificar producto" : "Nuevo producto");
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

        addFormField(body, "Nombre del producto", txtName, lblErrName);
        addFormField(body, "Unidad", cmbUnit, lblErrUnit);
        addFormField(body, "Precio unitario (miles de pesos por unidad)", txtPrice, lblErrPrice);
        addFormField(body, "Origen", cmbOrigin, lblErrOrigin);

        if (isEdit) {
            txtName.setText(editData.nombre());
            cmbUnit.setSelectedItem(editData.unidad());
            if (hasParts) {
                cmbUnit.setEnabled(false);
                lblErrUnit.setText("La unidad no se puede cambiar porque el producto ya tiene partes registrados.");
                lblErrUnit.setForeground(Theme.TEXT_SECONDARY);
                lblErrUnit.setVisible(true);
            }
            txtPrice.setText(editData.precio() != null ? editData.precio().toPlainString() : "");
            cmbOrigin.setSelectedItem(editData.origen());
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
        setSize(580, 440);
        setLocationRelativeTo(owner);

        getRootPane().setDefaultButton(btnSave);
        getRootPane().registerKeyboardAction(
            e -> btnCancel.doClick(),
            KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
            JComponent.WHEN_IN_FOCUSED_WINDOW
        );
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

        String unit = (String) cmbUnit.getSelectedItem();
        String priceStr = txtPrice.getText().trim();
        String origin = (String) cmbOrigin.getSelectedItem();

        ProductoFormulario form = new ProductoFormulario(txtName.getText(), unit, priceStr, origin);
        Map<String, String> errors = controller.validarProducto(form);
        UIHelper.setFieldError(txtName, lblErrName, errors.get("nombre"));
        UIHelper.setFieldError(txtPrice, lblErrPrice, errors.get("precio"));
        if (!errors.isEmpty()) return;

        try {
            controller.guardarProducto(productId, form);
            saved = true;
            ModalDialog.showInfo(this, isEdit ? "Producto modificado correctamente." : "Producto guardado correctamente.");
            dispose();
        } catch (ApiClient.NoConnectionException ex) {
            if (NoConnectionDialog.prompt(this, true)) {
                handleSave();
            }
        } catch (ApiClient.ApiException ex) {
            if (ex.getStatusCode() == 409) {
                UIHelper.setFieldError(txtName, lblErrName, "Ya existe un producto con ese nombre.");
            } else {
                ModalDialog.showError(this, ex.getMessage());
            }
        }
    }

    private void clearErrors() {
        UIHelper.setFieldError(txtName, lblErrName, null);
        if (!hasParts) UIHelper.setFieldError(cmbUnit, lblErrUnit, null);
        UIHelper.setFieldError(txtPrice, lblErrPrice, null);
    }

    public boolean isSaved() { return saved; }
}
