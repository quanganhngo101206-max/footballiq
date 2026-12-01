package com.footballiq.match.repository;

import com.footballiq.match.entity.MatchLineupCache;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface MatchLineupCacheRepository extends JpaRepository<MatchLineupCache, Long> {
    Optional<MatchLineupCache> findByMatch_Id(Long matchId);
}
