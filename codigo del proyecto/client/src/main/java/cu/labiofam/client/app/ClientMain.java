package cu.labiofam.client.app;

import cu.labiofam.client.service.ApiClient;
import cu.labiofam.client.controller.AutenticacionController;
import cu.labiofam.client.ui.MainWindow;
import cu.labiofam.client.ui.common.NoConnectionDialog;
import cu.labiofam.client.ui.dialogs.InitialSetupDialog;
import cu.labiofam.client.ui.dialogs.LoginDialog;
import java.awt.Window;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

public class ClientMain {
    private static final AutenticacionController authController = new AutenticacionController();
    public static void main(String[] args) {
        NoConnectionDialog.setSessionCloseAction(ClientMain::closeCurrentSession);
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {}

        SwingUtilities.invokeLater(ClientMain::startFlow);
    }

    private static void startFlow() {
        boolean connected = false;
        boolean adminExists = false;

        while (!connected) {
            try {
                adminExists = authController.existeAdministrador();
                connected = true;
            } catch (ApiClient.NoConnectionException ex) {
                boolean retry = NoConnectionDialog.prompt(null, false);
                if (!retry) {
                    System.exit(0);
                    return;
                }
            } catch (ApiClient.ApiException ex) {
                // If DB is down, server returns 503
                boolean retry = NoConnectionDialog.prompt(null, false);
                if (!retry) {
                    System.exit(0);
                    return;
                }
            }
        }

        // If no administrator exists, run CU-12 Initial Setup
        if (!adminExists) {
            InitialSetupDialog setupDialog = new InitialSetupDialog(null);
            setupDialog.setVisible(true);
            if (!setupDialog.isCreated()) {
                System.exit(0);
                return;
            }
        }

        // Now run CU-01 Login
        showLogin();
    }

    private static void showLogin() {
        LoginDialog loginDialog = new LoginDialog(null);
        loginDialog.setVisible(true);

        if (loginDialog.isLoggedIn()) {
            MainWindow mainWindow = new MainWindow(ClientMain::showLogin);
            mainWindow.setVisible(true);
        } else {
            System.exit(0);
        }
    }

    private static void closeCurrentSession() {
        authController.cerrarSesion();
        SwingUtilities.invokeLater(() -> {
            for (Window window : Window.getWindows()) {
                if (window instanceof MainWindow) window.dispose();
            }
            showLogin();
        });
    }
}
