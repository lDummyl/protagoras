package com.protagoras.debate;

import com.protagoras.debate.model.DebateSession;
import com.protagoras.debate.model.Message;
import com.protagoras.debate.model.ParticipantRole;
import com.protagoras.debate.service.AiService;
import com.protagoras.debate.service.DebateService;
import com.protagoras.debate.config.DebateProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class DebateServiceIntegrationTest {

    private static final Logger log = LoggerFactory.getLogger(DebateServiceIntegrationTest.class);

    @Autowired
    private AiService aiService;

    private DebateService debateService;

    @BeforeEach
    void setUp() {
        debateService = new DebateService(aiService, new DebateProperties());
    }

    @Test
    void debateShouldDetermineWinnerViaRealAi() throws IOException {
        String sessionId = debateService.createSession();
        DebateSession session = debateService.getSession(sessionId);

        session.addMessage(new Message(java.util.UUID.randomUUID().toString(), ParticipantRole.DEBATER_A,
            "Сократ несчастен, Сократ человек. Значит все люди несчастны."));
        session.addMessage(new Message(java.util.UUID.randomUUID().toString(), ParticipantRole.DEBATER_B,
            "Люди может быть и несчастны, но не потому что был несчастен Сократ, потому что присущее одному человеку не распространяется на всех."));

        String verdict = aiService.generateFinalVerdict(session.getMessages()).block();

        log.info("VERDICT FROM AI:\n{}", verdict);

        Path verdictFile = Path.of("target/verdict.txt");
        Files.writeString(verdictFile, verdict);
        log.info("Verdict saved to: {}", verdictFile.toAbsolutePath());

        assertNotNull(verdict);
        assertFalse(verdict.isEmpty());
    }
}