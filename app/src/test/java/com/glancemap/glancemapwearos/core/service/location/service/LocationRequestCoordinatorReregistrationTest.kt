package com.glancemap.glancemapwearos.core.service.location.service

import com.glancemap.glancemapwearos.core.service.diagnostics.DebugTelemetry
import com.glancemap.glancemapwearos.core.service.location.adapters.CurrentLocationRequestParams
import com.glancemap.glancemapwearos.core.service.location.adapters.LocationGateway
import com.glancemap.glancemapwearos.core.service.location.adapters.LocationUpdateEvent
import com.glancemap.glancemapwearos.core.service.location.adapters.LocationUpdateRequestParams
import com.glancemap.glancemapwearos.core.service.location.adapters.LocationUpdateSink
import com.glancemap.glancemapwearos.core.service.location.engine.LocationEngine
import com.glancemap.glancemapwearos.core.service.location.model.LocationPermissionSnapshot
import com.glancemap.glancemapwearos.core.service.location.model.LocationScreenState
import com.glancemap.glancemapwearos.core.service.location.telemetry.LocationServiceTelemetry
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * A recording session may start while the service is already running. The OS can drop our
 * location registration meanwhile (provider reset, app-idle stop) and the engine cannot observe
 * it, so the cached applied request must be invalidated before re-requesting. Otherwise the
 * first fixes never arrive and the recording starts empty.
 */
class LocationRequestCoordinatorReregistrationTest {
    @Test
    fun forceRequestRefreshReRegistersAfterCachedApplyWouldOtherwiseSkip() =
        runBlocking {
            val engine = LocationEngine(newTelemetry())
            DebugTelemetry.setEnabledFromCaptureSettings(false)
            val gateway = CountingLocationGateway()
            val coordinator = newCoordinator(this, engine, gateway)

            coordinator.requestLocationUpdateIfNeeded()
            withTimeout(AWAIT_MS) {
                while (gateway.requestCount == 0) yield()
            }
            assertEquals(1, gateway.requestCount)

            // With the cached apply the repeated request is a no-op, which is exactly what leaves
            // the service without a live OS registration after the provider drops it while idle.
            coordinator.requestLocationUpdateIfNeeded()
            repeat(16) { yield() }
            assertEquals(1, gateway.requestCount)

            engine.forceRequestRefresh()
            coordinator.requestLocationUpdateIfNeeded()
            withTimeout(AWAIT_MS) {
                while (gateway.requestCount < 2) yield()
            }
            assertEquals(2, gateway.requestCount)
        }

    private companion object {
        const val AWAIT_MS = 1_000L
    }
}

private fun newTelemetry() = LocationServiceTelemetry(tag = "LocTelemetryTest", summaryIntervalMs = 60_000L)

private fun newCoordinator(
    scope: CoroutineScope,
    engine: LocationEngine,
    gateway: LocationGateway,
): LocationRequestCoordinator =
    LocationRequestCoordinator(
        serviceScope = scope,
        engine = engine,
        telemetry = newTelemetry(),
        readAndStoreLocationPermissions = {
            LocationPermissionSnapshot(
                hasFinePermission = true,
                hasCoarsePermission = true,
            )
        },
        updateSelfHealMonitor = {},
        updateGnssDiagnostics = {},
        foregroundRefresh = {},
        inspectLocationEnvironment = { _, _, _ -> LocationEnvironmentAction.CONTINUE },
        cancelImmediateLocationWork = {},
        currentState = {
            RequestUpdateState(
                bound = false,
                tracking = true,
                keepOpen = true,
                watchOnlyRequested = false,
                watchOnlyEffective = false,
                screenState = LocationScreenState.INTERACTIVE,
                backgroundGps = false,
                runtimeReason = "recording",
                passiveLocationExperiment = false,
                userIntervalMs = 3_000L,
                ambientIntervalMs = 60_000L,
            )
        },
        effectiveUpdateIntervalMs = { 3_000L },
        strictSourceWarmupMs = 0L,
        setSourceModeWarmup = { _, _ -> },
        clearSourceModeWarmup = {},
        locationGatewayFor = { gateway },
        locationUpdateSink = { NoopReregistrationSink },
        removeAllLocationUpdates = {},
        removeInactiveLocationUpdates = {},
        onNoPermissions = {},
        onNoRequestSpec = { _, _ -> },
        onRequestApplied = { _, _ -> },
        onRequestFailed = {},
        maybeTriggerInteractiveSelfHealNow = { _, _, _ -> },
        recordEnergySample = { _, _ -> },
        elapsedRealtime = { 1_000L },
    )

private class CountingLocationGateway : LocationGateway {
    var requestCount: Int = 0

    override suspend fun getCurrentLocation(request: CurrentLocationRequestParams) = null

    override suspend fun getLastLocation() = null

    override suspend fun requestLocationUpdates(
        request: LocationUpdateRequestParams,
        sink: LocationUpdateSink,
    ) {
        requestCount += 1
    }

    override suspend fun removeLocationUpdates() = Unit

    override fun removeLocationUpdatesBestEffort() = Unit
}

private object NoopReregistrationSink : LocationUpdateSink {
    override fun onLocations(event: LocationUpdateEvent) = Unit
}
