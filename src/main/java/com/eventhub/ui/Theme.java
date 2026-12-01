package com.eventhub.ui;

import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SpinnerDateModel;
import javax.swing.SwingConstants;
import javax.swing.UIManager;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableCellRenderer;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.LayoutManager;
import java.awt.RenderingHints;
import java.awt.font.TextAttribute;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

/**
 * One place for all colours, fonts and reusable UI pieces,
 * so every screen looks consistent.
 */
public class Theme {

    // ----- Colour palette, based on Apple's iOS system colours
    public static final Color BACKGROUND = new Color(0xF2F2F7);   // iOS "grouped background"
    public static final Color SIDEBAR = new Color(0xEAEAEF);      // slightly heavier than the content area
    public static final Color SIDEBAR_HOVER = new Color(0xDEDEE3);
    public static final Color SURFACE = Color.WHITE;              // cards
    public static final Color FIELD = new Color(0xF2F2F7);        // filled text fields
    public static final Color BORDER = new Color(0xE5E5EA);       // hairline separators
    public static final Color TEXT = new Color(0x1C1C1E);         // primary label
    public static final Color MUTED = new Color(0x6E6E73);        // secondary label
    public static final Color ACCENT = new Color(0x007AFF);       // system blue
    public static final Color SELECTION = new Color(0xEBEBF0);    // selected table row

    // Text-safe versions of iOS green / orange / red / gray (readable on white)
    public static final Color SUCCESS = new Color(0x248A3D);
    public static final Color WARNING = new Color(0xC93400);
    public static final Color DANGER = new Color(0xD70015);
    public static final Color SLATE = new Color(0x6C6C70);

    // Bright fills for icon squares and status pills (like the iOS Settings app)
    public static final Color GREEN_FILL = new Color(0x34C759);
    public static final Color ORANGE_FILL = new Color(0xFF9500);
    public static final Color INDIGO_FILL = new Color(0x5856D6);
    public static final Color TEAL_FILL = new Color(0x30B0C7);
    public static final Color GRAY_FILL = new Color(0x8E8E93);

    private static final DateTimeFormatter SHORT_DATE_TIME = DateTimeFormatter.ofPattern("dd MMM, HH:mm");
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm");

    /** Uses FlatLaf if it is on the classpath, otherwise the system look and feel. */
    public static void installLookAndFeel() {
        try {
            UIManager.setLookAndFeel("com.formdev.flatlaf.FlatLightLaf");
        } catch (Exception flatLafMissing) {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
                // keep the default Swing look and feel
            }
        }
        // iOS-style rounded corners, filled fields and plain list headers (FlatLaf keys)
        UIManager.put("Button.arc", 12);
        UIManager.put("Component.arc", 10);
        UIManager.put("TextComponent.arc", 10);
        UIManager.put("Component.focusWidth", 2);
        UIManager.put("Component.focusColor", tint(ACCENT, 70));
        UIManager.put("Component.focusedBorderColor", ACCENT);
        UIManager.put("Component.borderColor", FIELD);
        UIManager.put("Component.disabledBorderColor", FIELD);
        UIManager.put("TextField.background", FIELD);
        UIManager.put("FormattedTextField.background", FIELD);
        UIManager.put("Spinner.background", FIELD);
        UIManager.put("Spinner.buttonBackground", FIELD);
        UIManager.put("Spinner.buttonSeparatorColor", FIELD);
        UIManager.put("ComboBox.background", FIELD);
        UIManager.put("ComboBox.buttonBackground", FIELD);
        UIManager.put("ComboBox.buttonEditableBackground", FIELD);
        UIManager.put("ComboBox.buttonSeparatorColor", FIELD);
        UIManager.put("ScrollBar.thumbArc", 999);
        UIManager.put("ScrollBar.thumbInsets", new Insets(2, 2, 2, 2));
        UIManager.put("ScrollBar.width", 10);
        UIManager.put("TableHeader.height", 34);
        UIManager.put("TableHeader.cellMargins", new Insets(2, 12, 2, 12));
        UIManager.put("TableHeader.background", SURFACE);
        UIManager.put("TableHeader.separatorColor", SURFACE);
        UIManager.put("TableHeader.bottomSeparatorColor", BORDER);
        UIManager.put("Table.cellFocusColor", SELECTION);
        UIManager.put("Table.selectionInactiveBackground", SELECTION);
        UIManager.put("Table.selectionInactiveForeground", TEXT);
    }

    public static Font font(int style, int size) {
        Font base = UIManager.getFont("Label.font");
        if (base == null) {
            base = new Font(Font.SANS_SERIF, Font.PLAIN, 13);
        }
        return base.deriveFont(style, (float) size);
    }

    /** Bold display font with slightly tighter letter spacing, like iOS large titles. */
    public static Font displayFont(int size) {
        Map<TextAttribute, Object> attributes = new HashMap<>();
        attributes.put(TextAttribute.TRACKING, -0.02f);
        return font(Font.BOLD, size).deriveFont(attributes);
    }

    /** Mixes a colour with white. amount 0.12 = 12% colour, 88% white (used for tinted buttons). */
    public static Color mixWithWhite(Color color, double amount) {
        int r = (int) (255 - (255 - color.getRed()) * amount);
        int g = (int) (255 - (255 - color.getGreen()) * amount);
        int b = (int) (255 - (255 - color.getBlue()) * amount);
        return new Color(r, g, b);
    }

    /** Compact form without the year, e.g. "20 Nov, 17:05" (used in the attendance log). */
    public static String formatShort(LocalDateTime dateTime) {
        return (dateTime == null) ? "—" : dateTime.format(SHORT_DATE_TIME);
    }

    public static String formatDateTime(LocalDateTime dateTime) {
        return (dateTime == null) ? "—" : dateTime.format(DATE_TIME);
    }

    // ----------------------------------------------------------- LABELS

    public static JLabel label(String text, int style, int size, Color color) {
        JLabel label = new JLabel(text);
        label.setFont(font(style, size));
        label.setForeground(color);
        return label;
    }

    public static JLabel formLabel(String text) {
        return label(text, Font.PLAIN, 13, MUTED);
    }

    // ---------------------------------------------------------- BUTTONS

    private static JButton button(String text, Color background, Color foreground) {
        JButton button = new JButton(text);
        button.setBackground(background);
        button.setForeground(foreground);
        button.setFont(font(Font.BOLD, 13));
        button.setFocusPainted(false);
        button.setBorderPainted(false);
        button.setMargin(new Insets(8, 18, 8, 18));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return button;
    }

    /** Filled blue button for the main action on a screen. */
    public static JButton primaryButton(String text) {
        return button(text, ACCENT, Color.WHITE);
    }

    /** Filled green button (used for Check In). */
    public static JButton successButton(String text) {
        return button(text, SUCCESS, Color.WHITE);
    }

    /** iOS "tinted" destructive button: light red background, red text. */
    public static JButton dangerButton(String text) {
        return button(text, mixWithWhite(DANGER, 0.10), DANGER);
    }

    /** iOS "tinted" button: light blue background, blue text. */
    public static JButton secondaryButton(String text) {
        return button(text, mixWithWhite(ACCENT, 0.12), ACCENT);
    }

    // ----------------------------------------------------------- INPUTS

    public static JTextField textField(String placeholder) {
        JTextField field = new JTextField();
        field.putClientProperty("JTextField.placeholderText", placeholder);   // FlatLaf placeholder
        field.setFont(font(Font.PLAIN, 13));
        field.setPreferredSize(new Dimension(160, 36));
        return field;
    }

    /** Spinner for choosing a date and time without typing errors. */
    public static JSpinner dateTimeSpinner() {
        JSpinner spinner = new JSpinner(new SpinnerDateModel());
        spinner.setEditor(new JSpinner.DateEditor(spinner, "dd MMM yyyy   HH:mm"));
        spinner.setPreferredSize(new Dimension(160, 36));
        return spinner;
    }

    public static LocalDateTime getDateTime(JSpinner spinner) {
        Date date = (Date) spinner.getValue();
        return LocalDateTime.ofInstant(date.toInstant(), ZoneId.systemDefault()).withSecond(0).withNano(0);
    }

    public static void setDateTime(JSpinner spinner, LocalDateTime dateTime) {
        spinner.setValue(Date.from(dateTime.atZone(ZoneId.systemDefault()).toInstant()));
    }

    // ----------------------------------------------------------- TABLES

    /** A table model whose cells cannot be edited by the user. */
    public static DefaultTableModel readOnlyModel(String[] columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }

            @Override
            public Class<?> getColumnClass(int column) {
                // Lets numbers sort as numbers when a header is clicked
                if (getRowCount() > 0 && getValueAt(0, column) != null) {
                    return getValueAt(0, column).getClass();
                }
                return Object.class;
            }
        };
    }

    public static JTable table(DefaultTableModel model) {
        JTable table = new JTable(model);
        table.setRowHeight(44);   // standard iOS list row height
        table.setFont(font(Font.PLAIN, 13));
        table.setForeground(TEXT);
        table.setShowVerticalLines(false);
        table.setShowHorizontalLines(true);
        table.setGridColor(BORDER);
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setSelectionBackground(SELECTION);
        table.setSelectionForeground(TEXT);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setFillsViewportHeight(true);
        table.setAutoCreateRowSorter(true);

        DefaultTableCellRenderer padded = new PaddedRenderer();
        table.setDefaultRenderer(Object.class, padded);
        table.setDefaultRenderer(Number.class, padded);
        table.setDefaultRenderer(Integer.class, padded);

        JTableHeader header = table.getTableHeader();
        header.setFont(font(Font.BOLD, 12));
        header.setForeground(MUTED);
        header.setBackground(SURFACE);
        header.setReorderingAllowed(false);
        header.setDefaultRenderer(new LeftHeaderRenderer(header.getDefaultRenderer()));
        return table;
    }

    /** Sets the preferred width of each column, in order. Wider columns show more text. */
    public static void columnWidths(JTable table, int... widths) {
        for (int i = 0; i < widths.length; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
            // Short columns (IDs, dates, statuses, numbers) never shrink, so the long text columns give way
            if (widths[i] <= 140) {
                table.getColumnModel().getColumn(i).setMinWidth(widths[i]);
            }
        }
    }

    /** Shows the given column as coloured status pills. */
    public static void useStatusPills(JTable table, int column) {
        table.getColumnModel().getColumn(column).setCellRenderer(new StatusRenderer());
    }

    public static JScrollPane scroll(JComponent component) {
        JScrollPane scroll = new JScrollPane(component);
        scroll.setBorder(BorderFactory.createEmptyBorder());   // the card already frames the list
        scroll.getViewport().setBackground(SURFACE);
        return scroll;
    }

    /** Status text -> colour. */
    public static Color statusColor(String status) {
        switch (status) {
            case "Registered":  return ACCENT;
            case "Checked In":
            case "Open":        return SUCCESS;
            case "Waiting":     return WARNING;
            case "Checked Out":
            case "Closed":      return SLATE;
            default:            return MUTED;
        }
    }

    /** Status text -> bright fill colour used behind the pill text. */
    public static Color statusFill(String status) {
        switch (status) {
            case "Registered":  return ACCENT;
            case "Checked In":
            case "Open":        return GREEN_FILL;
            case "Waiting":     return ORANGE_FILL;
            default:            return GRAY_FILL;
        }
    }

    // ------------------------------------------------------------ CARDS

    /** White card with rounded corners and padding. */
    public static RoundedPanel card(LayoutManager layout) {
        RoundedPanel panel = new RoundedPanel(layout, 20);
        panel.setBorder(new EmptyBorder(20, 20, 16, 20));
        return panel;
    }

    /** Card with a title, a subtitle, optional actions on the right and a body. */
    public static RoundedPanel sectionCard(String title, String subtitle, JComponent actions, JComponent body) {
        RoundedPanel card = card(new BorderLayout(0, 14));

        JPanel titles = new JPanel();
        titles.setOpaque(false);
        titles.setLayout(new javax.swing.BoxLayout(titles, javax.swing.BoxLayout.Y_AXIS));
        titles.add(label(title, Font.BOLD, 17, TEXT));
        if (subtitle != null) {
            titles.add(javax.swing.Box.createVerticalStrut(2));
            titles.add(label(subtitle, Font.PLAIN, 13, MUTED));
        }

        JPanel header = new JPanel(new BorderLayout(12, 0));
        header.setOpaque(false);
        header.add(titles, BorderLayout.CENTER);
        if (actions != null) {
            header.add(actions, BorderLayout.EAST);
        }
        card.add(header, BorderLayout.NORTH);
        card.add(body, BorderLayout.CENTER);
        return card;
    }

    /** Solid coloured rounded square with a white icon, like icons in the iOS Settings app. */
    public static JLabel iconBadge(String iconType, final Color color) {
        JLabel badge = new JLabel(new NavIcon(iconType, Color.WHITE), SwingConstants.CENTER) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(color);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        badge.setPreferredSize(new Dimension(34, 34));
        badge.setMaximumSize(new Dimension(34, 34));
        return badge;
    }

    public static Color tint(Color color, int alpha) {
        return new Color(color.getRed(), color.getGreen(), color.getBlue(), alpha);
    }

    // ================================================== CUSTOM COMPONENTS

    /** JPanel that paints a rounded background and a thin border. */
    public static class RoundedPanel extends JPanel {
        private final int arc;
        private Color borderColor = null;   // iOS cards have no outline

        public RoundedPanel(LayoutManager layout, int arc) {
            super(layout);
            this.arc = arc;
            setOpaque(false);
            setBackground(SURFACE);
        }

        public void setBorderColor(Color borderColor) {
            this.borderColor = borderColor;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(getBackground());
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arc, arc);
            if (borderColor != null) {
                g2.setColor(borderColor);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arc, arc);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /** A small coloured "pill" label used to show statuses. */
    public static class PillLabel extends JLabel {
        public PillLabel() {
            setOpaque(false);
            setFont(font(Font.BOLD, 12));
            setBorder(new EmptyBorder(3, 10, 3, 10));
        }

        private Color fill = GRAY_FILL;

        public void setStatus(String status) {
            setText(status);
            setForeground(statusColor(status));
            fill = statusFill(status);
            setVisible(!status.isEmpty());
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(tint(fill, 36));
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight());
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /** Table cell renderer that draws the cell value as a status pill. */
    private static class StatusRenderer extends DefaultTableCellRenderer {
        private final JPanel wrapper = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 10));
        private final PillLabel pill = new PillLabel();

        StatusRenderer() {
            wrapper.add(pill);
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                                                       boolean focused, int row, int column) {
            wrapper.setBackground(selected ? table.getSelectionBackground() : table.getBackground());
            pill.setStatus(value == null ? "" : value.toString());
            return wrapper;
        }
    }

    /** Default renderer with left/right padding inside each cell. */
    private static class PaddedRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                                                       boolean focused, int row, int column) {
            super.getTableCellRendererComponent(table, value, selected, false, row, column);
            setBorder(new EmptyBorder(0, 12, 0, 12));
            setHorizontalAlignment(SwingConstants.LEFT);
            // Tooltip shows the full text when a cell is too narrow
            setToolTipText(value == null ? null : value.toString());
            return this;
        }
    }

    /** Wraps the look-and-feel header renderer so header text lines up with the cells. */
    private static class LeftHeaderRenderer implements TableCellRenderer {
        private final TableCellRenderer base;

        LeftHeaderRenderer(TableCellRenderer base) {
            this.base = base;
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                                                       boolean focused, int row, int column) {
            Component c = base.getTableCellRendererComponent(table, value, selected, focused, row, column);
            if (c instanceof JLabel) {
                ((JLabel) c).setHorizontalAlignment(SwingConstants.LEFT);
            }
            return c;
        }
    }

    /** Simple line icons drawn with Java2D (no image files needed). */
    public static class NavIcon implements Icon {
        private final String type;
        private Color color;

        public NavIcon(String type, Color color) {
            this.type = type;
            this.color = color;
        }

        public void setColor(Color color) {
            this.color = color;
        }

        @Override
        public int getIconWidth() { return 18; }

        @Override
        public int getIconHeight() { return 18; }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(color);
            g2.setStroke(new BasicStroke(1.7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.translate(x, y);
            switch (type) {
                case "dashboard":
                    g2.drawRoundRect(2, 2, 6, 6, 2, 2);
                    g2.drawRoundRect(10, 2, 6, 6, 2, 2);
                    g2.drawRoundRect(2, 10, 6, 6, 2, 2);
                    g2.drawRoundRect(10, 10, 6, 6, 2, 2);
                    break;
                case "events":
                    g2.drawRoundRect(2, 3, 14, 13, 3, 3);
                    g2.drawLine(2, 7, 16, 7);
                    g2.drawLine(6, 1, 6, 4);
                    g2.drawLine(12, 1, 12, 4);
                    break;
                case "register":
                    g2.drawOval(3, 2, 7, 7);
                    g2.drawArc(0, 11, 13, 10, 0, 180);
                    g2.drawLine(15, 5, 15, 11);
                    g2.drawLine(12, 8, 18, 8);
                    break;
                case "checkin":
                    g2.drawOval(1, 1, 16, 16);
                    g2.drawLine(5, 9, 8, 12);
                    g2.drawLine(8, 12, 13, 6);
                    break;
                case "waiting":
                    g2.drawOval(1, 1, 16, 16);
                    g2.drawLine(9, 5, 9, 9);
                    g2.drawLine(9, 9, 12, 11);
                    break;
                case "reports":
                    g2.drawLine(4, 15, 4, 9);
                    g2.drawLine(9, 15, 9, 3);
                    g2.drawLine(14, 15, 14, 7);
                    g2.drawLine(1, 17, 17, 17);
                    break;
                default:
                    g2.drawOval(3, 3, 12, 12);
            }
            g2.dispose();
        }
    }
}
