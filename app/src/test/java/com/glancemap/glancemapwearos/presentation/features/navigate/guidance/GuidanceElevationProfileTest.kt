package com.glancemap.glancemapwearos.presentation.features.navigate.guidance

import com.glancemap.glancemapwearos.presentation.features.gpx.TrackPoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mapsforge.core.model.LatLong

class GuidanceElevationProfileTest {
    @Test
    fun buildsReadOnlyProfileFromGuidanceSession() {
        val session = sessionWithElevation()

        val profile = buildGuidanceElevationProfile(session)

        assertNotNull(profile)
        assertEquals(listOf(100.0, 120.0, 110.0, 130.0), profile!!.samples.map { it.elevation })
        assertEquals(listOf(0.0, 100.0, 200.0, 300.0), profile.samples.map { it.distance })
        assertEquals(listOf(0.0, 20.0, 20.0, 40.0), profile.samples.map { it.cumulativeAscent })
        assertEquals(40.0, profile.totalAscent, 0.0)
        assertEquals(10.0, profile.totalDescent, 0.0)
        assertTrue(profile.samples[3].gapBefore)
        assertTrue(profile.samples.all { it.cumulativeDurationSec == null })
    }

    @Test
    fun returnsNullWhenTrackHasNoUsableElevation() {
        val points = points(elevations = listOf(100.0, null))
        val session =
            session.copy(
                trackPoints = points,
                cumulativeDistancesMeters = listOf(0.0, 100.0),
                totalDistanceMeters = 100.0,
                cumulativeAscentMeters = emptyList(),
                cumulativeDescentMeters = emptyList(),
            )

        assertNull(buildGuidanceElevationProfile(session))
    }

    private fun sessionWithElevation(): GpxGuidanceSession =
        session.copy(
            trackPoints = points(elevations = listOf(100.0, 120.0, 110.0, 130.0), gapAtLast = true),
            cumulativeDistancesMeters = listOf(0.0, 100.0, 200.0, 300.0),
            totalDistanceMeters = 300.0,
            cumulativeAscentMeters = listOf(0.0, 20.0, 20.0, 40.0),
            cumulativeDescentMeters = listOf(0.0, 0.0, 10.0, 10.0),
        )

    private fun points(
        elevations: List<Double?>,
        gapAtLast: Boolean = false,
    ): List<TrackPoint> =
        elevations.mapIndexed { index, elevation ->
            TrackPoint(
                latLong = LatLong(45.0, 6.0 + index * 0.001),
                elevation = elevation,
                startsNewSegment = gapAtLast && index == elevations.lastIndex,
            )
        }

    private val session =
        GpxGuidanceSession(
            trackId = "elevation.gpx",
            trackTitle = "Elevation route",
            trackPoints = emptyList(),
            cumulativeDistancesMeters = emptyList(),
            totalDistanceMeters = 0.0,
            instructions = emptyList(),
            startReached = true,
        )
}
