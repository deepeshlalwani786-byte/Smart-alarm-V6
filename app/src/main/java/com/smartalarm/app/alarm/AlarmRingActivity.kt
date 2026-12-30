package com.smartalarm.app.alarm

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.smartalarm.app.data.AlarmEntity
import com.smartalarm.app.data.AppDatabase
import com.smartalarm.app.data.AppPreferencesStore
import com.smartalarm.app.ui.GalarmBlue
import com.smartalarm.app.ui.HapticsHelper
import com.smartalarm.app.ui.SmartAlarmTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

class AlarmRingActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        configureLockScreenWindow()
        super.onCreate(savedInstanceState)

        val alarmId = intent.getIntExtra("ALARM_ID", -1)

        setContent {
            val settings by AppPreferencesStore.observe(applicationContext).collectAsState()
            SmartAlarmTheme(settings = settings) {
                var alarm by remember { mutableStateOf<AlarmEntity?>(null) }
                val scope = rememberCoroutineScope()

                LaunchedEffect(alarmId) {
                    alarm = withContext(Dispatchers.IO) {
                        AppDatabase.getInstance(applicationContext).alarmDao().getAlarmById(alarmId)
                    }
                }

                val volumePercent = remember(alarm, settings) {
                    val cat = alarm?.categoryName ?: "Personal"
                    settings.effectiveVolumeForAlarm(alarmId, cat)
                }

                AlarmRingScreen(
                    alarm = alarm,
                    volumePercent = volumePercent,
                    hapticsEnabled = settings.hapticsEnabled,
                    onDismiss = {
                        stopAlarmService()
                        finishAndRemoveTask()
                    },
                    onSnooze = { minutes ->
                        scope.launch(Dispatchers.IO) {
                            val current = alarm
                            if (current != null && minutes > 0) {
                                val snoozeAt = System.currentTimeMillis() + minutes * 60_000L
                                val updated = current.copy(
                                    isEnabled = true,
                                    snoozeUntilMillis = snoozeAt
                                )
                                AppDatabase.getInstance(applicationContext)
                                    .alarmDao()
                                    .upsertAlarm(updated)
                                AlarmScheduler.schedule(applicationContext, updated)
                            }
                            withContext(Dispatchers.Main) {
                                stopAlarmService()
                                finishAndRemoveTask()
                            }
                        }
                    }
                )
            }
        }
    }

    private fun configureLockScreenWindow() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        }
        @Suppress("DEPRECATION")
        window.addFlags(
            WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
                WindowManager.LayoutParams.FLAG_ALLOW_LOCK_WHILE_SCREEN_ON
        )
    }

    private fun stopAlarmService() {
        startService(Intent(this, AlarmService::class.java).apply {
            action = AlarmService.ACTION_STOP
        })
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AlarmRingScreen(
    alarm: AlarmEntity?,
    volumePercent: Int,
    hapticsEnabled: Boolean,
    onDismiss: () -> Unit,
    onSnooze: (Int) -> Unit
) {
    val view = LocalView.current
    var showCustomSnooze by remember { mutableStateOf(false) }
    var customMinutesText by remember { mutableStateOf("") }

    val snoozePresets = listOf(
        "5m" to 5,
        "10m" to 10,
        "15m" to 15,
        "1 hr" to 60,
        "4 hrs" to 240,
        "1 day" to 1440,
        "1 week" to 10080
    )

    val infiniteTransition = rememberInfiniteTransition(label = "ringing")
    val bellAngle by infiniteTransition.animateFloat(
        initialValue = -16f,
        targetValue = 16f,
        animationSpec = infiniteRepeatable(
            animation = tween(220, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bellAngle"
    )
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.65f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulseScale"
    )
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulseAlpha"
    )

    val primary = GalarmBlue
    val hasPhoto = !alarm?.photoPath.isNullOrBlank()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(primary, Color(0xFF0A2540))
                )
            )
    ) {
        // TOP HALF (50%): Ringing Animation + Live Tabular Clock + Category + Title + Volume
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .statusBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(104.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(80.dp)
                            .scale(pulseScale)
                            .alpha(pulseAlpha)
                            .background(Color.White.copy(alpha = 0.45f), CircleShape)
                    )
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.2f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f)),
                        modifier = Modifier.size(72.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.NotificationsActive,
                                contentDescription = "Alarm Ringing",
                                tint = Color.White,
                                modifier = Modifier
                                    .size(38.dp)
                                    .rotate(bellAngle)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                Text(
                    text = (alarm?.categoryName ?: "Alarm").uppercase(),
                    color = Color(0xFFBAE6FD),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.4.sp
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = alarm?.let {
                        val h12 = when {
                            it.hour == 0 -> 12
                            it.hour > 12 -> it.hour - 12
                            else -> it.hour
                        }
                        val amPm = if (it.hour >= 12) "PM" else "AM"
                        String.format(Locale.getDefault(), "%02d:%02d %s", h12, it.minute, amPm)
                    } ?: "--:--",
                    color = Color.White,
                    fontSize = 48.sp,
                    fontWeight = FontWeight.Bold,
                    style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = alarm?.title ?: "Alarm Ringing",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    maxLines = 3
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.VolumeUp,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.8f),
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "$volumePercent% volume" +
                            if (alarm?.speakTitleOnRing == true) " • Voice on" else "",
                        color = Color.White.copy(alpha = 0.82f),
                        fontSize = 12.sp
                    )
                }
            }
        }

        // BOTTOM HALF (50%): Ringing Photo (if attached) + Frosted Control Dock (works on lock screen)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .background(Color(0xFF0A2540))
        ) {
            if (hasPhoto) {
                AsyncImage(
                    model = File(alarm!!.photoPath!!),
                    contentDescription = "Alarm Photo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.14f),
                                    Color.Black.copy(alpha = 0.42f),
                                    Color.Black.copy(alpha = 0.72f)
                                )
                            )
                        )
                )
            }

            Surface(
                shape = RoundedCornerShape(22.dp),
                color = Color(0xFF0F172A).copy(alpha = if (hasPhoto) 0.80f else 0.65f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(14.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp)
                ) {
                    alarm?.defaultSnoozeMinutes?.let { defaultMins ->
                        Button(
                            onClick = {
                                HapticsHelper.click(view, hapticsEnabled)
                                onSnooze(defaultMins)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = primary),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                        ) {
                            Text(
                                "Quick Snooze ($defaultMins mins)",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                    }

                    Text(
                        "More Snooze Options",
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(Modifier.height(8.dp))

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        snoozePresets.forEach { (label, mins) ->
                            FilledTonalButton(
                                onClick = {
                                    HapticsHelper.tick(view, hapticsEnabled)
                                    onSnooze(mins)
                                },
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                HapticsHelper.tick(view, hapticsEnabled)
                                showCustomSnooze = !showCustomSnooze
                            },
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.5f)),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Custom", color = Color.White, fontSize = 12.sp)
                        }
                    }

                    if (showCustomSnooze) {
                        Spacer(Modifier.height(10.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = customMinutesText,
                                onValueChange = { customMinutesText = it.filter(Char::isDigit) },
                                label = { Text("Minutes", color = Color.White) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.width(130.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White,
                                    focusedBorderColor = primary,
                                    unfocusedBorderColor = Color.White.copy(alpha = 0.5f)
                                )
                            )
                            Button(
                                onClick = {
                                    HapticsHelper.click(view, hapticsEnabled)
                                    customMinutesText.toIntOrNull()?.takeIf { it > 0 }?.let(onSnooze)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = primary),
                                modifier = Modifier.height(50.dp)
                            ) {
                                Text("Snooze", fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = {
                            HapticsHelper.confirm(view, hapticsEnabled)
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE53935)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        Text("DISMISS ALARM", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
