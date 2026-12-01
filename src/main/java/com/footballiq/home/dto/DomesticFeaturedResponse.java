package com.footballiq.home.dto;

import java.util.Map;

public record DomesticFeaturedResponse(
        String status,
        Map<String, HomeSectionResponse<FeaturedCompetitionResponse>> byCountryCode
) {
}
