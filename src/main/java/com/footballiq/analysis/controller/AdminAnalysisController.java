package com.footballiq.analysis.controller;

import com.footballiq.analysis.response.AnalysisResponse;
import com.footballiq.analysis.service.AnalysisService;
import com.footballiq.common.response.ApiResponse;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Profile("analysis")
@RestController
@RequestMapping("/api/v1/admin/matches")
public class AdminAnalysisController {

    private final AnalysisService analysisService;

    public AdminAnalysisController(AnalysisService analysisService) {
        this.analysisService = analysisService;
    }

    @PostMapping("/{matchId}/analysis")
    public ResponseEntity<ApiResponse<AnalysisResponse>> createAnalysis(@PathVariable Long matchId) {
        AnalysisResponse response = analysisService.createAnalysis(matchId);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Analysis created successfully", response));
    }

    @PostMapping("/{matchId}/analysis/regenerate")
    public ResponseEntity<ApiResponse<AnalysisResponse>> regenerateAnalysis(@PathVariable Long matchId) {
        AnalysisResponse response = analysisService.regenerateAnalysis(matchId);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Analysis regenerated successfully", response));
    }
}
