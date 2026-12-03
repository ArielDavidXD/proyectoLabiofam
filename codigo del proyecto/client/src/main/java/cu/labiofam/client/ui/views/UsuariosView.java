package cu.labiofam.client.ui.views;

import cu.labiofam.client.controller.UsuarioController;
import cu.labiofam.client.model.Usuario;
import cu.labiofam.client.theme.Theme;
import cu.labiofam.client.ui.common.BannerPanel;
import cu.labiofam.client.ui.common.ModalDialog;
import cu.labiofam.client.ui.common.NoConnectionDialog;
import cu.labiofam.client.ui.common.UIHelper;
import cu.labiofam.client.ui.dialogs.RestablecerClaveDialog;
import cu.labiofam.client.ui.dialogs.UsuarioDialog;
import java.awt.*;
import java.util.*;
import java.util.List;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

public class UsuariosView extends JPanel {
    private final BannerPanel banner = new BannerPanel();
    private final DefaultTableModel tableModel;
    private final JTable table;
    private final UsuarioController controller = new UsuarioController();
    private final List<Usuario> userList = new ArrayList<>();

    public UsuariosView() {
        setLayout(new BorderLayout(0, 16));
        setBackground(Theme.BG_MAIN);
        setBorder(new EmptyBorder(24, 30, 24, 30));

        // Top area: Title and banner
        JPanel top = new JPanel(new BorderLayout(0, 10));
        top.setBackground(Theme.BG_MAIN);
        top.add(UIHelper.createTitle("Usuarios"), BorderLayout.WEST);
        top.add(banner, BorderLayout.SOUTH);
        add(top, BorderLayout.NORTH);

        // Center: Table
        String[] columns = {"Nombre completo", "Usuario", "Rol", "Centro", "Estado"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        table = UIHelper.createTable(tableModel);

        table.getColumnModel().getColumn(4).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object val, boolean sel, boolean foc, int row, int col) {
                JLabel l = (JLabel) super.getTableCellRendererComponent(t, val, sel, foc, row, col);
                String text = val != null ? val.toString() : "";
                l.setText(text);
                l.setFont(Theme.FONT_BOLD);
                if ("Activo".equals(text)) {
                    l.setForeground(Theme.GREEN_TEXT);
                } else {
                    l.setForeground(Theme.GRAY_INACTIVE);
                }
                return l;
            }
        });

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(Theme.BORDER_DEFAULT);
        scroll.getViewport().setBackground(Theme.WHITE);
        add(scroll, BorderLayout.CENTER);

        // Bottom: Action buttons
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        bottom.setBackground(Theme.BG_MAIN);

        JButton btnNew = UIHelper.createPrimaryButton("Nuevo");
        JButton btnEdit = UIHelper.createSecondaryButton("Modificar");
        JButton btnToggle = UIHelper.createSecondaryButton("Activar/Desactivar");
        JButton btnResetPass = UIHelper.createSecondaryButton("Restablecer clave");

        btnNew.addActionListener(e -> onNew());
        btnEdit.addActionListener(e -> onEdit());
        btnToggle.addActionListener(e -> onToggle());
        btnResetPass.addActionListener(e -> onResetPass());

        bottom.add(btnResetPass);
        bottom.add(btnToggle);
        bottom.add(btnEdit);
        bottom.add(btnNew);
        add(bottom, BorderLayout.SOUTH);
    }

    public void loadData() {
        try {
            List<Usuario> list = controller.listarUsuarios();
            userList.clear();
            tableModel.setRowCount(0);
            if (list != null) {
                userList.addAll(list);
                for (Usuario u : list) {
                    tableModel.addRow(new Object[]{
                        u.nombreCompleto(),
                        u.nombreUsuario(),
                        u.rolVisible(),
                        u.centro() != null ? u.centro() : "—",
                        u.activo() ? "Activo" : "Inactivo"
                    });
                }
            }
        } catch (cu.labiofam.client.service.ApiClient.NoConnectionException ex) {
            if (NoConnectionDialog.prompt(SwingUtilities.getWindowAncestor(this), true)) {
                loadData();
            }
        } catch (cu.labiofam.client.service.ApiClient.ApiException ex) {
            ModalDialog.showError(this, ex.getMessage());
        }
    }

    private void onNew() {
        UsuarioDialog dialog = new UsuarioDialog(SwingUtilities.getWindowAncestor(this), null);
        dialog.setVisible(true);
        if (dialog.isSaved()) {
            loadData();
            banner.showBanner(BannerPanel.Type.CONFIRMATION, "Usuario guardado correctamente.");
        }
    }

    private void onEdit() {
        int row = table.getSelectedRow();
        if (row < 0) {
            ModalDialog.showWarning(this, "Seleccione un usuario de la tabla.");
            return;
        }
        Usuario userData = userList.get(row);
        UsuarioDialog dialog = new UsuarioDialog(SwingUtilities.getWindowAncestor(this), userData);
        dialog.setVisible(true);
        if (dialog.isSaved()) {
            loadData();
            banner.showBanner(BannerPanel.Type.CONFIRMATION, "Usuario modificado correctamente.");
        }
    }

    private void onToggle() {
        int row = table.getSelectedRow();
        if (row < 0) {
            ModalDialog.showWarning(this, "Seleccione un usuario de la tabla.");
            return;
        }
        Usuario userData = userList.get(row);
        String username = userData.nombreUsuario();
        boolean currentActive = userData.activo();
        boolean targetActive = !currentActive;

        String action = targetActive ? "activar" : "desactivar";
        if (ModalDialog.showConfirm(this, "¿Desea " + action + " al usuario «" + username + "»?")) {
            try {
                controller.cambiarEstado(userData, targetActive);
                loadData();
                String msg = targetActive ? "Usuario activado correctamente." : "Usuario desactivado correctamente.";
                banner.showBanner(BannerPanel.Type.CONFIRMATION, msg);
            } catch (cu.labiofam.client.service.ApiClient.NoConnectionException ex) {
                if (NoConnectionDialog.prompt(SwingUtilities.getWindowAncestor(this), true)) {
                    onToggle();
                }
            } catch (cu.labiofam.client.service.ApiClient.ApiException ex) {
                ModalDialog.showError(this, ex.getMessage());
            }
        }
    }

    private void onResetPass() {
        int row = table.getSelectedRow();
        if (row < 0) {
            ModalDialog.showWarning(this, "Seleccione un usuario de la tabla.");
            return;
        }
        Usuario userData = userList.get(row);
        long id = userData.id();
        String username = userData.nombreUsuario();

        RestablecerClaveDialog dialog = new RestablecerClaveDialog(SwingUtilities.getWindowAncestor(this), id, username);
        dialog.setVisible(true);
        if (dialog.isSaved()) {
            banner.showBanner(BannerPanel.Type.CONFIRMATION, "Contraseña restablecida correctamente.");
        }
    }
}
