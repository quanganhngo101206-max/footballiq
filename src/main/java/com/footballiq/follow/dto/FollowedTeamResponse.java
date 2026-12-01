package com.footballiq.follow.dto;

import java.time.Instant;

public record FollowedTeamResponse(Long teamId, String teamName, String sourceName, String externalId, Instant followedAt) {
}
