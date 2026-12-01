/* =========================================================
   Ritual — sheets, dialogs & the habit editor
   ========================================================= */
package com.ritual.habits.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.ritual.habits.data.ALL_DAYS
import com.ritual.habits.data.DAY_LETTERS
import com.ritual.habits.data.DAY_NAMES
import com.ritual.habits.data.DAY_SHORT
import com.ritual.habits.data.DOW_ORDER
import com.ritual.habits.data.Habit
import com.ritual.habits.data.MOODS
import com.ritual.habits.data.RitualState
import com.ritual.habits.data.SECTIONS
import com.ritual.habits.data.currentStreak
import com.ritual.habits.data.isDone
import com.ritual.habits.data.rateFor
import com.ritual.habits.data.totalCheckIns
import java.time.LocalDate

data class HabitDraft(
    val name: String,
    val description: String,
    val section: String,
    val days: List<Int>
)

/* ---------------- Habit editor ---------------- */

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HabitEditorSheet(
    habit: Habit?,
    onDismiss: () -> Unit,
    onSave: (HabitDraft) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember { mutableStateOf(habit?.name ?: "") }
    var description by remember { mutableStateOf(habit?.description ?: "") }
    var section by remember { mutableStateOf(habit?.section ?: "anytime") }
    var days by remember { mutableStateOf((habit?.days ?: ALL_DAYS).toSet()) }
    var error by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Card,
        contentColor = Ink,
        tonalElevation = 0.dp,
        scrimColor = Color.Black.copy(alpha = 0.32f),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = { SheetGrabber() }
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 22.dp)
                .padding(top = 6.dp, bottom = 28.dp)
        ) {
            Row(verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    Text(
                        if (habit == null) "Shape a ritual" else "Refine the ritual",
                        fontSize = 24.sp,
                        lineHeight = 30.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.4).sp,
                        color = Ink
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Small, specific, and kind enough to repeat.",
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        color = Muted
                    )
                }
                SheetCloseButton(onDismiss)
            }

            Spacer(Modifier.height(22.dp))
            FieldLabel("Name", hint = "Required")
            Spacer(Modifier.height(8.dp))
            RitualTextField(
                value = name,
                onValueChange = { name = it; error = null },
                placeholder = "Read ten pages",
                maxLength = 64
            )

            Spacer(Modifier.height(18.dp))
            FieldLabel("Why it matters", hint = "Optional")
            Spacer(Modifier.height(8.dp))
            RitualTextField(
                value = description,
                onValueChange = { description = it },
                placeholder = "The reason under the habit…",
                minHeight = 64.dp,
                maxLength = 160,
                singleLine = false
            )

            Spacer(Modifier.height(18.dp))
            FieldLabel("When in the day")
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SECTIONS.forEach { def ->
                    RatingChip(
                        label = def.label,
                        selected = section == def.id,
                        onClick = { section = def.id },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(Modifier.height(18.dp))
            FieldLabel("Repeat on", hint = daySummary(days))
            Spacer(Modifier.height(10.dp))
            DayToggles(days = days, onToggle = { day ->
                days = if (days.contains(day)) days - day else days + day
                error = null
            })

            if (error != null) {
                Spacer(Modifier.height(12.dp))
                Text(error!!, color = Danger, fontSize = 13.sp, lineHeight = 18.sp)
            }

            Spacer(Modifier.height(26.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SecondaryButton("Cancel", onDismiss, Modifier.weight(1f))
                PrimaryButton(
                    text = if (habit == null) "Add ritual" else "Save changes",
                    onClick = {
                        val cleanName = name.trim().replace(Regex("\\s+"), " ")
                        val cleanDays = DOW_ORDER.filter { days.contains(it) }
                        when {
                            cleanName.isEmpty() -> error = "Give the ritual a name."
                            cleanDays.isEmpty() -> error = "Choose at least one day."
                            else -> onSave(
                                HabitDraft(
                                    name = cleanName,
                                    description = description.trim(),
                                    section = section,
                                    days = cleanDays
                                )
                            )
                        }
                    },
                    modifier = Modifier.weight(1.5f)
                )
            }
        }
    }
}

private fun daySummary(days: Set<Int>): String = when {
    days.size == 7 -> "Every day"
    days.size == 5 && days.all { it in 1..5 } -> "Weekdays"
    days.size == 2 && days.contains(0) && days.contains(6) -> "Weekends"
    days.isEmpty() -> "No days"
    else -> "${days.size} days"
}

@Composable
private fun DayToggles(days: Set<Int>, onToggle: (Int) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        DOW_ORDER.forEach { day ->
            val on = days.contains(day)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .aspectRatio(1f)
                    .clip(CircleShape)
                    .background(if (on) Ink else Fill)
                    .border(0.8.dp, if (on) Color.Transparent else Sep, CircleShape)
                    .toggleable(
                        value = on,
                        role = Role.Checkbox,
                        onValueChange = { onToggle(day) }
                    )
                    .semantics { contentDescription = DAY_NAMES[day] },
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        DAY_LETTERS[day],
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (on) Color.White else Ink.copy(alpha = 0.7f)
                    )
                    Text(
                        DAY_SHORT[day],
                        fontSize = 7.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (on) Color.White.copy(alpha = 0.65f) else Muted
                    )
                }
            }
        }
    }
}

/* ---------------- Settings ---------------- */

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    state: RitualState,
    revision: Int,
    onDismiss: () -> Unit,
    onExport: () -> Unit,
    onImport: () -> Unit,
    onRestoreDemo: () -> Unit,
    onErase: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val checkIns = totalCheckIns(state.habits)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Card,
        contentColor = Ink,
        tonalElevation = 0.dp,
        scrimColor = Color.Black.copy(alpha = 0.32f),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = { SheetGrabber() }
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 22.dp)
                .padding(top = 6.dp, bottom = 28.dp)
        ) {
            Row(verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "Settings",
                        fontSize = 24.sp,
                        lineHeight = 30.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.4).sp,
                        color = Ink
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Everything lives quietly on this device.",
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        color = Muted
                    )
                }
                SheetCloseButton(onDismiss)
            }

            Spacer(Modifier.height(22.dp))
            SectionHeader("Your data")
            Spacer(Modifier.height(10.dp))
            RitualCard(padding = 16.dp) {
                SettingLine("Rituals", "${state.habits.size}")
                RowDivider(startInset = 0.dp)
                SettingLine("Check-ins", "$checkIns")
                RowDivider(startInset = 0.dp)
                SettingLine("Journal days", "${state.journal.size}")
                RowDivider(startInset = 0.dp)
                SettingLine("Weeks reviewed", "${state.reviews.size}")
            }

            Spacer(Modifier.height(20.dp))
            SectionHeader("Backup")
            Spacer(Modifier.height(10.dp))
            RitualCard(padding = 16.dp) {
                Text(
                    "A readable JSON file with every ritual, check-in, note and review.",
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    color = Muted
                )
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PrimaryButton("Export JSON", onExport, Modifier.weight(1f))
                    SecondaryButton("Import JSON", onImport, Modifier.weight(1f))
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    "Backups from the classic Ritual build can be imported here too.",
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    color = Muted
                )
            }

            Spacer(Modifier.height(20.dp))
            SectionHeader("The sample data")
            Spacer(Modifier.height(10.dp))
            RitualCard(padding = 16.dp) {
                Text(
                    "Start over with the original six rituals, or clear the page completely.",
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    color = Muted
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SmallButton("Restore demo", onRestoreDemo, tone = ChipTone.Accent)
                    SmallButton("Erase everything", onErase, tone = ChipTone.Danger)
                }
            }

            Spacer(Modifier.height(22.dp))
            Text(
                "Ritual 1.1.0 · offline, private, yours.",
                modifier = Modifier.fillMaxWidth(),
                fontSize = 12.sp,
                color = Muted,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun SettingLine(label: String, value: String) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, fontSize = 15.sp, color = Ink)
        Spacer(Modifier.weight(1f))
        Text(value, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Muted)
    }
}

/* ---------------- Confirm dialog ---------------- */

@Composable
fun ConfirmDialog(
    spec: ConfirmSpec,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .padding(28.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(
                Modifier
                    .widthIn(max = 380.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(Card)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .padding(22.dp)
            ) {
                Text(
                    spec.title,
                    fontSize = 19.sp,
                    lineHeight = 25.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Ink
                )
                Spacer(Modifier.height(8.dp))
                Text(spec.message, fontSize = 14.sp, lineHeight = 21.sp, color = Muted)
                Spacer(Modifier.height(20.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SecondaryButton("Cancel", onDismiss, Modifier.weight(1f))
                    Box(
                        Modifier
                            .weight(1f)
                            .height(50.dp)
                            .clip(RoundedCornerShape(15.dp))
                            .background(if (spec.danger) Danger else Accent)
                            .clickable(onClick = onConfirm),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            spec.confirmLabel,
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}

/* ---------------- Shared bits ---------------- */

@Composable
fun SheetGrabber() {
    Box(Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 8.dp), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .width(38.dp)
                .height(5.dp)
                .clip(CircleShape)
                .background(RuleStrong.copy(alpha = 0.55f))
        )
    }
}

@Composable
private fun SheetCloseButton(onDismiss: () -> Unit) {
    Box(
        Modifier
            .padding(top = 2.dp)
            .size(34.dp)
            .clip(CircleShape)
            .background(FillStrong)
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            Icons.Rounded.Close,
            contentDescription = "Close",
            tint = Muted,
            modifier = Modifier.size(17.dp)
        )
    }
}
