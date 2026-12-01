package com.eventhub;

import com.eventhub.db.DatabaseConnection;
import com.eventhub.ui.MainFrame;
import com.eventhub.ui.Theme;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import java.sql.Connection;
import java.sql.SQLException;

/**
 * Entry point of the application.
 * 1. Applies the modern look and feel.
 * 2. Checks that MySQL is reachable.
 * 3. Opens the main window.
 */
public class Main {

    public static void main(String[] args) {
        Theme.installLookAndFeel();

        // Swing components must be created on the Event Dispatch Thread
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                if (canConnectToDatabase()) {
                    new MainFrame().setVisible(true);
                }
            }
        });
    }

    private static boolean canConnectToDatabase() {
        try (Connection connection = DatabaseConnection.getConnection()) {
            return connection != null;
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(null,
                    "Could not connect to MySQL.\n\n" + e.getMessage()
                            + "\n\nCheck that:\n"
                            + "  • MySQL server is running\n"
                            + "  • database.sql has been executed\n"
                            + "  • DB_USER / DB_PASSWORD are set correctly (see README)",
                    "Database connection failed", JOptionPane.ERROR_MESSAGE);
            System.exit(1);
            return false;
        }
    }
}
