package com.smartalarm.app.ui

import android.app.TimePickerDialog
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.LocalDrink
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WaterReminderScreen(waterVm: WaterViewModel = viewModel()) {
    val context = LocalContext.current
    val config by waterVm.config.collectAsState()
    val todayLogs by waterVm.todayLogs.collectAsState()
    val recentLogs by waterVm.recentLogs.collectAsState()

    val consumedMl = remember(todayLogs) { todayLogs.sumOf { it.amountMl } }
    val progress = remember(consumedMl, config.dailyGoalMl) {
        if (config.dailyGoalMl > 0) (consumedMl.toFloat() / config.dailyGoalMl).coerceIn(0f, 1f) else 0f
    }
    val pct = remember(consumedMl, config.dailyGoalMl) {
        if (config.dailyGoalMl > 0) ((consumedMl * 100) / config.dailyGoalMl) else 0
    }
    val remainingMl = (config.dailyGoalMl - consumedMl).coerceAtLeast(0)

    var showCustomDrinkDialog by remember { mutableStateOf(false) }
    var customDrinkText by remember { mutableStateOf("") }
    var showCustomGoalDialog by remember { mutableStateOf(false) }
    var customGoalText by remember { mutableStateOf(config.dailyGoalMl.toString()) }
    var showCustomIntervalDialog by remember { mutableStateOf(false) }
    var customIntervalText by remember { mutableStateOf(config.intervalMinutes.toString()) }

    val timeFormatter = remember { DateTimeFormatter.ofPattern("hh:mm a") }
    val nextReminderLabel = remember(config.isEnabled, config.nextReminderMillis) {
        if (!config.isEnabled || config.nextReminderMillis == null) {
            "Reminders Off"
        } else {
            val dt = Instant.ofEpochMilli(config.nextReminderMillis!!)
                .atZone(ZoneId.systemDefault())
                .toLocalDateTime()
            val dayTag = if (dt.toLocalDate() == LocalDate.now()) "Today" else "Tomorrow"
            "Next reminder: $dayTag at ${dt.format(timeFormatter)}"
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(GalarmCanvasBg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = GalarmCardWhite),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.WaterDrop,
                                contentDescription = null,
                                tint = WaterCyanAccent,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Today's Hydration",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = GalarmTextPrimary
                            )
                        }
                        TextButton(
                            onClick = {
                                customGoalText = config.dailyGoalMl.toString()
                                showCustomGoalDialog = true
                            },
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Text(
                                text = "Goal: ${config.dailyGoalMl} ml",
                                color = GalarmBlue,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(168.dp)) {
                        CircularProgressIndicator(
                            progress = { 1f },
                            modifier = Modifier.fillMaxSize(),
                            color = Color(0xFFE0F2FE),
                            strokeWidth = 14.dp
                        )
                        CircularProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxSize(),
                            color = if (consumedMl >= config.dailyGoalMl) EmeraldSuccess else WaterCyanAccent,
                            strokeWidth = 14.dp
                        )
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "$consumedMl ml",
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold,
                                color = GalarmTextPrimary,
                                style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                            )
                            Text(
                                text = "$pct% of goal",
                                fontSize = 13.sp,
                                color = WaterCyanAccent,
                                fontWeight = FontWeight.SemiBold,
                                style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                            )
                            Text(
                                text = if (remainingMl > 0) "$remainingMl ml left" else "Goal Reached!",
                                fontSize = 11.sp,
                                color = GalarmTextSecondary,
                                style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                            )
                        }
                    }

                    Spacer(Modifier.height(16.dp))

                    Text(
                        text = "Quick Log Water Intake",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = GalarmTextSecondary
                    )
                    Spacer(Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = { waterVm.logWater(150) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(52.dp),
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp)
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("+150 ml", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text("Small Cup", fontSize = 10.sp)
                            }
                        }
                        Button(
                            onClick = { waterVm.logWater(config.cupSizeMl) },
                            colors = ButtonDefaults.buttonColors(containerColor = GalarmBlue),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1.15f).height(52.dp),
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp)
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("+${config.cupSizeMl} ml", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text("1 Glass", fontSize = 10.sp)
                            }
                        }
                        FilledTonalButton(
                            onClick = { waterVm.logWater(500) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(52.dp),
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp)
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("+500 ml", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text("Bottle", fontSize = 10.sp)
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            customDrinkText = ""
                            showCustomDrinkDialog = true
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Log Custom Amount (ml)")
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = GalarmCardWhite),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Drink Water Reminders",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = GalarmTextPrimary
                            )
                            Text(
                                text = nextReminderLabel,
                                fontSize = 12.sp,
                                color = if (config.isEnabled) GalarmBlue else GalarmTextSecondary,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        Switch(
                            checked = config.isEnabled,
                            onCheckedChange = { waterVm.updateSettings(isEnabled = it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = GalarmBlue
                            )
                        )
                    }

                    HorizontalDivider(color = Color(0xFFF1F5F9))

                    Text(
                        text = "Remind Every (${config.intervalMinutes} mins)",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = GalarmTextSecondary
                    )
                    val intervalPresets = listOf(
                        "30m" to 30,
                        "45m" to 45,
                        "1 hr" to 60,
                        "1.5 hrs" to 90,
                        "2 hrs" to 120,
                        "3 hrs" to 180
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        intervalPresets.forEach { (label, mins) ->
                            FilterChip(
                                selected = config.intervalMinutes == mins,
                                onClick = { waterVm.updateSettings(intervalMinutes = mins) },
                                label = { Text(label) }
                            )
                        }
                        FilterChip(
                            selected = intervalPresets.none { it.second == config.intervalMinutes },
                            onClick = {
                                customIntervalText = config.intervalMinutes.toString()
                                showCustomIntervalDialog = true
                            },
                            label = { Text("Custom") }
                        )
                    }

                    HorizontalDivider(color = Color(0xFFF1F5F9))

                    Text(
                        text = "Active Hours Window (Sleep Protection)",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = GalarmTextSecondary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                TimePickerDialog(
                                    context,
                                    { _, h, m -> waterVm.updateSettings(startHour = h, startMinute = m) },
                                    config.startHour,
                                    config.startMinute,
                                    false
                                ).show()
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Text("Start: ${format12Hour(config.startHour, config.startMinute)}")
                        }
                        OutlinedButton(
                            onClick = {
                                TimePickerDialog(
                                    context,
                                    { _, h, m -> waterVm.updateSettings(endHour = h, endMinute = m) },
                                    config.endHour,
                                    config.endMinute,
                                    false
                                ).show()
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Text("End: ${format12Hour(config.endHour, config.endMinute)}")
                        }
                    }

                    OutlinedButton(
                        onClick = { waterVm.sendTestNotification() },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(
                            Icons.Default.NotificationsActive,
                            contentDescription = null,
                            tint = GalarmBlue,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Send Test Water Reminder Notification", color = GalarmBlue)
                    }
                }
            }
        }

        item {
            val last7Days = remember { (6L downTo 0L).map { LocalDate.now().minusDays(it) } }
            val totalsByDay = remember(recentLogs) {
                recentLogs.groupBy { it.dateIso }.mapValues { entry -> entry.value.sumOf { it.amountMl } }
            }

            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = GalarmCardWhite),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Last 7 Days Hydration",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = GalarmTextPrimary
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        last7Days.forEach { day ->
                            val ml = totalsByDay[day.toString()] ?: 0
                            val ratio = if (config.dailyGoalMl > 0) {
                                (ml.toFloat() / config.dailyGoalMl).coerceIn(0.08f, 1f)
                            } else {
                                0.08f
                            }
                            val dayLabel = day.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault())
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = if (ml >= 1000) String.format(Locale.US, "%.1fL", ml / 1000f) else "$ml",
                                    fontSize = 10.sp,
                                    color = GalarmTextSecondary,
                                    style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                                )
                                Spacer(Modifier.height(4.dp))
                                Box(
                                    modifier = Modifier
                                        .width(18.dp)
                                        .height((64 * ratio).dp)
                                        .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                                        .background(if (ml >= config.dailyGoalMl) EmeraldSuccess else WaterCyanAccent)
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = dayLabel,
                                    fontSize = 11.sp,
                                    fontWeight = if (day == LocalDate.now()) FontWeight.Bold else FontWeight.Normal,
                                    color = if (day == LocalDate.now()) GalarmBlue else GalarmTextSecondary
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "Today's Intake Log (${todayLogs.size})",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = GalarmTextSecondary
            )
        }

        if (todayLogs.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = GalarmCardWhite),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        Text(
                            "No water logged yet today. Tap +${config.cupSizeMl} ml above to log your first glass!",
                            color = GalarmTextSecondary,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        } else {
            items(todayLogs, key = { it.id }) { log ->
                val loggedAt = Instant.ofEpochMilli(log.timestampMillis)
                    .atZone(ZoneId.systemDefault())
                    .toLocalTime()
                    .format(timeFormatter)

                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = GalarmCardWhite),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFE0F2FE)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.LocalDrink,
                                contentDescription = null,
                                tint = WaterCyanAccent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "+${log.amountMl} ml",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = GalarmTextPrimary,
                                style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                            )
                            Text(
                                text = "Logged at $loggedAt",
                                fontSize = 12.sp,
                                color = GalarmTextSecondary
                            )
                        }
                        IconButton(
                            onClick = { waterVm.deleteLog(log) },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "Remove", tint = GalarmTextSecondary)
                        }
                    }
                }
            }
        }
    }

    if (showCustomDrinkDialog) {
        AlertDialog(
            onDismissRequest = { showCustomDrinkDialog = false },
            title = { Text("Log Custom Water (ml)") },
            text = {
                OutlinedTextField(
                    value = customDrinkText,
                    onValueChange = { customDrinkText = it.filter(Char::isDigit) },
                    label = { Text("Amount in ml (e.g. 300)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    customDrinkText.toIntOrNull()?.takeIf { it > 0 }?.let { waterVm.logWater(it) }
                    showCustomDrinkDialog = false
                }) { Text("Add", color = GalarmBlue) }
            },
            dismissButton = {
                TextButton(onClick = { showCustomDrinkDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showCustomGoalDialog) {
        AlertDialog(
            onDismissRequest = { showCustomGoalDialog = false },
            title = { Text("Daily Hydration Goal (ml)") },
            text = {
                OutlinedTextField(
                    value = customGoalText,
                    onValueChange = { customGoalText = it.filter(Char::isDigit) },
                    label = { Text("Target ml per day (e.g. 2500)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    customGoalText.toIntOrNull()?.takeIf { it >= 250 }?.let {
                        waterVm.updateSettings(dailyGoalMl = it)
                    }
                    showCustomGoalDialog = false
                }) { Text("Save", color = GalarmBlue) }
            },
            dismissButton = {
                TextButton(onClick = { showCustomGoalDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showCustomIntervalDialog) {
        AlertDialog(
            onDismissRequest = { showCustomIntervalDialog = false },
            title = { Text("Custom Reminder Interval") },
            text = {
                OutlinedTextField(
                    value = customIntervalText,
                    onValueChange = { customIntervalText = it.filter(Char::isDigit) },
                    label = { Text("Interval in minutes (e.g. 40)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    customIntervalText.toIntOrNull()?.takeIf { it >= 5 }?.let {
                        waterVm.updateSettings(intervalMinutes = it)
                    }
                    showCustomIntervalDialog = false
                }) { Text("Save", color = GalarmBlue) }
            },
            dismissButton = {
                TextButton(onClick = { showCustomIntervalDialog = false }) { Text("Cancel") }
            }
        )
    }
}

private fun format12Hour(hour24: Int, minute: Int): String {
    val h12 = when {
        hour24 == 0 -> 12
        hour24 > 12 -> hour24 - 12
        else -> hour24
    }
    val amPm = if (hour24 >= 12) "PM" else "AM"
    return String.format(Locale.getDefault(), "%02d:%02d %s", h12, minute, amPm)
}
