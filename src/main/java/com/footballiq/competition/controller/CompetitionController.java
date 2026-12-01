package com.footballiq.competition.controller;

import com.footballiq.common.response.ApiResponse;
import com.footballiq.competition.dto.CompetitionSeasonOption;
import com.footballiq.competition.service.CompetitionSeasonService;
import com.footballiq.sync.config.SyncProperties;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/competitions")
public class CompetitionController {

    private final CompetitionSeasonService competitionSeasonService;
    private final SyncProperties syncProperties;

    public CompetitionController(
            CompetitionSeasonService competitionSeasonService,
            SyncProperties syncProperties
    ) {
        this.competitionSeasonService = competitionSeasonService;
        this.syncProperties = syncProperties;
    }

    @GetMapping("/seasons")
    public ApiResponse<List<CompetitionSeasonOption>> getSeasons() {
        return ApiResponse.success(
                "Competition seasons retrieved successfully",
                competitionSeasonService.listCatalog(syncProperties.getSourceName())
        );
    }
}
