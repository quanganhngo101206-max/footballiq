package com.footballiq.sync.provider.mapper;

import com.footballiq.sync.model.FootballMatchData;
import com.footballiq.match.model.MatchStatus;
import com.footballiq.sync.provider.FootballApiProvider.FetchResult;
import com.footballiq.sync.provider.dto.PitchApiMatchDto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class PitchApiMatchMapper {

    private static final Logger log = LoggerFactory.getLogger(PitchApiMatchMapper.class);

    private PitchApiMatchMapper() {
    }

    /**
     * Maps every DTO independently. A record that cannot be mapped is logged,
     * counted in
     * {@link FetchResult#invalidCount()} and skipped; it never fails the whole
     * list.
     */
    public static FetchResult mapAll(List<PitchApiMatchDto> dtos) {
        List<FootballMatchData> mapped = new ArrayList<>(dtos.size());
        int invalid = 0;

        for (PitchApiMatchDto dto : dtos) {
            try {
                mapped.add(map(dto));
            } catch (RuntimeException e) {
                // Per-record boundary: NPE (missing field) and DateTimeParseException (bad
                // time_utc)
                // both mean "this record is invalid", not "the provider is broken".
                invalid++;
                log.warn("Skipping unmappable PitchAPI match id={}: {}", dto == null ? null : dto.id(), e.toString());
            }
        }

        return new FetchResult(mapped, invalid);
    }

    private static FootballMatchData map(PitchApiMatchDto dto) {
        Objects.requireNonNull(dto, "match is null");
        Objects.requireNonNull(dto.homeTeam(), "home_team is missing");
        Objects.requireNonNull(dto.awayTeam(), "away_team is missing");

        boolean matchTimeKnown = dto.timeUtc() != null && !dto.timeUtc().isBlank();
        Instant matchTime;
        if (matchTimeKnown) {
            matchTime = Instant.parse(dto.timeUtc());
        } else {
            Objects.requireNonNull(dto.date(), "both time_utc and date are missing");
            matchTime = LocalDate.parse(dto.date()).atStartOfDay().toInstant(ZoneOffset.UTC);
        }

        return new FootballMatchData(
                dto.id(),
                new FootballMatchData.TeamData(dto.homeTeam().id(), dto.homeTeam().name()),
                new FootballMatchData.TeamData(dto.awayTeam().id(), dto.awayTeam().name()),
                matchTime,
                matchTimeKnown,
                toMatchStatus(dto.status()),
                dto.status(),
                dto.scoreHome(),
                dto.scoreAway(),
                null);
    }

    private static MatchStatus toMatchStatus(String raw) {
        if (raw == null || raw.isBlank())
            return MatchStatus.UNKNOWN;
        return switch (raw.trim().toLowerCase()) {
            case "finished" -> MatchStatus.FINISHED;
            case "not_started" -> MatchStatus.NOT_STARTED;
            default -> MatchStatus.UNKNOWN;
        };
    }
}