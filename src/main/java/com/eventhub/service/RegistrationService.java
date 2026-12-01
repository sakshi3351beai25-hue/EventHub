package com.eventhub.service;

import com.eventhub.db.DatabaseConnection;
import com.eventhub.model.Event;
import com.eventhub.model.Participant;
import com.eventhub.model.Registration;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Queue;

/**
 * Registration, cancellation, waiting list and check-in/check-out logic.
 *
 * The database is the source of truth. After every change we reload these
 * in-memory collections from MySQL so they always match the database:
 *   - HashMap  : find a registration quickly by its reference number
 *   - HashSet  : detect duplicate registrations (same event + same email)
 *   - Queue    : waiting list per event, first come first served (FIFO)
 */
public class RegistrationService {

    private final EventService eventService;

    // HashMap: reference number -> registration (fast lookup, e.g. "REG1001")
    private final HashMap<String, Registration> registrationsByRef = new HashMap<>();

    // HashSet: "eventId|email" keys. A HashSet never stores duplicates.
    private final HashSet<String> registeredKeys = new HashSet<>();

    // Queue (LinkedList): one waiting list per event ID
    private final HashMap<String, Queue<Registration>> waitingLists = new HashMap<>();

    // All registrations in the order they were made (for tables)
    private final List<Registration> allRegistrations = new ArrayList<>();

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a");

    public RegistrationService(EventService eventService) {
        this.eventService = eventService;
    }

    // ------------------------------------------------------------- LOADING

    /** Reloads all registrations from MySQL into the collections. */
    public synchronized void loadFromDatabase() throws SQLException {
        registrationsByRef.clear();
        registeredKeys.clear();
        waitingLists.clear();
        allRegistrations.clear();

        String sql = "SELECT r.reg_ref, r.event_id, e.name AS event_name, "
                + "p.participant_id, p.name, p.email, p.phone, "
                + "r.status, r.registered_at, r.check_in_time, r.check_out_time "
                + "FROM registrations r "
                + "JOIN events e ON r.event_id = e.event_id "
                + "JOIN participants p ON r.participant_id = p.participant_id "
                + "ORDER BY r.registration_id";   // oldest first = correct queue order

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Registration reg = mapRegistration(rs);
                allRegistrations.add(reg);
                registrationsByRef.put(reg.getReferenceNo(), reg);
                registeredKeys.add(makeKey(reg.getEventId(), reg.getParticipant().getEmail()));
                if (Registration.WAITING.equals(reg.getStatus())) {
                    getWaitingQueue(reg.getEventId()).add(reg);   // add to the back of the queue
                }
            }
        }
    }

    // -------------------------------------------------------------- QUERIES

    /** Finds a registration by reference number using the HashMap. */
    public Registration findByReference(String reference) {
        if (reference == null) {
            return null;
        }
        return registrationsByRef.get(reference.trim().toUpperCase());
    }

    /** All registrations, newest first. */
    public List<Registration> getAllRegistrations() {
        List<Registration> newestFirst = new ArrayList<>();
        for (int i = allRegistrations.size() - 1; i >= 0; i--) {
            newestFirst.add(allRegistrations.get(i));
        }
        return newestFirst;
    }

    /** Registrations of one event, in the order they were made. */
    public List<Registration> getRegistrationsForEvent(String eventId) {
        List<Registration> result = new ArrayList<>();
        for (Registration reg : allRegistrations) {
            if (reg.getEventId().equals(eventId)) {
                result.add(reg);
            }
        }
        return result;
    }

    /** Position in the waiting list (1 = next to be promoted), or 0 if not waiting. */
    public int getWaitingPosition(Registration target) {
        Queue<Registration> queue = waitingLists.get(target.getEventId());
        if (queue == null) {
            return 0;
        }
        int position = 1;
        for (Registration reg : queue) {
            if (reg.getReferenceNo().equals(target.getReferenceNo())) {
                return position;
            }
            position++;
        }
        return 0;
    }

    // --------------------------------------------------------- REGISTRATION

    /**
     * Registers a participant for an event.
     * "synchronized" means only one thread can run this method at a time,
     * so two people can never take the last seat at the same moment.
     */
    public synchronized Registration register(String eventId, String name, String email, String phone)
            throws SQLException {
        name = name.trim();
        email = email.trim().toLowerCase();
        phone = phone.trim();
        validateParticipant(name, email, phone);

        loadFromDatabase();   // make sure we work with the latest data
        Event event = eventService.findById(eventId);
        if (event == null) {
            throw new IllegalArgumentException("Please select a valid event.");
        }
        if (!event.isRegistrationOpen()) {
            throw new IllegalArgumentException("Registration for \"" + event.getName() + "\" closed on "
                    + event.getRegistrationDeadline().format(DATE_FORMAT) + ".");
        }
        if (registeredKeys.contains(makeKey(eventId, email))) {
            throw new IllegalArgumentException(email + " is already registered for this event.");
        }

        int participantId = findOrCreateParticipant(name, email, phone);

        // Seat available -> REGISTERED, otherwise -> WAITING
        int confirmed = eventService.countConfirmed(eventId);
        String status = (confirmed < event.getCapacity()) ? Registration.REGISTERED : Registration.WAITING;

        String reference = generateReference();
        String sql = "INSERT INTO registrations (reg_ref, event_id, participant_id, status, registered_at) "
                + "VALUES (?, ?, ?, ?, ?)";
        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, reference);
            ps.setString(2, eventId);
            ps.setInt(3, participantId);
            ps.setString(4, status);
            ps.setTimestamp(5, Timestamp.valueOf(LocalDateTime.now()));
            ps.executeUpdate();
        }

        loadFromDatabase();
        return registrationsByRef.get(reference);
    }

    /**
     * Cancels a registration. If it held a seat, the first person in the
     * waiting queue is promoted automatically. Returns a message for the user.
     */
    public synchronized String cancelRegistration(String reference) throws SQLException {
        loadFromDatabase();
        Registration reg = findByReference(reference);
        if (reg == null) {
            throw new IllegalArgumentException("No registration found with reference " + reference + ".");
        }
        String status = reg.getStatus();
        if (Registration.CHECKED_IN.equals(status) || Registration.CHECKED_OUT.equals(status)) {
            throw new IllegalArgumentException("Cannot cancel " + reg.getReferenceNo()
                    + " because the participant has already attended.");
        }

        String sql = "DELETE FROM registrations WHERE reg_ref = ?";
        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, reg.getReferenceNo());
            ps.executeUpdate();
        }

        String message = "Registration " + reg.getReferenceNo() + " ("
                + reg.getParticipant().getName() + ") was cancelled.";

        // Only a confirmed seat frees space for someone on the waiting list
        if (Registration.REGISTERED.equals(status)) {
            Registration promoted = promoteNextWaiting(reg.getEventId());
            if (promoted != null) {
                message += "\n\n" + promoted.getParticipant().getName() + " (" + promoted.getReferenceNo()
                        + ") was moved from the waiting list to confirmed.";
            }
        }
        loadFromDatabase();
        return message;
    }

    /** After capacity is increased, promotes waiting participants into the free seats. */
    public synchronized int fillFreeSeats(String eventId) throws SQLException {
        loadFromDatabase();
        Event event = eventService.findById(eventId);
        if (event == null) {
            return 0;
        }
        int freeSeats = event.getCapacity() - eventService.countConfirmed(eventId);
        int promotedCount = 0;
        while (freeSeats > 0 && promoteNextWaiting(eventId) != null) {
            freeSeats--;
            promotedCount++;
        }
        loadFromDatabase();
        return promotedCount;
    }

    /** Takes the person at the front of the queue (poll) and confirms them. */
    private Registration promoteNextWaiting(String eventId) throws SQLException {
        Queue<Registration> queue = waitingLists.get(eventId);
        if (queue == null || queue.isEmpty()) {
            return null;
        }
        Registration next = queue.poll();   // removes and returns the head of the queue
        updateStatus(next.getReferenceNo(), Registration.REGISTERED, null);
        return next;
    }

    // ----------------------------------------------------- CHECK-IN / OUT

    public synchronized Registration checkIn(String reference) throws SQLException {
        loadFromDatabase();
        Registration reg = requireRegistration(reference);
        switch (reg.getStatus()) {
            case Registration.WAITING:
                throw new IllegalArgumentException(reg.getReferenceNo()
                        + " is on the waiting list. Only confirmed participants can check in.");
            case Registration.CHECKED_IN:
                throw new IllegalArgumentException(reg.getParticipant().getName() + " is already checked in.");
            case Registration.CHECKED_OUT:
                throw new IllegalArgumentException(reg.getParticipant().getName() + " has already checked out.");
            default:
                updateStatus(reg.getReferenceNo(), Registration.CHECKED_IN, "check_in_time");
        }
        loadFromDatabase();
        return findByReference(reference);
    }

    public synchronized Registration checkOut(String reference) throws SQLException {
        loadFromDatabase();
        Registration reg = requireRegistration(reference);
        if (!Registration.CHECKED_IN.equals(reg.getStatus())) {
            throw new IllegalArgumentException("Only participants who are checked in can check out. "
                    + "Current status: " + reg.getStatusLabel() + ".");
        }
        updateStatus(reg.getReferenceNo(), Registration.CHECKED_OUT, "check_out_time");
        loadFromDatabase();
        return findByReference(reference);
    }

    // --------------------------------------------------------------- HELPERS

    private Registration requireRegistration(String reference) {
        Registration reg = findByReference(reference);
        if (reg == null) {
            throw new IllegalArgumentException("No registration found with reference \"" + reference + "\".");
        }
        return reg;
    }

    /** Updates the status, and optionally stamps the current time into timeColumn. */
    private void updateStatus(String reference, String newStatus, String timeColumn) throws SQLException {
        String sql;
        if ("check_in_time".equals(timeColumn)) {
            sql = "UPDATE registrations SET status = ?, check_in_time = ? WHERE reg_ref = ?";
        } else if ("check_out_time".equals(timeColumn)) {
            sql = "UPDATE registrations SET status = ?, check_out_time = ? WHERE reg_ref = ?";
        } else {
            sql = "UPDATE registrations SET status = ? WHERE reg_ref = ?";
        }
        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, newStatus);
            if (timeColumn != null) {
                ps.setTimestamp(2, Timestamp.valueOf(LocalDateTime.now()));
                ps.setString(3, reference);
            } else {
                ps.setString(2, reference);
            }
            ps.executeUpdate();
        }
    }

    /** Returns the participant ID for this email, creating the participant if needed. */
    private int findOrCreateParticipant(String name, String email, String phone) throws SQLException {
        try (Connection con = DatabaseConnection.getConnection()) {
            try (PreparedStatement find = con.prepareStatement(
                    "SELECT participant_id FROM participants WHERE email = ?")) {
                find.setString(1, email);
                try (ResultSet rs = find.executeQuery()) {
                    if (rs.next()) {
                        return rs.getInt(1);
                    }
                }
            }
            try (PreparedStatement insert = con.prepareStatement(
                    "INSERT INTO participants (name, email, phone) VALUES (?, ?, ?)",
                    Statement.RETURN_GENERATED_KEYS)) {
                insert.setString(1, name);
                insert.setString(2, email);
                insert.setString(3, phone);
                insert.executeUpdate();
                try (ResultSet keys = insert.getGeneratedKeys()) {
                    keys.next();
                    return keys.getInt(1);
                }
            }
        }
    }

    /** Next reference = highest existing number + 1 (REG1001, REG1002, ...). */
    private String generateReference() throws SQLException {
        String sql = "SELECT COALESCE(MAX(CAST(SUBSTRING(reg_ref, 4) AS UNSIGNED)), 1000) FROM registrations";
        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return "REG" + (rs.getInt(1) + 1);
        }
    }

    private Queue<Registration> getWaitingQueue(String eventId) {
        if (!waitingLists.containsKey(eventId)) {
            waitingLists.put(eventId, new LinkedList<Registration>());
        }
        return waitingLists.get(eventId);
    }

    private String makeKey(String eventId, String email) {
        return eventId + "|" + email.toLowerCase();
    }

    private Registration mapRegistration(ResultSet rs) throws SQLException {
        Participant participant = new Participant(
                rs.getInt("participant_id"), rs.getString("name"),
                rs.getString("email"), rs.getString("phone"));
        return new Registration(
                rs.getString("reg_ref"), rs.getString("event_id"), rs.getString("event_name"),
                participant, rs.getString("status"),
                toDateTime(rs.getTimestamp("registered_at")),
                toDateTime(rs.getTimestamp("check_in_time")),
                toDateTime(rs.getTimestamp("check_out_time")));
    }

    private LocalDateTime toDateTime(Timestamp timestamp) {
        return (timestamp == null) ? null : timestamp.toLocalDateTime();
    }

    private void validateParticipant(String name, String email, String phone) {
        if (name.isEmpty()) {
            throw new IllegalArgumentException("Please enter the participant's name.");
        }
        if (name.length() > 100) {
            throw new IllegalArgumentException("Name must be at most 100 characters.");
        }
        if (!email.matches("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$") || email.length() > 120) {
            throw new IllegalArgumentException("Please enter a valid email address, e.g. name@college.edu");
        }
        if (!phone.matches("^\\+?[0-9]{10,14}$")) {
            throw new IllegalArgumentException("Please enter a valid phone number (10 to 14 digits).");
        }
    }
}
