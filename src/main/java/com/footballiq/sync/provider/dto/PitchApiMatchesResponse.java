package com.footballiq.sync.provider.dto;

import java.util.List;

public record PitchApiMatchesResponse(
        DataWrapper data
) {
    public record DataWrapper(
            List<PitchApiMatchDto> matches
    ) {
    }
}