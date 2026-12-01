/* =========================================================
   Ritual — shared surfaces, controls & marks
   ========================================================= */
package com.ritual.habits.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ritual.habits.data.DAY_LETTERS
import com.ritual.habits.data.DOW_ORDER
import com.ritual.habits.data.HeatCell
import com.ritual.habits.data.HeatKind
import com.ritual.habits.data.Habit
import com.ritual.habits.data.Rate
import com.ritual.habits.data.StripCell
import com.ritual.habits.data.currentStreak
import com.ritual.habits.data.dayIndex
import com.ritual.habits.data.daysLabel
import com.ritual.habits.data.isDone
import com.ritual.habits.data.rateFor
import com.ritual.habits.data.weekStrip
import java.time.LocalDate

/* ---------------- Glass ---------------- */

@Composable
fun GlassPanel(
    modifier: Modifier = Modifier,
    shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(28.dp),
    tint: Color = Color.White,
    tintAlphaTop: Float = 0.82f,
    tintAlphaBottom: Float = 0.56f,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .shadow(
                elevation = 18.dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = 0.10f),
                spotColor = Color.Black.copy(alpha = 0.16f)
            )
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(tint.copy(alpha = tintAlphaTop), tint.copy(alpha = tintAlphaBottom))
                )
            )
            .border(
                width = 0.8.dp,
                brush = Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.92f), Color.White.copy(alpha = 0.30f))
                ),
                shape = shape
            )
            .padding(contentPadding),
        content = content
    )
}

/* ---------------- Type helpers ---------------- */

@Composable
fun Eyebrow(text: String, modifier: Modifier = Modifier, color: Color = Muted) {
    Text(
        text = text.uppercase(),
        modifier = modifier,
        style = MaterialThemeText.eyebrow,
        color = color
    )
}

private object MaterialThemeText {
    val eyebrow = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.8.sp
    )
}

@Composable
fun SectionHeader(title: String, modifier: Modifier = Modifier, trailing: String? = null) {
    Row(
        modifier = modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Eyebrow(title)
        Spacer(Modifier.weight(1f))
        if (trailing != null) {
            Text(trailing, style = androidx.compose.material3.MaterialTheme.typography.bodySmall, color = Muted)
        }
    }
}

@Composable
fun RowDivider(startInset: Dp = 0.dp) {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(start = startInset)
            .height(0.5.dp)
            .background(Sep)
    )
}

/* ---------------- Cards & buttons ---------------- */

@Composable
fun RitualCard(
    modifier: Modifier = Modifier,
    padding: Dp = 18.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 10.dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = 0.03f),
                spotColor = Color.Black.copy(alpha = 0.05f)
            )
            .clip(shape)
            .background(Card)
            .padding(padding),
        content = content
    )
}

@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val bg by animateColorAsState(
        targetValue = if (enabled) Accent else Accent.copy(alpha = 0.35f),
        animationSpec = tween(180),
        label = "primaryFill"
    )
    Box(
        modifier = modifier
            .height(50.dp)
            .clip(RoundedCornerShape(15.dp))
            .background(bg)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Box(
        modifier = modifier
            .height(50.dp)
            .clip(RoundedCornerShape(15.dp))
            .background(FillStrong)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = Ink.copy(alpha = if (enabled) 1f else 0.4f), fontSize = 16.sp, fontWeight = FontWeight.Medium)
    }
}

enum class ChipTone { Neutral, Accent, Danger }

@Composable
fun SmallButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tone: ChipTone = ChipTone.Neutral,
    icon: ImageVector? = null
) {
    val bg = when (tone) {
        ChipTone.Neutral -> FillStrong
        ChipTone.Accent -> AccentSoft
        ChipTone.Danger -> Danger.copy(alpha = 0.10f)
    }
    val fg = when (tone) {
        ChipTone.Neutral -> Ink
        ChipTone.Accent -> AccentDeep
        ChipTone.Danger -> Danger
    }
    Row(
        modifier = modifier
            .height(34.dp)
            .clip(CircleShape)
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (icon != null) Icon(icon, null, tint = fg, modifier = Modifier.size(15.dp))
        Text(text, color = fg, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun GlassIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 42.dp,
    tint: Color = Ink
) {
    GlassPanel(
        modifier = modifier.size(size),
        shape = CircleShape
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription, tint = tint, modifier = Modifier.size(size * 0.44f))
        }
    }
}

@Composable
fun NavCircle(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Box(
        modifier = modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(Card)
            .border(0.8.dp, Sep, CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            icon,
            contentDescription,
            tint = if (enabled) Ink.copy(alpha = 0.8f) else RuleStrong,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
fun EmptyCard(
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    RitualCard(modifier) {
        Text(title, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = Ink)
        Spacer(Modifier.height(6.dp))
        Text(message, fontSize = 15.sp, lineHeight = 22.sp, color = Muted)
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(14.dp))
            SmallButton(actionLabel, onAction, tone = ChipTone.Accent, icon = Icons.Rounded.Add)
        }
    }
}

/* ---------------- Habit marks ---------------- */

@Composable
fun CheckCircle(
    done: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 30.dp
) {
    val haptics = LocalHapticFeedback.current
    val fill by animateColorAsState(
        targetValue = if (done) Accent else Color.Transparent,
        animationSpec = tween(160),
        label = "checkFill"
    )
    val borderColor by animateColorAsState(
        targetValue = if (done) Accent else RuleStrong,
        animationSpec = tween(160),
        label = "checkBorder"
    )
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(fill)
            .border(1.6.dp, borderColor, CircleShape)
            .toggleable(
                value = done,
                role = Role.Checkbox,
                onValueChange = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onToggle()
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        if (done) {
            Icon(
                Icons.Rounded.Check,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(size * 0.55f)
            )
        }
    }
}

@Composable
fun HabitRow(
    habit: Habit,
    today: LocalDate,
    onToggle: () -> Unit,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier
) {
    val done = habit.isDone(today)
    val streak = habit.currentStreak(today)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onOpen)
            .padding(vertical = 13.dp, horizontal = 4.dp)
            .defaultMinSize(minHeight = 36.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CheckCircle(done = done, onToggle = onToggle)
        Spacer(Modifier.width(14.dp))
        Text(
            text = habit.name,
            modifier = Modifier.weight(1f),
            fontSize = 17.sp,
            lineHeight = 22.sp,
            fontWeight = FontWeight.Medium,
            color = if (done) Muted else Ink,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        if (streak > 0) {
            Spacer(Modifier.width(8.dp))
            Text(
                text = "${streak}d",
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = if (done) Muted.copy(alpha = 0.8f) else Muted
            )
        }
        Icon(
            Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = RuleStrong,
            modifier = Modifier.padding(start = 4.dp).size(18.dp)
        )
    }
}

@Composable
fun DayDots(days: List<Int>, size: Dp = 20.dp) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        DOW_ORDER.forEach { day ->
            val on = days.contains(day)
            Box(
                Modifier
                    .size(size)
                    .clip(CircleShape)
                    .background(if (on) AccentSoft else FillStrong),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    DAY_LETTERS[day],
                    fontSize = (size.value * 0.48f).sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (on) AccentDeep else Muted
                )
            }
        }
    }
}

@Composable
fun HabitCard(
    habit: Habit,
    today: LocalDate,
    onOpen: () -> Unit,
    onEdit: () -> Unit,
    onArchive: () -> Unit,
    onRestore: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val rate = habit.rateFor(today, 30)
    val streak = habit.currentStreak(today)

    RitualCard(modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onOpen),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    habit.name,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (habit.archived) Muted else Ink
                )
                if (habit.description.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        habit.description,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        color = Muted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Icon(
                Icons.Rounded.ChevronRight,
                null,
                tint = RuleStrong,
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            DayDots(habit.days)
            Spacer(Modifier.width(12.dp))
            Text(
                buildString {
                    append(daysLabel(habit))
                    if (streak > 0) append(" · ${streak}d")
                },
                modifier = Modifier.weight(1f),
                fontSize = 12.sp,
                color = Muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = androidx.compose.ui.text.style.TextAlign.End
            )
        }

        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = rate.pct?.let { "$it% kept · 30 days" } ?: "No scheduled days yet",
                fontSize = 13.sp,
                color = if (rate.pct == null) Muted else Ink.copy(alpha = 0.75f)
            )
            Spacer(Modifier.weight(1f))
            Text(
                if (habit.archived) "Archived" else "Active",
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = if (habit.archived) Muted else Accent
            )
        }

        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SmallButton("Edit", onEdit)
            if (habit.archived) {
                SmallButton("Restore", onRestore, tone = ChipTone.Accent)
                SmallButton("Delete", onDelete, tone = ChipTone.Danger)
            } else {
                SmallButton("Archive", onArchive)
            }
        }
    }
}

/* ---------------- Numbers ---------------- */

@Composable
fun Ring(
    pct: Int?,
    modifier: Modifier = Modifier,
    size: Dp = 92.dp
) {
    val target = (pct ?: 0) / 100f
    val progress by animateFloatAsState(
        targetValue = target,
        animationSpec = tween(700, easing = FastOutSlowInEasing),
        label = "ring"
    )
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = size.toPx() * 0.075f
            val inset = stroke / 2
            val arcSize = androidx.compose.ui.geometry.Size(this.size.width - stroke, this.size.height - stroke)
            drawArc(
                color = FillStrong,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = androidx.compose.ui.geometry.Offset(inset, inset),
                size = arcSize,
                style = androidx.compose.ui.graphics.drawscope.Stroke(stroke, cap = StrokeCap.Round)
            )
            if (progress > 0.001f) {
                drawArc(
                    brush = Brush.sweepGradient(listOf(Accent, Heat3, Accent)),
                    startAngle = -90f,
                    sweepAngle = 360f * progress.coerceIn(0f, 1f),
                    useCenter = false,
                    topLeft = androidx.compose.ui.geometry.Offset(inset, inset),
                    size = arcSize,
                    style = androidx.compose.ui.graphics.drawscope.Stroke(stroke, cap = StrokeCap.Round)
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                pct?.let { "$it%" } ?: "—",
                fontSize = 23.sp,
                fontWeight = FontWeight.Bold,
                color = Ink
            )
            Text("kept", fontSize = 10.sp, fontWeight = FontWeight.Medium, color = Muted)
        }
    }
}

@Composable
fun ProgressBar(
    pct: Int?,
    modifier: Modifier = Modifier,
    height: Dp = 5.dp,
    color: Color = Accent
) {
    val fraction by animateFloatAsState(
        targetValue = ((pct ?: 0) / 100f).coerceIn(0f, 1f),
        animationSpec = tween(600, easing = FastOutSlowInEasing),
        label = "bar"
    )
    Box(
        modifier
            .fillMaxWidth()
            .height(height)
            .clip(CircleShape)
            .background(FillStrong)
    ) {
        Box(
            Modifier
                .fillMaxWidth(fraction)
                .height(height)
                .clip(CircleShape)
                .background(color)
        )
    }
}

data class StatItem(val label: String, val value: String, val note: String? = null)

@Composable
fun StatTile(item: StatItem, modifier: Modifier = Modifier) {
    RitualCard(modifier, padding = 16.dp) {
        Eyebrow(item.label)
        Spacer(Modifier.height(8.dp))
        Text(item.value, fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Ink)
        if (item.note != null) {
            Spacer(Modifier.height(2.dp))
            Text(item.note, fontSize = 11.sp, color = Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun StatRow(items: List<StatItem>, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        items.forEach { item ->
            StatTile(item, Modifier.weight(1f))
        }
        if (items.size == 1) {
            Box(Modifier.weight(1f))
        }
    }
}

/* ---------------- Charts ---------------- */

private fun heatColor(cell: HeatCell): Color = when (cell.kind) {
    HeatKind.FUTURE -> Heat0.copy(alpha = 0.35f)
    HeatKind.OFF -> Heat0
    HeatKind.DONE -> Accent
    HeatKind.MISSED -> Heat2.copy(alpha = 0.75f)
    HeatKind.LEVEL -> when (cell.level) {
        4 -> Heat4
        3 -> Heat3
        2 -> Heat2
        1 -> Heat1
        else -> Heat0
    }
}

@Composable
fun Heatmap(
    cells: List<HeatCell>,
    modifier: Modifier = Modifier,
    contentDescription: String
) {
    Column(
        modifier
            .fillMaxWidth()
            .clearAndSetSemantics { this.contentDescription = contentDescription }
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            for (week in 0 until 12) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    for (day in 0 until 7) {
                        val cell = cells.getOrNull(week * 7 + day)
                        val color = cell?.let { heatColor(it) } ?: Heat0.copy(alpha = 0f)
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(3.5.dp))
                                .background(color)
                                .then(
                                    if (cell?.isToday == true) {
                                        Modifier.border(1.dp, Ink.copy(alpha = 0.55f), RoundedCornerShape(3.5.dp))
                                    } else Modifier
                                )
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun WeekBars(
    cells: List<com.ritual.habits.data.WeekDayCell>,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        cells.forEach { day ->
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    if (day.future) "—" else day.pct?.let { "$it" } ?: "—",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (day.isToday) Accent else Muted
                )
                Spacer(Modifier.height(5.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(FillStrong),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    if (!day.future) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height((64 * ((day.pct ?: 0) / 100f)).coerceAtLeast(3f).dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(if (day.isToday) Accent else Heat3.copy(alpha = 0.8f))
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    com.ritual.habits.data.DAY_SHORT[dayIndex(day.date)],
                    fontSize = 10.sp,
                    fontWeight = if (day.isToday) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (day.isToday) Accent else Muted
                )
            }
        }
    }
}

@Composable
fun MiniWeekStrip(habit: Habit, today: LocalDate, modifier: Modifier = Modifier) {
    val cells: List<StripCell> = weekStrip(habit, today)
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        cells.forEach { cell ->
            val color = when (cell.kind) {
                HeatKind.DONE -> Accent
                HeatKind.MISSED -> Heat2.copy(alpha = 0.8f)
                else -> Heat0
            }
            Box(
                Modifier
                    .height(16.dp)
                    .weight(1f)
                    .clip(RoundedCornerShape(2.5.dp))
                    .background(color)
            )
        }
    }
}

/* ---------------- Chips & filters ---------------- */

@Composable
fun FilterChip(
    label: String,
    count: Int?,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(if (selected) Ink else Card)
            .border(0.8.dp, if (selected) Color.Transparent else Sep, CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            label,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = if (selected) Color.White else Ink
        )
        if (count != null) {
            Text(
                count.toString(),
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (selected) Color.White.copy(alpha = 0.65f) else Muted
            )
        }
    }
}

@Composable
fun MoodChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(if (selected) Accent else Card)
            .border(0.8.dp, if (selected) Color.Transparent else Sep, CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 17.dp, vertical = 10.dp)
    ) {
        Text(
            label,
            fontSize = 14.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) Color.White else Ink.copy(alpha = 0.8f)
        )
    }
}

@Composable
fun RatingChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(13.dp))
            .background(if (selected) Accent else Fill)
            .border(0.8.dp, if (selected) Color.Transparent else Sep, RoundedCornerShape(13.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 11.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            fontSize = 14.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) Color.White else Ink.copy(alpha = 0.75f)
        )
    }
}

/* ---------------- Inputs ---------------- */

@Composable
fun FieldLabel(text: String, modifier: Modifier = Modifier, hint: String? = null) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Eyebrow(text)
        Spacer(Modifier.weight(1f))
        if (hint != null) {
            Text(hint, fontSize = 11.sp, color = Muted)
        }
    }
}

@Composable
fun RitualTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    minHeight: Dp = 50.dp,
    maxLength: Int? = null,
    singleLine: Boolean = true,
    style: TextStyle = TextStyle(fontSize = 16.sp, lineHeight = 24.sp, color = Ink),
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Done,
    onImeAction: (() -> Unit)? = null,
    textAlign: androidx.compose.ui.text.style.TextAlign = androidx.compose.ui.text.style.TextAlign.Start
) {
    BasicTextField(
        value = value,
        onValueChange = { next ->
            val clipped = if (maxLength != null) next.take(maxLength) else next
            onValueChange(clipped)
        },
        modifier = modifier.fillMaxWidth(),
        textStyle = style.copy(color = Ink, textAlign = textAlign),
        cursorBrush = androidx.compose.ui.graphics.SolidColor(Accent),
        singleLine = singleLine,
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Sentences,
            keyboardType = keyboardType,
            imeAction = imeAction
        ),
        keyboardActions = KeyboardActions(onDone = { onImeAction?.invoke() }),
        decorationBox = { inner ->
            Box(
                Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = minHeight)
                    .clip(RoundedCornerShape(14.dp))
                    .background(FillStrong)
                    .border(0.8.dp, Sep, RoundedCornerShape(14.dp))
                    .padding(horizontal = 14.dp, vertical = 13.dp)
            ) {
                if (value.isEmpty()) {
                    Text(placeholder, color = Muted.copy(alpha = 0.85f), style = style)
                }
                inner()
            }
        }
    )
}

/* ---------------- Tab bar ---------------- */

enum class TopTab(val label: String, val icon: ImageVector) {
    TODAY("Today", Icons.Rounded.WbSunny),
    HABITS("Habits", Icons.Rounded.Checklist),
    INSIGHTS("Insights", Icons.Rounded.BarChart),
    JOURNAL("Journal", Icons.Rounded.MenuBook),
    REVIEW("Review", Icons.Rounded.CalendarMonth)
}

@Composable
fun PillTabBar(
    selected: TopTab?,
    onSelect: (TopTab) -> Unit,
    modifier: Modifier = Modifier
) {
    GlassPanel(
        modifier = modifier.fillMaxWidth().height(66.dp),
        shape = CircleShape,
        tintAlphaTop = 0.99f,
        tintAlphaBottom = 0.97f,
        contentPadding = PaddingValues(7.dp)
    ) {
        Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
            TopTab.entries.forEach { tab ->
                val active = tab == selected
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(if (active) AccentSoft.copy(alpha = 0.85f) else Color.Transparent)
                        .clickable { onSelect(tab) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        tab.icon,
                        contentDescription = null,
                        tint = if (active) Accent else Muted,
                        modifier = Modifier.size(21.dp)
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        tab.label,
                        fontSize = 9.5.sp,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (active) AccentDeep else Muted
                    )
                }
            }
        }
    }
}

/* ---------------- Toast ---------------- */

@Composable
fun ToastView(
    message: String,
    actionLabel: String?,
    onAction: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .widthIn(max = 360.dp)
            .shadow(20.dp, CircleShape, ambientColor = Color.Black.copy(alpha = 0.25f), spotColor = Color.Black.copy(alpha = 0.3f))
            .clip(CircleShape)
            .background(Ink.copy(alpha = 0.94f))
            .padding(start = 18.dp, end = if (actionLabel != null) 8.dp else 18.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            message,
            modifier = Modifier.weight(1f, fill = false),
            color = Color.White,
            fontSize = 14.sp,
            lineHeight = 19.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        if (actionLabel != null) {
            Text(
                actionLabel,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onAction)
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                color = Color(0xFFFFB59D),
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

/* ---------------- Misc ---------------- */

@Composable
fun AddRowButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(Icons.Rounded.Add, null, tint = Accent, modifier = Modifier.size(17.dp))
        Spacer(Modifier.width(6.dp))
        Text(text, color = Accent, fontSize = 14.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun RateLine(rate: Rate, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        ProgressBar(rate.pct, Modifier.weight(1f))
        Spacer(Modifier.width(10.dp))
        Text(
            rate.pct?.let { "$it%" } ?: "—",
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = Muted
        )
    }
}
