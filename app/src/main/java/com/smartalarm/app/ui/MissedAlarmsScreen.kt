package com.smartalarm.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AlarmOn
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smartalarm.app.data.MissedAlarmEntity
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun MissedAlarmsScreen(
    missedAlarms: List<MissedAlarmEntity>,
    onMarkAllRead: () -> Unit,
    onRescheduleAlarm: (Int) -> Unit,
    onDeleteItem: (MissedAlarmEntity) -> Unit,
    onClearAll: () -> Unit
) {
    LaunchedEffect(missedAlarms.size) {
        onMarkAllRead()
    }

    val formatter = remember { DateTimeFormatter.ofPattern("EEE, dd MMM • hh:mm a") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(GalarmCanvasBg)
    ) {
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = GalarmCardWhite),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFD6ECFF)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.HourglassEmpty,
                        contentDescription = null,
                        tint = GalarmBlue,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Missed Alarms Log",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = GalarmTextPrimary
                    )
                    Text(
                        text = "Unanswered alarms are logged automatically",
                        fontSize = 12.sp,
                        color = GalarmTextSecondary
                    )
                }
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(if (missedAlarms.isNotEmpty()) GalarmBlue else Color(0xFFCBD5E1)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = missedAlarms.size.toString(),
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
            }
        }

        if (missedAlarms.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onClearAll) {
                    Icon(
                        Icons.Default.DeleteSweep,
                        contentDescription = null,
                        tint = GalarmCoralAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Clear All Logs", color = GalarmCoralAccent, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        if (missedAlarms.isEmpty()) {
            ActionableEmptyState(
                icon = Icons.Outlined.NotificationsOff,
                title = "No Missed Alarms",
                subtitle = "Any alarm that rings unanswered for 2 minutes will be recorded here."
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(missedAlarms, key = { it.id }) { item ->
                    val schedStr = Instant.ofEpochMilli(item.scheduledMillis)
                        .atZone(ZoneId.systemDefault())
                        .toLocalDateTime()
                        .format(formatter)

                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = GalarmCardWhite),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.title,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = GalarmTextPrimary
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "Scheduled: $schedStr",
                                    fontSize = 13.sp,
                                    color = GalarmCoralAccent,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = "Category: ${item.categoryName}",
                                    fontSize = 12.sp,
                                    color = GalarmTextSecondary
                                )
                            }

                            IconButton(
                                onClick = { onRescheduleAlarm(item.alarmId) },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    Icons.Default.AlarmOn,
                                    contentDescription = "Edit or Re-enable Alarm",
                                    tint = GalarmBlue
                                )
                            }
                            IconButton(
                                onClick = { onDeleteItem(item) },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    Icons.Default.Delete,
                                    contentDescription = "Remove Log",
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
