package com.eventhub.ui;

import com.eventhub.model.Event;
import com.eventhub.service.EventService;
import com.eventhub.service.RegistrationService;

import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.time.LocalDateTime;

/** Event management screen: create, view, update and delete events. */
public class EventsPanel extends BasePage {

    private final EventService eventService;
    private final RegistrationService registrationService;

    private final JLabel idValue = Theme.label("", Font.BOLD, 14, Theme.TEXT);
    private final JTextField nameField = Theme.textField("e.g. Tech Symposium 2027");
    private final JSpinner dateSpinner = Theme.dateTimeSpinner();
    private final JTextField venueField = Theme.textField("e.g. Main Auditorium");
    private final JSpinner deadlineSpinner = Theme.dateTimeSpinner();
    private final JSpinner capacitySpinner = new JSpinner(new SpinnerNumberModel(50, 1, 10000, 1));

    private final JButton addButton = Theme.primaryButton("Add Event");
    private final JButton updateButton = Theme.secondaryButton("Update");
    private final JButton deleteButton = Theme.dangerButton("Delete");
    private final JButton clearButton = Theme.secondaryButton("Clear");

    private final DefaultTableModel model = Theme.readOnlyModel(new String[]{
            "ID", "Event Name", "Date & Time", "Venue", "Reg. Deadline", "Capacity", "Registration"});
    private final JTable table = Theme.table(model);

    private String selectedEventId = null;   // null means "creating a new event"

    public EventsPanel(EventService eventService, RegistrationService registrationService) {
        super("Events", "Create and manage events, venues, deadlines and capacity");
        this.eventService = eventService;
        this.registrationService = registrationService;

        capacitySpinner.setPreferredSize(new Dimension(120, 36));
        Theme.useStatusPills(table, 6);
        Theme.columnWidths(table, 80, 230, 140, 180, 140, 75, 105);

        // Buttons sit in the card header, the form fills the card body
        JPanel buttons = new JPanel(new GridLayout(1, 4, 8, 0));
        buttons.setOpaque(false);
        buttons.add(addButton);
        buttons.add(updateButton);
        buttons.add(deleteButton);
        buttons.add(clearButton);

        JPanel body = new JPanel(new BorderLayout(0, 20));
        body.setOpaque(false);
        body.add(Theme.sectionCard("Event details", "Select a row to edit it, or fill the form to add a new event",
                buttons, buildForm()), BorderLayout.NORTH);
        body.add(Theme.sectionCard("All events", "Sorted by event date · click a header to sort",
                null, Theme.scroll(table)), BorderLayout.CENTER);
        add(body, BorderLayout.CENTER);

        addButton.addActionListener(e -> addEvent());
        updateButton.addActionListener(e -> updateEvent());
        deleteButton.addActionListener(e -> deleteEvent());
        clearButton.addActionListener(e -> clearForm());
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                loadSelectedEvent();
            }
        });
    }

    /** Two rows of fields: labels on top, inputs below (same style as the Registrations page). */
    private JPanel buildForm() {
        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        addField(form, 0, 0, "Event name", nameField, 2);
        addField(form, 1, 0, "Venue", venueField, 1.5);
        addField(form, 2, 0, "Capacity (seats)", capacitySpinner, 0.6);
        addField(form, 0, 1, "Date & time", dateSpinner, 2);
        addField(form, 1, 1, "Registration deadline", deadlineSpinner, 1.5);
        addField(form, 2, 1, "Event ID", idValue, 0.6);
        return form;
    }

    /** Places a label and its input in the given grid column and row. */
    private void addField(JPanel form, int column, int row, String labelText, JComponent field, double weight) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = column;
        c.weightx = weight;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.gridy = row * 2;
        c.insets = new Insets(row == 0 ? 0 : 14, 0, 6, column == 2 ? 0 : 16);
        form.add(Theme.formLabel(labelText), c);
        c.gridy = row * 2 + 1;
        c.insets = new Insets(0, 0, 0, column == 2 ? 0 : 16);
        form.add(field, c);
    }

    // ---------------------------------------------------------------- DATA

    @Override
    public void refreshData() {
        try {
            model.setRowCount(0);
            for (Event event : eventService.getAllEvents()) {
                model.addRow(new Object[]{
                        event.getEventId(), event.getName(),
                        Theme.formatDateTime(event.getEventDateTime()), event.getVenue(),
                        Theme.formatDateTime(event.getRegistrationDeadline()), event.getCapacity(),
                        event.isRegistrationOpen() ? "Open" : "Closed"});
            }
            clearForm();
        } catch (Exception e) {
            showError("Could not load events.\n" + e.getMessage());
        }
    }

    private void loadSelectedEvent() {
        int row = table.getSelectedRow();
        if (row < 0) {
            return;
        }
        String eventId = (String) model.getValueAt(table.convertRowIndexToModel(row), 0);
        try {
            Event event = eventService.findById(eventId);
            if (event == null) {
                return;
            }
            selectedEventId = event.getEventId();
            idValue.setText(event.getEventId());
            nameField.setText(event.getName());
            Theme.setDateTime(dateSpinner, event.getEventDateTime());
            venueField.setText(event.getVenue());
            Theme.setDateTime(deadlineSpinner, event.getRegistrationDeadline());
            capacitySpinner.setValue(event.getCapacity());
            setEditMode(true);
        } catch (Exception e) {
            showError("Could not load the event.\n" + e.getMessage());
        }
    }

    private void clearForm() {
        selectedEventId = null;
        table.clearSelection();
        idValue.setText("Auto-generated");
        nameField.setText("");
        venueField.setText("");
        LocalDateTime nextWeek = LocalDateTime.now().plusDays(7).withHour(10).withMinute(0);
        Theme.setDateTime(dateSpinner, nextWeek);
        Theme.setDateTime(deadlineSpinner, nextWeek.minusDays(2).withHour(23).withMinute(59));
        capacitySpinner.setValue(50);
        setEditMode(false);
    }

    private void setEditMode(boolean editing) {
        addButton.setEnabled(!editing);
        updateButton.setEnabled(editing);
        deleteButton.setEnabled(editing);
    }

    /** Builds an Event object from what the user typed. */
    private Event readForm() {
        return new Event(selectedEventId, nameField.getText().trim(), Theme.getDateTime(dateSpinner),
                venueField.getText().trim(), Theme.getDateTime(deadlineSpinner), (Integer) capacitySpinner.getValue());
    }

    // ------------------------------------------------------------- ACTIONS

    private void addEvent() {
        try {
            String newId = eventService.addEvent(readForm());
            showInfo("Event created", "Event " + newId + " was created successfully.");
            refreshData();
        } catch (Exception e) {
            showError(e.getMessage());
        }
    }

    private void updateEvent() {
        if (selectedEventId == null) {
            showError("Please select an event from the table first.");
            return;
        }
        try {
            String eventId = selectedEventId;
            eventService.updateEvent(readForm());
            // If capacity grew, people on the waiting list get the new seats
            int promoted = registrationService.fillFreeSeats(eventId);
            String message = "Event " + eventId + " was updated.";
            if (promoted > 0) {
                message += "\n" + promoted + " participant(s) moved from the waiting list to confirmed.";
            }
            showInfo("Event updated", message);
            refreshData();
        } catch (Exception e) {
            showError(e.getMessage());
        }
    }

    private void deleteEvent() {
        if (selectedEventId == null) {
            showError("Please select an event from the table first.");
            return;
        }
        boolean sure = confirm("Delete event",
                "Delete " + selectedEventId + " and all of its registrations?\nThis cannot be undone.");
        if (!sure) {
            return;
        }
        try {
            eventService.deleteEvent(selectedEventId);
            registrationService.loadFromDatabase();
            showInfo("Event deleted", "The event and its registrations were deleted.");
            refreshData();
        } catch (Exception e) {
            showError(e.getMessage());
        }
    }
}
