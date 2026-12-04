package com.sova.shellclock

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

@Composable
fun StopwatchScreen() {
    var timeMillis by remember { mutableLongStateOf(0L) }
    var isRunning by remember { mutableStateOf(false) }
    var laps by remember { mutableStateOf(listOf<String>()) }

    val context = LocalContext.current
    val prefs = context.getSharedPreferences("stopwatch_prefs", Context.MODE_PRIVATE)
    var records by remember { mutableStateOf(prefs.getStringSet("records", emptySet())?.toList() ?: emptyList()) }

    // Экспорт рекордов
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri: Uri? ->
        uri?.let {
            try {
                val content = buildString {
                    append("[SCSW]\n")
                    records.forEach { record -> append("RECORD: $record\n") }
                }
                context.contentResolver.openOutputStream(it)?.use { stream ->
                    stream.write(content.toByteArray())
                }
            } catch (e: Exception) { }
        }
    }

    // Импорт рекордов
    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri?.let {
            try {
                val content = context.contentResolver.openInputStream(it)?.bufferedReader()?.use { reader ->
                    reader.readText()
                } ?: ""
                if (content.startsWith("[SCSW]")) {
                    val imported = content.lines()
                        .filter { it.startsWith("RECORD: ") }
                        .map { it.removePrefix("RECORD: ").trim() }
                    if (imported.isNotEmpty()) {
                        records = (records + imported).distinct().sorted()
                        prefs.edit().putStringSet("records", records.toSet()).apply()
                    }
                }
            } catch (e: Exception) { }
        }
    }

    LaunchedEffect(isRunning) {
        if (isRunning) {
            val startTime = System.currentTimeMillis() - timeMillis
            while (isRunning) {
                timeMillis = System.currentTimeMillis() - startTime
                delay(10L)
            }
        }
    }

    fun saveRecord() {
        val newRecord = formatTime(timeMillis)
        val newRecords = (records + newRecord).sorted()
        records = newRecords
        prefs.edit().putStringSet("records", newRecords.toSet()).apply()
    }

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
                .padding(top = 16.dp, bottom = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(tr("Секундомер"), fontSize = 28.sp, fontWeight = FontWeight.Bold)

            // Кнопки импорта/экспорта в верхней части
            if (records.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalIconButton(onClick = { exportLauncher.launch("records.scsw") }) {
                        Icon(Icons.Default.FileUpload, contentDescription = tr("Экспорт"))
                    }
                    FilledTonalIconButton(onClick = { importLauncher.launch(arrayOf("*/*")) }) {
                        Icon(Icons.Default.FileDownload, contentDescription = tr("Импорт"))
                    }
                }
            }
        }

        // БОЛЬШАЯ КАРТОЧКА ТАЙМЕРА
        ElevatedCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = formatTime(timeMillis),
                    fontSize = 54.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        // ПЛАВАЮЩИЙ СЕГМЕНТИРОВАННЫЙ ДОК УПРАВЛЕНИЯ КНОПКАМИ (UI Redesign)
        Surface(
            shape = RoundedCornerShape(32.dp),
            color = MaterialTheme.colorScheme.secondaryContainer,
            modifier = Modifier.padding(vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Кнопка Сброс / Круг
                FilledIconButton(
                    onClick = {
                        if (isRunning) laps = laps + formatTime(timeMillis)
                        else { timeMillis = 0L; laps = emptyList() }
                    },
                    modifier = Modifier.size(52.dp),
                    colors = IconButtonDefaults.filledIconButtonColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Icon(
                        imageVector = if (isRunning) Icons.Default.Flag else Icons.Default.Refresh,
                        contentDescription = if (isRunning) tr("Круг") else tr("Сброс"),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }

                // Кнопка Старт / Пауза (Главная кнопка)
                FloatingActionButton(
                    onClick = { isRunning = !isRunning },
                    shape = CircleShape,
                    containerColor = if (isRunning) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                    contentColor = if (isRunning) MaterialTheme.colorScheme.onError else MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(64.dp)
                ) {
                    Icon(
                        imageVector = if (isRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (isRunning) tr("Пауза") else tr("Старт"),
                        modifier = Modifier.size(32.dp)
                    )
                }

                // Кнопка Сохранить рекорд
                FilledIconButton(
                    onClick = { if (!isRunning && timeMillis > 0) saveRecord() },
                    enabled = !isRunning && timeMillis > 0,
                    modifier = Modifier.size(52.dp),
                    colors = IconButtonDefaults.filledIconButtonColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)
                ) {
                    Icon(
                        Icons.Default.Star,
                        contentDescription = tr("Рекорд"),
                        tint = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                }
            }
        }

        // СПИСОК КРУГОВ И РЕКОРДОВ
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(top = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (laps.isNotEmpty()) {
                item {
                    Text(tr("Круг") + "ы:", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = MaterialTheme.colorScheme.primary)
                }
                items(laps.reversed()) { lap ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(tr("Круг"), fontSize = 15.sp)
                            Text(lap, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }

            if (records.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(12.dp))
                    Text(tr("Рекорд") + "ы:", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = MaterialTheme.colorScheme.secondary)
                }
                items(records) { record ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(12.dp))
                            Text(record, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSecondaryContainer)
                        }
                    }
                }
            }
        }
    }
}

private fun formatTime(millis: Long): String {
    val minutes = (millis / 60000) % 60
    val seconds = (millis / 1000) % 60
    val ms = (millis / 10) % 100
    return String.format("%02d:%02d,%02d", minutes, seconds, ms)
}
