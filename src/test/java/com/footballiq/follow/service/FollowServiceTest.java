package com.footballiq.follow.service;

import com.footballiq.common.exception.BusinessException;
import com.footballiq.competition.repository.CompetitionRepository;
import com.footballiq.follow.entity.FollowedTeam;
import com.footballiq.follow.repository.FollowedCompetitionRepository;
import com.footballiq.follow.repository.FollowedTeamRepository;
import com.footballiq.team.entity.Team;
import com.footballiq.team.service.TeamService;
import com.footballiq.user.entity.User;
import com.footballiq.user.service.UserAccountService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;

import java.sql.SQLException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FollowServiceTest {

    @Mock
    private FollowedTeamRepository followedTeamRepository;

    @Mock
    private FollowedCompetitionRepository followedCompetitionRepository;

    @Mock
    private CompetitionRepository competitionRepository;

    @Mock
    private UserAccountService userAccountService;

    @Mock
    private TeamService teamService;

    private FollowService followService;

    private User user;
    private Team team;

    private static final Instant NOW = Instant.parse("2026-11-12T03:00:00Z");

    @BeforeEach
    void setUp() {
        followService = new FollowService(
                followedTeamRepository,
                followedCompetitionRepository,
                competitionRepository,
                userAccountService,
                teamService,
                Clock.fixed(NOW, ZoneOffset.UTC)
        );

        user = new User();
        user.setId(1L);
        user.setEmail("user@example.com");

        team = new Team();
        team.setId(10L);
        team.setName("Arsenal");

        when(userAccountService.findByEmail("user@example.com")).thenReturn(Optional.of(user));
    }

    @Test
    void followTeam_shouldCreateFollowWhenNotFollowed() {
        when(followedTeamRepository.existsByUser_IdAndTeam_Id(1L, 10L)).thenReturn(false);
        when(followedTeamRepository.saveAndFlush(any(FollowedTeam.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(teamService.getTeam(10L)).thenReturn(team);

        boolean result = followService.followTeam("user@example.com", 10L);
        assertTrue(result);
        verify(followedTeamRepository).saveAndFlush(argThat(followed -> followed.getUser().getId().equals(1L) && followed.getTeam().getId().equals(10L) && followed.getCreatedAt().equals(NOW)));
    }

    @Test
    void followTeam_shouldNotCreateDuplicateFollow() {
        when(followedTeamRepository.existsByUser_IdAndTeam_Id(1L, 10L)).thenReturn(true);
        when(teamService.getTeam(10L)).thenReturn(team);

        boolean result = followService.followTeam("user@example.com", 10L);
        assertFalse(result);
        verify(followedTeamRepository, never()).saveAndFlush(any(FollowedTeam.class));
    }

    @Test
    void followTeam_shouldReturnConflictWhenDatabaseRejectsDuplicate() {
        when(followedTeamRepository.existsByUser_IdAndTeam_Id(1L, 10L)).thenReturn(false);
        SQLException sqlException = new SQLException("Violation of UNIQUE KEY constraint 'UQ_FollowedTeam_User_Team'", null, 2627);
        when(followedTeamRepository.saveAndFlush(any(FollowedTeam.class))).thenThrow(new DataIntegrityViolationException("Follow constraint violation", sqlException));
        when(teamService.getTeam(10L)).thenReturn(team);

        BusinessException exception = assertThrows(BusinessException.class, () -> followService.followTeam("user@example.com", 10L));
        assertEquals(HttpStatus.CONFLICT, exception.getStatus());
    }

    @Test
    void unfollowTeam_shouldDeleteExistingFollow() {
        FollowedTeam followedTeam = new FollowedTeam();
        followedTeam.setUser(user);
        followedTeam.setTeam(team);

        when(followedTeamRepository.findByUser_IdAndTeam_Id(1L, 10L)).thenReturn(Optional.of(followedTeam));
        boolean result = followService.unfollowTeam("user@example.com", 10L);
        assertTrue(result);
        verify(followedTeamRepository).delete(followedTeam);
    }

    @Test
    void unfollowTeam_shouldNotDeleteWhenNotFollowed() {
        when(followedTeamRepository.findByUser_IdAndTeam_Id(1L, 10L)).thenReturn(Optional.empty());

        boolean result = followService.unfollowTeam("user@example.com", 10L);
        assertFalse(result);
        verify(followedTeamRepository, never()).delete(any(FollowedTeam.class));
    }
}