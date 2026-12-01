/* =========================================================
   Ritual — one habit, seen closely
   ========================================================= */
package com.ritual.habits.ui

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material3.Icon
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ritual.habits.data.DAY_SHORT
import com.ritual.habits.data.HeatKind
import com.ritual.habits.data.Habit
import com.ritual.habits.data.bestStreak
import com.ritual.habits.data.buildHabitHeatmap
import com.ritual.habits.data.currentStreak
import com.ritual.habits.data.daysLabel
import com.ritual.habits.data.isDone
import com.ritual.habits.data.monthDay
import com.ritual.habits.data.rateFor
import com.ritual.habits.data.shortDate
import com.ritual.habits.data.weekdayPattern
import com.ritual.habits.data.wasScheduled
import kotlinx.coroutines.delay
import java.time.LocalDate

@Composable
fun HabitDetailScreen(host: Host, habitId: String, topInset: Dp, bottomInset: Dp) {
    val state = host.state
    val today = host.today
    val habit = state.habits.firstOrNull { it.id == habitId }

    if (habit == null) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = topInset, bottom = bottomInset)
        ) {
            item {
                EmptyCard(
                    title = "This ritual is gone",
                    message = "It may have been deleted. The rest of your shelf is still here.",
                    actionLabel = "Back to habits",
                    onAction = { host.back() }
                )
            }
        }
        return
    }

    val rate30 = habit.rateFor(today, 30)
    val heat = buildHabitHeatmap(habit, today)
    val rhythm = weekdayPattern(habit, today)
    val scheduledToday = !habit.archived && habit.wasScheduled(today)
    val doneToday = habit.isDone(today)
    val keptInHeat = heat.cells.count { it.kind == HeatKind.DONE }
    val scheduledInHeat = heat.cells.count { it.kind == HeatKind.DONE || it.kind == HeatKind.MISSED }
    val recentNotes = habit.notes.entries
        .filter { it.value.isNotBlank() }
        .sortedByDescending { it.key }
        .take(5)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = topInset, bottom = bottomInset),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            StatRow(
                listOf(
                    StatItem("Streak", "${habit.currentStreak(today)}", "days now"),
                    StatItem("Best", "${habit.bestStreak(today)}", "days in a row")
                )
            )
        }
        item {
            StatRow(
                listOf(
                    StatItem(
                        "30 days",
                        rate30.pct?.let { "$it%" } ?: "—",
                        if (rate30.possible > 0) "${rate30.done} of ${rate30.possible} kept" else "no scheduled days"
                    ),
                    StatItem("Check-ins", "${habit.log.size}", "since ${shortDate(habit.createdAt)}")
                )
            )
        }

        item {
            RitualCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Eyebrow("Twelve weeks")
                    Spacer(Modifier.weight(1f))
                    Text(
                        if (scheduledInHeat > 0) "$keptInHeat / $scheduledInHeat kept" else "No scheduled days",
                        fontSize = 12.sp,
                        color = Muted
                    )
                }
                Spacer(Modifier.height(14.dp))
                Heatmap(
                    cells = heat.cells,
                    contentDescription = "Heatmap of this ritual for the last twelve weeks, ending today."
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    "${monthDay(heat.start)} — ${monthDay(heat.end)}",
                    fontSize = 11.sp,
                    color = Muted
                )

                Spacer(Modifier.height(16.dp))
                RowDivider(startInset = 0.dp)
                Spacer(Modifier.height(14.dp))
                Eyebrow("Weekday rhythm")
                Spacer(Modifier.height(10.dp))
                rhythm.forEach { item ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(vertical = 4.dp)
                    ) {
                        Text(
                            DAY_SHORT[item.day],
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = Muted,
                            modifier = Modifier.width(34.dp)
                        )
                        ProgressBar(item.pct, Modifier.weight(1f), height = 5.dp)
                        Text(
                            item.pct?.let { "$it%" } ?: "—",
                            fontSize = 11.sp,
                            color = Muted,
                            textAlign = TextAlign.End,
                            modifier = Modifier.width(38.dp)
                        )
                    }
                }
            }
        }

        item {
            TodayCard(host, habit, scheduledToday, doneToday)
        }

        item {
            RitualCard {
                Eyebrow("The shape")
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    DayDots(habit.days)
                    Spacer(Modifier.width(12.dp))
                    Text(
                        daysLabel(habit),
                        modifier = Modifier.weight(1f),
                        fontSize = 12.sp,
                        color = Muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.End
                    )
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    buildString {
                        append("Kept since ${shortDate(habit.createdAt)}")
                        if (habit.archived && habit.archivedAt != null) {
                            append(" · archived ${shortDate(habit.archivedAt!!)}")
                        }
                    },
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    color = Muted
                )
            }
        }

        if (!habit.archived) {
            item {
                DetailNoteCard(host, habit)
            }
        }

        if (recentNotes.isNotEmpty()) {
            item {
                SectionHeader(
                    "Recent notes",
                    modifier = Modifier.padding(top = 8.dp),
                    trailing = "${recentNotes.size} shown"
                )
            }
            item {
                RitualCard(padding = 16.dp) {
                    recentNotes.forEachIndexed { index, (date, text) ->
                        Column(Modifier.padding(vertical = 7.dp)) {
                            Text(
                                shortDate(date),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Muted
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(text, fontSize = 13.5.sp, lineHeight = 19.sp, color = Ink.copy(alpha = 0.82f))
                        }
                        if (index != recentNotes.lastIndex) RowDivider(startInset = 0.dp)
                    }
                }
            }
        }

        item {
            JournalLinkRow(host, today)
        }

        item {
            Row(
                modifier = Modifier.padding(top = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SmallButton("Edit", { host.editHabit(habit) })
                SmallButton(
                    if (habit.archived) "Restore" else "Archive",
                    onClick = {
                        if (habit.archived) {
                            habit.archived = false
                            habit.archivedAt = null
                            host.commit()
                            host.notify("Restored “${habit.name}”")
                        } else {
                            habit.archived = true
                            habit.archivedAt = today
                            host.commit()
                            host.notify("Archived “${habit.name}”", "Undo") {
                                habit.archived = false
                                habit.archivedAt = null
                                host.commit()
                            }
                        }
                    },
                    tone = if (habit.archived) ChipTone.Accent else ChipTone.Neutral
                )
                Spacer(Modifier.weight(1f))
                SmallButton(
                    "Delete",
                    onClick = {
                        host.confirm(
                            ConfirmSpec(
                                title = "Delete “${habit.name}”?",
                                message = "Every check-in and note for this ritual will be removed. Archiving keeps the history; deleting does not.",
                                confirmLabel = "Delete ritual",
                                danger = true,
                                onConfirm = {
                                    host.state.habits.removeAll { it.id == habit.id }
                                    host.commit()
                                    host.back()
                                    host.notify("Deleted “${habit.name}”")
                                }
                            )
                        )
                    },
                    tone = ChipTone.Danger
                )
            }
        }

        item {
            Text(
                "A ritual is a promise made small.",
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp),
                fontSize = 12.sp,
                color = Muted,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun TodayCard(
    host: Host,
    habit: Habit,
    scheduledToday: Boolean,
    doneToday: Boolean
) {
    val haptics = LocalHapticFeedback.current
    RitualCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Eyebrow("Today")
            Spacer(Modifier.width(12.dp))
            Text(
                daysLabel(habit),
                modifier = Modifier.weight(1f),
                fontSize = 11.sp,
                color = Muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.End
            )
        }
        Spacer(Modifier.height(12.dp))

        when {
            habit.archived -> {
                Text(
                    "Archived" + (habit.archivedAt?.let { " on ${shortDate(it)}" } ?: "") +
                        ". The history is kept, quietly.",
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    color = Muted
                )
            }
            !scheduledToday -> {
                Text(
                    "Not scheduled today — ${daysLabel(habit).lowercase()}.",
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    color = Muted
                )
            }
            else -> {
                if (doneToday) {
                    SecondaryButton(
                        text = "Done today — undo",
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            habit.log.remove(host.today)
                            host.commit()
                            host.notify("“${habit.name}” unmarked for today.")
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    PrimaryButton(
                        text = "Mark today done",
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            habit.log.add(host.today)
                            host.commit()
                            host.notify("“${habit.name}” kept today.")
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    if (doneToday) "One more day, kept." else "A single tap adds today.",
                    modifier = Modifier.fillMaxWidth(),
                    fontSize = 12.sp,
                    color = Muted,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun DetailNoteCard(host: Host, habit: Habit) {
    val today = host.today
    val stored = habit.notes[today] ?: ""
    var text by remember(habit.id, today) { mutableStateOf(stored) }
    var saved by remember { mutableStateOf(false) }

    LaunchedEffect(text, habit.id, today) {
        if (text.trim() != (habit.notes[today] ?: "")) {
            delay(400)
            writeNote(host, habit, today, text)
            saved = true
        }
    }
    LaunchedEffect(saved) {
        if (saved) {
            delay(1600)
            saved = false
        }
    }
    val latestText = rememberUpdatedState(text)
    DisposableEffect(habit.id, today) {
        onDispose {
            val value = latestText.value
            if (value.trim() != (habit.notes[today] ?: "")) {
                writeNote(host, habit, today, value)
            }
        }
    }

    RitualCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Eyebrow("A note for today")
            Spacer(Modifier.weight(1f))
            if (saved) Text("Saved", fontSize = 11.sp, color = Accent)
        }
        Spacer(Modifier.height(9.dp))
        RitualTextField(
            value = text,
            onValueChange = { text = it },
            placeholder = "An observation, kept.",
            minHeight = 62.dp,
            maxLength = 800,
            singleLine = false,
            style = androidx.compose.ui.text.TextStyle(fontSize = 15.sp, lineHeight = 22.sp),
            imeAction = ImeAction.Default
        )
    }
}

private fun writeNote(host: Host, habit: Habit, date: LocalDate, note: String) {
    val clean = note.replace("\r", "").trim().take(800)
    if (clean.isEmpty()) habit.notes.remove(date) else habit.notes[date] = clean
    host.commit()
}

@Composable
private fun JournalLinkRow(host: Host, today: LocalDate) {
    RitualCard(padding = 16.dp) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { host.openJournal(today) },
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Rounded.MenuBook,
                contentDescription = null,
                tint = Accent,
                modifier = Modifier.width(20.dp).height(20.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Open today’s journal", fontSize = 15.sp, fontWeight = FontWeight.Medium, color = Ink)
                Text("Notes on this ritual live there too.", fontSize = 13.sp, color = Muted)
            }
            Icon(
                Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = RuleStrong,
                modifier = Modifier.width(18.dp).height(18.dp)
            )
        }
    }
}
