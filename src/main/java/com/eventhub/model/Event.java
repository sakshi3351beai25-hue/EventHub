package com.eventhub.model;

import java.time.LocalDateTime;

/** An event that participants can register for (maps to the "events" table). */
public class Event {

    private String eventId;
    private String name;
    private LocalDateTime eventDateTime;
    private String venue;
    private LocalDateTime registrationDeadline;
    private int capacity;

    public Event(String eventId, String name, LocalDateTime eventDateTime, String venue,
                 LocalDateTime registrationDeadline, int capacity) {
        this.eventId = eventId;
        this.name = name;
        this.eventDateTime = eventDateTime;
        this.venue = venue;
        this.registrationDeadline = registrationDeadline;
        this.capacity = capacity;
    }

    /** True while registration is still allowed. */
    public boolean isRegistrationOpen() {
        return LocalDateTime.now().isBefore(registrationDeadline);
    }

    public String getEventId() { return eventId; }
    public void setEventId(String eventId) { this.eventId = eventId; }
    public String getName() { return name; }
    public LocalDateTime getEventDateTime() { return eventDateTime; }
    public String getVenue() { return venue; }
    public LocalDateTime getRegistrationDeadline() { return registrationDeadline; }
    public int getCapacity() { return capacity; }

    /** Text shown inside combo boxes. */
    @Override
    public String toString() {
        if (eventId == null) {
            return name;
        }
        return eventId + "  ·  " + name;
    }
}
