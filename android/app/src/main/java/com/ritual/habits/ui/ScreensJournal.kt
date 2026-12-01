/* =========================================================
   Ritual — Journal
   ========================================================= */
package com.ritual.habits.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ritual.habits.data.Habit
import com.ritual.habits.data.HeatKind
import com.ritual.habits.data.JournalEntry
import com.ritual.habits.data.MOODS
import com.ritual.habits.data.addDays
import com.ritual.habits.data.isDone
import com.ritual.habits.data.longDate
import com.ritual.habits.data.moodLabel
import com.ritual.habits.data.shortDate
import com.ritual.habits.data.wasScheduled
import kotlinx.coroutines.delay
import java.time.LocalDate

private val JOURNAL_EARLIEST: LocalDate = LocalDate.of(1970, 1, 1)

@Composable
fun JournalScreen(host: Host, topInset: Dp, bottomInset: Dp) {
    val state = host.state
    val today = host.today
    val selected = if (host.journalDate.isAfter(today)) today else host.journalDate
    val entry = state.journal[selected] ?: JournalEntry()
    val eligible = eligibleHabits(host, selected)
    val recent = recentPages(host, selected)

    LaunchedEffect(selected, today) {
        if (host.journalDate != selected) host.setJournalDate(selected)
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
                        contentDescription = "Previous day",
                        enabled = selected.isAfter(JOURNAL_EARLIEST),
                        onClick = { host.setJournalDate(addDays(selected, -1)) }
                    )
                    Column(
                        Modifier.weight(1f).padding(horizontal = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Eyebrow(if (selected == today) "Today" else "Selected day")
                        Spacer(Modifier.height(4.dp))
                        Text(
                            longDate(selected),
                            fontSize = 16.sp,
                            lineHeight = 21.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Ink,
                            textAlign = TextAlign.Center
                        )
                    }
                    NavCircle(
                        icon = Icons.Rounded.ChevronRight,
                        contentDescription = "Next day",
                        enabled = selected.isBefore(today),
                        onClick = { host.setJournalDate(addDays(selected, 1)) }
                    )
                }
                if (selected != today) {
                    Spacer(Modifier.height(12.dp))
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        SmallButton("Back to today", { host.setJournalDate(today) }, tone = ChipTone.Accent)
                    }
                }
            }
        }

        item {
            SectionHeader("How did the day feel?")
        }
        item {
            RitualCard(padding = 14.dp) {
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MOODS.forEach { mood ->
                        MoodChip(
                            label = mood.label,
                            selected = entry.mood == mood.id,
                            onClick = {
                                val current = host.state.journal[selected] ?: JournalEntry()
                                val nextMood = if (current.mood == mood.id) "" else mood.id
                                writeJournal(host, selected, current.note, nextMood)
                            }
                        )
                    }
                }
            }
        }

        item {
            DailyNoteCard(host, selected)
        }

        item {
            SectionHeader(
                "Ritual notes",
                trailing = when {
                    eligible.isEmpty() -> "Nothing scheduled"
                    eligible.none { !it.notes[selected].isNullOrBlank() } ->
                        "${eligible.size} ${if (eligible.size == 1) "ritual" else "rituals"}"
                    else -> "${eligible.count { !it.notes[selected].isNullOrBlank() }} of ${eligible.size} noted"
                }
            )
        }
        item {
            RitualCard(padding = 14.dp) {
                if (eligible.isEmpty()) {
                    Text(
                        "No rituals were scheduled on this day.",
                        modifier = Modifier.padding(vertical = 6.dp),
                        fontSize = 14.sp,
                        color = Muted
                    )
                } else {
                    eligible.forEachIndexed { index, habit ->
                        RitualNoteRow(host, habit, selected)
                        if (index != eligible.lastIndex) RowDivider(startInset = 0.dp)
                    }
                }
            }
        }

        item {
            SectionHeader(
                "Recent pages",
                modifier = Modifier.padding(top = 8.dp),
                trailing = if (recent.isEmpty()) "None yet" else "${recent.size} shown"
            )
        }
        item {
            if (recent.isEmpty()) {
                RitualCard(padding = 16.dp) {
                    Text(
                        "Written days will collect here, a page at a time.",
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        color = Muted
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    recent.forEach { page ->
                        RecentPageCard(page) { host.setJournalDate(page.date) }
                    }
                }
            }
        }

        item {
            Text(
                "A few honest lines are enough.",
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp),
                fontSize = 12.sp,
                color = Muted,
                textAlign = TextAlign.Center
            )
        }
    }
}

/* ---------------- Daily note ---------------- */

@Composable
private fun DailyNoteCard(host: Host, date: LocalDate) {
    val stored = host.state.journal[date]?.note ?: ""
    var text by remember(date) { mutableStateOf(stored) }
    var saved by remember { mutableStateOf(false) }

    LaunchedEffect(text, date) {
        if (text.trim() != (host.state.journal[date]?.note ?: "")) {
            delay(480)
            writeJournal(host, date, text, host.state.journal[date]?.mood ?: "")
            saved = true
        }
    }
    LaunchedEffect(saved) {
        if (saved) {
            delay(1800)
            saved = false
        }
    }
    val latestText = rememberUpdatedState(text)
    DisposableEffect(date) {
        onDispose {
            val value = latestText.value
            if (value.trim() != (host.state.journal[date]?.note ?: "")) {
                writeJournal(host, date, value, host.state.journal[date]?.mood ?: "")
            }
        }
    }

    RitualCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Eyebrow("A few lines about the day")
            Spacer(Modifier.weight(1f))
            if (saved) Text("Saved", fontSize = 11.sp, color = Accent)
        }
        Spacer(Modifier.height(10.dp))
        RitualTextField(
            value = text,
            onValueChange = { text = it },
            placeholder = "What was today like?",
            minHeight = 168.dp,
            maxLength = 4000,
            singleLine = false,
            style = androidx.compose.ui.text.TextStyle(fontSize = 16.sp, lineHeight = 24.sp),
            imeAction = ImeAction.Default
        )
    }
}

private fun writeJournal(host: Host, date: LocalDate, note: String, mood: String) {
    val clean = note.replace("\r", "").trim().take(4000)
    val cleanMood = if (MOODS.any { it.id == mood }) mood else ""
    if (clean.isEmpty() && cleanMood.isEmpty()) {
        host.state.journal.remove(date)
    } else {
        host.state.journal[date] = JournalEntry(clean, cleanMood)
    }
    host.commit()
}

/* ---------------- Ritual notes ---------------- */

@Composable
private fun RitualNoteRow(host: Host, habit: Habit, date: LocalDate) {
    val stored = habit.notes[date] ?: ""
    var text by remember(habit.id, date) { mutableStateOf(stored) }

    LaunchedEffect(text, habit.id, date) {
        if (text.trim() != (habit.notes[date] ?: "")) {
            delay(520)
            writeHabitNote(host, habit, date, text)
        }
    }
    val latestText = rememberUpdatedState(text)
    DisposableEffect(habit.id, date) {
        onDispose {
            val value = latestText.value
            if (value.trim() != (habit.notes[date] ?: "")) {
                writeHabitNote(host, habit, date, value)
            }
        }
    }

    val scheduled = habit.wasScheduled(date)
    val done = habit.isDone(date)
    val dotColor = when {
        scheduled && done -> Accent
        scheduled -> Heat2
        else -> Rule
    }

    Column(Modifier.padding(vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                habit.name,
                modifier = Modifier.weight(1f),
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = if (scheduled) Ink else Muted
            )
            Text(
                when {
                    !scheduled -> "not scheduled"
                    done -> "kept"
                    else -> "open"
                },
                fontSize = 10.sp,
                color = Muted
            )
        }
        Spacer(Modifier.height(7.dp))
        RitualTextField(
            value = text,
            onValueChange = { text = it },
            placeholder = "A small observation…",
            minHeight = 42.dp,
            maxLength = 400,
            style = androidx.compose.ui.text.TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
            imeAction = ImeAction.Done
        )
    }
}

private fun writeHabitNote(host: Host, habit: Habit, date: LocalDate, note: String) {
    val clean = note.trim().take(400)
    if (clean.isEmpty()) habit.notes.remove(date) else habit.notes[date] = clean
    host.commit()
}

/* ---------------- Recent pages ---------------- */

private data class RecentPage(
    val date: LocalDate,
    val aside: String,
    val excerpt: String
)

private fun eligibleHabits(host: Host, date: LocalDate): List<Habit> =
    host.state.habits.filter { habit ->
        !date.isBefore(habit.createdAt) &&
            (habit.wasScheduled(date) ||
                !habit.notes[date].isNullOrBlank() ||
                habit.isDone(date))
    }

private fun recentPages(host: Host, selected: LocalDate): List<RecentPage> {
    val today = host.today
    val cutoff = addDays(today, -29)
    val dates = mutableSetOf<LocalDate>()

    host.state.journal.keys.forEach { date ->
        if (!date.isAfter(today) && !date.isBefore(cutoff)) dates.add(date)
    }
    host.state.habits.forEach { habit ->
        habit.notes.keys.forEach { date ->
            if (!date.isAfter(today) && !date.isBefore(cutoff)) dates.add(date)
        }
    }

    return dates
        .filter { it != selected }
        .sortedDescending()
        .mapNotNull { date ->
            val entry = host.state.journal[date] ?: JournalEntry()
            var noteCount = 0
            var firstNote = ""
            host.state.habits.forEach { habit ->
                val note = habit.notes[date]
                if (!note.isNullOrBlank()) {
                    noteCount++
                    if (firstNote.isEmpty()) firstNote = note
                }
            }
            val excerpt = when {
                entry.note.isNotBlank() -> shorten(entry.note, 116)
                firstNote.isNotBlank() -> shorten(firstNote, 116)
                entry.mood.isNotBlank() -> "A ${moodLabel(entry.mood).lowercase()} day."
                else -> ""
            }
            if (excerpt.isBlank()) return@mapNotNull null
            val aside = when {
                noteCount > 0 -> "$noteCount ${if (noteCount == 1) "note" else "notes"}"
                entry.mood.isNotBlank() -> moodLabel(entry.mood)
                else -> ""
            }
            RecentPage(date, aside, excerpt)
        }
        .take(7)
}

private fun shorten(text: String, limit: Int): String {
    val clean = text.replace(Regex("\\s+"), " ").trim()
    if (clean.length <= limit) return clean
    return clean.take(limit - 1).replace(Regex("\\s+\\S*$"), "") + "…"
}

@Composable
private fun RecentPageCard(page: RecentPage, onClick: () -> Unit) {
    RitualCard(padding = 15.dp) {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
        ) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        shortDate(page.date),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Ink
                    )
                    if (page.aside.isNotBlank()) {
                        Spacer(Modifier.width(8.dp))
                        Text(page.aside, fontSize = 11.sp, color = Muted)
                    }
                }
                Spacer(Modifier.height(5.dp))
                Text(
                    page.excerpt,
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
