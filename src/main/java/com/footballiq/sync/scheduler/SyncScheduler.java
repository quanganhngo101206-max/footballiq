package com.footballiq.sync.scheduler;

import com.footballiq.sync.entity.SyncRun;
import com.footballiq.sync.service.SyncService;
import com.footballiq.competition.entity.CompetitionSeason;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.concurrent.atomic.AtomicBoolean;

@Component
@Profile("!ai-lab")
public class SyncScheduler {

    private static final Logger log = LoggerFactory.getLogger(SyncScheduler.class);

    private final AtomicBoolean running = new AtomicBoolean(false);
    private final SyncService syncService;

    public SyncScheduler(SyncService syncService) {
        this.syncService = syncService;
    }

    @Scheduled(cron = "${sync.cron}")
    public void scheduledSync() {
        if (!running.compareAndSet(false, true)) {
            log.warn("Sync already running, skipping this trigger");
            return;
        }

        try {
            log.info("Scheduled sync started");
            int processed = syncService.syncDueEnabledSeasons().size();
            log.info("Scheduled sync finished; {} due competition season(s) processed", processed);
        } finally {
            running.set(false);
        }
    }

    public SyncAttempt tryRunSyncWithResult(CompetitionSeason season) {
        if (!running.compareAndSet(false, true)) {
            return new SyncAttempt(false, null);
        }

        try {
            return new SyncAttempt(true, syncService.sync(season));
        } finally {
            running.set(false);
        }
    }

    public boolean isRunning() {
        return running.get();
    }

    public record SyncAttempt(boolean acquired, SyncRun syncRun) {
    }
}