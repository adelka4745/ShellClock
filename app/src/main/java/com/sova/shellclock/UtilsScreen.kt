package com.sova.shellclock

import android.content.Context
import android.content.Intent
import android.graphics.Paint
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.camera2.CameraManager
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.view.Surface
import android.view.WindowManager
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun UtilsScreen(
    scaleMultiplier: Float,
    onBack: () -> Unit,
    onOpenAi: () -> Unit,
    onOpenScreen: (Screen) -> Unit = {},
    onOpenSettings: () -> Unit = {},
    timeZone: TimeZone = TimeZone.getDefault(),
    timeZoneLabel: String = "системный"
) {
    var currentUtility by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current

    var currencyText by remember { mutableStateOf("Загрузка...") }

    LaunchedEffect(Unit) {
        currencyText = fetchCurrencyRatesText()
    }

    if (currentUtility != null) {
        val showHeader = currentUtility != "AI"
        Column(modifier = Modifier.fillMaxSize()) {
            if (showHeader) {
                Row(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { currentUtility = null }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr("Назад")) }
                    Text(tr(currentUtility!!), fontSize = 24.sp, fontWeight = FontWeight.Bold)
                }
            }
            when (currentUtility) {
                "AI" -> AiScreenInternal(
                    onBack = { currentUtility = null },
                    onOpenScreen = { currentUtility = null; onOpenScreen(it) },
                    onOpenUtility = { currentUtility = it },
                    onOpenSettings = { currentUtility = null; onOpenSettings() },
                    timeZone = timeZone,
                    timeZoneLabel = timeZoneLabel
                )
                "Фонарик" -> FlashlightScreen()
                "Компас" -> CompassScreen()
                "Заметки" -> NotesScreen()
                "Калькулятор" -> CalculatorScreen()
                "Конвертер" -> UnitConverterScreen()
                "Даты" -> DateToolsScreen()
                "Жребий" -> RandomPickerScreen()
                "Мемы" -> MemeScreen()
            }
        }
        return
    }

    // Главный экран Утилит
    Column(modifier = Modifier.fillMaxSize()) {
        Row(modifier = Modifier.fillMaxWidth().padding(start = 8.dp, end = 16.dp, top = 40.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr("Назад")) }
            Text(tr("Утилиты"), fontSize = (28 * scaleMultiplier).sp, fontWeight = FontWeight.Bold)
        }

        LazyColumn(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // AI (Полноэкранный вызов)
            item {
                ElevatedCard(
                    modifier = Modifier.fillMaxWidth().clickable { currentUtility = "AI" },
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primary
                        ) {
                            Icon(Icons.Default.SmartToy, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.padding(10.dp).size(28.dp))
                        }
                        Spacer(Modifier.width(16.dp))
                        Column {
                            Text("Sova AI / ShellClock AI", fontSize = (18 * scaleMultiplier).sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                            Text("Многоязычный ИИ с памятью контекста", fontSize = (13 * scaleMultiplier).sp, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f))
                        }
                    }
                }
            }

            // Курсы валют
            item {
                ElevatedCard(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text(tr("Курсы валют (ЦБ РФ)"), fontSize = (18 * scaleMultiplier).sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(4.dp))
                        Text(currencyText, fontSize = (15 * scaleMultiplier).sp)
                    }
                }
            }

            // Утилиты
            item { UtilsButton(tr("Зал Славы Мемов"), tr("Все мемы и рофлы"), Icons.Default.SentimentVerySatisfied) { currentUtility = "Мемы" } }
            item { UtilsButton(tr("Фонарик"), tr("Включить/выключить вспышку"), Icons.Default.FlashOn) { currentUtility = "Фонарик" } }
            item { UtilsButton(tr("Компас"), tr("Стороны света"), Icons.Default.Explore) { currentUtility = "Компас" } }
            item { UtilsButton(tr("Заметки"), tr("Быстрые записи"), Icons.Default.Note) { currentUtility = "Заметки" } }
            item { UtilsButton(tr("Калькулятор"), tr("Простые вычисления"), Icons.Default.Calculate) { currentUtility = "Калькулятор" } }
            item { UtilsButton(tr("Конвертер"), tr("Длина, масса, объём, температура"), Icons.Default.SwapHoriz) { currentUtility = "Конвертер" } }
            item { UtilsButton(tr("Даты"), tr("Отсчёт до Нового года и события, разница дат"), Icons.Default.DateRange) { currentUtility = "Даты" } }
            item { UtilsButton(tr("Жребий"), tr("Монетка и случайное число"), Icons.Default.Casino) { currentUtility = "Жребий" } }

            // Радио
            item {
                Card(modifier = Modifier.fillMaxWidth().clickable {
                    try { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://radiopotok.ru/"))) } catch (e: Exception) { }
                }, shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(tr("Радио"), fontSize = (18 * scaleMultiplier).sp, fontWeight = FontWeight.Bold)
                            Text(tr("Слушать онлайн (Радиопоток)"), fontSize = (14 * scaleMultiplier).sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

// ==========================================
// ВСТРОЕННЫЙ ПОЛНОЭКРАННЫЙ AI
// ==========================================

data class AiChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val sender: String,
    val text: String,
    val isUser: Boolean,
    val timestamp: Long = System.currentTimeMillis()
)

data class AiChatSession(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val updatedAt: Long = System.currentTimeMillis(),
    val messages: List<AiChatMessage> = emptyList()
)

private fun serializeChatSession(session: AiChatSession): JSONObject {
    val json = JSONObject()
    json.put("id", session.id)
    json.put("title", session.title)
    json.put("updatedAt", session.updatedAt)
    val array = JSONArray()
    session.messages.forEach { msg ->
        val item = JSONObject()
        item.put("id", msg.id)
        item.put("sender", msg.sender)
        item.put("text", msg.text)
        item.put("isUser", msg.isUser)
        item.put("timestamp", msg.timestamp)
        array.put(item)
    }
    json.put("messages", array)
    return json
}

private fun deserializeChatSession(json: JSONObject): AiChatSession {
    val id = json.optString("id", UUID.randomUUID().toString())
    val title = json.optString("title", "Новый чат")
    val updatedAt = json.optLong("updatedAt", System.currentTimeMillis())
    val messagesList = mutableListOf<AiChatMessage>()
    val array = json.optJSONArray("messages") ?: JSONArray()
    for (i in 0 until array.length()) {
        val item = array.getJSONObject(i)
        messagesList.add(
            AiChatMessage(
                id = item.optString("id", UUID.randomUUID().toString()),
                sender = item.optString("sender", "Система"),
                text = item.optString("text", ""),
                isUser = item.optBoolean("isUser", false),
                timestamp = item.optLong("timestamp", System.currentTimeMillis())
            )
        )
    }
    return AiChatSession(id = id, title = title, updatedAt = updatedAt, messages = messagesList)
}

private fun serializeAllSessions(sessions: List<AiChatSession>, activeSessionId: String): String {
    val root = JSONObject()
    root.put("version", 2)
    root.put("type", "scaidialogs_multi")
    root.put("activeSessionId", activeSessionId)
    val array = JSONArray()
    sessions.forEach { array.put(serializeChatSession(it)) }
    root.put("sessions", array)
    return root.toString(2)
}

private fun deserializeDialog(text: String): List<AiChatMessage> {
    return try {
        val messages = mutableListOf<AiChatMessage>()
        val json = JSONObject(text)
        val array = json.getJSONArray("messages")
        for (i in 0 until array.length()) {
            val item = array.getJSONObject(i)
            messages.add(
                AiChatMessage(
                    id = item.optString("id", UUID.randomUUID().toString()),
                    sender = item.optString("sender", ""),
                    text = item.optString("text", ""),
                    isUser = item.optBoolean("isUser", false),
                    timestamp = item.optLong("timestamp", System.currentTimeMillis())
                )
            )
        }
        messages
    } catch (e: Exception) {
        emptyList()
    }
}

private fun deserializeAllSessions(text: String): Pair<List<AiChatSession>, String?> {
    return try {
        val json = JSONObject(text)
        val activeId = if (json.has("activeSessionId")) json.getString("activeSessionId") else null
        val sessionsList = mutableListOf<AiChatSession>()
        if (json.has("sessions")) {
            val array = json.getJSONArray("sessions")
            for (i in 0 until array.length()) {
                sessionsList.add(deserializeChatSession(array.getJSONObject(i)))
            }
        } else if (json.has("messages")) {
            val singleMessages = deserializeDialog(text)
            if (singleMessages.isNotEmpty()) {
                val firstPrompt = singleMessages.firstOrNull { it.isUser }?.text ?: "Сохраненный чат"
                val title = if (firstPrompt.length > 30) firstPrompt.take(30) + "..." else firstPrompt
                val session = AiChatSession(title = title, messages = singleMessages)
                sessionsList.add(session)
                return sessionsList to session.id
            }
        }
        sessionsList to activeId
    } catch (e: Exception) {
        emptyList<AiChatSession>() to null
    }
}

private fun saveSessionsToLocal(context: Context, sessions: List<AiChatSession>, activeSessionId: String) {
    try {
        val file = File(context.filesDir, "ai_sessions.json")
        file.writeText(serializeAllSessions(sessions, activeSessionId))
    } catch (e: Exception) { }
}

private fun loadSessionsFromLocal(context: Context): Pair<List<AiChatSession>, String?> {
    return try {
        val file = File(context.filesDir, "ai_sessions.json")
        if (file.exists()) {
            deserializeAllSessions(file.readText())
        } else {
            val oldFile = File(context.filesDir, "ai_current_dialog.scaidialogs")
            if (oldFile.exists()) {
                val oldMessages = deserializeDialog(oldFile.readText())
                if (oldMessages.isNotEmpty()) {
                    val firstPrompt = oldMessages.firstOrNull { it.isUser }?.text ?: "Сохраненный чат"
                    val title = if (firstPrompt.length > 30) firstPrompt.take(30) + "..." else firstPrompt
                    val migrated = AiChatSession(title = title, messages = oldMessages)
                    val sessions = listOf(migrated)
                    saveSessionsToLocal(context, sessions, migrated.id)
                    return sessions to migrated.id
                }
            }
            emptyList<AiChatSession>() to null
        }
    } catch (e: Exception) {
        emptyList<AiChatSession>() to null
    }
}

@Composable
internal fun AiScreenInternal(
    onBack: () -> Unit,
    onOpenScreen: (Screen) -> Unit,
    onOpenUtility: (String) -> Unit,
    onOpenSettings: () -> Unit,
    timeZone: TimeZone,
    timeZoneLabel: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

    var inputText by remember { mutableStateOf("") }
    var showBrowser by remember { mutableStateOf(false) }
    var browserUrl by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var lastQuery by remember { mutableStateOf("") }

    val sessions = remember { mutableStateListOf<AiChatSession>() }
    var activeSessionId by remember { mutableStateOf("") }

    var sessionToRename by remember { mutableStateOf<AiChatSession?>(null) }
    var renameInputText by remember { mutableStateOf("") }

    val newChatTitle = tr("Новый чат")

    LaunchedEffect(Unit) {
        if (sessions.isEmpty()) {
            val (loadedSessions, activeId) = loadSessionsFromLocal(context)
            if (loadedSessions.isNotEmpty()) {
                sessions.addAll(loadedSessions)
                activeSessionId = activeId ?: loadedSessions.first().id
            } else {
                val newSession = AiChatSession(title = newChatTitle)
                sessions.add(newSession)
                activeSessionId = newSession.id
                saveSessionsToLocal(context, sessions, activeSessionId)
            }
        }
    }

    val currentSessionIndex = sessions.indexOfFirst { it.id == activeSessionId }
    val currentSession = if (currentSessionIndex >= 0) sessions[currentSessionIndex] else null

    fun persistSessions() {
        saveSessionsToLocal(context, sessions, activeSessionId)
    }

    fun createNewSession(): String {
        val newSession = AiChatSession(title = newChatTitle)
        sessions.add(0, newSession)
        activeSessionId = newSession.id
        persistSessions()
        return newSession.id
    }

    fun addMessageToActiveSession(msg: AiChatMessage) {
        val idx = sessions.indexOfFirst { it.id == activeSessionId }
        if (idx >= 0) {
            val oldSession = sessions[idx]
            val updatedMessages = oldSession.messages + msg
            val newTitle = if (oldSession.title == newChatTitle && msg.isUser) {
                val text = msg.text.trim()
                if (text.length > 25) text.take(25) + "..." else text
            } else {
                oldSession.title
            }
            val updatedSession = oldSession.copy(
                title = newTitle,
                updatedAt = System.currentTimeMillis(),
                messages = updatedMessages
            )
            sessions[idx] = updatedSession
            persistSessions()
        }
    }

    fun addAiResponse(reply: String) {
        addMessageToActiveSession(AiChatMessage(sender = "ShellClock AI", text = reply, isUser = false))
    }

    // ПОМНЯЩИЙ КОНТЕКСТ ДИАЛОГА ИИ
    fun ask(question: String) {
        scope.launch {
            isLoading = true
            lastQuery = question

            // Извлекаем прошлый контекст сообщений активной сессии
            val historyContext = currentSession?.messages?.takeLast(6)?.joinToString(" ") { it.text } ?: ""
            val fullPromptWithContext = if (historyContext.isNotBlank()) "$historyContext $question" else question

            when (val intent = resolveLocalIntent(question, DEFAULT_AI_FACTS) ?: resolveLocalIntent(fullPromptWithContext, DEFAULT_AI_FACTS)) {
                is AiIntent.Arithmetic -> addAiResponse("${intent.expression} = ${formatResult(intent.value)}")
                is AiIntent.Fact -> addAiResponse(intent.answer)
                else -> {
                    val article = fetchWikipediaSummary(question)
                    if (article != null) {
                        addAiResponse(article)
                    } else {
                        addAiResponse("Открываю поиск в Google по вашему запросу...")
                        browserUrl = searchUrl(question)
                        showBrowser = true
                    }
                }
            }
            isLoading = false
        }
    }

    fun executeCommand(text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return

        if (activeSessionId.isEmpty() || currentSession == null) {
            createNewSession()
        }

        addMessageToActiveSession(AiChatMessage(sender = "Вы", text = trimmed, isUser = true))
        inputText = ""
        val normalized = normalizeCommand(trimmed)

        if (normalized.contains("открой в браузере") || normalized.contains("гугл") || normalized.contains("google") || normalized.contains("найди в инете")) {
            val queryToSearch = if (lastQuery.isNotEmpty()) lastQuery else trimmed
            browserUrl = searchUrl(queryToSearch)
            showBrowser = true
            addAiResponse("Открываю браузер по запросу: $queryToSearch")
            return
        }

        val isCodeReq = normalized.contains("код") || normalized.contains("программ") || normalized.contains("напиши") || normalized.contains("скрипт") || normalized.contains("как написать") || normalized.contains("code")
        if (isCodeReq) {
            val sample = generateCodeSample(trimmed)
            addAiResponse(sample)
            return
        }

        when {
            isGreeting(trimmed) -> {
                addAiResponse(AI_GREETING_REPLY)
                return
            }
            isThanks(trimmed) -> {
                addAiResponse("Пожалуйста! Обращайтесь ещё! / You're welcome! / Рәхмәт!")
                return
            }
            isFarewell(trimmed) -> {
                addAiResponse("До свидания! Всегда к вашим услугам! / Goodbye! / Сау булыгыз!")
                return
            }
        }

        if (tokenize(trimmed).contains("будильник")) {
            val request = parseAlarm(trimmed)
            if (request == null) {
                addAiResponse("⏰ Укажите время для будильника, например: «Будильник на 07:30», «Разбуди в 8 утра» или «Поставь будильник через 20 минут».")
            } else {
                addAlarm(context, request.hour, request.minute, request.second)
                addAiResponse(describeAlarm(request))
            }
            return
        }

        if (tokenize(trimmed).contains("таймер")) {
            val spec = parseTimer(trimmed)
            if (spec == null) {
                addAiResponse("⏱ Укажите длительность: «Таймер на 10 минут», «Таймер 1 час 30 минут», «Таймер 1:30».")
            } else {
                val intent = Intent(context, TimerForeground::class.java).apply {
                    putExtra("TIME_LEFT", spec.totalSeconds)
                }
                ContextCompat.startForegroundService(context, intent)
                addAiResponse(describeTimer(spec))
            }
            return
        }

        parseTranslation(trimmed)?.let { request ->
            scope.launch {
                isLoading = true
                val translated = fetchTranslation(request.text, request.from, request.to)
                addAiResponse(translated ?: NETWORK_ERROR)
                isLoading = false
            }
            return
        }

        convertUnits(trimmed)?.let {
            addAiResponse(it)
            return
        }

        findUtility(trimmed)?.let { utility ->
            onOpenUtility(utility)
            addAiResponse("Открываю: $utility")
            return
        }

        if (tokenize(trimmed).any { it in setOf("запиш", "записать", "заметк") }) {
            val note = trimmed.substringAfter("запиши", trimmed.substringAfter("заметка", trimmed.substringAfter("записать", ""))).trim()
            if (note.isEmpty()) {
                onOpenUtility("Заметки")
                addAiResponse("Открываю: Заметки")
            } else {
                val prefs = context.getSharedPreferences("notes_prefs", Context.MODE_PRIVATE)
                val existing = prefs.getString("note", "") ?: ""
                val updated = if (existing.isBlank()) note else existing.trimEnd() + "\n" + note
                prefs.edit().putString("note", updated).apply()
                addAiResponse("Добавил в заметки: \"$note\"")
            }
            return
        }

        if (isDateQuestion(trimmed)) {
            addAiResponse(describeDate(timeZone))
            return
        }

        val wantsTime = tokenize(trimmed).any {
            it in setOf("время", "таймзон", "зон", "часов") || trimmed.lowercase().contains("который час")
        } && !trimmed.lowercase().contains("миров")
        if (wantsTime) {
            addAiResponse(describeNow(timeZone))
            return
        }

        if (isCurrencyRequest(trimmed)) {
            scope.launch {
                isLoading = true
                val (base, target) = parseCurrency(
                    Regex("""(?i)(\d+(?:[.,]\d+)?)\s*([\p{L}]+)""").find(trimmed)?.groupValues?.get(2),
                    Regex("""(?i)(?:в|до)\s+([\p{L}]+)""").find(trimmed)?.groupValues?.get(1) ?: "рублях"
                )
                val rate = try {
                    fetchCurrencyRate(target)
                } catch (e: Exception) {
                    null
                }
                addAiResponse(if (rate != null) describeCurrency(base, target, rate) else NETWORK_ERROR)
                isLoading = false
            }
            return
        }

        fun openActivity(intent: Intent, notFoundMessage: String): Boolean = try {
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            addAiResponse(notFoundMessage)
            false
        }

        when {
            normalized.contains("камера") || normalized.contains("фото") ->
                openActivity(Intent(MediaStore.ACTION_IMAGE_CAPTURE), "Нет приложения для камеры")
            normalized.contains("позвони") || normalized.contains("звонок") || normalized.contains("набрать") -> {
                val digits = normalized.filter { it.isDigit() }
                openActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$digits")), "Нет приложения для звонков")
            }
            normalized.contains("сообщение") || normalized.contains("смс") ->
                openActivity(Intent(Intent.ACTION_VIEW, Uri.parse("sms:")), "Нет приложения для сообщений")
            normalized.contains("github") ->
                openActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/adelka4745/ShellClock")), "Нет браузера")
            normalized.contains("погода") -> {
                lastQuery = "погода"
                addAiResponse("Открываю прогноз в Google...")
                browserUrl = searchUrl("погода")
                showBrowser = true
            }
            else -> {
                when (val intent = resolveLocalIntent(trimmed, DEFAULT_AI_FACTS)) {
                    is AiIntent.Arithmetic -> addAiResponse("${intent.expression} = ${formatResult(intent.value)}")
                    is AiIntent.Fact -> addAiResponse(intent.answer)
                    is AiIntent.OpenScreen -> {
                        onOpenScreen(intent.screen)
                        addAiResponse("Открываю: ${intent.screen.label}")
                    }
                    is AiIntent.OpenUtility -> {
                        onOpenUtility(intent.name)
                        addAiResponse("Открываю: ${intent.name}")
                    }
                    else -> {
                        val query = cleanupQuestion(trimmed)
                        if (query.isNotEmpty()) ask(query)
                        else addAiResponse("Не понял команду. Задайте любой вопрос на русском, английском, татарском или других языках!")
                    }
                }
            }
        }
    }

    if (showBrowser) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(modifier = Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { showBrowser = false }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr("Назад")) }
                Text("Браузер", fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
            AndroidView(
                factory = { ctx ->
                    WebView(ctx).apply {
                        settings.javaScriptEnabled = true
                        webViewClient = WebViewClient()
                    }
                },
                update = { it.loadUrl(browserUrl) },
                modifier = Modifier.fillMaxSize()
            )
        }
        return
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri: Uri? ->
        uri?.let {
            try {
                context.contentResolver.openOutputStream(it)?.use { stream ->
                    val textToExport = if (currentSession != null) serializeAllSessions(listOf(currentSession), currentSession.id) else ""
                    stream.write(textToExport.toByteArray())
                }
            } catch (e: Exception) { }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri?.let {
            try {
                val content = context.contentResolver.openInputStream(it)?.bufferedReader()?.use { r -> r.readText() } ?: ""
                val (importedSessions, activeId) = deserializeAllSessions(content)
                if (importedSessions.isNotEmpty()) {
                    importedSessions.forEach { session ->
                        val existingIdx = sessions.indexOfFirst { s -> s.id == session.id }
                        if (existingIdx >= 0) sessions[existingIdx] = session
                        else sessions.add(0, session)
                    }
                    activeSessionId = activeId ?: importedSessions.first().id
                    persistSessions()
                }
            } catch (e: Exception) { }
        }
    }

    sessionToRename?.let { targetSession ->
        AlertDialog(
            onDismissRequest = { sessionToRename = null },
            title = { Text(tr("Переименовать чат")) },
            text = {
                OutlinedTextField(
                    value = renameInputText,
                    onValueChange = { renameInputText = it },
                    label = { Text(tr("Название чата")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val newTitle = renameInputText.trim()
                        if (newTitle.isNotEmpty()) {
                            val idx = sessions.indexOfFirst { it.id == targetSession.id }
                            if (idx >= 0) {
                                sessions[idx] = sessions[idx].copy(title = newTitle)
                                persistSessions()
                            }
                        }
                        sessionToRename = null
                    }
                ) {
                    Text(tr("Сохранить"))
                }
            },
            dismissButton = {
                TextButton(onClick = { sessionToRename = null }) {
                    Text(tr("Отмена"))
                }
            }
        )
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(modifier = Modifier.width(300.dp)) {
                Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.Forum, contentDescription = tr("История диалогов"), tint = MaterialTheme.colorScheme.primary)
                            Text(tr("История диалогов"), fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        }
                        IconButton(onClick = { scope.launch { drawerState.close() } }) {
                            Icon(Icons.Default.Close, contentDescription = tr("Закрыть"))
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    Button(
                        onClick = {
                            createNewSession()
                            scope.launch { drawerState.close() }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Add, contentDescription = tr("Новый чат"))
                        Spacer(Modifier.width(8.dp))
                        Text("+ " + tr("Новый чат"))
                    }

                    Spacer(Modifier.height(16.dp))
                    Text(tr("СЕССИИ"), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(8.dp))

                    val sortedSessions = remember(sessions.size, sessions.map { it.updatedAt }) {
                        sessions.sortedByDescending { it.updatedAt }
                    }

                    LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(sortedSessions, key = { it.id }) { session ->
                            val isSelected = session.id == activeSessionId
                            Surface(
                                selected = isSelected,
                                onClick = {
                                    activeSessionId = session.id
                                    persistSessions()
                                    scope.launch { drawerState.close() }
                                },
                                shape = MaterialTheme.shapes.medium,
                                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = session.title,
                                            fontSize = 14.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = "${session.messages.size} сообщ.",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    Row {
                                        IconButton(
                                            onClick = {
                                                sessionToRename = session
                                                renameInputText = session.title
                                            },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(Icons.Default.Edit, contentDescription = tr("Переименовать"), modifier = Modifier.size(16.dp))
                                        }

                                        IconButton(
                                            onClick = {
                                                val sessionIdx = sessions.indexOfFirst { s -> s.id == session.id }
                                                if (sessionIdx >= 0) {
                                                    sessions.removeAt(sessionIdx)
                                                    if (sessions.isEmpty()) {
                                                        createNewSession()
                                                    } else if (activeSessionId == session.id) {
                                                        activeSessionId = sessions.first().id
                                                    }
                                                    persistSessions()
                                                }
                                            },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(Icons.Default.Delete, contentDescription = tr("Удалить"), modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = tr("Всего сохраненных сессий:") + " ${sessions.size}",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )
                }
            }
        }
    ) {
        Column(modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top)).padding(horizontal = 12.dp, vertical = 8.dp).imePadding()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr("Назад")) }
                    IconButton(onClick = { scope.launch { drawerState.open() } }) {
                        Icon(Icons.Default.Menu, contentDescription = tr("История диалогов"))
                    }
                    Text(
                        text = currentSession?.title ?: "Sova AI",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    IconButton(onClick = { createNewSession() }) {
                        Icon(Icons.Default.Add, contentDescription = tr("Новый чат"))
                    }
                    IconButton(onClick = { exportLauncher.launch("chat_session.scaidialogs") }) {
                        Icon(Icons.Default.FileUpload, contentDescription = tr("Сохранить сессию"))
                    }
                    IconButton(onClick = { importLauncher.launch(arrayOf("text/plain", "*/*")) }) {
                        Icon(Icons.Default.FileDownload, contentDescription = tr("Загрузить сессию"))
                    }
                }
            }

            val chatHistory = currentSession?.messages ?: emptyList()

            Column(modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
                if (chatHistory.isEmpty()) {
                    Spacer(Modifier.height(16.dp))
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(20.dp)) {
                            Text("👋 Многоязычный ShellClock / Sova AI!", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "• Запоминает контекст диалога в течение всей беседы\n" +
                                "• Переключение провайдеров API (нажатие ⚙️ в шапке)\n" +
                                "• Многоязычный словарь (RU, EN, TT, DE, FR, ES, IT, TR, KK, UZ, ZH, JA)\n" +
                                "• Генерация кода: Python, Kotlin, Java, C++, C, Assembly, Go, Rust, Bash, SQL, HTML",
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    chatHistory.forEach { msg ->
                        Spacer(Modifier.height(8.dp))
                        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = if (msg.isUser) Alignment.CenterEnd else Alignment.CenterStart) {
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = if (msg.isUser) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text(msg.sender, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (msg.isUser) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSecondaryContainer)
                                    Spacer(Modifier.height(4.dp))
                                    if (msg.isUser) {
                                        Text(msg.text, fontSize = 15.sp, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                    } else {
                                        RenderMarkdownText(text = msg.text)
                                    }
                                }
                            }
                        }
                    }
                }

                if (isLoading) {
                    Spacer(Modifier.height(12.dp))
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
                }
            }

            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                label = { Text("Задай вопрос / Ask / Сөрагыз...") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                trailingIcon = {
                    IconButton(onClick = { executeCommand(inputText) }) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Отправить", tint = MaterialTheme.colorScheme.primary)
                    }
                }
            )
        }
    }
}

// --- Компонент рендеринга Markdown и подсвеченных карточек кода ---

@Composable
private fun RenderMarkdownText(text: String) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val copiedMessage = tr("Код скопирован в буфер!")

    val codeBlockRegex = Regex("""```(\w*)\n?([\s\S]*?)```""")
    val matches = codeBlockRegex.findAll(text).toList()

    if (matches.isEmpty()) {
        Text(text = text, fontSize = 15.sp)
        return
    }

    var lastIndex = 0
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for (match in matches) {
            val range = match.range
            if (range.first > lastIndex) {
                val normalPart = text.substring(lastIndex, range.first).trim()
                if (normalPart.isNotEmpty()) {
                    Text(text = normalPart, fontSize = 15.sp)
                }
            }

            val lang = match.groupValues[1].ifBlank { "CODE" }.uppercase()
            val code = match.groupValues[2].trim()

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.Code, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                            Text(lang, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(
                            onClick = {
                                clipboardManager.setText(AnnotatedString(code))
                                Toast.makeText(context, copiedMessage, Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = tr("Копировать"), tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = code,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            lastIndex = range.last + 1
        }

        if (lastIndex < text.length) {
            val remaining = text.substring(lastIndex).trim()
            if (remaining.isNotEmpty()) {
                Text(text = remaining, fontSize = 15.sp)
            }
        }
    }
}


// ==========================================
// ОСТАЛЬНЫЕ ЭКРАНЫ УТИЛИТ
// ==========================================

@Composable
private fun MemeScreen() {
    val jokesList = listOf(
        "Дэвид Базуки ненавидит свое имя. Поэтому в мемах его называют David Bazooka (Дэвид Базука).",
        "Что делает Дэвид Базуки, когда видит классические головы в Roblox? Он их удаляет. Это его личная миссия.",
        "Почему Дэвид Базуки не играет в свою игру? Потому что он заходит с фейкового аккаунта, чтобы его не закидали проклятиями.",
        "Дэвид Базуки — единственный человек, которого проклинают всем Роблоксом, а он все равно выпускает обновления.",
        "Если ты скажешь «Дэвид Базуки», Roblox автоматически удалит твою классическую голову.",
        "Дэвид Базуки не боится хейтеров. Он боится, что игроки вернут себе классические лица.",
        "Что сказал Дэвид Базуки, когда увидел гору проклятий в свой адрес? «Это фича, а не баг».",
        "Дэвид Базуки — это человек, который смог превратить игру в маркетплейс и назвать это «эволюцией».",
        "Почему Дэвид Базуки не заходит на Reddit? Потому что там его уже забанили (как и всех нас).",
        "Дэвид Базуки думает, что «Roblox Plus» — это хорошая идея. Мы думаем иначе.",
        "Дэвид Базуки однажды сказал: «Мы хотим, чтобы дети могли играть бесплатно». А потом добавил подписку.",
        "Если бы Дэвид Базуки был супергероем, его суперсила была бы «Удалять классические головы на расстоянии».",
        "Что общего у Дэвида Базуки и страшной черепахи? Оба выглядят мило, пока не откусят тебе руку.",
        "Страшная черепаха из мемов — это просто Дэвид Базуки в панцире. Она тоже удаляет контент, который ей не нравится.",
        "Дэвид Базуки сказал, что Roblox будет как Pixar. Но пока что он похож на страшную черепаху, которая медленно ползет к твоему кошельку.",
        "Почему Дэвид Базуки не боится страшной черепахи? Потому что он уже забрал у нее классическую голову.",
        "Дэвид Базуки — это доказательство того, что даже страшная черепаха может стать CEO, если у нее достаточно патентов.",
        "Когда Дэвид Базуки видит страшную черепаху, он говорит: «А можно это запаковать в Roblox Plus?»",
        "Страшная черепаха боится только одного: что Дэвид Базуки удалит ее панцирь и заменит на «динамический».",
        "Дэвид Базуки не боится проклятий. Он боится, что игроки перестанут покупать Robux.",
        "Существует 10 типов людей: те, кто понимают двоичную систему, и те, кто не понимают.",
        "Программист ставит на ночь два стакана: один с водой — если захочет пить, а другой пустой — если не захочет.",
        "Код работает? Не трогай. Код не работает? Скажи всем, что это концептуальная фича.",
        "В 3 часа ночи даже самая банальная синтаксическая ошибка кажется глубокой философской тайной.",
        "Заходит тестировщик в бар. Заказывает кружку пива. 0 кружек пива. 999999 кружек. Ящерицу. -1 кружку. Всё работает!",
        "Первое правило разработки: если программа заработала с первого раза, проверь, тот ли файл ты запустил.",
        "Почему программисты предпочитают тёмную тему? Потому что свет привлекает баги!",
        "Джуниор разработчик: «Я починил баг!». Сеньор разработчик: «Отлично, теперь найди 5 новых, которые ты только что создал».",
        "Будильник в 06:00: «ВСТАВАЙ, МИР ЖДЁТ!». Я в 06:01: «Ещё 5 минуточек...» *Просыпаюсь в 14:30*.",
        "Самый опасный экстремальный спорт — это ставить будильник на 7:00 и ложиться спать в 4:30 со словами «ну часа три посплю».",
        "Когда поставил будильник на 07:00, а сам проснулся в 06:59 — абсолютная победа над разумом и временем!",
        "Таймер на 10 минут во время варки макарон — вечность. Таймер на 10 минут в соцсетях — полторы секунды.",
        "Фонарик на телефоне в 2 часа ночи: слепит как второе Солнце. Фонарик в темноте когда ищешь ключи: подсвечивает полсантиметра.",
        "Мой мозг в 3:00 ночи: «А помнишь, как в 2015 году ты случайно сказал \"спасибо вам тоже\" кассиру?»",
        "Когда открываешь калькулятор на телефоне, чтобы перепроверить «7 + 5 = 12» — чисто для уверенности.",
        "Заряд аккумулятора: 1%. Я: «Держись, браток, нам ещё видео досмотреть!». Телефон: *гасит экран*.",
        "Заходит разработчик в кафе и заказывает кастомную тему. Кафе крашится с NullPointerException.",
        "Когда заказчик говорит «тут делов на 5 минут», планируй проект на три месяца.",
        "Классический баг: на моём устройстве всё работает!",
        "Словарь ИИ в ShellClock настолько мощный, что знает ответы даже на те вопросы, которые ты ещё не придумал.",
        "Страшная черепаха увидела, сколько мемов добавили в ShellClock, и решила уйти на пенсию.",
        "Компас показывает на север, но душа программиста всегда стремится к кофеварке.",
        "Секундомер зафиксировал рекорд: 0.01 секунды — именно столько времени нужно, чтобы отклонить будильник утром.",
        "Калькулятор ShellClock — единственное место, где деление на ноль не приводит к взрыву Вселенной.",
        "Когда спросил у AI «как дела», а он ответил «Тикаю и считаю». Уважение +100.",
        "Почему секундомер никогда не опаздывает? Потому что у него все секунды под контролем!",
        "Лучший будильник — это громкий звук падающего телефона на плитку.",
        "Офлайн AI в ShellClock: работает даже в бункере и на необитаемом острове!",
        "Дэвид Базуки пытается удалить эту строчку мема, но у него нет прав доступа."
    ).distinct()

    LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(jokesList) { joke ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant), modifier = Modifier.fillMaxWidth()) {
                Text(joke, modifier = Modifier.padding(16.dp), fontSize = 16.sp)
            }
        }
    }
}

@Composable
private fun FlashlightScreen() {
    val context = LocalContext.current
    var isOn by remember { mutableStateOf(false) }
    val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
    val cameraId = cameraManager.cameraIdList.firstOrNull()

    fun toggle() {
        if (cameraId == null) return
        try {
            cameraManager.setTorchMode(cameraId, !isOn)
            isOn = !isOn
        } catch (e: Exception) { }
    }

    DisposableEffect(cameraId) {
        onDispose {
            if (isOn && cameraId != null) try { cameraManager.setTorchMode(cameraId, false) } catch (e: Exception) { }
        }
    }

    Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Button(onClick = { toggle() }, modifier = Modifier.size(150.dp)) {
            Icon(Icons.Default.FlashOn, contentDescription = null, modifier = Modifier.size(64.dp))
        }
        Spacer(Modifier.height(16.dp))
        Text(if (isOn) tr("Включен") else tr("Выключен"), fontSize = 24.sp)
    }
}

@Composable
private fun CompassScreen() {
    val context = LocalContext.current

    val rotation = remember { mutableFloatStateOf(0f) }
    val azimuth = ((rotation.floatValue % 360f) + 360f) % 360f

    val needle = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(azimuth) {
        val diff = ((azimuth - needle.floatValue + 540f) % 360f) - 180f
        needle.floatValue = (((needle.floatValue + diff * 0.2f) % 360f) + 360f) % 360f
    }

    var hasSensor by remember { mutableStateOf(true) }
    var hasMagnetometer by remember { mutableStateOf(true) }
    var accuracy by remember { mutableIntStateOf(SensorManager.SENSOR_STATUS_ACCURACY_HIGH) }

    DisposableEffect(Unit) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val rotationSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val magnetometer = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

        var gravity: FloatArray? = null
        var geomagnetic: FloatArray? = null
        var lastAzimuth: Float? = null
        val lastRotation = FloatArray(8)

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val rotationMatrix = FloatArray(9)
                if (rotationSensor != null) {
                    val smoothed = FloatArray(event.values.size)
                    for (i in event.values.indices) smoothed[i] = lowPass(event.values[i], if (i < lastRotation.size) lastRotation[i] else null).also { lastRotation[i] = it }
                    SensorManager.getRotationMatrixFromVector(rotationMatrix, smoothed)
                } else {
                    when (event.sensor.type) {
                        Sensor.TYPE_ACCELEROMETER -> gravity = lowPassArray(event.values.clone(), gravity)
                        Sensor.TYPE_MAGNETIC_FIELD -> geomagnetic = lowPassArray(event.values.clone(), geomagnetic)
                    }
                    val g = gravity ?: return
                    val m = geomagnetic ?: return
                    if (!SensorManager.getRotationMatrix(rotationMatrix, null, g, m)) return
                }

                val display = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    context.display
                } else {
                    @Suppress("DEPRECATION")
                    (context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager)?.defaultDisplay
                } ?: return
                val remapped = FloatArray(9)
                when (display.rotation) {
                    Surface.ROTATION_90 -> SensorManager.remapCoordinateSystem(rotationMatrix, SensorManager.AXIS_Y, SensorManager.AXIS_MINUS_X, remapped)
                    Surface.ROTATION_180 -> SensorManager.remapCoordinateSystem(rotationMatrix, SensorManager.AXIS_MINUS_X, SensorManager.AXIS_MINUS_Y, remapped)
                    Surface.ROTATION_270 -> SensorManager.remapCoordinateSystem(rotationMatrix, SensorManager.AXIS_MINUS_Y, SensorManager.AXIS_X, remapped)
                    else -> System.arraycopy(rotationMatrix, 0, remapped, 0, 9)
                }

                val orientation = FloatArray(3)
                SensorManager.getOrientation(remapped, orientation)
                val current = Math.toDegrees(orientation[0].toDouble()).toFloat()

                val last = lastAzimuth
                rotation.floatValue += if (last == null) current else (((current - last) % 360f + 540f) % 360f) - 180f
                lastAzimuth = current
            }

            override fun onAccuracyChanged(sensor: Sensor?, newAccuracy: Int) {
                if (sensor?.type == Sensor.TYPE_ROTATION_VECTOR || sensor?.type == Sensor.TYPE_MAGNETIC_FIELD) accuracy = newAccuracy
            }
        }

        if (rotationSensor != null) {
            sensorManager.registerListener(listener, rotationSensor, SensorManager.SENSOR_DELAY_GAME)
        } else if (accelerometer != null && magnetometer != null) {
            sensorManager.registerListener(listener, accelerometer, SensorManager.SENSOR_DELAY_GAME)
            sensorManager.registerListener(listener, magnetometer, SensorManager.SENSOR_DELAY_GAME)
        } else {
            hasMagnetometer = magnetometer != null
            hasSensor = false
        }
        onDispose { sensorManager.unregisterListener(listener) }
    }

    val direction = when {
        azimuth < 22.5 || azimuth >= 337.5 -> tr("Север (С)")
        azimuth < 67.5 -> tr("Северо-Восток (СВ)")
        azimuth < 112.5 -> tr("Восток (В)")
        azimuth < 157.5 -> tr("Юго-Восток (ЮВ)")
        azimuth < 202.5 -> tr("Юг (Ю)")
        azimuth < 247.5 -> tr("Юго-Запад (ЮЗ)")
        azimuth < 292.5 -> tr("Запад (З)")
        else -> tr("Северо-Запад (СЗ)")
    }

    val textColor = MaterialTheme.colorScheme.onBackground
    val accentColor = MaterialTheme.colorScheme.primary

    Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        if (!hasSensor) {
            Text(
                if (!hasMagnetometer) "В телефоне нет магнитометра — компас недоступен" else "Компас недоступен: нет подходящих датчиков",
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(16.dp)
            )
        }
        Canvas(modifier = Modifier.size(300.dp)) {
            val center = Offset(size.width / 2, size.height / 2)
            val radius = size.width / 2 - 10
            drawCircle(Color.Gray, radius = radius, center = center, style = Stroke(width = 4f))

            for (degree in 0 until 360 step 30) {
                val radians = Math.toRadians((degree - needle.floatValue).toDouble())
                val outer = Offset(center.x + radius * sin(radians).toFloat(), center.y - radius * cos(radians).toFloat())
                val inner = Offset(
                    center.x + (radius - 14f) * sin(radians).toFloat(),
                    center.y - (radius - 14f) * cos(radians).toFloat()
                )
                drawLine(Color.Gray, start = inner, end = outer, strokeWidth = 4f)
            }

            drawContext.canvas.nativeCanvas.apply {
                val paint = Paint().apply { color = textColor.toArgb(); textSize = 44f; textAlign = Paint.Align.CENTER }
                fun letter(deg: Double, text: String, color: Int) {
                    val radians = Math.toRadians((deg - needle.floatValue).toDouble())
                    val x = center.x + (radius - 46f) * sin(radians).toFloat()
                    val y = center.y - (radius - 46f) * cos(radians).toFloat() + 16f
                    drawText(text, x, y, Paint(paint).apply { this.color = color })
                }
                letter(0.0, "С", android.graphics.Color.RED)
                letter(90.0, "В", textColor.toArgb())
                letter(180.0, "Ю", textColor.toArgb())
                letter(270.0, "З", textColor.toArgb())
            }

            rotate(degrees = -needle.floatValue, pivot = center) {
                val path = Path().apply {
                    moveTo(center.x, center.y - 80f); lineTo(center.x - 20f, center.y); lineTo(center.x + 20f, center.y); close()
                }
                drawPath(path, Color.Red)
                val path2 = Path().apply {
                    moveTo(center.x, center.y + 80f); lineTo(center.x - 20f, center.y); lineTo(center.x + 20f, center.y); close()
                }
                drawPath(path2, Color.Gray)
            }
            drawCircle(textColor, radius = 6f, center = center)

            val markSize = 12f
            val heading = Path().apply {
                moveTo(center.x, center.y - radius + 4f)
                lineTo(center.x - markSize, center.y - radius - 10f)
                lineTo(center.x + markSize, center.y - radius - 10f)
                close()
            }
            drawPath(heading, accentColor)
        }
        Spacer(Modifier.height(16.dp))
        Text("${azimuth.toInt()}°", fontSize = 32.sp, fontWeight = FontWeight.Bold)
        Text(direction, fontSize = 24.sp, color = MaterialTheme.colorScheme.primary)
        if (hasSensor) {
            val accuracyText = when (accuracy) {
                SensorManager.SENSOR_STATUS_UNRELIABLE, SensorManager.SENSOR_STATUS_NO_CONTACT -> "Датчик неточен: поводите телефоном «восьмёркой»"
                SensorManager.SENSOR_STATUS_ACCURACY_LOW -> "Низкая точность — откалибруйте телефон движением «восьмёркой»"
                SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM -> "Средняя точность компаса"
                else -> "Точность высокая"
            }
            Text(accuracyText, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp))
        }
    }
}

private fun lowPass(input: Float, previous: Float?): Float =
    if (previous == null) input else previous + 0.25f * (input - previous)

private fun lowPassArray(input: FloatArray, output: FloatArray?): FloatArray {
    if (output == null) return input.copyOf()
    for (i in input.indices) output[i] = lowPass(input[i], output[i])
    return output
}

@Composable
private fun NotesScreen() {
    val context = LocalContext.current
    val prefs = context.getSharedPreferences("notes_prefs", Context.MODE_PRIVATE)
    var text by remember { mutableStateOf(prefs.getString("note", "") ?: "") }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri: Uri? ->
        uri?.let {
            try {
                val date = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())
                val content = "[SHELLCLOCK NOTES]\nDATE: $date\n---\n$text"
                context.contentResolver.openOutputStream(it)?.use { stream -> stream.write(content.toByteArray()) }
            } catch (e: Exception) { }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri?.let {
            try {
                val content = context.contentResolver.openInputStream(it)?.bufferedReader()?.use { reader -> reader.readText() } ?: ""
                val normalized = content.replace("\r\n", "\n")
                if (normalized.startsWith("[SHELLCLOCK NOTES]")) {
                    val parts = normalized.split("---\n", limit = 2)
                    if (parts.size == 2) {
                        text = parts[1]
                        prefs.edit().putString("note", text).apply()
                    }
                } else {
                    text = normalized
                    prefs.edit().putString("note", text).apply()
                }
            } catch (e: Exception) { }
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { exportLauncher.launch("note.scn") }, modifier = Modifier.weight(1f)) {
                Icon(Icons.Default.FileUpload, contentDescription = null)
                Spacer(Modifier.width(4.dp))
                Text(tr("Экспорт"))
            }
            Button(onClick = { importLauncher.launch(arrayOf("*/*")) }, modifier = Modifier.weight(1f)) {
                Icon(Icons.Default.FileDownload, contentDescription = null)
                Spacer(Modifier.width(4.dp))
                Text(tr("Импорт"))
            }
        }
        Spacer(Modifier.height(16.dp))
        OutlinedTextField(
            value = text,
            onValueChange = { text = it; prefs.edit().putString("note", text).apply() },
            modifier = Modifier.fillMaxSize(),
            label = { Text(tr("Быстрые записи")) }
        )
    }
}

@Composable
private fun CalculatorScreen() {
    var display by remember { mutableStateOf("0") }
    var replaceOnNextDigit by remember { mutableStateOf(true) }
    var currentInput by remember { mutableStateOf("") }
    var operator by remember { mutableStateOf<String?>(null) }
    var previousValue by remember { mutableStateOf<Double?>(null) }
    val errorText = tr("Ошибка")

    fun format(value: Double): String = if (value.isNaN() || value.isInfinite()) errorText else formatResult(value)

    fun onDigit(digit: String) {
        if (replaceOnNextDigit) { display = digit; currentInput = digit; replaceOnNextDigit = false }
        else { display += digit; currentInput += digit }
    }
    fun onOperator(op: String) {
        if (currentInput.isNotEmpty()) {
            if (previousValue != null && operator != null) {
                val result = calculate(previousValue!!, currentInput.toDoubleOrNull() ?: 0.0, operator!!)
                display = format(result); previousValue = result
            } else previousValue = currentInput.toDoubleOrNull() ?: 0.0
            currentInput = ""
        }
        operator = op; display = format(previousValue ?: 0.0) + " " + op
        replaceOnNextDigit = true
    }
    fun onEquals() {
        if (operator != null && previousValue != null && currentInput.isNotEmpty()) {
            val result = calculate(previousValue!!, currentInput.toDoubleOrNull() ?: 0.0, operator!!)
            display = format(result); previousValue = result; currentInput = ""
            currentInput = display; operator = null; replaceOnNextDigit = true
        }
    }
    fun onClear() { display = "0"; currentInput = ""; operator = null; previousValue = null; replaceOnNextDigit = true }
    fun onDecimal() {
        if (replaceOnNextDigit) { display = "0."; currentInput = "0."; replaceOnNextDigit = false }
        else if (!currentInput.contains(".")) {
            if (currentInput.isEmpty()) { display += "0."; currentInput = "0." }
            else { display += "."; currentInput += "." }
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text(display, fontSize = 48.sp, fontWeight = FontWeight.Bold, modifier = Modifier.fillMaxWidth().padding(16.dp), maxLines = 1)
        val buttons = listOf(
            listOf("C", "±", "%", "/"), listOf("7", "8", "9", "*"), listOf("4", "5", "6", "-"),
            listOf("1", "2", "3", "+"), listOf("0", ".", "=")
        )
        buttons.forEach { row ->
            Row(modifier = Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { label ->
                    Button(
                        onClick = {
                            when (label) {
                                "C" -> onClear()
                                "±" -> {
                                    val value = currentInput.toDoubleOrNull() ?: return@Button
                                    display = format(-value) + (operator?.let { " $it" } ?: "")
                                    currentInput = format(-value)
                                }
                                "%" -> {
                                    val value = currentInput.toDoubleOrNull() ?: return@Button
                                    display = format(value / 100); currentInput = format(value / 100)
                                }
                                "/", "*", "-", "+" -> onOperator(label)
                                "=" -> onEquals()
                                "." -> onDecimal()
                                else -> onDigit(label)
                            }
                        },
                        modifier = Modifier.fillMaxHeight().weight(1f),
                        colors = if (label in listOf("/", "*", "-", "+", "=")) ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary) else ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) { Text(label, fontSize = 24.sp) }
                }
            }
        }
    }
}

@Composable
private fun UtilsButton(title: String, subtitle: String, icon: ImageVector, onClick: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth().clickable { onClick() }, shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(12.dp))
            Column {
                Text(title, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text(subtitle, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

private fun calculate(a: Double, b: Double, op: String): Double = when (op) {
    "+" -> a + b; "-" -> a - b; "*" -> a * b; "/" -> if (b != 0.0) a / b else Double.NaN; else -> 0.0
}

