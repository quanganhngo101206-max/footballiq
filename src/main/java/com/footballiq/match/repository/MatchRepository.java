package com.footballiq.match.repository;

import com.footballiq.match.entity.Match;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.time.Instant;

public interface MatchRepository extends JpaRepository<Match, Long> {

    List<Match> findBySourceNameAndExternalIdIn(String sourceName, Collection<String> externalIds);

    @EntityGraph(attributePaths = {"homeTeam", "awayTeam", "competitionSeason", "competitionSeason.competition"})
    List<Match> findAllByOrderByMatchTimeAsc();

    @EntityGraph(attributePaths = {"homeTeam", "awayTeam", "competitionSeason", "competitionSeason.competition"})
    List<Match> findByMatchTimeGreaterThanEqualAndMatchTimeLessThanOrderByMatchTimeAsc(
            Instant start,
            Instant end
    );

    @EntityGraph(attributePaths = {"homeTeam", "awayTeam", "competitionSeason", "competitionSeason.competition"})
    @Query("""
        select m from Match m
        where (m.matchTimeKnown = true and m.matchTime >= :start and m.matchTime < :end)
        or (m.matchTimeKnown = false and m.matchTime >= :dateStart and m.matchTime < :dateEnd)
        order by m.matchTime asc
        """)
    List<Match> findForLocalDate(
            @Param("start") Instant start,
            @Param("end") Instant end,
            @Param("dateStart") Instant dateStart,
            @Param("dateEnd") Instant dateEnd
    );

    @EntityGraph(attributePaths = {"homeTeam", "awayTeam", "competitionSeason", "competitionSeason.competition"})
    List<Match> findAllByCompetitionSeason_IdOrderByMatchTimeAsc(Long competitionSeasonId);

    @EntityGraph(attributePaths = {"homeTeam", "awayTeam", "competitionSeason", "competitionSeason.competition"})
    List<Match> findAllByCompetitionSeason_Competition_IdOrderByMatchTimeAsc(Long competitionId);

    @EntityGraph(attributePaths = {"homeTeam", "awayTeam", "competitionSeason", "competitionSeason.competition"})
    List<Match> findAllByCompetitionSeason_IdAndCompetitionSeason_Competition_IdOrderByMatchTimeAsc(
            Long competitionSeasonId,
            Long competitionId
    );

    @EntityGraph(attributePaths = {"homeTeam", "awayTeam", "competitionSeason", "competitionSeason.competition"})
    List<Match> findByCompetitionSeason_IdAndMatchTimeGreaterThanEqualAndMatchTimeLessThanOrderByMatchTimeAsc(
            Long competitionSeasonId,
            Instant start,
            Instant end
    );

    @EntityGraph(attributePaths = {"homeTeam", "awayTeam", "competitionSeason", "competitionSeason.competition"})
    @Query("""
        select m from Match m
        where m.competitionSeason.id = :competitionSeasonId
        and ((m.matchTimeKnown = true and m.matchTime >= :start and m.matchTime < :end)
        or (m.matchTimeKnown = false and m.matchTime >= :dateStart and m.matchTime < :dateEnd))
        order by m.matchTime asc
        """)
    List<Match> findByCompetitionSeasonAndLocalDate(
            @Param("competitionSeasonId") Long competitionSeasonId,
            @Param("start") Instant start,
            @Param("end") Instant end,
            @Param("dateStart") Instant dateStart,
            @Param("dateEnd") Instant dateEnd
    );

    @EntityGraph(attributePaths = {"homeTeam", "awayTeam", "competitionSeason", "competitionSeason.competition"})
    @Query("""
        select m from Match m
        where m.competitionSeason.competition.id = :competitionId
        and m.matchTime >= :start and m.matchTime < :end
        order by m.matchTime asc
        """)
    List<Match> findByCompetitionSeason_Competition_IdAndMatchTimeRange(
            @Param("competitionId") Long competitionId,
            @Param("start") Instant start,
            @Param("end") Instant end
    );

    @EntityGraph(attributePaths = {"homeTeam", "awayTeam", "competitionSeason", "competitionSeason.competition"})
    @Query("""
        select m from Match m
        where m.competitionSeason.competition.id = :competitionId
        and ((m.matchTimeKnown = true and m.matchTime >= :start and m.matchTime < :end)
        or (m.matchTimeKnown = false and m.matchTime >= :dateStart and m.matchTime < :dateEnd))
        order by m.matchTime asc
        """)
    List<Match> findByCompetitionAndLocalDate(
            @Param("competitionId") Long competitionId,
            @Param("start") Instant start,
            @Param("end") Instant end,
            @Param("dateStart") Instant dateStart,
            @Param("dateEnd") Instant dateEnd
    );

    @EntityGraph(attributePaths = {"homeTeam", "awayTeam", "competitionSeason", "competitionSeason.competition"})
    @Query("""
        select m from Match m
        where (m.homeTeam.id = :teamId or m.awayTeam.id = :teamId)
        and m.status = :status
        order by m.matchTime desc
        """)
    List<Match> findRecentMatchesByTeamId(
            @Param("teamId") Long teamId,
            @Param("status") String status
    );
}