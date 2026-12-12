package com.glancemap.glancemapwearos.core.service.location.policy

import com.glancemap.glancemapwearos.core.service.location.config.RECORDING_SCREEN_OFF_FIX_MAX_AGE_MS
import com.glancemap.glancemapwearos.core.service.location.model.LocationScreenState
import org.junit.Assert.assertEquals
import org.junit.Test

class LocationFixPolicyRecordingFreshnessTest {
    @Test
    fun screenOffRecordingAllowsSixtySecondFixes() {
        assertEquals(
            RECORDING_SCREEN_OFF_FIX_MAX_AGE_MS,
            LocationFixPolicy.recordingScreenOffFreshnessMaxAgeMs(
                gpsIntervalMs = 1_000L,
                trackingEnabled = true,
                screenState = LocationScreenState.SCREEN_OFF,
            ),
        )
    }

    @Test
    fun ambientRecordingAllowsSixtySecondFixes() {
        assertEquals(
            RECORDING_SCREEN_OFF_FIX_MAX_AGE_MS,
            LocationFixPolicy.recordingScreenOffFreshnessMaxAgeMs(
                gpsIntervalMs = 1_000L,
                trackingEnabled = true,
                screenState = LocationScreenState.AMBIENT,
            ),
        )
    }

    @Test
    fun interactiveRecordingKeepsStrictFreshness() {
        val strictMaxAgeMs = LocationFixPolicy.strictFreshFixMaxAgeMs(1_000L)
        assertEquals(
            strictMaxAgeMs,
            LocationFixPolicy.recordingScreenOffFreshnessMaxAgeMs(
                gpsIntervalMs = 1_000L,
                trackingEnabled = true,
                screenState = LocationScreenState.INTERACTIVE,
            ),
        )
    }

    @Test
    fun screenOffWithoutTrackingKeepsStrictFreshness() {
        val strictMaxAgeMs = LocationFixPolicy.strictFreshFixMaxAgeMs(1_000L)
        assertEquals(
            strictMaxAgeMs,
            LocationFixPolicy.recordingScreenOffFreshnessMaxAgeMs(
                gpsIntervalMs = 1_000L,
                trackingEnabled = false,
                screenState = LocationScreenState.SCREEN_OFF,
            ),
        )
    }

    @Test
    fun longIntervalIsNeverShortenedByRelaxedCeiling() {
        val strictMaxAgeMs = LocationFixPolicy.strictFreshFixMaxAgeMs(120_000L)
        assertEquals(
            strictMaxAgeMs,
            LocationFixPolicy.recordingScreenOffFreshnessMaxAgeMs(
                gpsIntervalMs = 120_000L,
                trackingEnabled = true,
                screenState = LocationScreenState.SCREEN_OFF,
            ),
        )
    }
}
