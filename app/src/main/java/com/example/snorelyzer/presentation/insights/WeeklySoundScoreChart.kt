package com.example.snorelyzer.presentation.insights

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.snorelyzer.R
import com.patrykandpatrick.vico.compose.cartesian.CartesianChartHost
import com.patrykandpatrick.vico.compose.cartesian.CartesianDrawingContext
import com.patrykandpatrick.vico.compose.cartesian.Zoom
import com.patrykandpatrick.vico.compose.cartesian.axis.HorizontalAxis
import com.patrykandpatrick.vico.compose.cartesian.axis.VerticalAxis
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianChartModel
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianLayerRangeProvider
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianValueFormatter
import com.patrykandpatrick.vico.compose.cartesian.data.ColumnCartesianLayerModel
import com.patrykandpatrick.vico.compose.cartesian.layer.CartesianLayerPadding
import com.patrykandpatrick.vico.compose.cartesian.layer.ColumnCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberColumnCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.marker.CartesianMarker
import com.patrykandpatrick.vico.compose.cartesian.marker.CartesianMarkerController
import com.patrykandpatrick.vico.compose.cartesian.marker.ColumnCartesianLayerMarkerTarget
import com.patrykandpatrick.vico.compose.cartesian.marker.Interaction
import com.patrykandpatrick.vico.compose.cartesian.rememberCartesianChart
import com.patrykandpatrick.vico.compose.cartesian.rememberVicoScrollState
import com.patrykandpatrick.vico.compose.cartesian.rememberVicoZoomState
import com.patrykandpatrick.vico.compose.common.Fill
import com.patrykandpatrick.vico.compose.common.Insets
import com.patrykandpatrick.vico.compose.common.component.LineComponent
import com.patrykandpatrick.vico.compose.common.component.rememberLineComponent
import com.patrykandpatrick.vico.compose.common.component.rememberTextComponent
import com.patrykandpatrick.vico.compose.common.data.ExtraStore
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import kotlin.math.abs

@Composable
internal fun WeeklySoundScoreChart(
    firstDate: LocalDate,
    nights: List<NightTrendItem>,
    selectedDate: LocalDate,
    onSelectDate: (LocalDate) -> Unit
) {
    val locale = LocalConfiguration.current.locales[0]
    val colors = MaterialTheme.colorScheme
    val dates = remember(firstDate) {
        List(WeeklyTrendNightCount) { firstDate.plusDays(it.toLong()) }
    }
    val model = remember(dates, nights) {
        CartesianChartModel(ColumnCartesianLayerModel.build {
            series(x = nights.map { dates.indexOf(it.date) }, y = nights.map { it.snoreScore })
        })
    }
    val zeroScoreSlots = remember(dates, nights) {
        nights.filter { it.snoreScore == 0 }.map { dates.indexOf(it.date) }
    }

    val columnShape = RoundedCornerShape(topStart = 7.dp, topEnd = 7.dp, bottomStart = 2.dp, bottomEnd = 2.dp)
    val column = rememberLineComponent(Fill(colors.primary.copy(alpha = 0.58f)), 18.dp, columnShape)
    val selectedColumn = rememberLineComponent(Fill(colors.primary), 18.dp, columnShape)
    val selectedSlot = dates.indexOf(selectedDate)
    val columnProvider = remember(column, selectedColumn, selectedSlot) {
        object : ColumnCartesianLayer.ColumnProvider {
            override fun getColumn(
                entry: ColumnCartesianLayerModel.Entry,
                seriesIndex: Int,
                extraStore: ExtraStore
            ) = if (entry.x.toInt() == selectedSlot) selectedColumn else column

            override fun getWidestSeriesColumn(seriesIndex: Int, extraStore: ExtraStore): LineComponent = column
        }
    }

    val axisStyle = MaterialTheme.typography.labelSmall.copy(color = colors.onSurfaceVariant)
    val gridline = rememberLineComponent(Fill(colors.outlineVariant), thickness = 1.dp)
    val dateLabels = remember(dates, locale) {
        dates.map { it.dayOfWeek.getDisplayName(TextStyle.SHORT, locale) }
    }
    val dateAxisFormatter = remember(dateLabels) {
        CartesianValueFormatter { _, value, _ -> dateLabels.getOrNull(value.toInt()).orEmpty() }
    }
    val baselineDot = remember { ZeroScoreMarker() }
    val currentOnSelectDate = rememberUpdatedState(onSelectDate)
    val tapRadius = with(LocalDensity.current) { 14.dp.toPx() }
    val tapController = remember(dates, tapRadius) {
        object : CartesianMarkerController {
            override val acceptsLongPress = false

            override fun shouldAcceptInteraction(interaction: Interaction, targets: List<CartesianMarker.Target>) =
                interaction is Interaction.Tap

            override fun shouldShowMarker(interaction: Interaction, targets: List<CartesianMarker.Target>): Boolean {
                val target = targets.firstOrNull()
                // Vico finds the nearest recorded column, including when a gap is tapped.
                if (target != null && abs(target.canvasX - interaction.point.x) <= tapRadius) {
                    currentOnSelectDate.value(dates[target.x.toInt()])
                }
                return false
            }
        }
    }
    val chart = rememberCartesianChart(
        rememberColumnCartesianLayer(columnProvider = columnProvider, rangeProvider = WeeklyScoreRange),
        startAxis = VerticalAxis.rememberStart(
            line = null,
            label = rememberTextComponent(style = axisStyle, margins = Insets(end = 8.dp)),
            tick = null,
            tickLength = 0.dp,
            guideline = gridline,
            itemPlacer = remember { VerticalAxis.ItemPlacer.step({ 25.0 }) }
        ),
        bottomAxis = HorizontalAxis.rememberBottom(
            line = gridline,
            label = rememberTextComponent(style = axisStyle, margins = Insets(top = 8.dp)),
            valueFormatter = dateAxisFormatter,
            tick = null,
            tickLength = 0.dp,
            guideline = null
        ),
        layerPadding = { CartesianLayerPadding(scalableStart = 8.dp, scalableEnd = 8.dp) },
        getXStep = { 1.0 },
        marker = baselineDot,
        markerController = tapController,
        persistentMarkers = { zeroScoreSlots.forEach { baselineDot at it } }
    )

    val chartDescription = stringResource(R.string.insights_weekly_sound_score_chart)
    val dateFormatter = remember(locale) {
        DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)
    }
    val nightActions = nights.map { night ->
        CustomAccessibilityAction(
            label = stringResource(
                R.string.insights_night_score_description,
                night.date.format(dateFormatter),
                night.snoreScore
            ),
            action = {
                onSelectDate(night.date)
                true
            }
        )
    }
    // Keep the time axis increasing left to right so Vico's tap coordinates match the plotted slots.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        CartesianChartHost(
            chart = chart,
            model = model,
            scrollState = rememberVicoScrollState(scrollEnabled = false),
            zoomState = rememberVicoZoomState(zoomEnabled = false, initialZoom = Zoom.Content),
            modifier = Modifier.height(174.dp).semantics {
                contentDescription = chartDescription
                customActions = nightActions
            }
        )
    }
}

private val WeeklyScoreRange = CartesianLayerRangeProvider.fixed(
    minX = 0.0,
    maxX = WeeklyTrendNightCount - 1.0,
    minY = 0.0,
    maxY = 100.0
)

private class ZeroScoreMarker : CartesianMarker {
    private val paint = Paint()

    override fun drawOverLayers(context: CartesianDrawingContext, targets: List<CartesianMarker.Target>) {
        val target = targets.first() as ColumnCartesianLayerMarkerTarget
        val column = target.columns.single()
        paint.color = column.color
        with(context) {
            canvas.drawCircle(Offset(target.canvasX, column.canvasY), radius = 4.dp.pixels, paint = paint)
        }
    }
}
