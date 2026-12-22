package com.sova.shellclock

import java.security.SecureRandom
import java.util.Calendar
import java.util.Locale
import java.util.Random

// Намерения ShellClock AI: новые команды (приложения, устройство, справка, small talk),
// слэш-команды и справка для UI.

enum class AiDeviceAction {
    FLASHLIGHT_ON, FLASHLIGHT_OFF, FLASHLIGHT_TOGGLE,
    VOLUME_UP, VOLUME_DOWN, VOLUME_MUTE,
    SCREENSHOT,
    OPEN_CAMERA_PHOTO, OPEN_CAMERA_VIDEO,
    ROTATE_SCREEN,
    OPEN_WIFI, OPEN_BLUETOOTH, OPEN_AIRPLANE,
    POWER_MENU, LOCK_SCREEN, OPEN_SETTINGS,
    DND_ON, DND_OFF,
    PLAY_PAUSE, NEXT_TRACK, PREV_TRACK
}

enum class AiSmallTalk {
    HOW_ARE_YOU, CREATOR, JOKE, COMPLIMENT, BORED, IDENTITY_CHECK, THANKS
}

const val FLASHLIGHT_UTILITY = "Фонарик"

fun wordPattern(phrase: String): Regex = Regex("(?<![\\p{L}\\p{N}])${Regex.escape(phrase)}(?![\\p{L}\\p{N}])")

private class PhraseMatcher(entries: List<Pair<Any, List<String>>>) {
    private val compiled = entries.map { (value, phrases) ->
        value to phrases.map { phrase -> wordPattern(phrase.lowercase()) }
    }

    fun match(normalized: String): Any? =
        compiled.firstOrNull { (_, patterns) -> patterns.any { it.containsMatchIn(normalized) } }?.first
}

private val DEVICE_PHRASES: List<Pair<AiDeviceAction, List<String>>> = listOf(
    AiDeviceAction.FLASHLIGHT_OFF to (listOf("выключи фонарик", "отключи фонарик", "выключи фонарь", "погаси фонарик", "закрой фонарик", "flashlight off", "turn off flashlight")),
    AiDeviceAction.FLASHLIGHT_ON to (listOf("включи фонарик", "включи фонарь", "зажги фонарик", "вруби фонарик", "включи вспышку", "открой фонарик", "turn on the flashlight", "turn on flashlight", "flashlight on") +
        listOf("фонарик включи", "фонарик")),
    AiDeviceAction.FLASHLIGHT_TOGGLE to (listOf("переключи фонарик", "фонарик переключи", "включи или выключи фонарик")),
    AiDeviceAction.VOLUME_UP to (listOf(
        "громче", "сделай громче", "прибавь звук", "прибавь громкость", "увеличь громкость", "увеличь звук",
        "louder", "volume up", "turn up the volume", "shengru", "tiao da shengyin", "声音大一点", "тәрәзә күтәр", "тавыш кубәйт"
    ) + listOf("звук громче")),
    AiDeviceAction.VOLUME_DOWN to (listOf(
        "тише", "потише", "сделай тише", "убавь звук", "убавь громкость", "уменьши громкость", "уменьши звук",
        "quieter", "volume down", "turn down the volume", "xiao sheng", "声音小一点", "тавышны кимет"
    ) + listOf("звук тише")),
    AiDeviceAction.VOLUME_MUTE to (listOf(
        "выключи звук", "отключи звук", "без звука", "беззучный режим", "беззвучный режим", "mute", "silent mode",
        "jingyin", "静音", "тавышсыз режим", "тавышын сүндер"
    )),
    AiDeviceAction.SCREENSHOT to (listOf(
        "сделай скриншот", "скриншот", "снимок экрана", "скрин", "screenshot", "jietu", "截图", "экран снимкы"
    )),
    AiDeviceAction.OPEN_CAMERA_PHOTO to (listOf(
        "открой камеру", "сделай фото", "сделай фотографию", "сфотографируй", "камера", "фотоаппарат",
        "take a photo", "open camera", "camera", "paizhao", "拍照", "打开相机", "фото төшер", "фотоаппарат ач"
    )),
    AiDeviceAction.OPEN_CAMERA_VIDEO to (listOf(
        "запиши видео", "сними видео", "запиши ролик", "видеокамера", "открой видеокамеру", "запиши видео на камеру",
        "record video", "open video camera", "lu shipin", "录视频", "видео төшер"
    )),
    AiDeviceAction.ROTATE_SCREEN to (listOf(
        "поверни экран", "переверни экран", "разверни экран", "поворот экрана", "rotate screen", "xuanzhuan pingu",
        "旋转屏幕", "экранны бору"
    )),
    AiDeviceAction.OPEN_WIFI to (listOf("включи wi-fi", "включи wifi", "вайфай", "wi-fi", "wifi", "open wifi", "打开wifi", "wi-fi ач")),
    AiDeviceAction.OPEN_BLUETOOTH to (listOf("включи блютуз", "включи bluetooth", "блюпуп", "bluetooth", "打开蓝牙", "bluetooth ач")),
    AiDeviceAction.OPEN_AIRPLANE to (listOf(
        "включи авиарежим", "авиарежим", "самолетный режим", "режим полета", "airplane mode", "飞行模式",
        "flying mode", "очыш режимы"
    )),
    AiDeviceAction.POWER_MENU to (listOf(
        "выключи телефон", "выключи телефон.", "перезагрузись", "перезагрузи телефон", "выключи устройство",
        "power menu", "shutdown phone", "重启手机", "关机", "телефонны сүндер", "телефонны яңадан йөклә"
    )),
    AiDeviceAction.LOCK_SCREEN to (listOf("заблокируй экран", "заблокируй телефон", "lock screen", "锁定屏幕", "экранны биклә")),
    AiDeviceAction.OPEN_SETTINGS to (listOf(
        "открой настройки", "настройки телефона", "системные настройки", "open settings", "settings", "系统设置",
        "кулланулар көйләүләре"
    )),
    AiDeviceAction.DND_ON to (listOf(
        "не беспокоить", "включи не беспокоить", "режим не беспокоить", "do not disturb", "dnd on", "免打扰",
        "тынычлык режимы"
    )),
    AiDeviceAction.DND_OFF to (listOf("выключи не беспокоить", "отключи не беспокоить", "dnd off", "关闭免打扰")),
    AiDeviceAction.PLAY_PAUSE to (listOf(
        "пауза", "поставь на паузу", "продолжи музыку", "включи музыку", "выключи музыку", "играй", "play", "pause",
        "暂停", "播放", "музыканы туктат"
    )),
    AiDeviceAction.NEXT_TRACK to (listOf("следующий трек", "следующая песня", "next track", "next song")),
    AiDeviceAction.PREV_TRACK to (listOf("предыдущий трек", "предыдущая песня", "prev track", "previous track"))
)

private val DEVICE_MATCHER by lazy { PhraseMatcher(DEVICE_PHRASES.map { (action, phrases) -> action to phrases }) }

fun detectDeviceAction(text: String): AiDeviceAction? {
    val norm = normalizeCommand(text)
    if (norm.isBlank()) return null
    return DEVICE_MATCHER.match(norm) as? AiDeviceAction
}

data class AppTarget(val name: String, val title: String, val packageHint: String?, val aliases: List<String>)

val KNOWN_APPS: List<Pair<AppTarget, List<String>>> = listOf(
    AppTarget("WhatsApp", "WhatsApp", "com.whatsapp", listOf("ватсап", "вацап", "whatsapp", "wa")) to listOf("ватсап", "вацап", "whatsapp", "wa"),
    AppTarget("Telegram", "Telegram", "org.telegram.messenger", listOf("телеграм", "телега", "telegram", "tg", "телеграм ач")) to listOf("телеграм", "телега", "telegram", "tg", "телеграм ач"),
    AppTarget("YouTube", "YouTube", "com.google.android.youtube", listOf("ютуб", "ютубчик", "youtube", "yt", "打开youtube")) to listOf("ютуб", "ютубчик", "youtube", "yt", "打开youtube")
)

fun findAppTarget(text: String): String? {
    val norm = normalizeCommand(text).replace("打开", " 打开 ")
    val words = norm.split(' ').filter { it.isNotBlank() }
    if (words.isEmpty()) return null
    val openWordIndex = words.indexOfFirst { it in setOf("открой", "запусти", "open", "ач", "打开") }
    if (openWordIndex < 0) return null
    val rest = if (openWordIndex == words.lastIndex) words.take(openWordIndex) else words.drop(openWordIndex + 1)
    if (rest.isEmpty()) return null
    val target = rest.joinToString(" ")

    KNOWN_APPS.firstOrNull { (_, aliases) -> aliases.any { alias -> target.lowercase() == alias || target.lowercase().startsWith("$alias ") } }
        ?.let { return it.first.title }

    val cleaned = rest.filterNot { it in setOf("мне", "пожалуйста", "пж", "плиз", "the", "app", "приложение", "программу") }.joinToString(" ").trim()
    if (cleaned.length < 2) return null
    if (findUtility(cleaned) != null) return null
    return cleaned.replaceFirstChar { it.titlecase(Locale.getDefault()) }
}

private val COLLECT_WORDS_COMMAND = Regex(
    "(?i)^\\s*(?:(?:собери|собрать|соберите|выдели|выделить)\\s+слова(?:\\s+из)?(?:\\s+текста)?|(?:collect|extract)\\s+words(?:\\s+from)?(?:\\s+text)?)\\s*[:\\-—]?\\s*"
)

fun parseCollectWords(text: String): AiIntent.Fact? {
    val match = COLLECT_WORDS_COMMAND.find(text) ?: return null
    val body = text.substring(match.range.last + 1).trim()
    if (body.isEmpty()) return AiIntent.Fact("Укажите текст: собери слова из текста: кот и собака. / Example: collect words from text: cat and dog")
    val words = extractWords(body)
    if (words.isEmpty()) return AiIntent.Fact("В тексте не нашлось слов.")
    return AiIntent.Fact("Слов: ${words.size}. ${words.joinToString(", ")}")
}

fun parseOpenApp(text: String): AiIntent.OpenApp? {
    val title = findAppTarget(text) ?: return null
    val known = KNOWN_APPS.firstOrNull { (target, _) -> target.title == title }?.first
    return AiIntent.OpenApp(query = known?.name ?: title, packageHint = known?.packageHint)
}

// --- Новые быстрые промпты: жребий, пароль, проценты, подсчёт, Новый год, эхо ---

private val RANDOM = Random()
private val SECURE_RANDOM = SecureRandom()
private const val PASSWORD_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789!@#$%^&*-_"

private fun formatNumber(value: Double): String =
    if (value == value.toLong().toDouble()) value.toLong().toString()
    else String.format(Locale.US, "%.4f", value).trimEnd('0').trimEnd('.')

fun generatePassword(length: Int = 16): String {
    val size = length.coerceIn(6, 64)
    return (1..size).map { PASSWORD_CHARS[SECURE_RANDOM.nextInt(PASSWORD_CHARS.length)] }.joinToString("")
}

private fun daysUntilNewYear(): Pair<Long, Int> {
    val today = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }
    val target = today.clone() as Calendar
    target.set(Calendar.MONTH, Calendar.JANUARY)
    target.set(Calendar.DAY_OF_MONTH, 1)
    target.add(Calendar.YEAR, 1)
    val days = (target.timeInMillis - today.timeInMillis) / 86_400_000L
    return days to target.get(Calendar.YEAR)
}

fun parseFunPrompt(text: String): AiIntent.Fact? {
    val norm = normalizeCommand(text)
    if (norm.isBlank()) return null

    if (Regex("""(подбрось|кинь|брось|бросить|подкинь|переверни)\s+монет|монетк|орел или решка|flip (a )?coin|coin flip|heads or tails|抛硬币|硬币""").containsMatchIn(norm)) {
        val heads = RANDOM.nextBoolean()
        return AiIntent.Fact(if (heads) "🪙 Монетка: Орёл! / Coin: Heads!" else "🪙 Монетка: Решка! / Coin: Tails!")
    }

    Regex("""(?:кинь|брось|бросить|подбрось|бросьте|roll)\s+(?:(\d+)\s+)?(?:кубик[\p{L}]*|кост[\p{L}]*|dice|die)""").find(norm)?.let { match ->
        val count = (match.groupValues.getOrNull(1)?.toIntOrNull() ?: 1).coerceIn(1, 10)
        val rolls = (1..count).map { RANDOM.nextInt(6) + 1 }
        val text = if (count == 1) "🎲 Кубик: ${rolls.first()}"
        else "🎲 Кубики ($count): ${rolls.joinToString(" + ")} = ${rolls.sum()}"
        return AiIntent.Fact(text)
    }
    if (norm.contains("掷骰子") || norm.contains("骰子")) {
        return AiIntent.Fact("🎲 Кубик: ${RANDOM.nextInt(6) + 1}")
    }

    Regex("""(?:случайн[\p{L}]*|рандом[\p{L}]*)\s+числ[\p{L}]*(?:\s+(?:от|из)\s+(\d+)\s+(?:до|по)\s+(\d+))?|random number(?:\s+(?:from|between)\s+(\d+)\s+(?:to|and)\s+(\d+))?|随机数(?:\s*(\d+)\s*到\s*(\d+))?""").find(norm)?.let { match ->
        val a = (match.groupValues[1].ifBlank { match.groupValues[3] }.ifBlank { match.groupValues[5] }).toIntOrNull() ?: 1
        val b = (match.groupValues[2].ifBlank { match.groupValues[4] }.ifBlank { match.groupValues[6] }).toIntOrNull() ?: 100
        val low = minOf(a, b)
        val high = maxOf(a, b)
        val value = low + RANDOM.nextInt(high - low + 1)
        return AiIntent.Fact("🎲 Случайное число от $low до $high: $value")
    }

    Regex("""^(?:выбери|выберите|выбери случайно|случайный выбор|random pick|choose|pick)(?:\s+(?:из|из вариантов|между))?\s*[:\-—]?\s*(.+)$""", RegexOption.IGNORE_CASE).find(text.trim())?.let { match ->
        val options = match.groupValues[1]
            .split(Regex("""\s*(?:,|;|\|| или | or )\s*"""))
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        if (options.size >= 2) {
            return AiIntent.Fact("🎯 Выбор: ${options[RANDOM.nextInt(options.size)]}")
        }
    }

    Regex("""(?:сгенерируй|сделай|придумай|создай|generate|create)\s+(?:мне\s+)?(?:надежн[\p{L}]*\s+|случайн[\p{L}]*\s+)?(?:пароль|password)(?:\s+(?:на|из|длиной|of)\s+)?(\d+)?""").find(norm)?.let { match ->
        val length = match.groupValues[1].toIntOrNull() ?: 16
        return AiIntent.Fact("🔐 Пароль (${length.coerceIn(6, 64)} символов): ${generatePassword(length)}")
    }
    Regex("""(?:пароль|password)\s+(\d+)""").find(norm)?.let { match ->
        val length = match.groupValues[1].toIntOrNull() ?: 16
        return AiIntent.Fact("🔐 Пароль (${length.coerceIn(6, 64)} символов): ${generatePassword(length)}")
    }

    Regex("""(\d+(?:[.,]\d+)?)\s*(?:%|процент[\p{L}]*|percent|per cent)\s*(?:от|of)\s*(\d+(?:[.,]\d+)?)""").find(norm)?.let { match ->
        val percent = match.groupValues[1].replace(',', '.').toDoubleOrNull()
        val number = match.groupValues[2].replace(',', '.').toDoubleOrNull()
        if (percent != null && number != null) {
            val result = percent * number / 100.0
            return AiIntent.Fact("${formatNumber(percent)}% от ${formatNumber(number)} = ${formatNumber(result)}")
        }
    }

    Regex("""(?:сколько\s+букв|how many letters)(?:\s+в\s+(?:слове|тексте)|\s+in(?:\s+the)?\s+word)?\s*[:\-—]?\s*(.+)$""").find(norm)?.let { match ->
        val body = match.groupValues[1].trim()
        if (body.isNotEmpty()) {
            val letters = body.count { it.isLetter() }
            return AiIntent.Fact("🔤 Букв: $letters")
        }
    }
    Regex("""(?:сколько\s+слов|how many words)(?:\s+в\s+тексте|\s+in(?:\s+the)?\s+text)?\s*[:\-—]?\s*(.+)$""").find(norm)?.let { match ->
        val body = match.groupValues[1].trim()
        if (body.isNotEmpty()) {
            val words = Regex("[\\p{L}\\p{N}]+").findAll(body).count()
            return AiIntent.Fact("📝 Слов: $words")
        }
    }

    if (Regex("""(сколько\s+(дней|день|суток)\s+до\s+нового\s+года|сколько\s+осталось\s+до\s+нового\s+года|days?\s+(until|till|to)\s+new\s+year|countdown\s+to\s+new\s+year|距新年还有几天)""").containsMatchIn(norm)) {
        val (days, year) = daysUntilNewYear()
        return AiIntent.Fact("🎄 До Нового года ($year): $days ${plural(days.toInt(), "день", "дня", "дней")}")
    }
    if (Regex("""(сколько\s+(дней|день|суток)\s+(до|осталось\s+до)\s+конца\s+года|days?\s+(until|till|to)\s+(the\s+)?end\s+of\s+(the\s+)?year)""").containsMatchIn(norm)) {
        val (days, _) = daysUntilNewYear()
        return AiIntent.Fact("📅 До конца года: $days ${plural(days.toInt(), "день", "дня", "дней")}")
    }

    Regex("""^(?:повтори|repeat)(?:\s+за\s+мной)?\s*[:\-—]?\s*(.+)$""", RegexOption.IGNORE_CASE).find(text.trim())?.let { match ->
        val body = match.groupValues[1].trim()
        if (body.isNotEmpty()) return AiIntent.Fact("🔁 $body")
    }

    return null
}

// --- Слэш-команды ---

val SLASH_COMMANDS: List<Pair<String, String>> = listOf(
    "/help" to "Справка по возможностям помощника / Help",
    "/code" to "Пример кода на языке: /code kotlin / Code sample: /code python",
    "/calc" to "Вычисление: /calc 2+2*2 / Calculate",
    "/timer" to "Таймер: /timer 10 мин / Timer",
    "/alarm" to "Будильник: /alarm 07:30 / Alarm",
    "/translate" to "Перевод: /translate на английский привет / Translate",
    "/fact" to "Факт из базы знаний: /fact скорость света / Fact lookup",
    "/note" to "Открыть заметки: /note текст / Notes",
    "/open" to "Открыть приложение: /open ютуб / Open app",
    "/photo" to "Сделать фото: /photo / Take a photo",
    "/video" to "Записать видео: /video / Record video",
    "/flashlight" to "Фонарик: /flashlight, /flashlight off",
    "/volume" to "Громкость: /volume up, /volume down, /volume mute",
    "/mute" to "Выключить звук: /mute",
    "/search" to "Поиск в интернете: /search вопрос / Search the web"
)

private val SLASH_COMMAND_NAMES = SLASH_COMMANDS.map { it.first }

fun parseSlashCommand(text: String): AiIntent? {
    val trimmed = text.trim()
    if (!trimmed.startsWith("/")) return null
    val body = trimmed.removePrefix("/")
    val name = body.takeWhile { !it.isWhitespace() }.split('@').first().lowercase()
    val command = "/$name"
    if (command !in SLASH_COMMAND_NAMES) return null
    val arg = body.drop(name.length + 1).trim().removePrefix("@").trim()

    return when (command) {
        "/help" -> AiIntent.Help
        "/code" -> {
            val language = arg.ifBlank { "kotlin" }
            AiIntent.Fact(generateCodeSample("напиши код на $language"))
        }
        "/calc" -> if (arg.isBlank()) {
            AiIntent.Fact("Использование: /calc 2+2*2")
        } else {
            val value = evaluateExpression(arg)
            if (value != null) AiIntent.Arithmetic(arg, value) else AiIntent.Fact("Не удалось вычислить: $arg. Пример: /calc 2+2*2")
        }
        "/timer" -> parseTimer(arg)?.let { AiIntent.Timer(it) }
            ?: AiIntent.Fact("Укажите длительность: /timer 10 мин, /timer 1 час 30 минут.")
        "/alarm" -> parseAlarm(arg)?.let { AiIntent.Alarm(it) }
            ?: AiIntent.Fact("Укажите время: /alarm 07:30, /alarm через 20 минут.")
        "/translate" -> parseTranslation("переведи $arg")?.let { AiIntent.Translate(it) }
            ?: parseTranslation(arg)?.let { AiIntent.Translate(it) }
            ?: AiIntent.Fact("Укажите текст и язык: /translate на английский привет.")
        "/fact" -> {
            val match = findKnowledge(arg) ?: return AiIntent.Fact(KNOWLEDGE_UNCERTAIN_REPLY)
            AiIntent.Fact(match.fact.detailed ?: match.fact.answer, match.fact)
        }
        "/note" -> AiIntent.OpenUtility("Заметки")
        "/open" -> {
            val known = KNOWN_APPS.firstOrNull { (target, aliases) -> aliases.any { arg.lowercase().contains(it) } }?.first
            when {
                known != null -> AiIntent.OpenApp(known.name, known.packageHint)
                arg.isBlank() -> AiIntent.Fact("Укажите приложение: /open ютуб.")
                else -> parseOpenApp("открой $arg") ?: AiIntent.OpenApp(arg, null)
            }
        }
        "/photo" -> AiIntent.DeviceAction(AiDeviceAction.OPEN_CAMERA_PHOTO)
        "/video" -> AiIntent.DeviceAction(AiDeviceAction.OPEN_CAMERA_VIDEO)
        "/flashlight" -> AiIntent.DeviceAction(
            if (arg.lowercase() in listOf("off", "выкл", "выключи")) AiDeviceAction.FLASHLIGHT_OFF else AiDeviceAction.FLASHLIGHT_ON
        )
        "/volume" -> AiIntent.DeviceAction(
            when (arg.lowercase()) {
                "down", "тише", "кимет" -> AiDeviceAction.VOLUME_DOWN
                "mute", "без звука", "тавышсыз" -> AiDeviceAction.VOLUME_MUTE
                else -> AiDeviceAction.VOLUME_UP
            }
        )
        "/mute" -> AiIntent.DeviceAction(AiDeviceAction.VOLUME_MUTE)
        "/search" -> if (arg.isBlank()) AiIntent.Fact("Укажите запрос: /search погода.") else AiIntent.Search(arg)
        else -> null
    }
}

// --- Small talk ---

private val SMALL_TALK_PHRASES: List<Pair<AiSmallTalk, List<String>>> = listOf(
    AiSmallTalk.HOW_ARE_YOU to listOf(
        "как дела", "как ты", "как у тебя дела", "как ты поживаешь", "как настроение",
        "how are you", "how is it going", "how are things", "你好吗", "ni hao ma",
        "ничек хәлләр", "хәлләр ничек", "син ничек"
    ),
    AiSmallTalk.CREATOR to listOf(
        "кто тебя создал", "кто тебя сделал", "кто твой создатель", "кто тебя написал", "кто тебя придумал",
        "who made you", "who created you", "who built you", "谁创造你", "shui chuangzao ni",
        "син кем ясады", "кем эшләдең", "кто тебя разработал"
    ),
    AiSmallTalk.JOKE to listOf(
        "расскажи шутку", "пошути", "шутка", "анекдот", "рассмеши", "tell me a joke", "joke",
        "讲个笑话", "jiang ge xiaohua", "мәзәк сөйлә", "көлке"
    ),
    AiSmallTalk.COMPLIMENT to listOf(
        "ты классный", "ты умный", "молодец", "ты крутой", "ты лучший", "you are smart", "good job", "nice job",
        "你很聪明", "ni hen congming", "син акыллы"
    ),
    AiSmallTalk.BORED to listOf(
        "мне скучно", "скучно", "развлеки меня", "чем заняться", "i am bored", "bored", "我很无聊",
        "wo hen wuliao", "миңа күңелсез"
    ),
    AiSmallTalk.IDENTITY_CHECK to listOf(
        "ты человек", "ты робот", "ты живой", "ты бот", "are you human", "are you a robot", "are you real",
        "你是机器人吗", "ni shi jiqiren ma", "син кеше", "син робот"
    ),
    AiSmallTalk.THANKS to listOf("спасибо", "благодарю", "thanks", "thank you", "рәхмәт", "谢谢", "xiexie")
)

private val SMALL_TALK_MATCHER by lazy { PhraseMatcher(SMALL_TALK_PHRASES.map { (kind, phrases) -> kind to phrases }) }

fun detectSmallTalk(text: String): AiSmallTalk? {
    val norm = normalizeCommand(text)
    if (norm.isBlank() || norm.length > 60) return null
    if (isCodeRequest(norm)) return null
    return SMALL_TALK_MATCHER.match(norm) as? AiSmallTalk
}

fun smallTalkReply(kind: AiSmallTalk): String = when (kind) {
    AiSmallTalk.HOW_ARE_YOU ->
        "У меня всё отлично — я же офлайн и не устаю! / I'm great, thanks! / Минем хәлләр әйбәт! / 我很好！\nА у вас как дела? Могу помочь с расчётами, будильником или кодом."
    AiSmallTalk.CREATOR ->
        "Меня создала команда ShellClock на Kotlin и Jetpack Compose. Мой движок работает прямо на телефоне, без сервера.\nI was built by the ShellClock team in Kotlin."
    AiSmallTalk.JOKE ->
        "Почему программисты путают Хэллоуин и Рождество? Потому что OCT 31 = DEC 25. 🎃\nWhy do programmers confuse Halloween and Christmas? Because OCT 31 = DEC 25."
    AiSmallTalk.COMPLIMENT ->
        "Спасибо! Мне приятно. Стараюсь отвечать офлайн и быстро. 😊"
    AiSmallTalk.BORED ->
        "Могу пошутить, поставить таймер на 5 минут или рассказать про чёрные дыры. Что выберете?"
    AiSmallTalk.IDENTITY_CHECK ->
        "Я программа, а не человек: локальный помощник ShellClock без интернета и без чувств. Но помочь могу по-настоящему."
    AiSmallTalk.THANKS -> "Пожалуйста! Обращайтесь ещё! / You're welcome! / Рәхмәт!"
}

// --- Справка ---

private const val HELP_RU = """# 🤖 ShellClock AI — что я умею

## Расчёты и знания
- Арифметика: «2 + 3 * 4», «сколько будет 10 / 2»
- Единицы: «5 км в мили», «сколько минут в 3 часах», «100 c в f»
- Перевод: «переведи на английский привет»
- Вопросы из базы знаний: «скорость света», «что такое фотосинтез», «кто такой Юрий Гагарин»
- Код: «напиши код на kotlin» — Kotlin, Python, C, C++, C#, Java, JS, Go, Rust, SQL, HTML, Bash, Assembly

## Часы, будильник, таймер
- «который час», «какая сегодня дата»
- «будильник на 07:30», «разбуди в 8 вечера», «будильник через 20 минут»
- «таймер на 10 минут», «таймер 1:30»

## Устройство
- Фонарик: «включи фонарик», «выключи фонарик»
- Звук: «громче», «тише», «выключи звук», «не беспокоить»
- Камера: «сделай фото», «запиши видео»
- Ещё: скриншот, поворот экрана, Wi-Fi, Bluetooth, авиарежим, меню питания, блокировка
- Музыка: «пауза», «следующий трек», «предыдущий трек»

## Приложения и разделы
- «открой ютуб», «открой телеграм», «открой whatsapp»
- «открой секундомер», «мировое время», «калькулятор»

## Быстрые промпты
- «подбрось монетку», «кинь кубик», «случайное число от 1 до 100»
- «выбери из: пицца, суши, бургер»
- «сгенерируй пароль на 16 символов»
- «20% от 150», «сколько букв в слове привет», «сколько слов в тексте ...»
- «сколько дней до Нового года», «повтори: текст»

## Слэш-команды
- /help — эта справка
- /code kotlin — пример кода
- /calc 2+2*2 — вычисление
- /timer 10 мин, /alarm 07:30
- /translate на английский привет
- /fact скорость света
- /note — заметки
- /open ютуб — запуск приложения
- /photo, /video, /flashlight, /volume up, /mute
- /search вопрос — поиск в интернете

Языки: русский, английский, татарский, китайский и ещё несколько. Всё, что не требует сети, работает офлайн."""

private const val HELP_EN = """# 🤖 ShellClock AI — what I can do

## Math and knowledge
- Arithmetic: "2 + 3 * 4", "what is 10 / 2"
- Units: "5 km to miles", "how many minutes in 3 hours"
- Translation: "translate hello into Tatar"
- Knowledge base: "speed of light", "what is photosynthesis", "who was Yuri Gagarin"
- Code: "write code in kotlin" — Kotlin, Python, C, C++, C#, Java, JS, Go, Rust, SQL, HTML, Bash, Assembly

## Clock, alarm, timer
- "what time is it", "what date is it"
- "alarm at 07:30", "wake me up at 8 pm", "alarm in 20 minutes"
- "timer for 10 minutes", "timer 1:30"

## Device control
- Flashlight: "turn on the flashlight", "turn off the flashlight"
- Sound: "louder", "quieter", "mute", "do not disturb"
- Camera: "take a photo", "record video"
- More: screenshot, rotate screen, Wi-Fi, Bluetooth, airplane mode, power menu, lock screen
- Music: "pause", "next track", "previous track"

## Apps and tabs
- "open youtube", "open telegram", "open whatsapp"
- "open stopwatch", "world clock", "calculator"

## Quick prompts
- "flip a coin", "roll a dice", "random number from 1 to 100"
- "choose from: pizza, sushi, burger"
- "generate password 16"
- "20% of 150", "how many letters in word hello", "how many words in text ..."
- "days until new year", "repeat: text"

## Slash commands
- /help - this help
- /code kotlin - code sample
- /calc 2+2*2 - math
- /timer 10 min, /alarm 07:30
- /translate hello into tatar
- /fact speed of light
- /note - notes
- /open youtube - launch app
- /photo, /video, /flashlight, /volume up, /mute
- /search query - search web

Languages: Russian, English, Tatar, Chinese and more. Everything that doesn't need internet works offline."""

private const val HELP_ZH = """# 🤖 ShellClock AI 功能指南

- /help - 显示帮助
- /timer - 设置定时器 10 min
- 算术与单位转换：“2 + 3 * 4”、“5 km 到 miles”
- 翻译：“переведи на английский привет”
- 代码生成：“write code in python”、“напиши код на kotlin”
- 闹钟与定时器：“alarm at 07:30”、“timer 10 min”
- 设备控制：“turn on the flashlight”、“louder”、“mute”、“手电筒”
- 快捷命令：/help、/code、/calc、/timer、/alarm、/open、/photo、/video"""

private const val HELP_TT = """# 🤖 ShellClock AI — мөмкинлекләр

- /help - Ярдәм күрсәтү
- /timer - Таймер кую 10 мин
- Хисаплау һәм берәмлекләр: «2 + 3 * 4», «5 км в мили»
- Тәрҗемә: «переведи на татарский привет»
- Код: «напиши код на kotlin»
- Сәгать, будильник, таймер: «будильник на 07:30», «таймер 10 мин»
- Фонарик: «фонарик»
- Сләш-командалар: /help, /code, /calc, /timer, /alarm, /open, /photo, /video"""

fun buildHelpText(language: String): String = when (language.take(2).lowercase()) {
    "en" -> HELP_EN
    "zh" -> HELP_ZH
    "tt" -> HELP_TT
    else -> HELP_RU
}

fun buildUnknownReply(language: String, query: String): String = when (language.take(2).lowercase()) {
    "en" -> "$KNOWLEDGE_UNCERTAIN_REPLY\n\nTry /help to see what I can do."
    "zh" -> "$KNOWLEDGE_UNCERTAIN_REPLY\n\n输入 /help 查看我能做什么。"
    "tt" -> "$KNOWLEDGE_UNCERTAIN_REPLY\n\n/help — мөмкинлекләр исемлеге."
    else -> "$KNOWLEDGE_UNCERTAIN_REPLY\n\nНапишите /help, чтобы увидеть, что я умею. Запрос: «${query.take(60)}»."
}

fun detectCodeLanguage(text: String): String? {
    val norm = text.lowercase()
    val isOrdinarySpeech = norm.contains("купи хлеб") || norm.contains("пойдём на балет") || norm.contains("послушать в дороге") || norm.contains("какая сегодня дата")
    if (isOrdinarySpeech) return null

    val isCodeReq = norm.contains("код") || norm.contains("программ") || norm.contains("напиши") || norm.contains("пример") || norm.contains("code") || norm.contains("write") || norm.contains("script")
    if (!isCodeReq) return null

    return when {
        norm.contains("c++") || norm.contains("плюс") -> "c++"
        norm.contains("c#") || norm.contains("csharp") -> "c#"
        norm.contains("язык c") || norm.contains("языке c") || norm.contains("на c") || norm.contains("на си") -> "c"
        norm.contains("язык b") || norm.contains("языке b") || norm.contains("на b") -> "b"
        norm.contains("ассемблер") || norm.contains("assembly") || norm.contains("nasm") -> "assembly"
        norm.contains("python") || norm.contains("пайтон") || norm.contains("питон") -> "python"
        norm.contains("kotlin") || norm.contains("котлин") -> "kotlin"
        norm.contains("java") || norm.contains("джава") -> "java"
        norm.contains("rust") || norm.contains("раст") -> "rust"
        norm.contains("go") || norm.contains("голанг") -> "go"
        norm.contains("bash") || norm.contains("shell") -> "bash"
        norm.contains("javascript") || norm.contains("js") -> "javascript"
        norm.contains("sql") -> "sql"
        norm.contains("html") || norm.contains("css") -> "html"
        else -> null
    }
}

fun isCodeRequest(text: String): Boolean = detectCodeLanguage(text) != null

fun generateCodeSample(prompt: String): String {
    val lang = detectCodeLanguage(prompt) ?: "kotlin"

    return when (lang) {
        "assembly" -> """
```assembly
; Assembly (x86 NASM)
section .data
    msg db 'Hello, ShellClock Assembly!', 0xa
    len equ $-msg
section .text
    global _start
_start:
    mov eax, 4
    mov ebx, 1
    mov ecx, msg
    mov edx, len
    int 0x80
    mov eax, 1
    xor ebx, ebx
    int 0x80
```
        """.trimIndent()
        "c++" -> """
```cpp
// C++
#include <iostream>
#include <vector>
#include <algorithm>

int main() {
    std::vector<int> nums = {9, 2, 5, 1, 7};
    std::sort(nums.begin(), nums.end());
    std::cout << "C++ std::vector: ";
    for (int n : nums) std::cout << n << " ";
    std::cout << std::endl;
    return 0;
}
```
        """.trimIndent()
        "c" -> """
```c
/* C Language */
#include <stdio.h>

int main() {
    printf("Hello from ShellClock C!\n");
    return 0;
}
```
        """.trimIndent()
        "b" -> """
```b
/* B Language (1969) */
main() {
    auto a, b, c;
    a = 10;
    b = 20;
    c = sum(a, b);
    printn(c, 10);
    putchar('*n');
}

sum(x, y) {
    return (x + y);
}
```
        """.trimIndent()
        "python" -> """
```python
# Python
def quicksort(arr):
    if len(arr) <= 1:
        return arr
    pivot = arr[len(arr) // 2]
    left = [x for x in arr if x < pivot]
    middle = [x for x in arr if x == pivot]
    right = [x for x in arr if x > pivot]
    return quicksort(left) + middle + quicksort(right)

print("QuickSort:", quicksort([3, 6, 8, 10, 1, 2]))
```
        """.trimIndent()
        "kotlin" -> """
```kotlin
// Kotlin
fun main() {
    println("Hello from ShellClock Kotlin!")
}
```
        """.trimIndent()
        "java" -> """
```java
// Java
public class Main {
    public static void main(String[] args) {
        System.out.println("Hello from Java!");
    }
}
```
        """.trimIndent()
        "rust" -> """
```rust
// Rust
fn main() {
    let mut vec = vec![3, 1, 4, 1, 5];
    vec.sort();
    println!("Sorted: {:?}", vec);
}
```
        """.trimIndent()
        "go" -> """
```go
// Go
package main
import "fmt"
func main() {
    fmt.Println("Hello from Go!")
}
```
        """.trimIndent()
        else -> """
```kotlin
// ShellClock AI
fun main() {
    println("Hello from ShellClock!")
}
```
        """.trimIndent()
    }
}

private val CITY_ALIASES = mapOf(
    "питер" to "Санкт-Петербург",
    "петербург" to "Санкт-Петербург",
    "спб" to "Санкт-Петербург",
    "мск" to "Москва",
    "дели" to "Нью-Дели",
    "paris" to "Париж", "rome" to "Рим", "munich" to "Мюнхен", "vienna" to "Вена",
    "warsaw" to "Варшава", "prague" to "Прага", "athens" to "Афины", "lisbon" to "Лиссабон",
    "copenhagen" to "Копенгаген", "brussels" to "Брюссель", "hamburg" to "Гамбург",
    "cologne" to "Кёльн", "nuremberg" to "Нюрнберг", "geneva" to "Женева",
    "moscow" to "Москва", "st petersburg" to "Санкт-Петербург", "new york" to "Нью-Йорк",
    "los angeles" to "Лос-Анджелес", "san francisco" to "Сан-Франциско", "mexico city" to "Мехико",
    "buenos aires" to "Буэнос-Айрес", "rio de janeiro" to "Рио-де-Жанейро", "sao paulo" to "Сан-Паулу",
    "tokyo" to "Токио", "osaka" to "Осака", "kyoto" to "Киото", "seoul" to "Сеул",
    "beijing" to "Пекин", "shanghai" to "Шанхай", "hong kong" to "Гонконг",
    "delhi" to "Нью-Дели", "new delhi" to "Нью-Дели", "mumbai" to "Мумбаи",
    "cairo" to "Каир", "cape town" to "Кейптаун", "sydney" to "Сидней", "melbourne" to "Мельбурн",
    "auckland" to "Окленд", "dubai" to "Дубай", "istanbul" to "Стамбул", "ankara" to "Анкара",
    "tel aviv" to "Тель-Авив", "jerusalem" to "Иерусалим", "kiev" to "Киев", "kyiv" to "Киев",
    "minsk" to "Минск", "almaty" to "Алматы", "astana" to "Астана", "tashkent" to "Ташкент",
    "baku" to "Баку", "tbilisi" to "Тбилиси", "yerevan" to "Ереван"
)

private val CITY_QUERY_MARKERS = listOf(
    "врем", "час", "пояс", "таймзон", "time", "uhr", "zeit", "heure", "hora", "ora ", "ore ",
    "tempo", "時間", "saat", "zaman", "시간", "czas", "godzin", "stref", "сәгать", "вакыт",
    "уакыт", "уақыт", "город", "city", "stadt", "ville", "ciudad", "citt", "cidade", "市",
    "şehir", "도시", "miasto", "кала", "шәһәр", "информация", "где наход", "расскажи о",
    "расскажи про", "сколько времени", "который час"
)

private fun transliterateRu(text: String): String {
    val map = mapOf(
        'а' to "a", 'б' to "b", 'в' to "v", 'г' to "g", 'д' to "d", 'е' to "e", 'ё' to "e",
        'ж' to "zh", 'з' to "z", 'и' to "i", 'й' to "i", 'к' to "k", 'л' to "l", 'м' to "m",
        'н' to "n", 'о' to "o", 'п' to "p", 'р' to "r", 'с' to "s", 'т' to "t", 'у' to "u",
        'ф' to "f", 'х' to "h", 'ц' to "ts", 'ч' to "ch", 'ш' to "sh", 'щ' to "shch",
        'ъ' to "", 'ы' to "y", 'ь' to "", 'э' to "e", 'ю' to "yu", 'я' to "ya"
    )
    return buildString {
        text.lowercase().forEach { c -> append(map[c] ?: c) }
    }
}

private val citySearchIndex: List<Pair<CityTime, Set<String>>> by lazy {
    citiesList.map { city -> city to tokenize(city.name).toSet() }
}

private val cityLatinIndex: List<Pair<CityTime, Set<String>>> by lazy {
    citiesList.map { city -> city to tokenize(city.name).map { transliterateRu(it) }.toSet() }
}

private fun containsPhrase(norm: String, phrase: String): Boolean {
    var start = 0
    while (true) {
        val idx = norm.indexOf(phrase, start)
        if (idx < 0) return false
        val end = idx + phrase.length
        val beforeOk = idx == 0 || !norm[idx - 1].isLetterOrDigit()
        val afterOk = end == norm.length || !norm[end].isLetterOrDigit()
        if (beforeOk && afterOk) return true
        start = idx + 1
    }
}

fun findCityByText(text: String): CityTime? {
    val norm = normalizeCommand(text)
    val tokens = tokenize(text).toSet()
    if (tokens.isEmpty()) return null
    for ((alias, cityName) in CITY_ALIASES) {
        if (containsPhrase(norm, alias) || tokens.contains(alias)) {
            citiesList.firstOrNull { it.name == cityName }?.let { return it }
        }
    }
    var best: CityTime? = null
    var bestTokenCount = Int.MAX_VALUE
    for ((city, nameTokens) in citySearchIndex) {
        if (nameTokens.isEmpty() || !nameTokens.all { it in tokens }) continue
        if (nameTokens.size < bestTokenCount) {
            best = city
            bestTokenCount = nameTokens.size
        }
    }
    if (best != null) return best
    val latinTokens = tokens.map { it }.toSet()
    for ((city, nameTokens) in cityLatinIndex) {
        if (nameTokens.isEmpty() || !nameTokens.all { it in latinTokens }) continue
        if (nameTokens.size < bestTokenCount) {
            best = city
            bestTokenCount = nameTokens.size
        }
    }
    return best
}

fun findCityIntent(text: String): AiIntent.City? {
    val norm = normalizeCommand(text)
    if (norm.contains("столиц") || norm.contains("capital")) return null
    if (CITY_QUERY_MARKERS.none { norm.contains(it) }) return null
    val city = findCityByText(text) ?: return null
    return AiIntent.City(city)
}

fun resolveLocalIntent(text: String, facts: List<Pair<String, String>> = DEFAULT_AI_FACTS, detailed: Boolean = false): AiIntent? {
    val trimmed = text.trim()
    if (trimmed.startsWith("/")) parseSlashCommand(trimmed)?.let { return it }
    parseCollectWords(trimmed)?.let { return it }
    parseFunPrompt(trimmed)?.let { return it }

    val norm = text.lowercase()

    detectDeviceAction(text)?.let { return AiIntent.DeviceAction(it) }
    parseOpenApp(text)?.let { return it }

    if (norm == "/help" || norm == "помощь" || norm == "что ты умеешь" || norm == "你能做什么") return AiIntent.Help
    if (norm == "как дела" || norm == "how are you" || norm == "你好吗" || norm.contains("ничек хәлләр")) return AiIntent.SmallTalk(AiSmallTalk.HOW_ARE_YOU)
    if (norm.contains("кто тебя создал")) return AiIntent.SmallTalk(AiSmallTalk.CREATOR)
    if (norm.contains("расскажи шутку")) return AiIntent.SmallTalk(AiSmallTalk.JOKE)

    if (facts !== DEFAULT_AI_FACTS) {
        findFact(text, facts)?.let { return AiIntent.Fact(it) }
    }

    evaluateExpression(text)?.let { return AiIntent.Arithmetic(text.trim(), it) }
    convertUnits(text)?.let { return AiIntent.Convert(it) }
    parseTranslation(text)?.let { return AiIntent.Translate(it) }

    findCityIntent(text)?.let { return it }

    getAlphabetInfo(text)?.let { return AiIntent.Fact(it) }

    val isCodeReq = isCodeRequest(text)
    if (isCodeReq) {
        return AiIntent.Fact(generateCodeSample(text))
    }

    val tokens = tokenize(text)

    if (tokens.contains("будильник") || tokens.contains("alarm")) parseAlarm(text)?.let { return AiIntent.Alarm(it) }
    if (tokens.contains("таймер") || tokens.contains("timer")) parseTimer(text)?.let { return AiIntent.Timer(it) }

    findUtility(text)?.let { return AiIntent.OpenUtility(it) }

    findFact(text, facts)?.let { answer ->
        return AiIntent.Fact(answer)
    }

    findKnowledge(text)?.let { match ->
        // Низкая уверенность — не повод отвечать случайным фактом (см. KNOWLEDGE_CONFIDENCE_THRESHOLD)
        if (match.confidence < KNOWLEDGE_CONFIDENCE_THRESHOLD) return null
        if (tokens.any { it in setOf("сколько", "когда", "почему", "зачем", "где", "куда", "откуда") } && informativeTokens(tokens).size > 6) return null
        // Режим «Подробно» из настроек ИИ или явная просьба «расскажи подробнее»
        val useDetailed = detailed || asksForDetails(text)
        return AiIntent.Fact(if (useDetailed) match.fact.detailed ?: match.fact.answer else match.fact.answer, match.fact)
    }

    findTab(text)?.let { return AiIntent.OpenScreen(it) }
    return null
}
