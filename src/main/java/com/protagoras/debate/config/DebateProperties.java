package com.protagoras.debate.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConfigurationProperties(prefix = "debate")
public class DebateProperties {
    private int maxMessages = 50;
    private int arbitrationPauseSeconds = 30;

    public int getMaxMessages() { return maxMessages; }
    public void setMaxMessages(int maxMessages) { this.maxMessages = maxMessages; }
    public int getArbitrationPauseSeconds() { return arbitrationPauseSeconds; }
    public void setArbitrationPauseSeconds(int arbitrationPauseSeconds) { this.arbitrationPauseSeconds = arbitrationPauseSeconds; }
}