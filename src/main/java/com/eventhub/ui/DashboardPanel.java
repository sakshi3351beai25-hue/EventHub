package com.eventhub.ui;

import com.eventhub.model.Registration;
import com.eventhub.service.EventService;
import com.eventhub.service.RegistrationService;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.GridLayout;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/** Home screen: statistic cards plus upcoming events and recent registrations. */
public class DashboardPanel extends BasePage {

    private final EventService eventService;
    private final RegistrationService registrationService;

    private final JLabel eventsValue = new JLabel();
    private final JLabel registrationsValue = new JLabel();
    private final JLabel confirmedValue = new JLabel();
    private final JLabel waitingValue = new JLabel();
    private final JLabel checkInsValue = new JLabel();
    private final JLabel eventsNote = new JLabel();
    private final JLabel checkInsNote = new JLabel();

    private final DefaultTableModel upcomingModel =
            Theme.readOnlyModel(new String[]{"Event", "Date & Time", "Seats Filled"});
    private final DefaultTableModel recentModel =
            Theme.readOnlyModel(new String[]{"Reference", "Participant", "Event", "Status"});

    public DashboardPanel(EventService eventService, RegistrationService registrationService) {
        super("Dashboard", "Overview of events, registrations and attendance");
        this.eventService = eventService;
        this.registrationService = registrationService;

        JPanel cards = new JPanel(new GridLayout(1, 5, 16, 0));
        cards.setOpaque(false);
        cards.add(statCard("Total Events", eventsValue, eventsNote, "events", Theme.ACCENT));
        cards.add(statCard("Registrations", registrationsValue, note("across all events"), "register", Theme.INDIGO_FILL));
        cards.add(statCard("Confirmed", confirmedValue, note("participants with a seat"), "checkin", Theme.GREEN_FILL));
        cards.add(statCard("Waiting List", waitingValue, note("in waiting queues"), "waiting", Theme.ORANGE_FILL));
        cards.add(statCard("Check-ins", checkInsValue, checkInsNote, "reports", Theme.TEAL_FILL));

        JTable upcomingTable = Theme.table(upcomingModel);
        JTable recentTable = Theme.table(recentModel);
        Theme.useStatusPills(recentTable, 3);
        Theme.columnWidths(upcomingTable, 220, 140, 100);
        Theme.columnWidths(recentTable, 95, 150, 180, 110);

        JPanel tables = new JPanel(new GridLayout(1, 2, 16, 0));
        tables.setOpaque(false);
        tables.add(Theme.sectionCard("Upcoming events", "Seats filled = confirmed / capacity",
                null, Theme.scroll(upcomingTable)));
        tables.add(Theme.sectionCard("Recent registrations", "Latest 8 registrations",
                null, Theme.scroll(recentTable)));

        JPanel body = new JPanel(new BorderLayout(0, 20));
        body.setOpaque(false);
        body.add(cards, BorderLayout.NORTH);
        body.add(tables, BorderLayout.CENTER);
        add(body, BorderLayout.CENTER);
    }

    private JLabel note(String text) {
        JLabel label = new JLabel(text);
        styleNote(label);
        return label;
    }

    private void styleNote(JLabel label) {
        label.setFont(Theme.font(Font.PLAIN, 12));
        label.setForeground(Theme.MUTED);
    }

    /** Builds one statistic card: icon, title, big number and a short note. */
    private JPanel statCard(String title, JLabel value, JLabel noteLabel, String icon, Color color) {
        Theme.RoundedPanel card = Theme.card(null);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));

        JLabel badge = Theme.iconBadge(icon, color);
        JLabel titleLabel = Theme.label(title, Font.PLAIN, 13, Theme.MUTED);
        value.setFont(Theme.displayFont(32));
        value.setForeground(Theme.TEXT);
        styleNote(noteLabel);

        badge.setAlignmentX(Component.LEFT_ALIGNMENT);
        titleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        value.setAlignmentX(Component.LEFT_ALIGNMENT);
        noteLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        card.add(badge);
        card.add(Box.createVerticalStrut(14));
        card.add(titleLabel);
        card.add(value);
        card.add(noteLabel);
        return card;
    }

    @Override
    public void refreshData() {
        try {
            registrationService.loadFromDatabase();
            Map<String, Integer> stats = eventService.getDashboardStats();
            eventsValue.setText(String.valueOf(stats.get("events")));
            eventsNote.setText(stats.get("openEvents") + " open for registration");
            registrationsValue.setText(String.valueOf(stats.get("registrations")));
            confirmedValue.setText(String.valueOf(stats.get("confirmed")));
            waitingValue.setText(String.valueOf(stats.get("waiting")));
            checkInsValue.setText(String.valueOf(stats.get("checkedIn")));
            checkInsNote.setText(stats.get("insideNow") + " currently checked in");

            loadUpcomingEvents();
            loadRecentRegistrations();
        } catch (Exception e) {
            showError("Could not load the dashboard.\n" + e.getMessage());
        }
    }

    private void loadUpcomingEvents() throws Exception {
        upcomingModel.setRowCount(0);
        LocalDateTime now = LocalDateTime.now();
        for (Object[] report : eventService.getEventReports()) {
            LocalDateTime when = (LocalDateTime) report[2];
            if (when.isAfter(now)) {
                // report[6] = confirmed, report[4] = capacity
                upcomingModel.addRow(new Object[]{report[1], Theme.formatDateTime(when),
                        report[6] + " / " + report[4]});
            }
        }
    }

    private void loadRecentRegistrations() {
        recentModel.setRowCount(0);
        List<Registration> registrations = registrationService.getAllRegistrations();
        for (int i = 0; i < registrations.size() && i < 8; i++) {
            Registration reg = registrations.get(i);
            recentModel.addRow(new Object[]{reg.getReferenceNo(), reg.getParticipant().getName(),
                    reg.getEventName(), reg.getStatusLabel()});
        }
    }
}
