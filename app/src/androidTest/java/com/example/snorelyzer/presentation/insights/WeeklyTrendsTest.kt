package com.example.snorelyzer.presentation.insights

import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import com.example.snorelyzer.R
import com.example.snorelyzer.ui.theme.SnorelyzerTheme
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class WeeklyTrendsTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun tappingChartInLightTheme() = exerciseChart(darkTheme = false)

    @Test
    fun tappingChartInDarkTheme() = exerciseChart(darkTheme = true)

    @Suppress("DEPRECATION") // These flags support the app's API 26 minimum.
    private fun exerciseChart(darkTheme: Boolean) {
        val activity = composeRule.activity
        composeRule.runOnUiThread {
            activity.window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }
        var unselectedColor = Color.Unspecified

        composeRule.setContent {
            SnorelyzerTheme(darkTheme = darkTheme) {
                val colors = MaterialTheme.colorScheme
                SideEffect {
                    unselectedColor = colors.primary.copy(alpha = 0.58f).compositeOver(colors.surfaceContainerLow)
                }
                val analytics = previewWeeklyTrendAnalytics
                var selection by remember { mutableStateOf(analytics.nightTrends.last().date) }
                MultiNightTrendCard(analytics, selection, onSelectDate = { selection = it })
            }
        }

        val chart = composeRule.onNodeWithContentDescription(activity.getString(R.string.insights_weekly_sound_score_chart))
        val chartPixels = chart.captureToImage().toPixelMap()
        val zeroDot = chartPixels.findMark(unselectedColor, leftFraction = 0.20f, rightFraction = 0.36f)
        val positiveBar = chartPixels.findMark(unselectedColor, leftFraction = 0.44f, rightFraction = 0.60f)
        val actions = chart.fetchSemanticsNode().config[SemanticsActions.CustomActions]
        assertEquals(5, actions.size)
        fun assertSelectedScore(score: Int) {
            composeRule.onNodeWithText(activity.getString(R.string.insights_score_out_of_100, score)).assertIsDisplayed()
        }
        assertSelectedScore(37)

        chart.performTouchInput { click(zeroDot) }
        assertSelectedScore(0)

        val gap = Offset((zeroDot.x + positiveBar.x) / 2f, zeroDot.y)
        chart.performTouchInput { click(gap) }
        assertSelectedScore(0)

        chart.performTouchInput { click(positiveBar) }
        assertSelectedScore(61)

        composeRule.runOnIdle { actions.first().action() }
        assertSelectedScore(42)
    }

    private fun PixelMap.findMark(color: Color, leftFraction: Float, rightFraction: Float): Offset {
        val pixels = buildList {
            for (x in (width * leftFraction).toInt() until (width * rightFraction).toInt()) {
                for (y in 0 until height) {
                    val actual = this@findMark[x, y]
                    if (abs(actual.red - color.red) < 0.01f &&
                        abs(actual.green - color.green) < 0.01f &&
                        abs(actual.blue - color.blue) < 0.01f
                    ) {
                        add(Offset(x.toFloat(), y.toFloat()))
                    }
                }
            }
        }
        check(pixels.isNotEmpty()) { "Chart mark missing between $leftFraction and $rightFraction" }
        return Offset(pixels.map { it.x }.average().toFloat(), pixels.map { it.y }.average().toFloat())
    }
}
