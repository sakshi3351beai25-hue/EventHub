package com.eventhub.model;

import java.time.LocalDateTime;

/**
 * A participant's registration for one event (maps to the "registrations" table).
 * Holds the participant and some event details so the UI can show them easily.
 */
public class Registration {

    // Status values stored in the database
    public static final String REGISTERED = "REGISTERED";
    public static final String WAITING = "WAITING";
    public static final String CHECKED_IN = "CHECKED_IN";
    public static final String CHECKED_OUT = "CHECKED_OUT";

    private String referenceNo;
    private String eventId;
    private String eventName;
    private Participant participant;
    private String status;
    private LocalDateTime registeredAt;
    private LocalDateTime checkInTime;
    private LocalDateTime checkOutTime;

    public Registration(String referenceNo, String eventId, String eventName, Participant participant,
                        String status, LocalDateTime registeredAt,
                        LocalDateTime checkInTime, LocalDateTime checkOutTime) {
        this.referenceNo = referenceNo;
        this.eventId = eventId;
        this.eventName = eventName;
        this.participant = participant;
        this.status = status;
        this.registeredAt = registeredAt;
        this.checkInTime = checkInTime;
        this.checkOutTime = checkOutTime;
    }

    /** Converts a database status into friendly text, e.g. CHECKED_IN -> "Checked In". */
    public static String statusLabel(String status) {
        switch (status) {
            case REGISTERED:  return "Registered";
            case WAITING:     return "Waiting";
            case CHECKED_IN:  return "Checked In";
            case CHECKED_OUT: return "Checked Out";
            default:          return status;
        }
    }

    public String getStatusLabel() { return statusLabel(status); }

    public String getReferenceNo() { return referenceNo; }
    public String getEventId() { return eventId; }
    public String getEventName() { return eventName; }
    public Participant getParticipant() { return participant; }
    public String getStatus() { return status; }
    public LocalDateTime getRegisteredAt() { return registeredAt; }
    public LocalDateTime getCheckInTime() { return checkInTime; }
    public LocalDateTime getCheckOutTime() { return checkOutTime; }
}
