package com.footballiq.sync.provider.dto;

import java.util.List;

public record PitchApiLeaguesResponse(DataWrapper data) {

    public record DataWrapper(List<PitchApiLeagueDto> leagues) {
    }
}
