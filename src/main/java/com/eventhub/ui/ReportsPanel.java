package com.eventhub.ui;

import com.eventhub.model.Registration;
import com.eventhub.service.EventService;
import com.eventhub.service.RegistrationService;

import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import java.awt.Font;
import java.awt.GridLayout;
import java.time.LocalDateTime;

/** Event-wise report with attendance percentage, plus the participant list of the selected event. */
public class ReportsPanel extends BasePage {

    private final EventService eventService;
    private final RegistrationService registrationService;

    private final DefaultTableModel summaryModel = Theme.readOnlyModel(new String[]{
            "Event ID", "Event", "Date", "Venue", "Capacity", "Registrations",
            "Confirmed", "Waiting", "Checked In", "Attendance %"});
    private final JTable summaryTable = Theme.table(summaryModel);

    private final DefaultTableModel detailModel = Theme.readOnlyModel(new String[]{
            "Reference", "Participant", "Email", "Phone", "Status", "Queue #", "Checked In", "Checked Out"});
    private final JTable detailTable = Theme.table(detailModel);
    private final JLabel selectedEventLabel = Theme.label("", Font.BOLD, 13, Theme.ACCENT);

    public ReportsPanel(EventService eventService, RegistrationService registrationService) {
        super("Reports", "Attendance % = (Checked-in ÷ Confirmed participants) × 100");
        this.eventService = eventService;
        this.registrationService = registrationService;

        Theme.useStatusPills(detailTable, 4);
        Theme.columnWidths(summaryTable, 80, 220, 140, 170, 75, 100, 85, 75, 90, 120);
        Theme.columnWidths(detailTable, 95, 150, 220, 105, 110, 75, 140, 140);

        JPanel body = new JPanel(new GridLayout(2, 1, 0, 20));
        body.setOpaque(false);
        body.add(Theme.sectionCard("Event-wise summary", "Select an event to see its participants",
                null, Theme.scroll(summaryTable)));
        body.add(Theme.sectionCard("Participants", "Confirmed, waiting and attended participants of the selected event",
                selectedEventLabel, Theme.scroll(detailTable)));
        add(body, java.awt.BorderLayout.CENTER);

        summaryTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                loadParticipants();
            }
        });
    }

    @Override
    public void refreshData() {
        try {
            registrationService.loadFromDatabase();
            summaryModel.setRowCount(0);
            for (Object[] r : eventService.getEventReports()) {
                double attendance = (Double) r[9];
                summaryModel.addRow(new Object[]{r[0], r[1], Theme.formatDateTime((LocalDateTime) r[2]), r[3],
                        r[4], r[5], r[6], r[7], r[8], String.format("%.1f%%", attendance)});
            }
            if (summaryModel.getRowCount() > 0) {
                summaryTable.setRowSelectionInterval(0, 0);
            } else {
                loadParticipants();
            }
        } catch (Exception e) {
            showError("Could not load reports.\n" + e.getMessage());
        }
    }

    private void loadParticipants() {
        detailModel.setRowCount(0);
        int row = summaryTable.getSelectedRow();
        if (row < 0) {
            selectedEventLabel.setText("");
            return;
        }
        int modelRow = summaryTable.convertRowIndexToModel(row);
        String eventId = (String) summaryModel.getValueAt(modelRow, 0);
        selectedEventLabel.setText(eventId + "  ·  " + summaryModel.getValueAt(modelRow, 1));

        for (Registration reg : registrationService.getRegistrationsForEvent(eventId)) {
            int position = registrationService.getWaitingPosition(reg);
            detailModel.addRow(new Object[]{reg.getReferenceNo(), reg.getParticipant().getName(),
                    reg.getParticipant().getEmail(), reg.getParticipant().getPhone(), reg.getStatusLabel(),
                    position > 0 ? "#" + position : "—",
                    Theme.formatDateTime(reg.getCheckInTime()), Theme.formatDateTime(reg.getCheckOutTime())});
        }
    }
}
