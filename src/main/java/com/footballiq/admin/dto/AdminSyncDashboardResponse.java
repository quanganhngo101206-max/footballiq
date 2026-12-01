package com.footballiq.admin.dto;

import java.time.Instant;
import java.util.List;

public record AdminSyncDashboardResponse(
        boolean syncRunning,
        SyncRunSummary latestRun,
        SyncRunSummary latestSuccessfulRun,
        List<SyncRunSummary> recentRuns
) {

    public record SyncRunSummary(
            Long id,
            String sourceName,
            String competitionName,
            String season,
            String status,
            Instant startedAt,
            Instant endedAt,
            Integer totalRecords,
            int processedRecords,
            int failedRecords,
            String errorSummary
    ) {
    }

    public record SyncTriggerResult(
            boolean accepted,
            SyncRunSummary run
    ) {
    }
}