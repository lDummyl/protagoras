package com.protagoras.debate.model;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class DebateSession {
    private String id = UUID.randomUUID().toString();
    private List<Message> messages = new ArrayList<>();
    private String pausedParticipant;
    private Instant pausedUntil;
    private boolean concluded;
    private String winner;

    public DebateSession() {}

    public String getId() { return id; }
    public List<Message> getMessages() { return messages; }
    public String getPausedParticipant() { return pausedParticipant; }
    public void setPausedParticipant(String pausedParticipant) { this.pausedParticipant = pausedParticipant; }
    public Instant getPausedUntil() { return pausedUntil; }
    public void setPausedUntil(Instant pausedUntil) { this.pausedUntil = pausedUntil; }
    public boolean isConcluded() { return concluded; }
    public void setConcluded(boolean concluded) { this.concluded = concluded; }
    public String getWinner() { return winner; }
    public void setWinner(String winner) { this.winner = winner; }

    public void addMessage(Message msg) { messages.add(msg); }
}