package com.footballiq.home.dto;

import com.footballiq.match.dto.MatchListResponse;

public record HomeApiResponse(
        HomeSectionResponse<MatchListResponse> fixtures,
        HomeSectionResponse<MatchListResponse> live,
        HomeSectionResponse<MatchListResponse> today,
        FeaturedResponse featured,
        HomeSectionResponse<MatchListResponse> upcoming,
        HomeSectionResponse<MatchListResponse> recentResults,
        FollowingSectionResponse following
) {
}
