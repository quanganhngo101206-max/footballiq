package com.footballiq.analysis.service;

import com.footballiq.analysis.entity.AIAnalysisVersion;
import com.footballiq.analysis.provider.AIProvider;
import com.footballiq.analysis.provider.AIProvider.AIProviderException;
import com.footballiq.analysis.repository.AIAnalysisVersionRepository;
import com.footballiq.analysis.response.AnalysisResponse;
import com.footballiq.common.exception.BusinessException;
import com.footballiq.match.dto.MatchAnalysisData;
import com.footballiq.match.entity.Match;
import com.footballiq.match.service.MatchService;
import com.footballiq.sync.provider.FootballApiProvider;
import com.footballiq.sync.provider.FootballApiProvider.EventFetchResult;
import com.footballiq.sync.provider.FootballApiException;
import jakarta.persistence.EntityManager;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.time.Clock;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Profile("analysis")
@Service
public class AnalysisService {

    private final AIAnalysisVersionRepository analysisRepository;
    private final MatchService matchService;
    private final FootballApiProvider footballApiProvider;
    private final AIProvider aiProvider;
    private final JsonMapper jsonMapper;
    private final TransactionTemplate transactionTemplate;
    private final EntityManager entityManager;
    private final Clock clock;
    private final String providerName;

    public AnalysisService(
            AIAnalysisVersionRepository analysisRepository,
            MatchService matchService,
            FootballApiProvider footballApiProvider,
            AIProvider aiProvider,
            JsonMapper jsonMapper,
            TransactionTemplate transactionTemplate,
            EntityManager entityManager,
            Clock clock,
            @Value("${ai.provider:openai-compatible}") String providerName
    ) {
        this.analysisRepository = analysisRepository;
        this.matchService = matchService;
        this.footballApiProvider = footballApiProvider;
        this.aiProvider = aiProvider;
        this.jsonMapper = jsonMapper;
        this.transactionTemplate = transactionTemplate;
        this.entityManager = entityManager;
        this.clock = clock;
        this.providerName = providerName;
    }

    @Transactional(readOnly = true)
    public Optional<AnalysisResponse> getCurrentAnalysis(Long matchId) {
        matchService.getAnalysisData(matchId);
        return analysisRepository.findByMatch_IdAndCurrentTrue(matchId)
                .map(analysis -> toResponse(analysis, matchId));
    }

    @Transactional(readOnly = true)
    public List<AnalysisResponse> getCurrentAnalyses() {
        return analysisRepository.findAllByCurrentTrueOrderByCreatedAtDesc()
                .stream()
                .map(analysis -> toResponse(analysis, analysis.getMatch().getId()))
                .toList();
    }

    public AnalysisResponse createAnalysis(Long matchId) {
        MatchAnalysisData match = loadAndValidateMatch(matchId);
        if (analysisRepository.existsByMatch_Id(matchId)) {
            throw new BusinessException("Analysis already exists. Use regenerate instead", HttpStatus.CONFLICT);
        }

        Map<String, Object> input = buildInputSnapshot(match);
        String snapshot = serialize(input);
        String generatedContent = generateAndValidate(match, input);
        return persistVersion(matchId, snapshot, generatedContent, false);
    }

    public AnalysisResponse regenerateAnalysis(Long matchId) {
        MatchAnalysisData match = loadAndValidateMatch(matchId);
        if (!analysisRepository.existsByMatch_Id(matchId)) {
            throw new BusinessException("No previous analysis exists. Use create analysis first", HttpStatus.CONFLICT);
        }

        Map<String, Object> input = buildInputSnapshot(match);
        String snapshot = serialize(input);
        String generatedContent = generateAndValidate(match, input);
        return persistVersion(matchId, snapshot, generatedContent, true);
    }

    private MatchAnalysisData loadAndValidateMatch(Long matchId) {
        MatchAnalysisData match = matchService.getAnalysisData(matchId);

        if (!"FINISHED".equalsIgnoreCase(match.status())) {
            throw new BusinessException("Analysis is only available for finished matches", HttpStatus.UNPROCESSABLE_ENTITY);
        }
        if (isBlank(match.homeTeam()) || isBlank(match.awayTeam())) {
            throw new BusinessException("Both teams are required for analysis", HttpStatus.UNPROCESSABLE_ENTITY);
        }
        if (match.homeScore() == null || match.awayScore() == null
                || match.homeScore() < 0 || match.awayScore() < 0) {
            throw new BusinessException("A valid full-time score is required for analysis", HttpStatus.UNPROCESSABLE_ENTITY);
        }
        if (match.durationMinutes() != null && match.durationMinutes() <= 0) {
            throw new BusinessException("Match duration must be positive when provided", HttpStatus.UNPROCESSABLE_ENTITY);
        }
        return match;
    }

    private String generateAndValidate(MatchAnalysisData match, Map<String, Object> input) {
        String prompt = buildPrompt(input);
        String content;
        try {
            content = aiProvider.generate(prompt);
        } catch (AIProviderException exception) {
            throw new BusinessException(exception.getMessage(), exception.getStatus());
        } catch (RuntimeException exception) {
            throw new BusinessException("AI provider request failed", HttpStatus.BAD_GATEWAY);
        }

        validateOutput(content, match);
        return content;
    }

    private String buildPrompt(Map<String, Object> input) {
        return """
                Hãy viết phân tích sau trận bằng tiếng Việt. Giữ nguyên tên quốc tế chính thức của đội bóng.
                Chỉ sử dụng dữ liệu trong INPUT. Không tự tạo sự kiện, cầu thủ, thống kê, chiến thuật hoặc nguyên nhân.
                Chỉ mô tả sự kiện khi eventsAvailable=true và danh sách events có dữ liệu.
                Nếu chỉ có dữ liệu bắt buộc, phần nhận định chỉ được nêu quan sát cơ bản từ tỷ số, không đánh giá chiến thuật hay hiệu suất.
                Trả về duy nhất JSON hợp lệ theo cấu trúc:
                {
                  "confirmedFacts": {
                    "homeTeam": "tên đội nhà chính xác như INPUT",
                    "awayTeam": "tên đội khách chính xác như INPUT",
                    "score": "tỷ số dạng home-away",
                    "durationMinutes": null,
                    "summary": "tóm tắt dữ kiện đã xác nhận"
                  },
                  "dataBasedAssessment": ["nhận định kèm căn cứ dữ liệu"],
                  "cannotConclude": ["điều không thể kết luận do thiếu dữ liệu"]
                }
                durationMinutes phải khớp chính xác INPUT.durationMinutes.
                Nếu INPUT.durationMinutes là null, output bắt buộc phải là null.
                Nếu INPUT.durationMinutes có giá trị, output phải là số nguyên chính xác tương ứng.
                Không được tự suy diễn hoặc tự tạo thời lượng.
                Ba phần confirmedFacts, dataBasedAssessment, cannotConclude đều bắt buộc và không được rỗng.
                Không đưa Markdown fence quanh JSON. Không thêm văn bản ngoài JSON.
                INPUT:
                %s
                """.formatted(serialize(input));
    }

    private Map<String, Object> buildInputSnapshot(MatchAnalysisData match) {
        Map<String, Object> input = new LinkedHashMap<>();
        input.put("matchId", match.matchId());
        input.put("sourceMatchId", match.sourceMatchId());
        input.put("homeTeam", match.homeTeam());
        input.put("awayTeam", match.awayTeam());
        input.put("status", match.status());
        input.put("homeScore", match.homeScore());
        input.put("awayScore", match.awayScore());
        input.put("durationMinutes", match.durationMinutes());
        input.put("matchTime", match.matchTime() == null ? null : match.matchTime().toString());

        try {
            EventFetchResult eventResult = footballApiProvider.fetchEvents(match.sourceMatchId());
            if (eventResult == null) {
                eventResult = new EventFetchResult(false, List.of());
            }
            List<?> events = !eventResult.available() || eventResult.events() == null
                    ? List.of() : eventResult.events();
            input.put("eventsAvailable", eventResult.available());
            input.put("events", events);
            input.put("eventsNote", eventResult.available()
                    ? (events.isEmpty() ? "Provider confirmed that no events are recorded." : "Events supplied by the football data provider.")
                    : "Event data is unavailable; do not infer or invent events.");
        } catch (FootballApiException exception) {
            input.put("eventsAvailable", false);
            input.put("events", List.of());
            input.put("eventsNote", "Event data could not be retrieved; do not infer or invent events.");
        }
        return input;
    }

    private void validateOutput(String content, MatchAnalysisData match) {
        if (isBlank(content)) {
            throw new BusinessException("AI returned empty content", HttpStatus.BAD_GATEWAY);
        }

        final Map<?, ?> output;
        try {
            output = jsonMapper.readValue(content, Map.class);
        } catch (Exception exception) {
            throw new BusinessException("AI returned invalid JSON", HttpStatus.BAD_GATEWAY);
        }

        Object factsValue = output.get("confirmedFacts");
        Object assessmentValue = output.get("dataBasedAssessment");
        Object cannotConcludeValue = output.get("cannotConclude");
        if (!(factsValue instanceof Map<?, ?> facts)
                || !(assessmentValue instanceof List<?> assessment)
                || !(cannotConcludeValue instanceof List<?> cannotConclude)
                || assessment.isEmpty() || cannotConclude.isEmpty()) {
            throw new BusinessException("AI output is missing one or more required analysis sections", HttpStatus.BAD_GATEWAY);
        }

        String expectedScore = match.homeScore() + "-" + match.awayScore();

        Object outputDuration = facts.get("durationMinutes");

        boolean durationMatches;

        if (match.durationMinutes() == null) {
            durationMatches = outputDuration == null;
        } else {
            durationMatches = outputDuration instanceof Number number
                    && new BigDecimal(number.toString())
                    .compareTo(BigDecimal.valueOf(match.durationMinutes())) == 0;
        }

        if (!match.homeTeam().equals(facts.get("homeTeam"))
                || !match.awayTeam().equals(facts.get("awayTeam"))
                || !expectedScore.equals(facts.get("score"))
                || !durationMatches
                || isBlank(facts.get("summary") instanceof String summary ? summary : null)) {
            throw new BusinessException(
                    "AI output contains facts that do not match the source Match data",
                    HttpStatus.BAD_GATEWAY
            );
        }

        validateTextList(assessment, "dataBasedAssessment");
        validateTextList(cannotConclude, "cannotConclude");
    }

    private static void validateTextList(List<?> values, String sectionName) {
        if (values.stream().anyMatch(value -> !(value instanceof String text) || text.isBlank())) {
            throw new BusinessException("AI section " + sectionName + " must contain non-empty text items", HttpStatus.BAD_GATEWAY);
        }
    }

    private AnalysisResponse persistVersion(Long matchId, String snapshot, String content, boolean regenerate) {
        try {
            return transactionTemplate.execute(status -> {
                if (regenerate) {
                    AIAnalysisVersion current = analysisRepository.findCurrentForUpdate(matchId)
                            .orElseThrow(() -> new BusinessException("No current analysis exists to regenerate", HttpStatus.CONFLICT));
                    current.setCurrent(false);
                    analysisRepository.saveAndFlush(current);
                } else if (analysisRepository.existsByMatch_Id(matchId)) {
                    throw new BusinessException("Analysis already exists. Use regenerate instead", HttpStatus.CONFLICT);
                }

                AIAnalysisVersion version = new AIAnalysisVersion();
                version.setMatch(entityManager.getReference(Match.class, matchId));
                version.setInputSnapshot(snapshot);
                version.setContent(content);
                version.setAiProvider(providerName);
                version.setCurrent(true);
                version.setCreatedAt(clock.instant());

                AIAnalysisVersion saved = analysisRepository.saveAndFlush(version);
                return toResponse(saved, matchId);
            });
        } catch (DataIntegrityViolationException exception) {
            throw new BusinessException("Another analysis request has already changed this match. Reload and try again", HttpStatus.CONFLICT);
        }
    }

    private AnalysisResponse toResponse(AIAnalysisVersion analysis, Long matchId) {
        return new AnalysisResponse(
                analysis.getId(),
                matchId,
                analysis.getContent(),
                analysis.getAiProvider(),
                analysis.getCreatedAt()
        );
    }

    private String serialize(Object value) {
        try {
            return jsonMapper.writeValueAsString(value);
        } catch (Exception exception) {
            throw new BusinessException("Failed to serialize analysis input", HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
