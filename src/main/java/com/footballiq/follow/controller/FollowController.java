package com.footballiq.follow.controller;

import com.footballiq.common.response.ApiResponse;
import com.footballiq.follow.dto.FollowedCompetitionResponse;
import com.footballiq.follow.dto.FollowedTeamResponse;
import com.footballiq.follow.service.FollowService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/me")
public class FollowController {

    private final FollowService followService;

    public FollowController(FollowService followService) {
        this.followService = followService;
    }

    // --- Followed Teams ---

    @GetMapping("/followed-teams")
    public ResponseEntity<ApiResponse<List<FollowedTeamResponse>>> getFollowedTeams(Authentication auth) {

        List<FollowedTeamResponse> teams = followService.getFollowedTeams(auth.getName());

        return ResponseEntity.ok(ApiResponse.success("Lấy danh sách đội đang theo dõi thành công", teams));
    }

    @PostMapping("/followed-teams/{teamId}")
    public ResponseEntity<ApiResponse<Map<String, Boolean>>> followTeam(@PathVariable Long teamId, Authentication auth) {

        boolean created = followService.followTeam(auth.getName(), teamId);

        String message = created ? "Theo dõi đội bóng thành công" : "Đội bóng đã được theo dõi trước đó";

        HttpStatus status = created ? HttpStatus.CREATED : HttpStatus.OK;

        return ResponseEntity.status(status).body(ApiResponse.success(message, Map.of("followed", true)));
    }

    @DeleteMapping("/followed-teams/{teamId}")
    public ResponseEntity<ApiResponse<Map<String, Boolean>>> unfollowTeam(@PathVariable Long teamId, Authentication auth) {

        boolean deleted = followService.unfollowTeam(auth.getName(), teamId);

        String message = deleted ? "Bỏ theo dõi đội bóng thành công" : "Đội bóng chưa được theo dõi";

        return ResponseEntity.ok(ApiResponse.success(message, Map.of("followed", false)));
    }

    // --- Followed Competitions ---

    @GetMapping("/followed-competitions")
    public ResponseEntity<ApiResponse<List<FollowedCompetitionResponse>>> getFollowedCompetitions(Authentication auth) {

        List<FollowedCompetitionResponse> competitions = followService.getFollowedCompetitions(auth.getName());

        return ResponseEntity.ok(ApiResponse.success("Lấy danh sách giải đang theo dõi thành công", competitions));
    }

    @PostMapping("/followed-competitions/{competitionId}")
    public ResponseEntity<ApiResponse<Map<String, Boolean>>> followCompetition(@PathVariable Long competitionId, Authentication auth) {

        boolean created = followService.followCompetition(auth.getName(), competitionId);

        String message = created ? "Theo dõi giải đấu thành công" : "Giải đấu đã được theo dõi trước đó";

        HttpStatus status = created ? HttpStatus.CREATED : HttpStatus.OK;

        return ResponseEntity.status(status).body(ApiResponse.success(message, Map.of("followed", true)));
    }

    @DeleteMapping("/followed-competitions/{competitionId}")
    public ResponseEntity<ApiResponse<Map<String, Boolean>>> unfollowCompetition(@PathVariable Long competitionId, Authentication auth) {

        boolean deleted = followService.unfollowCompetition(auth.getName(), competitionId);

        String message = deleted ? "Bỏ theo dõi giải đấu thành công" : "Giải đấu chưa được theo dõi";

        return ResponseEntity.ok(ApiResponse.success(message, Map.of("followed", false)));
    }
}