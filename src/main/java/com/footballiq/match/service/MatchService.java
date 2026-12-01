package com.footballiq.match.service;

import com.footballiq.common.exception.ResourceNotFoundException;
import com.footballiq.match.dto.MatchAnalysisData;
import com.footballiq.match.dto.MatchListResponse;
import com.footballiq.match.entity.Match;
import com.footballiq.match.model.MatchStatus;
import com.footballiq.match.repository.MatchRepository;
import com.footballiq.sync.repository.SyncRunRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
public class MatchService {
    private static final ZoneId VIETNAM_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    private final MatchRepository matchRepository;
    private final SyncRunRepository syncRunRepository;
    private final MatchFreshnessEvaluator matchFreshnessEvaluator;
    private final Clock clock;

    public MatchService(
            MatchRepository matchRepository,
            SyncRunRepository syncRunRepository,
            MatchFreshnessEvaluator matchFreshnessEvaluator,
            Clock clock
    ) {
        this.matchRepository = matchRepository;
        this.syncRunRepository = syncRunRepository;
        this.matchFreshnessEvaluator = matchFreshnessEvaluator;
        this.clock = clock;
    }

    @Transactional
    public List<Match> findBySourceNameAndExternalIdIn(
            String sourceName,
            Collection<String> externalIds
    ) {
        return matchRepository.findBySourceNameAndExternalIdIn(sourceName, externalIds);
    }

    @Transactional
    public List<Match> saveAll(Iterable<Match> matches) {
        return matchRepository.saveAll(matches);
    }

    @Transactional(readOnly = true)
    public List<MatchListResponse> getMatches() {
        return getMatches(null, null);
    }

    @Transactional(readOnly = true)
    public List<MatchListResponse> getMatches(LocalDate date) {
        return getMatches(date, null);
    }

    @Transactional(readOnly = true)
    public List<MatchListResponse> getMatches(LocalDate date, Long competitionSeasonId) {
        return getMatches(date, competitionSeasonId, null);
    }

    @Transactional(readOnly = true)
    public List<MatchListResponse> getMatches(LocalDate date, Long competitionSeasonId, Long competitionId) {
        return getMatches(date, competitionSeasonId, competitionId, VIETNAM_ZONE);
    }

    @Transactional(readOnly = true)
    public List<MatchListResponse> getMatches(
            LocalDate date,
            Long competitionSeasonId,
            Long competitionId,
            ZoneId timezone
    ) {
        Objects.requireNonNull(timezone, "timezone is required");

        if (date == null) {
            if (competitionSeasonId != null) {
                return toMatchListResponses(matchRepository.findAllByCompetitionSeason_IdOrderByMatchTimeAsc(competitionSeasonId), timezone);
            }
            if (competitionId != null) {
                return toMatchListResponses(matchRepository.findAllByCompetitionSeason_Competition_IdOrderByMatchTimeAsc(competitionId), timezone);
            }
            return toMatchListResponses(matchRepository.findAllByOrderByMatchTimeAsc(), timezone);
        }

        Instant start = date.atStartOfDay(timezone).toInstant();
        Instant end = date.plusDays(1).atStartOfDay(timezone).toInstant();
        Instant dateStart = date.atStartOfDay(ZoneOffset.UTC).toInstant();
        Instant dateEnd = date.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant();
        if (competitionSeasonId != null) {
            return toMatchListResponses(
                    matchRepository.findByCompetitionSeasonAndLocalDate(
                            competitionSeasonId, start, end, dateStart, dateEnd
                    ),
                    timezone
            );
        }
        if (competitionId != null) {
            return toMatchListResponses(
                    matchRepository.findByCompetitionAndLocalDate(
                            competitionId, start, end, dateStart, dateEnd
                    ),
                    timezone
            );
        }
        return toMatchListResponses(
                matchRepository.findForLocalDate(start, end, dateStart, dateEnd),
                timezone
        );
    }

    @Transactional(readOnly = true)
    public HomeMatchLists getHomeMatches(
            Long competitionSeasonId,
            Long competitionId,
            ZoneId timezone
    ) {
        Objects.requireNonNull(timezone, "timezone is required");

        List<Match> matches;
        if (competitionSeasonId != null) {
            matches = matchRepository.findAllByCompetitionSeason_IdOrderByMatchTimeAsc(
                    competitionSeasonId
            );
        } else {
            matches = matchRepository.findAllByOrderByMatchTimeAsc();
        }

        List<MatchListResponse> legacyMatches = toMatchListResponses(matches, timezone);
        if (competitionId == null) {
            return new HomeMatchLists(legacyMatches, legacyMatches);
        }

        var matchingMatchIds = matches.stream()
                .filter(match -> Objects.equals(
                        match.getCompetitionSeason().getCompetition().getId(),
                        competitionId
                ))
                .map(Match::getId)
                .collect(Collectors.toSet());
        List<MatchListResponse> sectionMatches = legacyMatches.stream()
                .filter(match -> matchingMatchIds.contains(match.id()))
                .toList();

        return new HomeMatchLists(legacyMatches, sectionMatches);
    }

    public record HomeMatchLists(
            List<MatchListResponse> legacyMatches,
            List<MatchListResponse> sectionMatches
    ) {
    }

    @Transactional(readOnly = true)
    public MatchAnalysisData getAnalysisData(Long matchId) {
        Match match = matchRepository.findById(matchId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Match not found with id: " + matchId));

        return new MatchAnalysisData(
                match.getId(),
                match.getExternalId(),
                match.getHomeTeam().getName(),
                match.getAwayTeam().getName(),
                match.getStatus(),
                match.getHomeScore(),
                match.getAwayScore(),
                match.getDurationMinutes(),
                match.getMatchTime()
        );
    }

    @Transactional(readOnly = true)
    public MatchListResponse getMatchDetail(Long id) {
        return getMatchDetail(id, VIETNAM_ZONE);
    }

    @Transactional(readOnly = true)
    public MatchListResponse getMatchDetail(Long id, ZoneId timezone) {
        Objects.requireNonNull(timezone, "timezone is required");
        Match match = matchRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Match not found with id: " + id));
        return toMatchListResponse(
                match,
                clock.instant(),
                latestSyncUnsuccessful(
                        match.getSourceName(),
                        match.getCompetitionSeason().getId()
                ),
                timezone
        );
    }

    private List<MatchListResponse> toMatchListResponses(List<Match> matches, ZoneId timezone) {
        Instant now = clock.instant();
        Map<SyncScope, Boolean> latestSyncUnsuccessful = new HashMap<>();

        for (Match match : matches) {
            SyncScope scope = new SyncScope(
                    match.getSourceName(),
                    match.getCompetitionSeason().getId()
            );
            latestSyncUnsuccessful.computeIfAbsent(
                    scope,
                    key -> latestSyncUnsuccessful(key.sourceName(), key.competitionSeasonId())
            );
        }

        return matches.stream()
                .map(match -> {
                    SyncScope scope = new SyncScope(
                            match.getSourceName(),
                            match.getCompetitionSeason().getId()
                    );
                    return toMatchListResponse(
                            match,
                            now,
                            latestSyncUnsuccessful.get(scope),
                            timezone
                    );
                })
                .toList();
    }

    private boolean latestSyncUnsuccessful(String sourceName, Long competitionSeasonId) {
        return syncRunRepository
                .findFirstBySourceNameAndCompetitionSeason_IdOrderByStartedAtDesc(
                        sourceName,
                        competitionSeasonId
                )
                .map(syncRun -> "FAILED".equals(syncRun.getStatus())
                        || "PARTIAL_SUCCESS".equals(syncRun.getStatus()))
                .orElse(false);
    }

    private MatchListResponse toMatchListResponse(
            Match match,
            Instant now,
            boolean latestSyncUnsuccessful,
            ZoneId timezone
    ) {
        MatchFreshnessEvaluator.FreshnessStatus freshness =
                matchFreshnessEvaluator.evaluate(
                        match.getLastSyncedAt(),
                        now,
                        latestSyncUnsuccessful
                );
        return new MatchListResponse(match.getId(),
                match.getHomeTeam().getName(),
                match.getAwayTeam().getName(),
                toMatchTime(match, timezone),
                match.isMatchTimeKnown(),
                match.getStatus(),
                match.getHomeScore(),
                match.getAwayScore(),
                freshness.name(),
                match.getLastSyncedAt() == null? null : match.getLastSyncedAt().atZone(timezone).toOffsetDateTime(),
                match.getCompetitionSeason().getCompetition().getName(),
                match.getCompetitionSeason().getSeason());
    }

    private static java.time.OffsetDateTime toMatchTime(Match match, ZoneId timezone) {
        if (!match.isMatchTimeKnown()) {
            return match.getMatchTime()
                    .atZone(ZoneOffset.UTC)
                    .toLocalDate()
                    .atStartOfDay(timezone)
                    .toOffsetDateTime();
        }
        return match.getMatchTime().atZone(timezone).toOffsetDateTime();
    }

    @Transactional(
            readOnly = true,
            propagation = Propagation.REQUIRES_NEW
    )
    public List<MatchListResponse> getRecentMatchesForTeam(Long teamId) {
        return getRecentMatchesForTeam(teamId, VIETNAM_ZONE);
    }

    @Transactional(
            readOnly = true,
            propagation = Propagation.REQUIRES_NEW
    )
    public List<MatchListResponse> getRecentMatchesForTeam(Long teamId, ZoneId timezone) {
        Objects.requireNonNull(timezone, "timezone is required");
        return toMatchListResponses(
                matchRepository.findRecentMatchesByTeamId(
                        teamId,
                        MatchStatus.FINISHED.name()
                ),
                timezone
        );
    }

    private record SyncScope(String sourceName, Long competitionSeasonId) {
    }
}
