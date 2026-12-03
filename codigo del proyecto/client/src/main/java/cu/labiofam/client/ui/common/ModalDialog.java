package cu.labiofam.client.ui.common;

import cu.labiofam.client.theme.Theme;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;

public final class ModalDialog {
    private ModalDialog() {}

    public static void showError(Component parent, String message) {
        showCustomMessage(parent, "Error", message, Theme.RED_TEXT, Theme.WHITE, false);
    }

    public static void showWarning(Component parent, String message) {
        showCustomMessage(parent, "Advertencia", message, Theme.YELLOW_ACCENT, Theme.TEXT_PRIMARY, false);
    }

    public static void showInfo(Component parent, String message) {
        showCustomMessage(parent, "Información", message, Theme.BLUE_PRIMARY, Theme.WHITE, false);
    }

    public static boolean showConfirm(Component parent, String question) {
        Window owner = SwingUtilities.getWindowAncestor(parent);
        JDialog dialog = new JDialog(owner, Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setUndecorated(true);

        JPanel content = new JPanel(new BorderLayout());
        content.setBorder(BorderFactory.createLineBorder(Theme.GRAY_BORDER, 1));
        content.setBackground(Theme.WHITE);

        // Header
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Theme.BLUE_PRIMARY);
        header.setBorder(new EmptyBorder(10, 16, 10, 16));
        JLabel title = new JLabel("Confirmación");
        title.setFont(Theme.FONT_SUBTITLE);
        title.setForeground(Theme.WHITE);
        header.add(title, BorderLayout.WEST);

        // Yellow stripe
        JPanel stripe = new JPanel();
        stripe.setBackground(Theme.YELLOW_ACCENT);
        stripe.setPreferredSize(new Dimension(dialog.getWidth(), 3));

        JPanel top = new JPanel(new BorderLayout());
        top.add(header, BorderLayout.NORTH);
        top.add(stripe, BorderLayout.SOUTH);
        content.add(top, BorderLayout.NORTH);

        // Body
        JPanel body = new JPanel(new BorderLayout());
        body.setBackground(Theme.WHITE);
        body.setBorder(new EmptyBorder(24, 24, 20, 24));
        JLabel msgLabel = new JLabel("<html><body style='width: 360px;'>" + escape(question) + "</body></html>");
        msgLabel.setFont(Theme.FONT_REGULAR);
        msgLabel.setForeground(Theme.TEXT_PRIMARY);
        body.add(msgLabel, BorderLayout.CENTER);
        content.add(body, BorderLayout.CENTER);

        // Buttons
        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 12));
        btnPanel.setBackground(Theme.WHITE);
        btnPanel.setBorder(new EmptyBorder(0, 16, 12, 16));

        JButton btnYes = UIHelper.createPrimaryButton("Sí");
        JButton btnNo = UIHelper.createSecondaryButton("No");

        final boolean[] result = new boolean[]{false};
        btnYes.addActionListener(e -> { result[0] = true; dialog.dispose(); });
        btnNo.addActionListener(e -> { result[0] = false; dialog.dispose(); });

        btnPanel.add(btnNo);
        btnPanel.add(btnYes);
        content.add(btnPanel, BorderLayout.SOUTH);

        setupKeys(dialog, btnYes, btnNo);

        dialog.setContentPane(content);
        dialog.setSize(480, 200);
        dialog.setLocationRelativeTo(owner);
        dialog.setVisible(true);
        return result[0];
    }

    private static void showCustomMessage(Component parent, String titleText, String message, Color headerBg, Color headerFg, boolean isWarning) {
        Window owner = SwingUtilities.getWindowAncestor(parent);
        JDialog dialog = new JDialog(owner, Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setUndecorated(true);

        JPanel content = new JPanel(new BorderLayout());
        content.setBorder(BorderFactory.createLineBorder(Theme.GRAY_BORDER, 1));
        content.setBackground(Theme.WHITE);

        // Header
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(headerBg);
        header.setBorder(new EmptyBorder(10, 16, 10, 16));
        JLabel title = new JLabel(titleText);
        title.setFont(Theme.FONT_SUBTITLE);
        title.setForeground(headerFg);
        header.add(title, BorderLayout.WEST);

        content.add(header, BorderLayout.NORTH);

        // Body
        JPanel body = new JPanel(new BorderLayout());
        body.setBackground(Theme.WHITE);
        body.setBorder(new EmptyBorder(24, 24, 20, 24));
        JLabel msgLabel = new JLabel("<html><body style='width: 360px;'>" + escape(message) + "</body></html>");
        msgLabel.setFont(Theme.FONT_REGULAR);
        msgLabel.setForeground(Theme.TEXT_PRIMARY);
        body.add(msgLabel, BorderLayout.CENTER);
        content.add(body, BorderLayout.CENTER);

        // Button
        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 12));
        btnPanel.setBackground(Theme.WHITE);
        btnPanel.setBorder(new EmptyBorder(0, 16, 12, 16));

        JButton btnOk = UIHelper.createPrimaryButton("Aceptar");
        btnOk.addActionListener(e -> dialog.dispose());
        btnPanel.add(btnOk);
        content.add(btnPanel, BorderLayout.SOUTH);

        setupKeys(dialog, btnOk, btnOk);

        dialog.setContentPane(content);
        dialog.setSize(480, 190);
        dialog.setLocationRelativeTo(owner);
        dialog.setVisible(true);
    }

    private static void setupKeys(JDialog dialog, JButton defaultBtn, JButton cancelBtn) {
        dialog.getRootPane().setDefaultButton(defaultBtn);
        dialog.getRootPane().registerKeyboardAction(
            e -> cancelBtn.doClick(),
            KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
            JComponent.WHEN_IN_FOCUSED_WINDOW
        );
    }

    private static String escape(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\n", "<br>");
    }
}
