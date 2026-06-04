package com.protagoras.debate;

import com.protagoras.debate.model.Message;
import com.protagoras.debate.model.ParticipantRole;
import com.protagoras.debate.parser.TranscriptParser;
import com.protagoras.debate.service.AiService;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.io.ClassPathResource;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class DebateServiceIntegrationTest {

    private static final Logger log = LoggerFactory.getLogger(DebateServiceIntegrationTest.class);

    @Autowired
    private AiService aiService;

    @ParameterizedTest
    @ValueSource(doubles = {10.0})
    void debateVerdictWithPercentage(double percentage) throws Exception {
        Path rawFile = new ClassPathResource("full_dialogue.txt").getFile().toPath();
        TranscriptParser.TotalSpeakerLines parsed = new TranscriptParser(rawFile).parse();
        List<TranscriptParser.SpeakerLine> ordered = parsed.ordered();

        int take = (int) (ordered.size() * percentage / 100.0);

        List<Message> messages = new ArrayList<>();
        int aCount = 0, bCount = 0;

        for (int i = 0; i < take; i++) {
            TranscriptParser.SpeakerLine sl = ordered.get(i);
            ParticipantRole role = sl.isSpeaker1() ? ParticipantRole.DEBATER_A : ParticipantRole.DEBATER_B;
            if (sl.isSpeaker1()) aCount++; else bCount++;
            messages.add(new Message(UUID.randomUUID().toString(), role, sl.text()));
        }

        log.info("Sending {}% of dialogue: {} messages (A: {}, B: {}) from {} ordered lines",
            percentage, messages.size(), aCount, bCount, ordered.size());

        String prompt = buildVerdictPrompt(messages);
        AiService.AiResponse response = aiService.chatWithUsage(prompt).block();
        String verdict = response.content();

        double costCents = response.costUsd() * 100;
        log.info("Tokens: prompt={}, completion={}", response.promptTokens(), response.completionTokens());
        log.info("Cost: {} cents", String.format("%.4f", costCents));

        Path verdictFile = Path.of("target", "verdict_" + (int) percentage + "pct.txt");
        StringBuilder report = new StringBuilder();
        report.append("VERDICT AT ").append((int) percentage).append("% OF DIALOGUE\n");
        report.append("Messages: ").append(messages.size())
            .append(" (A: ").append(aCount).append(", B: ").append(bCount).append(")\n");
        report.append("Tokens: prompt=").append(response.promptTokens())
            .append(", completion=").append(response.completionTokens()).append("\n");
        report.append("Cost: ").append(String.format("%.4f", costCents)).append(" cents\n\n");
        report.append(verdict);
        Files.writeString(verdictFile, report.toString());

        assertNotNull(verdict);
        assertFalse(verdict.isEmpty());
    }

    private String buildVerdictPrompt(List<Message> messages) {
        StringBuilder sb = new StringBuilder();
        sb.append("Ты — арбитр дебатов. Подведи итог спора и определи победителя.\n");
        sb.append("Оцени аргументы по критериям:\n");
        sb.append("1. Логичность\n2. Достоверность фактов\n3. Качество контраргументов\n\nДиалог:\n");
        for (Message msg : messages) {
            String role = msg.getRole() == ParticipantRole.DEBATER_A ? "A" : "B";
            sb.append(role).append(": ").append(msg.getContent()).append("\n");
        }
        sb.append("\nКто победил и почему?");
        return sb.toString();
    }
}