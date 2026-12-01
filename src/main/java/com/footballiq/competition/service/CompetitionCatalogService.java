package com.footballiq.competition.service;

import com.footballiq.sync.config.SyncProperties;
import com.footballiq.sync.model.FootballCompetitionData;
import com.footballiq.sync.provider.CompetitionCatalogProvider;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CompetitionCatalogService {

    private final CompetitionCatalogProvider catalogProvider;
    private final CompetitionSeasonService competitionSeasonService;
    private final SyncProperties syncProperties;

    public CompetitionCatalogService(
            CompetitionCatalogProvider catalogProvider,
            CompetitionSeasonService competitionSeasonService,
            SyncProperties syncProperties
    ) {
        this.catalogProvider = catalogProvider;
        this.competitionSeasonService = competitionSeasonService;
        this.syncProperties = syncProperties;
    }

    public RefreshResult refresh() {
        List<FootballCompetitionData> catalog = catalogProvider.fetchCatalog();
        int seasonCount = competitionSeasonService.upsertCatalog(
                syncProperties.getSourceName(),
                catalog
        );
        return new RefreshResult(catalog.size(), seasonCount);
    }

    public record RefreshResult(int competitions, int seasons) {
    }
}
