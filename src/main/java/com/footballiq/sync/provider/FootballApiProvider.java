package com.footballiq.sync.provider;

import com.footballiq.sync.model.FootballMatchData;
import com.footballiq.sync.model.MatchLineupData;

import java.util.List;

public interface FootballApiProvider {

    /**
     * Fetches matches of one competition and season.
     *
     * @throws FootballApiException when the request fails or the response structure is invalid.
     *                              A well-formed response with zero matches is NOT an error.
     */
    FetchResult fetchMatches(
            String competitionExternalId,
            String season
    );

    /** Optional match events. Providers that do not support events return unavailable. */
    default EventFetchResult fetchEvents(String sourceMatchId) {
        return new EventFetchResult(false, List.of());
    }

    /** Optional lineups. Providers without lineup support return unavailable. */
    default MatchLineupData fetchLineups(String sourceMatchId) {
        return MatchLineupData.unavailable();
    }

    /**
     * @param matches      records that were mapped successfully
     * @param invalidCount records of the response that could not be mapped and were skipped
     */
    record FetchResult(List<FootballMatchData> matches, int invalidCount) {
    }

    record EventFetchResult(boolean available, List<MatchEventData> events) {
    }

    record MatchEventData(
            String type,
            Integer minute,
            Integer minuteAdded,
            String playerName,
            String substituteName,
            String teamExternalId,
            Integer scoreHome,
            Integer scoreAway
    ) {
    }
}