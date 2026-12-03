package cu.labiofam.client.ui.dialogs;

import cu.labiofam.client.service.ApiClient;
import cu.labiofam.client.controller.AutenticacionController;
import cu.labiofam.client.controller.AutenticacionController.ValidationException;
import cu.labiofam.client.model.AdministradorInicialFormulario;
import cu.labiofam.client.theme.Theme;
import cu.labiofam.client.ui.common.ModalDialog;
import cu.labiofam.client.ui.common.NoConnectionDialog;
import cu.labiofam.client.ui.common.UIHelper;
import java.awt.*;
import java.awt.event.KeyEvent;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

public class InitialSetupDialog extends JDialog {
    private final AutenticacionController controller = new AutenticacionController();
    private final JTextField txtFullName = UIHelper.createTextField();
    private final JTextField txtUsername = UIHelper.createTextField();
    private final JPasswordField txtPassword = UIHelper.createPasswordField();
    private final JPasswordField txtConfirm = UIHelper.createPasswordField();

    private final JLabel lblErrFullName = createErrorLabel();
    private final JLabel lblErrUsername = createErrorLabel();
    private final JLabel lblErrPassword = createErrorLabel();
    private final JLabel lblErrConfirm = createErrorLabel();

    private boolean created = false;

    public InitialSetupDialog(Window owner) {
        super(owner, "Configuración inicial", Dialog.ModalityType.APPLICATION_MODAL);
        setResizable(false);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Theme.BG_MAIN);

        // Card form
        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(Theme.WHITE);
        card.setBorder(new EmptyBorder(30, 40, 30, 40));

        // Logo
        ImageIcon logoIcon = UIHelper.getLogoIcon(72);
        if (logoIcon != null) {
            JLabel lblLogo = new JLabel(logoIcon);
            lblLogo.setAlignmentX(Component.CENTER_ALIGNMENT);
            card.add(lblLogo);
            card.add(Box.createVerticalStrut(16));
        }

        JLabel lblTitle = new JLabel("Configuración inicial");
        lblTitle.setFont(Theme.FONT_TITLE);
        lblTitle.setForeground(Theme.BLUE_PRIMARY);
        lblTitle.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(lblTitle);
        card.add(Box.createVerticalStrut(8));

        JLabel lblDesc = new JLabel("<html><center style='color:#555555; font-size:12px;'>"
            + "Esta es la primera vez que se inicia el sistema.<br>"
            + "Cree la cuenta del Administrador principal para comenzar.</center></html>");
        lblDesc.setFont(Theme.FONT_HINT);
        lblDesc.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(lblDesc);
        card.add(Box.createVerticalStrut(20));

        // Form fields
        addFormField(card, "Nombre completo", txtFullName, lblErrFullName);
        addFormField(card, "Usuario", txtUsername, lblErrUsername);
        addFormField(card, "Contraseña", txtPassword, lblErrPassword);
        addFormField(card, "Confirmar contraseña", txtConfirm, lblErrConfirm);

        card.add(Box.createVerticalStrut(15));

        // Buttons
        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        btnPanel.setBackground(Theme.WHITE);
        btnPanel.setAlignmentX(Component.CENTER_ALIGNMENT);
        btnPanel.setMaximumSize(new Dimension(420, 40));

        JButton btnSalir = UIHelper.createSecondaryButton("Salir");
        JButton btnCrear = UIHelper.createPrimaryButton("Crear");

        btnSalir.addActionListener(e -> {
            dispose();
            System.exit(0);
        });

        btnCrear.addActionListener(e -> handleCreate());

        btnPanel.add(btnSalir);
        btnPanel.add(btnCrear);
        card.add(btnPanel);

        root.add(card, BorderLayout.CENTER);
        setContentPane(root);
        pack();
        setSize(520, 620);
        setLocationRelativeTo(owner);

        getRootPane().setDefaultButton(btnCrear);
        getRootPane().registerKeyboardAction(
            e -> btnSalir.doClick(),
            KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
            JComponent.WHEN_IN_FOCUSED_WINDOW
        );
    }

    private void addFormField(JPanel parent, String labelText, JComponent field, JLabel errorLabel) {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBackground(Theme.WHITE);
        p.setMaximumSize(new Dimension(420, 88));
        p.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel l = UIHelper.createLabel(labelText);
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        field.setAlignmentX(Component.LEFT_ALIGNMENT);
        errorLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        field.setMaximumSize(new Dimension(420, 32));
        field.setPreferredSize(new Dimension(420, 32));

        p.add(l);
        p.add(Box.createVerticalStrut(3));
        p.add(field);
        p.add(errorLabel);
        p.add(Box.createVerticalStrut(6));

        parent.add(p);
    }

    private JLabel createErrorLabel() {
        JLabel l = new JLabel();
        l.setFont(Theme.FONT_HINT);
        l.setForeground(Theme.RED_TEXT);
        l.setVisible(false);
        return l;
    }

    private void handleCreate() {
        clearErrors();

        String fullName = txtFullName.getText().trim();
        String username = txtUsername.getText().trim();
        String password = new String(txtPassword.getPassword());
        String confirm = new String(txtConfirm.getPassword());

        try {
            controller.crearAdministradorInicial(new AdministradorInicialFormulario(fullName, username, password, confirm));
            created = true;
            ModalDialog.showInfo(this, "Cuenta de administrador creada. Inicie sesión.");
            dispose();
        } catch (ValidationException ex) {
            UIHelper.setFieldError(txtFullName, lblErrFullName, ex.errors().get("nombre"));
            UIHelper.setFieldError(txtUsername, lblErrUsername, ex.errors().get("usuario"));
            UIHelper.setFieldError(txtPassword, lblErrPassword, ex.errors().get("contrasena"));
            UIHelper.setFieldError(txtConfirm, lblErrConfirm, ex.errors().get("confirmacion"));
        } catch (ApiClient.NoConnectionException ex) {
            if (NoConnectionDialog.prompt(this, false)) {
                handleCreate();
            }
        } catch (ApiClient.ApiException ex) {
            if (ex.getStatusCode() == 409) {
                ModalDialog.showWarning(this, "Ya existe un administrador. Inicie sesión.");
                dispose();
            } else {
                ModalDialog.showError(this, ex.getMessage());
            }
        }
    }

    private void clearErrors() {
        UIHelper.setFieldError(txtFullName, lblErrFullName, null);
        UIHelper.setFieldError(txtUsername, lblErrUsername, null);
        UIHelper.setFieldError(txtPassword, lblErrPassword, null);
        UIHelper.setFieldError(txtConfirm, lblErrConfirm, null);
    }

    public boolean isCreated() { return created; }
}
