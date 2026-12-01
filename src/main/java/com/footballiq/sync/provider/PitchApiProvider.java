package com.footballiq.sync.provider;

import com.footballiq.sync.provider.dto.PitchApiMatchesResponse;
import com.footballiq.sync.provider.dto.PitchApiLeagueDto;
import com.footballiq.sync.provider.dto.PitchApiLeaguesResponse;
import com.footballiq.sync.provider.mapper.PitchApiMatchMapper;
import com.footballiq.sync.model.FootballCompetitionData;
import com.footballiq.sync.model.MatchLineupData;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.net.URI;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class PitchApiProvider implements FootballApiProvider, CompetitionCatalogProvider {

    private static final Logger log = LoggerFactory.getLogger(PitchApiProvider.class);

    private final RestClient restClient;

    public PitchApiProvider(RestClient pitchApiRestClient) {
        this.restClient = pitchApiRestClient;
    }

    @Override
    public List<FootballCompetitionData> fetchCatalog() {
        PitchApiLeaguesResponse response;
        try {
            response = restClient.get().uri("/v1/leagues").retrieve().body(PitchApiLeaguesResponse.class);
        } catch (RestClientException exception) {
            log.error("PitchAPI league catalog request failed: {}", exception.getMessage());
            throw new FootballApiException("Failed to fetch league catalog from PitchAPI", exception);
        }

        if (response == null || response.data() == null || response.data().leagues() == null) {
            throw new FootballApiException("PitchAPI returned a malformed league catalog (missing data.leagues)");
        }

        List<FootballCompetitionData> catalog = new ArrayList<>(response.data().leagues().size());
        for (int leagueIndex = 0; leagueIndex < response.data().leagues().size(); leagueIndex++) {
            PitchApiLeagueDto league = response.data().leagues().get(leagueIndex);
            if (league == null) {
                throw new FootballApiException("PitchAPI returned a null league at catalog index " + leagueIndex);
            }

            List<String> invalidFields = new ArrayList<>();
            if (isBlank(league.id()) || league.id().length() > 100) {
                invalidFields.add("id");
            }
            if (isBlank(league.name()) || league.name().length() > 200) {
                invalidFields.add("name");
            }
            if (league.seasons() == null) {
                invalidFields.add("seasons");
            }
            if (!invalidFields.isEmpty()) {
                throw new FootballApiException("PitchAPI returned an invalid league at catalog index " + leagueIndex + " (fields: " + String.join(", ", invalidFields) + ")");
            }

            for (int seasonIndex = 0; seasonIndex < league.seasons().size(); seasonIndex++) {
                String season = league.seasons().get(seasonIndex);
                if (isBlank(season) || season.length() > 30) {
                    throw new FootballApiException("PitchAPI returned an invalid season at catalog index " + leagueIndex + ", season index " + seasonIndex);
                }
            }

            String countryCode = league.countryCode();
            if (countryCode != null && countryCode.length() > 3) {
                log.warn("Ignoring country_code longer than 3 characters for PitchAPI league id={}", league.id());
                countryCode = null;
            }

            catalog.add(new FootballCompetitionData(league.id(), league.name(), countryCode, league.free(), List.copyOf(league.seasons())));
        }

        log.info("Fetched {} competitions from PitchAPI catalog", catalog.size());
        return List.copyOf(catalog);
    }

    @Override
    public EventFetchResult fetchEvents(String sourceMatchId) {
        log.info("Fetching match events from PitchAPI: matchId={}", sourceMatchId);

        try {
            Map<?, ?> response = restClient.get().uri("/v1/matches/{matchId}/events", sourceMatchId).retrieve().body(Map.class);

            if (response == null || !(response.get("data") instanceof Map<?, ?> data) || !(data.get("events") instanceof List<?> rawEvents)) {
                throw new FootballApiException("PitchAPI returned malformed match events");
            }

            List<MatchEventData> events = new ArrayList<>(rawEvents.size());
            for (Object rawEvent : rawEvents) {
                if (!(rawEvent instanceof Map<?, ?> event)) {
                    throw new FootballApiException("PitchAPI returned an invalid match event");
                }

                String eventType = firstString(event.get("event_type"), event.get("type"));
                Integer minute = integerValue(event.get("minute"));
                if (eventType == null || minute == null || minute < 0) {
                    throw new FootballApiException("PitchAPI returned an event without a valid type or minute");
                }

                events.add(new MatchEventData(eventType, minute, integerValue(event.get("minute_added")), nestedName(event.get("player")), nestedName(event.get("sub_in_player")), firstString(event.get("team_id"), nestedId(event.get("team"))), integerValue(event.get("score_home")), integerValue(event.get("score_away"))));
            }

            return new EventFetchResult(true, List.copyOf(events));
        } catch (RestClientException exception) {
            log.warn("PitchAPI events request failed for matchId={}: {}", sourceMatchId, exception.getMessage());
            throw new FootballApiException("Failed to fetch match events from PitchAPI", exception);
        }
    }

    @Override
    public MatchLineupData fetchLineups(String sourceMatchId) {
        Map<?, ?> response;
        try {
            response = restClient.get().uri("/v1/matches/{matchId}/lineups", sourceMatchId).retrieve().body(Map.class);
        } catch (RestClientResponseException exception) {
            if (exception.getStatusCode().value() == 404) {
                log.info("PitchAPI has no lineup data for matchId={}", sourceMatchId);
                return MatchLineupData.unavailable();
            }
            log.warn("PitchAPI lineups request failed for matchId={}: {}", sourceMatchId, exception.getMessage());
            throw new FootballApiException("Failed to fetch match lineups from PitchAPI", exception);
        } catch (RestClientException exception) {
            log.warn("PitchAPI lineups request failed for matchId={}: {}", sourceMatchId, exception.getMessage());
            throw new FootballApiException("Failed to fetch match lineups from PitchAPI", exception);
        }

        if (response == null || !(response.get("data") instanceof Map<?, ?> data)) {
            throw new FootballApiException("PitchAPI returned malformed match lineups");
        }

        Map<String, String> playerImages = fetchMatchPlayerImages(sourceMatchId);
        return new MatchLineupData(true, mapTeamLineup(data.get("home"), playerImages), mapTeamLineup(data.get("away"), playerImages));
    }

    private Map<String, String> fetchMatchPlayerImages(String sourceMatchId) {
        Map<?, ?> response;
        try {
            response = restClient.get().uri("/v1/matches/{matchId}/players", sourceMatchId).retrieve().body(Map.class);
        } catch (RestClientResponseException exception) {
            if (exception.getStatusCode().value() == 404) {
                log.info("PitchAPI has no player images for matchId={}", sourceMatchId);
                return Map.of();
            }
            throw new FootballApiException("Failed to fetch match player images from PitchAPI", exception);
        } catch (RestClientException exception) {
            throw new FootballApiException("Failed to fetch match player images from PitchAPI", exception);
        }

        if (response == null || !(response.get("data") instanceof List<?> players)) {
            throw new FootballApiException("PitchAPI returned malformed match player data");
        }

        Map<String, String> images = new HashMap<>();
        for (Object value : players) {
            if (!(value instanceof Map<?, ?> entry) || !(entry.get("player") instanceof Map<?, ?> player)) {
                throw new FootballApiException("PitchAPI returned an invalid match player");
            }
            String playerId = stringValue(player.get("id"));
            String imageUrl = safePlayerImageUrl(stringValue(player.get("image_url")));
            if (playerId != null && !playerId.isBlank() && imageUrl != null) {
                images.put(playerId, imageUrl);
            }
        }
        return Map.copyOf(images);
    }

    private static MatchLineupData.TeamLineup mapTeamLineup(Object value, Map<String, String> playerImages) {
        if (!(value instanceof Map<?, ?> team)) {
            throw new FootballApiException("PitchAPI returned a match lineup without a team");
        }
        return new MatchLineupData.TeamLineup(stringValue(team.get("formation")), Boolean.TRUE.equals(team.get("confirmed")), stringValue(team.get("lineup_type")), nestedName(team.get("coach")), mapLineupPlayers(team.get("starters"), playerImages), mapLineupPlayers(team.get("subs"), playerImages));
    }

    private static List<MatchLineupData.Player> mapLineupPlayers(Object value, Map<String, String> playerImages) {
        if (value == null) {
            return List.of();
        }
        if (!(value instanceof List<?> rawPlayers)) {
            throw new FootballApiException("PitchAPI returned an invalid lineup player list");
        }
        List<MatchLineupData.Player> players = new ArrayList<>(rawPlayers.size());
        for (Object rawPlayer : rawPlayers) {
            if (!(rawPlayer instanceof Map<?, ?> player)) {
                throw new FootballApiException("PitchAPI returned an invalid lineup player");
            }
            String playerId = stringValue(player.get("player_id"));
            String name = stringValue(player.get("name"));
            if (playerId == null || playerId.isBlank() || name == null || name.isBlank()) {
                throw new FootballApiException("PitchAPI returned a lineup player without an id or name");
            }
            players.add(new MatchLineupData.Player(playerId, name, textValue(player.get("shirt_number")), integerValue(player.get("position_id")), Boolean.TRUE.equals(player.get("is_captain")), pitchCoordinate(player.get("pitch_x")), pitchCoordinate(player.get("pitch_y")), playerImages.get(playerId), null));
        }
        return List.copyOf(players);
    }

    private static String safePlayerImageUrl(String value) {
        if (value == null) {
            return null;
        }
        try {
            URI uri = URI.create(value);
            if ("https".equalsIgnoreCase(uri.getScheme()) && "cdn.pitchapi.dev".equalsIgnoreCase(uri.getHost()) && uri.getPath() != null && (uri.getPath().startsWith("/players/") || uri.getPath().startsWith("/images/players/"))) {
                return uri.toString();
            }
        } catch (IllegalArgumentException ignored) {
            log.warn("Ignoring malformed player image URL from PitchAPI");
            return null;
        }
        return null;
    }

    private static String textValue(Object value) {
        return value instanceof String text ? text : value instanceof Number number ? number.toString() : null;
    }

    private static Double decimalValue(Object value) {
        return value instanceof Number number ? number.doubleValue() : null;
    }

    private static Double pitchCoordinate(Object value) {
        Double coordinate = decimalValue(value);
        if (coordinate != null && (coordinate < 0 || coordinate > 1)) {
            throw new FootballApiException("PitchAPI returned a lineup coordinate outside the 0-to-1 range");
        }
        return coordinate;
    }

    private static String nestedName(Object value) {
        return value instanceof Map<?, ?> map ? stringValue(map.get("name")) : null;
    }

    private static String nestedId(Object value) {
        return value instanceof Map<?, ?> map ? stringValue(map.get("id")) : null;
    }

    private static String firstString(Object first, Object second) {
        String firstValue = stringValue(first);
        return firstValue != null ? firstValue : stringValue(second);
    }

    private static String stringValue(Object value) {
        return value instanceof String text ? text : null;
    }

    private static Integer integerValue(Object value) {
        return value instanceof Number number ? number.intValue() : null;
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    @Override
    public FetchResult fetchMatches(String competitionExternalId, String season) {
        log.info("Fetching matches from PitchAPI: leagueId={}, season={}", competitionExternalId, season);

        PitchApiMatchesResponse response;
        try {
            response = restClient.get().uri("/v1/leagues/{leagueId}/matches?status=all&season={season}", competitionExternalId, season).retrieve().body(PitchApiMatchesResponse.class);
        } catch (RestClientException e) {
            log.error("PitchAPI request failed: leagueId={}, season={}, error={}", competitionExternalId, season, e.getMessage());
            throw new FootballApiException("Failed to fetch matches from PitchAPI", e);
        }

        if (response == null || response.data() == null || response.data().matches() == null) {
            log.error("PitchAPI returned a malformed response: leagueId={}, season={}", competitionExternalId, season);
            throw new FootballApiException("PitchAPI returned a malformed response (missing data.matches)");
        }

        FetchResult result = PitchApiMatchMapper.mapAll(response.data().matches());
        log.info("Fetched {} matches ({} unmappable): leagueId={}, season={}", result.matches().size(), result.invalidCount(), competitionExternalId, season);
        return result;
    }
}