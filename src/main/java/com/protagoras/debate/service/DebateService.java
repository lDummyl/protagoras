package com.protagoras.debate.service;

import com.protagoras.debate.config.DebateProperties;
import com.protagoras.debate.model.DebateSession;
import com.protagoras.debate.model.Message;
import com.protagoras.debate.model.ParticipantRole;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class DebateService {

    private final Map<String, DebateSession> sessions = new ConcurrentHashMap<>();
    private final AiService aiService;
    private final DebateProperties debateProperties;

    public DebateService(AiService aiService, DebateProperties debateProperties) {
        this.aiService = aiService;
        this.debateProperties = debateProperties;
    }

    public String createSession() {
        DebateSession session = new DebateSession();
        sessions.put(session.getId(), session);
        return session.getId();
    }

    public DebateSession getSession(String sessionId) {
        return sessions.get(sessionId);
    }

    public Mono<Message> addMessage(String sessionId, ParticipantRole role, String content) {
        DebateSession session = sessions.get(sessionId);
        if (session == null) {
            return Mono.error(new IllegalArgumentException("Session not found: " + sessionId));
        }
        if (session.isConcluded()) {
            return Mono.error(new IllegalStateException("Debate has concluded"));
        }
        if (isPaused(role, session)) {
            return Mono.error(new IllegalStateException("Participant is paused"));
        }

        Message message = new Message(UUID.randomUUID().toString(), role, content);
        session.addMessage(message);

        return aiService.generateArbitration(session.getMessages())
            .map(arbitration -> {
                Message arbMsg = new Message(UUID.randomUUID().toString(), ParticipantRole.ARBITRATOR, arbitration);
                session.addMessage(arbMsg);

                if (arbitration.contains("ТРЕБОВАНИЕ") || arbitration.contains("требую") || arbitration.contains("приостановлен")) {
                    String pausedPart = role == ParticipantRole.DEBATER_A ? "DEBATER_A" : "DEBATER_B";
                    session.setPausedParticipant(pausedPart);
                    session.setPausedUntil(Instant.now().plusSeconds(debateProperties.getArbitrationPauseSeconds()));
                }

                if (session.getMessages().size() >= debateProperties.getMaxMessages()) {
                    concludeDebate(session);
                }

                return arbMsg;
            })
            .onErrorReturn(new Message(UUID.randomUUID().toString(), ParticipantRole.ARBITRATOR, "Ошибка обработки: " + content));
    }

    public Mono<String> concludeSession(String sessionId) {
        DebateSession session = sessions.get(sessionId);
        if (session == null) {
            return Mono.error(new IllegalArgumentException("Session not found"));
        }
        return aiService.generateFinalVerdict(session.getMessages())
            .doOnSuccess(verdict -> {
                String winner = extractWinner(verdict);
                session.setWinner(winner);
                session.setConcluded(true);
                Message verdictMsg = new Message(UUID.randomUUID().toString(), ParticipantRole.ARBITRATOR, verdict);
                session.addMessage(verdictMsg);
            });
    }

    private void concludeDebate(DebateSession session) {
        aiService.generateFinalVerdict(session.getMessages())
            .subscribe(verdict -> {
                String winner = extractWinner(verdict);
                session.setWinner(winner);
                session.setConcluded(true);
                session.addMessage(new Message(UUID.randomUUID().toString(), ParticipantRole.ARBITRATOR, verdict));
            });
    }

    private boolean isPaused(ParticipantRole role, DebateSession session) {
        if (session.getPausedParticipant() == null) return false;
        if (session.getPausedUntil() != null && Instant.now().isAfter(session.getPausedUntil())) {
            session.setPausedParticipant(null);
            session.setPausedUntil(null);
            return false;
        }
        String roleName = role.name();
        return session.getPausedParticipant().equals(roleName);
    }

    private String extractWinner(String verdict) {
        if (verdict.toLowerCase().contains("участник a") && verdict.toLowerCase().contains("победил")) {
            return "DEBATER_A";
        } else if (verdict.toLowerCase().contains("участник b") && verdict.toLowerCase().contains("победил")) {
            return "DEBATER_B";
        }
        return "DRAW";
    }
}