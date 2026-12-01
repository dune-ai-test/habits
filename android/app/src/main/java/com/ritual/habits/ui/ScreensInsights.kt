/* =========================================================
   Ritual — Insights
   ========================================================= */
package com.ritual.habits.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ritual.habits.data.Habit
import com.ritual.habits.data.buildOverallHeatmap
import com.ritual.habits.data.currentBest
import com.ritual.habits.data.monthDay
import com.ritual.habits.data.overallForDate
import com.ritual.habits.data.overallRateForDays
import com.ritual.habits.data.perfectDays
import com.ritual.habits.data.pctText
import com.ritual.habits.data.rateFor
import com.ritual.habits.data.totalCheckIns
import com.ritual.habits.data.weekChart

@Composable
fun InsightsScreen(host: Host, topInset: Dp, bottomInset: Dp) {
    val state = host.state
    val today = host.today
    val todayRate = overallForDate(state, today)
    val best = currentBest(state, today)
    val rate30 = overallRateForDays(state, 30, today)
    val rate84 = overallRateForDays(state, 84, today)
    val perfect = perfectDays(state, 30, today)
    val checkIns = totalCheckIns(state.habits)
    val heat = buildOverallHeatmap(state, today)
    val week = weekChart(state, today)
    val weekDone = week.filter { !it.future }.sumOf { it.done }
    val weekPossible = week.filter { !it.future }.sumOf { it.possible }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = topInset, bottom = bottomInset),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (state.habits.isEmpty()) {
            item {
                EmptyCard(
                    title = "No patterns yet",
                    message = "Keep a ritual for a few days and the shape of your weeks will begin to show here.",
                    actionLabel = "Add a ritual",
                    onAction = { host.editHabit(null) }
                )
            }
        } else {
            item {
                StatRow(
                    listOf(
                        StatItem("Today", pctText(todayRate), "${todayRate.done} of ${todayRate.possible} kept"),
                        StatItem("Best streak", "$best", if (best == 1) "day in a row" else "days in a row")
                    )
                )
            }
            item {
                StatRow(
                    listOf(
                        StatItem("30 days", pctText(rate30), "${rate30.done} of ${rate30.possible} kept"),
                        StatItem("Perfect days", "$perfect", "in the last 30 days")
                    )
                )
            }

            item {
                RitualCard(modifier = Modifier.padding(top = 4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Eyebrow("Twelve weeks")
                            Spacer(Modifier.height(5.dp))
                            Text(
                                if (rate84.possible > 0) {
                                    "${rate84.done} of ${rate84.possible} scheduled days kept"
                                } else {
                                    "No scheduled days yet"
                                },
                                fontSize = 16.sp,
                                lineHeight = 22.sp,
                                fontWeight = FontWeight.Medium,
                                color = Ink
                            )
                        }
                        Text(
                            pctText(rate84),
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = Accent
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    Heatmap(
                        cells = heat.cells,
                        contentDescription = "Heatmap of the last twelve weeks, ending today."
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "${monthDay(heat.start)} — ${monthDay(heat.end)}",
                            fontSize = 11.sp,
                            color = Muted
                        )
                        Spacer(Modifier.weight(1f))
                        HeatLegend()
                    }
                }
            }

            item {
                RitualCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Eyebrow("This week")
                        Spacer(Modifier.weight(1f))
                        Text(
                            if (weekPossible > 0) "$weekDone / $weekPossible kept" else "Nothing scheduled",
                            fontSize = 12.sp,
                            color = Muted
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    WeekBars(week)
                }
            }

            item {
                SectionHeader(
                    "By ritual",
                    modifier = Modifier.padding(top = 8.dp),
                    trailing = "$checkIns check-ins in all"
                )
            }
            item {
                RitualCard(padding = 16.dp) {
                    state.habits.forEachIndexed { index, habit ->
                        RitualRateRow(habit, today)
                        if (index != state.habits.lastIndex) {
                            RowDivider(startInset = 0.dp)
                        }
                    }
                }
            }
        }

        item {
            Text(
                "Patterns, not verdicts.",
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp),
                fontSize = 12.sp,
                color = Muted,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }
}

@Composable
private fun HeatLegend() {
    val colors = listOf(Heat0, Heat1, Heat2, Heat3, Heat4)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        Text("Less", fontSize = 10.sp, color = Muted)
        Spacer(Modifier.width(4.dp))
        colors.forEach { color ->
            Box(
                Modifier
                    .size(10.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(color)
            )
        }
        Spacer(Modifier.width(4.dp))
        Text("More", fontSize = 10.sp, color = Muted)
    }
}

@Composable
private fun RitualRateRow(habit: Habit, today: java.time.LocalDate) {
    val rate = habit.rateFor(today, 30)
    Column(Modifier.padding(vertical = 9.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                habit.name,
                modifier = Modifier.weight(1f),
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = if (habit.archived) Muted else Ink,
                maxLines = 1
            )
            if (habit.archived) {
                Text("archived", fontSize = 10.sp, color = Muted)
                Spacer(Modifier.width(8.dp))
            }
            Text(
                rate.pct?.let { "$it%" } ?: "—",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (rate.pct == null) Muted else Ink
            )
        }
        Spacer(Modifier.height(7.dp))
        ProgressBar(rate.pct, height = 4.dp)
    }
}
