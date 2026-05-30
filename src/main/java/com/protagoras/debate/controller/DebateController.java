package com.protagoras.debate.controller;

import com.protagoras.debate.model.DebateSession;
import com.protagoras.debate.model.Message;
import com.protagoras.debate.model.ParticipantRole;
import com.protagoras.debate.service.DebateService;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

import java.util.Map;

@RestController
@RequestMapping("/api/debate")
public class DebateController {

    private final DebateService debateService;

    public DebateController(DebateService debateService) {
        this.debateService = debateService;
    }

    @PostMapping("/session")
    public Map<String, String> createSession() {
        String sessionId = debateService.createSession();
        return Map.of("sessionId", sessionId);
    }

    @GetMapping("/session/{sessionId}")
    public DebateSession getSession(@PathVariable String sessionId) {
        DebateSession session = debateService.getSession(sessionId);
        if (session == null) {
            throw new IllegalArgumentException("Session not found");
        }
        return session;
    }

    @PostMapping("/session/{sessionId}/message")
    public Mono<Map<String, Object>> addMessage(
            @PathVariable String sessionId,
            @RequestParam ParticipantRole role,
            @RequestParam String content) {
        return debateService.addMessage(sessionId, role, content)
            .map(msg -> Map.<String, Object>of(
                "message", msg,
                "sessionId", sessionId
            ));
    }

    @PostMapping("/session/{sessionId}/conclude")
    public Mono<Map<String, Object>> concludeSession(@PathVariable String sessionId) {
        return debateService.concludeSession(sessionId)
            .map(verdict -> {
                DebateSession session = debateService.getSession(sessionId);
                return Map.<String, Object>of(
                    "verdict", verdict,
                    "winner", session.getWinner(),
                    "concluded", true
                );
            });
    }
}