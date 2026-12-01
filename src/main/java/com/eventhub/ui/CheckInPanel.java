package com.eventhub.ui;

import com.eventhub.model.Registration;
import com.eventhub.service.RegistrationService;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSeparator;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;

/** Check participants in and out using their registration reference number. */
public class CheckInPanel extends BasePage {

    private final RegistrationService registrationService;

    private final JTextField referenceField = Theme.textField("e.g. REG1001");
    private final JButton findButton = Theme.primaryButton("Find");
    private final JButton checkInButton = Theme.successButton("Check In");
    private final JButton checkOutButton = Theme.secondaryButton("Check Out");

    private final JLabel nameLabel = Theme.label("No participant selected", Font.BOLD, 22, Theme.TEXT);
    private final JLabel eventLabel = Theme.label("Enter a reference number and press Find", Font.PLAIN, 13, Theme.MUTED);
    private final Theme.PillLabel statusPill = new Theme.PillLabel();
    private final JLabel referenceValue = detailValue();
    private final JLabel emailValue = detailValue();
    private final JLabel checkInValue = detailValue();
    private final JLabel checkOutValue = detailValue();
    private final JLabel messageLabel = Theme.label(" ", Font.BOLD, 13, Theme.MUTED);

    private final DefaultTableModel model = Theme.readOnlyModel(new String[]{
            "Reference", "Participant", "Event", "Status", "Checked In", "Checked Out"});
    private final JTable table = Theme.table(model);

    private Registration current = null;   // registration shown in the lookup card

    public CheckInPanel(RegistrationService registrationService) {
        super("Check-in", "Find a participant by reference number, then check them in or out");
        this.registrationService = registrationService;

        Theme.useStatusPills(table, 3);
        Theme.columnWidths(table, 95, 150, 170, 110, 105, 105);

        JPanel lookupCard = Theme.sectionCard("Attendance desk", "Only confirmed participants can check in",
                null, buildLookup());
        lookupCard.setPreferredSize(new Dimension(370, 0));

        JPanel logCard = Theme.sectionCard("Attendance log", "Everyone who has checked in · click a row to open it",
                null, Theme.scroll(table));

        JPanel body = new JPanel(new BorderLayout(20, 0));
        body.setOpaque(false);
        body.add(lookupCard, BorderLayout.WEST);
        body.add(logCard, BorderLayout.CENTER);
        add(body, BorderLayout.CENTER);

        findButton.addActionListener(e -> findRegistration());
        referenceField.addActionListener(e -> findRegistration());   // Enter key
        checkInButton.addActionListener(e -> checkIn());
        checkOutButton.addActionListener(e -> checkOut());
        table.getSelectionModel().addListSelectionListener(e -> {
            int row = table.getSelectedRow();
            if (!e.getValueIsAdjusting() && row >= 0) {
                referenceField.setText((String) model.getValueAt(table.convertRowIndexToModel(row), 0));
                findRegistration();
            }
        });
        showRegistration(null);
    }

    private JLabel detailValue() {
        return Theme.label("—", Font.PLAIN, 13, Theme.TEXT);
    }

    private JPanel buildLookup() {
        JPanel panel = new JPanel();
        panel.setOpaque(false);
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));

        referenceField.setFont(Theme.font(Font.BOLD, 16));
        referenceField.setPreferredSize(new Dimension(200, 42));
        JPanel searchRow = new JPanel(new BorderLayout(8, 0));
        searchRow.setOpaque(false);
        searchRow.add(referenceField, BorderLayout.CENTER);
        searchRow.add(findButton, BorderLayout.EAST);
        searchRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));

        JPanel pillRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        pillRow.setOpaque(false);
        pillRow.add(statusPill);
        pillRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 26));

        JPanel details = new JPanel(new GridLayout(4, 2, 8, 10));
        details.setOpaque(false);
        details.add(Theme.formLabel("Reference"));
        details.add(referenceValue);
        details.add(Theme.formLabel("Email"));
        details.add(emailValue);
        details.add(Theme.formLabel("Checked in at"));
        details.add(checkInValue);
        details.add(Theme.formLabel("Checked out at"));
        details.add(checkOutValue);
        details.setMaximumSize(new Dimension(Integer.MAX_VALUE, 140));

        JPanel buttons = new JPanel(new GridLayout(1, 2, 8, 0));
        buttons.setOpaque(false);
        buttons.add(checkInButton);
        buttons.add(checkOutButton);
        buttons.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));

        JSeparator separator = new JSeparator();
        separator.setForeground(Theme.BORDER);
        separator.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));

        addLeft(panel, Theme.formLabel("Registration reference"));
        panel.add(Box.createVerticalStrut(6));
        addLeft(panel, searchRow);
        panel.add(Box.createVerticalStrut(22));
        addLeft(panel, separator);
        panel.add(Box.createVerticalStrut(20));
        addLeft(panel, nameLabel);
        panel.add(Box.createVerticalStrut(2));
        addLeft(panel, eventLabel);
        panel.add(Box.createVerticalStrut(12));
        addLeft(panel, pillRow);
        panel.add(Box.createVerticalStrut(18));
        addLeft(panel, details);
        panel.add(Box.createVerticalStrut(24));
        addLeft(panel, buttons);
        panel.add(Box.createVerticalStrut(14));
        addLeft(panel, messageLabel);
        panel.add(Box.createVerticalGlue());
        return panel;
    }

    private void addLeft(JPanel panel, javax.swing.JComponent component) {
        component.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(component);
    }

    // ---------------------------------------------------------------- DATA

    @Override
    public void refreshData() {
        try {
            registrationService.loadFromDatabase();
            loadAttendanceLog();
            if (current != null) {
                showRegistration(registrationService.findByReference(current.getReferenceNo()));
            }
        } catch (Exception e) {
            showError("Could not load attendance data.\n" + e.getMessage());
        }
    }

    private void loadAttendanceLog() {
        model.setRowCount(0);
        for (Registration reg : registrationService.getAllRegistrations()) {
            if (reg.getCheckInTime() != null) {
                model.addRow(new Object[]{reg.getReferenceNo(), reg.getParticipant().getName(),
                        reg.getEventName(), reg.getStatusLabel(),
                        Theme.formatShort(reg.getCheckInTime()), Theme.formatShort(reg.getCheckOutTime())});
            }
        }
    }

    /** Fills the lookup card and enables only the actions that are valid right now. */
    private void showRegistration(Registration reg) {
        current = reg;
        if (reg == null) {
            nameLabel.setText("No participant selected");
            eventLabel.setText("Enter a reference number and press Find");
            statusPill.setStatus("");
            referenceValue.setText("—");
            emailValue.setText("—");
            checkInValue.setText("—");
            checkOutValue.setText("—");
            checkInButton.setEnabled(false);
            checkOutButton.setEnabled(false);
            return;
        }
        nameLabel.setText(reg.getParticipant().getName());
        eventLabel.setText(reg.getEventName());
        statusPill.setStatus(reg.getStatusLabel());
        referenceValue.setText(reg.getReferenceNo());
        emailValue.setText(reg.getParticipant().getEmail());
        checkInValue.setText(Theme.formatDateTime(reg.getCheckInTime()));
        checkOutValue.setText(Theme.formatDateTime(reg.getCheckOutTime()));
        checkInButton.setEnabled(Registration.REGISTERED.equals(reg.getStatus()));
        checkOutButton.setEnabled(Registration.CHECKED_IN.equals(reg.getStatus()));
    }

    private void showMessage(String text, Color color) {
        messageLabel.setText("<html><body style='width:250px'>" + text + "</body></html>");
        messageLabel.setForeground(color);
    }

    /** Explains what can happen next for the current status. */
    private String statusHint(Registration reg) {
        switch (reg.getStatus()) {
            case Registration.REGISTERED:  return "Confirmed seat. Ready to check in.";
            case Registration.WAITING:     return "On the waiting list (#" + registrationService.getWaitingPosition(reg)
                    + "). Check-in opens once a seat is confirmed.";
            case Registration.CHECKED_IN:  return "Currently checked in. Ready to check out.";
            default:                       return "Attendance completed.";
        }
    }

    // ------------------------------------------------------------- ACTIONS

    private void findRegistration() {
        String reference = referenceField.getText().trim().toUpperCase();
        if (reference.isEmpty()) {
            showRegistration(null);
            showMessage("Please enter a reference number.", Theme.DANGER);
            return;
        }
        try {
            registrationService.loadFromDatabase();
            Registration reg = registrationService.findByReference(reference);
            showRegistration(reg);
            if (reg == null) {
                showMessage("No registration found for \"" + reference + "\".", Theme.DANGER);
            } else {
                showMessage(statusHint(reg), Theme.MUTED);
            }
        } catch (Exception e) {
            showError(e.getMessage());
        }
    }

    private void checkIn() {
        if (current == null) {
            return;
        }
        try {
            Registration reg = registrationService.checkIn(current.getReferenceNo());
            showRegistration(reg);
            showMessage(reg.getParticipant().getName() + " checked in successfully.", Theme.SUCCESS);
            loadAttendanceLog();
        } catch (Exception e) {
            showMessage(e.getMessage(), Theme.DANGER);
        }
    }

    private void checkOut() {
        if (current == null) {
            return;
        }
        try {
            Registration reg = registrationService.checkOut(current.getReferenceNo());
            showRegistration(reg);
            showMessage(reg.getParticipant().getName() + " checked out successfully.", Theme.SUCCESS);
            loadAttendanceLog();
        } catch (Exception e) {
            showMessage(e.getMessage(), Theme.DANGER);
        }
    }
}
