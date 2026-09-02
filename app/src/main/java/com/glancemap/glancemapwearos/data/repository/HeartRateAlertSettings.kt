package com.glancemap.glancemapwearos.data.repository

/**
 * Settings for heart rate alerts configuration.
 */
data class HeartRateAlertSettings(
    val highEnabled: Boolean = false,
    val highBpm: Int = 160,
    val lowEnabled: Boolean = false,
    val lowBpm: Int = 60,
)
