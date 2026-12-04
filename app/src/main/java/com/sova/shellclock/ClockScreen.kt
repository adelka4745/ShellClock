package com.sova.shellclock

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun ClockScreen(
    settings: AppSettings,
    onOpenSettings: () -> Unit,
    onOpenDescription: () -> Unit,
    onOpenHelp: () -> Unit,
    onOpenUtils: () -> Unit,
    onOpenDeskClock: () -> Unit = {},
    onOpenGitHub: () -> Unit,
    modifier: Modifier = Modifier
) {
    var currentTime by remember { mutableStateOf(Calendar.getInstance().time) }
    val context = LocalContext.current
    var batteryLevel by remember { mutableIntStateOf(100) }
    var isCharging by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }

    var weatherTemp by remember { mutableStateOf<String?>(null) }
    var isOnline by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        while (true) {
            isOnline = withContext(Dispatchers.IO) {
                try {
                    val url = URL("https://8.8.8.8")
                    val connection = url.openConnection() as HttpURLConnection
                    connection.connectTimeout = 2000
                    connection.readTimeout = 2000
                    connection.requestMethod = "HEAD"
                    connection.responseCode == 200
                } catch (e: Exception) { false }
            }

            if (isOnline && weatherTemp == null) {
                weatherTemp = withContext(Dispatchers.IO) {
                    try {
                        val url = URL("https://api.open-meteo.com/v1/forecast?latitude=55.75&longitude=37.62&current_weather=true")
                        val conn = url.openConnection() as HttpURLConnection
                        conn.connectTimeout = 5000
                        conn.readTimeout = 5000
                        if (conn.responseCode == 200) {
                            val response = conn.inputStream.bufferedReader().readText()
                            val json = JSONObject(response)
                            val current = json.getJSONObject("current_weather")
                            "${current.getDouble("temperature")}°C"
                        } else null
                    } catch (e: Exception) { null }
                }
            }
            delay(300_000L)
        }
    }

    DisposableEffect(Unit) {
        val batteryManager = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
        batteryLevel = batteryManager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
                val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
                if (level >= 0 && scale > 0) batteryLevel = (level * 100 / scale.toFloat()).toInt()
                val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
                isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
            }
        }
        context.registerReceiver(receiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        onDispose { context.unregisterReceiver(receiver) }
    }

    LaunchedEffect(settings.showSeconds) {
        while (true) {
            currentTime = Calendar.getInstance().time
            delay(if (settings.showSeconds) 1000L else 30_000L)
        }
    }

    val digitsPattern = if (settings.timeFormat == 24) {
        if (settings.showSeconds) "HH:mm:ss" else "HH:mm"
    } else {
        if (settings.showSeconds) "hh:mm:ss" else "hh:mm"
    }
    val digitsString = SimpleDateFormat(digitsPattern, Locale.getDefault()).format(currentTime)
    val amPmString = if (settings.timeFormat == 12) SimpleDateFormat("a", Locale.getDefault()).format(currentTime) else ""
    val dateString = SimpleDateFormat("d MMMM yyyy, EEEE", Locale.getDefault()).format(currentTime)

    val batteryColor = if (batteryLevel <= 20) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary
    val animatedProgress by animateFloatAsState(targetValue = batteryLevel / 100f, label = "battery")

    Box(modifier = modifier.fillMaxSize()) {
        val scrollState = rememberScrollState()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
                .verticalScroll(scrollState),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // ВЕРХНИЙ БАР
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!isOnline) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.errorContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.WifiOff, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Offline", color = MaterialTheme.colorScheme.onErrorContainer, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    if (weatherTemp != null) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.WbSunny, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(weatherTemp!!, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSecondaryContainer)
                            }
                        }
                    }
                }

                Box {
                    FilledTonalIconButton(
                        onClick = { showMenu = true },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Default.MoreVert, contentDescription = tr("Настройки"))
                    }

                    DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                        DropdownMenuItem(
                            text = { Text(tr("Настольные часы")) },
                            leadingIcon = { Icon(Icons.Default.Tv, contentDescription = null) },
                            onClick = { showMenu = false; onOpenDeskClock() }
                        )
                        DropdownMenuItem(
                            text = { Text(tr("Настройки")) },
                            leadingIcon = { Icon(Icons.Default.Settings, contentDescription = null) },
                            onClick = { showMenu = false; onOpenSettings() }
                        )
                        DropdownMenuItem(
                            text = { Text(tr("Описание")) },
                            leadingIcon = { Icon(Icons.Default.Info, contentDescription = null) },
                            onClick = { showMenu = false; onOpenDescription() }
                        )
                        DropdownMenuItem(
                            text = { Text(tr("Утилиты")) },
                            leadingIcon = { Icon(Icons.Default.Build, contentDescription = null) },
                            onClick = { showMenu = false; onOpenUtils() }
                        )
                        DropdownMenuItem(
                            text = { Text(tr("Помощь")) },
                            leadingIcon = { Icon(Icons.Default.HelpOutline, contentDescription = null) },
                            onClick = { showMenu = false; onOpenHelp() }
                        )
                        DropdownMenuItem(
                            text = { Text("GitHub") },
                            leadingIcon = {
                                Icon(
                                    painter = painterResource(R.drawable.ic_github),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            },
                            onClick = { showMenu = false; onOpenGitHub() }
                        )
                    }
                }
            }

            Spacer(Modifier.height(24.dp))

            // ЧАСЫ И ДАТА В КАРТОЧКЕ
            ElevatedCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp),
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.elevatedCardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = digitsString,
                        fontSize = (60 * settings.sizeMultiplier).sp,
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1
                    )

                    if (amPmString.isNotEmpty()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = amPmString,
                            fontSize = (22 * settings.sizeMultiplier).sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }

                    if (settings.showDateUnderClock) {
                        Spacer(Modifier.height(12.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                        ) {
                            Text(
                                text = dateString,
                                fontSize = (15 * settings.sizeMultiplier).sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(24.dp))

            // НИЖНИЙ БЛОК: Батарея и Док быстрого доступа
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (isCharging) Icons.Default.BatteryChargingFull else Icons.Default.BatteryStd,
                                contentDescription = null,
                                tint = batteryColor,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "$batteryLevel%",
                                fontSize = (16 * settings.sizeMultiplier).sp,
                                fontWeight = FontWeight.Bold,
                                color = batteryColor
                            )
                        }

                        LinearProgressIndicator(
                            progress = animatedProgress,
                            modifier = Modifier
                                .width(120.dp)
                                .height(8.dp)
                                .clip(CircleShape),
                            color = batteryColor,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))

                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    tonalElevation = 4.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        IconButton(onClick = onOpenDeskClock) {
                            Icon(Icons.Default.Tv, contentDescription = tr("Настольные часы"), tint = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(onClick = onOpenUtils) {
                            Icon(Icons.Default.Build, contentDescription = tr("Утилиты"), tint = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(onClick = onOpenHelp) {
                            Icon(Icons.Default.HelpOutline, contentDescription = tr("Помощь"), tint = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(onClick = onOpenSettings) {
                            Icon(Icons.Default.Settings, contentDescription = tr("Настройки"), tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    }
}
