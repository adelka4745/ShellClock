package com.sova.shellclock

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Brightness2
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@Composable
fun DeskClockScreen(
    onBack: () -> Unit,
    timeZone: TimeZone = TimeZone.getDefault()
) {
    val context = LocalContext.current
    var currentTime by remember { mutableStateOf(Date()) }
    var isNightDimmed by remember { mutableStateOf(false) }
    var batteryLevel by remember { mutableIntStateOf(100) }
    var isCharging by remember { mutableStateOf(false) }

    // Защита от выгорания пикселей (burn-in prevention): смещение текста каждые 60 секунд
    var offsetDx by remember { mutableIntStateOf(0) }
    var offsetDy by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        while (true) {
            currentTime = Date()
            val cal = Calendar.getInstance()
            offsetDx = (cal.get(Calendar.MINUTE) % 7 - 3) * 4
            offsetDy = (cal.get(Calendar.SECOND) / 15 - 2) * 4
            delay(1000L)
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

    val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).apply { this.timeZone = timeZone }
    val dateFormat = SimpleDateFormat("EEEE, d MMMM yyyy", Locale.getDefault()).apply { this.timeZone = timeZone }

    val contentAlpha = if (isNightDimmed) 0.35f else 1.0f

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable { isNightDimmed = !isNightDimmed }
    ) {
        // ШАПКА
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr("Назад"), tint = Color.LightGray.copy(alpha = contentAlpha))
            }

            Surface(
                shape = CircleShape,
                color = if (isNightDimmed) Color(0xFF222222) else Color(0xFF333333)
            ) {
                IconButton(onClick = { isNightDimmed = !isNightDimmed }) {
                    Icon(
                        imageVector = if (isNightDimmed) Icons.Default.Brightness2 else Icons.Default.WbSunny,
                        contentDescription = "Режим ночного питания",
                        tint = if (isNightDimmed) Color(0xFFBB86FC) else Color(0xFFFFB74D)
                    )
                }
            }
        }

        // ЦЕНТРАЛЬНЫЙ БЛОК НАСТОЛЬНЫХ ЧАСОВ С ЗАЩИТОЙ ОТ ВЫГОРАНИЯ
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .offset(x = offsetDx.dp, y = offsetDy.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = timeFormat.format(currentTime),
                fontSize = 72.sp,
                fontWeight = FontWeight.Black,
                color = Color.White.copy(alpha = contentAlpha),
                letterSpacing = 2.sp
            )

            Spacer(Modifier.height(8.dp))

            Text(
                text = dateFormat.format(currentTime).replaceFirstChar { it.uppercase() },
                fontSize = 20.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFFBB86FC).copy(alpha = contentAlpha)
            )

            Spacer(Modifier.height(4.dp))

            Text(
                text = "${tr("Часовой пояс")}: ${timeZone.id}",
                fontSize = 13.sp,
                color = Color.Gray.copy(alpha = contentAlpha)
            )
        }

        // НИЖНЯЯ ПАНЕЛЬ С БАТАРЕЕЙ
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 32.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFF1E1E1E).copy(alpha = contentAlpha)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isCharging) "⚡ $batteryLevel%" else "🔋 $batteryLevel%",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (batteryLevel <= 20) Color(0xFFFF5252) else Color.White
                    )
                }
            }
        }
    }
}
