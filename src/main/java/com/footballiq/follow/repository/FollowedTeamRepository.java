package com.footballiq.follow.repository;

import com.footballiq.follow.entity.FollowedTeam;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FollowedTeamRepository extends JpaRepository<FollowedTeam, Long> {

    List<FollowedTeam> findAllByUser_IdOrderByCreatedAtDesc(Long userId);

    Optional<FollowedTeam> findByUser_IdAndTeam_Id(Long userId, Long teamId);

    boolean existsByUser_IdAndTeam_Id(Long userId, Long teamId);
}