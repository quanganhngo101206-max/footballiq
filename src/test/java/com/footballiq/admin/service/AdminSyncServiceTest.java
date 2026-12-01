package com.footballiq.admin.service;

import com.footballiq.competition.entity.CompetitionSeason;
import com.footballiq.competition.service.CompetitionSeasonService;
import com.footballiq.sync.repository.SyncRunRepository;
import com.footballiq.sync.scheduler.SyncScheduler;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminSyncServiceTest {

    @Mock
    private SyncRunRepository syncRunRepository;

    @Mock
    private SyncScheduler syncScheduler;

    @Mock
    private CompetitionSeasonService competitionSeasonService;

    @InjectMocks
    private AdminSyncService adminSyncService;

    @Test
    void triggerSync_passesSelectedEnabledSeasonToScheduler() {
        Long seasonId = 12L;
        CompetitionSeason season = new CompetitionSeason();
        season.setSyncEnabled(true);
        when(competitionSeasonService.findById(seasonId)).thenReturn(season);
        when(syncScheduler.tryRunSyncWithResult(season))
                .thenReturn(new SyncScheduler.SyncAttempt(false, null));

        assertFalse(adminSyncService.triggerSync(seasonId).accepted());

        verify(syncScheduler).tryRunSyncWithResult(season);
    }

    @Test
    void triggerSync_doesNotScheduleDisabledSeason() {
        Long seasonId = 12L;
        when(competitionSeasonService.findById(seasonId))
                .thenReturn(new CompetitionSeason());

        assertFalse(adminSyncService.triggerSync(seasonId).accepted());

        verifyNoInteractions(syncScheduler);
    }
}
