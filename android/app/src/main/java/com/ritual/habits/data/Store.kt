/* =========================================================
   Ritual — local JSON persistence (SharedPreferences)
   ========================================================= */
package com.ritual.habits.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.time.LocalDate

class RitualStore(context: Context) {

    private val prefs = context.getSharedPreferences("ritual_state", Context.MODE_PRIVATE)

    fun load(now: LocalDate): RitualState {
        val raw = prefs.getString(KEY, null)
        if (raw.isNullOrBlank()) {
            return seedState(now).also { save(it) }
        }
        return try {
            fromJson(JSONObject(raw))
        } catch (err: Exception) {
            seedState(now).also { save(it) }
        }
    }

    fun save(state: RitualState) {
        state.savedAt = System.currentTimeMillis()
        prefs.edit().putString(KEY, toJson(state).toString()).apply()
    }

    /* ---------------- JSON ---------------- */

    private fun toJson(state: RitualState): JSONObject {
        val root = JSONObject()
        root.put("version", 2)
        root.put("intention", state.intention)
        root.put("savedAt", state.savedAt)

        val habits = JSONArray()
        state.habits.forEach { habit ->
            val item = JSONObject()
            item.put("id", habit.id)
            item.put("name", habit.name)
            item.put("description", habit.description)
            item.put("section", habit.section)

            val days = JSONArray()
            habit.days.forEach { days.put(it) }
            item.put("days", days)

            item.put("createdAt", habit.createdAt.toString())
            item.put("archived", habit.archived)
            item.put("archivedAt", habit.archivedAt?.toString() ?: JSONObject.NULL)

            val log = JSONObject()
            habit.log.sorted().forEach { log.put(it.toString(), true) }
            item.put("log", log)

            val notes = JSONObject()
            habit.notes.entries.sortedBy { it.key }.forEach { (date, text) ->
                notes.put(date.toString(), text)
            }
            item.put("notes", notes)

            habits.put(item)
        }
        root.put("habits", habits)

        val journal = JSONObject()
        state.journal.entries.sortedBy { it.key }.forEach { (date, entry) ->
            val item = JSONObject()
            item.put("note", entry.note)
            item.put("mood", entry.mood)
            journal.put(date.toString(), item)
        }
        root.put("journal", journal)

        val reviews = JSONObject()
        state.reviews.entries.sortedBy { it.key }.forEach { (week, review) ->
            val item = JSONObject()
            item.put("rating", review.rating)
            item.put("wins", review.wins)
            item.put("obstacle", review.obstacle)
            item.put("change", review.change)
            reviews.put(week.toString(), item)
        }
        root.put("reviews", reviews)

        return root
    }

    fun exportJson(state: RitualState): String = toJson(state).toString(2)

    fun fromJson(root: JSONObject): RitualState {
        val habitArray = root.optJSONArray("habits")
            ?: throw JSONException("This file doesn't look like a Ritual backup.")

        val state = RitualState()
        state.intention = root.optString("intention", "").trim().take(160)
        state.savedAt = root.optLong("savedAt", 0L)

        for (index in 0 until habitArray.length()) {
            val item = habitArray.optJSONObject(index) ?: continue
            state.habits.add(habitFromJson(item))
        }

        val journal = root.optJSONObject("journal")
        if (journal != null) {
            journal.keys().forEach { key ->
                val date = parseIso(key) ?: return@forEach
                val item = journal.optJSONObject(key) ?: return@forEach
                val note = item.optString("note", "").trim().take(4000)
                val mood = item.optString("mood", "").takeIf { id -> MOODS.any { it.id == id } } ?: ""
                if (note.isNotEmpty() || mood.isNotEmpty()) {
                    state.journal[date] = JournalEntry(note, mood)
                }
            }
        }

        val reviews = root.optJSONObject("reviews")
        if (reviews != null) {
            reviews.keys().forEach { key ->
                val parsed = parseIso(key) ?: return@forEach
                val monday = startOfWeek(parsed)
                val item = reviews.optJSONObject(key) ?: return@forEach
                val review = WeekReview(
                    rating = item.optInt("rating", 0).coerceIn(0, 5),
                    wins = item.optString("wins", "").trim().take(1200),
                    obstacle = item.optString("obstacle", "").trim().take(1200),
                    change = item.optString("change", "").trim().take(240)
                )
                if (review.rating != 0 || review.wins.isNotEmpty() ||
                    review.obstacle.isNotEmpty() || review.change.isNotEmpty()
                ) {
                    state.reviews[monday] = review
                }
            }
        }

        return state
    }

    private fun habitFromJson(item: JSONObject): Habit {
        val days = mutableListOf<Int>()
        item.optJSONArray("days")?.let { array ->
            for (i in 0 until array.length()) {
                val day = array.optInt(i, -1)
                if (day in 0..6 && !days.contains(day)) days.add(day)
            }
        }
        if (days.isEmpty()) days.addAll(ALL_DAYS)

        val id = item.optString("id", "").ifBlank { "imported-${System.nanoTime()}" }
        val createdAt = parseIso(item.optString("createdAt").takeIf { it.isNotBlank() })
            ?: today()
        val archivedAt = parseIso(item.optString("archivedAt").takeIf { it.isNotBlank() && it != "null" })
        val section = item.optString("section", "anytime")
            .takeIf { id -> SECTIONS.any { it.id == id } } ?: "anytime"

        val habit = Habit(
            id = id,
            name = item.optString("name", "").trim().ifBlank { "Untitled ritual" }.take(64),
            description = item.optString("description", "").trim().take(160),
            section = section,
            days = DOW_ORDER.filter { days.contains(it) },
            createdAt = createdAt,
            archived = item.optBoolean("archived", false) || archivedAt != null,
            archivedAt = archivedAt
        )

        val log = item.optJSONObject("log")
        if (log != null) {
            log.keys().forEach { key ->
                val date = parseIso(key) ?: return@forEach
                if (log.optBoolean(key, false)) habit.log.add(date)
            }
        }

        val notes = item.optJSONObject("notes")
        if (notes != null) {
            notes.keys().forEach { key ->
                val date = parseIso(key) ?: return@forEach
                val text = notes.optString(key, "").trim()
                if (text.isNotEmpty()) habit.notes[date] = text.take(800)
            }
        }

        return habit
    }

    companion object {
        private const val KEY = "ritual.native.v1"
    }
}
