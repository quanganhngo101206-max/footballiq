package com.footballiq.team.controller;

import com.footballiq.common.response.ApiResponse;
import com.footballiq.common.time.UserTimezoneResolver;
import com.footballiq.team.dto.TeamListResponse;
import com.footballiq.team.dto.TeamProfileResponse;
import com.footballiq.team.service.TeamService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/teams")
public class TeamController {

    private final TeamService teamService;
    private final UserTimezoneResolver userTimezoneResolver;

    public TeamController(TeamService teamService, UserTimezoneResolver userTimezoneResolver) {
        this.teamService = teamService;
        this.userTimezoneResolver = userTimezoneResolver;
    }

    @GetMapping
    public ApiResponse<List<TeamListResponse>> getTeams() {
        return ApiResponse.success(
                "Teams retrieved successfully",
                teamService.getTeams()
        );
    }

    @GetMapping("/{teamId}")
    public ApiResponse<TeamProfileResponse> getTeamProfile(
            @PathVariable Long teamId,
            Authentication authentication
    ) {
        return ApiResponse.success(
                "Team profile retrieved successfully",
                teamService.getTeamProfile(teamId, userTimezoneResolver.resolve(authentication))
        );
    }
}