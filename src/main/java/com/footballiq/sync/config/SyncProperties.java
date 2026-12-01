package com.footballiq.sync.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Component
@ConfigurationProperties(prefix = "sync")
public class SyncProperties {

    private static final Duration MINIMUM_ALLOWED_INTERVAL = Duration.ofMinutes(30);

    private String sourceName;
    private Duration minimumInterval = MINIMUM_ALLOWED_INTERVAL;

    public String getSourceName() {
        return sourceName;
    }

    public void setSourceName(String sourceName) {
        this.sourceName = sourceName;
    }

    public Duration getMinimumInterval() {
        return minimumInterval;
    }

    public void setMinimumInterval(Duration minimumInterval) {
        if (minimumInterval == null
                || minimumInterval.compareTo(MINIMUM_ALLOWED_INTERVAL) < 0) {
            throw new IllegalArgumentException(
                    "sync.minimum-interval must be at least PT30M"
            );
        }
        this.minimumInterval = minimumInterval;
    }
}