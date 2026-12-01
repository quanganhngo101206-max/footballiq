package com.footballiq.competition.repository;

import com.footballiq.competition.entity.CompetitionSeason;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface CompetitionSeasonRepository extends JpaRepository<CompetitionSeason, Long> {

    List<CompetitionSeason> findByCompetitionId(Long competitionId);

    List<CompetitionSeason> findAllByCompetitionIdOrderBySeasonDesc(Long competitionId);

    Optional<CompetitionSeason> findByCompetitionIdAndSeason(
            Long competitionId,
            String season
    );

    List<CompetitionSeason> findAllByCompetitionIdAndActiveTrue(Long competitionId);

    @EntityGraph(attributePaths = {"competition"})
    List<CompetitionSeason> findAllByCompetition_SourceNameOrderByCompetition_NameAscSeasonDesc(
            String sourceName
    );

    @EntityGraph(attributePaths = {"competition"})
    List<CompetitionSeason> findByActiveTrueOrderByCompetition_NameAscSeasonAsc();

    @EntityGraph(attributePaths = {"competition"})
    Optional<CompetitionSeason> findById(Long id);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update CompetitionSeason season set season.active = false where season.competition.id = :competitionId")
    int deactivateAllByCompetitionId(Long competitionId);

}