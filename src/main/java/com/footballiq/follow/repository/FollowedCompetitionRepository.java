package com.footballiq.follow.repository;

import com.footballiq.follow.entity.FollowedCompetition;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FollowedCompetitionRepository extends JpaRepository<FollowedCompetition, Long> {

    List<FollowedCompetition> findAllByUser_IdOrderByCreatedAtDesc(Long userId);

    Optional<FollowedCompetition> findByUser_IdAndCompetition_Id(Long userId, Long competitionId);

    boolean existsByUser_IdAndCompetition_Id(Long userId, Long competitionId);
}