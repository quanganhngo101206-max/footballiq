package com.footballiq.analysis.service;

import com.footballiq.analysis.entity.AIAnalysisVersion;
import com.footballiq.analysis.provider.AIProvider;
import com.footballiq.analysis.repository.AIAnalysisVersionRepository;
import com.footballiq.common.exception.BusinessException;
import com.footballiq.match.dto.MatchAnalysisData;
import com.footballiq.match.entity.Match;
import com.footballiq.match.service.MatchService;
import com.footballiq.sync.provider.FootballApiProvider;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.TransactionCallback;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.json.JsonMapper;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.List;
import com.footballiq.sync.provider.FootballApiProvider.EventFetchResult;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AnalysisServiceTest {

    @Mock private AIAnalysisVersionRepository analysisRepository;
    @Mock private MatchService matchService;
    @Mock private FootballApiProvider footballApiProvider;
    @Mock private AIProvider aiProvider;
    @Mock private TransactionTemplate transactionTemplate;
    @Mock private EntityManager entityManager;

    private AnalysisService analysisService;
    private MatchAnalysisData validMatch;
    private Match matchEntity;

    private static final String VALID_OUTPUT = """
            {
              "confirmedFacts": {
                "homeTeam": "Arsenal",
                "awayTeam": "Chelsea",
                "score": "2-1",
                "durationMinutes": 95,
                "summary": "Arsenal thắng Chelsea với tỷ số 2-1."
              },
              "dataBasedAssessment": ["Arsenal ghi nhiều hơn Chelsea một bàn."],
              "cannotConclude": ["Không đủ dữ liệu để kết luận về chiến thuật."]
            }
            """;

    @BeforeEach
    void setUp() {
        analysisService = new AnalysisService(
                analysisRepository,
                matchService,
                footballApiProvider,
                aiProvider,
                JsonMapper.builder().build(),
                transactionTemplate,
                entityManager,
                Clock.fixed(Instant.parse("2026-11-09T06:00:00Z"), ZoneOffset.UTC),
                "test-provider"
        );
        lenient().when(footballApiProvider.fetchEvents("pitch-match-10"))
                .thenReturn(new EventFetchResult(false, List.of()));
        validMatch = new MatchAnalysisData(
                10L, "pitch-match-10", "Arsenal", "Chelsea", "FINISHED", 2, 1, 95,
                Instant.parse("2026-11-08T16:30:00Z")
        );
        matchEntity = new Match();
        matchEntity.setId(10L);
    }

    @Test
    void getCurrentAnalysis_shouldReturnEmptyWhenMatchHasNoCurrentVersion() {
        when(matchService.getAnalysisData(10L)).thenReturn(validMatch);
        when(analysisRepository.findByMatch_IdAndCurrentTrue(10L)).thenReturn(Optional.empty());

        var response = analysisService.getCurrentAnalysis(10L);

        assertTrue(response.isEmpty());
        verifyNoInteractions(aiProvider);
    }

    @Test
    void createAnalysis_shouldAllowMissingDurationWhenAIOutputAlsoHasNullDuration() {
        MatchAnalysisData matchWithoutDuration = new MatchAnalysisData(
                10L,
                "pitch-match-10",
                "Arsenal",
                "Chelsea",
                "FINISHED",
                2,
                1,
                null,
                validMatch.matchTime()
        );

        String outputWithoutDuration = VALID_OUTPUT.replace(
                "\"durationMinutes\": 95",
                "\"durationMinutes\": null"
        );

        when(matchService.getAnalysisData(10L)).thenReturn(matchWithoutDuration);
        when(analysisRepository.existsByMatch_Id(10L)).thenReturn(false, false);
        when(aiProvider.generate(anyString())).thenReturn(outputWithoutDuration);
        when(entityManager.getReference(Match.class, 10L)).thenReturn(matchEntity);
        when(analysisRepository.saveAndFlush(any(AIAnalysisVersion.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(transactionTemplate.execute(any(TransactionCallback.class))).thenAnswer(invocation -> {
            TransactionCallback<?> callback = invocation.getArgument(0);
            return callback.doInTransaction(mock(TransactionStatus.class));
        });

        var response = analysisService.createAnalysis(10L);

        assertEquals(10L, response.matchId());

        verify(aiProvider).generate(anyString());
        verify(analysisRepository).saveAndFlush(argThat(version ->
                version.isCurrent()
                        && version.getInputSnapshot().contains("\"durationMinutes\":null")
        ));
    }

    @Test
    void createAnalysis_shouldRejectInventedDurationWhenInputHasNoDuration() {
        MatchAnalysisData matchWithoutDuration = new MatchAnalysisData(
                10L,
                "pitch-match-10",
                "Arsenal",
                "Chelsea",
                "FINISHED",
                2,
                1,
                null,
                validMatch.matchTime()
        );

        when(matchService.getAnalysisData(10L)).thenReturn(matchWithoutDuration);
        when(analysisRepository.existsByMatch_Id(10L)).thenReturn(false);
        when(aiProvider.generate(anyString())).thenReturn(VALID_OUTPUT);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> analysisService.createAnalysis(10L)
        );

        assertEquals(HttpStatus.BAD_GATEWAY, exception.getStatus());
        verify(aiProvider).generate(anyString());
        verify(analysisRepository, never()).saveAndFlush(any());
    }

    @Test
    void createAnalysis_shouldRejectFractionalDurationFromAI() {
        when(matchService.getAnalysisData(10L)).thenReturn(validMatch);
        when(analysisRepository.existsByMatch_Id(10L)).thenReturn(false);
        when(aiProvider.generate(anyString()))
                .thenReturn(VALID_OUTPUT.replace(
                        "\"durationMinutes\": 95",
                        "\"durationMinutes\": 90.5"
                ));

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> analysisService.createAnalysis(10L)
        );

        assertEquals(HttpStatus.BAD_GATEWAY, exception.getStatus());
        verify(aiProvider).generate(anyString());
        verify(analysisRepository, never()).saveAndFlush(any());
    }

    @Test
    void createAnalysis_shouldRejectUnfinishedMatch() {
        when(matchService.getAnalysisData(10L)).thenReturn(new MatchAnalysisData(
                10L, "pitch-match-10", "Arsenal", "Chelsea", "NOT_STARTED", 2, 1, 95,
                validMatch.matchTime()
        ));

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> analysisService.createAnalysis(10L)
        );

        assertEquals(HttpStatus.UNPROCESSABLE_ENTITY, exception.getStatus());
        verifyNoInteractions(aiProvider);
    }

    @Test
    void createAnalysis_shouldRejectInvalidJsonFromAI() {
        when(matchService.getAnalysisData(10L)).thenReturn(validMatch);
        when(analysisRepository.existsByMatch_Id(10L)).thenReturn(false);
        when(aiProvider.generate(anyString())).thenReturn("not-json");

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> analysisService.createAnalysis(10L)
        );

        assertEquals(HttpStatus.BAD_GATEWAY, exception.getStatus());
        verify(analysisRepository, never()).saveAndFlush(any());
    }

    @Test
    void createAnalysis_shouldRejectScoreMismatchFromAI() {
        when(matchService.getAnalysisData(10L)).thenReturn(validMatch);
        when(analysisRepository.existsByMatch_Id(10L)).thenReturn(false);
        when(aiProvider.generate(anyString())).thenReturn(VALID_OUTPUT.replace("2-1", "3-1"));

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> analysisService.createAnalysis(10L)
        );

        assertEquals(HttpStatus.BAD_GATEWAY, exception.getStatus());
        verify(analysisRepository, never()).saveAndFlush(any());
    }

    @Test
    void createAnalysis_shouldSaveOneCurrentVersionWhenOutputIsValid() {
        when(matchService.getAnalysisData(10L)).thenReturn(validMatch);
        when(analysisRepository.existsByMatch_Id(10L)).thenReturn(false, false);
        when(aiProvider.generate(anyString())).thenReturn(VALID_OUTPUT);
        when(entityManager.getReference(Match.class, 10L)).thenReturn(matchEntity);
        when(analysisRepository.saveAndFlush(any(AIAnalysisVersion.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(transactionTemplate.execute(any(TransactionCallback.class))).thenAnswer(invocation -> {
            TransactionCallback<?> callback = invocation.getArgument(0);
            return callback.doInTransaction(mock(TransactionStatus.class));
        });

        var response = analysisService.createAnalysis(10L);

        assertEquals(10L, response.matchId());
        assertEquals("test-provider", response.aiProvider());
        assertEquals(Instant.parse("2026-11-09T06:00:00Z"), response.createdAt());
        verify(analysisRepository).saveAndFlush(argThat(version ->
                version.isCurrent()
                        && version.getMatch().getId().equals(10L)
                        && version.getInputSnapshot().contains("durationMinutes")
        ));
    }

    @Test
    void regenerateAnalysis_shouldDemoteOldVersionBeforeSavingNewCurrentVersion() {
        AIAnalysisVersion oldVersion = new AIAnalysisVersion();
        oldVersion.setMatch(matchEntity);
        oldVersion.setCurrent(true);
        when(matchService.getAnalysisData(10L)).thenReturn(validMatch);
        when(analysisRepository.existsByMatch_Id(10L)).thenReturn(true);
        when(aiProvider.generate(anyString())).thenReturn(VALID_OUTPUT);
        when(analysisRepository.findCurrentForUpdate(10L)).thenReturn(Optional.of(oldVersion));
        when(entityManager.getReference(Match.class, 10L)).thenReturn(matchEntity);
        when(analysisRepository.saveAndFlush(any(AIAnalysisVersion.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(transactionTemplate.execute(any(TransactionCallback.class))).thenAnswer(invocation -> {
            TransactionCallback<?> callback = invocation.getArgument(0);
            return callback.doInTransaction(mock(TransactionStatus.class));
        });

        var response = analysisService.regenerateAnalysis(10L);

        assertEquals(10L, response.matchId());
        assertFalse(oldVersion.isCurrent());
        verify(analysisRepository, times(2)).saveAndFlush(any(AIAnalysisVersion.class));
    }

    @Test
    void regenerateAnalysis_shouldRejectWhenNoPreviousVersionExists() {
        when(matchService.getAnalysisData(10L)).thenReturn(validMatch);
        when(analysisRepository.existsByMatch_Id(10L)).thenReturn(false);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> analysisService.regenerateAnalysis(10L)
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatus());
        verifyNoInteractions(aiProvider);
    }

    @Test
    void getCurrentAnalyses_shouldReturnCurrentVersions() {
        AIAnalysisVersion version = new AIAnalysisVersion();
        version.setMatch(matchEntity);
        version.setContent(VALID_OUTPUT);
        version.setAiProvider("test-provider");
        version.setCurrent(true);
        version.setCreatedAt(Instant.parse("2026-11-10T04:00:00Z"));

        when(analysisRepository.findAllByCurrentTrueOrderByCreatedAtDesc())
                .thenReturn(List.of(version));

        var responses = analysisService.getCurrentAnalyses();

        assertEquals(1, responses.size());
        assertEquals(10L, responses.get(0).matchId());
        assertEquals(VALID_OUTPUT, responses.get(0).content());
        assertEquals("test-provider", responses.get(0).aiProvider());

        verifyNoInteractions(matchService, footballApiProvider, aiProvider);
    }
}
