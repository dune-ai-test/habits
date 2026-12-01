/* =========================================================
   Ritual — Today & Habits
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ritual.habits.data.Habit
import com.ritual.habits.data.SECTIONS
import com.ritual.habits.data.currentBest
import com.ritual.habits.data.isDone
import com.ritual.habits.data.overallRateForDays
import com.ritual.habits.data.pctText
import com.ritual.habits.data.rateFor
import com.ritual.habits.data.wasScheduled
import kotlinx.coroutines.delay
import java.time.LocalDate

/* =========================================================
   Today
   ========================================================= */

@Composable
fun TodayScreen(host: Host, topInset: Dp, bottomInset: Dp) {
    val state = host.state
    val today = host.today
    val active = state.habits.filter { !it.archived }
    val scheduled = active.filter { it.wasScheduled(today) }
    val done = scheduled.count { it.isDone(today) }
    val possible = scheduled.size
    val pct = if (possible > 0) Math.round(done * 100f / possible) else null
    val best = currentBest(state, today)
    val rate30 = overallRateForDays(state, 30, today)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = topInset, bottom = bottomInset),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            RitualCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Eyebrow("Today’s rituals")
                        Spacer(Modifier.height(8.dp))
                        Text(
                            when {
                                active.isEmpty() -> "A fresh page"
                                possible == 0 -> "A quiet day"
                                done == possible -> "All kept"
                                else -> "$done of $possible kept"
                            },
                            fontSize = 22.sp,
                            lineHeight = 28.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Ink
                        )
                        Spacer(Modifier.height(5.dp))
                        Text(
                            when {
                                active.isEmpty() -> "Add the first ritual, or borrow one from the library."
                                possible == 0 -> "Nothing is scheduled today. Rest is part of it."
                                done == possible -> "Every scheduled ritual is kept. A day that hummed."
                                done == 0 -> "The day is still open. One small thing is enough."
                                else -> "${possible - done} still open, at your own pace."
                            },
                            fontSize = 13.sp,
                            lineHeight = 19.sp,
                            color = Muted
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Ring(pct, size = 88.dp)
                }
            }
        }

        item { IntentionCard(host) }

        item { JournalLinkCard(host) }

        if (active.isEmpty()) {
            item {
                EmptyCard(
                    title = "The shelf is empty",
                    message = "Rituals are small, repeatable things. Start with one that already wants to happen.",
                    actionLabel = "Add a ritual",
                    onAction = { host.editHabit(null) }
                )
            }
            item {
                RitualCard {
                    Eyebrow("Ritual library")
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Sixteen starting points, sorted by the shape of the day.",
                        fontSize = 15.sp,
                        lineHeight = 21.sp,
                        color = Muted
                    )
                    Spacer(Modifier.height(12.dp))
                    SmallButton("Browse the library", { host.openLibrary() }, tone = ChipTone.Accent)
                }
            }
        } else {
            SECTIONS.forEach { section ->
                val items = scheduled.filter { it.section == section.id }
                if (items.isNotEmpty()) {
                    item {
                        SectionHeader(
                            section.label,
                            modifier = Modifier.padding(top = 8.dp),
                            trailing = "${items.size} ${if (items.size == 1) "ritual" else "rituals"}"
                        )
                    }
                    item {
                        RitualCard(padding = 12.dp) {
                            items.forEachIndexed { index, habit ->
                                HabitRow(
                                    habit = habit,
                                    today = today,
                                    onToggle = { toggleHabit(host, habit) },
                                    onOpen = { host.openDetail(habit.id) }
                                )
                                if (index != items.lastIndex) RowDivider(startInset = 48.dp)
                            }
                        }
                    }
                }
            }

            item {
                RitualCard(padding = 6.dp) {
                    AddRowButton("Add a ritual", onClick = { host.editHabit(null) })
                }
            }
        }

        if (active.isNotEmpty()) {
            item {
                StatRow(
                    listOf(
                        StatItem("Best streak", "$best", if (best == 1) "day in a row" else "days in a row"),
                        StatItem("30 days", pctText(rate30), "of scheduled days")
                    ),
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }

        item {
            Text(
                "One day at a time.",
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp),
                fontSize = 12.sp,
                color = Muted,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }
}

private fun toggleHabit(host: Host, habit: Habit) {
    val today = host.today
    if (habit.isDone(today)) {
        habit.log.remove(today)
        host.commit()
        host.notify("“${habit.name}” unmarked for today.")
    } else {
        habit.log.add(today)
        host.commit()
        host.notify("“${habit.name}” kept today.")
    }
}

@Composable
private fun IntentionCard(host: Host) {
    val state = host.state
    var text by remember(state.intention) { mutableStateOf(state.intention) }
    var saved by remember { mutableStateOf(false) }

    LaunchedEffect(text) {
        if (text != state.intention) {
            delay(380)
            state.intention = text.take(160)
            host.commit()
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
    DisposableEffect(Unit) {
        onDispose {
            val value = latestText.value
            if (value != state.intention) {
                state.intention = value.take(160)
                host.commit()
            }
        }
    }

    RitualCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Eyebrow("Intention")
            Spacer(Modifier.weight(1f))
            Text(
                if (saved) "Saved" else "A line for today",
                fontSize = 11.sp,
                color = if (saved) Accent else Muted
            )
        }
        Spacer(Modifier.height(8.dp))
        BasicTextField(
            value = text,
            onValueChange = { text = it.take(160) },
            modifier = Modifier.fillMaxWidth(),
            textStyle = TextStyle(fontSize = 17.sp, lineHeight = 24.sp, color = Ink),
            cursorBrush = SolidColor(Accent),
            minLines = 1,
            maxLines = 3,
            decorationBox = { inner ->
                Box {
                    if (text.isEmpty()) {
                        Text("One small intention…", fontSize = 17.sp, color = Muted.copy(alpha = 0.8f))
                    }
                    inner()
                }
            }
        )
    }
}

@Composable
private fun JournalLinkCard(host: Host) {
    RitualCard(padding = 16.dp) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { host.openJournal(host.today) },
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
                Text("A few lines about the day, kept.", fontSize = 13.sp, color = Muted)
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

/* =========================================================
   Habits
   ========================================================= */

@Composable
fun HabitsScreen(host: Host, topInset: Dp, bottomInset: Dp) {
    val state = host.state
    val today: LocalDate = host.today
    val active = state.habits.filter { !it.archived }
    val archived = state.habits.filter { it.archived }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = topInset, bottom = bottomInset),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                Modifier.fillMaxWidth().padding(bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "${active.size} ${if (active.size == 1) "ritual" else "rituals"} on the shelf",
                    fontSize = 13.sp,
                    color = Muted
                )
                Spacer(Modifier.weight(1f))
                SmallButton(
                    "New ritual",
                    onClick = { host.editHabit(null) },
                    tone = ChipTone.Accent,
                    icon = Icons.Rounded.Add
                )
            }
        }

        if (active.isEmpty()) {
            item {
                EmptyCard(
                    title = "Nothing active yet",
                    message = "Add a ritual that fits the day you actually have — not the one you wish you had.",
                    actionLabel = "Add a ritual",
                    onAction = { host.editHabit(null) }
                )
            }
        } else {
            items(items = active, key = { it.id }) { habit ->
                HabitCard(
                    habit = habit,
                    today = today,
                    onOpen = { host.openDetail(habit.id) },
                    onEdit = { host.editHabit(habit) },
                    onArchive = {
                        habit.archived = true
                        habit.archivedAt = today
                        host.commit()
                        host.notify("Archived “${habit.name}”", "Undo") {
                            habit.archived = false
                            habit.archivedAt = null
                            host.commit()
                        }
                    },
                    onRestore = {},
                    onDelete = {}
                )
            }
        }

        if (archived.isNotEmpty()) {
            item {
                SectionHeader(
                    "Archived",
                    modifier = Modifier.padding(top = 10.dp),
                    trailing = "${archived.size}"
                )
            }
            items(items = archived, key = { "arch-" + it.id }) { habit ->
                HabitCard(
                    habit = habit,
                    today = today,
                    onOpen = { host.openDetail(habit.id) },
                    onEdit = { host.editHabit(habit) },
                    onArchive = {},
                    onRestore = {
                        habit.archived = false
                        habit.archivedAt = null
                        host.commit()
                        host.notify("Restored “${habit.name}”")
                    },
                    onDelete = {
                        host.confirm(
                            ConfirmSpec(
                                title = "Delete “${habit.name}”?",
                                message = "Every check-in and note for this ritual will be removed. Archiving keeps the history; deleting does not.",
                                confirmLabel = "Delete ritual",
                                danger = true,
                                onConfirm = {
                                    host.state.habits.removeAll { it.id == habit.id }
                                    host.commit()
                                    host.notify("Deleted “${habit.name}”")
                                }
                            )
                        )
                    }
                )
            }
        }

        item {
            RitualCard(modifier = Modifier.padding(top = 8.dp)) {
                Eyebrow("Ritual library")
                Spacer(Modifier.height(6.dp))
                Text(
                    "Starting points, not rules. Take one and make it yours.",
                    fontSize = 15.sp,
                    lineHeight = 21.sp,
                    color = Muted
                )
                Spacer(Modifier.height(12.dp))
                SmallButton(
                    "Browse the library",
                    onClick = { host.openLibrary() },
                    tone = ChipTone.Accent
                )
            }
        }

        item {
            Text(
                "Archiving keeps the history. Deleting does not.",
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 4.dp),
                fontSize = 12.sp,
                color = Muted,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }
}
