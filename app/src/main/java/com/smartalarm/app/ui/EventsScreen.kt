package com.smartalarm.app.ui

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.EventNote
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smartalarm.app.data.AlarmEntity
import com.smartalarm.app.data.AppPreferencesStore
import com.smartalarm.app.data.CategoryEntity
import com.smartalarm.app.data.UserSettings
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun EventsScreen(
    allAlarms: List<AlarmEntity>,
    categories: List<CategoryEntity>,
    settings: UserSettings,
    onCreateInCategory: (String) -> Unit,
    onEditAlarm: (AlarmEntity) -> Unit,
    onToggleAlarm: (AlarmEntity, Boolean) -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val dateFmt = remember { DateTimeFormatter.ofPattern("EEE, MMM dd") }

    val visibleCategories = remember(categories, settings.hiddenEventCategories) {
        categories.filter { it.name.trim().lowercase() !in settings.hiddenEventCategories }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(GalarmCanvasBg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Categories shown on Events page",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = GalarmTextSecondary
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(categories, key = { it.id }) { cat ->
                        val isShown = cat.name.trim().lowercase() !in settings.hiddenEventCategories
                        FilterChip(
                            selected = isShown,
                            onClick = {
                                HapticsHelper.tick(view, settings.hapticsEnabled)
                                AppPreferencesStore.toggleEventCategoryVisibility(context, cat.name)
                            },
                            label = { Text(cat.name) }
                        )
                    }
                }
            }
        }

        if (visibleCategories.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = GalarmCardWhite),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(28.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                Icons.Default.EventNote,
                                contentDescription = null,
                                tint = GalarmBlue,
                                modifier = Modifier.size(32.dp)
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "Select one or more categories above to view their cards here.",
                                color = GalarmTextSecondary,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }
        } else {
            items(visibleCategories, key = { it.id }) { category ->
                val catAlarms = allAlarms
                    .filter { it.categoryName.equals(category.name, ignoreCase = true) }
                    .sortedWith(compareBy({ it.hour }, { it.minute }))
                val accent = categoryAccentColor(category.name)
                val defaultVol = settings.volumeForCategory(category.name)

                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = GalarmCardWhite),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        // Category Card Header with + Add button that auto-selects this category
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(accent)
                                )
                                Column {
                                    Text(
                                        text = category.name,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = GalarmTextPrimary
                                    )
                                    Text(
                                        text = "${catAlarms.size} alarm(s) • Default vol $defaultVol%",
                                        fontSize = 11.sp,
                                        color = GalarmTextSecondary
                                    )
                                }
                            }
                            TextButton(
                                onClick = {
                                    HapticsHelper.click(view, settings.hapticsEnabled)
                                    onCreateInCategory(category.name)
                                }
                            ) {
                                Icon(
                                    Icons.Default.Add,
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = " Add",
                                    color = accent,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }
                        }

                        HorizontalDivider(color = GalarmDividerColor)

                        if (catAlarms.isEmpty()) {
                            Text(
                                text = "No ${category.name} alarms yet. Tap + Add to create one directly in ${category.name}.",
                                fontSize = 12.sp,
                                color = GalarmTextSecondary,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                            )
                        } else {
                            catAlarms.forEachIndexed { idx, alarm ->
                                val h12 = when {
                                    alarm.hour == 0 -> 12
                                    alarm.hour > 12 -> alarm.hour - 12
                                    else -> alarm.hour
                                }
                                val amPm = if (alarm.hour >= 12) "PM" else "AM"
                                val nextTrigger = alarm.snoozeUntilMillis ?: alarm.nextTriggerMillis
                                val dateStr = nextTrigger?.let { ms ->
                                    Instant.ofEpochMilli(ms)
                                        .atZone(ZoneId.systemDefault())
                                        .toLocalDate()
                                        .format(dateFmt)
                                } ?: alarm.startDateIso

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(IntrinsicSize.Min)
                                        .clickable {
                                            HapticsHelper.click(view, settings.hapticsEnabled)
                                            onEditAlarm(alarm)
                                        }
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(4.dp)
                                            .fillMaxHeight()
                                            .background(accent)
                                    )
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = alarm.title,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = GalarmTextPrimary,
                                                lineHeight = 18.sp,
                                                maxLines = 3
                                            )
                                            Spacer(Modifier.height(2.dp))
                                            Row(verticalAlignment = Alignment.Bottom) {
                                                Text(
                                                    text = String.format(
                                                        Locale.getDefault(),
                                                        "%02d:%02d",
                                                        h12,
                                                        alarm.minute
                                                    ),
                                                    fontSize = 18.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = GalarmTextPrimary,
                                                    style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                                                )
                                                Spacer(Modifier.width(5.dp))
                                                Text(
                                                    text = "$amPm • $dateStr",
                                                    fontSize = 11.sp,
                                                    color = GalarmTextSecondary
                                                )
                                            }
                                            Text(
                                                text = alarm.recurrenceType.displayName,
                                                fontSize = 11.sp,
                                                color = accent,
                                                fontWeight = FontWeight.Medium
                                            )
                                        }
                                        Switch(
                                            checked = alarm.isEnabled,
                                            onCheckedChange = {
                                                HapticsHelper.tick(view, settings.hapticsEnabled)
                                                onToggleAlarm(alarm, it)
                                            },
                                            colors = SwitchDefaults.colors(
                                                checkedThumbColor = Color.White,
                                                checkedTrackColor = GalarmBlue
                                            )
                                        )
                                    }
                                }
                                if (idx < catAlarms.lastIndex) {
                                    HorizontalDivider(color = GalarmDividerColor)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
