package com.smartalarm.app.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.ToggleOn
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smartalarm.app.data.AppPreferencesStore
import com.smartalarm.app.data.AppThemePalette
import com.smartalarm.app.data.BackupManager
import com.smartalarm.app.data.CategoryEntity
import com.smartalarm.app.data.ThemeMode
import com.smartalarm.app.data.UserSettings
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: UserSettings,
    categories: List<CategoryEntity>
) {
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()

    var statusBanner by remember { mutableStateOf<String?>(null) }
    var pendingImportJson by remember { mutableStateOf<String?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val json = BackupManager.exportJson(context)
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    } ?: error("Unable to open destination file.")
                }.onSuccess {
                    HapticsHelper.confirm(view, settings.hapticsEnabled)
                    statusBanner = "Backup exported successfully."
                }.onFailure { err ->
                    HapticsHelper.reject(view, settings.hapticsEnabled)
                    statusBanner = "Export failed: ${err.message}"
                }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        input.bufferedReader(Charsets.UTF_8).readText()
                    } ?: error("Unable to read selected file.")
                }.onSuccess { json ->
                    pendingImportJson = json
                }.onFailure { err ->
                    statusBanner = "Read failed: ${err.message}"
                }
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(GalarmCanvasBg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        statusBanner?.let { msg ->
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = GalarmPrimaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = msg,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = GalarmTextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = { statusBanner = null }) {
                            Text("OK", color = GalarmBlue)
                        }
                    }
                }
            }
        }

        // 1. Alarm Behavior & Haptics
        item {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = GalarmCardWhite),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Alarm Behavior & Feedback",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = GalarmTextPrimary
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Default.ToggleOn, contentDescription = null, tint = GalarmBlue)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Auto-enable non-repeating alarms",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = GalarmTextPrimary
                            )
                            Text(
                                text = "Automatically switch ON newly created one-time alarms",
                                fontSize = 12.sp,
                                color = GalarmTextSecondary
                            )
                        }
                        Switch(
                            checked = settings.autoEnableOneTimeAlarm,
                            onCheckedChange = {
                                HapticsHelper.tick(view, settings.hapticsEnabled)
                                AppPreferencesStore.setAutoEnableOneTime(context, it)
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = GalarmBlue
                            )
                        )
                    }

                    HorizontalDivider(color = GalarmDividerColor)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Default.Vibration, contentDescription = null, tint = GalarmBlue)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Haptics feedback",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = GalarmTextPrimary
                            )
                            Text(
                                text = "Subtle tactile response on buttons, toggles, steppers, and tabs",
                                fontSize = 12.sp,
                                color = GalarmTextSecondary
                            )
                        }
                        Switch(
                            checked = settings.hapticsEnabled,
                            onCheckedChange = {
                                AppPreferencesStore.setHapticsEnabled(context, it)
                                HapticsHelper.confirm(view, it)
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = GalarmBlue
                            )
                        )
                    }
                }
            }
        }

        // 2. Appearance: Dark Mode & Multiple Themes
        item {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = GalarmCardWhite),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.DarkMode, contentDescription = null, tint = GalarmBlue)
                        Text(
                            text = "Appearance & Dark Mode",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = GalarmTextPrimary
                        )
                    }

                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        ThemeMode.entries.forEachIndexed { idx, mode ->
                            SegmentedButton(
                                selected = settings.themeMode == mode,
                                onClick = {
                                    HapticsHelper.click(view, settings.hapticsEnabled)
                                    AppPreferencesStore.setThemeMode(context, mode)
                                },
                                shape = SegmentedButtonDefaults.itemShape(idx, ThemeMode.entries.size),
                                label = { Text(mode.label) }
                            )
                        }
                    }

                    HorizontalDivider(color = GalarmDividerColor)

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Palette, contentDescription = null, tint = GalarmBlue)
                        Text(
                            text = "Theme Color (Default: Galarm Blue)",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = GalarmTextPrimary
                        )
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AppThemePalette.entries.forEach { palette ->
                            val selected = settings.themePalette == palette
                            val swatch = Color(palette.primaryHex)
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) swatch.copy(alpha = 0.14f) else GalarmCanvasBg,
                                modifier = Modifier
                                    .border(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) swatch else GalarmDividerColor,
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .clickable {
                                        HapticsHelper.click(view, settings.hapticsEnabled)
                                        AppPreferencesStore.setThemePalette(context, palette)
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(swatch),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (selected) {
                                            Icon(
                                                Icons.Default.Check,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(13.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = palette.displayName,
                                        fontSize = 13.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = GalarmTextPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Per-Category Default Volume
        item {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = GalarmCardWhite),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.VolumeUp, contentDescription = null, tint = GalarmBlue)
                        Column {
                            Text(
                                text = "Volume by Category",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = GalarmTextPrimary
                            )
                            Text(
                                text = "Default ring volume for each category (can override per alarm)",
                                fontSize = 12.sp,
                                color = GalarmTextSecondary
                            )
                        }
                    }

                    categories.forEach { cat ->
                        val volume = settings.volumeForCategory(cat.name)
                        val dotColor = categoryAccentColor(cat.name)
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .size(12.dp)
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(dotColor)
                                    )
                                    Text(
                                        text = cat.name,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = GalarmTextPrimary
                                    )
                                }
                                Text(
                                    text = "$volume%",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = GalarmBlue
                                )
                            }
                            Slider(
                                value = volume.toFloat(),
                                onValueChange = {
                                    AppPreferencesStore.setCategoryVolume(context, cat.name, it.roundToInt())
                                },
                                onValueChangeFinished = {
                                    HapticsHelper.tick(view, settings.hapticsEnabled)
                                },
                                valueRange = 0f..100f,
                                colors = SliderDefaults.colors(
                                    thumbColor = dotColor,
                                    activeTrackColor = dotColor
                                )
                            )
                        }
                    }
                }
            }
        }

        // 4. Export & Import Backup (JSON)
        item {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = GalarmCardWhite),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Backup, contentDescription = null, tint = GalarmBlue)
                        Column {
                            Text(
                                text = "Export & Import Backup",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = GalarmTextPrimary
                            )
                            Text(
                                text = "Save all alarms, categories, volumes, tasks, water logs & settings as JSON",
                                fontSize = 12.sp,
                                color = GalarmTextSecondary
                            )
                        }
                    }

                    if (settings.lastBackupMillis > 0L) {
                        val stamp = remember(settings.lastBackupMillis) {
                            SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
                                .format(Date(settings.lastBackupMillis))
                        }
                        Text(
                            text = "Last exported: $stamp",
                            fontSize = 12.sp,
                            color = GalarmBlue,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                HapticsHelper.click(view, settings.hapticsEnabled)
                                val fileName = "SmartAlarm-Backup-${
                                    SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
                                }.json"
                                exportLauncher.launch(fileName)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = GalarmBlue),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Default.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Export", fontWeight = FontWeight.SemiBold)
                        }
                        OutlinedButton(
                            onClick = {
                                HapticsHelper.click(view, settings.hapticsEnabled)
                                importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Default.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Import", fontWeight = FontWeight.SemiBold, color = GalarmBlue)
                        }
                    }
                }
            }
        }
    }

    pendingImportJson?.let { rawJson ->
        AlertDialog(
            onDismissRequest = { pendingImportJson = null },
            title = { Text("Import SmartAlarm Backup") },
            text = {
                Text("Do you want to merge imported alarms with your existing alarms, or replace everything?")
            },
            confirmButton = {
                TextButton(onClick = {
                    pendingImportJson = null
                    scope.launch {
                        runCatching {
                            BackupManager.importJson(context, rawJson, replaceExisting = false)
                        }.onSuccess { res ->
                            HapticsHelper.confirm(view, settings.hapticsEnabled)
                            statusBanner = "Merged ${res.alarmsImported} alarms, ${res.categoriesImported} categories, ${res.tasksImported} tasks."
                        }.onFailure { err ->
                            HapticsHelper.reject(view, settings.hapticsEnabled)
                            statusBanner = "Import failed: ${err.message}"
                        }
                    }
                }) { Text("Merge", color = GalarmBlue, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = { pendingImportJson = null }) { Text("Cancel") }
                    TextButton(onClick = {
                        pendingImportJson = null
                        scope.launch {
                            runCatching {
                                BackupManager.importJson(context, rawJson, replaceExisting = true)
                            }.onSuccess { res ->
                                HapticsHelper.confirm(view, settings.hapticsEnabled)
                                statusBanner = "Restored ${res.alarmsImported} alarms and settings."
                            }.onFailure { err ->
                                HapticsHelper.reject(view, settings.hapticsEnabled)
                                statusBanner = "Restore failed: ${err.message}"
                            }
                        }
                    }) { Text("Replace All", color = GalarmCoralAccent) }
                }
            }
        )
    }
}
