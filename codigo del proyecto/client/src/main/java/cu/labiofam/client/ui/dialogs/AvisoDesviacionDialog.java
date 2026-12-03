package cu.labiofam.client.ui.dialogs;

import cu.labiofam.client.theme.Theme;
import cu.labiofam.client.ui.common.UIHelper;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.util.List;
import java.util.Map;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;

public class AvisoDesviacionDialog extends JDialog {
    public AvisoDesviacionDialog(Window owner, List<Map<String, Object>> deviations) {
        super(owner, "Aviso de desviación", Dialog.ModalityType.APPLICATION_MODAL);
        setResizable(false);

        JPanel content = new JPanel(new BorderLayout());
        content.setBackground(Theme.WHITE);

        // Header amarillo con texto negro
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Theme.YELLOW_ACCENT);
        header.setBorder(new EmptyBorder(12, 20, 12, 20));
        JLabel title = new JLabel("Aviso de desviación detectada");
        title.setFont(Theme.FONT_SUBTITLE);
        title.setForeground(Theme.TEXT_PRIMARY);
        header.add(title, BorderLayout.WEST);
        content.add(header, BorderLayout.NORTH);

        JPanel body = new JPanel(new BorderLayout(0, 12));
        body.setBackground(Theme.WHITE);
        body.setBorder(new EmptyBorder(16, 24, 12, 24));

        JLabel lblIntro = new JLabel("<html><body style='width: 680px;'>"
            + "La aprobación del parte ha registrado desviaciones desfavorables respecto al plan. "
            + "Se han generado las siguientes notificaciones para la dirección:</body></html>");
        lblIntro.setFont(Theme.FONT_REGULAR);
        lblIntro.setForeground(Theme.TEXT_PRIMARY);
        body.add(lblIntro, BorderLayout.NORTH);

        String[] cols = {"Tipo de desviación", "Elemento", "Real acumulado", "Meta", "Cumplimiento (%)"};
        DefaultTableModel model = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable table = UIHelper.createTable(model);
        UIHelper.alignTableColumn(table, 2, SwingConstants.RIGHT);
        UIHelper.alignTableColumn(table, 3, SwingConstants.RIGHT);
        UIHelper.alignTableColumn(table, 4, SwingConstants.RIGHT);

        if (deviations != null) {
            for (Map<String, Object> d : deviations) {
                String type = (String) d.get("type");
                String displayType = "EXCESO_AGUA".equals(type) ? "Exceso de consumo de agua" : "Meta de producción no alcanzada";
                model.addRow(new Object[]{
                    displayType,
                    d.get("element"),
                    Theme.formatNumber(d.get("actual"), 2),
                    Theme.formatNumber(d.get("target"), 2),
                    Theme.formatNumber(d.get("compliance"), 2) + " %"
                });
            }
        }

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(Theme.BORDER_DEFAULT);
        scroll.getViewport().setBackground(Theme.WHITE);
        body.add(scroll, BorderLayout.CENTER);

        content.add(body, BorderLayout.CENTER);

        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 12));
        btnPanel.setBackground(Theme.WHITE);
        btnPanel.setBorder(new EmptyBorder(0, 24, 10, 24));

        JButton btnAccept = UIHelper.createPrimaryButton("Aceptar");
        btnAccept.addActionListener(e -> dispose());
        btnPanel.add(btnAccept);
        content.add(btnPanel, BorderLayout.SOUTH);

        setContentPane(content);
        setSize(760, 360);
        setLocationRelativeTo(owner);

        getRootPane().setDefaultButton(btnAccept);
        getRootPane().registerKeyboardAction(
            e -> btnAccept.doClick(),
            KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
            JComponent.WHEN_IN_FOCUSED_WINDOW
        );
    }
}
