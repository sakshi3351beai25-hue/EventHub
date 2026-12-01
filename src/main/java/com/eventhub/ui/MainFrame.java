package com.eventhub.ui;

import com.eventhub.service.EventService;
import com.eventhub.service.RegistrationService;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.HashMap;

/**
 * Main window: navy sidebar on the left, pages on the right.
 * CardLayout shows one page at a time.
 */
public class MainFrame extends JFrame {

    private static final String[] PAGE_KEYS = {"dashboard", "events", "register", "checkin", "reports"};
    private static final String[] PAGE_TITLES = {"Dashboard", "Events", "Registrations", "Check-in", "Reports"};

    // Services are created once and shared by all pages
    private final EventService eventService;
    private final RegistrationService registrationService;

    private final CardLayout cardLayout = new CardLayout();
    private final JPanel content = new JPanel(cardLayout);
    private final HashMap<String, BasePage> pages = new HashMap<>();
    private final HashMap<String, NavItem> navItems = new HashMap<>();

    /** Normal start-up: creates the services that talk to MySQL. */
    public MainFrame() {
        this(new EventService());
    }

    private MainFrame(EventService eventService) {
        this(eventService, new RegistrationService(eventService));
    }

    /** Builds the window with the given services (also handy for testing). */
    public MainFrame(EventService eventService, RegistrationService registrationService) {
        super("EventHub – Event Registration & Check-in");
        this.eventService = eventService;
        this.registrationService = registrationService;
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1340, 840);
        setMinimumSize(new Dimension(1150, 720));
        setLocationRelativeTo(null);

        // macOS: let the sidebar extend under a transparent title bar (ignored on Windows/Linux)
        getRootPane().putClientProperty("apple.awt.fullWindowContent", true);
        getRootPane().putClientProperty("apple.awt.transparentTitleBar", true);
        getRootPane().putClientProperty("apple.awt.windowTitleVisible", false);

        addPage("dashboard", new DashboardPanel(eventService, registrationService));
        addPage("events", new EventsPanel(eventService, registrationService));
        addPage("register", new RegistrationPanel(eventService, registrationService));
        addPage("checkin", new CheckInPanel(registrationService));
        addPage("reports", new ReportsPanel(eventService, registrationService));

        JPanel root = new JPanel(new BorderLayout());
        root.add(buildSidebar(), BorderLayout.WEST);
        root.add(content, BorderLayout.CENTER);
        setContentPane(root);

        showPage("dashboard");
    }

    private void addPage(String key, BasePage page) {
        pages.put(key, page);
        content.add(page, key);
    }

    /** Highlights the menu item, reloads the page from the database and shows it. */
    public void showPage(String key) {
        for (String navKey : navItems.keySet()) {
            navItems.get(navKey).setActive(navKey.equals(key));
        }
        pages.get(key).refreshData();
        cardLayout.show(content, key);
    }

    // ---------------------------------------------------------------- SIDEBAR

    private JPanel buildSidebar() {
        JPanel sidebar = new JPanel();
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setBackground(Theme.SIDEBAR);
        sidebar.setPreferredSize(new Dimension(240, 0));
        // Extra top space on macOS so the window buttons don't overlap the logo
        int top = System.getProperty("os.name").toLowerCase().contains("mac") ? 44 : 22;
        sidebar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 0, 1, Theme.BORDER),   // hairline on the right
                new EmptyBorder(top, 14, 20, 14)));

        sidebar.add(buildBrand());
        sidebar.add(Box.createVerticalStrut(28));

        JLabel menuLabel = Theme.label("Menu", Font.BOLD, 13, Theme.MUTED);
        menuLabel.setBorder(new EmptyBorder(0, 12, 8, 0));
        sidebar.add(menuLabel);

        for (int i = 0; i < PAGE_KEYS.length; i++) {
            NavItem item = new NavItem(PAGE_KEYS[i], PAGE_TITLES[i]);
            navItems.put(PAGE_KEYS[i], item);
            sidebar.add(item);
            sidebar.add(Box.createVerticalStrut(2));
        }

        sidebar.add(Box.createVerticalGlue());
        sidebar.add(buildConnectionStatus());
        return sidebar;
    }

    private JPanel buildBrand() {
        JPanel brand = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        brand.setOpaque(false);
        brand.setAlignmentX(Component.LEFT_ALIGNMENT);
        brand.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));

        // App-icon style logo: blue rounded square with a white check mark
        JLabel logo = Theme.iconBadge("checkin", Theme.ACCENT);
        logo.setPreferredSize(new Dimension(38, 38));

        JPanel names = new JPanel();
        names.setOpaque(false);
        names.setLayout(new BoxLayout(names, BoxLayout.Y_AXIS));
        names.add(Theme.label("EventHub", Font.BOLD, 17, Theme.TEXT));
        names.add(Theme.label("Registration & Check-in", Font.PLAIN, 12, Theme.MUTED));

        brand.add(logo);
        brand.add(names);
        return brand;
    }

    private JPanel buildConnectionStatus() {
        JPanel status = new JPanel();
        status.setOpaque(false);
        status.setLayout(new BoxLayout(status, BoxLayout.Y_AXIS));
        status.setAlignmentX(Component.LEFT_ALIGNMENT);
        status.setBorder(new EmptyBorder(0, 12, 0, 0));
        JLabel connected = Theme.label("●  Connected to MySQL", Font.PLAIN, 12, Theme.TEXT);
        connected.setForeground(Theme.SUCCESS);
        status.add(connected);
        status.add(Theme.label("event_registration_db", Font.PLAIN, 11, Theme.MUTED));
        return status;
    }

    /** One clickable menu entry in the sidebar. */
    private class NavItem extends JPanel {
        private final Theme.NavIcon icon;
        private final JLabel label;
        private boolean active;
        private boolean hover;

        NavItem(final String key, String title) {
            super(new BorderLayout());
            setOpaque(false);
            setBorder(new EmptyBorder(9, 12, 9, 12));
            setAlignmentX(Component.LEFT_ALIGNMENT);
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

            icon = new Theme.NavIcon(key, Theme.ACCENT);   // iPadOS tints sidebar icons blue
            label = new JLabel(title, icon, SwingConstants.LEFT);
            label.setIconTextGap(12);
            label.setFont(Theme.font(Font.PLAIN, 14));
            label.setForeground(Theme.TEXT);
            add(label, BorderLayout.CENTER);

            addMouseListener(new MouseAdapter() {
                @Override
                public void mousePressed(MouseEvent e) {
                    showPage(key);
                }

                @Override
                public void mouseEntered(MouseEvent e) {
                    hover = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hover = false;
                    repaint();
                }
            });
        }

        void setActive(boolean active) {
            this.active = active;
            // Selected item: white text and icon on a blue pill
            icon.setColor(active ? Color.WHITE : Theme.ACCENT);
            label.setForeground(active ? Color.WHITE : Theme.TEXT);
            label.setFont(Theme.font(active ? Font.BOLD : Font.PLAIN, 14));
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (active || hover) {
                g2.setColor(active ? Theme.ACCENT : Theme.SIDEBAR_HOVER);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }
}
