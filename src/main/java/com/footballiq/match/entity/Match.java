package com.footballiq.match.entity;

import com.footballiq.competition.entity.CompetitionSeason;
import com.footballiq.team.entity.Team;
import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "Match")
public class Match {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "external_id", nullable = false, length = 100)
    private String externalId;

    @Column(name = "source_name", nullable = false, length = 100)
    private String sourceName;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "competition_season_id", nullable = false)
    private CompetitionSeason competitionSeason;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "home_team_id", nullable = false)
    private Team homeTeam;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "away_team_id", nullable = false)
    private Team awayTeam;

    @Column(name = "match_time", nullable = false)
    private Instant matchTime;

    @Column(name = "match_time_known", nullable = false)
    private boolean matchTimeKnown = true;

    @Column(name = "status", nullable = false, length = 30)
    private String status;

    @Column(name = "home_score")
    private Integer homeScore;

    @Column(name = "away_score")
    private Integer awayScore;

    @Column(name = "duration_minutes")
    private Integer durationMinutes;

    @Column(name = "last_synced_at", nullable = false)
    private Instant lastSyncedAt;

    @Column(name = "content_changed_at", nullable = false)
    private Instant contentChangedAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getExternalId() {
        return externalId;
    }

    public void setExternalId(String externalId) {
        this.externalId = externalId;
    }

    public String getSourceName() {
        return sourceName;
    }

    public void setSourceName(String sourceName) {
        this.sourceName = sourceName;
    }

    public CompetitionSeason getCompetitionSeason() {
        return competitionSeason;
    }

    public void setCompetitionSeason(CompetitionSeason competitionSeason) {
        this.competitionSeason = competitionSeason;
    }

    public Team getHomeTeam() {
        return homeTeam;
    }

    public void setHomeTeam(Team homeTeam) {
        this.homeTeam = homeTeam;
    }

    public Team getAwayTeam() {
        return awayTeam;
    }

    public void setAwayTeam(Team awayTeam) {
        this.awayTeam = awayTeam;
    }

    public Instant getMatchTime() {
        return matchTime;
    }

    public void setMatchTime(Instant matchTime) {
        this.matchTime = matchTime;
    }

    public boolean isMatchTimeKnown() {
        return matchTimeKnown;
    }

    public void setMatchTimeKnown(boolean matchTimeKnown) {
        this.matchTimeKnown = matchTimeKnown;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Integer getHomeScore() {
        return homeScore;
    }

    public void setHomeScore(Integer homeScore) {
        this.homeScore = homeScore;
    }

    public Integer getAwayScore() {
        return awayScore;
    }

    public void setAwayScore(Integer awayScore) {
        this.awayScore = awayScore;
    }

    public Integer getDurationMinutes() {
        return durationMinutes;
    }

    public void setDurationMinutes(Integer durationMinutes) {
        this.durationMinutes = durationMinutes;
    }

    public Instant getLastSyncedAt() {
        return lastSyncedAt;
    }

    public void setLastSyncedAt(Instant lastSyncedAt) {
        this.lastSyncedAt = lastSyncedAt;
    }

    public Instant getContentChangedAt() {
        return contentChangedAt;
    }

    public void setContentChangedAt(Instant contentChangedAt) {
        this.contentChangedAt = contentChangedAt;
    }
}