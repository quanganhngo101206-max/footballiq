package com.footballiq.team.service;

import com.footballiq.common.exception.ResourceNotFoundException;
import com.footballiq.match.dto.MatchListResponse;
import com.footballiq.match.service.MatchService;
import com.footballiq.team.dto.TeamListResponse;
import com.footballiq.team.dto.TeamProfileResponse;
import com.footballiq.team.entity.Team;
import com.footballiq.team.repository.TeamRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;
import java.time.ZoneId;

@Service
public class TeamService {

    private static final Logger log = LoggerFactory.getLogger(TeamService.class);
    private static final ZoneId GUEST_TIMEZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    private final TeamRepository teamRepository;
    private final MatchService matchService;

    public TeamService(TeamRepository teamRepository, MatchService matchService) {
        this.teamRepository = teamRepository;
        this.matchService = matchService;
    }

    @Transactional
    public List<Team> findBySourceNameAndExternalIdIn(String sourceName, Collection<String> externalIds) {
        return teamRepository.findBySourceNameAndExternalIdIn(sourceName, externalIds);
    }

    @Transactional
    public List<Team> saveAll(Iterable<Team> teams) {
        return teamRepository.saveAll(teams);
    }

    @Transactional(readOnly = true)
    public Team getTeam(Long teamId) {
        return teamRepository.findById(teamId).orElseThrow(() -> new ResourceNotFoundException("Team not found with id: " + teamId));
    }

    @Transactional(readOnly = true)
    public List<TeamListResponse> getTeams() {
        return teamRepository.findAllByOrderByNameAsc().stream().map(team -> new TeamListResponse(team.getId(), team.getName())).toList();
    }

    @Transactional(readOnly = true)
    public List<TeamListResponse> getTeams(String search) {
        if (search == null || search.isBlank()) {
            return getTeams();
        }
        return teamRepository
                .findByNameContainingIgnoreCaseOrderByNameAsc(search.trim())
                .stream()
                .map(team -> new TeamListResponse(team.getId(), team.getName()))
                .toList();
    }

    public TeamProfileResponse getTeamProfile(Long teamId) {
        return getTeamProfile(teamId, GUEST_TIMEZONE);
    }

    public TeamProfileResponse getTeamProfile(Long teamId, ZoneId timezone) {
        Team team = getTeam(teamId);

        try {
            List<MatchListResponse> recentMatches = matchService.getRecentMatchesForTeam(teamId, timezone);

            String status = recentMatches.isEmpty() ? "EMPTY" : "SUCCESS";

            String message = recentMatches.isEmpty() ? "Chưa có trận đấu đã kết thúc" : null;

            return new TeamProfileResponse(team.getId(), team.getName(), status, message, recentMatches);

        } catch (RuntimeException exception) {
            log.error("Failed to load recent matches for team id={}", teamId, exception);

            return new TeamProfileResponse(team.getId(), team.getName(), "FAILED", "Không thể tải danh sách trận đấu gần đây", List.of());
        }
    }
}