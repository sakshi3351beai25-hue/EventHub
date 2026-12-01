package com.eventhub.service;

import com.eventhub.db.DatabaseConnection;
import com.eventhub.model.Event;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Event CRUD, dashboard statistics and event-wise reports.
 * Every query uses PreparedStatement, which prevents SQL injection.
 */
public class EventService {

    // Statuses that hold a seat (used in several queries)
    private static final String CONFIRMED_STATUSES = "('REGISTERED','CHECKED_IN','CHECKED_OUT')";

    // ------------------------------------------------------------------ READ

    public List<Event> getAllEvents() throws SQLException {
        List<Event> events = new ArrayList<>();
        String sql = "SELECT * FROM events ORDER BY event_datetime";
        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                events.add(mapEvent(rs));
            }
        }
        return events;
    }

    public Event findById(String eventId) throws SQLException {
        String sql = "SELECT * FROM events WHERE event_id = ?";
        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, eventId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapEvent(rs) : null;
            }
        }
    }

    // ---------------------------------------------------------------- CREATE

    /** Saves a new event and returns its generated ID (e.g. EVT1005). */
    public String addEvent(Event event) throws SQLException {
        validate(event);
        String newId = generateEventId();
        String sql = "INSERT INTO events (event_id, name, event_datetime, venue, registration_deadline, capacity) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, newId);
            ps.setString(2, event.getName());
            ps.setTimestamp(3, Timestamp.valueOf(event.getEventDateTime()));
            ps.setString(4, event.getVenue());
            ps.setTimestamp(5, Timestamp.valueOf(event.getRegistrationDeadline()));
            ps.setInt(6, event.getCapacity());
            ps.executeUpdate();
        }
        return newId;
    }

    /** Next ID = highest existing number + 1 (EVT1001, EVT1002, ...). */
    private String generateEventId() throws SQLException {
        String sql = "SELECT COALESCE(MAX(CAST(SUBSTRING(event_id, 4) AS UNSIGNED)), 1000) FROM events";
        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return "EVT" + (rs.getInt(1) + 1);
        }
    }

    // ---------------------------------------------------------------- UPDATE

    public void updateEvent(Event event) throws SQLException {
        validate(event);
        int confirmed = countConfirmed(event.getEventId());
        if (event.getCapacity() < confirmed) {
            throw new IllegalArgumentException("Capacity cannot be less than the " + confirmed
                    + " participants already confirmed for this event.");
        }
        String sql = "UPDATE events SET name = ?, event_datetime = ?, venue = ?, "
                + "registration_deadline = ?, capacity = ? WHERE event_id = ?";
        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, event.getName());
            ps.setTimestamp(2, Timestamp.valueOf(event.getEventDateTime()));
            ps.setString(3, event.getVenue());
            ps.setTimestamp(4, Timestamp.valueOf(event.getRegistrationDeadline()));
            ps.setInt(5, event.getCapacity());
            ps.setString(6, event.getEventId());
            ps.executeUpdate();
        }
    }

    // ---------------------------------------------------------------- DELETE

    /** Deletes the event. Its registrations are removed by ON DELETE CASCADE. */
    public void deleteEvent(String eventId) throws SQLException {
        String sql = "DELETE FROM events WHERE event_id = ?";
        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, eventId);
            ps.executeUpdate();
        }
    }

    // ------------------------------------------------------------ STATISTICS

    /** Number of participants holding a seat (registered, checked in or checked out). */
    public int countConfirmed(String eventId) throws SQLException {
        return countRegistrations(eventId, CONFIRMED_STATUSES);
    }

    private int countRegistrations(String eventId, String statusList) throws SQLException {
        String sql = "SELECT COUNT(*) FROM registrations WHERE event_id = ? AND status IN " + statusList;
        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, eventId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    /** Totals shown on the dashboard cards. */
    public Map<String, Integer> getDashboardStats() throws SQLException {
        String sql = "SELECT "
                + "(SELECT COUNT(*) FROM events) AS total_events, "
                + "(SELECT COUNT(*) FROM events WHERE registration_deadline > ?) AS open_events, "
                + "(SELECT COUNT(*) FROM registrations) AS total_registrations, "
                + "(SELECT COUNT(*) FROM registrations WHERE status IN " + CONFIRMED_STATUSES + ") AS confirmed, "
                + "(SELECT COUNT(*) FROM registrations WHERE status = 'WAITING') AS waiting, "
                + "(SELECT COUNT(*) FROM registrations WHERE status IN ('CHECKED_IN','CHECKED_OUT')) AS checked_in, "
                + "(SELECT COUNT(*) FROM registrations WHERE status = 'CHECKED_IN') AS inside_now";
        Map<String, Integer> stats = new HashMap<>();
        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setTimestamp(1, Timestamp.valueOf(LocalDateTime.now()));
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                stats.put("events", rs.getInt("total_events"));
                stats.put("openEvents", rs.getInt("open_events"));
                stats.put("registrations", rs.getInt("total_registrations"));
                stats.put("confirmed", rs.getInt("confirmed"));
                stats.put("waiting", rs.getInt("waiting"));
                stats.put("checkedIn", rs.getInt("checked_in"));
                stats.put("insideNow", rs.getInt("inside_now"));
            }
        }
        return stats;
    }

    /**
     * One row per event for the reports table. Each row contains:
     * [0] event id, [1] name, [2] date/time, [3] venue, [4] capacity,
     * [5] total registrations, [6] confirmed, [7] waiting, [8] checked in, [9] attendance %
     */
    public List<Object[]> getEventReports() throws SQLException {
        String sql = "SELECT e.event_id, e.name, e.event_datetime, e.venue, e.capacity, "
                + "COUNT(r.registration_id) AS total, "
                + "COALESCE(SUM(r.status IN " + CONFIRMED_STATUSES + "), 0) AS confirmed, "
                + "COALESCE(SUM(r.status = 'WAITING'), 0) AS waiting, "
                + "COALESCE(SUM(r.status IN ('CHECKED_IN','CHECKED_OUT')), 0) AS checked_in "
                + "FROM events e LEFT JOIN registrations r ON e.event_id = r.event_id "
                + "GROUP BY e.event_id, e.name, e.event_datetime, e.venue, e.capacity "
                + "ORDER BY e.event_datetime";
        List<Object[]> rows = new ArrayList<>();
        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                int confirmed = rs.getInt("confirmed");
                int checkedIn = rs.getInt("checked_in");
                // Attendance % = (Checked-in / Confirmed participants) x 100
                double attendance = (confirmed == 0) ? 0 : (checkedIn * 100.0) / confirmed;
                rows.add(new Object[]{
                        rs.getString("event_id"),
                        rs.getString("name"),
                        rs.getTimestamp("event_datetime").toLocalDateTime(),
                        rs.getString("venue"),
                        rs.getInt("capacity"),
                        rs.getInt("total"),
                        confirmed,
                        rs.getInt("waiting"),
                        checkedIn,
                        attendance
                });
            }
        }
        return rows;
    }

    // --------------------------------------------------------------- HELPERS

    private Event mapEvent(ResultSet rs) throws SQLException {
        return new Event(
                rs.getString("event_id"),
                rs.getString("name"),
                rs.getTimestamp("event_datetime").toLocalDateTime(),
                rs.getString("venue"),
                rs.getTimestamp("registration_deadline").toLocalDateTime(),
                rs.getInt("capacity"));
    }

    /** Throws IllegalArgumentException with a friendly message when input is invalid. */
    private void validate(Event event) {
        if (event.getName() == null || event.getName().isBlank()) {
            throw new IllegalArgumentException("Please enter the event name.");
        }
        if (event.getName().length() > 100) {
            throw new IllegalArgumentException("Event name must be at most 100 characters.");
        }
        if (event.getVenue() == null || event.getVenue().isBlank()) {
            throw new IllegalArgumentException("Please enter the venue.");
        }
        if (event.getVenue().length() > 100) {
            throw new IllegalArgumentException("Venue must be at most 100 characters.");
        }
        if (event.getCapacity() <= 0) {
            throw new IllegalArgumentException("Capacity must be at least 1.");
        }
        if (event.getRegistrationDeadline().isAfter(event.getEventDateTime())) {
            throw new IllegalArgumentException("The registration deadline must be on or before the event date.");
        }
    }
}
