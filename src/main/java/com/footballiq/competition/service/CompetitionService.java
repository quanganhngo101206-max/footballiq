package com.footballiq.competition.service;

import com.footballiq.common.exception.ResourceNotFoundException;
import com.footballiq.competition.dto.CompetitionDetailResponse;
import com.footballiq.competition.dto.CompetitionSeasonDetailResponse;
import com.footballiq.competition.entity.Competition;
import com.footballiq.competition.repository.CompetitionRepository;
import com.footballiq.competition.repository.CompetitionSeasonRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CompetitionService {

    private final CompetitionRepository competitionRepository;
    private final CompetitionSeasonRepository competitionSeasonRepository;

    public CompetitionService(
            CompetitionRepository competitionRepository,
            CompetitionSeasonRepository competitionSeasonRepository
    ) {
        this.competitionRepository = competitionRepository;
        this.competitionSeasonRepository = competitionSeasonRepository;
    }

    @Transactional(readOnly = true)
    public CompetitionDetailResponse getDetail(Long competitionId) {
        Competition competition = competitionRepository.findById(competitionId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Competition not found with id: " + competitionId
                ));

        var seasons = competitionSeasonRepository
                .findAllByCompetitionIdOrderBySeasonDesc(competitionId)
                .stream()
                .map(season -> new CompetitionSeasonDetailResponse(
                        season.getId(),
                        season.getSeason(),
                        season.getStartDate(),
                        season.getEndDate(),
                        season.isSyncEnabled()
                ))
                .toList();

        return new CompetitionDetailResponse(
                competition.getId(),
                competition.getName(),
                competition.getType(),
                competition.getCountryCode(),
                competition.getFreeTierAvailable(),
                seasons
        );
    }
}
