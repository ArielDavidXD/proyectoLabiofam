package cu.labiofam.client.ui.dialogs;

import cu.labiofam.client.service.ApiClient;
import cu.labiofam.client.controller.PlanController;
import cu.labiofam.client.model.MetaAguaFormulario;
import cu.labiofam.client.model.MetaAgua;
import cu.labiofam.client.theme.Theme;
import cu.labiofam.client.ui.common.ModalDialog;
import cu.labiofam.client.ui.common.NoConnectionDialog;
import cu.labiofam.client.ui.common.UIHelper;
import cu.labiofam.shared.enums.ProductiveUnitType;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.time.LocalDate;
import java.util.*;
import java.util.List;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

public class MetaAguaDialog extends JDialog {
    private final PlanController controller = new PlanController();
    private final boolean isEdit;
    private final Long metaId;

    private final JComboBox<ProductiveUnitType> cmbUnitType = UIHelper.createComboBox();
    private final JComboBox<Integer> cmbYear = UIHelper.createComboBox();
    private final JTextField txtTarget = UIHelper.createTextField();
    private final JLabel lblErrYear = createErrorLabel();
    private final JLabel lblErrTarget = createErrorLabel();
    private boolean saved = false;

    public MetaAguaDialog(Window owner, MetaAgua editData) {
        super(owner, editData == null ? "Nueva meta de agua" : "Modificar meta de agua", Dialog.ModalityType.APPLICATION_MODAL);
        this.isEdit = editData != null;
        this.metaId = isEdit ? editData.id() : null;
        setResizable(false);

        JPanel content = new JPanel(new BorderLayout());
        content.setBackground(Theme.WHITE);

        JPanel top = new JPanel(new BorderLayout());
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Theme.BLUE_PRIMARY);
        header.setBorder(new EmptyBorder(12, 20, 12, 20));
        JLabel title = new JLabel(isEdit ? "Modificar meta de agua" : "Nueva meta de agua");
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

        int curYear = LocalDate.now().getYear();
        for (int y = 2021; y <= 2030; y++) cmbYear.addItem(y);
        cmbYear.setSelectedItem(curYear);
        UIHelper.styleYearComboBox(cmbYear);
        UIHelper.styleYearComboBox(cmbUnitType);

        addFormField(body, "Tipo de unidad productiva", cmbUnitType, null);
        addFormField(body, "Año", cmbYear, lblErrYear);
        addFormField(body, "Meta anual (m³)", txtTarget, lblErrTarget);

        if (isEdit) {
            cmbUnitType.setEnabled(false);
            cmbYear.setEnabled(false);

            cmbYear.setSelectedItem(editData.year());

            ProductiveUnitType unitType = ProductiveUnitType.fromCode(editData.tipoUnidadProductiva());
            if (unitType != null) cmbUnitType.setSelectedItem(unitType);

            txtTarget.setText(editData.target() != null ? editData.target().toPlainString() : "");
        }

        JScrollPane scrollBody = new JScrollPane(body);
        scrollBody.setBorder(null);
        scrollBody.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scrollBody.getVerticalScrollBar().setUnitIncrement(16);
        content.add(scrollBody, BorderLayout.CENTER);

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
        setSize(580, 380);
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

        ProductiveUnitType unitType = (ProductiveUnitType) cmbUnitType.getSelectedItem();
        if (unitType == null) return;

        int year = (Integer) cmbYear.getSelectedItem();
        MetaAguaFormulario form = new MetaAguaFormulario(unitType.code(), year, txtTarget.getText());
        Map<String, String> errors = controller.validarMetaAgua(form);
        UIHelper.setFieldError(txtTarget, lblErrTarget, errors.get("meta"));
        if (!errors.isEmpty()) return;

        try {
            if (!isEdit) {
                if (controller.existeMetaAgua(year, unitType.code())) {
                    UIHelper.setFieldError(cmbYear, lblErrYear,
                        "Ya existe una meta de agua para " + unitType + " en el año " + year + ".");
                    return;
                }
                controller.guardarMetaAgua(null, form);
                saved = true;
                ModalDialog.showInfo(this, "Meta de agua guardada correctamente.");
            } else {
                controller.guardarMetaAgua(metaId, form);
                saved = true;
                ModalDialog.showInfo(this, "Meta de agua modificada correctamente.");
            }
            dispose();
        } catch (ApiClient.NoConnectionException ex) {
            if (NoConnectionDialog.prompt(this, true)) {
                handleSave();
            }
        } catch (ApiClient.ApiException ex) {
            if (ex.getStatusCode() == 409) {
                UIHelper.setFieldError(cmbYear, lblErrYear,
                    "Ya existe una meta de agua para " + unitType + " en el año " + year + ".");
            } else {
                ModalDialog.showError(this, ex.getMessage());
            }
        }
    }

    public boolean isSaved() { return saved; }
}
