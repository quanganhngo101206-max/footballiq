package com.footballiq.home.config;

import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.bind.Bindable;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.context.properties.source.MapConfigurationPropertySource;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HomePropertiesTest {

    @Test
    void defaultsToEmptyFeaturedGroups() {
        HomeProperties properties = new HomeProperties();

        assertTrue(properties.getGlobalCompetitionIds().isEmpty());
        assertTrue(properties.getDomestic().isEmpty());
    }

    @Test
    void bindsGlobalIdsAndDomesticIdsByProviderCountryCode() {
        MapConfigurationPropertySource source = new MapConfigurationPropertySource(Map.of(
                "home.featured.global-competition-ids", "11,12",
                "home.featured.domestic[TEST_CODE]", "21,22"
        ));

        HomeProperties properties = new Binder(source)
                .bind("home.featured", Bindable.of(HomeProperties.class))
                .orElseThrow(() -> new IllegalStateException("Home Featured properties were not bound"));

        assertEquals(List.of(11L, 12L), properties.getGlobalCompetitionIds());
        assertEquals(List.of(21L, 22L), properties.getDomestic().get("TEST_CODE"));
    }
}
