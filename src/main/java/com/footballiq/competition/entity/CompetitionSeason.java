package com.footballiq.competition.entity;

import jakarta.persistence.*;

import java.time.LocalDate;

@Entity
@Table(name = "CompetitionSeason", uniqueConstraints = {@UniqueConstraint(name = "UQ_CompetitionSeason_Competition_Season", columnNames = {"competition_id", "season"})})
public class CompetitionSeason {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "competition_id", nullable = false)
    private Competition competition;

    @Column(name = "season", nullable = false, length = 30)
    private String season;

    @Column(name = "external_season_id", length = 100)
    private String externalSeasonId;

    @Column(name = "start_date")
    private LocalDate startDate;

    @Column(name = "end_date")
    private LocalDate endDate;

    @Column(name = "is_active", nullable = false)
    private boolean active = false;

    public CompetitionSeason() {
    }

    public Long getId() {
        return id;
    }

    public Competition getCompetition() {
        return competition;
    }

    public void setCompetition(Competition competition) {
        this.competition = competition;
    }

    public String getSeason() {
        return season;
    }

    public void setSeason(String season) {
        this.season = season;
    }

    public String getExternalSeasonId() {
        return externalSeasonId;
    }

    public void setExternalSeasonId(String externalSeasonId) {
        this.externalSeasonId = externalSeasonId;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDate startDate) {
        this.startDate = startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public void setEndDate(LocalDate endDate) {
        this.endDate = endDate;
    }

    public boolean isSyncEnabled() {
        return active;
    }

    public void setSyncEnabled(boolean syncEnabled) {
        this.active = syncEnabled;
    }
}