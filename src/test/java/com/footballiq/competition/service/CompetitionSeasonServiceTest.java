package com.footballiq.competition.service;

import com.footballiq.competition.entity.Competition;
import com.footballiq.competition.entity.CompetitionSeason;
import com.footballiq.competition.repository.CompetitionRepository;
import com.footballiq.competition.repository.CompetitionSeasonRepository;
import com.footballiq.sync.model.FootballCompetitionData;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CompetitionSeasonServiceTest {

    @Test
    void upsertCatalog_savesProviderMetadataAndSeasons() {
        CompetitionRepository competitionRepository = mock(CompetitionRepository.class);
        CompetitionSeasonRepository seasonRepository = mock(CompetitionSeasonRepository.class);
        CompetitionSeasonService service = new CompetitionSeasonService(
                competitionRepository,
                seasonRepository
        );

        Competition competition = mock(Competition.class);
        when(competition.getId()).thenReturn(91L);
        when(competitionRepository.findBySourceNameAndExternalId("pitchapi", "l_91"))
                .thenReturn(Optional.of(competition));
        when(competitionRepository.save(competition)).thenReturn(competition);
        when(seasonRepository.findByCompetitionIdAndSeason(91L, "2026/2027"))
                .thenReturn(Optional.empty());

        int seasonCount = service.upsertCatalog(
                "pitchapi",
                List.of(new FootballCompetitionData(
                        "l_91",
                        "Example League",
                        "ENG",
                        true,
                        List.of("2026/2027")
                ))
        );

        assertEquals(1, seasonCount);
        verify(competition).setName("Example League");
        verify(competition).setCountryCode("ENG");
        verify(competition).setFreeTierAvailable(true);
        verify(competition).setType("UNKNOWN");

        ArgumentCaptor<CompetitionSeason> seasonCaptor =
                ArgumentCaptor.forClass(CompetitionSeason.class);
        verify(seasonRepository).save(seasonCaptor.capture());
        assertEquals(competition, seasonCaptor.getValue().getCompetition());
        assertEquals("2026/2027", seasonCaptor.getValue().getSeason());
    }

    @Test
    void enablingSeason_disablesOnlyThePreviouslyEnabledSeasonInSameCompetition() {
        CompetitionRepository competitionRepository = mock(CompetitionRepository.class);
        CompetitionSeasonRepository seasonRepository = mock(CompetitionSeasonRepository.class);
        CompetitionSeasonService service = new CompetitionSeasonService(
                competitionRepository,
                seasonRepository
        );

        Competition competition = mock(Competition.class);
        when(competition.getId()).thenReturn(12L);

        CompetitionSeason selected = mock(CompetitionSeason.class);
        when(selected.getCompetition()).thenReturn(competition);
        when(seasonRepository.findById(2L)).thenReturn(Optional.of(selected));

        service.setSyncEnabled(2L, true);

        verify(selected).setSyncEnabled(true);
        verify(seasonRepository).deactivateAllByCompetitionId(12L);
        verify(seasonRepository).save(selected);
    }
}
