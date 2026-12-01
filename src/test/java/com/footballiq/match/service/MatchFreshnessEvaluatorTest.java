package com.footballiq.match.service;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MatchFreshnessEvaluatorTest {

    @Test
    void evaluate_shouldReturnFresh_whenWithinThreshold() {
        MatchFreshnessEvaluator evaluator = new MatchFreshnessEvaluator(120);

        Instant lastSyncedAt = Instant.parse("2026-11-09T02:00:00Z");
        Instant now = lastSyncedAt.plusSeconds(30);

        MatchFreshnessEvaluator.FreshnessStatus result = evaluator.evaluate(lastSyncedAt, now);

        assertEquals(MatchFreshnessEvaluator.FreshnessStatus.FRESH, result);
    }

    @Test
    void evaluate_shouldReturnFresh_whenExactlyAtThreshold() {
        MatchFreshnessEvaluator evaluator = new MatchFreshnessEvaluator(120);

        Instant lastSyncedAt = Instant.parse("2026-11-09T02:00:00Z");
        Instant now = lastSyncedAt.plusSeconds(120);

        MatchFreshnessEvaluator.FreshnessStatus result = evaluator.evaluate(lastSyncedAt, now);

        assertEquals(MatchFreshnessEvaluator.FreshnessStatus.FRESH, result);
    }

    @Test
    void evaluate_shouldReturnStale_whenExceedingThreshold() {
        MatchFreshnessEvaluator evaluator = new MatchFreshnessEvaluator(120);

        Instant lastSyncedAt = Instant.parse("2026-11-09T02:00:00Z");
        Instant now = lastSyncedAt.plusSeconds(121);

        MatchFreshnessEvaluator.FreshnessStatus result = evaluator.evaluate(lastSyncedAt, now);

        assertEquals(MatchFreshnessEvaluator.FreshnessStatus.STALE, result);
    }

    @Test
    void evaluate_shouldReturnUnknown_whenLastSyncedAtIsNull() {
        MatchFreshnessEvaluator evaluator = new MatchFreshnessEvaluator(120);

        Instant now = Instant.parse("2026-11-09T02:00:00Z");

        MatchFreshnessEvaluator.FreshnessStatus result = evaluator.evaluate(null, now);

        assertEquals(MatchFreshnessEvaluator.FreshnessStatus.UNKNOWN, result);
    }

    @Test
    void evaluate_shouldReturnUnknown_whenNowIsNull() {
        MatchFreshnessEvaluator evaluator = new MatchFreshnessEvaluator(120);

        Instant lastSyncedAt = Instant.parse("2026-11-09T02:00:00Z");

        MatchFreshnessEvaluator.FreshnessStatus result =
                evaluator.evaluate(lastSyncedAt, null);

        assertEquals(MatchFreshnessEvaluator.FreshnessStatus.UNKNOWN, result);
    }

    @Test
    void evaluate_shouldReturnUnknown_whenLastSyncedAtIsInFuture() {
        MatchFreshnessEvaluator evaluator = new MatchFreshnessEvaluator(120);

        Instant now = Instant.parse("2026-11-09T02:00:00Z");
        Instant lastSyncedAt = now.plusSeconds(30);

        MatchFreshnessEvaluator.FreshnessStatus result = evaluator.evaluate(lastSyncedAt, now);

        assertEquals(MatchFreshnessEvaluator.FreshnessStatus.UNKNOWN, result);
    }

    @Test
    void constructor_shouldThrowException_whenThresholdIsZero() {
        assertThrows(IllegalArgumentException.class, () -> new MatchFreshnessEvaluator(0));
    }

    @Test
    void constructor_shouldThrowException_whenThresholdIsNegative() {
        assertThrows(IllegalArgumentException.class, () -> new MatchFreshnessEvaluator(-1));
    }
}
