package com.footballiq.match.service;

import com.footballiq.common.exception.ResourceNotFoundException;
import com.footballiq.match.entity.Match;
import com.footballiq.match.entity.MatchLineupCache;
import com.footballiq.match.repository.MatchLineupCacheRepository;
import com.footballiq.match.repository.MatchRepository;
import com.footballiq.sync.model.MatchLineupData;
import com.footballiq.sync.provider.FootballApiException;
import com.footballiq.sync.provider.FootballApiProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

@Service
public class MatchLineupService {
    private static final Logger log = LoggerFactory.getLogger(MatchLineupService.class);
    private static final Duration ACTIVE_MATCH_CACHE_AGE = Duration.ofMinutes(10);
    private static final Duration UNAVAILABLE_CACHE_AGE = Duration.ofHours(1);
    private static final Duration FINISHED_LINEUP_WITHOUT_PHOTOS_CACHE_AGE = Duration.ofHours(1);

    private final MatchRepository matchRepository;
    private final MatchLineupCacheRepository lineupCacheRepository;
    private final FootballApiProvider footballApiProvider;
    private final ObjectMapper objectMapper;
    private final Clock clock;

    public MatchLineupService(
            MatchRepository matchRepository,
            MatchLineupCacheRepository lineupCacheRepository,
            FootballApiProvider footballApiProvider,
            ObjectMapper objectMapper,
            Clock clock
    ) {
        this.matchRepository = matchRepository;
        this.lineupCacheRepository = lineupCacheRepository;
        this.footballApiProvider = footballApiProvider;
        this.objectMapper = objectMapper;
        this.clock = clock;
    }

    public LineupView getLineups(Long matchId) {
        Match match = matchRepository.findById(matchId)
                .orElseThrow(() -> new ResourceNotFoundException("Match not found with id: " + matchId));
        MatchLineupCache cached = lineupCacheRepository.findByMatch_Id(matchId).orElse(null);
        MatchLineupData cachedData = cached == null ? null : deserialize(cached.getPayload());

        if (cached != null && !shouldRefresh(match, cachedData, cached.getFetchedAt())) {
            return new LineupView(cachedData, false, null);
        }

        try {
            MatchLineupData fetched = footballApiProvider.fetchLineups(match.getExternalId());
            if (cached == null) {
                cached = new MatchLineupCache();
                cached.setMatch(match);
            }
            cached.setPayload(serialize(fetched));
            cached.setFetchedAt(clock.instant());
            lineupCacheRepository.save(cached);
            return new LineupView(fetched, false, null);
        } catch (FootballApiException exception) {
            log.warn("Unable to load lineups for match id={}: {}", matchId, exception.getMessage());
            if (cachedData != null) {
                return new LineupView(
                        cachedData,
                        true,
                        "Không thể cập nhật đội hình lúc này; đang hiển thị dữ liệu đã lưu."
                );
            }
            return new LineupView(
                    null,
                    false,
                    "Không tải được đội hình từ nguồn dữ liệu. Vui lòng thử lại sau."
            );
        }
    }

    private boolean shouldRefresh(Match match, MatchLineupData data, Instant fetchedAt) {
        if (data == null) {
            throw new IllegalStateException("Cached match lineup data is missing");
        }
        if ("FINISHED".equals(match.getStatus()) && data.available()) {
            if (!hasPlayersWithoutPhotos(data)) {
                return false;
            }
            return fetchedAt.plus(FINISHED_LINEUP_WITHOUT_PHOTOS_CACHE_AGE).isBefore(clock.instant());
        }
        Duration maxAge = data.available()
                ? ACTIVE_MATCH_CACHE_AGE
                : UNAVAILABLE_CACHE_AGE;
        return fetchedAt.plus(maxAge).isBefore(clock.instant());
    }

    private boolean hasPlayersWithoutPhotos(MatchLineupData data) {
        return java.util.stream.Stream.of(data.home(), data.away())
                .filter(java.util.Objects::nonNull)
                .flatMap(team -> java.util.stream.Stream.concat(
                        team.starters().stream(),
                        team.substitutes().stream()
                ))
                .anyMatch(player -> player.imageUrl() == null || player.imageUrl().isBlank());
    }

    private String serialize(MatchLineupData data) {
        try {
            return objectMapper.writeValueAsString(data);
        } catch (JacksonException exception) {
            throw new IllegalStateException("Could not serialize match lineup data", exception);
        }
    }

    private MatchLineupData deserialize(String payload) {
        try {
            MatchLineupData data = objectMapper.readValue(payload, MatchLineupData.class);
            if (data == null) {
                throw new IllegalStateException("Cached match lineup data is empty");
            }
            return data;
        } catch (JacksonException exception) {
            throw new IllegalStateException("Could not read cached match lineup data", exception);
        }
    }

    public record LineupView(MatchLineupData data, boolean stale, String error) {
    }
}
