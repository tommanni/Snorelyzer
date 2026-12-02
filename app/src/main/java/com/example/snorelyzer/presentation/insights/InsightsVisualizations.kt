package com.example.snorelyzer.presentation.insights

import android.text.format.DateUtils
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.snorelyzer.R
import com.example.snorelyzer.ml.recording.RecordedEventGroup
import com.example.snorelyzer.ml.recording.displayLabel
import com.example.snorelyzer.ui.theme.SnorelyzerTheme
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SessionAnalyticsHeroCard(
    analytics: NightAnalytics,
    timeFormats: InsightsTimeFormats,
    modifier: Modifier = Modifier,
    dateNavigation: @Composable () -> Unit
) {
    ElevatedCard(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        )
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            dateNavigation()

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                CircularScoreMeter(
                    score = analytics.snoreScore,
                    severity = analytics.severity,
                    modifier = Modifier.size(76.dp)
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = stringResource(R.string.insights_sound_score),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    SoundSeverityBadge(severity = analytics.severity)
                    Text(
                        text = stringResource(
                            R.string.insights_disturbance_rate,
                            analytics.disturbanceRatePerHour
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MetricTile(
                    label = "Snoring Time",
                    value = formatDuration(analytics.totalSnoreDurationMillis),
                    subtext = "${String.format(Locale.US, "%.1f", analytics.snorePercentage)}% of sleep",
                    icon = Icons.Outlined.Speed,
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = "Sleep Duration",
                    value = formatDuration(analytics.totalSleepDurationMillis),
                    icon = Icons.Outlined.Schedule,
                    modifier = Modifier.weight(1f)
                )
            }

            // Night Acoustic Timeline (Hourly Histogram)
            if (analytics.hourlyDistribution.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Acoustic Timeline",
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        analytics.busiestHourStartMillis?.let { hourStartMillis ->
                            Text(
                                text = stringResource(
                                    R.string.insights_busiest_hour,
                                    timeFormats.formatMinutes(hourStartMillis)
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    AcousticHourlyTimeline(
                        hourlyItems = analytics.hourlyDistribution,
                        timeFormats = timeFormats,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Sound Composition Segmented Bar & Legend
            if (analytics.soundBreakdowns.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Sound Composition",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    SoundCompositionMeter(
                        breakdowns = analytics.soundBreakdowns,
                        modifier = Modifier.fillMaxWidth()
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        analytics.soundBreakdowns.forEach { breakdown ->
                            SoundBreakdownPill(breakdown = breakdown)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CircularScoreMeter(
    score: Int,
    severity: SnoreSeverity,
    modifier: Modifier = Modifier
) {
    val progress = (score / 100f).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing),
        label = "score_progress"
    )

    val (meterColor, _) = severityColors(severity)
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidth = 7.dp.toPx()
            // Track
            drawArc(
                color = trackColor,
                startAngle = 135f,
                sweepAngle = 270f,
                useCenter = false,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
            // Progress
            drawArc(
                color = meterColor,
                startAngle = 135f,
                sweepAngle = 270f * animatedProgress,
                useCenter = false,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = score.toString(),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "/100",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SoundSeverityBadge(
    severity: SnoreSeverity,
    modifier: Modifier = Modifier
) {
    val (containerColor, contentColor) = severityColors(severity)

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = containerColor
    ) {
        Text(
            text = stringResource(severity.titleRes),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = contentColor,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
    subtext: String? = null
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Medium
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (subtext != null) {
                Text(
                    text = subtext,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.outline,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun AcousticHourlyTimeline(
    hourlyItems: List<HourlyDistributionItem>,
    timeFormats: InsightsTimeFormats,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(12.dp)
            .horizontalScroll(scrollState),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        hourlyItems.forEach { item ->
            HourlyTimelineBar(item = item, hourLabel = timeFormats.formatMinutes(item.hourStartMillis))
        }
    }
}

@Composable
private fun HourlyTimelineBar(
    item: HourlyDistributionItem,
    hourLabel: String,
    modifier: Modifier = Modifier
) {
    val animatedFraction by animateFloatAsState(
        targetValue = item.intensityFraction,
        animationSpec = tween(durationMillis = 600, easing = FastOutSlowInEasing),
        label = "bar_height"
    )

    val (barColor, _) = item.dominantGroup?.let { groupColor(it) }
        ?: Pair(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.onPrimary)

    val hasHits = item.totalEventsCount > 0

    Column(
        modifier = modifier.widthIn(min = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (hasHits) {
            Text(
                text = item.totalEventsCount.toString(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.SemiBold
            )
        } else {
            Spacer(modifier = Modifier.height(14.dp))
        }

        // Bar container
        Box(
            modifier = Modifier
                .width(16.dp)
                .height(64.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
            contentAlignment = Alignment.BottomCenter
        ) {
            if (hasHits) {
                val barHeightDp = (58 * animatedFraction).coerceAtLeast(6f).dp
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(barHeightDp)
                        .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 4.dp, bottomEnd = 4.dp))
                        .background(barColor)
                )
            }
        }

        Text(
            text = hourLabel,
            style = MaterialTheme.typography.labelSmall,
            color = if (hasHits) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline,
            fontWeight = if (hasHits) FontWeight.Bold else FontWeight.Normal,
            maxLines = 1
        )
    }
}

@Composable
fun SoundCompositionMeter(
    breakdowns: List<SoundGroupBreakdown>,
    modifier: Modifier = Modifier
) {
    if (breakdowns.isEmpty()) return

    Row(
        modifier = modifier
            .height(14.dp)
            .clip(RoundedCornerShape(7.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
    ) {
        breakdowns.forEach { breakdown ->
            val weight = breakdown.percentageOfEvents.coerceAtLeast(1f)
            val (containerColor, _) = groupColor(breakdown.group)
            Box(
                modifier = Modifier
                    .weight(weight)
                    .fillMaxHeight()
                    .background(containerColor)
            )
        }
    }
}

@Composable
private fun SoundBreakdownPill(
    breakdown: SoundGroupBreakdown,
    modifier: Modifier = Modifier
) {
    val (containerColor, contentColor) = groupColor(breakdown.group)
    val pct = String.format(Locale.US, "%.0f", breakdown.percentageOfEvents)

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = containerColor
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "${groupEmoji(breakdown.group)} ${breakdown.group.displayLabel()}",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = contentColor
            )
            Text(
                text = "$pct%",
                style = MaterialTheme.typography.labelSmall,
                color = contentColor.copy(alpha = 0.85f)
            )
        }
    }
}

@Composable
internal fun MultiNightTrendCard(
    analytics: MultiNightAnalytics,
    selectedDate: LocalDate?,
    onSelectDate: (LocalDate) -> Unit,
    modifier: Modifier = Modifier
) {
    val latestDate = analytics.nightTrends.lastOrNull()?.date ?: return
    val firstDate = latestDate.minusDays(WeeklyTrendNightCount - 1L)
    val selectedNight = analytics.nightTrends.firstOrNull { it.date == selectedDate }
        ?: analytics.nightTrends.last()
    val locale = LocalConfiguration.current.locales[0]
    val context = LocalContext.current
    val dateFormatter = remember(locale) {
        DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)
    }
    val weekLabel = remember(context, locale, firstDate, latestDate) {
        val zoneId = ZoneId.systemDefault()
        DateUtils.formatDateRange(
            context,
            firstDate.atTime(12, 0).atZone(zoneId).toInstant().toEpochMilli(),
            latestDate.atTime(12, 0).atZone(zoneId).toInstant().toEpochMilli(),
            DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_ABBREV_MONTH
        )
    }

    ElevatedCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.insights_weekly_trends),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = weekLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                SoundSeverityBadge(severity = analytics.overallSeverity)
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) {
                            liveRegion = LiveRegionMode.Polite
                        },
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.insights_sound_score),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = selectedNight.date.format(dateFormatter),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Text(
                            text = stringResource(R.string.insights_score_out_of_100, selectedNight.snoreScore),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    WeeklySoundScoreChart(
                        firstDate = firstDate,
                        nights = analytics.nightTrends,
                        selectedDate = selectedNight.date,
                        onSelectDate = onSelectDate
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OverviewMetricItem(
                    label = stringResource(R.string.insights_average_sound_score),
                    value = stringResource(R.string.insights_score_out_of_100, analytics.avgSnoreScore),
                    modifier = Modifier.weight(1f)
                )
                OverviewMetricItem(
                    label = stringResource(R.string.insights_average_snore_time),
                    value = formatDuration(analytics.avgSnoreDurationMillis),
                    modifier = Modifier.weight(1f)
                )
                OverviewMetricItem(
                    label = stringResource(R.string.insights_average_sleep_time),
                    value = formatDuration(analytics.avgSleepDurationMillis),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun OverviewMetricItem(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Preview(name = "Weekly Trends - Light")
@Preview(name = "Weekly Trends - Dark", uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun WeeklyTrendsPreview() {
    SnorelyzerTheme(darkTheme = androidx.compose.foundation.isSystemInDarkTheme()) {
        Surface(modifier = Modifier.padding(16.dp)) {
            MultiNightTrendCard(
                analytics = previewWeeklyTrendAnalytics,
                selectedDate = previewWeeklyTrendAnalytics.nightTrends.last().date,
                onSelectDate = {}
            )
        }
    }
}

internal val previewWeeklyTrendAnalytics: MultiNightAnalytics by lazy {
    val firstDate = LocalDate.of(2026, 10, 31)
    MultiNightAnalytics(
        totalNights = 5,
        avgSleepDurationMillis = 25_200_000L,
        avgSnoreDurationMillis = 2_280_000L,
        avgSnoreScore = 33,
        overallSeverity = SnoreSeverity.Mild,
        soundTotals = emptyMap(),
        nightTrends = listOf(
            NightTrendItem(firstDate, 42, 3_900_000L, 24_000_000L, 30, SnoreSeverity.Moderate),
            NightTrendItem(firstDate.plusDays(1), 0, 0L, 23_400_000L, 0, SnoreSeverity.Quiet),
            NightTrendItem(firstDate.plusDays(3), 61, 4_200_000L, 25_800_000L, 47, SnoreSeverity.Severe),
            NightTrendItem(firstDate.plusDays(4), 25, 1_500_000L, 24_600_000L, 24, SnoreSeverity.Mild),
            NightTrendItem(firstDate.plusDays(6), 37, 1_800_000L, 28_200_000L, 35, SnoreSeverity.Moderate)
        )
    )
}

@Composable
fun severityColors(severity: SnoreSeverity): Pair<Color, Color> {
    return when (severity) {
        SnoreSeverity.Quiet -> Pair(
            MaterialTheme.colorScheme.tertiaryContainer,
            MaterialTheme.colorScheme.onTertiaryContainer
        )
        SnoreSeverity.Mild -> Pair(
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer
        )
        SnoreSeverity.Moderate -> Pair(
            MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.onSecondaryContainer
        )
        SnoreSeverity.Severe -> Pair(
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.onErrorContainer
        )
    }
}

@Composable
fun groupColor(group: RecordedEventGroup): Pair<Color, Color> {
    return when (group) {
        RecordedEventGroup.Snoring -> Pair(
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer
        )
        RecordedEventGroup.Gasp -> Pair(
            MaterialTheme.colorScheme.tertiaryContainer,
            MaterialTheme.colorScheme.onTertiaryContainer
        )
        RecordedEventGroup.Cough -> Pair(
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.onErrorContainer
        )
        RecordedEventGroup.SleepTalking -> Pair(
            MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.onSecondaryContainer
        )
    }
}

fun groupEmoji(group: RecordedEventGroup): String {
    return when (group) {
        RecordedEventGroup.Snoring -> "💤"
        RecordedEventGroup.Gasp -> "😮"
        RecordedEventGroup.Cough -> "😷"
        RecordedEventGroup.SleepTalking -> "🗣️"
    }
}

fun formatDuration(millis: Long): String {
    val totalSeconds = (millis / 1000).coerceAtLeast(0)
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return when {
        hours > 0 -> "${hours}h ${minutes}m"
        minutes > 0 -> "${minutes}m ${seconds}s"
        else -> "${seconds}s"
    }
}

@Preview(name = "Session Analytics Hero Card - Dark")
@Composable
private fun SessionAnalyticsHeroCardDarkPreview() {
    SnorelyzerTheme(darkTheme = true) {
        Surface {
            SessionAnalyticsHeroCard(
                analytics = samplePreviewAnalytics,
                timeFormats = rememberInsightsTimeFormats(),
                modifier = Modifier.padding(16.dp)
            ) {
                NightDateNavigation(previewNightDate, setOf(previewNightDate), {}, {})
            }
        }
    }
}

@Preview(name = "Session Analytics Hero Card - Light")
@Composable
private fun SessionAnalyticsHeroCardLightPreview() {
    SnorelyzerTheme(darkTheme = false) {
        Surface {
            SessionAnalyticsHeroCard(
                analytics = samplePreviewAnalytics,
                timeFormats = rememberInsightsTimeFormats(),
                modifier = Modifier.padding(16.dp)
            ) {
                NightDateNavigation(previewNightDate, setOf(previewNightDate), {}, {})
            }
        }
    }
}

private val previewNightDate = LocalDate.of(2026, 11, 6)

private val samplePreviewAnalytics: NightAnalytics by lazy {
    val firstHour = previewNightDate.atTime(23, 0).atZone(ZoneId.systemDefault())
    fun hourStart(offset: Long): Long = firstHour.plusHours(offset).toInstant().toEpochMilli()

    NightAnalytics(
        totalSleepDurationMillis = 7 * 3600 * 1000L + 25 * 60 * 1000L,
        totalSnoreDurationMillis = 28 * 60 * 1000L,
        snorePercentage = 6.3f,
        snoreScore = 24,
        severity = SnoreSeverity.Mild,
        totalEpisodes = 8,
        disturbanceRatePerHour = 1.1f,
        busiestHourStartMillis = hourStart(4),
        soundBreakdowns = listOf(
            SoundGroupBreakdown(RecordedEventGroup.Snoring, 6, 75f),
            SoundGroupBreakdown(RecordedEventGroup.Gasp, 1, 12.5f),
            SoundGroupBreakdown(RecordedEventGroup.SleepTalking, 1, 12.5f)
        ),
        hourlyDistribution = listOf(
            HourlyDistributionItem(hourStart(0), 0, null, 0f),
            HourlyDistributionItem(hourStart(1), 1, RecordedEventGroup.Snoring, 0.25f),
            HourlyDistributionItem(hourStart(2), 0, null, 0f),
            HourlyDistributionItem(hourStart(3), 2, RecordedEventGroup.Snoring, 0.5f),
            HourlyDistributionItem(hourStart(4), 4, RecordedEventGroup.Snoring, 1f),
            HourlyDistributionItem(hourStart(5), 1, RecordedEventGroup.Gasp, 0.25f),
            HourlyDistributionItem(hourStart(6), 0, null, 0f),
            HourlyDistributionItem(hourStart(7), 0, null, 0f)
        )
    )
}
