package com.sova.shellclock

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.core.content.ContextCompat
import java.io.File

// Хранилище настроек ИИ. Отдельный файл, чтобы сброс общих настроек приложения их не задевал.
const val AI_PREFS = "ai_prefs"
const val AI_KEY_DETAILED_ANSWERS = "ai_detailed_answers"
const val AI_KEY_SPEAK_REPLIES = "ai_speak_replies"
const val AI_KEY_CONFIRM_DEVICE_ACTIONS = "ai_confirm_device_actions"
const val AI_KEY_SAVE_HISTORY = "ai_save_history"

// Режим ответов: false — кратко, true — подробно.
fun isAiDetailedAnswers(context: Context): Boolean =
    context.getSharedPreferences(AI_PREFS, Context.MODE_PRIVATE).getBoolean(AI_KEY_DETAILED_ANSWERS, false)

fun isAiSpeakReplies(context: Context): Boolean =
    context.getSharedPreferences(AI_PREFS, Context.MODE_PRIVATE).getBoolean(AI_KEY_SPEAK_REPLIES, false)

fun isAiConfirmActionsEnabled(context: Context): Boolean =
    context.getSharedPreferences(AI_PREFS, Context.MODE_PRIVATE).getBoolean(AI_KEY_CONFIRM_DEVICE_ACTIONS, true)

fun isAiHistoryEnabled(context: Context): Boolean =
    context.getSharedPreferences(AI_PREFS, Context.MODE_PRIVATE).getBoolean(AI_KEY_SAVE_HISTORY, true)

fun aiChatHistoryFile(context: Context): File = File(context.filesDir, "ai_sessions.json")

@Composable
fun AiSettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences(AI_PREFS, Context.MODE_PRIVATE) }

    var detailed by remember { mutableStateOf(prefs.getBoolean(AI_KEY_DETAILED_ANSWERS, false)) }
    var speak by remember { mutableStateOf(prefs.getBoolean(AI_KEY_SPEAK_REPLIES, false)) }
    var confirmActions by remember { mutableStateOf(prefs.getBoolean(AI_KEY_CONFIRM_DEVICE_ACTIONS, true)) }
    var saveHistory by remember { mutableStateOf(prefs.getBoolean(AI_KEY_SAVE_HISTORY, true)) }

    var showClearHistoryDialog by remember { mutableStateOf(false) }
    var showResetDialog by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    var hasAdmin by remember { mutableStateOf(DeviceAdminReceiverCompat.isActive(context)) }

    val cameraGrantedMessage = tr("Разрешение на камеру получено")
    val cameraDeniedMessage = tr("Разрешение на камеру не выдано")
    val adminGrantedMessage = tr("Права администратора выданы")
    val adminDeniedMessage = tr("Права администратора не выданы")
    val clearedMessage = tr("История очищена")
    val resetMessage = tr("Настройки ИИ сброшены")
    val adminExplanation = tr("Блокировка экрана по команде ИИ")

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasCameraPermission = granted
        statusMessage = if (granted) cameraGrantedMessage else cameraDeniedMessage
    }

    val adminLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        hasAdmin = DeviceAdminReceiverCompat.isActive(context)
        statusMessage = if (hasAdmin) adminGrantedMessage else adminDeniedMessage
    }

    fun setFlag(key: String, value: Boolean) {
        prefs.edit().putBoolean(key, value).apply()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 4.dp, end = 16.dp, top = 12.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr("Назад"))
            }
            Text(tr("Настройки ИИ"), fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }

        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Режим ответов
            SettingsCard(title = tr("Режим ответов")) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !detailed,
                        onClick = { detailed = false; setFlag(AI_KEY_DETAILED_ANSWERS, false) },
                        label = { Text(tr("Кратко")) }
                    )
                    FilterChip(
                        selected = detailed,
                        onClick = { detailed = true; setFlag(AI_KEY_DETAILED_ANSWERS, true) },
                        label = { Text(tr("Подробно")) }
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    tr("Подробный режим добавляет к ответам базы знаний дополнительные детали."),
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Переключатели
            SwitchRow(
                title = tr("Озвучивать ответы"),
                subtitle = tr("Читать ответы ИИ голосом (системный синтез речи)"),
                checked = speak,
                onCheckedChange = { speak = it; setFlag(AI_KEY_SPEAK_REPLIES, it) }
            )
            SwitchRow(
                title = tr("Подтверждать действия устройства"),
                subtitle = tr("Спрашивать «Выполнить?» перед запуском приложения или команды телефона"),
                checked = confirmActions,
                onCheckedChange = { confirmActions = it; setFlag(AI_KEY_CONFIRM_DEVICE_ACTIONS, it) }
            )
            SwitchRow(
                title = tr("Сохранять историю"),
                subtitle = tr("Хранить диалоги в памяти телефона. При выключении файл истории удаляется"),
                checked = saveHistory,
                onCheckedChange = { value ->
                    saveHistory = value
                    setFlag(AI_KEY_SAVE_HISTORY, value)
                    if (!value) aiChatHistoryFile(context).delete()
                }
            )

            // Модель ума
            SettingsCard(title = tr("Модель ума")) {
                Text(
                    tr("Локальный движок ShellClock AI работает прямо на телефоне, без сервера. Основные команды и вопросы обрабатываются офлайн."),
                    fontSize = 14.sp
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    tr("Фактов в базе знаний:") + " ${AI_KNOWLEDGE.size}",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    tr("В сети выполняются только переводы, курсы валют и поиск в энциклопедии."),
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Разрешения
            SettingsCard(title = tr("Разрешения")) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(tr("Камера"), fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Text(
                            if (hasCameraPermission) tr("Разрешение выдано") else tr("Нужно для фото и видео"),
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(onClick = { cameraLauncher.launch(Manifest.permission.CAMERA) }) {
                        Text(if (hasCameraPermission) tr("Проверить") else tr("Разрешить"))
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(tr("Администратор устройства"), fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Text(
                            if (hasAdmin) tr("Права выданы") else tr("Нужно для блокировки экрана по команде"),
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(onClick = {
                        if (hasAdmin) {
                            startActivitySafely(context, Intent(Settings.ACTION_SECURITY_SETTINGS)) { statusMessage = it }
                        } else {
                            val intent = Intent(android.app.admin.DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
                                putExtra(android.app.admin.DevicePolicyManager.EXTRA_DEVICE_ADMIN, DeviceAdminReceiverCompat.component(context))
                                putExtra(android.app.admin.DevicePolicyManager.EXTRA_ADD_EXPLANATION, adminExplanation)
                            }
                            adminLauncher.launch(intent)
                        }
                    }) {
                        Text(if (hasAdmin) tr("Настройки") else tr("Разрешить"))
                    }
                }
            }

            // Данные
            SettingsCard(title = tr("Данные")) {
                OutlinedButton(
                    onClick = { showClearHistoryDialog = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Delete, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(tr("Очистить историю"))
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { showResetDialog = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.RestartAlt, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(tr("Сбросить настройки ИИ"))
                }
            }

            statusMessage?.let {
                Text(it, fontSize = 13.sp, color = MaterialTheme.colorScheme.primary, modifier = Modifier.fillMaxWidth())
            }

            Spacer(Modifier.height(24.dp))
        }
    }

    if (showClearHistoryDialog) {
        AlertDialog(
            onDismissRequest = { showClearHistoryDialog = false },
            title = { Text(tr("Очистить историю")) },
            text = { Text(tr("Все сохранённые диалоги и сессии будут удалены. Продолжить?")) },
            confirmButton = {
                TextButton(onClick = {
                    aiChatHistoryFile(context).delete()
                    context.filesDir.listFiles()
                        ?.filter { it.name.startsWith("ai_current_dialog") }
                        ?.forEach { it.delete() }
                    showClearHistoryDialog = false
                    statusMessage = clearedMessage
                }) { Text(tr("Очистить")) }
            },
            dismissButton = {
                TextButton(onClick = { showClearHistoryDialog = false }) { Text(tr("Отмена")) }
            }
        )
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text(tr("Сбросить настройки ИИ")) },
            text = { Text(tr("Все настройки ИИ вернутся к значениям по умолчанию. История чата сохранится.")) },
            confirmButton = {
                TextButton(onClick = {
                    prefs.edit().clear().apply()
                    detailed = false
                    speak = false
                    confirmActions = true
                    saveHistory = true
                    showResetDialog = false
                    statusMessage = resetMessage
                }) { Text(tr("Сбросить")) }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) { Text(tr("Отмена")) }
            }
        )
    }
}

// Запуск системного экрана: отсутствие обработчика не должно ронять экран настроек.
private fun startActivitySafely(context: Context, intent: Intent, onError: (String) -> Unit) {
    try {
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (e: Exception) {
        onError(trStatic(context, "Не удалось открыть системные настройки"))
    }
}

@Composable
private fun SettingsCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            content()
        }
    }
}

@Composable
private fun SwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth().clickable { onCheckedChange(!checked) }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Text(subtitle, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}
