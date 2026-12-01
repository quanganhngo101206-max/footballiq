package com.footballiq.sync.model;

import java.util.List;

public record MatchLineupData(
        boolean available,
        TeamLineup home,
        TeamLineup away
) {
    public static MatchLineupData unavailable() {
        return new MatchLineupData(false, null, null);
    }

    public record TeamLineup(
            String formation,
            boolean confirmed,
            String lineupType,
            String coach,
            List<Player> starters,
            List<Player> substitutes
    ) {
        public TeamLineup {
            starters = List.copyOf(starters);
            substitutes = List.copyOf(substitutes);
        }
    }

    public record Player(
            String externalId,
            String name,
            String shirtNumber,
            Integer positionId,
            boolean captain,
            Double pitchX,
            Double pitchY,
            String imageUrl,
            Double rating
    ) {
    }
}
