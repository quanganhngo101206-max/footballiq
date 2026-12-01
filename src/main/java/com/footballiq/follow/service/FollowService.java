package com.footballiq.follow.service;

import com.footballiq.common.exception.BusinessException;
import com.footballiq.competition.entity.Competition;
import com.footballiq.competition.repository.CompetitionRepository;
import com.footballiq.follow.dto.FollowedCompetitionResponse;
import com.footballiq.follow.dto.FollowedTeamResponse;
import com.footballiq.follow.entity.FollowedCompetition;
import com.footballiq.follow.entity.FollowedTeam;
import com.footballiq.follow.repository.FollowedCompetitionRepository;
import com.footballiq.follow.repository.FollowedTeamRepository;
import com.footballiq.team.entity.Team;
import com.footballiq.team.service.TeamService;
import com.footballiq.user.entity.User;
import com.footballiq.user.service.UserAccountService;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.List;
import java.sql.SQLException;

@Service
public class FollowService {

    private final FollowedTeamRepository followedTeamRepository;
    private final FollowedCompetitionRepository followedCompetitionRepository;
    private final CompetitionRepository competitionRepository;
    private final UserAccountService userAccountService;
    private final TeamService teamService;
    private final Clock clock;

    public FollowService(
            FollowedTeamRepository followedTeamRepository,
            FollowedCompetitionRepository followedCompetitionRepository,
            CompetitionRepository competitionRepository,
            UserAccountService userAccountService,
            TeamService teamService,
            Clock clock
    ) {
        this.followedTeamRepository = followedTeamRepository;
        this.followedCompetitionRepository = followedCompetitionRepository;
        this.competitionRepository = competitionRepository;
        this.userAccountService = userAccountService;
        this.teamService = teamService;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<FollowedTeamResponse> getFollowedTeams(String email) {
        User user = getUser(email);

        return followedTeamRepository.findAllByUser_IdOrderByCreatedAtDesc(user.getId()).stream().map(followedTeam -> new FollowedTeamResponse(followedTeam.getTeam().getId(), followedTeam.getTeam().getName(), followedTeam.getTeam().getSourceName(), followedTeam.getTeam().getExternalId(), followedTeam.getCreatedAt())).toList();
    }

    @Transactional
    public boolean followTeam(String email, Long teamId) {
        User user = getUser(email);
        Team team = teamService.getTeam(teamId);

        // Đã theo dõi thì không tạo bản ghi mới.
        if (followedTeamRepository.existsByUser_IdAndTeam_Id(user.getId(), teamId)) {
            return false;
        }

        FollowedTeam followedTeam = new FollowedTeam();
        followedTeam.setUser(user);
        followedTeam.setTeam(team);
        followedTeam.setCreatedAt(clock.instant());

        try {
            followedTeamRepository.saveAndFlush(followedTeam);
            return true;
        } catch (DataIntegrityViolationException exception) {
            if (isFollowUniqueConstraintViolation(exception)) {
                // Hai request đồng thời cùng tạo một quan hệ Follow.
                throw new BusinessException("Follow request conflicts with existing data", HttpStatus.CONFLICT);
            }

            throw exception;
        }
    }

    private boolean isFollowUniqueConstraintViolation(Throwable exception) {
        Throwable current = exception;

        while (current != null) {
            if (current instanceof SQLException sqlException) {
                int errorCode = sqlException.getErrorCode();
                String message = sqlException.getMessage();

                boolean isUniqueViolation = errorCode == 2601 || errorCode == 2627;

                boolean isFollowConstraint = message != null && message.contains("UQ_FollowedTeam_User_Team");

                return isUniqueViolation && isFollowConstraint;
            }

            current = current.getCause();
        }

        return false;
    }

    @Transactional
    public boolean unfollowTeam(String email, Long teamId) {
        User user = getUser(email);

        var followedTeam = followedTeamRepository.findByUser_IdAndTeam_Id(user.getId(), teamId);

        // Chưa theo dõi thì không xóa gì cả.
        if (followedTeam.isEmpty()) {
            return false;
        }

        followedTeamRepository.delete(followedTeam.get());
        return true;
    }

    @Transactional(readOnly = true)
    public List<FollowedCompetitionResponse> getFollowedCompetitions(String email) {
        User user = getUser(email);

        return followedCompetitionRepository.findAllByUser_IdOrderByCreatedAtDesc(user.getId()).stream()
                .map(followedCompetition -> {
                    Competition competition = followedCompetition.getCompetition();
                    return new FollowedCompetitionResponse(
                            competition.getId(),
                            competition.getName(),
                            competition.getSourceName(),
                            competition.getExternalId(),
                            competition.getType(),
                            competition.getFreeTierAvailable(),
                            followedCompetition.getCreatedAt()
                    );
                })
                .toList();
    }

    @Transactional
    public boolean followCompetition(String email, Long competitionId) {
        User user = getUser(email);
        Competition competition = competitionRepository.findById(competitionId)
                .orElseThrow(() -> new BusinessException("Competition not found", HttpStatus.NOT_FOUND));

        // Đã theo dõi thì không tạo bản ghi mới.
        if (followedCompetitionRepository.existsByUser_IdAndCompetition_Id(user.getId(), competitionId)) {
            return false;
        }

        FollowedCompetition followedCompetition = new FollowedCompetition();
        followedCompetition.setUser(user);
        followedCompetition.setCompetition(competition);
        followedCompetition.setCreatedAt(clock.instant());

        try {
            followedCompetitionRepository.saveAndFlush(followedCompetition);
            return true;
        } catch (DataIntegrityViolationException exception) {
            if (isFollowCompetitionUniqueConstraintViolation(exception)) {
                throw new BusinessException("Follow request conflicts with existing data", HttpStatus.CONFLICT);
            }
            throw exception;
        }
    }

    private boolean isFollowCompetitionUniqueConstraintViolation(Throwable exception) {
        Throwable current = exception;

        while (current != null) {
            if (current instanceof SQLException sqlException) {
                int errorCode = sqlException.getErrorCode();
                String message = sqlException.getMessage();

                boolean isUniqueViolation = errorCode == 2601 || errorCode == 2627;
                boolean isFollowConstraint = message != null && message.contains("UQ_FollowedCompetition_User_Competition");

                return isUniqueViolation && isFollowConstraint;
            }
            current = current.getCause();
        }

        return false;
    }

    @Transactional
    public boolean unfollowCompetition(String email, Long competitionId) {
        User user = getUser(email);

        var followedCompetition = followedCompetitionRepository.findByUser_IdAndCompetition_Id(user.getId(), competitionId);

        // Chưa theo dõi thì không xóa gì cả.
        if (followedCompetition.isEmpty()) {
            return false;
        }

        followedCompetitionRepository.delete(followedCompetition.get());
        return true;
    }

    private User getUser(String email) {
        return userAccountService.findByEmail(email).orElseThrow(() -> new BusinessException("User not found", HttpStatus.UNAUTHORIZED));
    }
}