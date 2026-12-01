package com.footballiq.sync.model;

import java.util.List;

public record FootballCompetitionData(
        String externalId,
        String name,
        String countryCode,
        Boolean freeTierAvailable,
        List<String> seasons
) {
}
