package com.footballiq.team.repository;

import com.footballiq.team.entity.Team;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface TeamRepository extends JpaRepository<Team, Long> {

    List<Team> findAllByOrderByNameAsc();

    List<Team> findByNameContainingIgnoreCaseOrderByNameAsc(String name);

    List<Team> findBySourceNameAndExternalIdIn(String sourceName, Collection<String> externalIds);
}