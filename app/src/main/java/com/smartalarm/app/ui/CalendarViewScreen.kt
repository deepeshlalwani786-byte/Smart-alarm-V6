package com.smartalarm.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smartalarm.app.data.AlarmEntity
import com.smartalarm.app.domain.RecurrenceEngine
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarViewScreen(
    allAlarms: List<AlarmEntity>,
    selectedDate: LocalDate,
    alarmsForSelectedDate: List<AlarmEntity>,
    onSelectDate: (LocalDate) -> Unit,
    onCreateForDate: (LocalDate) -> Unit,
    onEditAlarm: (AlarmEntity) -> Unit,
    onToggleAlarm: (AlarmEntity, Boolean) -> Unit
) {
    val view = LocalView.current
    val settings = LocalUserSettings.current
    // 0 = Month, 1 = Week
    var calendarMode by remember { mutableIntStateOf(0) }
    var displayedMonth by remember(selectedDate) {
        mutableStateOf(YearMonth.from(selectedDate))
    }
    var weekAnchorDate by remember(selectedDate) { mutableStateOf(selectedDate) }

    val today = remember { LocalDate.now() }
    val selectedDateFormatter = remember { DateTimeFormatter.ofPattern("EEE, dd MMM yyyy") }
    val weekRangeFormatter = remember { DateTimeFormatter.ofPattern("MMM d") }

    val countsByDate = remember(allAlarms, displayedMonth) {
        val map = mutableMapOf<LocalDate, Int>()
        for (day in 1..displayedMonth.lengthOfMonth()) {
            val d = displayedMonth.atDay(day)
            val count = allAlarms.count { RecurrenceEngine.occursOnDate(it, d) }
            if (count > 0) map[d] = count
        }
        map
    }

    val weekDays = remember(weekAnchorDate) {
        val offsetToSunday = weekAnchorDate.dayOfWeek.value % 7
        val sunday = weekAnchorDate.minusDays(offsetToSunday.toLong())
        (0L..6L).map { sunday.plusDays(it) }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(GalarmCanvasBg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Month / Week Switcher
        item {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = calendarMode == 0,
                    onClick = {
                        HapticsHelper.tick(view, settings.hapticsEnabled)
                        calendarMode = 0
                    },
                    shape = SegmentedButtonDefaults.itemShape(0, 2),
                    label = { Text("Month") }
                )
                SegmentedButton(
                    selected = calendarMode == 1,
                    onClick = {
                        HapticsHelper.tick(view, settings.hapticsEnabled)
                        calendarMode = 1
                        weekAnchorDate = selectedDate
                    },
                    shape = SegmentedButtonDefaults.itemShape(1, 2),
                    label = { Text("Week") }
                )
            }
        }

        if (calendarMode == 0) {
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = GalarmCardWhite),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            IconButton(
                                onClick = {
                                    HapticsHelper.tick(view, settings.hapticsEnabled)
                                    displayedMonth = displayedMonth.minusMonths(1)
                                },
                                modifier = Modifier.size(44.dp)
                            ) {
                                Icon(Icons.Default.ChevronLeft, contentDescription = "Previous Month", tint = GalarmBlue)
                            }

                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                val monthTitle = "${
                                    displayedMonth.month.getDisplayName(TextStyle.FULL, Locale.getDefault())
                                } ${displayedMonth.year}"
                                Text(
                                    text = monthTitle,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = GalarmTextPrimary
                                )
                                if (displayedMonth != YearMonth.from(today) || selectedDate != today) {
                                    TextButton(
                                        onClick = {
                                            HapticsHelper.click(view, settings.hapticsEnabled)
                                            displayedMonth = YearMonth.from(today)
                                            weekAnchorDate = today
                                            onSelectDate(today)
                                        },
                                        contentPadding = PaddingValues(0.dp),
                                        modifier = Modifier.height(22.dp)
                                    ) {
                                        Text("Jump to Today", fontSize = 12.sp, color = GalarmBlue)
                                    }
                                }
                            }

                            IconButton(
                                onClick = {
                                    HapticsHelper.tick(view, settings.hapticsEnabled)
                                    displayedMonth = displayedMonth.plusMonths(1)
                                },
                                modifier = Modifier.size(44.dp)
                            ) {
                                Icon(Icons.Default.ChevronRight, contentDescription = "Next Month", tint = GalarmBlue)
                            }
                        }

                        Spacer(Modifier.height(6.dp))

                        val weekHeaders = listOf("SUN", "MON", "TUE", "WED", "THU", "FRI", "SAT")
                        Row(modifier = Modifier.fillMaxWidth()) {
                            weekHeaders.forEachIndexed { idx, label ->
                                Text(
                                    text = label,
                                    modifier = Modifier.weight(1f),
                                    textAlign = TextAlign.Center,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (idx == 0) GalarmCoralAccent else GalarmTextSecondary
                                )
                            }
                        }

                        Spacer(Modifier.height(4.dp))

                        val firstOfMonth = displayedMonth.atDay(1)
                        val leadingBlanks = firstOfMonth.dayOfWeek.value % 7
                        val daysInMonth = displayedMonth.lengthOfMonth()
                        val totalCells = ((leadingBlanks + daysInMonth + 6) / 7) * 7

                        for (rowStart in 0 until totalCells step 7) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp),
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                for (offset in 0 until 7) {
                                    val cellIndex = rowStart + offset
                                    val dayNum = cellIndex - leadingBlanks + 1
                                    if (dayNum !in 1..daysInMonth) {
                                        Box(modifier = Modifier.weight(1f).aspectRatio(1f))
                                    } else {
                                        val cellDate = displayedMonth.atDay(dayNum)
                                        val isSelected = cellDate == selectedDate
                                        val isToday = cellDate == today
                                        val alarmCount = countsByDate[cellDate] ?: 0

                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = when {
                                                isSelected -> GalarmBlue
                                                alarmCount > 0 -> GalarmPrimaryContainer
                                                else -> Color.Transparent
                                            },
                                            border = if (isToday && !isSelected) {
                                                BorderStroke(1.5.dp, GalarmBlue)
                                            } else null,
                                            modifier = Modifier
                                                .weight(1f)
                                                .aspectRatio(1f)
                                                .clickable {
                                                    HapticsHelper.tick(view, settings.hapticsEnabled)
                                                    onSelectDate(cellDate)
                                                }
                                        ) {
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.Center,
                                                modifier = Modifier.fillMaxSize()
                                            ) {
                                                Text(
                                                    text = dayNum.toString(),
                                                    fontSize = 14.sp,
                                                    fontWeight = if (isSelected || isToday || alarmCount > 0) {
                                                        FontWeight.Bold
                                                    } else FontWeight.Normal,
                                                    style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                                    color = when {
                                                        isSelected -> Color.White
                                                        offset == 0 -> GalarmCoralAccent
                                                        else -> GalarmTextPrimary
                                                    }
                                                )
                                                if (alarmCount > 0) {
                                                    Spacer(Modifier.height(2.dp))
                                                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                                        repeat(minOf(alarmCount, 3)) {
                                                            Box(
                                                                modifier = Modifier
                                                                    .size(5.dp)
                                                                    .clip(CircleShape)
                                                                    .background(if (isSelected) Color.White else GalarmBlue)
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
                }
            }
        } else {
            // WEEK VIEW CARD
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = GalarmCardWhite),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            IconButton(
                                onClick = {
                                    HapticsHelper.tick(view, settings.hapticsEnabled)
                                    weekAnchorDate = weekAnchorDate.minusWeeks(1)
                                },
                                modifier = Modifier.size(44.dp)
                            ) {
                                Icon(Icons.Default.ChevronLeft, contentDescription = "Previous Week", tint = GalarmBlue)
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "${weekDays.first().format(weekRangeFormatter)} – ${weekDays.last().format(weekRangeFormatter)}",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = GalarmTextPrimary
                                )
                                TextButton(
                                    onClick = {
                                        HapticsHelper.click(view, settings.hapticsEnabled)
                                        weekAnchorDate = today
                                        onSelectDate(today)
                                    },
                                    contentPadding = PaddingValues(0.dp),
                                    modifier = Modifier.height(22.dp)
                                ) {
                                    Text("This Week", fontSize = 12.sp, color = GalarmBlue)
                                }
                            }
                            IconButton(
                                onClick = {
                                    HapticsHelper.tick(view, settings.hapticsEnabled)
                                    weekAnchorDate = weekAnchorDate.plusWeeks(1)
                                },
                                modifier = Modifier.size(44.dp)
                            ) {
                                Icon(Icons.Default.ChevronRight, contentDescription = "Next Week", tint = GalarmBlue)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            weekDays.forEach { day ->
                                val dayCount = allAlarms.count { RecurrenceEngine.occursOnDate(it, day) }
                                val isSelected = day == selectedDate
                                val isToday = day == today
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = when {
                                        isSelected -> GalarmBlue
                                        dayCount > 0 -> GalarmPrimaryContainer
                                        else -> GalarmCanvasBg
                                    },
                                    border = if (isToday && !isSelected) BorderStroke(1.5.dp, GalarmBlue) else null,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable {
                                            HapticsHelper.tick(view, settings.hapticsEnabled)
                                            onSelectDate(day)
                                        }
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.padding(vertical = 8.dp)
                                    ) {
                                        Text(
                                            text = day.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()).take(1),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSelected) Color.White.copy(alpha = 0.85f) else GalarmTextSecondary
                                        )
                                        Text(
                                            text = day.dayOfMonth.toString(),
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSelected) Color.White else GalarmTextPrimary,
                                            style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                                        )
                                        Text(
                                            text = if (dayCount > 0) "$dayCount" else "–",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (isSelected) Color.White else if (dayCount > 0) GalarmBlue else GalarmTextSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (calendarMode == 1) {
            // Day-by-day overview across the entire selected week
            weekDays.forEach { day ->
                val dayAlarms = allAlarms
                    .filter { RecurrenceEngine.occursOnDate(it, day) }
                    .sortedWith(compareBy({ it.hour }, { it.minute }))
                item(key = "wk_${day}") {
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = GalarmCardWhite),
                        border = if (day == today) BorderStroke(1.5.dp, GalarmBlue) else null,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = day.format(selectedDateFormatter) + if (day == today) " • Today" else "",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (day == today) GalarmBlue else GalarmTextPrimary
                                )
                                TextButton(
                                    onClick = {
                                        HapticsHelper.click(view, settings.hapticsEnabled)
                                        onCreateForDate(day)
                                    },
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                                ) {
                                    Text("+ Add", fontSize = 12.sp, color = GalarmBlue, fontWeight = FontWeight.Bold)
                                }
                            }
                            if (dayAlarms.isEmpty()) {
                                Text(
                                    text = "No alarms",
                                    fontSize = 12.sp,
                                    color = GalarmTextSecondary
                                )
                            } else {
                                dayAlarms.forEach { alarm ->
                                    CalendarCompactAlarmRow(
                                        alarm = alarm,
                                        selectedDate = day,
                                        onEditAlarm = onEditAlarm,
                                        onToggleAlarm = onToggleAlarm
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Alarms on ${selectedDate.format(selectedDateFormatter)}",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = GalarmTextSecondary
                    )
                    Text(
                        text = "${alarmsForSelectedDate.size} alarm(s)",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = GalarmBlue
                    )
                }
            }

            if (alarmsForSelectedDate.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = GalarmCardWhite),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "No alarms scheduled for this date.",
                                color = GalarmTextSecondary,
                                fontSize = 13.sp
                            )
                            Spacer(Modifier.height(10.dp))
                            OutlinedButton(
                                onClick = {
                                    HapticsHelper.click(view, settings.hapticsEnabled)
                                    onCreateForDate(selectedDate)
                                },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.height(44.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Add Alarm on This Date", color = GalarmBlue, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            } else {
                items(alarmsForSelectedDate, key = { "${it.id}_$selectedDate" }) { alarm ->
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = GalarmCardWhite),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        CalendarCompactAlarmRow(
                            alarm = alarm,
                            selectedDate = selectedDate,
                            onEditAlarm = onEditAlarm,
                            onToggleAlarm = onToggleAlarm
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarCompactAlarmRow(
    alarm: AlarmEntity,
    selectedDate: LocalDate,
    onEditAlarm: (AlarmEntity) -> Unit,
    onToggleAlarm: (AlarmEntity, Boolean) -> Unit
) {
    val view = LocalView.current
    val settings = LocalUserSettings.current
    val isSkippedOnThisDate = alarm.skippedDateIso == selectedDate.toString()
    val h12 = when {
        alarm.hour == 0 -> 12
        alarm.hour > 12 -> alarm.hour - 12
        else -> alarm.hour
    }
    val amPm = if (alarm.hour >= 12) "PM" else "AM"
    val stripeColor = categoryAccentColor(alarm.categoryName)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .clickable {
                HapticsHelper.click(view, settings.hapticsEnabled)
                onEditAlarm(alarm)
            },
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
                        text = String.format(Locale.getDefault(), "%02d:%02d", h12, alarm.minute),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = GalarmTextPrimary,
                        style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "$amPm • ${alarm.categoryName}",
                        fontSize = 12.sp,
                        color = stripeColor,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Text(
                    text = alarm.recurrenceType.displayName,
                    fontSize = 11.sp,
                    color = GalarmTextSecondary
                )
                if (isSkippedOnThisDate) {
                    Text(
                        text = "Skipped on this date",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = GalarmCoralAccent
                    )
                }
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
}
