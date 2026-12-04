package com.sova.shellclock

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.SystemClock
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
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
import androidx.core.content.ContextCompat
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TimerScreen() {
    var hours by remember { mutableIntStateOf(0) }
    var minutes by remember { mutableIntStateOf(1) }
    var seconds by remember { mutableIntStateOf(0) }
    var isRunning by remember { mutableStateOf(false) }

    val context = LocalContext.current

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ -> }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    val totalTime = (hours * 3600 + minutes * 60 + seconds).toLong()

    var deadline by remember { mutableLongStateOf(0L) }
    var remainingSeconds by remember { mutableIntStateOf(-1) }

    LaunchedEffect(isRunning, deadline) {
        if (!isRunning || deadline == 0L) return@LaunchedEffect
        while (true) {
            val leftMillis = deadline - SystemClock.elapsedRealtime()
            if (leftMillis <= 0) break
            remainingSeconds = ((leftMillis + 999) / 1000).toInt()
            delay(minOf(leftMillis, 1000L))
        }
        remainingSeconds = 0
        isRunning = false
    }

    val shownHours = if (remainingSeconds >= 0) remainingSeconds / 3600 else hours
    val shownMinutes = if (remainingSeconds >= 0) (remainingSeconds % 3600) / 60 else minutes
    val shownSeconds = if (remainingSeconds >= 0) remainingSeconds % 60 else seconds

    fun startTimerService() {
        val intent = Intent(context, TimerForeground::class.java).apply {
            putExtra("TIME_LEFT", totalTime.toInt())
        }
        ContextCompat.startForegroundService(context, intent)
    }

    fun stopTimerService() {
        context.stopService(Intent(context, TimerForeground::class.java))
    }

    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(scrollState),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = tr("Таймер"),
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(top = 16.dp, bottom = 16.dp)
        )

        // КАРТОЧКА ВЫБОРА ИЛИ ОТОБРАЖЕНИЯ ВРЕМЕНИ
        ElevatedCard(
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 24.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier.height(150.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    WheelPicker(0..23, shownHours, { hours = it }, tr("ЧЧ"), !isRunning)
                    Text(":", fontSize = 40.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    WheelPicker(0..59, shownMinutes, { minutes = it }, tr("ММ"), !isRunning)
                    Text(":", fontSize = 40.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    WheelPicker(0..59, shownSeconds, { seconds = it }, tr("СС"), !isRunning)
                }
            }
        }

        // БЫСТРЫЕ КНОПКИ (+1м, -1м, +30с, -30с, +5м, -5м) В СТИЛЕ ЧИПОВ (UI Redesign)
        FlowRow(
            modifier = Modifier
                .padding(vertical = 12.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AssistChip(
                onClick = { if (minutes < 59) minutes += 1 },
                enabled = !isRunning,
                label = { Text("+1 м", fontWeight = FontWeight.Bold) }
            )
            AssistChip(
                onClick = {
                    if (minutes > 0) minutes -= 1 else if (hours > 0) { hours--; minutes += 59 }
                },
                enabled = !isRunning,
                label = { Text("-1 м", fontWeight = FontWeight.Bold) }
            )
            AssistChip(
                onClick = { if (seconds <= 30) seconds += 30 else { minutes++; seconds -= 30 } },
                enabled = !isRunning,
                label = { Text("+30 с", fontWeight = FontWeight.Bold) }
            )
            AssistChip(
                onClick = { if (seconds >= 30) seconds -= 30 else if (minutes > 0) { minutes--; seconds += 30 } },
                enabled = !isRunning,
                label = { Text("-30 с", fontWeight = FontWeight.Bold) }
            )
            AssistChip(
                onClick = { if (minutes <= 54) minutes += 5 else { hours++; minutes -= 55 } },
                enabled = !isRunning,
                label = { Text("+5 м", fontWeight = FontWeight.Bold) }
            )
            AssistChip(
                onClick = { if (minutes >= 5) minutes -= 5 else if (hours > 0) { hours--; minutes += 55 } },
                enabled = !isRunning,
                label = { Text("-5 м", fontWeight = FontWeight.Bold) }
            )
        }

        Spacer(Modifier.height(16.dp))

        // ПЛАВАЮЩИЙ СЕГМЕНТИРОВАННЫЙ ДОК КНОПОК СТАРТ / ПАУЗА / СБРОС (UI Redesign)
        Surface(
            shape = RoundedCornerShape(32.dp),
            color = MaterialTheme.colorScheme.secondaryContainer,
            modifier = Modifier.padding(bottom = 24.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Кнопка Сбросить
                FilledIconButton(
                    onClick = {
                        isRunning = false
                        remainingSeconds = -1
                        stopTimerService()
                        hours = 0; minutes = 1; seconds = 0
                    },
                    modifier = Modifier.size(52.dp),
                    colors = IconButtonDefaults.filledIconButtonColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Icon(
                        Icons.Default.Refresh,
                        contentDescription = tr("Сбросить"),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }

                // Кнопка Старт / Пауза
                FloatingActionButton(
                    onClick = {
                        if (!isRunning) {
                            if (totalTime <= 0) return@FloatingActionButton
                            remainingSeconds = totalTime.toInt()
                            deadline = SystemClock.elapsedRealtime() + totalTime * 1000L
                            startTimerService()
                            isRunning = true
                        } else {
                            isRunning = false
                            remainingSeconds = -1
                            stopTimerService()
                        }
                    },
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
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun WheelPicker(range: IntRange, value: Int, onValueChange: (Int) -> Unit, label: String, isEnabled: Boolean) {
    val items = range.toList()
    val itemHeight = 50.dp
    val height = itemHeight * 3

    val listState = rememberLazyListState(initialFirstVisibleItemIndex = value)
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(value) {
        if (listState.firstVisibleItemIndex != value) {
            listState.animateScrollToItem(value)
        }
    }

    LaunchedEffect(listState.isScrollInProgress) {
        if (!listState.isScrollInProgress) {
            onValueChange(items[listState.firstVisibleItemIndex])
        }
    }

    Box(
        modifier = Modifier.width(80.dp).height(height),
        contentAlignment = Alignment.Center
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(vertical = itemHeight),
            userScrollEnabled = isEnabled
        ) {
            items(items.size) { index ->
                val isSelected = index == listState.firstVisibleItemIndex
                Box(
                    modifier = Modifier.fillMaxWidth().height(itemHeight).clickable(enabled = isEnabled) {
                        coroutineScope.launch { listState.animateScrollToItem(index) }
                    },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = String.format("%02d", items[index]),
                        fontSize = if (isSelected) 40.sp else 28.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                    )
                }
            }
        }
        Box(modifier = Modifier.fillMaxWidth().height(itemHeight).align(Alignment.TopCenter).background(Brush.verticalGradient(listOf(MaterialTheme.colorScheme.background, Color.Transparent))))
        Box(modifier = Modifier.fillMaxWidth().height(itemHeight).align(Alignment.BottomCenter).background(Brush.verticalGradient(listOf(Color.Transparent, MaterialTheme.colorScheme.background))))
    }
}
