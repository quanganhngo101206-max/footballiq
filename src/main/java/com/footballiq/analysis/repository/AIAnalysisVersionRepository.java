package com.footballiq.analysis.repository;

import com.footballiq.analysis.entity.AIAnalysisVersion;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import jakarta.persistence.LockModeType;

import java.util.List;
import java.util.Optional;

public interface AIAnalysisVersionRepository
        extends JpaRepository<AIAnalysisVersion, Long> {

    @Transactional(readOnly = true)
    Optional<AIAnalysisVersion> findByMatch_IdAndCurrentTrue(Long matchId);

    @Transactional(readOnly = true)
    boolean existsByMatch_Id(Long matchId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select analysisVersion from AIAnalysisVersion analysisVersion " +
            "where analysisVersion.match.id = :matchId and analysisVersion.current = true")
    Optional<AIAnalysisVersion> findCurrentForUpdate(@Param("matchId") Long matchId);

    @EntityGraph(attributePaths = {"match"})
    @Transactional(readOnly = true)
    List<AIAnalysisVersion> findAllByCurrentTrueOrderByCreatedAtDesc();
}
