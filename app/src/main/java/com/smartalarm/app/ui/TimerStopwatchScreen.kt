package com.smartalarm.app.ui

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smartalarm.app.timer.TimerReceiver
import kotlinx.coroutines.delay
import java.util.Locale

@Composable
fun TimerStopwatchScreen() {
    var modeTab by remember { mutableIntStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(GalarmCanvasBg)
    ) {
        TabRow(selectedTabIndex = modeTab, containerColor = GalarmCardWhite) {
            Tab(
                selected = modeTab == 0,
                onClick = { modeTab = 0 },
                text = { Text("Countdown Timer", fontWeight = FontWeight.SemiBold) }
            )
            Tab(
                selected = modeTab == 1,
                onClick = { modeTab = 1 },
                text = { Text("Stopwatch", fontWeight = FontWeight.SemiBold) }
            )
        }

        if (modeTab == 0) {
            CountdownTimerPanel()
        } else {
            StopwatchPanel()
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CountdownTimerPanel() {
    val context = LocalContext.current

    var labelText by remember { mutableStateOf("") }
    var hoursInput by remember { mutableStateOf("0") }
    var minutesInput by remember { mutableStateOf("5") }
    var secondsInput by remember { mutableStateOf("0") }

    var totalDurationMs by remember { mutableLongStateOf(5 * 60_000L) }
    var remainingMs by remember { mutableLongStateOf(5 * 60_000L) }
    var endRealtimeMs by remember { mutableLongStateOf(0L) }
    var isRunning by remember { mutableStateOf(false) }

    fun scheduleBackgroundTimer(triggerAtMillis: Long, label: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, TimerReceiver::class.java).apply {
            putExtra(TimerReceiver.EXTRA_LABEL, label.ifBlank { "Countdown Timer Finished" })
        }
        val pending = PendingIntent.getBroadcast(
            context,
            6600,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
        runCatching {
            if (canExact) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
            }
        }
    }

    fun cancelBackgroundTimer() {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, TimerReceiver::class.java)
        val pending = PendingIntent.getBroadcast(
            context,
            6600,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pending)
    }

    LaunchedEffect(isRunning, endRealtimeMs) {
        while (isRunning) {
            val left = (endRealtimeMs - System.currentTimeMillis()).coerceAtLeast(0L)
            remainingMs = left
            if (left == 0L) {
                isRunning = false
                break
            }
            delay(200L)
        }
    }

    val progress = if (totalDurationMs > 0L) {
        (remainingMs.toFloat() / totalDurationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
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
                    OutlinedTextField(
                        value = labelText,
                        onValueChange = { labelText = it },
                        placeholder = { Text("Timer Label (e.g., Tea, Workout, Break)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(Modifier.height(20.dp))

                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(210.dp)) {
                        CircularProgressIndicator(
                            progress = { 1f },
                            modifier = Modifier.fillMaxSize(),
                            color = Color(0xFFD6ECFF),
                            strokeWidth = 12.dp
                        )
                        CircularProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxSize(),
                            color = if (remainingMs == 0L && totalDurationMs > 0L) GalarmCoralAccent else GalarmBlue,
                            strokeWidth = 12.dp
                        )
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = formatDurationHhMmSs(remainingMs),
                                fontSize = 36.sp,
                                fontWeight = FontWeight.Bold,
                                color = GalarmTextPrimary,
                                style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                            )
                            Text(
                                text = when {
                                    isRunning -> "Running"
                                    remainingMs == 0L && totalDurationMs > 0L -> "Time's Up!"
                                    remainingMs < totalDurationMs -> "Paused"
                                    else -> "Ready"
                                },
                                fontSize = 13.sp,
                                color = GalarmBlue,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Spacer(Modifier.height(20.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                if (isRunning) {
                                    isRunning = false
                                    cancelBackgroundTimer()
                                } else {
                                    val startMs = if (remainingMs > 0L) remainingMs else totalDurationMs
                                    if (startMs > 0L) {
                                        remainingMs = startMs
                                        val targetAt = System.currentTimeMillis() + startMs
                                        endRealtimeMs = targetAt
                                        isRunning = true
                                        scheduleBackgroundTimer(targetAt, labelText)
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isRunning) Color(0xFFF59E0B) else GalarmBlue
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1.2f).height(48.dp)
                        ) {
                            Icon(
                                if (isRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = null
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(if (isRunning) "Pause" else "Start", fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = {
                                totalDurationMs += 60_000L
                                remainingMs += 60_000L
                                if (isRunning) {
                                    endRealtimeMs += 60_000L
                                    scheduleBackgroundTimer(endRealtimeMs, labelText)
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(0.9f).height(48.dp)
                        ) {
                            Text("+1 Min", fontWeight = FontWeight.SemiBold)
                        }

                        OutlinedButton(
                            onClick = {
                                isRunning = false
                                cancelBackgroundTimer()
                                remainingMs = totalDurationMs
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(0.9f).height(48.dp)
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(2.dp))
                            Text("Reset")
                        }
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = GalarmCardWhite),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Quick Presets",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = GalarmTextSecondary
                    )
                    val presets = listOf(
                        "1m" to 60_000L,
                        "3m" to 180_000L,
                        "5m" to 300_000L,
                        "10m" to 600_000L,
                        "15m" to 900_000L,
                        "30m" to 1_800_000L,
                        "45m" to 2_700_000L,
                        "1 hr" to 3_600_000L
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        presets.forEach { (label, ms) ->
                            FilterChip(
                                selected = totalDurationMs == ms && !isRunning,
                                onClick = {
                                    isRunning = false
                                    cancelBackgroundTimer()
                                    totalDurationMs = ms
                                    remainingMs = ms
                                    val totalSecs = (ms / 1000L).toInt()
                                    hoursInput = (totalSecs / 3600).toString()
                                    minutesInput = ((totalSecs % 3600) / 60).toString()
                                    secondsInput = (totalSecs % 60).toString()
                                },
                                label = { Text(label) }
                            )
                        }
                    }

                    HorizontalDivider(color = Color(0xFFF1F5F9))

                    Text(
                        text = "Custom Duration",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = GalarmTextSecondary
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = hoursInput,
                            onValueChange = { if (it.length <= 2) hoursInput = it.filter(Char::isDigit) },
                            label = { Text("Hrs") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = minutesInput,
                            onValueChange = { if (it.length <= 2) minutesInput = it.filter(Char::isDigit) },
                            label = { Text("Min") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = secondsInput,
                            onValueChange = { if (it.length <= 2) secondsInput = it.filter(Char::isDigit) },
                            label = { Text("Sec") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                val h = (hoursInput.toIntOrNull() ?: 0).coerceIn(0, 99)
                                val m = (minutesInput.toIntOrNull() ?: 0).coerceIn(0, 59)
                                val s = (secondsInput.toIntOrNull() ?: 0).coerceIn(0, 59)
                                val newMs = ((h * 3600L) + (m * 60L) + s) * 1000L
                                if (newMs > 0L) {
                                    isRunning = false
                                    cancelBackgroundTimer()
                                    totalDurationMs = newMs
                                    remainingMs = newMs
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = GalarmBlue),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.height(52.dp)
                        ) {
                            Text("Set", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StopwatchPanel() {
    var isRunning by remember { mutableStateOf(false) }
    var accumulatedMs by remember { mutableLongStateOf(0L) }
    var startAnchorMs by remember { mutableLongStateOf(0L) }
    var displayMs by remember { mutableLongStateOf(0L) }
    val laps = remember { mutableStateListOf<Pair<Long, Long>>() }

    LaunchedEffect(isRunning, startAnchorMs) {
        while (isRunning) {
            displayMs = accumulatedMs + (System.currentTimeMillis() - startAnchorMs)
            delay(35L)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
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
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = formatStopwatchMs(displayMs),
                        fontSize = 44.sp,
                        fontWeight = FontWeight.Bold,
                        color = GalarmTextPrimary,
                        style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                    )
                    Spacer(Modifier.height(20.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                if (isRunning) {
                                    accumulatedMs += System.currentTimeMillis() - startAnchorMs
                                    displayMs = accumulatedMs
                                    isRunning = false
                                } else {
                                    startAnchorMs = System.currentTimeMillis()
                                    isRunning = true
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isRunning) Color(0xFFF59E0B) else GalarmBlue
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1.2f).height(48.dp)
                        ) {
                            Icon(
                                if (isRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = null
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(if (isRunning) "Pause" else "Start", fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = {
                                if (displayMs > 0L) {
                                    val prevTotal = laps.firstOrNull()?.second ?: 0L
                                    laps.add(0, (displayMs - prevTotal) to displayMs)
                                }
                            },
                            enabled = isRunning,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(0.9f).height(48.dp)
                        ) {
                            Icon(Icons.Default.Flag, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Lap")
                        }

                        OutlinedButton(
                            onClick = {
                                isRunning = false
                                accumulatedMs = 0L
                                displayMs = 0L
                                laps.clear()
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(0.9f).height(48.dp)
                        ) {
                            Text("Reset")
                        }
                    }
                }
            }
        }

        if (laps.isNotEmpty()) {
            item {
                Text(
                    text = "Laps (${laps.size})",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = GalarmTextSecondary
                )
            }
            itemsIndexed(laps) { idx, (splitMs, totalMs) ->
                val lapNumber = laps.size - idx
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = GalarmCardWhite),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Lap $lapNumber",
                            fontWeight = FontWeight.Bold,
                            color = GalarmBlue
                        )
                        Text(
                            text = "+${formatStopwatchMs(splitMs)}",
                            color = GalarmTextSecondary,
                            fontSize = 14.sp,
                            style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                        )
                        Text(
                            text = formatStopwatchMs(totalMs),
                            fontWeight = FontWeight.SemiBold,
                            color = GalarmTextPrimary,
                            style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                        )
                    }
                }
            }
        }
    }
}

private fun formatDurationHhMmSs(millis: Long): String {
    val totalSeconds = (millis + 999L) / 1000L
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return String.format(Locale.getDefault(), "%02d:%02d:%02d", hours, minutes, seconds)
}

private fun formatStopwatchMs(millis: Long): String {
    val totalSeconds = millis / 1000L
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    val centiseconds = (millis % 1000L) / 10L
    return String.format(Locale.getDefault(), "%02d:%02d.%02d", minutes, seconds, centiseconds)
}
