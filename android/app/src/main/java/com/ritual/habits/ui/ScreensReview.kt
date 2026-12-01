/* =========================================================
   Ritual — weekly review
   ========================================================= */
package com.ritual.habits.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ritual.habits.data.DAY_SHORT
import com.ritual.habits.data.Habit
import com.ritual.habits.data.RitualState
import com.ritual.habits.data.WeekReview
import com.ritual.habits.data.addDays
import com.ritual.habits.data.dayIndex
import com.ritual.habits.data.isDone
import com.ritual.habits.data.isoWeekNumber
import com.ritual.habits.data.rangeLabel
import com.ritual.habits.data.shortDate
import com.ritual.habits.data.shortRange
import com.ritual.habits.data.startOfWeek
import com.ritual.habits.data.wasScheduled
import kotlinx.coroutines.delay
import java.time.LocalDate
import kotlin.math.abs
import kotlin.math.roundToInt

private val REVIEW_EARLIEST: LocalDate = LocalDate.of(1970, 1, 5)
private val RATING_WORDS = listOf("Rough", "Uneven", "Steady", "Good", "Lit")
private val RATING_NOTES = listOf(
    "Rough. Be gentle with the next one.",
    "Uneven, but not empty.",
    "Steady. The middle is its own achievement.",
    "Good. Something was working.",
    "A week that hummed. Take note of why."
)

@Composable
fun ReviewScreen(host: Host, topInset: Dp, bottomInset: Dp) {
    val state = host.state
    val today = host.today
    val currentWeek = startOfWeek(today)
    var week by remember { mutableStateOf(currentWeek) }

    LaunchedEffect(today) {
        if (week.isAfter(currentWeek)) week = currentWeek
    }

    val days = (0..6).map { offset -> dayInfo(state, addDays(week, offset.toLong()), today) }
    val previousDays = (0..6).map { offset ->
        dayInfo(state, addDays(addDays(week, -7), offset.toLong()), today)
    }
    val totals = weekTotals(state, days)
    val previous = weekTotals(state, previousDays)
    val review = state.reviews[week] ?: WeekReview()

    val weekKind = when (week) {
        currentWeek -> "This week"
        addDays(currentWeek, -7) -> "Last week"
        else -> "Week in review"
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = topInset, bottom = bottomInset),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            RitualCard(padding = 16.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    NavCircle(
                        icon = Icons.Rounded.ChevronLeft,
                        contentDescription = "Previous week",
                        enabled = week.isAfter(REVIEW_EARLIEST),
                        onClick = {
                            val next = addDays(week, -7)
                            week = if (next.isBefore(REVIEW_EARLIEST)) REVIEW_EARLIEST else next
                        }
                    )
                    Column(
                        Modifier.weight(1f).padding(horizontal = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Eyebrow("Week ${isoWeekNumber(week)} · $weekKind")
                        Spacer(Modifier.height(4.dp))
                        Text(
                            rangeLabel(week),
                            fontSize = 16.sp,
                            lineHeight = 21.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Ink,
                            textAlign = TextAlign.Center
                        )
                    }
                    NavCircle(
                        icon = Icons.Rounded.ChevronRight,
                        contentDescription = "Next week",
                        enabled = week.isBefore(currentWeek),
                        onClick = {
                            val next = addDays(week, 7)
                            week = if (next.isAfter(currentWeek)) currentWeek else next
                        }
                    )
                }
                if (week != currentWeek) {
                    Spacer(Modifier.height(12.dp))
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        SmallButton("Back to this week", { week = currentWeek }, tone = ChipTone.Accent)
                    }
                }
            }
        }

        item {
            RitualCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Eyebrow("The days")
                    Spacer(Modifier.weight(1f))
                    Text(
                        when {
                            totals.possible == 0 -> "Nothing scheduled"
                            week == currentWeek -> "${totals.done} / ${totals.possible} kept so far"
                            else -> "${totals.done} / ${totals.possible} kept"
                        },
                        fontSize = 12.sp,
                        color = Muted
                    )
                }
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    days.forEach { day ->
                        val active = !day.future
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (day.isToday) AccentSoft.copy(alpha = 0.5f) else Color.Transparent)
                                .clickable(enabled = active) { host.openJournal(day.date) }
                                .padding(vertical = 5.dp, horizontal = 2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                DAY_SHORT[dayIndex(day.date)],
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (day.isToday) Accent else Muted
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                "${day.date.dayOfMonth}",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (day.isToday) Accent else Ink.copy(alpha = if (day.future) 0.35f else 0.85f)
                            )
                            Spacer(Modifier.height(6.dp))
                            Box(
                                Modifier
                                    .width(5.dp)
                                    .height(36.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(FillStrong.copy(alpha = 0.3f)),
                                contentAlignment = Alignment.BottomCenter
                            ) {
                                if (!day.future && day.possible > 0) {
                                    Box(
                                        Modifier
                                            .fillMaxWidth()
                                            .height((36 * ((day.pct ?: 0) / 100f)).coerceAtLeast(4f).dp)
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(if (day.isToday) Accent else Heat3.copy(alpha = 0.85f))
                                    )
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                if (day.future) "—" else day.pct?.let { "$it" } ?: "—",
                                fontSize = 9.sp,
                                color = if (day.isToday) Accent else Muted
                            )
                        }
                    }
                }
            }
        }

        item {
            StatRow(
                listOf(
                    StatItem(
                        "Kept",
                        totals.pct?.let { "$it%" } ?: "—",
                        if (totals.possible > 0) "${totals.done} of ${totals.possible} days" else "no scheduled days"
                    ),
                    StatItem("Perfect days", if (totals.possible > 0) "${totals.perfect}" else "—", "all rituals kept")
                )
            )
        }
        item {
            StatRow(
                listOf(
                    StatItem("Check-ins", "${totals.checkins}", "this week"),
                    StatItem("vs last week", deltaText(totals.pct, previous.pct), deltaNote(previous.pct))
                )
            )
        }

        item {
            SectionHeader("A word for the week", modifier = Modifier.padding(top = 8.dp))
        }
        item {
            ReflectionCard(
                week = week,
                state = state,
                initial = review,
                host = host
            )
        }

        item {
            SectionHeader("By ritual", modifier = Modifier.padding(top = 8.dp))
        }
        item {
            val habits = state.habits.filter { habit ->
                days.any { day -> habit.wasScheduled(day.date) || habit.isDone(day.date) }
            }
            RitualCard(padding = 16.dp) {
                if (habits.isEmpty()) {
                    Text(
                        "No rituals were scheduled this week.",
                        fontSize = 14.sp,
                        color = Muted
                    )
                } else {
                    habits.forEachIndexed { index, habit ->
                        ReviewRitualRow(habit, days)
                        if (index != habits.lastIndex) RowDivider(startInset = 0.dp)
                    }
                }
            }
        }

        item {
            SectionHeader(
                "Past weeks",
                modifier = Modifier.padding(top = 8.dp),
                trailing = if (state.reviews.isEmpty()) "None yet" else "${state.reviews.size} written"
            )
        }
        item {
            val past = state.reviews.keys
                .filter { it != week }
                .sortedDescending()
                .take(8)
            if (past.isEmpty()) {
                RitualCard(padding = 16.dp) {
                    Text(
                        "Past weeks will collect here once you write them.",
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        color = Muted
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    past.forEach { iso ->
                        PastReviewCard(
                            week = iso,
                            review = state.reviews.getValue(iso)
                        ) { week = iso }
                    }
                }
            }
        }

        item {
            Text(
                "Look back kindly. Then look forward.",
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp),
                fontSize = 12.sp,
                color = Muted,
                textAlign = TextAlign.Center
            )
        }
    }
}

/* ---------------- Week data ---------------- */

private data class DayInfo(
    val date: LocalDate,
    val future: Boolean,
    val isToday: Boolean,
    val done: Int,
    val possible: Int,
    val pct: Int?
)

private data class WeekTotals(
    val done: Int,
    val possible: Int,
    val perfect: Int,
    val checkins: Int,
    val pct: Int?
)

private fun dayInfo(state: RitualState, date: LocalDate, today: LocalDate): DayInfo {
    val future = date.isAfter(today)
    var done = 0
    var possible = 0
    if (!future) {
        state.habits.forEach { habit ->
            if (habit.wasScheduled(date)) {
                possible++
                if (habit.isDone(date)) done++
            }
        }
    }
    return DayInfo(
        date = date,
        future = future,
        isToday = date == today,
        done = done,
        possible = possible,
        pct = if (possible > 0) (done * 100f / possible).roundToInt() else null
    )
}

private fun weekTotals(state: RitualState, days: List<DayInfo>): WeekTotals {
    var done = 0
    var possible = 0
    var perfect = 0
    var checkins = 0
    days.forEach { day ->
        if (day.future) return@forEach
        done += day.done
        possible += day.possible
        if (day.possible > 0 && day.done == day.possible) perfect++
        checkins += state.habits.count { it.isDone(day.date) }
    }
    return WeekTotals(
        done = done,
        possible = possible,
        perfect = perfect,
        checkins = checkins,
        pct = if (possible > 0) (done * 100f / possible).roundToInt() else null
    )
}

private fun deltaText(current: Int?, previous: Int?): String {
    if (current == null || previous == null) return "—"
    val delta = current - previous
    return when {
        delta == 0 -> "Flat"
        delta > 0 -> "+$delta pts"
        else -> "−${abs(delta)} pts"
    }
}

private fun deltaNote(previous: Int?): String =
    if (previous == null) "no earlier week" else "last week $previous%"

/* ---------------- Reflection ---------------- */

@Composable
private fun ReflectionCard(
    week: LocalDate,
    state: RitualState,
    initial: WeekReview,
    host: Host
) {
    var rating by remember(week) { mutableStateOf(initial.rating) }
    var wins by remember(week) { mutableStateOf(initial.wins) }
    var obstacle by remember(week) { mutableStateOf(initial.obstacle) }
    var change by remember(week) { mutableStateOf(initial.change) }
    var saved by remember { mutableStateOf(false) }

    fun persist(flash: Boolean) {
        val nextWins = wins.trim().take(1200)
        val nextObstacle = obstacle.trim().take(1200)
        val nextChange = change.trim().take(240)
        val next = if (rating == 0 && nextWins.isEmpty() && nextObstacle.isEmpty() && nextChange.isEmpty()) {
            null
        } else {
            WeekReview(rating, nextWins, nextObstacle, nextChange)
        }
        val current = host.state.reviews[week]
        if (current == next) return
        if (next == null) host.state.reviews.remove(week) else host.state.reviews[week] = next
        host.commit()
        if (flash) saved = true
    }

    LaunchedEffect(rating, wins, obstacle, change, week) {
        val target = WeekReview(
            rating,
            wins.trim().take(1200),
            obstacle.trim().take(1200),
            change.trim().take(240)
        )
        val current = host.state.reviews[week]
        if (current == null && target == WeekReview()) {
            return@LaunchedEffect
        }
        if (current == target) {
            return@LaunchedEffect
        }
        delay(620)
        persist(true)
    }
    LaunchedEffect(saved) {
        if (saved) {
            delay(1700)
            saved = false
        }
    }
    val latestRating = rememberUpdatedState(rating)
    val latestWins = rememberUpdatedState(wins)
    val latestObstacle = rememberUpdatedState(obstacle)
    val latestChange = rememberUpdatedState(change)
    DisposableEffect(week) {
        onDispose {
            val nextWins = latestWins.value.trim().take(1200)
            val nextObstacle = latestObstacle.value.trim().take(1200)
            val nextChange = latestChange.value.trim().take(240)
            val next = if (latestRating.value == 0 && nextWins.isEmpty() && nextObstacle.isEmpty() && nextChange.isEmpty()) {
                null
            } else {
                WeekReview(latestRating.value, nextWins, nextObstacle, nextChange)
            }
            val current = host.state.reviews[week]
            if (current != next) {
                if (next == null) host.state.reviews.remove(week) else host.state.reviews[week] = next
                host.commit()
            }
        }
    }

    RitualCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Eyebrow("A word for the week")
            Spacer(Modifier.weight(1f))
            if (saved) Text("Saved", fontSize = 11.sp, color = Accent)
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            RATING_WORDS.forEachIndexed { index, word ->
                val value = index + 1
                RatingChip(
                    label = word,
                    selected = rating == value,
                    onClick = {
                        rating = if (rating == value) 0 else value
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Spacer(Modifier.height(9.dp))
        Text(
            if (rating == 0) "No word chosen yet." else RATING_NOTES[rating - 1],
            fontSize = 12.sp,
            lineHeight = 17.sp,
            color = Muted
        )

        Spacer(Modifier.height(18.dp))
        FieldLabel("What worked?")
        Spacer(Modifier.height(7.dp))
        RitualTextField(
            value = wins,
            onValueChange = { wins = it },
            placeholder = "The small things that held…",
            minHeight = 76.dp,
            maxLength = 1200,
            singleLine = false,
            style = androidx.compose.ui.text.TextStyle(fontSize = 15.sp, lineHeight = 22.sp),
            imeAction = ImeAction.Default
        )

        Spacer(Modifier.height(16.dp))
        FieldLabel("What got in the way?")
        Spacer(Modifier.height(7.dp))
        RitualTextField(
            value = obstacle,
            onValueChange = { obstacle = it },
            placeholder = "Name it without turning it into a verdict…",
            minHeight = 76.dp,
            maxLength = 1200,
            singleLine = false,
            style = androidx.compose.ui.text.TextStyle(fontSize = 15.sp, lineHeight = 22.sp),
            imeAction = ImeAction.Default
        )

        Spacer(Modifier.height(16.dp))
        FieldLabel("One change for next week")
        Spacer(Modifier.height(7.dp))
        RitualTextField(
            value = change,
            onValueChange = { change = it },
            placeholder = "A single, kind adjustment…",
            minHeight = 58.dp,
            maxLength = 240,
            singleLine = false,
            style = androidx.compose.ui.text.TextStyle(fontSize = 15.sp, lineHeight = 22.sp),
            imeAction = ImeAction.Default
        )
    }
}

/* ---------------- By ritual ---------------- */

@Composable
private fun ReviewRitualRow(habit: Habit, days: List<DayInfo>) {
    var possible = 0
    var done = 0
    var extra = 0

    days.forEach { day ->
        if (day.future) return@forEach
        if (habit.wasScheduled(day.date)) {
            possible++
            if (habit.isDone(day.date)) done++
        } else if (habit.isDone(day.date)) {
            extra++
        }
    }

    Column(Modifier.padding(vertical = 10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                habit.name,
                modifier = Modifier.weight(1f),
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = if (habit.archived) Muted else Ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                when {
                    possible > 0 -> "$done / $possible"
                    extra > 0 -> "$extra extra"
                    else -> "—"
                },
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = Muted
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            days.forEach { day ->
                val scheduled = habit.wasScheduled(day.date)
                val kept = habit.isDone(day.date)
                val color = when {
                    day.future -> Heat0.copy(alpha = 0.4f)
                    scheduled && kept -> Accent
                    scheduled -> Heat2.copy(alpha = 0.72f)
                    kept -> Heat3.copy(alpha = 0.75f)
                    else -> Heat0
                }
                Box(
                    Modifier
                        .weight(1f)
                        .height(14.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(color)
                )
            }
        }
    }
}

/* ---------------- Past weeks ---------------- */

@Composable
private fun PastReviewCard(week: LocalDate, review: WeekReview, onClick: () -> Unit) {
    val ratingWord = if (review.rating in 1..5) RATING_WORDS[review.rating - 1] else "No word"
    var excerpt = review.change.ifBlank { review.wins.ifBlank { review.obstacle } }
    if (excerpt.isBlank()) {
        excerpt = if (review.rating > 0) "A ${ratingWord.lowercase()} week, written down." else "A few lines, kept."
    }
    if (excerpt.length > 120) excerpt = excerpt.take(119).replace(Regex("\\s+\\S*$"), "") + "…"

    RitualCard(padding = 15.dp) {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
        ) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(shortRange(week), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Ink)
                    Spacer(Modifier.width(8.dp))
                    Text(ratingWord, fontSize = 11.sp, color = Accent)
                }
                Spacer(Modifier.height(5.dp))
                Text(
                    excerpt,
                    fontSize = 13.5.sp,
                    lineHeight = 19.sp,
                    color = Muted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
