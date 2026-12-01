package com.footballiq.sync.provider.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record PitchApiMatchDto(
        String id,

        @JsonProperty("time_utc")
        String timeUtc,

        String date,

        String status,

        @JsonProperty("home_team")
        TeamDto homeTeam,

        @JsonProperty("away_team")
        TeamDto awayTeam,

        @JsonProperty("score_home")
        Integer scoreHome,

        @JsonProperty("score_away")
        Integer scoreAway
) {
    public record TeamDto(
            String id,
            String name
    ) {
    }
}