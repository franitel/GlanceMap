package com.glancemap.glancemapwearos.presentation.features.navigate.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import com.glancemap.glancemapwearos.R
import com.glancemap.glancemapwearos.presentation.features.gpx.CurrentElevationLabel
import com.glancemap.glancemapwearos.presentation.features.gpx.ElevationDeltaSummaryRow
import com.glancemap.glancemapwearos.presentation.features.gpx.ElevationLeftScale
import com.glancemap.glancemapwearos.presentation.features.gpx.ElevationProfileChart
import com.glancemap.glancemapwearos.presentation.features.gpx.ElevationSample
import com.glancemap.glancemapwearos.presentation.features.gpx.ElevationViewport
import com.glancemap.glancemapwearos.presentation.features.gpx.computeElevationProgress
import com.glancemap.glancemapwearos.presentation.features.gpx.elevationVisualBounds
import com.glancemap.glancemapwearos.presentation.features.gpx.formatElevationCompactText
import com.glancemap.glancemapwearos.presentation.features.navigate.guidance.TurnByTurnGuidanceState
import com.glancemap.glancemapwearos.presentation.ui.WearScreenSize
import com.glancemap.glancemapwearos.presentation.ui.cappedFontScale

/** Read-only navigation page: elevation curve plus done/remaining ascent and descent. */
@Composable
internal fun guidanceElevationPage(
    state: TurnByTurnGuidanceState,
    screenSize: WearScreenSize,
    isMetric: Boolean,
) {
    val profile = state.elevationProfile ?: return
    val samples = profile.samples
    if (samples.size < 2) return

    val trackDistance = maxOf(profile.totalDistance, samples.last().distance, 1.0)
    val selectedIndex =
        remember(samples, state.distanceFromStartMeters) {
            val currentDistance =
                (state.distanceFromStartMeters ?: 0.0)
                    .takeIf { it.isFinite() }
                    ?.coerceIn(0.0, trackDistance)
                    ?: 0.0
            val found = samples.binarySearchBy(currentDistance) { it.distance }
            if (found >= 0) found else (-found - 2).coerceIn(0, samples.lastIndex)
        }
    val progress =
        remember(profile, selectedIndex) {
            computeElevationProgress(profile = profile, selectedIndex = selectedIndex)
        }
    val style = guidanceElevationChartStyle(screenSize)

    cappedFontScale(maxFontScale = 1f) {
        Column(
            modifier = Modifier.fillMaxWidth(0.72f),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
        ) {
            sectionLabel(stringResource(R.string.common_elevation), style.labelSize, 0.78f)
            sectionLabel(stringResource(R.string.navigation_elevation_done), style.labelSize, 0.58f)
            elevationDeltaRow(
                ascent = progress?.doneAscent ?: 0.0,
                descent = progress?.doneDescent ?: 0.0,
                isMetric = isMetric,
                labelSize = style.labelSize,
            )
            sectionLabel(stringResource(R.string.navigation_elevation_remaining), style.labelSize, 0.58f)
            elevationDeltaRow(
                ascent = profile.totalAscent - (progress?.doneAscent ?: 0.0),
                descent = profile.totalDescent - (progress?.doneDescent ?: 0.0),
                isMetric = isMetric,
                labelSize = style.labelSize,
            )
            elevationNavigationChart(
                input =
                    GuidanceElevationChartInput(
                        samples = samples,
                        trackDistance = trackDistance,
                        selectedIndex = selectedIndex,
                        currentDistance = state.distanceFromStartMeters,
                    ),
                isMetric = isMetric,
                style = style,
            )
        }
    }
}

@Composable
private fun elevationDeltaRow(
    ascent: Double,
    descent: Double,
    isMetric: Boolean,
    labelSize: TextUnit,
) {
    val resources = LocalResources.current
    ElevationDeltaSummaryRow(
        ascentText = formatElevationCompactText(ascent.coerceAtLeast(0.0), isMetric, resources),
        descentText = formatElevationCompactText(descent.coerceAtLeast(0.0), isMetric, resources),
        iconSize = 12.dp,
        textSize = labelSize,
    )
}

@Composable
private fun sectionLabel(
    text: String,
    textSize: TextUnit,
    alpha: Float,
) {
    Text(
        text = text.uppercase(),
        color = Color.White.copy(alpha = alpha),
        fontSize = textSize,
        lineHeight = textSize,
        fontWeight = FontWeight.SemiBold,
    )
}

@Composable
private fun elevationNavigationChart(
    input: GuidanceElevationChartInput,
    isMetric: Boolean,
    style: GuidanceElevationChartStyle,
) {
    val resources = LocalResources.current
    val markerDistance =
        input.currentDistance
            ?.takeIf { it.isFinite() }
            ?.coerceIn(0.0, input.trackDistance)
    val viewport =
        remember(input.trackDistance) {
            ElevationViewport(startDistance = 0.0, endDistance = input.trackDistance)
        }
    val bounds = remember(input.samples) { elevationVisualBounds(input.samples) }

    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .height(style.chartHeight),
    ) {
        ElevationProfileChart(
            samples = input.samples,
            trackColor = MaterialTheme.colorScheme.primary,
            selectedIndex = input.selectedIndex,
            locationDistanceMeters = markerDistance,
            onSelectIndex = {},
            viewport = viewport,
            plotTopInset = 6.dp,
            plotBottomInset = 12.dp,
            modifier = Modifier.fillMaxSize(),
            interactive = false,
        )
        ElevationLeftScale(
            minElevationMeters = bounds.minElevation,
            maxElevationMeters = bounds.maxElevation,
            isMetric = isMetric,
            textSize = style.labelSize,
            modifier =
                Modifier
                    .align(Alignment.CenterStart)
                    .fillMaxSize()
                    .width(26.dp)
                    .padding(start = 2.dp, top = 6.dp, bottom = 12.dp),
        )
        CurrentElevationLabel(
            value =
                formatElevationCompactText(
                    input.samples[input.selectedIndex].elevation,
                    isMetric,
                    resources,
                ),
            textSize = style.labelSize,
            modifier =
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 2.dp, top = 2.dp),
        )
    }
}

private data class GuidanceElevationChartInput(
    val samples: List<ElevationSample>,
    val trackDistance: Double,
    val selectedIndex: Int,
    val currentDistance: Double?,
)

private data class GuidanceElevationChartStyle(
    val chartHeight: Dp,
    val labelSize: TextUnit,
)

private fun guidanceElevationChartStyle(screenSize: WearScreenSize): GuidanceElevationChartStyle =
    when (screenSize) {
        WearScreenSize.LARGE -> GuidanceElevationChartStyle(104.dp, 10.sp)
        WearScreenSize.MEDIUM -> GuidanceElevationChartStyle(92.dp, 9.sp)
        WearScreenSize.SMALL -> GuidanceElevationChartStyle(80.dp, 9.sp)
    }
