package com.footballiq.sync.provider.mapper;

import com.footballiq.match.model.MatchStatus;
import com.footballiq.sync.provider.FootballApiProvider.FetchResult;
import com.footballiq.sync.provider.dto.PitchApiMatchDto;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PitchApiMatchMapperTest {

    private static PitchApiMatchDto.TeamDto team(String id) {
        return new PitchApiMatchDto.TeamDto(id, "Team " + id);
    }

    private static PitchApiMatchDto dto(String id, String time, PitchApiMatchDto.TeamDto home, PitchApiMatchDto.TeamDto away) {
        return new PitchApiMatchDto(id, time, null, "finished", home, away, 1, 0);
    }

    @Test
    void mapsValidRecord() {
        FetchResult result = PitchApiMatchMapper.mapAll(List.of(
                dto("m1", "2026-08-15T14:00:00Z", team("A"), team("B"))));

        assertEquals(0, result.invalidCount());
        assertEquals(1, result.matches().size());
        assertEquals("m1", result.matches().get(0).sourceMatchId());
        assertEquals(Instant.parse("2026-08-15T14:00:00Z"), result.matches().get(0).matchTime());
        assertEquals(true, result.matches().get(0).matchTimeKnown());
        assertEquals(MatchStatus.FINISHED, result.matches().get(0).status());
        assertEquals("finished", result.matches().get(0).rawStatus());
    }

    @Test
    void dateOnlyRecord_isMappedWithoutClaimingKickoffTimeIsKnown() {
        PitchApiMatchDto dateOnly = new PitchApiMatchDto(
                "m-date-only",
                null,
                "2027-02-20",
                "not_started",
                team("A"),
                team("B"),
                null,
                null
        );

        FetchResult result = PitchApiMatchMapper.mapAll(List.of(dateOnly));

        assertEquals(0, result.invalidCount());
        assertEquals(Instant.parse("2027-02-20T00:00:00Z"), result.matches().get(0).matchTime());
        assertEquals(false, result.matches().get(0).matchTimeKnown());
    }

    @Test
    void unmappableRecords_areCountedAndSkipped_otherRecordsSurvive() {
        List<PitchApiMatchDto> dtos = Arrays.asList(
                dto("ok1", "2026-08-15T14:00:00Z", team("A"), team("B")),
                dto("noHome", "2026-08-15T14:00:00Z", null, team("B")),
                dto("badTime", "not-a-date", team("A"), team("B")),
                dto("noTime", null, team("A"), team("B")),
                null,
                dto("ok2", "2026-08-16T14:00:00Z", team("B"), team("A")));

        FetchResult result = PitchApiMatchMapper.mapAll(dtos);

        assertEquals(4, result.invalidCount());
        assertEquals(List.of("ok1", "ok2"), result.matches().stream().map(m -> m.sourceMatchId()).toList());
    }
}