package com.footballiq.sync.repository;

import com.footballiq.sync.entity.SyncRun;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SyncRunRepository extends JpaRepository<SyncRun, Long> {

    @EntityGraph(attributePaths = {"competitionSeason", "competitionSeason.competition"})
    Optional<SyncRun> findFirstByOrderByStartedAtDesc();

    Optional<SyncRun> findFirstBySourceNameAndCompetitionSeason_IdOrderByStartedAtDesc(
            String sourceName,
            Long competitionSeasonId
    );

    @EntityGraph(attributePaths = {"competitionSeason", "competitionSeason.competition"})
    Optional<SyncRun> findFirstByStatusOrderByEndedAtDesc(String status);

    @EntityGraph(attributePaths = {"competitionSeason", "competitionSeason.competition"})
    List<SyncRun> findTop10ByOrderByStartedAtDesc();
}