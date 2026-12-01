
package com.footballiq.home.dto;

import com.footballiq.match.dto.MatchListResponse;

public record HomeResponse(HomeSectionResponse<MatchListResponse> fixtures) {
}
