/* =========================================================
   Ritual — library
   ========================================================= */
package com.ritual.habits.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ritual.habits.data.Habit
import com.ritual.habits.data.RitualTemplate
import com.ritual.habits.data.SECTIONS
import com.ritual.habits.data.TEMPLATES
import com.ritual.habits.data.sectionLabel

@Composable
fun LibraryScreen(host: Host, topInset: Dp, bottomInset: Dp) {
    var filter by remember { mutableStateOf("all") }

    val visible = if (filter == "all") TEMPLATES else TEMPLATES.filter { it.section == filter }
    val existingNames = host.state.habits.map { it.name.trim().lowercase() }.toSet()

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = topInset, bottom = bottomInset),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(span = { GridItemSpan(2) }) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    label = "All",
                    count = TEMPLATES.size,
                    selected = filter == "all",
                    onClick = { filter = "all" }
                )
                SECTIONS.forEach { section ->
                    FilterChip(
                        label = section.label,
                        count = TEMPLATES.count { it.section == section.id },
                        selected = filter == section.id,
                        onClick = { filter = section.id }
                    )
                }
            }
        }

        item(span = { GridItemSpan(2) }) {
            Text(
                if (filter == "all") {
                    "${TEMPLATES.size} starting points"
                } else {
                    val count = visible.size
                    "$count ${sectionLabel(filter).lowercase()} ${if (count == 1) "ritual" else "rituals"}"
                },
                modifier = Modifier.padding(top = 6.dp, bottom = 2.dp),
                fontSize = 12.sp,
                color = Muted
            )
        }

        items(items = visible, key = { it.name }) { template ->
            LibraryCard(
                template = template,
                existing = existingNames.contains(template.name.trim().lowercase()),
                onAdd = {
                    val habit = Habit(
                        id = "h-${System.currentTimeMillis()}-${(0..999).random()}",
                        name = template.name,
                        description = template.description,
                        section = template.section,
                        days = template.days,
                        createdAt = host.today
                    )
                    host.state.habits.add(habit)
                    host.commit()
                    host.notify("Added “${habit.name}” to your rituals", "Open") {
                        host.openDetail(habit.id)
                    }
                }
            )
        }

        item(span = { GridItemSpan(2) }) {
            Text(
                if (filter == "all") {
                    "Take one, leave the rest. The shelf is yours."
                } else {
                    "Add one and adjust its days whenever you like."
                },
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 4.dp),
                fontSize = 12.sp,
                color = Muted,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }
}

@Composable
private fun LibraryCard(
    template: RitualTemplate,
    existing: Boolean,
    onAdd: () -> Unit
) {
    RitualCard(padding = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                sectionLabel(template.section).uppercase(),
                fontSize = 9.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.6.sp,
                color = Accent
            )
            Spacer(Modifier.weight(1f))
            Text(
                scheduleLabel(template.days),
                fontSize = 9.sp,
                fontWeight = FontWeight.Medium,
                color = Muted
            )
        }
        Spacer(Modifier.height(9.dp))
        Text(
            template.name,
            fontSize = 15.5.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.SemiBold,
            color = Ink,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(5.dp))
        Text(
            template.description,
            fontSize = 12.sp,
            lineHeight = 17.sp,
            color = Muted,
            maxLines = 4,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(13.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .clip(CircleShape)
                .background(if (existing) FillStrong.copy(alpha = 0.35f) else Ink)
                .then(
                    if (existing) Modifier else Modifier.clickable(onClick = onAdd)
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                if (existing) "On the shelf" else "Add ritual",
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium,
                color = if (existing) Muted else androidx.compose.ui.graphics.Color.White
            )
        }
    }
}

private fun scheduleLabel(days: List<Int>): String {
    if (days.size == 7) return "Daily"
    if (days.size == 5 && days.all { it in 1..5 }) return "Weekdays"
    if (days.size == 2 && days.contains(0) && days.contains(6)) return "Weekends"
    return com.ritual.habits.data.DOW_ORDER.filter { days.contains(it) }
        .joinToString("·") { com.ritual.habits.data.DAY_SHORT[it] }
}
