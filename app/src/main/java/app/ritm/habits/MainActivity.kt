package app.ritm.habits

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.content.Context
import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.glance.appwidget.updateAll
import app.ritm.habits.data.AppSettings
import app.ritm.habits.data.ThemeMode
import app.ritm.habits.reminders.Reminders
import app.ritm.habits.ui.SettingsScreen
import app.ritm.habits.widget.HabitsWidget
import app.ritm.habits.ui.DetailScreen
import app.ritm.habits.ui.EditorScreen
import app.ritm.habits.ui.HabitColors
import app.ritm.habits.ui.RitmTheme
import app.ritm.habits.ui.StatsScreen
import app.ritm.habits.ui.HomeScreen
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

class MainActivity : ComponentActivity() {

    // The app language is the one chosen in Settings (English by default), not the phone's.
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppSettings.localized(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val theme by settings.theme.collectAsStateWithLifecycle()
            val dark = when (theme) {
                ThemeMode.System -> isSystemInDarkTheme()
                ThemeMode.Light -> false
                ThemeMode.Dark -> true
            }
            // System bar icons follow the app theme, not the phone's.
            LaunchedEffect(dark) {
                val style = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }
            RitmTheme(dark) {
                RitmRoot(onLanguageChanged = {
                    // New resources for the activity; the widget and the notification channel follow too.
                    Reminders.createChannel(this)
                    (application as RitmApp).scope.launch { HabitsWidget().updateAll(applicationContext) }
                    recreate()
                })
            }
        }
    }
}

/**
 * Navigation without a library: two tabs (Journal, Stats) and, on top of them, the detail
 * of one activity, the editor or the settings. The back button closes the top screen.
 * Screens are kept as strings so they survive rotation.
 */
@Composable
private fun RitmRoot(onLanguageChanged: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val store = context.store
    val settings = context.settings
    val data by store.data.collectAsStateWithLifecycle()
    val theme by settings.theme.collectAsStateWithLifecycle()
    val language by settings.language.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    var today by rememberSaveable { mutableStateOf(LocalDate.now().toString()) }
    var selected by rememberSaveable { mutableStateOf(today) }
    // The month shown by the home calendar, "2026-12".
    var month by rememberSaveable { mutableStateOf(YearMonth.now().toString()) }
    var tab by rememberSaveable { mutableStateOf(TAB_TODAY) }
    // "" = no overlay; "detail:<id>", "edit:<id>" or "new".
    var overlay by rememberSaveable { mutableStateOf("") }
    // The detail screen the editor was opened from, to return to it.
    var editorReturn by rememberSaveable { mutableStateOf("") }

    // A new day while the app was in the background: move "today" along.
    LifecycleResumeEffect(Unit) {
        val now = LocalDate.now().toString()
        if (now != today) {
            if (selected == today) {
                selected = now
                month = YearMonth.from(LocalDate.parse(now)).toString()
            }
            today = now
        }
        onPauseOrDispose { }
    }
    val todayDate = LocalDate.parse(today)

    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    fun requestNotifications() {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    fun openEditor(target: String) {
        editorReturn = overlay
        overlay = target
    }

    BackHandler(enabled = overlay.isNotEmpty() || tab != TAB_TODAY) {
        when {
            overlay.startsWith("edit:") || overlay == "new" -> overlay = editorReturn.also { editorReturn = "" }
            overlay.isNotEmpty() -> overlay = ""
            else -> tab = TAB_TODAY
        }
    }

    Scaffold(
        bottomBar = {
            if (overlay.isEmpty()) {
                NavigationBar {
                    NavigationBarItem(
                        selected = tab == TAB_TODAY,
                        onClick = { tab = TAB_TODAY },
                        icon = { Icon(painterResource(R.drawable.ic_today), null) },
                        label = { Text(stringResource(R.string.journal)) },
                    )
                    NavigationBarItem(
                        selected = tab == TAB_STATS,
                        onClick = { tab = TAB_STATS },
                        icon = { Icon(painterResource(R.drawable.ic_stats), null) },
                        label = { Text(stringResource(R.string.stats)) },
                    )
                }
            }
        },
        floatingActionButton = {
            if (overlay.isEmpty() && tab == TAB_TODAY && data.habits.isNotEmpty()) {
                FloatingActionButton(
                    onClick = { openEditor("new") },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ) {
                    Icon(painterResource(R.drawable.ic_add), stringResource(R.string.new_habit))
                }
            }
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        AnimatedContent(
            targetState = if (overlay.isEmpty()) "tab:$tab" else overlay,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            modifier = Modifier.fillMaxSize(),
            label = "screen",
        ) { screen ->
            when {
                screen == "tab:$TAB_TODAY" -> HomeScreen(
                    data = data,
                    today = todayDate,
                    selected = LocalDate.parse(selected),
                    month = YearMonth.parse(month),
                    onSelect = { selected = it.toString() },
                    onMonthChange = { month = it.toString() },
                    onToggle = { habit, date -> scope.launch { store.toggle(habit.id, date) } },
                    onOpen = { overlay = "detail:${it.id}" },
                    onAdd = { openEditor("new") },
                    onSettings = { overlay = SETTINGS },
                    contentPadding = padding,
                )
                screen == "tab:$TAB_STATS" -> StatsScreen(
                    data = data,
                    today = todayDate,
                    onOpen = { overlay = "detail:${it.id}" },
                    onSettings = { overlay = SETTINGS },
                    contentPadding = padding,
                )
                screen == SETTINGS -> SettingsScreen(
                    theme = theme,
                    language = language,
                    onTheme = settings::setTheme,
                    onLanguage = {
                        if (it != language) {
                            settings.setLanguage(it)
                            onLanguageChanged()
                        }
                    },
                    onBack = { overlay = "" },
                    contentPadding = padding,
                )
                screen.startsWith("detail:") -> {
                    val habit = data.habit(screen.removePrefix("detail:"))
                    if (habit == null) {
                        // Deleted: nothing to show.
                        LaunchedEffect(screen) { overlay = "" }
                    } else {
                        DetailScreen(
                            habit = habit,
                            data = data,
                            today = todayDate,
                            onToggle = { date -> scope.launch { store.toggle(habit.id, date) } },
                            onEdit = { openEditor("edit:${habit.id}") },
                            onDelete = {
                                overlay = ""
                                scope.launch { store.delete(habit.id) }
                            },
                            onBack = { overlay = "" },
                            contentPadding = padding,
                        )
                    }
                }
                else -> {
                    val habit = if (screen.startsWith("edit:")) data.habit(screen.removePrefix("edit:")) else null
                    EditorScreen(
                        habit = habit,
                        newHabitColor = data.habits.size % HabitColors.size,
                        today = todayDate,
                        onSave = { saved ->
                            scope.launch { store.save(saved) }
                            overlay = editorReturn.also { editorReturn = "" }
                        },
                        onBack = { overlay = editorReturn.also { editorReturn = "" } },
                        onRequestNotifications = ::requestNotifications,
                        contentPadding = padding,
                    )
                }
            }
        }
    }
}

private const val TAB_TODAY = "today"
private const val TAB_STATS = "stats"
private const val SETTINGS = "settings"
