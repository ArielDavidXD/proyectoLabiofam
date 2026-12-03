package cu.labiofam.client.ui.dialogs;

import cu.labiofam.client.controller.UsuarioController;
import cu.labiofam.client.service.ApiClient;
import cu.labiofam.client.theme.Theme;
import cu.labiofam.client.ui.common.ModalDialog;
import cu.labiofam.client.ui.common.NoConnectionDialog;
import cu.labiofam.client.ui.common.UIHelper;
import java.awt.*;
import java.awt.event.KeyEvent;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

public class RestablecerClaveDialog extends JDialog {
    private final long userId;
    private final UsuarioController controller = new UsuarioController();
    private final JTextField txtUsername = UIHelper.createTextField();
    private final JPasswordField txtPassword = UIHelper.createPasswordField();
    private final JPasswordField txtConfirm = UIHelper.createPasswordField();

    private final JLabel lblErrPassword = createErrorLabel();
    private final JLabel lblErrConfirm = createErrorLabel();
    private boolean saved = false;

    public RestablecerClaveDialog(Window owner, long userId, String username) {
        super(owner, "Restablecer contraseña", Dialog.ModalityType.APPLICATION_MODAL);
        this.userId = userId;
        setResizable(false);

        JPanel content = new JPanel(new BorderLayout());
        content.setBackground(Theme.WHITE);

        JPanel top = new JPanel(new BorderLayout());
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Theme.BLUE_PRIMARY);
        header.setBorder(new EmptyBorder(12, 20, 12, 20));
        JLabel title = new JLabel("Restablecer contraseña");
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
        body.setBorder(new EmptyBorder(20, 30, 10, 30));

        txtUsername.setText(username);
        txtUsername.setEditable(false);
        txtUsername.setBackground(new Color(0xF0, 0xF0, 0xF2));

        addFormField(body, "Usuario", txtUsername, null);
        addFormField(body, "Nueva contraseña", txtPassword, lblErrPassword);
        addFormField(body, "Confirmar contraseña", txtConfirm, lblErrConfirm);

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
        setSize(580, 390);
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
        clearErrors();

        String pass = new String(txtPassword.getPassword());
        String conf = new String(txtConfirm.getPassword());

        var validationErrors = controller.validarContrasena(pass, conf);
        UIHelper.setFieldError(txtPassword, lblErrPassword, validationErrors.get("contrasena"));
        UIHelper.setFieldError(txtConfirm, lblErrConfirm, validationErrors.get("confirmacion"));
        if (!validationErrors.isEmpty()) return;

        try {
            controller.restablecerContrasena(userId, pass);
            saved = true;
            ModalDialog.showInfo(this, "Contraseña restablecida correctamente.");
            dispose();
        } catch (ApiClient.NoConnectionException ex) {
            if (NoConnectionDialog.prompt(this, true)) {
                handleSave();
            }
        } catch (ApiClient.ApiException ex) {
            ModalDialog.showError(this, ex.getMessage());
        }
    }

    private void clearErrors() {
        UIHelper.setFieldError(txtPassword, lblErrPassword, null);
        UIHelper.setFieldError(txtConfirm, lblErrConfirm, null);
    }

    public boolean isSaved() { return saved; }
}
