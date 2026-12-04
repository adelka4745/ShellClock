package com.sova.shellclock

import java.util.Locale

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

fun parseOpenApp(text: String): AiIntent.OpenApp? {
    val title = findAppTarget(text) ?: return null
    val known = KNOWN_APPS.firstOrNull { (target, _) -> target.title == title }?.first
    return AiIntent.OpenApp(query = known?.name ?: title, packageHint = known?.packageHint)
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
            AiIntent.Fact(match.fact.detailed ?: match.fact.answer)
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

fun resolveLocalIntent(text: String, facts: List<Pair<String, String>> = DEFAULT_AI_FACTS): AiIntent? {
    val trimmed = text.trim()
    if (trimmed.startsWith("/")) parseSlashCommand(trimmed)?.let { return it }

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
        if (tokens.any { it in setOf("сколько", "когда", "почему", "зачем", "где", "куда", "откуда") } && informativeTokens(tokens).size > 6) return null
        return AiIntent.Fact(match.fact.answer)
    }

    findTab(text)?.let { return AiIntent.OpenScreen(it) }
    return null
}
