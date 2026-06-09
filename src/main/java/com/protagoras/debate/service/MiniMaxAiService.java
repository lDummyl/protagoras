package com.protagoras.debate.service;

import com.protagoras.debate.config.MiniMaxProperties;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class MiniMaxAiService {

    private final MiniMaxProperties properties;
    private final WebClient webClient;

    public MiniMaxAiService(MiniMaxProperties properties, WebClient.Builder webClientBuilder) {
        this.properties = properties;
        this.webClient = webClientBuilder.baseUrl(properties.getUrl()).build();
    }

    public Mono<AiService.AiResponse> chatWithUsage(String prompt) {
        return callAiRaw(prompt, 2000, 180);
    }

    public Mono<AiService.AiResponse> chatWithUsage(String prompt, int maxTokens, int timeoutSeconds) {
        return callAiRaw(prompt, maxTokens, timeoutSeconds);
    }

    private Mono<AiService.AiResponse> callAiRaw(String prompt, int maxTokens, int timeoutSeconds) {
        Map<String, Object> body = new HashMap<>();
        body.put("model", properties.getModel());
        body.put("max_tokens", maxTokens);
        body.put("messages", List.of(Map.of("role", "user", "content", prompt)));

        return webClient.post()
            .uri(properties.getEndpoint())
            .header("Authorization", "Bearer " + properties.getKey())
            .header("Content-Type", "application/json")
            .bodyValue(body)
            .retrieve()
            .bodyToMono(Map.class)
            .map(this::extract)
            .timeout(java.time.Duration.ofSeconds(timeoutSeconds));
    }

    @SuppressWarnings("unchecked")
    private AiService.AiResponse extract(Map<String, Object> response) {
        Map<String, Object> usage = (Map<String, Object>) response.get("usage");
        int promptTokens = 0;
        int completionTokens = 0;
        if (usage != null) {
            promptTokens = ((Number) usage.getOrDefault("prompt_tokens", 0)).intValue();
            completionTokens = ((Number) usage.getOrDefault("completion_tokens", 0)).intValue();
        }

        String content = "No response";
        List<Map<String, Object>> choices = (List<Map<String, Object>>) response.get("choices");
        if (choices != null && !choices.isEmpty()) {
            Map<String, Object> msg = (Map<String, Object>) choices.get(0).get("message");
            if (msg != null && msg.get("content") != null) {
                content = (String) msg.get("content");
            }
        }
        return new AiService.AiResponse(content, promptTokens, completionTokens);
    }
}
