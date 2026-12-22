package com.sova.shellclock

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.Ringtone
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

@Composable
fun DeveloperModeScreen(
    settings: AppSettings,
    onSettingsChange: (AppSettings) -> Unit,
    onBack: () -> Unit,
    onExit: () -> Unit = onBack,
    onShowNewYear: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val scale = settings.sizeMultiplier
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var showBorders by remember { mutableStateOf(false) }
    var logClicks by remember { mutableStateOf(false) }
    var currentRingtone by remember { mutableStateOf<Ringtone?>(null) }

    DisposableEffect(Unit) {
        onDispose { runCatching { currentRingtone?.stop() } }
    }

    val resetAllText = tr("Все настройки сброшены!")
    val devModeDisabledText = tr("Режим разработчика выключен")
    val soundUnavailableText = tr("Системный звук недоступен")
    val playingSystemAlarmText = tr("Играет системный будильник")
    val soundStoppedText = tr("Звук остановлен")
    val logsSavedText = tr("Логи сохранены")
    val logsFailedText = tr("Не удалось собрать логи")
    val noNotificationPermissionText = tr("Нет разрешения на уведомления")
    val testNotificationText = tr("Тестовое уведомление отправлено")
    val notificationFailedText = tr("Не удалось показать уведомление")
    val noVibratorText = tr("Вибрация недоступна")
    val vibrationText = tr("Вибрация")
    val newYearResetText = tr("Флаг Нового года сброшен")
    val testNotificationTitle = tr("Тест уведомления")
    val testNotificationBody = tr("Уведомления ShellClock работают")
    val bordersTitle = tr("Показывать границы (Border)")

    fun logged(label: String, action: () -> Unit): () -> Unit = {
        if (logClicks) Toast.makeText(context, label, Toast.LENGTH_SHORT).show()
        action()
    }

    fun stopRingtone() {
        runCatching { currentRingtone?.stop() }
        currentRingtone = null
    }

    val notificationsGranted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    val exactAlarmsAllowed = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        (context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager)?.canScheduleExactAlarms() == true
    } else true
    val metrics = context.resources.displayMetrics
    val yesText = tr("Да")
    val noText = tr("Нет")

    Box(
        modifier = modifier
            .fillMaxSize()
            .then(
                if (showBorders) Modifier.border(2.dp, MaterialTheme.colorScheme.error) else Modifier
            )
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 8.dp, end = 16.dp, top = 40.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr("Назад"))
                }
                Text(
                    text = tr("Для разработчика"),
                    fontSize = (28 * scale).sp,
                    fontWeight = FontWeight.Bold,
                )
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                contentPadding = PaddingValues(bottom = 32.dp)
            ) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                    ) {
                        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                tr("Внимание! Эти настройки предназначены только для отладки. Будьте осторожны."),
                                fontSize = (14 * scale).sp,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }

                item { SectionHeader(tr("Диагностика"), scale) }
                item { InfoRow(tr("Версия ОС"), "${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})", scale) }
                item { InfoRow(tr("Модель устройства"), "${Build.MANUFACTURER} ${Build.MODEL}", scale) }
                item { InfoRow(tr("Процессор (ABI)"), Build.SUPPORTED_ABIS.joinToString(), scale) }
                item { InfoRow(tr("Экран"), "${metrics.widthPixels}×${metrics.heightPixels} · ${metrics.densityDpi} dpi", scale) }
                item { InfoRow(tr("Плотность экрана"), "${metrics.density}x", scale) }
                item { InfoRow(tr("Версия приложения"), "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})", scale) }
                item { InfoRow(tr("Язык системы"), Locale.getDefault().toLanguageTag(), scale) }
                item { InfoRow(tr("Часовой пояс"), TimeZone.getDefault().id, scale) }
                item { InfoRow(tr("VR-шлем"), if (isVrHeadset(context)) yesText else noText, scale) }
                item { InfoRow(tr("Уведомления"), if (notificationsGranted) yesText else noText, scale) }
                item { InfoRow(tr("Точные будильники"), if (exactAlarmsAllowed) yesText else noText, scale) }

                item { SectionHeader(tr("Текущие настройки"), scale) }
                item { InfoRow(tr("Тема"), settings.themeStyle.name, scale) }
                item { InfoRow(tr("Язык"), settings.appLanguage, scale) }
                item { InfoRow(tr("Масштаб"), "${settings.sizeMultiplier}x", scale) }
                item { InfoRow(tr("Формат времени"), "${settings.timeFormat} ч", scale) }

                item { SectionHeader(tr("Тесты и отладка"), scale) }
                item {
                    SettingsSwitchRow(
                        title = tr("Показывать границы (Border)"),
                        subtitle = tr("Включает отрисовку красной рамки вокруг экрана"),
                        checked = showBorders,
                        scale = scale,
                        onCheckedChange = {
                            if (logClicks) Toast.makeText(context, bordersTitle, Toast.LENGTH_SHORT).show()
                            showBorders = it
                        }
                    )
                }
                item {
                    SettingsSwitchRow(
                        title = tr("Логировать нажатия"),
                        subtitle = tr("Показывает Toast при нажатии на кнопки"),
                        checked = logClicks,
                        scale = scale,
                        onCheckedChange = { logClicks = it }
                    )
                }
                item {
                    DevActionButton(
                        label = if (currentRingtone != null) tr("Остановить звук") else tr("Тест звука будильника"),
                        icon = if (currentRingtone != null) Icons.Default.Stop else Icons.Default.PlayArrow,
                        scale = scale,
                        onClick = logged(tr("Тест звука будильника")) {
                            if (currentRingtone != null) {
                                stopRingtone()
                                Toast.makeText(context, soundStoppedText, Toast.LENGTH_SHORT).show()
                            } else {
                                runCatching {
                                    val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                                        ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
                                    val ringtone = uri?.let { RingtoneManager.getRingtone(context, it) }
                                    if (ringtone == null) {
                                        Toast.makeText(context, soundUnavailableText, Toast.LENGTH_SHORT).show()
                                    } else {
                                        ringtone.play()
                                        currentRingtone = ringtone
                                        Toast.makeText(context, playingSystemAlarmText, Toast.LENGTH_SHORT).show()
                                    }
                                }.onFailure {
                                    Toast.makeText(context, soundUnavailableText, Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    )
                }
                item {
                    DevActionButton(
                        label = tr("Тест уведомления"),
                        icon = Icons.Default.Notifications,
                        scale = scale,
                        onClick = logged(tr("Тест уведомления")) {
                            if (!notificationsGranted) {
                                Toast.makeText(context, noNotificationPermissionText, Toast.LENGTH_SHORT).show()
                            } else {
                                runCatching {
                                    val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                                    val channelId = "dev_test_channel"
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                        manager.createNotificationChannel(
                                            NotificationChannel(channelId, "Developer", NotificationManager.IMPORTANCE_DEFAULT)
                                        )
                                    }
                                    val notification = NotificationCompat.Builder(context, channelId)
                                        .setContentTitle(testNotificationTitle)
                                        .setContentText(testNotificationBody)
                                        .setSmallIcon(android.R.drawable.ic_dialog_info)
                                        .setAutoCancel(true)
                                        .build()
                                    manager.notify(99, notification)
                                    Toast.makeText(context, testNotificationText, Toast.LENGTH_SHORT).show()
                                }.onFailure {
                                    Toast.makeText(context, notificationFailedText, Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    )
                }
                item {
                    DevActionButton(
                        label = tr("Тест вибрации"),
                        icon = Icons.Default.Vibration,
                        scale = scale,
                        onClick = logged(tr("Тест вибрации")) {
                            runCatching {
                                val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                    (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
                                        ?: @Suppress("DEPRECATION") (context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator)
                                } else {
                                    @Suppress("DEPRECATION")
                                    context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                                }
                                if (vibrator == null || !vibrator.hasVibrator()) {
                                    Toast.makeText(context, noVibratorText, Toast.LENGTH_SHORT).show()
                                } else {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                        vibrator.vibrate(VibrationEffect.createOneShot(500, VibrationEffect.DEFAULT_AMPLITUDE))
                                    } else {
                                        @Suppress("DEPRECATION")
                                        vibrator.vibrate(500)
                                    }
                                    Toast.makeText(context, vibrationText, Toast.LENGTH_SHORT).show()
                                }
                            }.onFailure {
                                Toast.makeText(context, noVibratorText, Toast.LENGTH_SHORT).show()
                            }
                        }
                    )
                }
                item {
                    DevActionButton(
                        label = tr("Симулировать Новый год"),
                        icon = Icons.Default.Celebration,
                        scale = scale,
                        onClick = logged(tr("Симулировать Новый год")) {
                            stopRingtone()
                            onShowNewYear()
                        }
                    )
                }
                item {
                    DevActionButton(
                        label = tr("Сбросить флаг Нового года"),
                        icon = Icons.Default.Refresh,
                        scale = scale,
                        onClick = logged(tr("Сбросить флаг Нового года")) {
                            context.getSharedPreferences("shellclock_prefs", Context.MODE_PRIVATE)
                                .edit().remove("new_year_notified_year").apply()
                            Toast.makeText(context, newYearResetText, Toast.LENGTH_SHORT).show()
                        }
                    )
                }
                item {
                    DevActionButton(
                        label = tr("Открыть системные настройки приложения"),
                        icon = Icons.Default.Settings,
                        scale = scale,
                        onClick = logged(tr("Открыть системные настройки приложения")) {
                            runCatching {
                                context.startActivity(
                                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }
                        }
                    )
                }
                item {
                    DevActionButton(
                        label = tr("Сохранить логи"),
                        icon = Icons.Default.Storage,
                        scale = scale,
                        onClick = logged(tr("Сохранить логи")) {
                            scope.launch {
                                val path = withContext(Dispatchers.IO) { saveAppLog(context) }
                                val message = if (path != null) "$logsSavedText: $path" else logsFailedText
                                Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                            }
                        }
                    )
                }

                item { SectionHeader(tr("Опасная зона"), scale) }
                item {
                    Button(
                        onClick = logged(tr("Сбросить ВСЁ и выйти")) {
                            stopRingtone()
                            listOf("shellclock_prefs", AI_PREFS, "stopwatch_prefs", "notes_prefs").forEach { name ->
                                runCatching { context.getSharedPreferences(name, Context.MODE_PRIVATE).edit().clear().apply() }
                            }
                            runCatching { AlarmStorage.saveAlarms(context, emptyList()) }
                            onSettingsChange(AppSettings.DEFAULT)
                            Toast.makeText(context, resetAllText, Toast.LENGTH_SHORT).show()
                            onExit()
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                    ) {
                        Text(tr("Сбросить ВСЁ и выйти"), color = MaterialTheme.colorScheme.onError)
                    }
                }
                item {
                    Button(
                        onClick = logged(tr("Выключить режим разработчика")) {
                            stopRingtone()
                            onSettingsChange(settings.copy(isDeveloperMode = false))
                            Toast.makeText(context, devModeDisabledText, Toast.LENGTH_SHORT).show()
                            onBack()
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                    ) {
                        Text(tr("Выключить режим разработчика"), color = MaterialTheme.colorScheme.onErrorContainer)
                    }
                }
            }
        }
    }
}

@Composable
private fun DevActionButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    scale: Float,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
        Spacer(modifier = Modifier.width(8.dp))
        Text(label, fontSize = (15 * scale).sp, color = MaterialTheme.colorScheme.onSecondaryContainer)
    }
}

private fun saveAppLog(context: Context): String? = runCatching {
    val pid = android.os.Process.myPid()
    val args = arrayOf("-d", "-v", "time", "--pid=$pid")
    val process = runCatching {
        ProcessBuilder("/system/bin/logcat", *args).redirectErrorStream(true).start()
    }.getOrElse {
        ProcessBuilder("logcat", *args).redirectErrorStream(true).start()
    }
    val lines = process.inputStream.bufferedReader().use { it.readLines() }
    if (!process.waitFor(5, TimeUnit.SECONDS)) process.destroyForcibly()
    val dir = context.getExternalFilesDir(null) ?: context.filesDir
    val name = "shellclock_log_" + SimpleDateFormat("yyyyMMdd_HHmmss", Locale.ROOT).format(Date()) + ".txt"
    val content = lines.takeLast(2000).joinToString("\n").ifBlank { "logcat returned no lines" }
    File(dir, name).apply { writeText(content) }.absolutePath
}.getOrNull()

@Composable
private fun InfoRow(label: String, value: String, scale: Float) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, fontSize = (15 * scale).sp, modifier = Modifier.weight(1f))
        Spacer(modifier = Modifier.width(12.dp))
        Text(value, fontSize = (15 * scale).sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun SectionHeader(title: String, scale: Float) {
    Text(
        title,
        fontSize = (16 * scale).sp,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 24.dp, bottom = 8.dp)
    )
}

@Composable
private fun SettingsSwitchRow(
    title: String, subtitle: String, checked: Boolean, scale: Float, onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontSize = (15 * scale).sp)
            Text(subtitle, fontSize = (12 * scale).sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
