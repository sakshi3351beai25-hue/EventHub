package com.eventhub.ui;

import com.eventhub.model.Event;
import com.eventhub.model.Registration;
import com.eventhub.service.EventService;
import com.eventhub.service.RegistrationService;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.List;

/** Register participants, view all registrations and cancel them. */
public class RegistrationPanel extends BasePage {

    private final EventService eventService;
    private final RegistrationService registrationService;

    private final JComboBox<Event> eventCombo = new JComboBox<>();
    private final JTextField nameField = Theme.textField("Full name");
    private final JTextField emailField = Theme.textField("name@college.edu");
    private final JTextField phoneField = Theme.textField("10-digit mobile number");
    private final JButton registerButton = Theme.primaryButton("Register");

    private final JComboBox<Event> filterCombo = new JComboBox<>();
    private final JButton cancelButton = Theme.dangerButton("Cancel Registration");

    private final DefaultTableModel model = Theme.readOnlyModel(new String[]{
            "Reference", "Participant", "Email", "Phone", "Event", "Status", "Queue #", "Registered On"});
    private final JTable table = Theme.table(model);

    // A fake "event" used as the first filter option
    private final Event allEventsOption = new Event(null, "All events", null, null, null, 0);
    private boolean loading = false;   // stops filter events firing while we refill the combo

    public RegistrationPanel(EventService eventService, RegistrationService registrationService) {
        super("Registrations", "Register participants · full events automatically use a waiting list");
        this.eventService = eventService;
        this.registrationService = registrationService;

        Theme.useStatusPills(table, 5);
        Theme.columnWidths(table, 95, 140, 220, 105, 180, 110, 85, 140);
        eventCombo.setPreferredSize(new Dimension(220, 36));
        filterCombo.setPreferredSize(new Dimension(240, 34));

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        actions.add(Theme.formLabel("Show"));
        actions.add(filterCombo);
        actions.add(cancelButton);

        JPanel body = new JPanel(new BorderLayout(0, 20));
        body.setOpaque(false);
        body.add(Theme.sectionCard("New registration",
                "Seats are confirmed while available, then participants join the waiting list (first come, first served)",
                null, buildForm()), BorderLayout.NORTH);
        body.add(Theme.sectionCard("All registrations", "Select a row to cancel it",
                actions, Theme.scroll(table)), BorderLayout.CENTER);
        add(body, BorderLayout.CENTER);

        registerButton.addActionListener(e -> registerParticipant());
        cancelButton.addActionListener(e -> cancelSelected());
        filterCombo.addActionListener(e -> {
            if (!loading) {
                loadTable();
            }
        });
    }

    /** One row of inputs: labels on top, fields below, button at the end. */
    private JPanel buildForm() {
        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        addColumn(form, 0, "Event", eventCombo, 1.4);
        addColumn(form, 1, "Participant name", nameField, 1);
        addColumn(form, 2, "Email", emailField, 1.2);
        addColumn(form, 3, "Phone", phoneField, 1);

        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 4;
        c.gridy = 1;
        c.fill = GridBagConstraints.VERTICAL;
        form.add(registerButton, c);
        return form;
    }

    private void addColumn(JPanel form, int column, String label, JComponent field, double weight) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = column;
        c.weightx = weight;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(0, 0, 6, 12);
        c.gridy = 0;
        form.add(Theme.formLabel(label), c);
        c.gridy = 1;
        c.insets = new Insets(0, 0, 0, 12);
        form.add(field, c);
    }

    // ---------------------------------------------------------------- DATA

    @Override
    public void refreshData() {
        try {
            registrationService.loadFromDatabase();
            loadEventCombos();
            loadTable();
        } catch (Exception e) {
            showError("Could not load registrations.\n" + e.getMessage());
        }
    }

    private void loadEventCombos() throws Exception {
        loading = true;
        String selectedEventId = selectedId(eventCombo);
        String selectedFilterId = selectedId(filterCombo);

        eventCombo.removeAllItems();
        filterCombo.removeAllItems();
        filterCombo.addItem(allEventsOption);
        for (Event event : eventService.getAllEvents()) {
            eventCombo.addItem(event);
            filterCombo.addItem(event);
        }
        reselect(eventCombo, selectedEventId);
        reselect(filterCombo, selectedFilterId);
        loading = false;
    }

    private String selectedId(JComboBox<Event> combo) {
        Event event = (Event) combo.getSelectedItem();
        return (event == null) ? null : event.getEventId();
    }

    /** Selects the item with this event ID again after the combo was refilled. */
    private void reselect(JComboBox<Event> combo, String eventId) {
        if (eventId == null) {
            return;
        }
        for (int i = 0; i < combo.getItemCount(); i++) {
            if (eventId.equals(combo.getItemAt(i).getEventId())) {
                combo.setSelectedIndex(i);
                return;
            }
        }
    }

    private void loadTable() {
        model.setRowCount(0);
        String filterId = selectedId(filterCombo);
        List<Registration> registrations = registrationService.getAllRegistrations();
        for (Registration reg : registrations) {
            if (filterId != null && !filterId.equals(reg.getEventId())) {
                continue;
            }
            int position = registrationService.getWaitingPosition(reg);
            model.addRow(new Object[]{
                    reg.getReferenceNo(), reg.getParticipant().getName(), reg.getParticipant().getEmail(),
                    reg.getParticipant().getPhone(), reg.getEventName(), reg.getStatusLabel(),
                    position > 0 ? "#" + position : "—", Theme.formatDateTime(reg.getRegisteredAt())});
        }
    }

    // ------------------------------------------------------------- ACTIONS

    private void registerParticipant() {
        Event event = (Event) eventCombo.getSelectedItem();
        if (event == null) {
            showError("Please create an event first.");
            return;
        }
        try {
            Registration reg = registrationService.register(event.getEventId(),
                    nameField.getText(), emailField.getText(), phoneField.getText());
            if (Registration.WAITING.equals(reg.getStatus())) {
                showInfo("Added to waiting list", event.getName() + " is full.\n"
                        + reg.getParticipant().getName() + " is #" + registrationService.getWaitingPosition(reg)
                        + " on the waiting list.\n\nReference number: " + reg.getReferenceNo());
            } else {
                showInfo("Registration confirmed", reg.getParticipant().getName()
                        + " is confirmed for " + event.getName() + ".\n\nReference number: " + reg.getReferenceNo());
            }
            nameField.setText("");
            emailField.setText("");
            phoneField.setText("");
            refreshData();
        } catch (Exception e) {
            showError(e.getMessage());
        }
    }

    private void cancelSelected() {
        int row = table.getSelectedRow();
        if (row < 0) {
            showError("Please select a registration in the table first.");
            return;
        }
        String reference = (String) model.getValueAt(table.convertRowIndexToModel(row), 0);
        if (!confirm("Cancel registration", "Cancel registration " + reference + "?")) {
            return;
        }
        try {
            String message = registrationService.cancelRegistration(reference);
            showInfo("Registration cancelled", message);
            refreshData();
        } catch (Exception e) {
            showError(e.getMessage());
        }
    }
}
