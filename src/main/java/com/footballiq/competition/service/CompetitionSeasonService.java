package com.footballiq.competition.service;

import com.footballiq.competition.dto.CompetitionSeasonOption;
import com.footballiq.competition.entity.Competition;
import com.footballiq.competition.entity.CompetitionSeason;
import com.footballiq.competition.repository.CompetitionRepository;
import com.footballiq.competition.repository.CompetitionSeasonRepository;
import com.footballiq.common.exception.ResourceNotFoundException;
import com.footballiq.sync.model.FootballCompetitionData;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CompetitionSeasonService {

    private final CompetitionRepository competitionRepository;
    private final CompetitionSeasonRepository competitionSeasonRepository;

    public CompetitionSeasonService(CompetitionRepository competitionRepository, CompetitionSeasonRepository competitionSeasonRepository) {
        this.competitionRepository = competitionRepository;
        this.competitionSeasonRepository = competitionSeasonRepository;
    }

    @Transactional(readOnly = true)
    public List<CompetitionSeason> findSyncEnabled() {
        return competitionSeasonRepository.findByActiveTrueOrderByCompetition_NameAscSeasonAsc();
    }

    @Transactional(readOnly = true)
    public CompetitionSeason findById(Long seasonId) {
        return competitionSeasonRepository.findById(seasonId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Competition season not found with id: " + seasonId
                ));
    }

    @Transactional(readOnly = true)
    public List<CompetitionSeasonOption> listCatalog(String sourceName) {
        return competitionSeasonRepository
                .findAllByCompetition_SourceNameOrderByCompetition_NameAscSeasonDesc(sourceName)
                .stream()
                .map(this::toOption)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<CompetitionSeasonOption> listSyncEnabledCatalog(String sourceName) {
        return listCatalog(sourceName).stream()
                .filter(CompetitionSeasonOption::syncEnabled)
                .toList();
    }

    @Transactional
    public int upsertCatalog(String sourceName, List<FootballCompetitionData> catalog) {
        int seasonCount = 0;
        for (FootballCompetitionData entry : catalog) {
            Competition competition = competitionRepository
                    .findBySourceNameAndExternalId(sourceName, entry.externalId())
                    .orElseGet(() -> newCompetition(sourceName, entry));

            competition.setName(entry.name());
            competition.setCountryCode(entry.countryCode());
            competition.setFreeTierAvailable(entry.freeTierAvailable());
            if (competition.getType() == null) {
                competition.setType("UNKNOWN");
            }
            competition = competitionRepository.save(competition);

            for (String seasonName : entry.seasons()) {
                CompetitionSeason season = competitionSeasonRepository
                        .findByCompetitionIdAndSeason(competition.getId(), seasonName)
                        .orElse(null);
                if (season == null) {
                    season = newSeason(competition, seasonName);
                }
                competitionSeasonRepository.save(season);
                seasonCount++;
            }
        }
        return seasonCount;
    }

    @Transactional
    public void setSyncEnabled(Long seasonId, boolean enabled) {
        CompetitionSeason season = findById(seasonId);

        if (enabled) {
            competitionSeasonRepository.deactivateAllByCompetitionId(
                    season.getCompetition().getId()
            );
            season = findById(seasonId);
        }

        season.setSyncEnabled(enabled);
        competitionSeasonRepository.save(season);
    }

    private static Competition newCompetition(
            String sourceName,
            FootballCompetitionData entry
    ) {
        Competition competition = new Competition();
        competition.setExternalId(entry.externalId());
        competition.setSourceName(sourceName);
        competition.setName(entry.name());
        competition.setType("UNKNOWN");
        return competition;
    }

    private static CompetitionSeason newSeason(
            Competition competition,
            String seasonName
    ) {
        CompetitionSeason season = new CompetitionSeason();
        season.setCompetition(competition);
        season.setSeason(seasonName);
        return season;
    }

    private CompetitionSeasonOption toOption(CompetitionSeason season) {
        Competition competition = season.getCompetition();
        return new CompetitionSeasonOption(
                season.getId(),
                competition.getId(),
                competition.getName(),
                competition.getCountryCode(),
                season.getSeason(),
                competition.getFreeTierAvailable(),
                season.isSyncEnabled()
        );
    }
}