package com.eventhub.model;

/** A person who registers for events (maps to the "participants" table). */
public class Participant {

    private int participantId;
    private String name;
    private String email;
    private String phone;

    public Participant(int participantId, String name, String email, String phone) {
        this.participantId = participantId;
        this.name = name;
        this.email = email;
        this.phone = phone;
    }

    public int getParticipantId() { return participantId; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    public String getPhone() { return phone; }
}
