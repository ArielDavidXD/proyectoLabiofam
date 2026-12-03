package cu.labiofam.client.ui;

import cu.labiofam.client.service.ApiClient;
import cu.labiofam.client.controller.AutenticacionController;
import cu.labiofam.client.model.SesionUsuario;
import cu.labiofam.client.theme.Theme;
import cu.labiofam.client.ui.common.BannerPanel;
import cu.labiofam.client.ui.common.UIHelper;
import cu.labiofam.client.ui.views.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;

public class MainWindow extends JFrame {
    private final AutenticacionController authController = new AutenticacionController();
    private final CardLayout cardLayout = new CardLayout();
    private final JPanel contentCards = new JPanel(cardLayout);
    private final JPanel sidebarPanel = new JPanel();
    private final List<MenuItemPanel> menuItems = new ArrayList<>();
    private final BannerPanel bannerSummary = new BannerPanel();

    private final Runnable onLogout;

    // View references
    private MisPartesView misPartesView;
    private PartesRecibidosView partesRecibidosView;
    private ComparacionView comparacionView;
    private MetasPlanView metasPlanView;
    private CatalogosView catalogosView;
    private ReportesView reportesView;
    private NotificacionesView notificacionesView;
    private UsuariosView usuariosView;

    private MenuItemPanel notifMenuItem;

    public MainWindow(Runnable onLogout) {
        super("LABIOFAM – Gestión de Bioproductos");
        this.onLogout = onLogout;

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1024, 700));
        setSize(1366, 768);
        setLocationRelativeTo(null);
        setExtendedState(JFrame.MAXIMIZED_BOTH);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Theme.BG_MAIN);

        // 1. Top Bar (68px con franja amarilla de 4px)
        root.add(createTopBar(), BorderLayout.NORTH);

        // 2. Center: Sidebar (260px) + Content Area
        JPanel centerContainer = new JPanel(new BorderLayout());
        centerContainer.setBackground(Theme.BG_MAIN);

        setupSidebar();
        JScrollPane scrollSidebar = new JScrollPane(sidebarPanel);
        scrollSidebar.setPreferredSize(new Dimension(260, 600));
        scrollSidebar.setBorder(new MatteBorder(0, 0, 0, 1, Theme.GRAY_BORDER));
        scrollSidebar.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        centerContainer.add(scrollSidebar, BorderLayout.WEST);

        // Content Area (Summary banner at top + Cards)
        JPanel mainContent = new JPanel(new BorderLayout(0, 10));
        mainContent.setBackground(Theme.BG_MAIN);
        mainContent.setBorder(new EmptyBorder(12, 16, 12, 16));

        bannerSummary.setVisible(true);
        mainContent.add(bannerSummary, BorderLayout.NORTH);

        setupViews();
        mainContent.add(contentCards, BorderLayout.CENTER);

        centerContainer.add(mainContent, BorderLayout.CENTER);
        root.add(centerContainer, BorderLayout.CENTER);

        setContentPane(root);

        // Select initial menu option
        if (!menuItems.isEmpty()) {
            menuItems.get(0).select();
        }
        updateSummary();
    }

    private JPanel createTopBar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setPreferredSize(new Dimension(1366, 72)); // 68px + 4px stripe
        bar.setBackground(Theme.WHITE);

        // Main 68px row
        JPanel row = new JPanel(new BorderLayout());
        row.setPreferredSize(new Dimension(1366, 68));
        row.setBackground(Theme.WHITE);
        row.setBorder(new EmptyBorder(6, 24, 6, 24));

        // Left: Logo + System title
        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 16, 4));
        left.setBackground(Theme.WHITE);

        ImageIcon logoIcon = UIHelper.getLogoIcon(48);
        if (logoIcon != null) {
            left.add(new JLabel(logoIcon));
        }

        JLabel lblSystem = new JLabel("LABIOFAM – Gestión de Bioproductos");
        lblSystem.setFont(Theme.FONT_SYSTEM_NAME);
        lblSystem.setForeground(Theme.BLUE_PRIMARY);
        left.add(lblSystem);
        row.add(left, BorderLayout.WEST);

        // Right: User name, role/center, Logout button
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 16, 4));
        right.setBackground(Theme.WHITE);

        JPanel userInfo = new JPanel(new GridLayout(2, 1, 0, 2));
        userInfo.setBackground(Theme.WHITE);

        SesionUsuario session = authController.sesionActual();
        String fullName = session.nombreCompleto() != null ? session.nombreCompleto() : "Usuario";
        JLabel lblName = new JLabel(fullName);
        lblName.setFont(Theme.FONT_BOLD);
        lblName.setForeground(Theme.TEXT_PRIMARY);
        lblName.setHorizontalAlignment(SwingConstants.RIGHT);

        String role = session.rol();
        String displayRole = session.rolVisible();
        String centerName = session.centro();
        String roleDetails = (centerName != null && !centerName.isBlank()) ? displayRole + " · " + centerName : displayRole;

        JLabel lblRole = new JLabel(roleDetails);
        lblRole.setFont(Theme.FONT_HINT);
        lblRole.setForeground(Theme.TEXT_SECONDARY);
        lblRole.setHorizontalAlignment(SwingConstants.RIGHT);

        userInfo.add(lblName);
        userInfo.add(lblRole);
        right.add(userInfo);

        JButton btnLogout = UIHelper.createSecondaryButton("Cerrar sesión");
        btnLogout.setPreferredSize(new Dimension(132, 34));
        btnLogout.addActionListener(e -> {
            authController.cerrarSesion();
            dispose();
            if (onLogout != null) onLogout.run();
        });
        right.add(btnLogout);
        row.add(right, BorderLayout.EAST);

        // Bottom yellow stripe 4px
        JPanel stripe = new JPanel();
        stripe.setBackground(Theme.YELLOW_ACCENT);
        stripe.setPreferredSize(new Dimension(1366, 4));

        bar.add(row, BorderLayout.CENTER);
        bar.add(stripe, BorderLayout.SOUTH);
        return bar;
    }

    private void setupSidebar() {
        sidebarPanel.setLayout(new BoxLayout(sidebarPanel, BoxLayout.Y_AXIS));
        sidebarPanel.setBackground(Theme.BG_MAIN);
        sidebarPanel.setBorder(new EmptyBorder(16, 0, 16, 0));

        String role = authController.sesionActual().rol();
        if ("RESPONSABLE_CENTRO".equals(role)) {
            addMenuItem("Mis partes", "MIS_PARTES");
        } else if ("ESPECIALISTA_PRODUCCION".equals(role)) {
            addMenuItem("Partes recibidos", "PARTES_RECIBIDOS");
            addMenuItem("Comparación", "COMPARACION");
            addMenuItem("Metas del plan", "METAS_PLAN");
            addMenuItem("Catálogos", "CATALOGOS");
        } else if ("DIRECTIVO".equals(role)) {
            addMenuItem("Reportes", "REPORTES");
            notifMenuItem = addMenuItem("Notificaciones", "NOTIFICACIONES");
        } else if ("ADMINISTRADOR".equals(role)) {
            addMenuItem("Usuarios", "USUARIOS");
        }
    }

    private MenuItemPanel addMenuItem(String label, String cardName) {
        MenuItemPanel item = new MenuItemPanel(label, cardName);
        menuItems.add(item);
        sidebarPanel.add(item);
        sidebarPanel.add(Box.createVerticalStrut(2));
        return item;
    }

    private void setupViews() {
        String role = authController.sesionActual().rol();
        if ("RESPONSABLE_CENTRO".equals(role)) {
            misPartesView = new MisPartesView();
            contentCards.add(misPartesView, "MIS_PARTES");
        } else if ("ESPECIALISTA_PRODUCCION".equals(role)) {
            partesRecibidosView = new PartesRecibidosView();
            comparacionView = new ComparacionView();
            metasPlanView = new MetasPlanView();
            catalogosView = new CatalogosView();

            contentCards.add(partesRecibidosView, "PARTES_RECIBIDOS");
            contentCards.add(comparacionView, "COMPARACION");
            contentCards.add(metasPlanView, "METAS_PLAN");
            contentCards.add(catalogosView, "CATALOGOS");
        } else if ("DIRECTIVO".equals(role)) {
            reportesView = new ReportesView();
            notificacionesView = new NotificacionesView();
            notificacionesView.setOnNotificationReadListener(this::updateSummary);

            contentCards.add(reportesView, "REPORTES");
            contentCards.add(notificacionesView, "NOTIFICACIONES");
        } else if ("ADMINISTRADOR".equals(role)) {
            usuariosView = new UsuariosView();
            contentCards.add(usuariosView, "USUARIOS");
        }
    }

    public void updateSummary() {
        try {
            Map<String, Object> resp = authController.resumenPendiente();
            if (resp != null) {
                String summary = (String) resp.get("summary");
                if (summary != null && !summary.isBlank()) {
                    bannerSummary.showBanner(BannerPanel.Type.INFO, summary);
                } else {
                    bannerSummary.hideBanner();
                }

                Object unread = resp.get("unreadNotifications");
                if (unread != null && notifMenuItem != null) {
                    int count = ((Number) unread).intValue();
                    notifMenuItem.setUnreadBadge(count);
                }
            }
        } catch (Exception ignored) {}
    }

    private class MenuItemPanel extends JPanel {
        private final String baseTitle;
        private final String cardName;
        private final JLabel lblText;
        private boolean isSelected = false;

        MenuItemPanel(String title, String cardName) {
            this.baseTitle = title;
            this.cardName = cardName;
            setLayout(new BorderLayout());
            setBackground(Theme.BG_MAIN);
            setPreferredSize(new Dimension(258, 44));
            setMaximumSize(new Dimension(258, 44));
            setCursor(new Cursor(Cursor.HAND_CURSOR));

            lblText = new JLabel(title);
            lblText.setFont(Theme.FONT_REGULAR);
            lblText.setForeground(Theme.TEXT_PRIMARY);
            lblText.setBorder(new EmptyBorder(0, 24, 0, 16));
            add(lblText, BorderLayout.CENTER);

            addMouseListener(new MouseAdapter() {
                @Override public void mouseClicked(MouseEvent e) { select(); }
                @Override public void mouseEntered(MouseEvent e) {
                    if (!isSelected) setBackground(new Color(0xEE, 0xEE, 0xF5));
                }
                @Override public void mouseExited(MouseEvent e) {
                    if (!isSelected) setBackground(Theme.BG_MAIN);
                }
            });
        }

        void setUnreadBadge(int count) {
            if (count > 0) lblText.setText(baseTitle + " (" + count + ")");
            else lblText.setText(baseTitle);
        }

        void select() {
            for (MenuItemPanel item : menuItems) item.setSelected(false);
            setSelected(true);
            cardLayout.show(contentCards, cardName);

            // Trigger load data
            if ("MIS_PARTES".equals(cardName) && misPartesView != null) misPartesView.loadData();
            if ("PARTES_RECIBIDOS".equals(cardName) && partesRecibidosView != null) partesRecibidosView.loadData();
            if ("COMPARACION".equals(cardName) && comparacionView != null) comparacionView.loadData();
            if ("METAS_PLAN".equals(cardName) && metasPlanView != null) metasPlanView.loadData();
            if ("CATALOGOS".equals(cardName) && catalogosView != null) catalogosView.loadData();
            if ("REPORTES".equals(cardName) && reportesView != null) reportesView.loadData();
            if ("NOTIFICACIONES".equals(cardName) && notificacionesView != null) notificacionesView.loadData();
            if ("USUARIOS".equals(cardName) && usuariosView != null) usuariosView.loadData();

            updateSummary();
        }

        void setSelected(boolean sel) {
            this.isSelected = sel;
            if (sel) {
                setBackground(Theme.LIGHT_YELLOW);
                setBorder(new MatteBorder(0, 4, 0, 0, Theme.YELLOW_ACCENT));
                lblText.setFont(Theme.FONT_BOLD);
                lblText.setForeground(Theme.TEXT_PRIMARY);
            } else {
                setBackground(Theme.BG_MAIN);
                setBorder(null);
                lblText.setFont(Theme.FONT_REGULAR);
                lblText.setForeground(Theme.TEXT_PRIMARY);
            }
        }
    }
}
