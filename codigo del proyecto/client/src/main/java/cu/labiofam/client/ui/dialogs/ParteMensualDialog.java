package cu.labiofam.client.ui.dialogs;

import cu.labiofam.client.service.ApiClient;
import cu.labiofam.client.controller.ParteController;
import cu.labiofam.client.controller.AutenticacionController;
import cu.labiofam.client.model.LineaParteFormulario;
import cu.labiofam.client.model.ParteFormulario;
import cu.labiofam.client.theme.Theme;
import cu.labiofam.client.ui.common.BannerPanel;
import cu.labiofam.client.ui.common.ModalDialog;
import cu.labiofam.client.ui.common.NoConnectionDialog;
import cu.labiofam.client.ui.common.UIHelper;
import java.awt.*;
import java.awt.event.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import java.util.List;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;

public class ParteMensualDialog extends JDialog {
    private final ParteController controller = new ParteController();
    private final AutenticacionController authController = new AutenticacionController();
    private final boolean isNew;
    private final boolean canEditPeriod;
    private final Long partId;
    private final int version;
    private final String status;
    private final boolean isReadOnly;

    private final JComboBox<Integer> cmbYear = UIHelper.createComboBox();
    private final JComboBox<String> cmbMonth = UIHelper.createComboBox();
    private final JTextField txtCenter = UIHelper.createTextField();
    private final JTextField txtStatus = UIHelper.createTextField();
    private final JTextField txtWater = UIHelper.createTextField();
    private final JTextArea txtObs = new JTextArea(3, 40);
    private final JLabel lblCharCount = new JLabel("0/300");

    private final BannerPanel bannerDevolucion = new BannerPanel();
    private final BannerPanel bannerError = new BannerPanel();

    private final DefaultTableModel tableModel;
    private final JTable table;
    private final List<Map<String, Object>> productLines = new ArrayList<>();

    private boolean savedOrSent = false;

    private static final String[] MONTH_NAMES = {
        "Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio",
        "Julio", "Agosto", "Septiembre", "Octubre", "Noviembre", "Diciembre"
    };

    public ParteMensualDialog(Window owner, Map<String, Object> partData) {
        super(owner, partData == null ? "Nuevo parte mensual" : "Parte mensual", Dialog.ModalityType.APPLICATION_MODAL);
        this.isNew = partData == null;
        this.partId = !isNew ? ((Number) partData.get("id")).longValue() : null;
        this.version = !isNew && partData.containsKey("version") ? ((Number) partData.get("version")).intValue() : 0;
        this.status = !isNew && partData.containsKey("status") ? (String) partData.get("status") : "BORRADOR";
        this.canEditPeriod = isNew || "BORRADOR".equals(status);
        this.isReadOnly = !isNew && ("ENVIADO".equals(status) || "APROBADO".equals(status));

        setResizable(true);

        JPanel content = new JPanel(new BorderLayout());
        content.setBackground(Theme.BG_MAIN);

        // Header
        JPanel top = new JPanel(new BorderLayout());
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Theme.BLUE_PRIMARY);
        header.setBorder(new EmptyBorder(12, 24, 12, 24));
        JLabel title = new JLabel(isNew ? "Nuevo parte mensual" : "Parte mensual (" + status + ")");
        title.setFont(Theme.FONT_SUBTITLE);
        title.setForeground(Theme.WHITE);
        header.add(title, BorderLayout.WEST);

        JPanel stripe = new JPanel();
        stripe.setBackground(Theme.YELLOW_ACCENT);
        stripe.setPreferredSize(new Dimension(860, 4));

        top.add(header, BorderLayout.NORTH);
        top.add(stripe, BorderLayout.SOUTH);
        content.add(top, BorderLayout.NORTH);

        // Center: Form and Table
        JPanel main = new JPanel();
        main.setLayout(new BoxLayout(main, BoxLayout.Y_AXIS));
        main.setBackground(Theme.BG_MAIN);
        main.setBorder(new EmptyBorder(16, 24, 16, 24));

        main.add(bannerDevolucion);
        main.add(bannerError);
        main.add(Box.createVerticalStrut(8));

        // Period & Center Info Card
        JPanel cardInfo = new JPanel(new GridLayout(2, 4, 16, 8));
        cardInfo.setBackground(Theme.WHITE);
        cardInfo.setBorder(new EmptyBorder(12, 16, 12, 16));

        setupYearMonthCombos();

        String centerName = authController.sesionActual().centro();
        txtCenter.setText(centerName != null ? centerName : "Centro");
        txtCenter.setEditable(false);
        txtCenter.setFocusable(false);
        txtCenter.setBackground(new Color(0xF0, 0xF0, 0xF2));

        txtStatus.setText(status);
        txtStatus.setEditable(false);
        txtStatus.setFocusable(false);
        txtStatus.setBackground(new Color(0xF0, 0xF0, 0xF2));

        cardInfo.add(createFieldBox("Año", cmbYear));
        cardInfo.add(createFieldBox("Mes", cmbMonth));
        cardInfo.add(createFieldBox("Centro", txtCenter));
        cardInfo.add(createFieldBox("Estado", txtStatus));

        main.add(cardInfo);
        main.add(Box.createVerticalStrut(14));

        // Products Table
        String[] cols = {"Producto", "Unidad", "Precio unitario", "Cantidad producida", "Valor (miles de pesos)"};
        tableModel = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) {
                return !isReadOnly && c == 3;
            }
        };
        table = UIHelper.createTable(tableModel);
        UIHelper.alignTableColumn(table, 2, SwingConstants.RIGHT);
        UIHelper.alignTableColumn(table, 3, SwingConstants.RIGHT);
        UIHelper.alignTableColumn(table, 4, SwingConstants.RIGHT);

        tableModel.addTableModelListener(e -> {
            int row = e.getFirstRow();
            int col = e.getColumn();
            if (col == 3 && row >= 0 && row < productLines.size()) {
                updateRowValue(row);
            }
        });

        JScrollPane scrollTable = new JScrollPane(table);
        scrollTable.setPreferredSize(new Dimension(800, 180));
        scrollTable.setBorder(Theme.BORDER_DEFAULT);
        scrollTable.getViewport().setBackground(Theme.WHITE);
        main.add(scrollTable);
        main.add(Box.createVerticalStrut(14));

        // Water & Observations Card
        JPanel cardBottom = new JPanel(new BorderLayout(16, 8));
        cardBottom.setBackground(Theme.WHITE);
        cardBottom.setBorder(new EmptyBorder(12, 16, 12, 16));

        JPanel pnlWater = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        pnlWater.setBackground(Theme.WHITE);
        JLabel lblWater = UIHelper.createLabel("Agua consumida (m³):");
        txtWater.setPreferredSize(new Dimension(140, 32));
        txtWater.setEditable(!isReadOnly);
        if (isReadOnly) txtWater.setBackground(new Color(0xF0, 0xF0, 0xF2));
        pnlWater.add(lblWater);
        pnlWater.add(txtWater);
        cardBottom.add(pnlWater, BorderLayout.NORTH);

        JPanel pnlObs = new JPanel(new BorderLayout(0, 4));
        pnlObs.setBackground(Theme.WHITE);
        JLabel lblObs = UIHelper.createLabel("Observaciones (opcional):");
        txtObs.setFont(Theme.FONT_REGULAR);
        txtObs.setLineWrap(true);
        txtObs.setWrapStyleWord(true);
        txtObs.setEditable(!isReadOnly);
        if (isReadOnly) txtObs.setBackground(new Color(0xF0, 0xF0, 0xF2));
        UIHelper.limitLength(txtObs, 300);

        lblCharCount.setFont(Theme.FONT_HINT);
        lblCharCount.setForeground(Theme.TEXT_SECONDARY);

        txtObs.getDocument().addDocumentListener(new DocumentListener() {
            private void update() {
                int len = txtObs.getText().length();
                lblCharCount.setText(len + "/300");
                if (len >= 300) lblCharCount.setForeground(Theme.RED_TEXT);
                else lblCharCount.setForeground(Theme.TEXT_SECONDARY);
            }
            @Override public void insertUpdate(DocumentEvent e) { update(); }
            @Override public void removeUpdate(DocumentEvent e) { update(); }
            @Override public void changedUpdate(DocumentEvent e) { update(); }
        });

        JScrollPane scrollObs = new JScrollPane(txtObs);
        scrollObs.setBorder(Theme.BORDER_DEFAULT);
        scrollObs.setPreferredSize(new Dimension(500, 60));

        JPanel pnlObsHeader = new JPanel(new BorderLayout());
        pnlObsHeader.setBackground(Theme.WHITE);
        pnlObsHeader.add(lblObs, BorderLayout.WEST);
        pnlObsHeader.add(lblCharCount, BorderLayout.EAST);

        pnlObs.add(pnlObsHeader, BorderLayout.NORTH);
        pnlObs.add(scrollObs, BorderLayout.CENTER);
        cardBottom.add(pnlObs, BorderLayout.CENTER);

        main.add(cardBottom);
        content.add(main, BorderLayout.CENTER);

        // Buttons
        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 14));
        btnPanel.setBackground(Theme.BG_MAIN);
        btnPanel.setBorder(new EmptyBorder(0, 24, 12, 24));

        JButton btnVolver = UIHelper.createSecondaryButton("Volver");
        JButton btnDraft = UIHelper.createSecondaryButton("Guardar borrador");
        JButton btnEnviar = UIHelper.createPrimaryButton("Enviar");
        JButton btnDeleteDraft = UIHelper.createSecondaryButton("Eliminar borrador");

        btnVolver.addActionListener(e -> onVolver());
        btnDraft.addActionListener(e -> onSave(false));
        btnEnviar.addActionListener(e -> onConfirmSend());
        btnDeleteDraft.addActionListener(e -> onDeleteDraft());

        btnPanel.add(btnVolver);
        if (!isReadOnly) {
            if (!isNew && "BORRADOR".equals(status)) btnPanel.add(btnDeleteDraft);
            btnPanel.add(btnDraft);
            btnPanel.add(btnEnviar);
        }
        content.add(btnPanel, BorderLayout.SOUTH);

        setContentPane(content);
        setSize(880, 640);
        setLocationRelativeTo(owner);

        loadInitialData(partData);
    }

    private JPanel createFieldBox(String labelText, JComponent comp) {
        JPanel p = new JPanel(new BorderLayout(0, 4));
        p.setBackground(Theme.WHITE);
        JLabel l = UIHelper.createLabel(labelText);
        p.add(l, BorderLayout.NORTH);
        p.add(comp, BorderLayout.CENTER);
        return p;
    }

    private void setupYearMonthCombos() {
        int currentYear = LocalDate.now().getYear();
        for (int y = 2021; y <= currentYear; y++) {
            cmbYear.addItem(y);
        }
        cmbYear.setSelectedItem(currentYear);
        UIHelper.styleYearComboBox(cmbYear);
        UIHelper.styleYearComboBox(cmbMonth);

        updateMonthList();
        cmbYear.addActionListener(e -> updateMonthList(false));

        if (!canEditPeriod) {
            cmbYear.setEnabled(false);
            cmbMonth.setEnabled(false);
        }
    }

    private void updateMonthList() {
        updateMonthList(true);
    }

    private void updateMonthList(boolean selectLatestCompletedMonth) {
        if (!canEditPeriod) return;
        cmbMonth.removeAllItems();
        Object yearValue = cmbYear.getSelectedItem();
        if (!(yearValue instanceof Integer selectedYear)) return;
        int currentYear = LocalDate.now().getYear();
        int currentMonth = LocalDate.now().getMonthValue();

        int maxMonth = (selectedYear < currentYear) ? 12 : (selectedYear == currentYear ? currentMonth - 1 : 0);
        for (int m = 1; m <= maxMonth; m++) {
            cmbMonth.addItem(MONTH_NAMES[m - 1]);
        }
        cmbMonth.setSelectedIndex(-1);
        if (selectLatestCompletedMonth && maxMonth > 0) cmbMonth.setSelectedIndex(maxMonth - 1);
    }

    private void loadInitialData(Map<String, Object> partData) {
        if (isNew) {
            loadCenterProducts();
        } else {
            // Populate from partData
            int y = ((Number) partData.get("year")).intValue();
            int m = ((Number) partData.get("month")).intValue();
            cmbYear.setSelectedItem(y);
            if (m >= 1 && m <= 12 && !canEditPeriod) {
                cmbMonth.removeAllItems();
                cmbMonth.addItem(MONTH_NAMES[m - 1]);
                cmbMonth.setSelectedIndex(0);
            } else if (m >= 1 && m <= cmbMonth.getItemCount()) {
                cmbMonth.setSelectedIndex(m - 1);
            }

            Object water = partData.get("waterM3");
            txtWater.setText(water != null ? water.toString() : "");

            Object obs = partData.get("observations");
            txtObs.setText(obs != null ? obs.toString() : "");

            String returnComment = (String) partData.get("returnComment");
            if ("DEVUELTO".equals(status) && returnComment != null && !returnComment.isBlank()) {
                bannerDevolucion.showBanner(BannerPanel.Type.WARNING, "Comentario del especialista: " + returnComment);
            }

            List<?> lines = (List<?>) partData.get("lines");
            productLines.clear();
            tableModel.setRowCount(0);
            if (lines != null) {
                for (Object o : lines) {
                    Map<String, Object> line = (Map<String, Object>) o;
                    productLines.add(line);
                    Object qty = line.get("quantity");
                    Object val = line.get("value");
                    tableModel.addRow(new Object[]{
                        line.get("productName"),
                        line.get("unit"),
                        Theme.formatNumber(line.get("price"), 2),
                        qty != null ? qty.toString() : "",
                        Theme.formatNumber(val, 2)
                    });
                }
            }
        }
    }

    private void loadCenterProducts() {
        try {
            List<Map<String, Object>> prods = controller.productosDelCentro();
            productLines.clear();
            tableModel.setRowCount(0);
            if (prods != null) {
                for (Map<String, Object> p : prods) {
                    Map<String, Object> line = new HashMap<>();
                    line.put("productId", p.get("id"));
                    line.put("productName", p.get("name"));
                    line.put("unit", p.get("unit"));
                    line.put("price", p.get("price"));
                    productLines.add(line);

                    tableModel.addRow(new Object[]{
                        p.get("name"),
                        p.get("unit"),
                        Theme.formatNumber(p.get("price"), 2),
                        "",
                        "0,00"
                    });
                }
            }
        } catch (Exception ignored) {}
    }

    private void updateRowValue(int row) {
        Object qtyVal = tableModel.getValueAt(row, 3);
        Map<String, Object> line = productLines.get(row);
        BigDecimal price = new BigDecimal(line.get("price").toString());
        if (qtyVal == null || qtyVal.toString().isBlank()) {
            tableModel.setValueAt("0,00", row, 4);
            return;
        }
        try {
            BigDecimal qty = new BigDecimal(qtyVal.toString().replace(',', '.'));
            BigDecimal val = qty.multiply(price).setScale(2, java.math.RoundingMode.HALF_UP);
            tableModel.setValueAt(Theme.formatNumber(val, 2), row, 4);
        } catch (Exception e) {
            tableModel.setValueAt("—", row, 4);
        }
    }

    private void onConfirmSend() {
        if (validateFields(true)) {
            int y = (Integer) cmbYear.getSelectedItem();
            String mName = (String) cmbMonth.getSelectedItem();
            boolean confirm = ModalDialog.showConfirm(this, "¿Está seguro de que desea enviar el parte de " + mName + " de " + y + "? Una vez enviado no podrá modificarlo hasta que sea revisado.");
            if (confirm) {
                onSave(true);
            }
        }
    }

    private boolean validateFields(boolean isSubmit) {
        bannerError.hideBanner();
        List<LineaParteFormulario> lines = new ArrayList<>();
        for (int i = 0; i < tableModel.getRowCount(); i++) {
            Object productId = productLines.get(i).get("productId");
            Object quantity = tableModel.getValueAt(i, 3);
            lines.add(new LineaParteFormulario(((Number) productId).longValue(),
                String.valueOf(tableModel.getValueAt(i, 0)), quantity == null ? null : quantity.toString()));
        }
        String error = controller.validarParte(cmbMonth.getSelectedItem() != null, isSubmit,
            txtWater.getText(), lines, txtObs.getText());
        if (error != null) bannerError.showBanner(BannerPanel.Type.ERROR, error);
        return error == null;
    }

    private void onSave(boolean submit) {
        if (!validateFields(submit)) return;

        int y = (Integer) cmbYear.getSelectedItem();
        int m = monthNumber((String) cmbMonth.getSelectedItem());

        if (isNew && periodAlreadyExists(y, m)) return;

        String waterStr = txtWater.getText().trim();
        List<LineaParteFormulario> lines = new ArrayList<>();
        for (int i = 0; i < productLines.size(); i++) {
            Object productId = productLines.get(i).get("productId");
            Object qVal = tableModel.getValueAt(i, 3);
            String quantity = qVal == null || qVal.toString().isBlank() ? null : qVal.toString().replace(',', '.');
            lines.add(new LineaParteFormulario(((Number) productId).longValue(),
                String.valueOf(tableModel.getValueAt(i, 0)), quantity));
        }
        ParteFormulario form = new ParteFormulario(y, m, partId, version,
            waterStr.isEmpty() ? null : waterStr.replace(',', '.'), txtObs.getText().trim(), lines);

        try {
            controller.guardar(form, submit);
            savedOrSent = true;
            ModalDialog.showInfo(this, submit ? "Parte enviado correctamente." : "Borrador guardado.");
            dispose();
        } catch (ApiClient.NoConnectionException ex) {
            if (NoConnectionDialog.prompt(this, true)) {
                onSave(submit);
            }
        } catch (ApiClient.ApiException ex) {
            bannerError.showBanner(BannerPanel.Type.ERROR, ex.getMessage());
        }
    }

    private int monthNumber(String monthName) {
        for (int i = 0; i < MONTH_NAMES.length; i++) {
            if (MONTH_NAMES[i].equals(monthName)) return i + 1;
        }
        return 0;
    }

    private boolean periodAlreadyExists(int year, int month) {
        try {
            if (controller.existeParteEnPeriodo(year, month)) {
                ModalDialog.showWarning(this, "Ya existe un parte para " + MONTH_NAMES[month - 1]
                    + " de " + year + ". Selecciónelo en Mis partes para abrirlo.");
                return true;
            }
            return false;
        } catch (ApiClient.NoConnectionException ex) {
            if (NoConnectionDialog.prompt(this, true)) return periodAlreadyExists(year, month);
            return true;
        } catch (ApiClient.ApiException ex) {
            ModalDialog.showError(this, ex.getMessage());
            return true;
        }
    }

    private void onDeleteDraft() {
        if (partId == null || !"BORRADOR".equals(status)) return;
        if (!ModalDialog.showConfirm(this, "¿Desea eliminar este borrador? Esta acción no se puede deshacer.")) return;
        try {
            controller.eliminarBorrador(partId, version);
            savedOrSent = true;
            ModalDialog.showInfo(this, "Borrador eliminado correctamente.");
            dispose();
        } catch (ApiClient.NoConnectionException ex) {
            if (NoConnectionDialog.prompt(this, true)) onDeleteDraft();
        } catch (ApiClient.ApiException ex) {
            ModalDialog.showError(this, ex.getMessage());
        }
    }

    private void onVolver() {
        if (!isReadOnly && !savedOrSent) {
            boolean confirm = ModalDialog.showConfirm(this, "Hay cambios sin guardar. ¿Desea salir de todos modos?");
            if (!confirm) return;
        }
        dispose();
    }

    public boolean isSavedOrSent() { return savedOrSent; }
}
