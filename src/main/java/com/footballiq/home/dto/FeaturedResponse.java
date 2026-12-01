package com.footballiq.home.dto;

public record FeaturedResponse(
        HomeSectionResponse<FeaturedCompetitionResponse> global,
        DomesticFeaturedResponse domestic
) {
}
