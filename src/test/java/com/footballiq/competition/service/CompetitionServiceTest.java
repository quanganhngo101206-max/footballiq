package com.footballiq.competition.service;

import com.footballiq.common.exception.ResourceNotFoundException;
import com.footballiq.competition.dto.CompetitionDetailResponse;
import com.footballiq.competition.entity.Competition;
import com.footballiq.competition.entity.CompetitionSeason;
import com.footballiq.competition.repository.CompetitionRepository;
import com.footballiq.competition.repository.CompetitionSeasonRepository;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CompetitionServiceTest {

    @Test
    void getDetail_returnsCompetitionAndAllOrderedSeasons() {
        CompetitionRepository competitionRepository = mock(CompetitionRepository.class);
        CompetitionSeasonRepository seasonRepository = mock(CompetitionSeasonRepository.class);
        CompetitionService service = new CompetitionService(
                competitionRepository,
                seasonRepository
        );

        Competition competition = mock(Competition.class);
        when(competition.getId()).thenReturn(7L);
        when(competition.getName()).thenReturn("Example League");
        when(competition.getType()).thenReturn("DOMESTIC_LEAGUE");
        when(competition.getCountryCode()).thenReturn("ENG");
        when(competition.getFreeTierAvailable()).thenReturn(true);
        when(competitionRepository.findById(7L)).thenReturn(Optional.of(competition));

        CompetitionSeason newerSeason = season(
                72L, "2026/2027", LocalDate.of(2026, 8, 1),
                LocalDate.of(2027, 5, 31), false
        );
        CompetitionSeason olderSeason = season(
                71L, "2025/2026", LocalDate.of(2025, 8, 1),
                LocalDate.of(2026, 5, 31), true
        );
        when(seasonRepository.findAllByCompetitionIdOrderBySeasonDesc(7L))
                .thenReturn(List.of(newerSeason, olderSeason));

        CompetitionDetailResponse result = service.getDetail(7L);

        assertEquals(7L, result.id());
        assertEquals("Example League", result.name());
        assertEquals("DOMESTIC_LEAGUE", result.type());
        assertEquals("ENG", result.countryCode());
        assertEquals(true, result.freeTierAvailable());
        assertEquals(List.of("2026/2027", "2025/2026"),
                result.seasons().stream().map(season -> season.season()).toList());
        assertEquals(false, result.seasons().get(0).syncEnabled());
        assertEquals(LocalDate.of(2026, 8, 1), result.seasons().get(0).startDate());
        assertEquals(LocalDate.of(2027, 5, 31), result.seasons().get(0).endDate());
        verify(seasonRepository).findAllByCompetitionIdOrderBySeasonDesc(7L);
    }

    @Test
    void getDetail_returnsEmptySeasonListWhenCompetitionHasNoSeasons() {
        CompetitionRepository competitionRepository = mock(CompetitionRepository.class);
        CompetitionSeasonRepository seasonRepository = mock(CompetitionSeasonRepository.class);
        CompetitionService service = new CompetitionService(
                competitionRepository,
                seasonRepository
        );
        Competition competition = mock(Competition.class);
        when(competitionRepository.findById(9L)).thenReturn(Optional.of(competition));
        when(seasonRepository.findAllByCompetitionIdOrderBySeasonDesc(9L))
                .thenReturn(List.of());

        CompetitionDetailResponse result = service.getDetail(9L);

        assertEquals(List.of(), result.seasons());
    }

    @Test
    void getDetail_throwsNotFoundWhenCompetitionDoesNotExist() {
        CompetitionRepository competitionRepository = mock(CompetitionRepository.class);
        CompetitionSeasonRepository seasonRepository = mock(CompetitionSeasonRepository.class);
        CompetitionService service = new CompetitionService(
                competitionRepository,
                seasonRepository
        );
        when(competitionRepository.findById(404L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> service.getDetail(404L));
    }

    private static CompetitionSeason season(
            Long id,
            String label,
            LocalDate startDate,
            LocalDate endDate,
            boolean syncEnabled
    ) {
        CompetitionSeason season = mock(CompetitionSeason.class);
        when(season.getId()).thenReturn(id);
        when(season.getSeason()).thenReturn(label);
        when(season.getStartDate()).thenReturn(startDate);
        when(season.getEndDate()).thenReturn(endDate);
        when(season.isSyncEnabled()).thenReturn(syncEnabled);
        return season;
    }
}
