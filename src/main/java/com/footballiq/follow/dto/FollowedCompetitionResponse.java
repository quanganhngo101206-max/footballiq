package com.footballiq.follow.dto;

import java.time.Instant;

public record FollowedCompetitionResponse(
        Long competitionId,
        String competitionName,
        String sourceName,
        String externalId,
        String type,
        Boolean freeTierAvailable,
        Instant followedAt
) {
}