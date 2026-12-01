package com.footballiq.home.dto;

import com.footballiq.follow.dto.FollowedCompetitionResponse;
import com.footballiq.follow.dto.FollowedTeamResponse;

import java.util.List;

public record FollowingSectionResponse(
        String status,
        List<FollowedTeamResponse> teams,
        List<FollowedCompetitionResponse> competitions
) {
}
