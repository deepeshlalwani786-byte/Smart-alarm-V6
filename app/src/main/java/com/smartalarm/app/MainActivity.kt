package com.smartalarm.app

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EventNote
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.EventNote
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.smartalarm.app.data.AlarmEntity
import com.smartalarm.app.data.AppPreferencesStore
import com.smartalarm.app.data.CategoryEntity
import com.smartalarm.app.data.RecurrenceType
import com.smartalarm.app.ui.ActionableEmptyState
import com.smartalarm.app.ui.AlarmEditorDialog
import com.smartalarm.app.ui.AlarmListMode
import com.smartalarm.app.ui.AlarmViewModel
import com.smartalarm.app.ui.CalendarViewScreen
import com.smartalarm.app.ui.ChecklistScreen
import com.smartalarm.app.ui.EventsScreen
import com.smartalarm.app.ui.GalarmBlue
import com.smartalarm.app.ui.GalarmCanvasBg
import com.smartalarm.app.ui.GalarmCardWhite
import com.smartalarm.app.ui.GalarmCoralAccent
import com.smartalarm.app.ui.GalarmDividerColor
import com.smartalarm.app.ui.GalarmPrimaryContainer
import com.smartalarm.app.ui.GalarmTextPrimary
import com.smartalarm.app.ui.GalarmTextSecondary
import com.smartalarm.app.ui.HapticsHelper
import com.smartalarm.app.ui.LocalUserSettings
import com.smartalarm.app.ui.MissedAlarmsScreen
import com.smartalarm.app.ui.SettingsScreen
import com.smartalarm.app.ui.SmartAlarmTheme
import com.smartalarm.app.ui.TimerStopwatchScreen
import com.smartalarm.app.ui.WaterReminderScreen
import com.smartalarm.app.ui.categoryAccentColor
import kotlinx.coroutines.launch
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)
        val initialTab = intent?.getIntExtra("OPEN_TAB", 0) ?: 0
        val openMissed = intent?.getBooleanExtra("OPEN_MISSED", false) ?: false
        setContent {
            val settings by AppPreferencesStore.observe(applicationContext).collectAsState()
            SmartAlarmTheme(settings = settings) {
                SmartAlarmApp(initialTab = initialTab, initialOpenMissed = openMissed)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmartAlarmApp(
    initialTab: Int = 0,
    initialOpenMissed: Boolean = false,
    vm: AlarmViewModel = viewModel()
) {
    val scope = rememberCoroutineScope()
    val view = LocalView.current
    val settings by vm.settings.collectAsState()
    val allAlarms by vm.allAlarms.collectAsState()
    val categories by vm.categories.collectAsState()
    val checklist by vm.checklistItems.collectAsState()
    val selectedCalendarDate by vm.selectedCalendarDate.collectAsState()
    val calendarDateAlarms by vm.calendarDateAlarms.collectAsState()
    val missedAlarms by vm.missedAlarms.collectAsState()
    val unreadMissedCount by vm.unreadMissedCount.collectAsState()

    // 5 Bottom Tabs: 0 = Alarms, 1 = Events, 2 = Water, 3 = Timer, 4 = Tasks
    var currentNavTab by remember { mutableIntStateOf(initialTab.coerceIn(0, 4)) }
    var activeListMode by remember { mutableStateOf<AlarmListMode?>(null) }
    var showCalendarScreen by remember { mutableStateOf(false) }
    var showMissedScreen by remember { mutableStateOf(initialOpenMissed) }
    var showSettingsScreen by remember { mutableStateOf(false) }
    var searchActive by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    var editingAlarm by remember { mutableStateOf<AlarmEntity?>(null) }
    var editorInitialDateIso by remember { mutableStateOf<String?>(null) }
    var editorInitialCategory by remember { mutableStateOf<String?>(null) }
    var showEditor by remember { mutableStateOf(false) }

    var showNewCategoryDialog by remember { mutableStateOf(false) }
    var newCategoryName by remember { mutableStateOf("") }

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {}

    LaunchedEffect(Unit) {
        val perms = mutableListOf(Manifest.permission.RECORD_AUDIO)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            perms.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        permLauncher.launch(perms.toTypedArray())
    }

    if (showSettingsScreen) {
        BackHandler { showSettingsScreen = false }
    } else if (showMissedScreen) {
        BackHandler { showMissedScreen = false }
    } else if (showCalendarScreen) {
        BackHandler { showCalendarScreen = false }
    } else if (activeListMode != null && currentNavTab == 0) {
        BackHandler {
            activeListMode = null
            searchActive = false
            searchQuery = ""
        }
    }

    if (showEditor) {
        AlarmEditorDialog(
            initialAlarm = editingAlarm,
            initialDateIso = editorInitialDateIso,
            initialCategoryName = editorInitialCategory,
            settings = settings,
            categories = categories,
            onAddCategory = vm::addCategory,
            onCopyPhoto = vm::copyPhotoToInternalStorage,
            onDismiss = {
                showEditor = false
                editingAlarm = null
                editorInitialDateIso = null
                editorInitialCategory = null
            },
            onSave = { saved, volumeOverride ->
                vm.saveAlarm(saved, volumeOverride)
                showEditor = false
                editingAlarm = null
                editorInitialDateIso = null
                editorInitialCategory = null
            }
        )
        return
    }

    val topBarTitle = when {
        showSettingsScreen -> "Settings"
        showMissedScreen -> "Missed Alarms"
        showCalendarScreen -> "Calendar View"
        currentNavTab == 1 -> "Events"
        currentNavTab == 2 -> "Drink Water Reminder"
        currentNavTab == 3 -> "Timer & Stopwatch"
        currentNavTab == 4 -> "Quick Tasks"
        activeListMode != null -> activeListMode!!.title
        else -> "SmartAlarm"
    }

    Scaffold(
        containerColor = GalarmCanvasBg,
        topBar = {
            TopAppBar(
                title = {
                    if (searchActive) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Search alarms...", color = Color.White.copy(alpha = 0.8f)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        Text(
                            text = topBarTitle,
                            color = Color.White,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                },
                navigationIcon = {
                    if (showSettingsScreen || showMissedScreen || showCalendarScreen || (currentNavTab == 0 && activeListMode != null)) {
                        IconButton(
                            onClick = {
                                HapticsHelper.tick(view, settings.hapticsEnabled)
                                showSettingsScreen = false
                                showMissedScreen = false
                                showCalendarScreen = false
                                activeListMode = null
                                searchActive = false
                                searchQuery = ""
                            },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = Color.White
                            )
                        }
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            HapticsHelper.click(view, settings.hapticsEnabled)
                            showSettingsScreen = false
                            showMissedScreen = false
                            showCalendarScreen = !showCalendarScreen
                            searchActive = false
                        },
                        modifier = Modifier.size(44.dp)
                    ) {
                        Icon(
                            Icons.Default.CalendarMonth,
                            contentDescription = "Calendar View",
                            tint = Color.White
                        )
                    }

                    IconButton(
                        onClick = {
                            HapticsHelper.click(view, settings.hapticsEnabled)
                            showSettingsScreen = false
                            showCalendarScreen = false
                            showMissedScreen = !showMissedScreen
                            searchActive = false
                        },
                        modifier = Modifier.size(44.dp)
                    ) {
                        BadgedBox(
                            badge = {
                                if (unreadMissedCount > 0) {
                                    Badge(
                                        containerColor = GalarmCoralAccent,
                                        contentColor = Color.White
                                    ) {
                                        Text(unreadMissedCount.toString(), fontSize = 10.sp)
                                    }
                                }
                            }
                        ) {
                            Icon(
                                Icons.Default.Notifications,
                                contentDescription = "Missed Alarms Log",
                                tint = Color.White
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            HapticsHelper.click(view, settings.hapticsEnabled)
                            showCalendarScreen = false
                            showMissedScreen = false
                            showSettingsScreen = !showSettingsScreen
                            searchActive = false
                        },
                        modifier = Modifier.size(44.dp)
                    ) {
                        Icon(
                            Icons.Default.Settings,
                            contentDescription = "Settings",
                            tint = Color.White
                        )
                    }

                    if (!showSettingsScreen && !showMissedScreen && !showCalendarScreen && currentNavTab == 0) {
                        IconButton(
                            onClick = {
                                HapticsHelper.tick(view, settings.hapticsEnabled)
                                if (searchActive) {
                                    searchActive = false
                                    searchQuery = ""
                                } else {
                                    searchActive = true
                                    if (activeListMode == null) activeListMode = AlarmListMode.All
                                }
                            },
                            modifier = Modifier.size(44.dp)
                        ) {
                            Icon(
                                if (searchActive) Icons.Default.Close else Icons.Default.Search,
                                contentDescription = "Search",
                                tint = Color.White
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = GalarmBlue,
                    titleContentColor = Color.White
                )
            )
        },
        floatingActionButton = {
            if (!showSettingsScreen && !showMissedScreen && (showCalendarScreen || currentNavTab == 0)) {
                FloatingActionButton(
                    onClick = {
                        HapticsHelper.click(view, settings.hapticsEnabled)
                        editingAlarm = null
                        editorInitialDateIso = if (showCalendarScreen) {
                            selectedCalendarDate.toString()
                        } else null
                        // Auto-select category when creating from inside a category view!
                        editorInitialCategory = (activeListMode as? AlarmListMode.Category)?.name
                        showEditor = true
                    },
                    containerColor = GalarmBlue,
                    contentColor = Color.White,
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Create Alarm", modifier = Modifier.size(28.dp))
                }
            }
        },
        bottomBar = {
            NavigationBar(containerColor = GalarmCardWhite) {
                val noOverlay = !showSettingsScreen && !showMissedScreen && !showCalendarScreen
                val alarmsSelected = noOverlay && currentNavTab == 0
                val eventsSelected = noOverlay && currentNavTab == 1
                val waterSelected = noOverlay && currentNavTab == 2
                val timerSelected = noOverlay && currentNavTab == 3
                val tasksSelected = noOverlay && currentNavTab == 4

                NavigationBarItem(
                    selected = alarmsSelected,
                    onClick = {
                        HapticsHelper.tick(view, settings.hapticsEnabled)
                        showSettingsScreen = false
                        showMissedScreen = false
                        showCalendarScreen = false
                        currentNavTab = 0
                        searchActive = false
                        searchQuery = ""
                    },
                    icon = { Icon(if (alarmsSelected) Icons.Filled.Alarm else Icons.Outlined.Alarm, contentDescription = "Alarms") },
                    label = { Text("Alarms", maxLines = 1, fontSize = 11.sp) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = GalarmBlue,
                        selectedTextColor = GalarmBlue,
                        indicatorColor = GalarmPrimaryContainer
                    )
                )
                NavigationBarItem(
                    selected = eventsSelected,
                    onClick = {
                        HapticsHelper.tick(view, settings.hapticsEnabled)
                        showSettingsScreen = false
                        showMissedScreen = false
                        showCalendarScreen = false
                        currentNavTab = 1
                        activeListMode = null
                        searchActive = false
                    },
                    icon = { Icon(if (eventsSelected) Icons.Filled.EventNote else Icons.Outlined.EventNote, contentDescription = "Events") },
                    label = { Text("Events", maxLines = 1, fontSize = 11.sp) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = GalarmBlue,
                        selectedTextColor = GalarmBlue,
                        indicatorColor = GalarmPrimaryContainer
                    )
                )
                NavigationBarItem(
                    selected = waterSelected,
                    onClick = {
                        HapticsHelper.tick(view, settings.hapticsEnabled)
                        showSettingsScreen = false
                        showMissedScreen = false
                        showCalendarScreen = false
                        currentNavTab = 2
                        activeListMode = null
                        searchActive = false
                    },
                    icon = { Icon(if (waterSelected) Icons.Filled.WaterDrop else Icons.Outlined.WaterDrop, contentDescription = "Water") },
                    label = { Text("Water", maxLines = 1, fontSize = 11.sp) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = GalarmBlue,
                        selectedTextColor = GalarmBlue,
                        indicatorColor = GalarmPrimaryContainer
                    )
                )
                NavigationBarItem(
                    selected = timerSelected,
                    onClick = {
                        HapticsHelper.tick(view, settings.hapticsEnabled)
                        showSettingsScreen = false
                        showMissedScreen = false
                        showCalendarScreen = false
                        currentNavTab = 3
                        activeListMode = null
                        searchActive = false
                    },
                    icon = { Icon(if (timerSelected) Icons.Filled.Timer else Icons.Outlined.Timer, contentDescription = "Timer") },
                    label = { Text("Timer", maxLines = 1, fontSize = 11.sp) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = GalarmBlue,
                        selectedTextColor = GalarmBlue,
                        indicatorColor = GalarmPrimaryContainer
                    )
                )
                NavigationBarItem(
                    selected = tasksSelected,
                    onClick = {
                        HapticsHelper.tick(view, settings.hapticsEnabled)
                        showSettingsScreen = false
                        showMissedScreen = false
                        showCalendarScreen = false
                        currentNavTab = 4
                        activeListMode = null
                        searchActive = false
                    },
                    icon = { Icon(if (tasksSelected) Icons.Filled.Checklist else Icons.Outlined.Checklist, contentDescription = "Tasks") },
                    label = { Text("Tasks", maxLines = 1, fontSize = 11.sp) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = GalarmBlue,
                        selectedTextColor = GalarmBlue,
                        indicatorColor = GalarmPrimaryContainer
                    )
                )
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
        ) {
            when {
                showSettingsScreen -> {
                    SettingsScreen(
                        settings = settings,
                        categories = categories
                    )
                }
                showMissedScreen -> {
                    MissedAlarmsScreen(
                        missedAlarms = missedAlarms,
                        onMarkAllRead = vm::markAllMissedRead,
                        onRescheduleAlarm = { alarmId ->
                            scope.launch {
                                val found = vm.findAlarmById(alarmId)
                                if (found != null) {
                                    editingAlarm = found
                                    editorInitialCategory = found.categoryName
                                    showEditor = true
                                }
                            }
                        },
                        onDeleteItem = vm::deleteMissedAlarm,
                        onClearAll = vm::clearAllMissedAlarms
                    )
                }
                showCalendarScreen -> {
                    CalendarViewScreen(
                        allAlarms = allAlarms,
                        selectedDate = selectedCalendarDate,
                        alarmsForSelectedDate = calendarDateAlarms,
                        onSelectDate = vm::selectCalendarDate,
                        onCreateForDate = { pickedDate ->
                            editingAlarm = null
                            editorInitialDateIso = pickedDate.toString()
                            editorInitialCategory = null
                            showEditor = true
                        },
                        onEditAlarm = {
                            editingAlarm = it
                            editorInitialCategory = it.categoryName
                            showEditor = true
                        },
                        onToggleAlarm = vm::toggleAlarmEnabled
                    )
                }
                currentNavTab == 0 -> {
                    val mode = activeListMode
                    if (mode == null) {
                        GalarmDashboardHome(
                            allAlarms = allAlarms,
                            missedCount = missedAlarms.size,
                            categories = categories,
                            onOpenListMode = {
                                HapticsHelper.click(view, settings.hapticsEnabled)
                                activeListMode = it
                            },
                            onOpenMissed = {
                                HapticsHelper.click(view, settings.hapticsEnabled)
                                showMissedScreen = true
                            },
                            onCreateAlarm = {
                                editingAlarm = null
                                editorInitialDateIso = null
                                editorInitialCategory = null
                                showEditor = true
                            },
                            onEditAlarm = {
                                editingAlarm = it
                                editorInitialCategory = it.categoryName
                                showEditor = true
                            },
                            onToggleAlarm = { alarm, enabled ->
                                HapticsHelper.tick(view, settings.hapticsEnabled)
                                vm.toggleAlarmEnabled(alarm, enabled)
                            },
                            onAddCategoryClick = { showNewCategoryDialog = true }
                        )
                    } else {
                        val list = remember(allAlarms, mode, searchQuery) {
                            vm.filterAlarmsForMode(allAlarms, mode, searchQuery)
                        }
                        AlarmListDetailScreen(
                            mode = mode,
                            alarms = list,
                            onCreateAlarm = {
                                editingAlarm = null
                                editorInitialDateIso = null
                                editorInitialCategory = (mode as? AlarmListMode.Category)?.name
                                showEditor = true
                            },
                            onEditAlarm = {
                                editingAlarm = it
                                editorInitialCategory = it.categoryName
                                showEditor = true
                            },
                            onToggleEnabled = { alarm, enabled ->
                                HapticsHelper.tick(view, settings.hapticsEnabled)
                                vm.toggleAlarmEnabled(alarm, enabled)
                            },
                            onToggleSkip = { alarm ->
                                HapticsHelper.tick(view, settings.hapticsEnabled)
                                vm.toggleSkipNextOccurrence(alarm)
                            },
                            onDelete = { alarm ->
                                HapticsHelper.reject(view, settings.hapticsEnabled)
                                vm.deleteAlarm(alarm)
                            }
                        )
                    }
                }
                currentNavTab == 1 -> {
                    EventsScreen(
                        allAlarms = allAlarms,
                        categories = categories,
                        settings = settings,
                        onCreateInCategory = { categoryName ->
                            editingAlarm = null
                            editorInitialDateIso = null
                            editorInitialCategory = categoryName
                            showEditor = true
                        },
                        onEditAlarm = {
                            editingAlarm = it
                            editorInitialCategory = it.categoryName
                            showEditor = true
                        },
                        onToggleAlarm = vm::toggleAlarmEnabled
                    )
                }
                currentNavTab == 2 -> WaterReminderScreen()
                currentNavTab == 3 -> TimerStopwatchScreen()
                else -> {
                    ChecklistScreen(
                        items = checklist,
                        onAdd = vm::addChecklistItem,
                        onToggle = vm::toggleChecklistItem,
                        onDelete = vm::deleteChecklistItem
                    )
                }
            }
        }
    }

    if (showNewCategoryDialog) {
        AlertDialog(
            onDismissRequest = { showNewCategoryDialog = false },
            title = { Text("New Category") },
            text = {
                OutlinedTextField(
                    value = newCategoryName,
                    onValueChange = { newCategoryName = it },
                    label = { Text("Category Name") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (newCategoryName.isNotBlank()) {
                        vm.addCategory(newCategoryName)
                        newCategoryName = ""
                    }
                    showNewCategoryDialog = false
                }) { Text("Create", color = GalarmBlue) }
            },
            dismissButton = {
                TextButton(onClick = { showNewCategoryDialog = false }) { Text("Cancel") }
            }
        )
    }
}

private fun formatCountdownBadge(triggerMillis: Long?): String? {
    if (triggerMillis == null) return null
    val diffMs = triggerMillis - System.currentTimeMillis()
    if (diffMs <= 0L) return "Now"
    val totalMins = diffMs / 60_000L
    val days = totalMins / (60 * 24)
    val hours = (totalMins % (60 * 24)) / 60
    val mins = totalMins % 60
    return when {
        days > 0 -> "In ${days}d ${hours}h"
        hours > 0 -> "In ${hours}h ${mins}m"
        else -> "In ${mins.coerceAtLeast(1)}m"
    }
}

@Composable
private fun GalarmDashboardHome(
    allAlarms: List<AlarmEntity>,
    missedCount: Int,
    categories: List<CategoryEntity>,
    onOpenListMode: (AlarmListMode) -> Unit,
    onOpenMissed: () -> Unit,
    onCreateAlarm: () -> Unit,
    onEditAlarm: (AlarmEntity) -> Unit,
    onToggleAlarm: (AlarmEntity, Boolean) -> Unit,
    onAddCategoryClick: () -> Unit
) {
    val today = remember { LocalDate.now() }
    val tomorrow = remember { today.plusDays(1) }
    val endOfWeek = remember { today.plusDays(7) }

    val nextFive = remember(allAlarms) {
        allAlarms.filter { it.isEnabled && (it.snoozeUntilMillis ?: it.nextTriggerMillis) != null }
            .sortedBy { it.snoozeUntilMillis ?: it.nextTriggerMillis ?: Long.MAX_VALUE }
            .take(5)
    }
    val todayCount = remember(allAlarms) {
        allAlarms.count {
            val trig = it.snoozeUntilMillis ?: it.nextTriggerMillis
            it.isEnabled && trig != null &&
                Instant.ofEpochMilli(trig).atZone(ZoneId.systemDefault()).toLocalDate() == today
        }
    }
    val tomorrowCount = remember(allAlarms) {
        allAlarms.count {
            val trig = it.snoozeUntilMillis ?: it.nextTriggerMillis
            it.isEnabled && trig != null &&
                Instant.ofEpochMilli(trig).atZone(ZoneId.systemDefault()).toLocalDate() == tomorrow
        }
    }
    val thisWeekCount = remember(allAlarms) {
        allAlarms.count {
            val trig = it.snoozeUntilMillis ?: it.nextTriggerMillis
            if (!it.isEnabled || trig == null) false else {
                val d = Instant.ofEpochMilli(trig).atZone(ZoneId.systemDefault()).toLocalDate()
                !d.isBefore(today) && !d.isAfter(endOfWeek)
            }
        }
    }
    val skippedCount = remember(allAlarms) { allAlarms.count { it.skippedDateIso != null } }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(GalarmCanvasBg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (nextFive.isNotEmpty()) {
            item {
                Text(
                    text = "Next 5 Alarms",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = GalarmTextSecondary
                )
                Spacer(Modifier.height(8.dp))
                val isSingle = nextFive.size == 1
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(nextFive, key = { it.id }) { alarm ->
                        NextAlarmCarouselCard(
                            alarm = alarm,
                            modifier = if (isSingle) Modifier.fillParentMaxWidth()
                            else Modifier.fillParentMaxWidth(0.88f),
                            onClick = { onEditAlarm(alarm) },
                            onToggle = { onToggleAlarm(alarm, it) }
                        )
                    }
                }
            }
        }

        item {
            Text(
                text = "Alarms",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = GalarmTextSecondary
            )
            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                DateTileCard(
                    date = today,
                    label = "Today",
                    count = todayCount,
                    highlightBorder = todayCount > 0,
                    modifier = Modifier.weight(1f),
                    onClick = { onOpenListMode(AlarmListMode.Today) }
                )
                DateTileCard(
                    date = tomorrow,
                    label = "Tomorrow",
                    count = tomorrowCount,
                    highlightBorder = false,
                    modifier = Modifier.weight(1f),
                    onClick = { onOpenListMode(AlarmListMode.Tomorrow) }
                )
            }

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                IconTileCard(
                    label = "All",
                    count = allAlarms.size,
                    badgeBg = GalarmPrimaryContainer,
                    icon = {
                        Icon(Icons.Default.History, contentDescription = "All", tint = GalarmBlue, modifier = Modifier.size(26.dp))
                    },
                    modifier = Modifier.weight(1f),
                    onClick = { onOpenListMode(AlarmListMode.All) }
                )
                IconTileCard(
                    label = "Missed",
                    count = missedCount,
                    badgeBg = if (missedCount > 0) Color(0xFFFEE2E2) else GalarmPrimaryContainer,
                    icon = {
                        Icon(
                            Icons.Default.HourglassEmpty,
                            contentDescription = "Missed",
                            tint = if (missedCount > 0) GalarmCoralAccent else GalarmBlue,
                            modifier = Modifier.size(26.dp)
                        )
                    },
                    modifier = Modifier.weight(1f),
                    onClick = onOpenMissed
                )
            }

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                QuickFilterPillCard(
                    label = "This Week",
                    count = thisWeekCount,
                    icon = {
                        Icon(Icons.Default.DateRange, contentDescription = null, tint = GalarmBlue, modifier = Modifier.size(18.dp))
                    },
                    modifier = Modifier.weight(1f),
                    onClick = { onOpenListMode(AlarmListMode.ThisWeek) }
                )
                QuickFilterPillCard(
                    label = "Skipped",
                    count = skippedCount,
                    icon = {
                        Icon(
                            Icons.Default.SkipNext,
                            contentDescription = null,
                            tint = if (skippedCount > 0) GalarmCoralAccent else GalarmBlue,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    modifier = Modifier.weight(1f),
                    onClick = { onOpenListMode(AlarmListMode.Skipped) }
                )
            }
        }

        item {
            Text(
                text = "Categories",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = GalarmTextSecondary
            )
            Spacer(Modifier.height(8.dp))

            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = GalarmCardWhite),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    categories.forEach { cat ->
                        val count = allAlarms.count { it.categoryName.equals(cat.name, ignoreCase = true) }
                        val badgeColor = categoryAccentColor(cat.name)

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenListMode(AlarmListMode.Category(cat.name)) }
                                .padding(horizontal = 16.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(badgeColor)
                            )
                            Spacer(Modifier.width(14.dp))
                            Text(
                                text = cat.name,
                                fontSize = 16.sp,
                                color = GalarmTextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = when (count) {
                                    0 -> "No alarms"
                                    1 -> "1 alarm"
                                    else -> "$count alarms"
                                },
                                fontSize = 13.sp,
                                color = GalarmTextSecondary
                            )
                        }
                        HorizontalDivider(color = GalarmDividerColor)
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onAddCategoryClick)
                            .padding(horizontal = 16.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(GalarmBlue),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = "New Category",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = GalarmBlue
                        )
                    }
                }
            }
        }

        if (allAlarms.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = GalarmCardWhite),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ActionableEmptyState(
                        icon = Icons.Outlined.Alarm,
                        title = "No Alarms Yet",
                        subtitle = "Create your first smart alarm with custom repeat schedules, voice input, or ringing photos.",
                        actionLabel = "Create First Alarm",
                        onAction = onCreateAlarm
                    )
                }
            }
        }
    }
}

@Composable
private fun NextAlarmCarouselCard(
    alarm: AlarmEntity,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onToggle: (Boolean) -> Unit
) {
    val formatter = remember { DateTimeFormatter.ofPattern("EEE, MMM dd") }
    val nextTrigger = alarm.snoozeUntilMillis ?: alarm.nextTriggerMillis
    val nextDateLabel = nextTrigger?.let { ms ->
        Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).toLocalDate().format(formatter)
    } ?: ""
    val countdownLabel = remember(nextTrigger) { formatCountdownBadge(nextTrigger) }
    val h12 = when {
        alarm.hour == 0 -> 12
        alarm.hour > 12 -> alarm.hour - 12
        else -> alarm.hour
    }
    val amPm = if (alarm.hour >= 12) "PM" else "AM"
    val stripeColor = categoryAccentColor(alarm.categoryName)

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = GalarmCardWhite),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .fillMaxHeight()
                    .background(stripeColor)
            )
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.Top) {
                        Text(
                            text = alarm.title,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = GalarmTextPrimary,
                            lineHeight = 18.sp,
                            maxLines = 2,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (countdownLabel != null) {
                            Spacer(Modifier.width(6.dp))
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = GalarmPrimaryContainer
                            ) {
                                Text(
                                    text = countdownLabel,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = GalarmBlue,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(3.dp))
                    Row {
                        Text(
                            text = String.format(Locale.getDefault(), "%02d:%02d", h12, alarm.minute),
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = GalarmTextPrimary,
                            style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                            modifier = Modifier.alignByBaseline()
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "$amPm • $nextDateLabel",
                            fontSize = 12.sp,
                            color = GalarmTextSecondary,
                            modifier = Modifier.alignByBaseline()
                        )
                    }
                }
                Switch(
                    checked = alarm.isEnabled,
                    onCheckedChange = onToggle,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = GalarmBlue
                    )
                )
            }
        }
    }
}

@Composable
private fun DateTileCard(
    date: LocalDate,
    label: String,
    count: Int,
    highlightBorder: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val dayShort = date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()).uppercase()

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = GalarmCardWhite),
        border = if (highlightBorder) BorderStroke(1.5.dp, GalarmBlue) else null,
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .border(1.dp, GalarmDividerColor, RoundedCornerShape(10.dp))
                    .background(GalarmCanvasBg)
                    .padding(vertical = 4.dp)
            ) {
                Text(text = dayShort, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFFE67E22))
                Text(
                    text = date.dayOfMonth.toString(),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = GalarmBlue,
                    style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(text = label, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = GalarmTextPrimary)
            Text(
                text = if (count == 1) "1 alarm" else "$count alarms",
                fontSize = 12.sp,
                color = GalarmTextSecondary
            )
        }
    }
}

@Composable
private fun IconTileCard(
    label: String,
    count: Int,
    badgeBg: Color,
    icon: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = GalarmCardWhite),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(badgeBg),
                contentAlignment = Alignment.Center
            ) {
                icon()
            }
            Spacer(Modifier.height(8.dp))
            Text(text = label, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = GalarmTextPrimary)
            Text(
                text = if (count == 1) "1 alarm" else "$count alarms",
                fontSize = 12.sp,
                color = GalarmTextSecondary
            )
        }
    }
}

@Composable
private fun QuickFilterPillCard(
    label: String,
    count: Int,
    icon: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = GalarmCardWhite),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier
            .height(50.dp)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                icon()
                Spacer(Modifier.width(8.dp))
                Text(text = label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = GalarmTextPrimary)
            }
            Surface(shape = CircleShape, color = GalarmPrimaryContainer) {
                Text(
                    text = count.toString(),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = GalarmBlue,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }
    }
}

@Composable
private fun AlarmListDetailScreen(
    mode: AlarmListMode,
    alarms: List<AlarmEntity>,
    onCreateAlarm: () -> Unit,
    onEditAlarm: (AlarmEntity) -> Unit,
    onToggleEnabled: (AlarmEntity, Boolean) -> Unit,
    onToggleSkip: (AlarmEntity) -> Unit,
    onDelete: (AlarmEntity) -> Unit
) {
    val formatter = remember { DateTimeFormatter.ofPattern("EEE, MMM dd") }
    val settings = LocalUserSettings.current
    var alarmPendingDelete by remember { mutableStateOf<AlarmEntity?>(null) }

    if (alarms.isEmpty()) {
        ActionableEmptyState(
            icon = Icons.Outlined.Alarm,
            title = "No Alarms in ${mode.title}",
            subtitle = "Tap below to schedule a new alarm with custom repeat rules or voice input.",
            actionLabel = "Create Alarm",
            onAction = onCreateAlarm
        )
    } else {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(GalarmCanvasBg),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(alarms, key = { it.id }) { alarm ->
                val nextTrigger = alarm.snoozeUntilMillis ?: alarm.nextTriggerMillis
                val dateStr = nextTrigger?.let { ms ->
                    Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).toLocalDate().format(formatter)
                } ?: alarm.startDateIso
                val countdownLabel = remember(nextTrigger, alarm.isEnabled) {
                    if (alarm.isEnabled) formatCountdownBadge(nextTrigger) else null
                }
                val effectiveVol = settings.effectiveVolumeForAlarm(alarm.id, alarm.categoryName)

                val h12 = when {
                    alarm.hour == 0 -> 12
                    alarm.hour > 12 -> alarm.hour - 12
                    else -> alarm.hour
                }
                val amPm = if (alarm.hour >= 12) "PM" else "AM"
                val stripeColor = categoryAccentColor(alarm.categoryName)

                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = GalarmCardWhite),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onEditAlarm(alarm) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(4.dp)
                                .fillMaxHeight()
                                .background(stripeColor)
                        )

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.Top) {
                                alarm.photoPath?.let { path ->
                                    AsyncImage(
                                        model = File(path),
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                    )
                                    Spacer(Modifier.width(10.dp))
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    // Full multi-line title (supports 2–3 lines without clipping!)
                                    Text(
                                        text = alarm.title,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = GalarmTextPrimary,
                                        lineHeight = 19.sp,
                                        maxLines = 3
                                    )

                                    Spacer(Modifier.height(3.dp))

                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = String.format(Locale.getDefault(), "%02d:%02d", h12, alarm.minute),
                                            fontSize = 22.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = GalarmTextPrimary,
                                            style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                                        )
                                        Spacer(Modifier.width(5.dp))
                                        Text(
                                            text = "$amPm • $dateStr",
                                            fontSize = 12.sp,
                                            color = GalarmTextSecondary
                                        )
                                        if (countdownLabel != null) {
                                            Spacer(Modifier.width(6.dp))
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = GalarmPrimaryContainer
                                            ) {
                                                Text(
                                                    text = countdownLabel,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = GalarmBlue,
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                    }

                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = "${alarm.recurrenceType.displayName} • ${alarm.categoryName} • Vol $effectiveVol%",
                                        fontSize = 11.sp,
                                        color = stripeColor,
                                        fontWeight = FontWeight.Medium
                                    )
                                }

                                Switch(
                                    checked = alarm.isEnabled,
                                    onCheckedChange = { onToggleEnabled(alarm, it) },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = GalarmBlue
                                    )
                                )
                            }

                            if (alarm.skippedDateIso != null) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "Skipped date: ${alarm.skippedDateIso}",
                                    fontSize = 11.sp,
                                    color = GalarmCoralAccent,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (alarm.recurrenceType != RecurrenceType.ONCE && alarm.isEnabled) {
                                    FilterChip(
                                        selected = alarm.skippedDateIso != null,
                                        onClick = { onToggleSkip(alarm) },
                                        leadingIcon = {
                                            Icon(Icons.Default.SkipNext, contentDescription = null, modifier = Modifier.size(15.dp))
                                        },
                                        label = {
                                            Text(
                                                text = if (alarm.skippedDateIso == null) "Skip Next" else "Unskip",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    )
                                    Spacer(Modifier.width(6.dp))
                                }
                                IconButton(
                                    onClick = { alarmPendingDelete = alarm },
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Icon(
                                        Icons.Default.DeleteOutline,
                                        contentDescription = "Delete Alarm",
                                        tint = GalarmTextSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    alarmPendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { alarmPendingDelete = null },
            title = { Text("Delete Alarm?") },
            text = { Text("Remove \"${target.title}\" permanently? This cannot be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    onDelete(target)
                    alarmPendingDelete = null
                }) {
                    Text("Delete", color = GalarmCoralAccent, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { alarmPendingDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}
