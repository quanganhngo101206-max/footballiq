package com.footballiq.sync.service;

import com.footballiq.competition.entity.CompetitionSeason;
import com.footballiq.competition.service.CompetitionSeasonService;
import com.footballiq.match.entity.Match;
import com.footballiq.match.service.MatchService;
import com.footballiq.sync.config.SyncProperties;
import com.footballiq.sync.entity.SyncRun;
import com.footballiq.sync.model.FootballMatchData;
import com.footballiq.sync.provider.FootballApiException;
import com.footballiq.sync.provider.FootballApiProvider;
import com.footballiq.sync.repository.SyncRunRepository;
import com.footballiq.team.entity.Team;
import com.footballiq.team.service.TeamService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class SyncService {

    private static final Logger log = LoggerFactory.getLogger(SyncService.class);
    private static final int BATCH_SIZE = 50;

    private static class SyncProgress {
        private int total;
        private int processed;
    }

    private final FootballApiProvider footballApiProvider;
    private final TeamService teamService;
    private final MatchService matchService;
    private final SyncRunRepository syncRunRepository;
    private final SyncProperties syncProperties;
    private final TransactionTemplate transactionTemplate;
    private final Clock clock;
    private final CompetitionSeasonService competitionSeasonService;

    public SyncService(FootballApiProvider footballApiProvider, TeamService teamService, MatchService matchService, SyncRunRepository syncRunRepository, SyncProperties syncProperties, TransactionTemplate transactionTemplate, Clock clock, CompetitionSeasonService competitionSeasonService) {
        this.footballApiProvider = footballApiProvider;
        this.teamService = teamService;
        this.matchService = matchService;
        this.syncRunRepository = syncRunRepository;
        this.syncProperties = syncProperties;
        this.transactionTemplate = transactionTemplate;
        this.clock = clock;
        this.competitionSeasonService = competitionSeasonService;
    }

    public List<SyncRun> syncDueEnabledSeasons() {
        Instant cutoff = clock.instant().minus(syncProperties.getMinimumInterval());
        List<SyncRun> runs = new ArrayList<>();
        for (CompetitionSeason season : competitionSeasonService.findSyncEnabled()) {
            boolean due = syncRunRepository
                    .findFirstBySourceNameAndCompetitionSeason_IdOrderByStartedAtDesc(
                            syncProperties.getSourceName(),
                            season.getId()
                    )
                    .map(lastRun -> !lastRun.getStartedAt().isAfter(cutoff))
                    .orElse(true);
            if (due) {
                SyncRun run = sync(season);
                if (run != null) {
                    runs.add(run);
                }
            }
        }
        return List.copyOf(runs);
    }

    public SyncRun sync(CompetitionSeason competitionSeason) {
        SyncRun syncRun;

        try {
            syncRun = startSyncRun(competitionSeason);
        } catch (Exception e) {
            log.error("Cannot start sync for competition season id={}",
                    competitionSeason == null ? null : competitionSeason.getId(), e);
            return null;
        }

        if (syncRun == null) {
            log.error("Failed to create SyncRun, aborting sync");
            return null;
        }

        SyncProgress progress = new SyncProgress();

        try {
            runSync(syncRun, progress);
        } catch (Exception e) {
            log.error("Unexpected error during sync, marking SyncRun id={} as FAILED", syncRun.getId(), e);

            String status;
            if (progress.total > 0 && progress.processed == progress.total) {
                status = "SUCCESS";
            } else if (progress.processed > 0) {
                status = "PARTIAL_SUCCESS";
            } else {
                status = "FAILED";
            }

            finishSyncRun(syncRun, status, progress.total, progress.processed, "Unexpected error: " + e.getMessage());
        }
        return syncRun;
    }

    private void runSync(SyncRun syncRun, SyncProgress progress) {
        FootballApiProvider.FetchResult fetched;

        try {
            fetched = footballApiProvider.fetchMatches(
                    syncRun.getCompetitionSeason().getCompetition().getExternalId(),
                    syncRun.getCompetitionSeason().getSeason()
            );
        } catch (FootballApiException e) {
            log.error("Provider failed during sync: {}", e.getMessage());
            finishSyncRun(syncRun, "FAILED", 0, 0, e.getMessage());
            return;
        }

        List<FootballMatchData> valid = new ArrayList<>(fetched.matches().size());
        int invalid = fetched.invalidCount();

        for (FootballMatchData data : fetched.matches()) {
            String problem = validate(data);

            if (problem == null) {
                valid.add(data);
            } else {
                invalid++;
                String matchId = data == null ? "null" : data.sourceMatchId();

                log.warn("Skipping invalid match id={}: {}", matchId, problem);
            }
        }

        int total = valid.size() + invalid;
        progress.total = total;

        if (total == 0) {
            log.info("Provider returned a valid empty list, marking SUCCESS");
            finishSyncRun(syncRun, "SUCCESS", 0, 0, null);
            return;
        }

        Instant syncTime = clock.instant();
        int processed = 0;
        int saveFailed = 0;

        for (int start = 0; start < valid.size(); start += BATCH_SIZE) {
            int end = Math.min(start + BATCH_SIZE, valid.size());

            List<FootballMatchData> batch = valid.subList(start, end);

            if (saveMatchBatch(batch, syncTime, syncRun.getCompetitionSeason())) {
                processed += batch.size();
                progress.processed = processed;
            } else {
                saveFailed += batch.size();
            }
        }

        String finalStatus;

        if (processed == total) {
            finalStatus = "SUCCESS";
        } else if (processed > 0) {
            finalStatus = "PARTIAL_SUCCESS";
        } else {
            finalStatus = "FAILED";
        }
        finishSyncRun(syncRun, finalStatus, total, processed, buildErrorSummary(invalid, saveFailed));
    }

    private static String buildErrorSummary(int invalid, int saveFailed) {
        List<String> parts = new ArrayList<>();

        if (invalid > 0) {
            parts.add(invalid + " invalid record(s) skipped");
        }

        if (saveFailed > 0) {
            parts.add(saveFailed + " record(s) failed to save");
        }

        return parts.isEmpty() ? null : String.join("; ", parts);
    }

    private static String validate(FootballMatchData data) {
        if (data == null) {
            return "match data is missing";
        }

        if (isBlank(data.sourceMatchId()) || data.sourceMatchId().length() > 100) {
            return "match id is missing or longer than 100 characters";
        }

        String homeProblem = validateTeam(data.homeTeam());

        if (homeProblem != null) {
            return "home team: " + homeProblem;
        }

        String awayProblem = validateTeam(data.awayTeam());

        if (awayProblem != null) {
            return "away team: " + awayProblem;
        }

        if (data.homeTeam().sourceTeamId().equals(data.awayTeam().sourceTeamId())) {
            return "home and away team are the same";
        }

        if (data.matchTime() == null) {
            return "match time is missing";
        }

        if (isBlank(data.rawStatus()) || data.rawStatus().length() > 30) {
            return "status is missing or longer than 30 characters";
        }

        if (data.status() == null) {
            return "mapped match status is missing";
        }

        Integer home = data.scoreHome();
        Integer away = data.scoreAway();

        if ((home == null) != (away == null)) {
            return "only one of the two scores is present";
        }

        if (home != null && (home < 0 || away < 0)) {
            return "score is negative";
        }

        if (data.durationMinutes() != null && data.durationMinutes() <= 0) {
            return "duration must be positive";
        }

        return null;
    }

    private static String validateTeam(FootballMatchData.TeamData team) {
        if (team == null) {
            return "team is missing";
        }

        if (isBlank(team.sourceTeamId()) || team.sourceTeamId().length() > 100) {
            return "id is missing or longer than 100 characters";
        }

        if (isBlank(team.name()) || team.name().length() > 200) {
            return "name is missing or longer than 200 characters";
        }

        return null;
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private SyncRun startSyncRun(CompetitionSeason competitionSeason) {
        if (competitionSeason == null) {
            throw new IllegalArgumentException("Competition season is required");
        }
        return transactionTemplate.execute(status -> {
            SyncRun syncRun = new SyncRun();
            syncRun.setSourceName(syncProperties.getSourceName());
            syncRun.setCompetitionSeason(competitionSeason);
            syncRun.setStatus("RUNNING");
            syncRun.setStartedAt(clock.instant());

            return syncRunRepository.save(syncRun);
        });
    }

    private boolean saveMatchBatch(List<FootballMatchData> batch, Instant syncTime, CompetitionSeason competitionSeason) {
        try {
            transactionTemplate.executeWithoutResult(status -> upsertBatch(batch, syncTime, competitionSeason));

            return true;
        } catch (Exception e) {
            log.error("Failed to save batch containing {} match(es): {}", batch.size(), e.getMessage(), e);

            return false;
        }
    }

    /**
     * Runs inside the batch transaction.
     * Loads every Team and Match the batch refers to with one query each,
     * then upserts from in-memory maps.
     */
    private void upsertBatch(List<FootballMatchData> batch, Instant syncTime, CompetitionSeason competitionSeason) {
        String sourceName = syncProperties.getSourceName();

        Set<String> teamIds = new HashSet<>();
        Set<String> matchIds = new HashSet<>();

        for (FootballMatchData data : batch) {
            teamIds.add(data.homeTeam().sourceTeamId());
            teamIds.add(data.awayTeam().sourceTeamId());
            matchIds.add(data.sourceMatchId());
        }

        Map<String, Team> teams = teamService.findBySourceNameAndExternalIdIn(sourceName, teamIds).stream().collect(Collectors.toMap(Team::getExternalId, Function.identity()));

        Map<String, Match> matches = matchService.findBySourceNameAndExternalIdIn(sourceName, matchIds).stream().collect(Collectors.toMap(Match::getExternalId, Function.identity()));

        List<Team> newTeams = new ArrayList<>();

        // Xử lý Team trước để đảm bảo Match có đủ homeTeam và awayTeam.
        for (FootballMatchData data : batch) {
            upsertTeam(teams, data.homeTeam(), syncTime, newTeams);
            upsertTeam(teams, data.awayTeam(), syncTime, newTeams);
        }

        if (!newTeams.isEmpty()) {
            teamService.saveAll(newTeams);
        }

        List<Match> newMatches = new ArrayList<>();

        // Sau khi xử lý Team mới, tiếp tục xử lý Match.
        for (FootballMatchData data : batch) {
            Team homeTeam = teams.get(data.homeTeam().sourceTeamId());
            Team awayTeam = teams.get(data.awayTeam().sourceTeamId());

            upsertMatch(matches, data, homeTeam, awayTeam, competitionSeason, syncTime, newMatches);
        }

        if (!newMatches.isEmpty()) {
            matchService.saveAll(newMatches);
        }
    }

    private Team upsertTeam(Map<String, Team> teams, FootballMatchData.TeamData teamData, Instant syncTime, List<Team> newTeams) {
        Team team = teams.get(teamData.sourceTeamId());

        if (team == null) {
            team = new Team();
            team.setExternalId(teamData.sourceTeamId());
            team.setSourceName(syncProperties.getSourceName());
            team.setName(teamData.name());
            team.setLastSyncedAt(syncTime);
            team.setContentChangedAt(syncTime);

            teams.put(team.getExternalId(), team);
            newTeams.add(team);

            return team;
        }

        if (!Objects.equals(team.getName(), teamData.name())) {
            team.setName(teamData.name());
            team.setContentChangedAt(syncTime);
        }

        team.setLastSyncedAt(syncTime);

        return team;
    }

    private void upsertMatch(Map<String, Match> matches, FootballMatchData data, Team homeTeam, Team awayTeam, CompetitionSeason competitionSeason, Instant syncTime, List<Match> newMatches) {
        Match match = matches.get(data.sourceMatchId());

        if (match == null) {
            match = new Match();
            match.setExternalId(data.sourceMatchId());
            match.setSourceName(syncProperties.getSourceName());

            applyContent(match, data, homeTeam, awayTeam, competitionSeason);

            match.setLastSyncedAt(syncTime);
            match.setContentChangedAt(syncTime);

            matches.put(match.getExternalId(), match);
            newMatches.add(match);

            return;
        }

        if (hasMatchContentChanged(match, data, homeTeam, awayTeam, competitionSeason)) {
            applyContent(match, data, homeTeam, awayTeam, competitionSeason);

            match.setContentChangedAt(syncTime);
        }

        match.setLastSyncedAt(syncTime);
    }

    private void applyContent(Match match, FootballMatchData data, Team homeTeam, Team awayTeam, CompetitionSeason competitionSeason) {
        match.setHomeTeam(homeTeam);
        match.setAwayTeam(awayTeam);
        match.setCompetitionSeason(competitionSeason);
        match.setMatchTime(data.matchTime());
        match.setMatchTimeKnown(data.matchTimeKnown());
        match.setStatus(data.status().name());
        match.setHomeScore(data.scoreHome());
        match.setAwayScore(data.scoreAway());
        match.setDurationMinutes(data.durationMinutes());
    }

    private boolean hasMatchContentChanged(Match existing, FootballMatchData data, Team homeTeam, Team awayTeam, CompetitionSeason competitionSeason) {
        Long existingSeasonId = existing.getCompetitionSeason() == null ? null : existing.getCompetitionSeason().getId();

        return !Objects.equals(existing.getMatchTime(), data.matchTime())
                || existing.isMatchTimeKnown() != data.matchTimeKnown()
                || !Objects.equals(existing.getStatus(), data.status().name())
                || !Objects.equals(existing.getHomeScore(), data.scoreHome())
                || !Objects.equals(existing.getAwayScore(), data.scoreAway())
                || !Objects.equals(existing.getDurationMinutes(), data.durationMinutes())
                || !Objects.equals(existing.getHomeTeam().getId(), homeTeam.getId())
                || !Objects.equals(existing.getAwayTeam().getId(), awayTeam.getId())
                || !Objects.equals(existingSeasonId, competitionSeason.getId());
    }

    private void finishSyncRun(SyncRun syncRun, String status, int total, int processed, String errorSummary) {
        try {
            transactionTemplate.executeWithoutResult(s -> {
                syncRun.setStatus(status);
                syncRun.setEndedAt(clock.instant());
                syncRun.setTotalRecords(total);
                syncRun.setProcessedRecords(processed);
                syncRun.setFailedRecords(total - processed);
                syncRun.setErrorSummary(errorSummary);

                syncRunRepository.save(syncRun);
            });
        } catch (Exception e) {
            log.error("CRITICAL: Failed to update SyncRun id={} to status={}: {}", syncRun.getId(), status, e.getMessage(), e);
        }
    }
}