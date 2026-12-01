package com.footballiq.analysis.controller;

import com.footballiq.analysis.response.AnalysisResponse;
import com.footballiq.analysis.service.AnalysisService;
import com.footballiq.common.response.ApiResponse;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Profile("analysis")
@RestController
@RequestMapping("/api/v1/matches")
public class AnalysisController {
    private final AnalysisService analysisService;

    public AnalysisController(AnalysisService analysisService) {
        this.analysisService = analysisService;
    }

    @GetMapping("/{matchId}/analysis")
    public ApiResponse<AnalysisResponse> getCurrentAnalysis(@PathVariable Long matchId) {
        return analysisService.getCurrentAnalysis(matchId)
                .map(analysis -> ApiResponse.success("Analysis retrieved successfully", analysis))
                .orElseGet(() -> ApiResponse.success("No analysis available", null));
    }
}
