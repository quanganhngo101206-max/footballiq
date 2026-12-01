package com.footballiq.match.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;

@Component
public class MatchFreshnessEvaluator {

    private final Duration threshold;

    public MatchFreshnessEvaluator(
            @Value("${footballiq.match.freshness-threshold-seconds}")
            long thresholdSeconds
    ) {
        if (thresholdSeconds <= 0) {
            throw new IllegalArgumentException(
                    "Freshness threshold must be positive."
            );
        }

        this.threshold = Duration.ofSeconds(thresholdSeconds);
    }

    public FreshnessStatus evaluate(Instant lastSyncAt, Instant now) {
        return evaluate(lastSyncAt, now, false);
    }

    public FreshnessStatus evaluate(
            Instant lastSyncAt,
            Instant now,
            boolean latestSyncFailed
    ) {
        if(lastSyncAt == null || now == null){
            return FreshnessStatus.UNKNOWN;
        }

        if(lastSyncAt.isAfter(now)) {
            return FreshnessStatus.UNKNOWN;
        }

        if (latestSyncFailed) {
            return FreshnessStatus.STALE;
        }

        Duration elapsed = Duration.between(lastSyncAt, now);
        if(elapsed.compareTo(threshold) <= 0) {
            return FreshnessStatus.FRESH;
        }
        return FreshnessStatus.STALE;
    }

    public enum FreshnessStatus {
        FRESH,
        STALE,
        UNKNOWN
    }
}
