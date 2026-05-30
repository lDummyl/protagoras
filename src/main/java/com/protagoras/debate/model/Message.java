package com.protagoras.debate.model;

import java.time.Instant;

public class Message {
    private String id;
    private ParticipantRole role;
    private String content;
    private Instant timestamp;
    private boolean paused;

    public Message() {}

    public Message(String id, ParticipantRole role, String content) {
        this.id = id;
        this.role = role;
        this.content = content;
        this.timestamp = Instant.now();
        this.paused = false;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public ParticipantRole getRole() { return role; }
    public void setRole(ParticipantRole role) { this.role = role; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public Instant getTimestamp() { return timestamp; }
    public void setTimestamp(Instant timestamp) { this.timestamp = timestamp; }
    public boolean isPaused() { return paused; }
    public void setPaused(boolean paused) { this.paused = paused; }
}