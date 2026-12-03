package cu.labiofam.client.ui.common;

import cu.labiofam.client.theme.Theme;
import java.awt.*;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

public class NoConnectionDialog extends JDialog {
    private static Runnable sessionCloseAction;
    private boolean retryClicked = false;

    public static void setSessionCloseAction(Runnable action) {
        sessionCloseAction = action;
    }

    public NoConnectionDialog(Window owner, boolean hasSession) {
        super(owner, Dialog.ModalityType.APPLICATION_MODAL);
        setUndecorated(true);

        JPanel content = new JPanel(new BorderLayout());
        content.setBorder(BorderFactory.createLineBorder(Theme.RED_TEXT, 2));
        content.setBackground(Theme.WHITE);

        // Header rojo
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Theme.RED_TEXT);
        header.setBorder(new EmptyBorder(10, 16, 10, 16));
        JLabel title = new JLabel("Sin conexión con el servidor");
        title.setFont(Theme.FONT_SUBTITLE);
        title.setForeground(Theme.WHITE);
        header.add(title, BorderLayout.WEST);
        content.add(header, BorderLayout.NORTH);

        // Body
        JPanel body = new JPanel(new BorderLayout());
        body.setBackground(Theme.WHITE);
        body.setBorder(new EmptyBorder(24, 24, 20, 24));
        JLabel msgLabel = new JLabel("<html><body style='width: 380px; font-family: Segoe UI, sans-serif; font-size: 13px;'>"
            + "No fue posible conectar con el servidor.<br>"
            + "Compruebe la conexión de red y pulse Reintentar.</body></html>");
        msgLabel.setFont(Theme.FONT_REGULAR);
        msgLabel.setForeground(Theme.TEXT_PRIMARY);
        body.add(msgLabel, BorderLayout.CENTER);
        content.add(body, BorderLayout.CENTER);

        // Buttons
        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 12));
        btnPanel.setBackground(Theme.WHITE);
        btnPanel.setBorder(new EmptyBorder(0, 16, 12, 16));

        JButton btnClose = UIHelper.createSecondaryButton(hasSession ? "Cerrar sesión" : "Salir");
        JButton btnRetry = UIHelper.createPrimaryButton("Reintentar");

        btnRetry.addActionListener(e -> {
            retryClicked = true;
            dispose();
        });

        btnClose.addActionListener(e -> {
            retryClicked = false;
            dispose();
            if (!hasSession) {
                System.exit(0);
            } else {
                if (sessionCloseAction != null) sessionCloseAction.run();
            }
        });

        btnPanel.add(btnClose);
        btnPanel.add(btnRetry);
        content.add(btnPanel, BorderLayout.SOUTH);

        getRootPane().setDefaultButton(btnRetry);

        setContentPane(content);
        setSize(480, 220);
        setLocationRelativeTo(owner);
    }

    public boolean isRetryClicked() {
        return retryClicked;
    }

    public static boolean prompt(Window owner, boolean hasSession) {
        NoConnectionDialog dialog = new NoConnectionDialog(owner, hasSession);
        dialog.setVisible(true);
        return dialog.isRetryClicked();
    }
}
