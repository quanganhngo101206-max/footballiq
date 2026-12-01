package com.footballiq.home.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
@ConfigurationProperties(prefix = "home.featured")
public class HomeProperties {

    private List<Long> globalCompetitionIds = new ArrayList<>();
    private Map<String, List<Long>> domestic = new LinkedHashMap<>();

    public List<Long> getGlobalCompetitionIds() {
        return globalCompetitionIds;
    }

    public void setGlobalCompetitionIds(List<Long> globalCompetitionIds) {
        this.globalCompetitionIds = globalCompetitionIds == null
                ? new ArrayList<>()
                : new ArrayList<>(globalCompetitionIds);
    }

    public Map<String, List<Long>> getDomestic() {
        return domestic;
    }

    public void setDomestic(Map<String, List<Long>> domestic) {
        this.domestic = domestic == null
                ? new LinkedHashMap<>()
                : new LinkedHashMap<>(domestic);
    }
}
