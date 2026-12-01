/* =========================================================
   Ritual — app host, fixed chrome & overlays
   ========================================================= */
package com.ritual.habits.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ritual.habits.data.Habit
import com.ritual.habits.data.RitualState
import com.ritual.habits.data.RitualStore
import com.ritual.habits.data.SECTIONS
import com.ritual.habits.data.addDays
import com.ritual.habits.data.longDate
import com.ritual.habits.data.sectionLabel
import com.ritual.habits.data.seedState
import com.ritual.habits.data.shortDate
import com.ritual.habits.data.today
import com.ritual.habits.data.todayLine
import kotlinx.coroutines.delay
import org.json.JSONObject
import java.time.LocalDate

/* ---------------- Screens ---------------- */

sealed interface Screen {
    data object Today : Screen
    data object Habits : Screen
    data object Insights : Screen
    data object Journal : Screen
    data object Review : Screen
    data object Library : Screen
    data class Detail(val id: String) : Screen
}

/* ---------------- Host callbacks ---------------- */

data class ToastSpec(
    val message: String,
    val actionLabel: String? = null,
    val onAction: (() -> Unit)? = null,
    val id: Long = System.nanoTime()
)

data class ConfirmSpec(
    val title: String,
    val message: String,
    val confirmLabel: String = "Confirm",
    val danger: Boolean = true,
    val onConfirm: () -> Unit
)

data class EditorSpec(val habit: Habit?)

class Host(
    val state: RitualState,
    val today: LocalDate,
    val revision: Int,
    val journalDate: LocalDate,
    private val navigateFn: (Screen) -> Unit,
    val openDetail: (String) -> Unit,
    val openLibrary: () -> Unit,
    val openJournal: (LocalDate) -> Unit,
    val back: () -> Unit,
    val setJournalDate: (LocalDate) -> Unit,
    val commit: () -> Unit,
    private val toastFn: (String, String?, (() -> Unit)?) -> Unit,
    val confirm: (ConfirmSpec) -> Unit,
    val editHabit: (Habit?) -> Unit,
    val openSettings: () -> Unit
) {
    fun navigate(screen: Screen) = navigateFn(screen)

    fun notify(message: String, action: String? = null, onAction: (() -> Unit)? = null) =
        toastFn(message, action, onAction)
}

/* ---------------- App ---------------- */

@Composable
fun RitualApp() {
    val context = LocalContext.current
    val store = remember { RitualStore(context.applicationContext) }
    var state by remember { mutableStateOf(store.load(today())) }
    var todayDate by remember { mutableStateOf(today()) }
    var revision by remember { mutableIntStateOf(0) }
    var screen by remember { mutableStateOf<Screen>(Screen.Today) }
    var backTarget by remember { mutableStateOf<Screen>(Screen.Habits) }
    var journalDate by remember { mutableStateOf(todayDate) }
    var toast by remember { mutableStateOf<ToastSpec?>(null) }
    var confirm by remember { mutableStateOf<ConfirmSpec?>(null) }
    var editor by remember { mutableStateOf<EditorSpec?>(null) }
    var settingsOpen by remember { mutableStateOf(false) }
    var pendingExport by remember { mutableStateOf<String?>(null) }

    fun commit() {
        store.save(state)
        revision++
    }

    fun showToast(message: String, action: String? = null, onAction: (() -> Unit)? = null) {
        toast = ToastSpec(message, action, onAction)
    }

    fun applyDraft(original: Habit?, draft: HabitDraft) {
        if (original != null) {
            original.name = draft.name
            original.description = draft.description
            original.section = draft.section
            original.days = draft.days
            store.save(state)
            revision++
            showToast("Updated “${draft.name}”")
        } else {
            val created = Habit(
                id = "h-${System.currentTimeMillis()}-${(0..999).random()}",
                name = draft.name,
                description = draft.description,
                section = draft.section,
                days = draft.days,
                createdAt = todayDate
            )
            state.habits.add(created)
            store.save(state)
            revision++
            showToast("Added “${draft.name}”")
        }
    }

    /* ---------------- Backup ---------------- */

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        val payload = pendingExport
        pendingExport = null
        if (uri != null && payload != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { stream ->
                    stream.write(payload.toByteArray(Charsets.UTF_8))
                }
                showToast("Backup saved")
            } catch (err: Exception) {
                showToast("Couldn't save the backup")
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        try {
            val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                ?: error("Empty file")
            if (text.length > 5_000_000) error("File too large")
            val imported = store.fromJson(JSONObject(text))
            state = imported
            store.save(imported)
            revision++
            settingsOpen = false
            if (journalDate.isAfter(todayDate)) journalDate = todayDate
            screen = Screen.Today
            showToast("Backup imported")
        } catch (err: Exception) {
            showToast("That file couldn't be read")
        }
    }

    /* ---------------- Day rollover ---------------- */

    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000)
            val now = today()
            if (now != todayDate) {
                todayDate = now
                if (journalDate.isAfter(now)) journalDate = now
                revision++
            }
        }
    }

    LaunchedEffect(toast?.id) {
        val current = toast ?: return@LaunchedEffect
        delay(3700)
        if (toast?.id == current.id) toast = null
    }

    val host = Host(
        state = state,
        today = todayDate,
        revision = revision,
        journalDate = journalDate,
        navigateFn = { screen = it },
        openDetail = { id ->
            backTarget = screen
            screen = Screen.Detail(id)
        },
        openLibrary = {
            backTarget = Screen.Habits
            screen = Screen.Library
        },
        openJournal = { date ->
            journalDate = date
            screen = Screen.Journal
        },
        back = {
            screen = when (val current = screen) {
                is Screen.Detail -> backTarget
                Screen.Library -> Screen.Habits
                else -> Screen.Today
            }
        },
        setJournalDate = { journalDate = it },
        commit = ::commit,
        toastFn = ::showToast,
        confirm = { confirm = it },
        editHabit = { editor = EditorSpec(it) },
        openSettings = { settingsOpen = true }
    )

    fun switchTab(tab: TopTab) {
        screen = when (tab) {
            TopTab.TODAY -> Screen.Today
            TopTab.HABITS -> Screen.Habits
            TopTab.INSIGHTS -> Screen.Insights
            TopTab.JOURNAL -> Screen.Journal
            TopTab.REVIEW -> Screen.Review
        }
    }

    val activeTab = when (screen) {
        Screen.Today -> TopTab.TODAY
        Screen.Habits -> TopTab.HABITS
        Screen.Insights -> TopTab.INSIGHTS
        Screen.Journal -> TopTab.JOURNAL
        Screen.Review -> TopTab.REVIEW
        Screen.Library -> TopTab.HABITS
        is Screen.Detail -> null
    }

    val detailHabit = (screen as? Screen.Detail)?.let { detail ->
        state.habits.firstOrNull { it.id == detail.id }
    }

    BackHandler {
        when (val current = screen) {
            is Screen.Detail -> screen = backTarget
            Screen.Library -> screen = Screen.Habits
            Screen.Today -> (context.findActivity())?.finish()
            else -> screen = Screen.Today
        }
    }

    /* ---------------- Chrome ---------------- */

    var headerHeightPx by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val statusInsets = WindowInsets.statusBars.asPaddingValues()
    val navInsets = WindowInsets.navigationBars.asPaddingValues()
    val navBottom = navInsets.calculateBottomPadding()
    val measuredTop = if (headerHeightPx > 0) {
        with(density) { headerHeightPx.toDp() }
    } else {
        statusInsets.calculateTopPadding() + 133.dp
    }
    val topInset = measuredTop + 12.dp
    val bottomInset = navBottom + 108.dp

    val showBack = screen is Screen.Detail || screen == Screen.Library
    val title: String = when (screen) {
        Screen.Today -> "Today"
        Screen.Habits -> "Habits"
        Screen.Insights -> "Insights"
        Screen.Journal -> "Journal"
        Screen.Review -> "Review"
        Screen.Library -> "Ritual library"
        is Screen.Detail -> detailHabit?.name ?: "Ritual"
    }
    val subtitle: String = when (screen) {
        Screen.Today -> todayLine(todayDate)
        Screen.Habits -> "The things you return to."
        Screen.Insights -> "Twelve weeks, seen closely."
        Screen.Journal -> longDate(journalDate)
        Screen.Review -> "A week, made legible."
        Screen.Library -> "Starting points, not rules."
        is Screen.Detail -> detailHabit?.let { habit ->
            if (habit.description.isNotBlank()) habit.description
            else sectionLabel(habit.section) + " · since " + shortDate(habit.createdAt)
        } ?: "This ritual is no longer here."
    }

    Box(
        Modifier
            .fillMaxSize()
            .drawBehind {
                drawRect(PaperGradient)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Accent.copy(alpha = 0.065f), Color.Transparent),
                        center = Offset(size.width * 0.92f, size.height * 0.01f),
                        radius = size.width * 0.85f
                    ),
                    radius = size.width * 0.85f,
                    center = Offset(size.width * 0.92f, size.height * 0.01f)
                )
            }
    ) {
        Crossfade(
            targetState = screen,
            modifier = Modifier.fillMaxSize().imePadding(),
            animationSpec = tween(180),
            label = "screens"
        ) { target ->
            when (target) {
                Screen.Today -> TodayScreen(host, topInset, bottomInset)
                Screen.Habits -> HabitsScreen(host, topInset, bottomInset)
                Screen.Insights -> InsightsScreen(host, topInset, bottomInset)
                Screen.Journal -> JournalScreen(host, topInset, bottomInset)
                Screen.Review -> ReviewScreen(host, topInset, bottomInset)
                Screen.Library -> LibraryScreen(host, topInset, bottomInset)
                is Screen.Detail -> HabitDetailScreen(host, target.id, topInset, bottomInset)
            }
        }

        // Fixed big top bar — content scrolls beneath the glass.
        Column(
            Modifier
                .fillMaxWidth()
                .onSizeChanged { headerHeightPx = it.height }
                .drawBehind {
                    drawRect(
                        Brush.verticalGradient(
                            listOf(
                                Color(0xFFF8F6F3).copy(alpha = 0.97f),
                                Paper.copy(alpha = 0.87f)
                            )
                        )
                    )
                    drawLine(
                        color = Sep,
                        start = Offset(0f, size.height - 0.5f),
                        end = Offset(size.width, size.height - 0.5f),
                        strokeWidth = 1f
                    )
                }
                .statusBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(top = 6.dp, bottom = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().height(44.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (showBack) {
                    GlassIconButton(
                        icon = Icons.Rounded.ChevronLeft,
                        contentDescription = "Back",
                        onClick = host.back,
                        size = 40.dp
                    )
                }
                Spacer(Modifier.weight(1f))
                if (!showBack) {
                    GlassIconButton(
                        icon = Icons.Rounded.Settings,
                        contentDescription = "Settings",
                        onClick = host.openSettings,
                        size = 40.dp
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                title,
                fontSize = 34.sp,
                lineHeight = 40.sp,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                letterSpacing = (-0.8).sp,
                color = Ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(3.dp))
            Text(
                subtitle,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                color = Muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Floating pill navigation.
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = navBottom + 12.dp)
        ) {
            PillTabBar(selected = activeTab, onSelect = ::switchTab)
        }

        val currentToast = toast
        if (currentToast != null) {
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = navBottom + 92.dp),
                contentAlignment = Alignment.Center
            ) {
                ToastView(
                    message = currentToast.message,
                    actionLabel = currentToast.actionLabel,
                    onAction = {
                        toast = null
                        currentToast.onAction?.invoke()
                    }
                )
            }
        }
    }

    /* ---------------- Overlays ---------------- */

    confirm?.let { spec ->
        ConfirmDialog(
            spec = spec,
            onDismiss = { confirm = null },
            onConfirm = {
                confirm = null
                spec.onConfirm()
            }
        )
    }

    editor?.let { spec ->
        HabitEditorSheet(
            habit = spec.habit,
            onDismiss = { editor = null },
            onSave = { draft ->
                applyDraft(spec.habit, draft)
                editor = null
            }
        )
    }

    if (settingsOpen) {
        SettingsSheet(
            state = state,
            revision = revision,
            onDismiss = { settingsOpen = false },
            onExport = {
                pendingExport = store.exportJson(state)
                exportLauncher.launch("ritual-backup-${todayDate}.json")
            },
            onImport = {
                importLauncher.launch(arrayOf("application/json", "text/plain"))
            },
            onRestoreDemo = {
                settingsOpen = false
                confirm = ConfirmSpec(
                    title = "Restore the demo?",
                    message = "Your rituals, notes and reviews will be replaced with the original sample set.",
                    confirmLabel = "Restore demo",
                    onConfirm = {
                        state = seedState(todayDate)
                        store.save(state)
                        revision++
                        screen = Screen.Today
                        showToast("Demo ritual restored")
                    }
                )
            },
            onErase = {
                settingsOpen = false
                confirm = ConfirmSpec(
                    title = "Erase everything?",
                    message = "Every ritual, check-in, note and review on this device will be removed. This cannot be undone.",
                    confirmLabel = "Erase data",
                    onConfirm = {
                        state = com.ritual.habits.data.emptyState()
                        store.save(state)
                        revision++
                        screen = Screen.Today
                        showToast("All data erased")
                    }
                )
            }
        )
    }
}

private fun Context.findActivity(): Activity? {
    var current: Context = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return current as? Activity
}
