package com.footballiq.sync.provider;

import com.footballiq.sync.model.FootballCompetitionData;

import java.util.List;

public interface CompetitionCatalogProvider {

    List<FootballCompetitionData> fetchCatalog();
}
