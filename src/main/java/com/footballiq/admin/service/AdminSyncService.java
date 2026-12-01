package com.footballiq.admin.service;

import com.footballiq.admin.dto.AdminSyncDashboardResponse;
import com.footballiq.competition.entity.CompetitionSeason;
import com.footballiq.competition.service.CompetitionSeasonService;
import com.footballiq.sync.entity.SyncRun;
import com.footballiq.sync.repository.SyncRunRepository;
import com.footballiq.sync.scheduler.SyncScheduler;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@Profile("!ai-lab")
public class AdminSyncService {

    private final SyncRunRepository syncRunRepository;
    private final SyncScheduler syncScheduler;
    private final CompetitionSeasonService competitionSeasonService;

    public AdminSyncService(
            SyncRunRepository syncRunRepository,
            SyncScheduler syncScheduler,
            CompetitionSeasonService competitionSeasonService
    ) {
        this.syncRunRepository = syncRunRepository;
        this.syncScheduler = syncScheduler;
        this.competitionSeasonService = competitionSeasonService;
    }

    public AdminSyncDashboardResponse getDashboard() {
        return new AdminSyncDashboardResponse(
                syncScheduler.isRunning(),
                syncRunRepository.findFirstByOrderByStartedAtDesc()
                        .map(this::toSummary)
                        .orElse(null),
                syncRunRepository.findFirstByStatusOrderByEndedAtDesc("SUCCESS")
                        .map(this::toSummary)
                        .orElse(null),
                getRecentRuns()
        );
    }

    public List<AdminSyncDashboardResponse.SyncRunSummary> getRecentRuns() {
        return syncRunRepository.findTop10ByOrderByStartedAtDesc()
                .stream()
                .map(this::toSummary)
                .toList();
    }

    public AdminSyncDashboardResponse.SyncTriggerResult triggerSync(Long seasonId) {
        CompetitionSeason season = competitionSeasonService.findById(seasonId);
        if (!season.isSyncEnabled()) {
            return new AdminSyncDashboardResponse.SyncTriggerResult(false, null);
        }

        SyncScheduler.SyncAttempt attempt =
                syncScheduler.tryRunSyncWithResult(season);

        if (!attempt.acquired()) {
            return new AdminSyncDashboardResponse.SyncTriggerResult(
                    false,
                    null
            );
        }

        if (attempt.syncRun() == null) {
            return new AdminSyncDashboardResponse.SyncTriggerResult(
                    true,
                    null
            );
        }

        return new AdminSyncDashboardResponse.SyncTriggerResult(
                true,
                toSummary(attempt.syncRun())
        );
    }

    private AdminSyncDashboardResponse.SyncRunSummary toSummary(SyncRun run) {
        return new AdminSyncDashboardResponse.SyncRunSummary(
                run.getId(),
                run.getSourceName(),
                run.getCompetitionSeason() == null
                        ? null
                        : run.getCompetitionSeason().getCompetition().getName(),
                run.getCompetitionSeason() == null
                        ? null
                        : run.getCompetitionSeason().getSeason(),
                run.getStatus(),
                run.getStartedAt(),
                run.getEndedAt(),
                run.getTotalRecords(),
                run.getProcessedRecords(),
                run.getFailedRecords(),
                run.getErrorSummary()
        );
    }
}