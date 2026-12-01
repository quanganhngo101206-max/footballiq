package com.footballiq.competition.repository;

import com.footballiq.competition.entity.Competition;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CompetitionRepository extends JpaRepository<Competition, Long> {

    Optional<Competition> findBySourceNameAndExternalId(
            String sourceName,
            String externalId
    );

    List<Competition> findBySourceNameOrderByNameAsc(String sourceName);
}