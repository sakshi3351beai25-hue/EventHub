package com.eventhub.ui;

import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Font;

/**
 * Parent class of every screen (inheritance).
 * Gives each page the same header and padding, plus simple dialog helpers.
 * Each child page must implement refreshData() to reload from the database.
 */
public abstract class BasePage extends JPanel {

    protected BasePage(String title, String subtitle) {
        setLayout(new BorderLayout(0, 20));
        setBackground(Theme.BACKGROUND);
        setBorder(new EmptyBorder(28, 32, 28, 32));

        JPanel header = new JPanel();
        header.setOpaque(false);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(Theme.displayFont(30));   // iOS-style large title
        titleLabel.setForeground(Theme.TEXT);
        header.add(titleLabel);
        header.add(Theme.label(subtitle, Font.PLAIN, 13, Theme.MUTED));
        add(header, BorderLayout.NORTH);
    }

    /** Reloads the page's data from MySQL. Called every time the page is opened. */
    public abstract void refreshData();

    protected void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Please check", JOptionPane.WARNING_MESSAGE);
    }

    protected void showInfo(String title, String message) {
        JOptionPane.showMessageDialog(this, message, title, JOptionPane.INFORMATION_MESSAGE);
    }

    protected boolean confirm(String title, String message) {
        int answer = JOptionPane.showConfirmDialog(this, message, title,
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        return answer == JOptionPane.YES_OPTION;
    }
}
