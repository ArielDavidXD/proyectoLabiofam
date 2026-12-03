package cu.labiofam.client.ui.dialogs;

import cu.labiofam.client.controller.UsuarioController;
import cu.labiofam.client.controller.UsuarioController.ValidationException;
import cu.labiofam.client.model.Centro;
import cu.labiofam.client.model.Usuario;
import cu.labiofam.client.model.UsuarioFormulario;
import cu.labiofam.client.service.ApiClient;
import cu.labiofam.client.theme.Theme;
import cu.labiofam.client.ui.common.ModalDialog;
import cu.labiofam.client.ui.common.NoConnectionDialog;
import cu.labiofam.client.ui.common.UIHelper;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.util.Map;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

public class UsuarioDialog extends JDialog {
    private final boolean isEdit;
    private final Long userId;
    private final UsuarioController controller = new UsuarioController();

    private final JTextField txtName = UIHelper.createTextField();
    private final JTextField txtUsername = UIHelper.createTextField();
    private final JComboBox<String> cmbRole = UIHelper.createComboBox(new String[]{
        "Responsable de centro", "Especialista de producción", "Directivo", "Administrador"
    });
    private final JPasswordField txtPassword = UIHelper.createPasswordField();
    private final JPasswordField txtConfirm = UIHelper.createPasswordField();
    private final JComboBox<Centro> cmbCenter = UIHelper.createComboBox();

    private final JLabel lblErrName = createErrorLabel();
    private final JLabel lblErrUsername = createErrorLabel();
    private final JLabel lblErrRole = createErrorLabel();
    private final JLabel lblErrPassword = createErrorLabel();
    private final JLabel lblErrConfirm = createErrorLabel();
    private final JLabel lblErrCenter = createErrorLabel();

    private boolean saved = false;
    private boolean currentCenterInactive = false;

    public UsuarioDialog(Window owner, Usuario editData) {
        super(owner, editData == null ? "Nuevo usuario" : "Modificar usuario", Dialog.ModalityType.APPLICATION_MODAL);
        this.isEdit = editData != null;
        this.userId = isEdit ? editData.id() : null;
        setResizable(false);

        JPanel content = new JPanel(new BorderLayout());
        content.setBackground(Theme.WHITE);

        // Header azul con franja amarilla
        JPanel top = new JPanel(new BorderLayout());
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Theme.BLUE_PRIMARY);
        header.setBorder(new EmptyBorder(12, 20, 12, 20));
        JLabel title = new JLabel(isEdit ? "Modificar usuario" : "Nuevo usuario");
        title.setFont(Theme.FONT_SUBTITLE);
        title.setForeground(Theme.WHITE);
        header.add(title, BorderLayout.WEST);

        JPanel stripe = new JPanel();
        stripe.setBackground(Theme.YELLOW_ACCENT);
        stripe.setPreferredSize(new Dimension(580, 4));

        top.add(header, BorderLayout.NORTH);
        top.add(stripe, BorderLayout.SOUTH);
        content.add(top, BorderLayout.NORTH);

        // Form body
        JPanel body = new JPanel();
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setBackground(Theme.WHITE);
        body.setBorder(new EmptyBorder(16, 30, 10, 30));

        loadCenters();

        addFormField(body, "Nombre completo", txtName, lblErrName);
        addFormField(body, "Usuario", txtUsername, lblErrUsername);
        addFormField(body, "Rol", cmbRole, lblErrRole);

        if (!isEdit) {
            addFormField(body, "Contraseña", txtPassword, lblErrPassword);
            addFormField(body, "Confirmar contraseña", txtConfirm, lblErrConfirm);
        }

        addFormField(body, "Centro", cmbCenter, lblErrCenter);

        cmbRole.addActionListener(e -> updateCenterState());

        if (isEdit) {
            txtName.setText(editData.nombreCompleto());
            txtUsername.setText(editData.nombreUsuario());
            txtUsername.setEditable(false);
            txtUsername.setBackground(new Color(0xF0, 0xF0, 0xF2));

            selectRole(editData.rol());

            Long cId = editData.centroId();
            if (cId != null) {
                boolean found = false;
                for (int i = 0; i < cmbCenter.getItemCount(); i++) {
                    if (cmbCenter.getItemAt(i).id() == cId) {
                        cmbCenter.setSelectedIndex(i);
                        found = true;
                        break;
                    }
                }
                if (!found) {
                    currentCenterInactive = true;
                    cmbCenter.setSelectedIndex(-1);
                }
            }
        }

        cmbCenter.addActionListener(e -> {
            if (currentCenterInactive && cmbCenter.getSelectedItem() != null) {
                lblErrCenter.setVisible(false);
            }
        });

        updateCenterState();
        content.add(body, BorderLayout.CENTER);

        // Buttons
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
        setSize(580, isEdit ? 420 : 520);
        setLocationRelativeTo(owner);

        getRootPane().setDefaultButton(btnSave);
        getRootPane().registerKeyboardAction(
            e -> btnCancel.doClick(),
            KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
            JComponent.WHEN_IN_FOCUSED_WINDOW
        );
    }

    private void loadCenters() {
        cmbCenter.removeAllItems();
        try {
            for (Centro center : controller.listarCentrosActivos()) cmbCenter.addItem(center);
        } catch (ApiClient.NoConnectionException ex) {
            if (NoConnectionDialog.prompt(this, true)) loadCenters();
        } catch (ApiClient.ApiException ex) {
            ModalDialog.showError(this, ex.getMessage());
        }
    }

    private void updateCenterState() {
        boolean isResp = "Responsable de centro".equals(cmbRole.getSelectedItem());
        cmbCenter.setEnabled(isResp);
        if (!isResp) {
            cmbCenter.setSelectedIndex(-1);
            lblErrCenter.setVisible(false);
        } else if (cmbCenter.getItemCount() == 0) {
            lblErrCenter.setText("No hay centros activos. Pida al especialista que los registre en Catálogos.");
            lblErrCenter.setVisible(true);
        } else if (currentCenterInactive && cmbCenter.getSelectedItem() == null) {
            lblErrCenter.setText("El centro actual está inactivo. Seleccione un centro activo.");
            lblErrCenter.setVisible(true);
        }
    }

    private void selectRole(String roleCode) {
        switch (roleCode) {
            case "RESPONSABLE_CENTRO" -> cmbRole.setSelectedItem("Responsable de centro");
            case "ESPECIALISTA_PRODUCCION" -> cmbRole.setSelectedItem("Especialista de producción");
            case "DIRECTIVO" -> cmbRole.setSelectedItem("Directivo");
            case "ADMINISTRADOR" -> cmbRole.setSelectedItem("Administrador");
        }
    }

    private String getSelectedRoleCode() {
        String sel = (String) cmbRole.getSelectedItem();
        if ("Responsable de centro".equals(sel)) return "RESPONSABLE_CENTRO";
        if ("Especialista de producción".equals(sel)) return "ESPECIALISTA_PRODUCCION";
        if ("Directivo".equals(sel)) return "DIRECTIVO";
        return "ADMINISTRADOR";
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

        String name = txtName.getText().trim();
        String username = txtUsername.getText().trim();
        String roleCode = getSelectedRoleCode();
        String password = isEdit ? null : new String(txtPassword.getPassword());
        String confirm = isEdit ? null : new String(txtConfirm.getPassword());

        Long centerId = null;
        if ("RESPONSABLE_CENTRO".equals(roleCode)) {
            Centro ci = (Centro) cmbCenter.getSelectedItem();
            if (ci != null) centerId = ci.id();
        }

        UsuarioFormulario form = new UsuarioFormulario(name, username, roleCode, centerId, password, confirm);

        try {
            controller.guardar(userId, form);
            saved = true;
            ModalDialog.showInfo(this, isEdit ? "Usuario modificado correctamente." : "Usuario guardado correctamente.");
            dispose();
        } catch (ValidationException ex) {
            showValidationErrors(ex.errors());
        } catch (ApiClient.NoConnectionException ex) {
            if (NoConnectionDialog.prompt(this, true)) {
                handleSave();
            }
        } catch (ApiClient.ApiException ex) {
            if (ex.getStatusCode() == 409) {
                UIHelper.setFieldError(txtUsername, lblErrUsername, "Ya existe un usuario con ese nombre de usuario.");
            } else {
                ModalDialog.showError(this, ex.getMessage());
            }
        }
    }

    private void showValidationErrors(Map<String, String> errors) {
        UIHelper.setFieldError(txtName, lblErrName, errors.get("nombre"));
        UIHelper.setFieldError(txtUsername, lblErrUsername, errors.get("usuario"));
        UIHelper.setFieldError(txtPassword, lblErrPassword, errors.get("contrasena"));
        UIHelper.setFieldError(txtConfirm, lblErrConfirm, errors.get("confirmacion"));
        String centerError = errors.get("centro");
        if (centerError != null && currentCenterInactive && cmbCenter.getSelectedIndex() < 0) {
            centerError = "El centro actual está inactivo. Seleccione un centro activo.";
        }
        UIHelper.setFieldError(cmbCenter, lblErrCenter, centerError);
    }

    private void clearErrors() {
        UIHelper.setFieldError(txtName, lblErrName, null);
        UIHelper.setFieldError(txtUsername, lblErrUsername, null);
        UIHelper.setFieldError(txtPassword, lblErrPassword, null);
        UIHelper.setFieldError(txtConfirm, lblErrConfirm, null);
        UIHelper.setFieldError(cmbCenter, lblErrCenter, null);
    }

    public boolean isSaved() { return saved; }
}
