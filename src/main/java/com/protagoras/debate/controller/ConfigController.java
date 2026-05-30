package com.protagoras.debate.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/config")
public class ConfigController {

    @Value("${ai.api.key:}")
    private String apiKey;

    @GetMapping("/key")
    public String getKeyStatus() {
        return apiKey.isEmpty() ? "NOT_SET" : "SET";
    }

    @PostMapping("/key")
    public void setKey(@RequestBody String key) {
        System.setProperty("AI_API_KEY", key);
    }
}