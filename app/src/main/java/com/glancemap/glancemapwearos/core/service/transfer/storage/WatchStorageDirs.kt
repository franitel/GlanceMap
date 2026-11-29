package com.glancemap.glancemapwearos.core.service.transfer.storage

import android.content.Context
import java.io.File

/**
 * Centralized storage directories for the watch app.
 *
 * Uses [Context.getExternalFilesDir] so data survives `adb install -r` upgrades
 * and lives at `/sdcard/Android/data/<pkg>/files/` where it is visible via ADB
 * and file managers without root.
 */
object WatchStorageDirs {
    fun mapsDir(context: Context): File = requireDir(context.getExternalFilesDir("maps") ?: fallbackDir(context, "maps"))

    fun gpxDir(context: Context): File = requireDir(context.getExternalFilesDir("gpx") ?: fallbackDir(context, "gpx"))

    fun poiDir(context: Context): File = requireDir(context.getExternalFilesDir("poi") ?: fallbackDir(context, "poi"))

    fun oamDownloadsDir(context: Context): File = requireDir(context.getExternalFilesDir("oam_downloads") ?: fallbackDir(context, "oam_downloads"))

    fun userPoiDir(context: Context): File = requireDir(context.getExternalFilesDir("user_poi") ?: fallbackDir(context, "user_poi"))

    fun demDir(
        context: Context,
        subDir: String,
    ): File = requireDir(File(mapsDir(context), subDir))

    /** Resolve a map file by name inside [mapsDir]. */
    fun mapFile(
        context: Context,
        fileName: String,
    ): File = File(mapsDir(context), File(fileName).name)

    /** Resolve a gpx file by name inside [gpxDir]. */
    fun gpxFile(
        context: Context,
        fileName: String,
    ): File = File(gpxDir(context), File(fileName).name)

    /** Resolve a poi file by name inside [poiDir]. */
    fun poiFile(
        context: Context,
        fileName: String,
    ): File = File(poiDir(context), File(fileName).name)

    private fun fallbackDir(
        context: Context,
        name: String,
    ): File = context.getDir(name, Context.MODE_PRIVATE)

    private fun requireDir(dir: File): File {
        if (!dir.exists()) dir.mkdirs()
        return dir
    }
}
