package com.footballiq.sync.config;

import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertThrows;

class SyncPropertiesTest {

    @Test
    void minimumInterval_cannotBeConfiguredBelowFairUseFloor() {
        SyncProperties properties = new SyncProperties();

        assertThrows(
                IllegalArgumentException.class,
                () -> properties.setMinimumInterval(Duration.ofMinutes(29))
        );
    }
}
