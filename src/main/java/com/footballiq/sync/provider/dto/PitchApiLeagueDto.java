package com.footballiq.sync.provider.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

public record PitchApiLeagueDto(
        String id,
        String name,
        @JsonProperty("country_code") String countryCode,
        @JsonProperty("is_free") Boolean free,
        List<String> seasons
) {
}
