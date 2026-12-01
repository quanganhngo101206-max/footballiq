package com.footballiq.competition.controller;

import com.footballiq.common.response.ApiResponse;
import com.footballiq.competition.dto.CompetitionDetailResponse;
import com.footballiq.competition.dto.CompetitionSeasonOption;
import com.footballiq.competition.service.CompetitionService;
import com.footballiq.competition.service.CompetitionSeasonService;
import com.footballiq.sync.config.SyncProperties;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/competitions")
public class CompetitionController {

    private final CompetitionService competitionService;
    private final CompetitionSeasonService competitionSeasonService;
    private final SyncProperties syncProperties;

    public CompetitionController(
            CompetitionService competitionService,
            CompetitionSeasonService competitionSeasonService,
            SyncProperties syncProperties
    ) {
        this.competitionService = competitionService;
        this.competitionSeasonService = competitionSeasonService;
        this.syncProperties = syncProperties;
    }

    @GetMapping("/{competitionId}")
    public ApiResponse<CompetitionDetailResponse> getCompetition(
            @PathVariable Long competitionId
    ) {
        return ApiResponse.success(
                "Competition retrieved successfully",
                competitionService.getDetail(competitionId)
        );
    }

    @GetMapping("/seasons")
    public ApiResponse<List<CompetitionSeasonOption>> getSeasons() {
        return ApiResponse.success(
                "Competition seasons retrieved successfully",
                competitionSeasonService.listCatalog(syncProperties.getSourceName())
        );
    }
}
