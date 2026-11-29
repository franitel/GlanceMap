package com.glancemap.glancemapwearos.core.service.location.model

import android.location.Location
import com.glancemap.glancemapwearos.core.service.location.policy.LocationSourceMode

/**
 * Quality assessment for a location fix used in recording decisions.
 * Evaluates freshness, accuracy, and source reliability to determine if a fix should be recorded.
 */
internal data class RecordedLocationQuality(
    val sourceMode: LocationSourceMode?,
    val speedAccuracyMps: Float?,
) {
    companion object {
        // Threshold for considering a fix stale (typically 5 seconds)
        private const val STALE_FIX_MAX_AGE_MS = 5_000L

        // Maximum acceptable accuracy for high-quality fixes (typically 20 meters)
        private const val HIGH_QUALITY_ACCURACY_M = 20f

        // Maximum accuracy allowed for watch GPS degraded fixes
        private const val WATCH_GPS_DEGRADED_MAX_ACCURACY_M = 125f

        /**
         * Evaluates the quality of a location fix for recording purposes.
         * Returns quality information including source mode, speed accuracy, and freshness assessment.
         */
        fun evaluate(
            location: Location?,
            sourceMode: String?,
            nowElapsedMs: Long,
        ): RecordedLocationQuality {
            if (location == null) {
                return RecordedLocationQuality(null, null)
            }

            // Calculate fix age from elapsed realtime or wall clock time
            val ageMs =
                if (location.elapsedRealtimeNanos > 0L) {
                    val fixElapsedMs = location.elapsedRealtimeNanos / 1_000_000L
                    if (fixElapsedMs > nowElapsedMs + 2_000L) {
                        Long.MAX_VALUE // Future timestamp, treat as stale
                    } else {
                        (nowElapsedMs - fixElapsedMs).coerceAtLeast(0L)
                    }
                } else {
                    val nowWallClockMs = System.currentTimeMillis()
                    if (location.time > nowWallClockMs + 2_000L) {
                        Long.MAX_VALUE // Future timestamp, treat as stale
                    } else {
                        (nowWallClockMs - location.time).coerceAtLeast(0L)
                    }
                }

            val fixAgeMs = ageMs.takeIf { it != Long.MAX_VALUE } ?: Long.MAX_VALUE

            // Determine source mode from the string or default to AUTO_FUSED
            val determinedSourceMode =
                when (sourceMode) {
                    "watch_gps" -> LocationSourceMode.WATCH_GPS
                    "auto_fused" -> LocationSourceMode.AUTO_FUSED
                    "passive_external" -> LocationSourceMode.PASSIVE_EXTERNAL
                    else -> null
                }

            // Evaluate accuracy based on source mode
            val accuracyM = location.accuracy?.takeIf { it.isFinite() } ?: Float.POSITIVE_INFINITY
            val watchGpsDegradedMaxAccuracy = 125f // Known watch GPS floor accuracy

            // Check if accuracy is within acceptable limits
            val isHighQuality =
                when (determinedSourceMode) {
                    LocationSourceMode.WATCH_GPS -> accuracyM <= watchGpsDegradedMaxAccuracy
                    else -> accuracyM <= HIGH_QUALITY_ACCURACY_M
                }

            // Evaluate speed accuracy
            var speedAccuracyMps: Float? = null
            if (location.hasSpeed()) {
                val reportedSpeed = location.speed?.takeIf { it.isFinite() } ?: 0f
                val reportedSpeedAccuracy = location.speedAccuracyMetersPerSecond?.takeIf { it.isFinite() && it >= 0f } ?: 100f // Default to 100m/s if not available
                speedAccuracyMps = minOf(reportedSpeed, reportedSpeedAccuracy)
            }

            return RecordedLocationQuality(
                sourceMode = determinedSourceMode,
                speedAccuracyMps = speedAccuracyMps,
            )
        }
    }
}

internal fun Location.recordingLocationQuality(
    sourceMode: String?,
    nowElapsedMillis: Long,
): RecordedLocationQuality = RecordedLocationQuality.evaluate(this, sourceMode, nowElapsedMillis)
