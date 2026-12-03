package cu.labiofam.client.ui.dialogs;

import cu.labiofam.client.service.ApiClient;
import cu.labiofam.client.controller.RevisionController;
import cu.labiofam.client.theme.Theme;
import cu.labiofam.client.ui.common.ModalDialog;
import cu.labiofam.client.ui.common.NoConnectionDialog;
import cu.labiofam.client.ui.common.UIHelper;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.util.Map;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

public class DevolverParteDialog extends JDialog {
    private final RevisionController controller = new RevisionController();
    private final long partId;
    private final boolean isReopen;
    private final JTextArea txtComment = new JTextArea(4, 40);
    private final JLabel lblCharCount = new JLabel("0/300");
    private final JLabel lblErr = new JLabel();
    private boolean executed = false;

    public DevolverParteDialog(Window owner, long partId, String partDesc, boolean isReopen) {
        super(owner, isReopen ? "Reabrir parte aprobado" : "Devolver parte", Dialog.ModalityType.APPLICATION_MODAL);
        this.partId = partId;
        this.isReopen = isReopen;
        setResizable(false);

        JPanel content = new JPanel(new BorderLayout());
        content.setBackground(Theme.WHITE);

        JPanel top = new JPanel(new BorderLayout());
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Theme.BLUE_PRIMARY);
        header.setBorder(new EmptyBorder(12, 20, 12, 20));
        JLabel title = new JLabel(isReopen ? "Reabrir parte aprobado" : "Devolver parte");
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
        body.setBorder(new EmptyBorder(16, 26, 10, 26));

        JLabel lblParteDesc = new JLabel("Parte: " + partDesc);
        lblParteDesc.setFont(Theme.FONT_BOLD);
        lblParteDesc.setForeground(Theme.TEXT_PRIMARY);
        lblParteDesc.setAlignmentX(Component.LEFT_ALIGNMENT);
        body.add(lblParteDesc);
        body.add(Box.createVerticalStrut(12));

        JLabel lblPrompt = UIHelper.createLabel("Comentario para el centro:");
        lblPrompt.setAlignmentX(Component.LEFT_ALIGNMENT);

        lblCharCount.setFont(Theme.FONT_HINT);
        lblCharCount.setForeground(Theme.TEXT_SECONDARY);

        JPanel pnlHeader = new JPanel(new BorderLayout());
        pnlHeader.setBackground(Theme.WHITE);
        pnlHeader.setMaximumSize(new Dimension(520, 24));
        pnlHeader.setAlignmentX(Component.LEFT_ALIGNMENT);
        pnlHeader.add(lblPrompt, BorderLayout.WEST);
        pnlHeader.add(lblCharCount, BorderLayout.EAST);
        body.add(pnlHeader);
        body.add(Box.createVerticalStrut(4));

        txtComment.setFont(Theme.FONT_REGULAR);
        txtComment.setLineWrap(true);
        txtComment.setWrapStyleWord(true);
        UIHelper.limitLength(txtComment, 300);
        txtComment.getDocument().addDocumentListener(new DocumentListener() {
            private void update() {
                int len = txtComment.getText().length();
                lblCharCount.setText(len + "/300");
                if (len >= 300) lblCharCount.setForeground(Theme.RED_TEXT);
                else lblCharCount.setForeground(Theme.TEXT_SECONDARY);
            }
            @Override public void insertUpdate(DocumentEvent e) { update(); }
            @Override public void removeUpdate(DocumentEvent e) { update(); }
            @Override public void changedUpdate(DocumentEvent e) { update(); }
        });

        JScrollPane scroll = new JScrollPane(txtComment);
        scroll.setBorder(Theme.BORDER_DEFAULT);
        scroll.setPreferredSize(new Dimension(520, 110));
        scroll.setMaximumSize(new Dimension(520, 110));
        scroll.setAlignmentX(Component.LEFT_ALIGNMENT);
        body.add(scroll);
        body.add(Box.createVerticalStrut(4));

        lblErr.setFont(Theme.FONT_HINT);
        lblErr.setForeground(Theme.RED_TEXT);
        lblErr.setVisible(false);
        lblErr.setAlignmentX(Component.LEFT_ALIGNMENT);
        body.add(lblErr);

        content.add(body, BorderLayout.CENTER);

        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 14));
        btnPanel.setBackground(Theme.WHITE);
        btnPanel.setBorder(new EmptyBorder(0, 20, 10, 20));

        JButton btnCancel = UIHelper.createSecondaryButton("Cancelar");
        JButton btnConfirm = UIHelper.createPrimaryButton(isReopen ? "Reabrir" : "Devolver");

        btnCancel.addActionListener(e -> dispose());
        btnConfirm.addActionListener(e -> handleAction());

        btnPanel.add(btnCancel);
        btnPanel.add(btnConfirm);
        content.add(btnPanel, BorderLayout.SOUTH);

        setContentPane(content);
        setSize(580, 360);
        setLocationRelativeTo(owner);

        getRootPane().setDefaultButton(btnConfirm);
        getRootPane().registerKeyboardAction(
            e -> btnCancel.doClick(),
            KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
            JComponent.WHEN_IN_FOCUSED_WINDOW
        );
    }

    private void handleAction() {
        lblErr.setVisible(false);
        String comment = txtComment.getText().trim();
        String validationError = controller.validarComentario(comment);
        if (validationError != null) {
            lblErr.setText(validationError);
            lblErr.setVisible(true);
            return;
        }

        try {
            controller.cambiarEstado(partId, isReopen, comment);
            executed = true;
            ModalDialog.showInfo(this, isReopen ? "Parte reabierto y devuelto al centro." : "Parte devuelto al centro.");
            dispose();
        } catch (ApiClient.NoConnectionException ex) {
            if (NoConnectionDialog.prompt(this, true)) {
                handleAction();
            }
        } catch (ApiClient.ApiException ex) {
            ModalDialog.showError(this, ex.getMessage());
        }
    }

    public boolean isExecuted() { return executed; }
}
