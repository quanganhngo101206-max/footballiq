package com.footballiq.competition.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "Competition", uniqueConstraints = {@UniqueConstraint(name = "UQ_Competition_Source_External", columnNames = {"source_name", "external_id"})})
public class Competition {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "country_id")
    private Country country;

    @Column(name = "external_id", nullable = false, length = 100)
    private String externalId;

    @Column(name = "source_name", nullable = false, length = 100)
    private String sourceName;

    @Column(name = "name", nullable = false, length = 200)
    private String name;

    @Column(name = "type", nullable = false, length = 30)
    private String type;

    @Column(name = "country_code", length = 3)
    private String countryCode;

    @Column(name = "free_tier_available")
    private Boolean freeTierAvailable;

    public Competition() {
    }

    public Long getId() {
        return id;
    }

    public Country getCountry() {
        return country;
    }

    public void setCountry(Country country) {
        this.country = country;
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

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getCountryCode() {
        return countryCode;
    }

    public void setCountryCode(String countryCode) {
        this.countryCode = countryCode;
    }

    public Boolean getFreeTierAvailable() {
        return freeTierAvailable;
    }

    public void setFreeTierAvailable(Boolean freeTierAvailable) {
        this.freeTierAvailable = freeTierAvailable;
    }
}