package com.protagoras.debate.service;

import com.protagoras.debate.config.AiProperties;
import com.protagoras.debate.model.Message;
import com.protagoras.debate.model.ParticipantRole;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class AiService {

    private final AiProperties aiProperties;
    private final WebClient webClient;

    public AiService(AiProperties aiProperties, WebClient.Builder webClientBuilder) {
        this.aiProperties = aiProperties;
        this.webClient = webClientBuilder.baseUrl(aiProperties.getUrl()).build();
    }

    public Mono<String> generateArbitration(List<Message> messages) {
        return callAi(buildArbitrationPrompt(messages));
    }

    public Mono<String> generateFinalVerdict(List<Message> messages) {
        return callAi(buildVerdictPrompt(messages));
    }

    private Mono<String> callAi(String prompt) {
        Map<String, Object> body = new HashMap<>();
        body.put("model", aiProperties.getModel());
        body.put("max_tokens", 500);
        body.put("messages", List.of(Map.of("role", "user", "content", prompt)));

        return webClient.post()
            .uri(aiProperties.getEndpoint())
            .header("Authorization", "Bearer " + aiProperties.getKey())
            .header("Content-Type", "application/json")
            .bodyValue(body)
            .retrieve()
            .bodyToMono(Map.class)
            .map(this::extractContent)
            .timeout(Duration.ofSeconds(30));
    }

    @SuppressWarnings("unchecked")
    private String extractContent(Map<String, Object> response) {
        List<Map<String, Object>> choices = (List<Map<String, Object>>) response.get("choices");
        if (choices != null && !choices.isEmpty()) {
            Map<String, Object> msg = (Map<String, Object>) choices.get(0).get("message");
            if (msg != null && msg.get("content") != null) {
                return (String) msg.get("content");
            }
        }
        return "No response";
    }

    private String buildArbitrationPrompt(List<Message> messages) {
        StringBuilder sb = new StringBuilder();
        sb.append("Ты — арбитр дебатов между двумя участниками. Проанализируй последнее сообщение и контекст спора.\n");
        sb.append("Если один из участников нарушает правила или допускает ошибки — укажи это и сформулируй требование.\n");
        sb.append("Если спор можно продолжать — дай краткий комментарий.\n\nИстория сообщений:\n");
        for (Message msg : messages) {
            sb.append(roleName(msg.getRole())).append(": ").append(msg.getContent()).append("\n");
        }
        return sb.toString();
    }

    private String buildVerdictPrompt(List<Message> messages) {
        StringBuilder sb = new StringBuilder();
        sb.append("Ты — арбитр дебатов. Подведи итог спора и определи победителя.\n");
        sb.append("Оцени аргументы обоих участников по критериям:\n");
        sb.append("1. Логичность и обоснованность\n2. Достоверность фактов\n3. Качество ответов на контраргументы\n\n");
        sb.append("История сообщений:\n");
        for (Message msg : messages) {
            sb.append(roleName(msg.getRole())).append(": ").append(msg.getContent()).append("\n");
        }
        sb.append("\nОпредели победителя и объясни почему.");
        return sb.toString();
    }

    private String roleName(ParticipantRole role) {
        return switch (role) {
            case DEBATER_A -> "Участник A";
            case DEBATER_B -> "Участник B";
            case ARBITRATOR -> "Арбитр";
        };
    }
}