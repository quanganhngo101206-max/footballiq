package com.footballiq.analysis.response;

import java.time.Instant;

public record AnalysisResponse(
        Long id,
        Long matchId,
        String content,
        String aiProvider,
        Instant createdAt
) {
}
