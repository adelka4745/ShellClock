package com.sova.shellclock

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import java.util.Calendar

@Composable
fun AlarmScreen(scaleMultiplier: Float) {
    val context = LocalContext.current
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    var alarms by remember { mutableStateOf(AlarmStorage.loadAlarms(context)) }
    var showPicker by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        alarms = AlarmStorage.loadAlarms(context)
    }

    // Лаунчер для экспорта
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri: Uri? ->
        uri?.let {
            try {
                val content = buildString {
                    append("[SCA]\n")
                    alarms.forEach { alarm ->
                        append("ALARM: ${alarm.hour}:${alarm.minute}:${alarm.second}|${alarm.isEnabled}\n")
                    }
                }
                context.contentResolver.openOutputStream(it)?.use { stream ->
                    stream.write(content.toByteArray())
                }
            } catch (e: Exception) { }
        }
    }

    // Лаунчер для импорта
    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri?.let {
            try {
                val content = context.contentResolver.openInputStream(it)?.bufferedReader()?.use { reader ->
                    reader.readText()
                } ?: ""
                val normalized = content.replace("\r\n", "\n")
                if (normalized.startsWith("[SCA]")) {
                    val imported = normalized.lines()
                        .filter { it.startsWith("ALARM: ") }
                        .mapNotNull { line ->
                            val clean = line.removePrefix("ALARM: ").trim()
                            val parts = clean.split("|")
                            if (parts.size == 2) {
                                val timeParts = parts[0].split(":")
                                if (timeParts.size == 3) {
                                    val hour = timeParts[0].toIntOrNull() ?: return@mapNotNull null
                                    val minute = timeParts[1].toIntOrNull() ?: return@mapNotNull null
                                    val second = timeParts[2].toIntOrNull() ?: return@mapNotNull null
                                    if (hour !in 0..23 || minute !in 0..59 || second !in 0..59) return@mapNotNull null
                                    AlarmItem(
                                        id = (0..100000).random(),
                                        hour = hour,
                                        minute = minute,
                                        second = second,
                                        isEnabled = parts[1].toBoolean()
                                    )
                                } else null
                            } else null
                        }
                    if (imported.isNotEmpty()) {
                        alarms = alarms + imported
                        AlarmStorage.saveAlarms(context, alarms)
                        imported.forEach { setSystemAlarm(context, alarmManager, it) }
                    }
                }
            } catch (e: Exception) { }
        }
    }

    if (showPicker) {
        AlarmPickerDialog(
            scaleMultiplier = scaleMultiplier,
            onDismiss = { showPicker = false },
            onTimeSelected = { hour, minute, second ->
                val newAlarm = AlarmItem(
                    id = (0..10000).random(),
                    hour = hour,
                    minute = minute,
                    second = second,
                    isEnabled = true
                )
                alarms = alarms + newAlarm
                AlarmStorage.saveAlarms(context, alarms)
                setSystemAlarm(context, alarmManager, newAlarm)
                showPicker = false
            }
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // ШАПКА
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = tr("Будильник"),
                        fontSize = (28 * scaleMultiplier).sp,
                        fontWeight = FontWeight.Bold
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "VR",
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            fontSize = (13 * scaleMultiplier).sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Кнопки импорта/экспорта в верхней панели
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalIconButton(onClick = { exportLauncher.launch("my_alarms.sca") }) {
                        Icon(Icons.Default.FileUpload, contentDescription = tr("Экспорт"))
                    }
                    FilledTonalIconButton(onClick = { importLauncher.launch(arrayOf("text/plain", "*/*")) }) {
                        Icon(Icons.Default.FileDownload, contentDescription = tr("Импорт"))
                    }
                }
            }

            val isVr = remember { isVrHeadset(context) }
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)
            ) {
                Text(
                    text = if (isVr) "${tr("VR-режим")}: ${Build.MODEL} — ${tr("Интерфейс адаптирован для VR-шлема")}"
                    else tr("Будильники работают в VR-шлемах Quest и Pico"),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    fontSize = (13 * scaleMultiplier).sp
                )
            }

            if (alarms.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = tr("Нет будильников"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = (16 * scaleMultiplier).sp
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(alarms, key = { it.id }) { alarm ->
                        ElevatedCard(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(
                                        text = String.format("%02d:%02d:%02d", alarm.hour, alarm.minute, alarm.second),
                                        fontSize = (32 * scaleMultiplier).sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (alarm.isEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Switch(
                                        checked = alarm.isEnabled,
                                        onCheckedChange = { isChecked ->
                                            alarms = alarms.map {
                                                if (it.id == alarm.id) it.copy(isEnabled = isChecked) else it
                                            }
                                            AlarmStorage.saveAlarms(context, alarms)
                                            if (isChecked) setSystemAlarm(context, alarmManager, alarm)
                                            else cancelSystemAlarm(context, alarmManager, alarm)
                                        }
                                    )

                                    IconButton(
                                        onClick = {
                                            cancelSystemAlarm(context, alarmManager, alarm)
                                            alarms = alarms.filter { it.id != alarm.id }
                                            AlarmStorage.saveAlarms(context, alarms)
                                        }
                                    ) {
                                        Icon(
                                            Icons.Default.Delete,
                                            contentDescription = tr("Удалить"),
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // ПЛАВАЮЩАЯ КНОПКА ДОБАВЛЕНИЯ БУДИЛЬНИКА СНИЗУ МЕЖДУ КНОПКАМИ ИМПОРТА/ЭКСПОРТА
        ExtendedFloatingActionButton(
            onClick = { showPicker = true },
            icon = { Icon(Icons.Default.Add, contentDescription = null) },
            text = { Text(tr("Добавить"), fontSize = (15 * scaleMultiplier).sp, fontWeight = FontWeight.Bold) },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(24.dp),
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        )
    }
}

fun addAlarm(context: Context, hour: Int, minute: Int, second: Int) {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    val alarm = AlarmItem(
        id = (0..10000).random(),
        hour = hour,
        minute = minute,
        second = second,
        isEnabled = true
    )
    val alarms = AlarmStorage.loadAlarms(context) + alarm
    AlarmStorage.saveAlarms(context, alarms)
    setSystemAlarm(context, alarmManager, alarm)
}

fun setSystemAlarm(context: Context, alarmManager: AlarmManager, alarm: AlarmItem) {
    if (!alarm.isEnabled) return
    val calendar = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, alarm.hour)
        set(Calendar.MINUTE, alarm.minute)
        set(Calendar.SECOND, alarm.second)
        set(Calendar.MILLISECOND, 0)
        if (timeInMillis <= System.currentTimeMillis()) add(Calendar.DAY_OF_YEAR, 1)
    }
    val intent = Intent(context, AlarmReceiver::class.java).apply { putExtra("ALARM_ID", alarm.id) }
    val pendingIntent = PendingIntent.getBroadcast(context, alarm.id, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    val showIntent = PendingIntent.getActivity(context, alarm.id, Intent(context, MainActivity::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) alarmManager.setAlarmClock(AlarmManager.AlarmClockInfo(calendar.timeInMillis, showIntent), pendingIntent)
        else alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, calendar.timeInMillis, pendingIntent)
    } catch (e: SecurityException) { alarmManager.set(AlarmManager.RTC_WAKEUP, calendar.timeInMillis, pendingIntent) }
}

fun cancelSystemAlarm(context: Context, alarmManager: AlarmManager, alarm: AlarmItem) {
    val intent = Intent(context, AlarmReceiver::class.java)
    val pendingIntent = PendingIntent.getBroadcast(context, alarm.id, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    alarmManager.cancel(pendingIntent)
}

@Composable
fun AlarmPickerDialog(scaleMultiplier: Float, onDismiss: () -> Unit, onTimeSelected: (Int, Int, Int) -> Unit) {
    var selectedHour by remember { mutableIntStateOf(Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) }
    var selectedMinute by remember { mutableIntStateOf(Calendar.getInstance().get(Calendar.MINUTE)) }
    var selectedSecond by remember { mutableIntStateOf(Calendar.getInstance().get(Calendar.SECOND)) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr("Выберите время"), fontSize = (20 * scaleMultiplier).sp) },
        text = { Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Row(modifier = Modifier.height(150.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                AlarmWheelPicker(0..23, selectedHour, { selectedHour = it }, tr("ЧЧ"))
                Text(":", fontSize = (40 * scaleMultiplier).sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                AlarmWheelPicker(0..59, selectedMinute, { selectedMinute = it }, tr("ММ"))
                Text(":", fontSize = (40 * scaleMultiplier).sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                AlarmWheelPicker(0..59, selectedSecond, { selectedSecond = it }, tr("СС"))
            }
        } },
        confirmButton = { TextButton(onClick = { onTimeSelected(selectedHour, selectedMinute, selectedSecond) }) { Text(tr("Применить"), fontSize = (16 * scaleMultiplier).sp) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tr("Отмена"), fontSize = (16 * scaleMultiplier).sp) } }
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AlarmWheelPicker(range: IntRange, value: Int, onValueChange: (Int) -> Unit, label: String) {
    val items = range.toList(); val itemHeight = 50.dp; val height = itemHeight * 3
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = value); val coroutineScope = rememberCoroutineScope()
    LaunchedEffect(value) { if (listState.firstVisibleItemIndex != value) listState.animateScrollToItem(value) }
    LaunchedEffect(listState.isScrollInProgress) { if (!listState.isScrollInProgress) onValueChange(items[listState.firstVisibleItemIndex]) }
    Box(modifier = Modifier.width(80.dp).height(height), contentAlignment = Alignment.Center) {
        LazyColumn(state = listState, modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(vertical = itemHeight)) {
            items(items.size) { index ->
                val isSelected = index == listState.firstVisibleItemIndex
                Box(modifier = Modifier.fillMaxWidth().height(itemHeight).clickable { coroutineScope.launch { listState.animateScrollToItem(index) } }, contentAlignment = Alignment.Center) {
                    Text(String.format("%02d", items[index]), fontSize = if (isSelected) 40.sp else 28.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal, color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
                }
            }
        }
        Box(modifier = Modifier.fillMaxWidth().height(itemHeight).align(Alignment.TopCenter).background(Brush.verticalGradient(listOf(MaterialTheme.colorScheme.background, Color.Transparent))))
        Box(modifier = Modifier.fillMaxWidth().height(itemHeight).align(Alignment.BottomCenter).background(Brush.verticalGradient(listOf(Color.Transparent, MaterialTheme.colorScheme.background))))
    }
}
