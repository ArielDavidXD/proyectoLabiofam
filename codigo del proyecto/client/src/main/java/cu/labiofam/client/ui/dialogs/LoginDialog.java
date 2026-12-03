package cu.labiofam.client.ui.dialogs;

import cu.labiofam.client.service.ApiClient;
import cu.labiofam.client.controller.AutenticacionController;
import cu.labiofam.client.controller.AutenticacionController.ValidationException;
import cu.labiofam.client.model.Credenciales;
import cu.labiofam.client.theme.Theme;
import cu.labiofam.client.ui.common.BannerPanel;
import cu.labiofam.client.ui.common.NoConnectionDialog;
import cu.labiofam.client.ui.common.UIHelper;
import java.awt.*;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

public class LoginDialog extends JDialog {
    private final AutenticacionController controller = new AutenticacionController();
    private final JTextField txtUsername = UIHelper.createTextField();
    private final JPasswordField txtPassword = UIHelper.createPasswordField();
    private final JLabel lblErrUsername = createErrorLabel();
    private final JLabel lblErrPassword = createErrorLabel();
    private final BannerPanel bannerError = new BannerPanel();

    private boolean loggedIn = false;

    public LoginDialog(Window owner) {
        super(owner, "Inicio de sesión", Dialog.ModalityType.APPLICATION_MODAL);
        setResizable(false);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Theme.BG_MAIN);

        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(Theme.WHITE);
        card.setBorder(new EmptyBorder(36, 46, 36, 46));

        // Logo
        ImageIcon logoIcon = UIHelper.getLogoIcon(72);
        if (logoIcon != null) {
            JLabel lblLogo = new JLabel(logoIcon);
            lblLogo.setAlignmentX(Component.CENTER_ALIGNMENT);
            card.add(lblLogo);
            card.add(Box.createVerticalStrut(16));
        }

        JLabel lblTitle = new JLabel("LABIOFAM");
        lblTitle.setFont(Theme.FONT_TITLE);
        lblTitle.setForeground(Theme.BLUE_PRIMARY);
        lblTitle.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(lblTitle);

        JLabel lblSub = new JLabel("Sistema de Gestión de Bioproductos");
        lblSub.setFont(Theme.FONT_SUBTITLE);
        lblSub.setForeground(Theme.TEXT_SECONDARY);
        lblSub.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(lblSub);
        card.add(Box.createVerticalStrut(18));

        // Banner error
        bannerError.setAlignmentX(Component.CENTER_ALIGNMENT);
        bannerError.setMaximumSize(new Dimension(380, 72));
        card.add(bannerError);
        card.add(Box.createVerticalStrut(10));

        // Form fields
        addFormField(card, "Usuario", txtUsername, lblErrUsername);
        addFormField(card, "Contraseña", txtPassword, lblErrPassword);

        KeyAdapter clearBanner = new KeyAdapter() {
            @Override
            public void keyTyped(KeyEvent e) {
                bannerError.hideBanner();
                if (e.getSource() == txtUsername) {
                    UIHelper.setFieldError(txtUsername, lblErrUsername, null);
                } else if (e.getSource() == txtPassword) {
                    UIHelper.setFieldError(txtPassword, lblErrPassword, null);
                }
            }
        };
        txtUsername.addKeyListener(clearBanner);
        txtPassword.addKeyListener(clearBanner);

        card.add(Box.createVerticalStrut(15));

        // Buttons
        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        btnPanel.setBackground(Theme.WHITE);
        btnPanel.setAlignmentX(Component.CENTER_ALIGNMENT);
        btnPanel.setMaximumSize(new Dimension(380, 40));

        JButton btnSalir = UIHelper.createSecondaryButton("Salir");
        JButton btnEntrar = UIHelper.createPrimaryButton("Entrar");

        btnSalir.addActionListener(e -> {
            dispose();
            System.exit(0);
        });

        btnEntrar.addActionListener(e -> handleLogin());

        btnPanel.add(btnSalir);
        btnPanel.add(btnEntrar);
        card.add(btnPanel);

        root.add(card, BorderLayout.CENTER);
        setContentPane(root);
        pack();
        setSize(480, 540);
        setLocationRelativeTo(owner);

        getRootPane().setDefaultButton(btnEntrar);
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
        p.setMaximumSize(new Dimension(380, 68));
        p.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel l = UIHelper.createLabel(labelText);
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        field.setAlignmentX(Component.LEFT_ALIGNMENT);
        errorLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        field.setMaximumSize(new Dimension(380, 32));
        field.setPreferredSize(new Dimension(380, 32));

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

    private void handleLogin() {
        clearErrors();
        bannerError.hideBanner();

        String username = txtUsername.getText().trim();
        String password = new String(txtPassword.getPassword());

        try {
            controller.iniciarSesion(new Credenciales(username, password));
            loggedIn = true;
            dispose();
        } catch (ValidationException ex) {
            UIHelper.setFieldError(txtUsername, lblErrUsername, ex.errors().get("usuario"));
            UIHelper.setFieldError(txtPassword, lblErrPassword, ex.errors().get("contrasena"));
            if (ex.errors().containsKey("usuario")) txtUsername.requestFocusInWindow();
            else txtPassword.requestFocusInWindow();
        } catch (ApiClient.NoConnectionException ex) {
            if (NoConnectionDialog.prompt(this, false)) {
                handleLogin();
            }
        } catch (ApiClient.ApiException ex) {
            txtPassword.requestFocusInWindow();
            if (ex.getStatusCode() == 401) {
                UIHelper.setFieldError(txtPassword, lblErrPassword, ex.getMessage());
                txtPassword.selectAll();
            } else {
                bannerError.showBanner(BannerPanel.Type.ERROR, ex.getMessage());
            }
        }
    }

    private void clearErrors() {
        UIHelper.setFieldError(txtUsername, lblErrUsername, null);
        UIHelper.setFieldError(txtPassword, lblErrPassword, null);
    }

    public boolean isLoggedIn() { return loggedIn; }
}
