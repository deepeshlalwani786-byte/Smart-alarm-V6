package com.smartalarm.app.ui

import android.app.Activity
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Photo
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.smartalarm.app.data.AlarmEntity
import com.smartalarm.app.data.CategoryEntity
import com.smartalarm.app.data.RecurrenceType
import com.smartalarm.app.data.UserSettings
import com.smartalarm.app.domain.VoiceAlarmParser
import kotlinx.coroutines.launch
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AlarmEditorDialog(
    initialAlarm: AlarmEntity?,
    initialDateIso: String? = null,
    initialCategoryName: String? = null,
    settings: UserSettings,
    categories: List<CategoryEntity>,
    onAddCategory: (String) -> Unit,
    onCopyPhoto: suspend (Uri) -> String?,
    onDismiss: () -> Unit,
    onSave: (AlarmEntity, Int?) -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()

    var title by remember { mutableStateOf(initialAlarm?.title ?: "") }
    val initHour24 = initialAlarm?.hour ?: 7
    var isPm by remember { mutableStateOf(initHour24 >= 12) }
    var hourText by remember {
        val h12 = when {
            initHour24 == 0 -> 12
            initHour24 > 12 -> initHour24 - 12
            else -> initHour24
        }
        mutableStateOf(h12.toString())
    }
    var minuteText by remember {
        mutableStateOf(String.format(Locale.getDefault(), "%02d", initialAlarm?.minute ?: 0))
    }
    var startDateIso by remember {
        mutableStateOf(initialAlarm?.startDateIso ?: initialDateIso ?: LocalDate.now().toString())
    }
    var recurrenceType by remember {
        mutableStateOf(initialAlarm?.recurrenceType ?: RecurrenceType.ONCE)
    }
    var selectedDaysOfWeek by remember {
        mutableStateOf(initialAlarm?.selectedDaysOfWeek ?: listOf(1, 2, 3, 4, 5))
    }
    var customDates by remember {
        mutableStateOf(initialAlarm?.customDatesIso ?: emptyList())
    }
    var selectedCategory by remember {
        mutableStateOf(
            initialAlarm?.categoryName
                ?: initialCategoryName?.takeIf { it.isNotBlank() }
                ?: "Personal"
        )
    }
    var ringtoneUri by remember { mutableStateOf(initialAlarm?.ringtoneUri) }
    var ringtoneTitle by remember { mutableStateOf(initialAlarm?.ringtoneTitle ?: "Default Alarm") }
    var snoozeMinutes by remember { mutableIntStateOf(initialAlarm?.defaultSnoozeMinutes ?: 10) }
    var customSnoozeInput by remember { mutableStateOf("") }
    var photoPath by remember { mutableStateOf(initialAlarm?.photoPath) }
    var speakTitleOnRing by remember { mutableStateOf(initialAlarm?.speakTitleOnRing ?: true) }

    val existingOverride = initialAlarm?.let { settings.alarmVolumeOverrides[it.id] }
    var useCustomVolume by remember { mutableStateOf(existingOverride != null) }
    var alarmVolume by remember {
        mutableIntStateOf(existingOverride ?: settings.volumeForCategory(selectedCategory))
    }

    var activeTab by remember { mutableIntStateOf(0) }
    var showNewCategoryDialog by remember { mutableStateOf(false) }
    var newCategoryName by remember { mutableStateOf("") }
    var showDatePickerForMulti by remember { mutableStateOf(false) }
    var showStartDatePicker by remember { mutableStateOf(false) }
    var multiDateDropdownExpanded by remember { mutableStateOf(false) }

    fun adjustHour(delta: Int) {
        HapticsHelper.tick(view, settings.hapticsEnabled)
        val current = (hourText.toIntOrNull() ?: 7).coerceIn(1, 12)
        val next = ((current - 1 + delta + 12) % 12) + 1
        hourText = next.toString()
    }

    fun adjustMinute(delta: Int) {
        HapticsHelper.tick(view, settings.hapticsEnabled)
        val current = (minuteText.toIntOrNull() ?: 0).coerceIn(0, 59)
        val next = (current + delta + 60) % 60
        minuteText = String.format(Locale.getDefault(), "%02d", next)
    }

    val speechLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                val parsed = VoiceAlarmParser.parse(spoken)
                title = parsed.title
                parsed.hour?.let { h24 ->
                    isPm = h24 >= 12
                    hourText = (when {
                        h24 == 0 -> 12
                        h24 > 12 -> h24 - 12
                        else -> h24
                    }).toString()
                }
                parsed.minute?.let {
                    minuteText = String.format(Locale.getDefault(), "%02d", it)
                }
                parsed.date?.let { startDateIso = it.toString() }
                parsed.recurrenceType?.let { recurrenceType = it }
            }
        }
    }

    val inbuiltRingtoneLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            @Suppress("DEPRECATION")
            val uri: Uri? = result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            if (uri != null) {
                ringtoneUri = uri.toString()
                ringtoneTitle = RingtoneManager.getRingtone(context, uri)?.getTitle(context)
                    ?: "System Tone"
            }
        }
    }

    val browseAudioLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            ringtoneUri = uri.toString()
            ringtoneTitle = uri.lastPathSegment?.substringAfterLast("/") ?: "Custom Audio"
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                photoPath = onCopyPhoto(uri)
            }
        }
    }

    Surface(modifier = Modifier.fillMaxSize(), color = GalarmCanvasBg) {
        Scaffold(
            containerColor = GalarmCanvasBg,
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            if (initialAlarm == null) "New Alarm" else "Edit Alarm",
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold
                        )
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = GalarmBlue,
                        navigationIconContentColor = Color.White,
                        actionIconContentColor = Color.White
                    ),
                    navigationIcon = {
                        IconButton(
                            onClick = {
                                HapticsHelper.click(view, settings.hapticsEnabled)
                                onDismiss()
                            },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = {
                                HapticsHelper.click(view, settings.hapticsEnabled)
                                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                    putExtra(
                                        RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                                        RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                                    )
                                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
                                    putExtra(
                                        RecognizerIntent.EXTRA_PROMPT,
                                        "Say e.g. 'Office at 9 30 AM banking days'"
                                    )
                                }
                                runCatching { speechLauncher.launch(intent) }
                            },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Default.Mic, contentDescription = "Speak Alarm Details", tint = Color.White)
                        }
                        TextButton(
                            onClick = {
                                HapticsHelper.confirm(view, settings.hapticsEnabled)
                                val h12 = (hourText.toIntOrNull() ?: 7).coerceIn(1, 12)
                                val h24 = when {
                                    isPm && h12 < 12 -> h12 + 12
                                    !isPm && h12 == 12 -> 0
                                    else -> h12
                                }
                                val min = (minuteText.toIntOrNull() ?: 0).coerceIn(0, 59)
                                val isNew = initialAlarm == null
                                val enabledDefault = if (isNew && recurrenceType == RecurrenceType.ONCE) {
                                    settings.autoEnableOneTimeAlarm
                                } else {
                                    initialAlarm?.isEnabled ?: true
                                }

                                onSave(
                                    AlarmEntity(
                                        id = initialAlarm?.id ?: 0,
                                        title = title.ifBlank { "Alarm" },
                                        hour = h24,
                                        minute = min,
                                        startDateIso = startDateIso,
                                        recurrenceType = recurrenceType,
                                        selectedDaysOfWeek = selectedDaysOfWeek,
                                        customDatesIso = customDates,
                                        categoryName = selectedCategory,
                                        ringtoneUri = ringtoneUri,
                                        ringtoneTitle = ringtoneTitle,
                                        defaultSnoozeMinutes = snoozeMinutes,
                                        photoPath = photoPath,
                                        speakTitleOnRing = speakTitleOnRing,
                                        isEnabled = enabledDefault
                                    ),
                                    if (useCustomVolume) alarmVolume else null
                                )
                            },
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("SAVE", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        }
                    }
                )
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize()
            ) {
                TabRow(selectedTabIndex = activeTab, containerColor = GalarmCardWhite) {
                    Tab(
                        selected = activeTab == 0,
                        onClick = {
                            HapticsHelper.tick(view, settings.hapticsEnabled)
                            activeTab = 0
                        },
                        text = { Text("Details", fontWeight = FontWeight.SemiBold) }
                    )
                    Tab(
                        selected = activeTab == 1,
                        onClick = {
                            HapticsHelper.tick(view, settings.hapticsEnabled)
                            activeTab = 1
                        },
                        text = { Text("Repeat (${recurrenceType.displayName.take(12)})", fontWeight = FontWeight.SemiBold) }
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (activeTab == 0) {
                        // CARD 1: HERO TIME PICKER & TITLE (supports 2-3 lines)
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = GalarmCardWhite),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                OutlinedTextField(
                                    value = title,
                                    onValueChange = { title = it },
                                    label = { Text("Alarm Title (or tap Mic above)") },
                                    modifier = Modifier.fillMaxWidth(),
                                    maxLines = 3
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        FilledTonalIconButton(
                                            onClick = { adjustHour(1) },
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Icon(Icons.Default.Add, contentDescription = "Increase Hour")
                                        }
                                        Spacer(Modifier.height(6.dp))
                                        OutlinedTextField(
                                            value = hourText,
                                            onValueChange = { if (it.length <= 2) hourText = it.filter(Char::isDigit) },
                                            textStyle = LocalTextStyle.current.copy(
                                                fontSize = 28.sp,
                                                fontWeight = FontWeight.Bold,
                                                textAlign = TextAlign.Center,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            singleLine = true,
                                            modifier = Modifier.width(88.dp)
                                        )
                                        Spacer(Modifier.height(6.dp))
                                        FilledTonalIconButton(
                                            onClick = { adjustHour(-1) },
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Icon(Icons.Default.Remove, contentDescription = "Decrease Hour")
                                        }
                                    }

                                    Text(
                                        text = ":",
                                        fontSize = 36.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = GalarmBlue
                                    )

                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        FilledTonalIconButton(
                                            onClick = { adjustMinute(1) },
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Icon(Icons.Default.Add, contentDescription = "Increase Minute")
                                        }
                                        Spacer(Modifier.height(6.dp))
                                        OutlinedTextField(
                                            value = minuteText,
                                            onValueChange = { if (it.length <= 2) minuteText = it.filter(Char::isDigit) },
                                            textStyle = LocalTextStyle.current.copy(
                                                fontSize = 28.sp,
                                                fontWeight = FontWeight.Bold,
                                                textAlign = TextAlign.Center,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            singleLine = true,
                                            modifier = Modifier.width(88.dp)
                                        )
                                        Spacer(Modifier.height(6.dp))
                                        FilledTonalIconButton(
                                            onClick = { adjustMinute(-1) },
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Icon(Icons.Default.Remove, contentDescription = "Decrease Minute")
                                        }
                                    }
                                }

                                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                    SegmentedButton(
                                        selected = !isPm,
                                        onClick = {
                                            HapticsHelper.tick(view, settings.hapticsEnabled)
                                            isPm = false
                                        },
                                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Text("AM", fontWeight = FontWeight.Bold)
                                    }
                                    SegmentedButton(
                                        selected = isPm,
                                        onClick = {
                                            HapticsHelper.tick(view, settings.hapticsEnabled)
                                            isPm = true
                                        },
                                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Text("PM", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        // CARD 2: SCHEDULE & CATEGORY
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = GalarmCardWhite),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = "Schedule & Category",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = GalarmTextPrimary
                                )

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column {
                                        Text("Start / Specific Date", fontSize = 12.sp, color = GalarmTextSecondary)
                                        Text(
                                            text = startDateIso,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = GalarmTextPrimary,
                                            style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            HapticsHelper.click(view, settings.hapticsEnabled)
                                            showStartDatePicker = true
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.height(44.dp)
                                    ) {
                                        Text("Change Date", color = GalarmBlue)
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Repeat Rule", fontSize = 12.sp, color = GalarmTextSecondary)
                                        Text(
                                            text = recurrenceType.displayName,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = GalarmBlue
                                        )
                                    }
                                    TextButton(onClick = {
                                        HapticsHelper.click(view, settings.hapticsEnabled)
                                        activeTab = 1
                                    }) {
                                        Text("Configure →", color = GalarmBlue)
                                    }
                                }

                                if (initialAlarm == null && recurrenceType == RecurrenceType.ONCE) {
                                    Text(
                                        text = if (settings.autoEnableOneTimeAlarm)
                                            "Auto-enable ON: this one-time alarm will turn on when saved."
                                        else
                                            "Auto-enable OFF in Settings: this one-time alarm will save paused.",
                                        fontSize = 12.sp,
                                        color = GalarmBlue
                                    )
                                }

                                HorizontalDivider(color = GalarmDividerColor)

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Category", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = GalarmTextPrimary)
                                    TextButton(onClick = { showNewCategoryDialog = true }) {
                                        Text("+ New Category", color = GalarmBlue)
                                    }
                                }

                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(categories) { cat ->
                                        FilterChip(
                                            selected = selectedCategory == cat.name,
                                            onClick = {
                                                HapticsHelper.click(view, settings.hapticsEnabled)
                                                selectedCategory = cat.name
                                                if (!useCustomVolume) {
                                                    alarmVolume = settings.volumeForCategory(cat.name)
                                                }
                                            },
                                            label = { Text(cat.name) }
                                        )
                                    }
                                }
                            }
                        }

                        // CARD 3: SOUND, VOLUME & VOICE
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = GalarmCardWhite),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = "Sound, Volume & Voice",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = GalarmTextPrimary
                                )
                                Text(
                                    text = "Selected tone: $ringtoneTitle",
                                    fontSize = 13.sp,
                                    color = GalarmTextSecondary
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            HapticsHelper.click(view, settings.hapticsEnabled)
                                            val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                                                putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM)
                                                putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                                            }
                                            inbuiltRingtoneLauncher.launch(intent)
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.weight(1f).height(48.dp)
                                    ) {
                                        Icon(Icons.Default.MusicNote, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Inbuilt Tones")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            HapticsHelper.click(view, settings.hapticsEnabled)
                                            browseAudioLauncher.launch(arrayOf("audio/*"))
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.weight(1f).height(48.dp)
                                    ) {
                                        Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Browse Mobile")
                                    }
                                }

                                HorizontalDivider(color = GalarmDividerColor)

                                val categoryDefaultVol = settings.volumeForCategory(selectedCategory)
                                val displayVol = if (useCustomVolume) alarmVolume else categoryDefaultVol

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Icon(Icons.Default.VolumeUp, contentDescription = null, tint = GalarmBlue, modifier = Modifier.size(18.dp))
                                        Text(
                                            text = if (useCustomVolume) "Custom Alarm Volume" else "$selectedCategory Default Volume",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = GalarmTextPrimary
                                        )
                                    }
                                    Text(
                                        text = "$displayVol%",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = GalarmBlue
                                    )
                                }
                                Slider(
                                    value = displayVol.toFloat(),
                                    onValueChange = {
                                        useCustomVolume = true
                                        alarmVolume = it.roundToInt()
                                    },
                                    onValueChangeFinished = {
                                        HapticsHelper.tick(view, settings.hapticsEnabled)
                                    },
                                    valueRange = 0f..100f,
                                    colors = SliderDefaults.colors(
                                        thumbColor = GalarmBlue,
                                        activeTrackColor = GalarmBlue
                                    )
                                )
                                if (useCustomVolume) {
                                    TextButton(
                                        onClick = {
                                            HapticsHelper.tick(view, settings.hapticsEnabled)
                                            useCustomVolume = false
                                            alarmVolume = categoryDefaultVol
                                        },
                                        modifier = Modifier.align(Alignment.End)
                                    ) {
                                        Text("Use $selectedCategory default ($categoryDefaultVol%)", color = GalarmBlue, fontSize = 12.sp)
                                    }
                                }

                                HorizontalDivider(color = GalarmDividerColor)

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Speak alarm title aloud when ringing",
                                        fontSize = 14.sp,
                                        color = GalarmTextPrimary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Switch(
                                        checked = speakTitleOnRing,
                                        onCheckedChange = {
                                            HapticsHelper.tick(view, settings.hapticsEnabled)
                                            speakTitleOnRing = it
                                        },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = Color.White,
                                            checkedTrackColor = GalarmBlue
                                        )
                                    )
                                }
                            }
                        }

                        // CARD 4: SNOOZE & PHOTO
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = GalarmCardWhite),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = "Snooze & Ringing Photo",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = GalarmTextPrimary
                                )
                                Text(
                                    text = "Default Snooze: $snoozeMinutes mins (photo shows on bottom half while ringing)",
                                    fontSize = 12.sp,
                                    color = GalarmTextSecondary
                                )

                                val snoozePresets = listOf(
                                    "5m" to 5,
                                    "10m" to 10,
                                    "15m" to 15,
                                    "1h" to 60,
                                    "4h" to 240,
                                    "1d" to 1440,
                                    "1w" to 10080
                                )
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    snoozePresets.forEach { (label, mins) ->
                                        FilterChip(
                                            selected = snoozeMinutes == mins,
                                            onClick = {
                                                HapticsHelper.tick(view, settings.hapticsEnabled)
                                                snoozeMinutes = mins
                                            },
                                            label = { Text(label) }
                                        )
                                    }
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedTextField(
                                        value = customSnoozeInput,
                                        onValueChange = { customSnoozeInput = it.filter(Char::isDigit) },
                                        label = { Text("Custom snooze (mins)") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Button(
                                        onClick = {
                                            HapticsHelper.click(view, settings.hapticsEnabled)
                                            customSnoozeInput.toIntOrNull()?.takeIf { it > 0 }?.let {
                                                snoozeMinutes = it
                                                customSnoozeInput = ""
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = GalarmBlue),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.height(52.dp)
                                    ) { Text("Set", fontWeight = FontWeight.Bold) }
                                }

                                HorizontalDivider(color = GalarmDividerColor)

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            HapticsHelper.click(view, settings.hapticsEnabled)
                                            photoPickerLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Icon(Icons.Default.Photo, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (photoPath == null) "Upload Ringing Photo" else "Change Photo")
                                    }
                                    if (photoPath != null) {
                                        TextButton(onClick = { photoPath = null }) {
                                            Text("Remove", color = GalarmCoralAccent)
                                        }
                                    }
                                }
                                photoPath?.let { path ->
                                    AsyncImage(
                                        model = File(path),
                                        contentDescription = "Uploaded preview",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(160.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                    )
                                }
                            }
                        }
                    } else {
                        // REPEAT TAB CARD (preserves ALL 12 v5.0 RecurrenceType options!)
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = GalarmCardWhite),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Select Repeat Schedule",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = GalarmTextPrimary
                                )
                                Spacer(Modifier.height(4.dp))
                                RecurrenceType.entries.forEach { type ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        RadioButton(
                                            selected = recurrenceType == type,
                                            onClick = {
                                                HapticsHelper.tick(view, settings.hapticsEnabled)
                                                recurrenceType = type
                                            }
                                        )
                                        Text(type.displayName, fontSize = 15.sp, color = GalarmTextPrimary)
                                    }
                                }

                                if (recurrenceType == RecurrenceType.WEEKLY) {
                                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                                    Text("Select Days of Week", fontWeight = FontWeight.SemiBold, color = GalarmTextPrimary)
                                    val dayLabels = listOf(
                                        1 to "Mon", 2 to "Tue", 3 to "Wed",
                                        4 to "Thu", 5 to "Fri", 6 to "Sat", 7 to "Sun"
                                    )
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        dayLabels.forEach { (num, lbl) ->
                                            val isSelected = num in selectedDaysOfWeek
                                            FilterChip(
                                                selected = isSelected,
                                                onClick = {
                                                    HapticsHelper.tick(view, settings.hapticsEnabled)
                                                    selectedDaysOfWeek = if (isSelected) {
                                                        selectedDaysOfWeek - num
                                                    } else {
                                                        selectedDaysOfWeek + num
                                                    }
                                                },
                                                label = { Text(lbl) }
                                            )
                                        }
                                    }
                                }

                                if (recurrenceType == RecurrenceType.MULTIPLE_DATES) {
                                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                                    val upcomingDates = remember {
                                        (0L..30L).map { LocalDate.now().plusDays(it).toString() }
                                    }
                                    Text(
                                        "Multi-Date Selector (${customDates.size} selected)",
                                        fontWeight = FontWeight.SemiBold,
                                        color = GalarmTextPrimary
                                    )
                                    Spacer(Modifier.height(6.dp))

                                    ExposedDropdownMenuBox(
                                        expanded = multiDateDropdownExpanded,
                                        onExpandedChange = { multiDateDropdownExpanded = !multiDateDropdownExpanded }
                                    ) {
                                        OutlinedTextField(
                                            value = "Quick pick from next 30 days...",
                                            onValueChange = {},
                                            readOnly = true,
                                            trailingIcon = {
                                                ExposedDropdownMenuDefaults.TrailingIcon(
                                                    expanded = multiDateDropdownExpanded
                                                )
                                            },
                                            modifier = Modifier
                                                .menuAnchor()
                                                .fillMaxWidth()
                                        )
                                        ExposedDropdownMenu(
                                            expanded = multiDateDropdownExpanded,
                                            onDismissRequest = { multiDateDropdownExpanded = false }
                                        ) {
                                            upcomingDates.forEach { iso ->
                                                val checked = iso in customDates
                                                DropdownMenuItem(
                                                    text = { Text(if (checked) "✓ $iso" else iso) },
                                                    onClick = {
                                                        HapticsHelper.tick(view, settings.hapticsEnabled)
                                                        customDates = if (checked) {
                                                            customDates - iso
                                                        } else {
                                                            customDates + iso
                                                        }
                                                    }
                                                )
                                            }
                                        }
                                    }

                                    Spacer(Modifier.height(8.dp))
                                    OutlinedButton(
                                        onClick = { showDatePickerForMulti = true },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Text("+ Pick Any Future Date from Calendar", color = GalarmBlue)
                                    }

                                    Spacer(Modifier.height(8.dp))
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        customDates.sorted().forEach { dateStr ->
                                            InputChip(
                                                selected = true,
                                                onClick = { customDates = customDates - dateStr },
                                                label = { Text(dateStr) },
                                                trailingIcon = {
                                                    Icon(
                                                        Icons.Default.Close,
                                                        contentDescription = "Remove",
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNewCategoryDialog) {
        AlertDialog(
            onDismissRequest = { showNewCategoryDialog = false },
            title = { Text("Create Category") },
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
                        onAddCategory(newCategoryName.trim())
                        selectedCategory = newCategoryName.trim()
                        newCategoryName = ""
                    }
                    showNewCategoryDialog = false
                }) { Text("Add", color = GalarmBlue) }
            },
            dismissButton = {
                TextButton(onClick = { showNewCategoryDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showStartDatePicker || showDatePickerForMulti) {
        val datePickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = {
                showStartDatePicker = false
                showDatePickerForMulti = false
            },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        val pickedIso = Instant.ofEpochMilli(millis)
                            .atZone(ZoneId.of("UTC"))
                            .toLocalDate()
                            .toString()
                        if (showStartDatePicker) {
                            startDateIso = pickedIso
                        } else if (pickedIso !in customDates) {
                            customDates = customDates + pickedIso
                        }
                    }
                    showStartDatePicker = false
                    showDatePickerForMulti = false
                }) { Text("OK", color = GalarmBlue) }
            },
            dismissButton = {
                TextButton(onClick = {
                    showStartDatePicker = false
                    showDatePickerForMulti = false
                }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}
