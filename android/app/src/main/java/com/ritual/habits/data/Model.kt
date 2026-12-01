/* =========================================================
   Ritual — model, dates & statistics
   ========================================================= */
package com.ritual.habits.data

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeParseException
import java.time.temporal.TemporalAdjusters
import java.time.temporal.WeekFields
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/* ---------------- Definitions ---------------- */

data class SectionDef(val id: String, val label: String)

val SECTIONS = listOf(
    SectionDef("morning", "Morning"),
    SectionDef("afternoon", "Afternoon"),
    SectionDef("evening", "Evening"),
    SectionDef("anytime", "Anytime")
)

data class MoodDef(val id: String, val label: String)

val MOODS = listOf(
    MoodDef("clear", "Clear"),
    MoodDef("steady", "Steady"),
    MoodDef("scattered", "Scattered"),
    MoodDef("tired", "Tired")
)

fun sectionLabel(id: String): String =
    SECTIONS.firstOrNull { it.id == id }?.label ?: "Anytime"

fun moodLabel(id: String): String =
    MOODS.firstOrNull { it.id == id }?.label ?: ""

/** JavaScript weekday indices: Monday 1 … Saturday 6, Sunday 0. */
val DOW_ORDER = listOf(1, 2, 3, 4, 5, 6, 0)
val ALL_DAYS = DOW_ORDER

val DAY_NAMES = listOf("Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday")
val DAY_SHORT = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
val DAY_LETTERS = listOf("S", "M", "T", "W", "T", "F", "S")
val MONTHS = listOf(
    "January", "February", "March", "April", "May", "June",
    "July", "August", "September", "October", "November", "December"
)
val MONTHS_SHORT = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun",
    "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")

/* ---------------- Entities ---------------- */

class Habit(
    val id: String,
    var name: String,
    var description: String,
    var section: String,
    var days: List<Int>,
    val createdAt: LocalDate,
    var archived: Boolean = false,
    var archivedAt: LocalDate? = null,
    val log: MutableSet<LocalDate> = mutableSetOf(),
    val notes: MutableMap<LocalDate, String> = mutableMapOf()
)

data class JournalEntry(val note: String = "", val mood: String = "")

data class WeekReview(
    val rating: Int = 0,
    val wins: String = "",
    val obstacle: String = "",
    val change: String = ""
)

class RitualState(
    val habits: MutableList<Habit> = mutableListOf(),
    val journal: MutableMap<LocalDate, JournalEntry> = mutableMapOf(),
    val reviews: MutableMap<LocalDate, WeekReview> = mutableMapOf(),
    var intention: String = "",
    var savedAt: Long = 0L
)

data class RitualTemplate(
    val name: String,
    val description: String,
    val section: String,
    val days: List<Int>
)

val TEMPLATES = listOf(
    RitualTemplate("Sunlight before screens", "Ten minutes outside before the first inbox.", "morning", listOf(1, 2, 3, 4, 5)),
    RitualTemplate("Make the bed", "Two quiet minutes before leaving the room.", "morning", ALL_DAYS),
    RitualTemplate("Plan one thing", "Choose the single task that would make today feel finished.", "morning", listOf(1, 2, 3, 4, 5)),
    RitualTemplate("Three deep breaths", "Before the day asks anything of you.", "morning", ALL_DAYS),
    RitualTemplate("Walk after lunch", "Ten minutes outside, with nowhere to be.", "afternoon", listOf(1, 2, 3, 4, 5)),
    RitualTemplate("One focused hour", "No tabs, no messages, one piece of work.", "afternoon", listOf(1, 2, 3, 4, 5)),
    RitualTemplate("Read one essay", "A few pages, slowly, away from the feed.", "afternoon", listOf(1, 2, 3, 4, 5)),
    RitualTemplate("The kitchen reset", "Ten minutes to return the counters to zero.", "evening", ALL_DAYS),
    RitualTemplate("The phone sleeps first", "Leave it in another room before getting ready for bed.", "evening", ALL_DAYS),
    RitualTemplate("Tomorrow’s one thing", "Write the first task for tomorrow before closing the day.", "evening", ALL_DAYS),
    RitualTemplate("Stretch before bed", "Five slow minutes on the floor.", "evening", ALL_DAYS),
    RitualTemplate("A longer walk", "One unhurried loop, without a podcast.", "anytime", listOf(0, 6)),
    RitualTemplate("A glass of water", "One full glass, first thing or between things.", "anytime", ALL_DAYS),
    RitualTemplate("One small tidy", "Return one object to its place.", "anytime", ALL_DAYS),
    RitualTemplate("Five quiet breaths", "A pause between two things.", "anytime", ALL_DAYS),
    RitualTemplate("Write one line", "A sentence about the day, kept.", "anytime", ALL_DAYS)
)

/* ---------------- Dates ---------------- */

fun today(): LocalDate = LocalDate.now()

fun iso(date: LocalDate): String = date.toString()

fun parseIso(value: String?): LocalDate? {
    if (value.isNullOrBlank()) return null
    return try {
        LocalDate.parse(value)
    } catch (err: DateTimeParseException) {
        null
    }
}

fun startOfWeek(date: LocalDate): LocalDate =
    date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

fun addDays(date: LocalDate, days: Long): LocalDate = date.plusDays(days)

fun dayIndex(date: LocalDate): Int = date.dayOfWeek.value % 7

fun ordinal(n: Int): String {
    if (n in 11..13) return "${n}th"
    return when (n % 10) {
        1 -> "${n}st"
        2 -> "${n}nd"
        3 -> "${n}rd"
        else -> "${n}th"
    }
}

fun longDate(date: LocalDate): String =
    "${DAY_NAMES[dayIndex(date)]}, ${date.dayOfMonth} ${MONTHS[date.monthValue - 1]} ${date.year}"

fun shortDate(date: LocalDate): String =
    "${DAY_SHORT[dayIndex(date)]} ${date.dayOfMonth} ${MONTHS_SHORT[date.monthValue - 1]}"

fun monthDay(date: LocalDate): String =
    "${date.dayOfMonth} ${MONTHS_SHORT[date.monthValue - 1]}"

/** "Tuesday 1st December · Day 335" */
fun todayLine(date: LocalDate): String =
    "${DAY_NAMES[dayIndex(date)]} ${ordinal(date.dayOfMonth)} ${MONTHS[date.monthValue - 1]} · Day ${date.dayOfYear}"

fun isoWeekNumber(date: LocalDate): Int =
    date.get(WeekFields.ISO.weekOfWeekBasedYear())

fun rangeLabel(start: LocalDate): String {
    val end = addDays(start, 6)
    return when {
        start.year != end.year ->
            "${start.dayOfMonth} ${MONTHS_SHORT[start.monthValue - 1]} ${start.year} – " +
                "${end.dayOfMonth} ${MONTHS_SHORT[end.monthValue - 1]} ${end.year}"
        start.monthValue != end.monthValue ->
            "${start.dayOfMonth} ${MONTHS_SHORT[start.monthValue - 1]} – " +
                "${end.dayOfMonth} ${MONTHS_SHORT[end.monthValue - 1]} ${end.year}"
        else -> "${start.dayOfMonth} – ${end.dayOfMonth} ${MONTHS[end.monthValue - 1]} ${end.year}"
    }
}

fun shortRange(start: LocalDate): String {
    val end = addDays(start, 6)
    return if (start.monthValue == end.monthValue) {
        "${start.dayOfMonth}–${end.dayOfMonth} ${MONTHS_SHORT[end.monthValue - 1]}"
    } else {
        "${start.dayOfMonth} ${MONTHS_SHORT[start.monthValue - 1]}–" +
            "${end.dayOfMonth} ${MONTHS_SHORT[end.monthValue - 1]}"
    }
}

/* ---------------- Habit schedules & stats ---------------- */

fun Habit.scheduledOn(date: LocalDate): Boolean = days.contains(dayIndex(date))

fun Habit.isDone(date: LocalDate): Boolean = log.contains(date)

fun Habit.wasScheduled(date: LocalDate): Boolean {
    if (date.isBefore(createdAt)) return false
    val archivedAt = archivedAt
    if (archivedAt != null && date.isAfter(archivedAt)) return false
    return scheduledOn(date)
}

fun Habit.effectiveEnd(now: LocalDate): LocalDate {
    val end = archivedAt
    return if (archived && end != null && end.isBefore(now)) end else now
}

fun Habit.currentStreak(now: LocalDate): Int {
    var cursor = now
    if (wasScheduled(cursor) && !isDone(cursor)) cursor = addDays(cursor, -1)
    var streak = 0
    var guard = 0
    while (guard < 730) {
        if (cursor.isBefore(createdAt)) break
        if (wasScheduled(cursor)) {
            if (isDone(cursor)) streak++ else break
        }
        cursor = addDays(cursor, -1)
        guard++
    }
    return streak
}

fun Habit.bestStreak(now: LocalDate): Int {
    val end = effectiveEnd(now)
    if (end.isBefore(createdAt)) return 0
    var cursor = createdAt
    var best = 0
    var run = 0
    var guard = 0
    while (!cursor.isAfter(end) && guard < 3660) {
        if (wasScheduled(cursor)) {
            if (isDone(cursor)) {
                run++
                if (run > best) best = run
            } else {
                run = 0
            }
        }
        cursor = addDays(cursor, 1)
        guard++
    }
    return best
}

data class Rate(val done: Int, val possible: Int, val pct: Int?)

fun Habit.rateFor(now: LocalDate, days: Int = 30): Rate {
    var start = addDays(now, -(days - 1L))
    if (start.isBefore(createdAt)) start = createdAt
    val end = effectiveEnd(now)
    var done = 0
    var possible = 0
    if (!start.isAfter(end)) {
        var cursor = start
        var guard = 0
        while (!cursor.isAfter(end) && guard < days + 400) {
            if (wasScheduled(cursor)) {
                possible++
                if (isDone(cursor)) done++
            }
            cursor = addDays(cursor, 1)
            guard++
        }
    }
    return Rate(done, possible, if (possible > 0) Math.round(done * 100f / possible) else null)
}

fun overallForDate(state: RitualState, date: LocalDate): Rate {
    var done = 0
    var possible = 0
    state.habits.forEach { habit ->
        if (!habit.wasScheduled(date)) return@forEach
        possible++
        if (habit.isDone(date)) done++
    }
    return Rate(done, possible, if (possible > 0) Math.round(done * 100f / possible) else null)
}

fun overallRateForDays(state: RitualState, days: Int, now: LocalDate): Rate {
    var done = 0
    var possible = 0
    for (offset in (days - 1) downTo 0) {
        val rate = overallForDate(state, addDays(now, -offset.toLong()))
        done += rate.done
        possible += rate.possible
    }
    return Rate(done, possible, if (possible > 0) Math.round(done * 100f / possible) else null)
}

fun totalCheckIns(habits: List<Habit>): Int =
    habits.sumOf { habit -> habit.log.count { !it.isAfter(today()) } }

fun currentBest(state: RitualState, now: LocalDate): Int =
    state.habits.maxOfOrNull { it.currentStreak(now) } ?: 0

fun perfectDays(state: RitualState, days: Int, now: LocalDate): Int {
    var count = 0
    for (offset in 0 until days) {
        val rate = overallForDate(state, addDays(now, -offset.toLong()))
        if (rate.possible > 0 && rate.done == rate.possible) count++
    }
    return count
}

data class WeekdayRate(val day: Int, val pct: Int?)

fun weekdayPattern(habit: Habit, now: LocalDate, weeks: Int = 12): List<WeekdayRate> {
    val start = addDays(startOfWeek(now), -(weeks - 1L) * 7)
    val end = habit.effectiveEnd(now)
    val possible = IntArray(7)
    val done = IntArray(7)
    var cursor = start
    var guard = 0
    while (!cursor.isAfter(end) && guard < weeks * 7 + 14) {
        if (!cursor.isAfter(now) && habit.wasScheduled(cursor)) {
            val index = dayIndex(cursor)
            possible[index]++
            if (habit.isDone(cursor)) done[index]++
        }
        cursor = addDays(cursor, 1)
        guard++
    }
    return DOW_ORDER.map { day ->
        WeekdayRate(day, if (possible[day] > 0) Math.round(done[day] * 100f / possible[day]) else null)
    }
}

fun daysLabel(habit: Habit): String {
    val days = habit.days.toSet()
    if (days.isEmpty()) return "No days"
    if (days.size == 7) return "Every day"
    if (days.size == 5 && days.all { it in 1..5 }) return "Weekdays"
    if (days.size == 2 && days.contains(0) && days.contains(6)) return "Weekends"
    val ordered = DOW_ORDER.filter { days.contains(it) }
    val parts = ArrayList<String>(ordered.size)
    var start = 0
    while (start < ordered.size) {
        var end = start
        while (
            end + 1 < ordered.size &&
            DOW_ORDER.indexOf(ordered[end + 1]) == DOW_ORDER.indexOf(ordered[end]) + 1
        ) end++
        parts += if (end - start >= 2) {
            DAY_SHORT[ordered[start]] + "–" + DAY_SHORT[ordered[end]]
        } else {
            ordered.subList(start, end + 1).joinToString(" · ") { DAY_SHORT[it] }
        }
        start = end + 1
    }
    return parts.joinToString(" · ")
}

fun daysAria(habit: Habit): String {
    val days = habit.days
    if (days.size == 7) return "every day"
    if (days.size == 5 && days.all { it in 1..5 }) return "weekdays"
    if (days.size == 2 && days.contains(0) && days.contains(6)) return "weekends"
    return DOW_ORDER.filter { days.contains(it) }.joinToString(", ") { DAY_NAMES[it] }
}

/* ---------------- Heatmaps & charts ---------------- */

enum class HeatKind { OFF, FUTURE, LEVEL, DONE, MISSED }

data class HeatCell(
    val date: LocalDate,
    val kind: HeatKind,
    val level: Int = 0,
    val isToday: Boolean = false,
    val done: Int = 0,
    val possible: Int = 0
)

data class HabitHeatmap(val cells: List<HeatCell>, val start: LocalDate, val end: LocalDate)

fun buildHabitHeatmap(habit: Habit, now: LocalDate, weeks: Int = 12): HabitHeatmap {
    val start = addDays(startOfWeek(now), -(weeks - 1L) * 7)
    val cells = ArrayList<HeatCell>(weeks * 7)
    for (offset in 0 until weeks * 7) {
        val date = addDays(start, offset.toLong())
        val kind = when {
            date.isAfter(now) -> HeatKind.FUTURE
            !habit.wasScheduled(date) -> HeatKind.OFF
            habit.isDone(date) -> HeatKind.DONE
            else -> HeatKind.MISSED
        }
        cells.add(HeatCell(date, kind, isToday = date == now, done = if (kind == HeatKind.DONE) 1 else 0, possible = if (kind == HeatKind.OFF || kind == HeatKind.FUTURE) 0 else 1))
    }
    return HabitHeatmap(cells, start, addDays(start, weeks * 7L - 1))
}

data class OverallHeatmap(val cells: List<HeatCell>, val start: LocalDate, val end: LocalDate)

fun buildOverallHeatmap(state: RitualState, now: LocalDate, weeks: Int = 12): OverallHeatmap {
    val start = addDays(startOfWeek(now), -(weeks - 1L) * 7)
    val cells = ArrayList<HeatCell>(weeks * 7)
    for (offset in 0 until weeks * 7) {
        val date = addDays(start, offset.toLong())
        val rate = overallForDate(state, date)
        val kind = when {
            date.isAfter(now) -> HeatKind.FUTURE
            rate.possible == 0 -> HeatKind.OFF
            else -> HeatKind.LEVEL
        }
        val level = when {
            rate.possible == 0 -> 0
            rate.done == rate.possible -> 4
            rate.pct != null && rate.pct!! >= 70 -> 3
            rate.pct != null && rate.pct!! >= 40 -> 2
            rate.done > 0 -> 1
            else -> 0
        }
        cells.add(HeatCell(date, kind, level = level, isToday = date == now, done = rate.done, possible = rate.possible))
    }
    return OverallHeatmap(cells, start, addDays(start, weeks * 7L - 1))
}

data class WeekDayCell(
    val date: LocalDate,
    val future: Boolean,
    val isToday: Boolean,
    val done: Int,
    val possible: Int,
    val pct: Int?
)

fun weekChart(state: RitualState, now: LocalDate): List<WeekDayCell> {
    val monday = startOfWeek(now)
    return (0..6).map { offset ->
        val date = addDays(monday, offset.toLong())
        val rate = if (date.isAfter(now)) Rate(0, 0, null) else overallForDate(state, date)
        WeekDayCell(date, date.isAfter(now), date == now, rate.done, rate.possible, rate.pct)
    }
}

data class StripCell(val date: LocalDate, val kind: HeatKind)

fun weekStrip(habit: Habit, now: LocalDate): List<StripCell> =
    (6 downTo 0).map { offset ->
        val date = addDays(now, -offset.toLong())
        val kind = when {
            !habit.wasScheduled(date) -> HeatKind.OFF
            habit.isDone(date) -> HeatKind.DONE
            else -> HeatKind.MISSED
        }
        StripCell(date, kind)
    }

/* ---------------- Seed data ---------------- */

private data class SeedSpec(
    val name: String,
    val description: String,
    val section: String,
    val days: List<Int>,
    val rate: Double,
    val note: String? = null
)

private val SEEDS = listOf(
    SeedSpec("Morning pages", "Three pages, longhand, before the inbox opens.", "morning", ALL_DAYS, 0.88,
        "Filled three pages without stopping. The third one was the honest one."),
    SeedSpec("Ten minutes outside", "Daylight on the face before the first screen.", "morning", listOf(1, 2, 3, 4, 5), 0.82,
        "Cold air, warm coffee. A good trade."),
    SeedSpec("Read ten pages", "A book, not a feed.", "afternoon", listOf(1, 2, 3, 4, 5, 6), 0.7,
        "Read at the kitchen table, phone in the other room."),
    SeedSpec("Walk after lunch", "One unhurried loop around the block.", "afternoon", listOf(1, 2, 3, 4, 5), 0.64,
        null),
    SeedSpec("Kitchen reset", "Ten minutes to return the counters to zero.", "evening", ALL_DAYS, 0.78,
        "A clear counter changes the whole room."),
    SeedSpec("Phone sleeps first", "Leave it in the hallway before bed.", "evening", ALL_DAYS, 0.58,
        null)
)

fun seedState(now: LocalDate): RitualState {
    val state = RitualState()
    SEEDS.forEachIndexed { index, spec ->
        val habit = Habit(
            id = "seed-${index + 1}",
            name = spec.name,
            description = spec.description,
            section = spec.section,
            days = spec.days,
            createdAt = addDays(now, -21),
            archived = false,
            archivedAt = null
        )
        var seed = 1337 + index * 97L
        for (offset in -21..0) {
            seed = (seed * 1103515245 + 12345) and 0x7fffffff
            val roll = (seed % 1000) / 1000.0
            val date = addDays(now, offset.toLong())
            val done = if (offset == 0) index < 2 else roll < spec.rate
            if (done) habit.log.add(date)
        }
        spec.note?.let { habit.notes[addDays(now, -1)] = it }
        state.habits.add(habit)
    }

    state.intention = "Move slowly. Finish one true thing."
    state.journal[addDays(now, -1)] = JournalEntry(
        note = "A long day that ended better than it began. The walk after lunch helped more than the planning did.",
        mood = "steady"
    )
    state.journal[addDays(now, -3)] = JournalEntry(
        note = "Scattered, but the kitchen got clean and the pages got written. Not nothing.",
        mood = "scattered"
    )

    val lastWeek = startOfWeek(addDays(now, -7))
    state.reviews[lastWeek] = WeekReview(
        rating = 4,
        wins = "The mornings held. Walking after lunch became the hinge of the day.",
        obstacle = "Evenings slipped — the phone kept finding its way back to the table.",
        change = "Leave the phone in the hallway at dinner, not at bed."
    )
    state.reviews[addDays(lastWeek, -7)] = WeekReview(
        rating = 3,
        wins = "Mostly showed up. The pages were written even on the thin days.",
        obstacle = "Two late nights unravelled the next mornings.",
        change = "Protect the bedtime, protect the morning."
    )
    return state
}

fun emptyState(): RitualState = RitualState()

/* ---------------- Misc helpers ---------------- */

fun plural(count: Int, one: String, many: String = one + "s"): String =
    if (count == 1) one else many

fun Rate.isEmpty(): Boolean = possible == 0

fun pctText(rate: Rate): String = rate.pct?.let { "$it%" } ?: "—"

fun Int.withSign(): String = if (this > 0) "+$this" else if (this < 0) "−${abs(this)}" else "0"

fun clampPct(value: Int): Int = value.coerceIn(0, 100)

fun String.lowerFirst(): String =
    if (isEmpty()) this else this[0].lowercase(Locale.getDefault()) + substring(1)
