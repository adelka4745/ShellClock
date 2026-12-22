package com.sova.shellclock

import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

// Разбор запросов ShellClock AI: базовые алгоритмы, токены, математика, длительность, будильник, перевод, алфавиты и валюты.

// --- Намерения ИИ ---

sealed interface AiIntent {
    data class Arithmetic(val expression: String, val value: Double) : AiIntent
    data class Fact(val answer: String, val fact: AiFact? = null) : AiIntent
    data class Alarm(val request: AlarmRequest) : AiIntent
    data class Timer(val spec: DurationSpec) : AiIntent
    data class Convert(val answer: String) : AiIntent
    data class Translate(val request: TranslationRequest) : AiIntent
    data class OpenScreen(val screen: Screen) : AiIntent
    data class OpenUtility(val name: String) : AiIntent
    data class Search(val query: String) : AiIntent
    data class DeviceAction(val action: AiDeviceAction) : AiIntent
    data class OpenApp(val query: String, val packageHint: String?) : AiIntent
    data class City(val city: CityTime) : AiIntent
    data class SmallTalk(val type: AiSmallTalk) : AiIntent
    object Help : AiIntent
}

// --- Общая нормализация ---

fun normalizeCommand(text: String): String = text.lowercase()
    .replace('ё', 'е')
    .replace(Regex("[?!;\"«»/]"), " ")
    .replace(Regex("(?<!\\d)[.,](?!\\d)"), " ")
    .replace(Regex("\\s+"), " ")
    .trim()

fun searchUrl(query: String): String = "https://www.google.com/search?q=" + URLEncoder.encode(query, "UTF-8")

fun plural(value: Int, one: String, few: String, many: String): String = when {
    value % 10 == 1 && value % 100 != 11 -> one
    value % 10 in 2..4 && value % 100 !in 12..14 -> few
    else -> many
}

fun cleanupQuestion(text: String): String = text
    .replace(Regex("(?i)(^|\\s)(найди|поищи|поиск|что такое|расскажи про|расскажи о|кто такой|кто такая|объясни|татарча|search|find|tell me about)(\\s|$)"), " ")
    .replace(Regex("\\s+"), " ")
    .trim()

// --- Токенизация ---

private val ENDINGS = listOf(
    "ами", "ями", "ого", "его", "ому", "ему", "ыми", "ими", "ах", "ях", "ам", "ям", "ой", "ей",
    "ый", "ий", "ая", "яя", "ое", "ее", "ые", "ие", "ов", "ев", "а", "я", "ы", "и", "у", "ю", "е", "о", "й", "ь"
)

private fun stem(word: String): String {
    if (word.all { it in 'a'..'z' }) {
        return when {
            word.length > 4 && word.endsWith("ies") -> word.dropLast(3) + "y"
            word.length > 4 && (word.endsWith("ses") || word.endsWith("xes") || word.endsWith("zes") || word.endsWith("ches") || word.endsWith("shes")) -> word.dropLast(2)
            word.length > 3 && word.endsWith("s") && !word.endsWith("ss") && !word.endsWith("us") && !word.endsWith("is") -> word.dropLast(1)
            else -> word
        }
    }
    val longest = ENDINGS
        .filter { word.length > it.length + 2 && word.endsWith(it) }
        .maxOfOrNull { it.length } ?: 0
    return word.dropLast(longest)
}

fun tokenize(text: String): List<String> = normalizeCommand(text)
    .split(Regex("[^\\p{L}\\p{N}+#:]+"))
    .filter { it.isNotBlank() }
    .map { stem(it) }

private val STOP_WORDS = setOf(
    "а", "и", "в", "во", "на", "о", "об", "обо", "про", "мне", "ты", "вы", "я", "у", "с", "со", "к", "по",
    "это", "что", "как", "какой", "какая", "какое", "такое", "такой", "есть", "ли", "же", "бы", "не", "ну",
    "расскажи", "скажи", "объясни", "знаешь", "пожалуйста", "могу", "можно", "будет", "было",
    "привет", "приветик", "здравствуй", "здравствуйте", "хай", "hello", "hi", "сәлам"
)

private val ADDRESS_WORDS = setOf("ки", "ка", "брат", "друг", "шеф", "пж", "плиз")

fun informativeTokens(tokens: List<String>): Set<String> =
    tokens.filter { it !in STOP_WORDS && it !in ADDRESS_WORDS && it.length > 1 }.toSet()

fun informativeWordCount(text: String): Int = informativeTokens(tokenize(text)).size

private val COLLECT_STOP_WORDS = setOf(
    "а", "и", "в", "во", "на", "о", "об", "с", "со", "к", "по", "у", "из", "за", "для", "от", "до",
    "но", "или", "не", "ни", "же", "бы", "ли", "что", "как", "это", "то", "так",
    "a", "an", "the", "of", "to", "in", "on", "and", "or", "is", "are", "it", "for", "with"
)

// Уникальные слова в порядке первого появления: нижний регистр, без знаков препинания и стоп-слов
fun extractWords(text: String): List<String> = text.lowercase()
    .split(Regex("[^\\p{L}]+"))
    .filter { it.isNotEmpty() && it !in COLLECT_STOP_WORDS }
    .distinct()

// --- Данные для запросов ---

data class DurationSpec(val hours: Int, val minutes: Int, val seconds: Int) {
    val totalSeconds: Int get() = hours * 3600 + minutes * 60 + seconds
    val isPositive: Boolean get() = totalSeconds > 0
}

data class AlarmRequest(val hour: Int, val minute: Int, val second: Int, val relativeSeconds: Int?)

data class TranslationRequest(val text: String, val from: String, val to: String)

// --- Длительность ---

fun parseDuration(text: String): DurationSpec? {
    val normalized = normalizeCommand(text)
    var hours = 0
    var minutes = 0
    var seconds = 0
    var found = false

    Regex("""(\d+)\s*(час\w*|ч\b|сәгать\w*|hour\w*|h\b)""").find(normalized)?.let { hours = it.groupValues[1].toInt(); found = true }
    Regex("""(\d+)\s*(мин\w*|м\b|минут\w*|min\w*|m\b)""").find(normalized)?.let { minutes = it.groupValues[1].toInt(); found = true }
    Regex("""(\d+)\s*(сек\w*|с\b|секунд\w*|sec\w*|s\b)""").find(normalized)?.let { seconds = it.groupValues[1].toInt(); found = true }
    if (!found) {
        Regex("""(?:^|\s)(\d{1,2}):(\d{2})(?:\s|$)""").find(normalized)?.let {
            hours = it.groupValues[1].toInt()
            minutes = it.groupValues[2].toInt()
            found = true
        }
    }

    if (!found) return null
    return DurationSpec(hours, minutes.coerceAtMost(59), seconds.coerceAtMost(59))
}

fun formatDuration(spec: DurationSpec): String = listOfNotNull(
    spec.hours.takeIf { it > 0 }?.let { "$it ${plural(it, "час", "часа", "часов")}" },
    spec.minutes.takeIf { it > 0 }?.let { "$it ${plural(it, "минута", "минуты", "минут")}" },
    spec.seconds.takeIf { it > 0 }?.let { "$it ${plural(it, "секунда", "секунды", "секунд")}" }
).joinToString(" ")

// --- Будильник и Таймер ---

fun parseAlarm(text: String): AlarmRequest? {
    val normalized = normalizeCommand(text)

    val relative = Regex("""(?:через|in)\s+(.+)$""").find(normalized)?.let { parseDuration(it.groupValues[1]) }
    if (relative != null && relative.isPositive) {
        val calendar = Calendar.getInstance().apply { add(Calendar.SECOND, relative.totalSeconds) }
        return AlarmRequest(
            hour = calendar.get(Calendar.HOUR_OF_DAY),
            minute = calendar.get(Calendar.MINUTE),
            second = calendar.get(Calendar.SECOND),
            relativeSeconds = relative.totalSeconds
        )
    }

    val timeMatch = Regex("""(\d{1,2})[:.-](\d{2})""").find(normalized)
    val hourOnlyMatch = Regex("""(?:^|\s)(?:в|на|at)\s+(\d{1,2})(?=\s|\b|$)""").find(normalized)

    var hour: Int
    var minute = 0
    var second = 0
    if (timeMatch != null) {
        hour = timeMatch.groupValues[1].toInt()
        minute = timeMatch.groupValues[2].toInt()
        Regex("""\d{1,2}:\d{2}:(\d{2})""").find(normalized)?.let { second = it.groupValues[1].toInt() }
    } else if (hourOnlyMatch != null) {
        hour = hourOnlyMatch.groupValues[1].toInt()
    } else {
        return null
    }

    val isEvening = normalized.contains("вечер") || normalized.contains("pm") || (normalized.contains("ночи") && hour < 12)
    val isDay = normalized.contains("дня") || normalized.contains("день")
    val isMorning = normalized.contains("утра") || normalized.contains("am") || normalized.contains("утро")
    if ((isEvening || isDay) && hour < 12) {
        hour += 12
    } else if (isMorning && hour == 12) {
        hour = 0
    }

    if (hour > 23 || minute > 59 || second > 59) return null
    return AlarmRequest(hour, minute, second, relativeSeconds = null)
}

fun describeAlarm(request: AlarmRequest): String = if (request.relativeSeconds != null) {
    val spec = DurationSpec(request.relativeSeconds / 3600, request.relativeSeconds % 3600 / 60, request.relativeSeconds % 60)
    "⏰ Будильник установлен через ${formatDuration(spec)} — на %02d:%02d:%02d.".format(request.hour, request.minute, request.second)
} else {
    "⏰ Будильник установлен на %02d:%02d:%02d.".format(request.hour, request.minute, request.second)
}

fun describeTimer(spec: DurationSpec): String = "⏱ Таймер на ${formatDuration(spec)}"

fun parseTimer(text: String): DurationSpec? = parseDuration(text)?.takeIf { it.isPositive }

// --- Арифметика ---

private val MATH_WORDS = mapOf(
    "ноль" to "0", "один" to "1", "одна" to "1", "два" to "2", "две" to "2", "три" to "3", "четыре" to "4",
    "пять" to "5", "шесть" to "6", "семь" to "7", "восемь" to "8", "девять" to "9", "десять" to "10",
    "zero" to "0", "one" to "1", "two" to "2", "three" to "3", "four" to "4", "five" to "5",
    "six" to "6", "seven" to "7", "eight" to "8", "nine" to "9", "ten" to "10",
    "плюс" to "+", "минус" to "-", "умножить" to "*", "разделить" to "/", "делить" to "/",
    "plus" to "+", "minus" to "-", "times" to "*", "divide" to "/"
)

fun evaluateExpression(text: String): Double? {
    var expression = text.lowercase()
        .replace("сколько будет", " ")
        .replace("посчитай", " ")
        .replace("равно", " ")
        .replace("calculate", " ")
        .replace("what is", " ")
    MATH_WORDS.forEach { (word, symbol) ->
        expression = expression.replace(Regex("(?<!\\p{L})\\Q$word\\E(?!\\p{L})"), symbol)
    }
    expression = expression.replace(Regex("(^|\\s)на(\\s|$)"), " ")
    expression = expression.replace(Regex("(^|\\s)by(\\s|$)"), " ")
    expression = expression.replace(Regex("\\s+"), "")

    if (expression.length !in 3..40) return null
    if (!expression.contains("+") && !expression.contains("-") && !expression.contains("*") && !expression.contains("/")) return null
    if (!expression.all { it.isDigit() || it in "+-*/()." }) return null
    if (Regex("""\d+\.\d+\.\d+""").containsMatchIn(expression)) return null

    var position = 0

    fun parseNumber(): Double? {
        val start = position
        while (position < expression.length && (expression[position].isDigit() || expression[position] == '.')) position++
        if (start == position) return null
        return expression.substring(start, position).toDoubleOrNull()
    }

    lateinit var parseSum: () -> Double?
    lateinit var parseProduct: () -> Double?
    lateinit var parseFactor: () -> Double?

    parseFactor = {
        if (position < expression.length && (expression[position] == '-' || expression[position] == '+')) {
            val negative = expression[position] == '-'
            position++
            val value = parseFactor()
            if (value != null) if (negative) -value else value else null
        } else if (position < expression.length && expression[position] == '(') {
            position++
            val value = parseSum()
            if (value != null && position < expression.length && expression[position] == ')') {
                position++
                value
            } else null
        } else {
            parseNumber()
        }
    }

    parseProduct = {
        var value = parseFactor()
        if (value != null) {
            while (position < expression.length && (expression[position] == '*' || expression[position] == '/')) {
                val op = expression[position++]
                val right = parseFactor()
                if (right == null) { value = null; break }
                val currentVal = value ?: 0.0
                value = if (op == '*') currentVal * right else if (right == 0.0) null else currentVal / right
                if (value == null) break
            }
        }
        value
    }

    parseSum = {
        var value = parseProduct()
        if (value != null) {
            while (position < expression.length && (expression[position] == '+' || expression[position] == '-')) {
                val op = expression[position++]
                val right = parseProduct()
                if (right == null) { value = null; break }
                val currentVal = value ?: 0.0
                value = if (op == '+') currentVal + right else currentVal - right
            }
        }
        value
    }

    val result = parseSum()
    return if (result != null && position == expression.length && !result.isNaN() && !result.isInfinite()) result else null
}

fun formatResult(value: Double): String =
    if (value == value.toLong().toDouble()) value.toLong().toString() else value.toString()

// --- Единицы измерения ---

private val UNITS: Map<String, Pair<String, Double>> = buildMap {
    fun add(dimension: String, base: Double, vararg aliases: String) =
        aliases.forEach { put(it, dimension to base) }

    add("length", 0.001, "мм", "миллиметр", "миллиметра", "миллиметров", "миллиметрах", "mm")
    add("length", 0.01, "см", "сантиметр", "сантиметра", "сантиметров", "сантиметрах", "cm")
    add("length", 1.0, "метр", "метра", "метров", "метрах", "м", "m", "meter", "meters")
    add("length", 1000.0, "километр", "километра", "километров", "километрах", "км", "km", "kilometer")
    add("length", 1609.344, "миля", "мили", "миль", "милях", "mile", "miles")
    add("length", 0.3048, "фут", "фута", "футов", "футах", "ft", "feet", "foot")
    add("length", 0.0254, "дюйм", "дюйма", "дюймов", "дюймах", "inch", "inches")
    add("mass", 1.0, "грамм", "грамма", "граммов", "граммах", "гр", "g", "gram", "grams")
    add("mass", 1000.0, "килограмм", "килограмма", "килограммов", "килограммах", "кг", "kg", "kilogram")
    add("mass", 1_000_000.0, "тонна", "тонны", "тонн", "тоннах", "ton", "tons")
    add("mass", 453.592, "фунт", "фунта", "фунтов", "фунтах", "lb", "lbs", "pound", "pounds")
    add("time", 1.0, "секунда", "секунды", "секунд", "секундах", "сек", "s", "sec", "second", "seconds")
    add("time", 60.0, "минута", "минуты", "минут", "минутах", "мин", "m", "min", "minute", "minutes")
    add("time", 3600.0, "час", "часа", "часов", "часах", "ч", "h", "hr", "hour", "hours")
    add("time", 86_400.0, "сутки", "суток", "сутках", "день", "дня", "дней", "днях", "day", "days")
    add("volume", 1.0, "литр", "литра", "литров", "литрах", "л", "l", "liter", "liters")
    add("temperature", 1.0, "градус", "градуса", "градусов", "градусах", "цельсий", "цельсия", "c", "celsius")
    add("temperature", 1.0, "фаренгейт", "фаренгейта", "f", "fahrenheit")
}

private val FAHRENHEIT_ALIASES = setOf("фаренгейт", "фаренгейта", "f", "fahrenheit")

private fun toBase(dimension: String, base: Double, alias: String, value: Double): Double = when {
    dimension == "temperature" && alias in FAHRENHEIT_ALIASES -> (value - 32) * 5 / 9
    else -> value * base
}

private fun fromBase(dimension: String, base: Double, alias: String, value: Double): Double = when {
    dimension == "temperature" && alias in FAHRENHEIT_ALIASES -> value * 9 / 5 + 32
    else -> value / base
}

fun convertUnits(text: String): String? {
    val lowered = text.lowercase()
    val direct = Regex("""(-?\d+(?:[.,]\d+)?)\s*([\p{L}°]+)\s*(?:в|to|->|→)\s*([\p{L}°]+)""").find(lowered)
    val reverse = Regex("""сколько\s+([\p{L}°]+)\s+в\s+(-?\d+(?:[.,]\d+)?)\s*([\p{L}°]+)""").find(lowered)

    val valueText: String
    val fromAlias: String
    val toAlias: String
    if (reverse != null) {
        toAlias = reverse.groupValues[1]
        valueText = reverse.groupValues[2]
        fromAlias = reverse.groupValues[3]
    } else if (direct != null) {
        valueText = direct.groupValues[1]
        fromAlias = direct.groupValues[2]
        toAlias = direct.groupValues[3]
    } else {
        return null
    }

    val value = valueText.replace(',', '.').toDoubleOrNull() ?: return null
    val from = UNITS[fromAlias] ?: return null
    val targetAlias = if (toAlias.endsWith("ах")) toAlias.removeSuffix("ах") else toAlias
    val to = UNITS[targetAlias] ?: UNITS[toAlias] ?: return null
    if (from.first != to.first) return null

    val converted = fromBase(from.first, to.second, targetAlias, toBase(from.first, from.second, fromAlias, value))
    val rounded = Math.round(converted * 1000.0) / 1000.0

    val cleanFromAlias = if (fromAlias == "часах") "часа" else if (fromAlias == "минутах") "минут" else if (fromAlias == "секундах") "секунд" else fromAlias
    val cleanToAlias = if (targetAlias == "мили" || toAlias == "мили") "миль" else targetAlias

    return "${formatResult(value)} $cleanFromAlias = ${formatResult(rounded)} $cleanToAlias"
}

// --- Многоязычный Перевод ---

private val LANG_ALIASES = mapOf(
    "английский" to "en", "английского" to "en", "английском" to "en", "английски" to "en", "англ" to "en", "english" to "en",
    "русский" to "ru", "русского" to "ru", "русском" to "ru", "рус" to "ru", "русски" to "ru", "russian" to "ru",
    "татарский" to "tt", "татарского" to "tt", "татарском" to "tt", "татарски" to "tt", "татарча" to "tt", "tatar" to "tt",
    "немецкий" to "de", "немецкого" to "de", "немецком" to "de", "немецки" to "de", "german" to "de", "deutsch" to "de",
    "французский" to "fr", "французского" to "fr", "французском" to "fr", "французски" to "fr", "french" to "fr", "francais" to "fr",
    "испанский" to "es", "испанского" to "es", "испанском" to "es", "испански" to "es", "spanish" to "es", "espanol" to "es",
    "итальянский" to "it", "итальянского" to "it", "итальянском" to "it", "итальянски" to "it", "italian" to "it",
    "китайский" to "zh", "китайского" to "zh", "китайском" to "zh", "китайски" to "zh", "chinese" to "zh",
    "японский" to "ja", "японского" to "ja", "японском" to "ja", "японски" to "ja", "japanese" to "ja",
    "турецкий" to "tr", "турецкого" to "tr", "турецком" to "tr", "турецки" to "tr", "turkish" to "tr", "turkce" to "tr",
    "казахский" to "kk", "казахского" to "kk", "казахском" to "kk", "казахски" to "kk", "kazakh" to "kk",
    "узбекский" to "uz", "узбекского" to "uz", "узбекском" to "uz", "узбекски" to "uz", "uzbek" to "uz",
    "корейский" to "ko", "корейского" to "ko", "корейском" to "ko", "корейски" to "ko", "korean" to "ko",
    "португальский" to "pt", "португальского" to "pt", "португальском" to "pt", "португальски" to "pt", "portuguese" to "pt",
    "украинский" to "uk", "украинского" to "uk", "украинском" to "uk", "украински" to "uk", "ukrainian" to "uk",
    "польский" to "pl", "польского" to "pl", "польском" to "pl", "польски" to "pl", "polish" to "pl",
    "арабский" to "ar", "арабского" to "ar", "арабском" to "ar", "арабски" to "ar", "arabic" to "ar",
    "кыргызский" to "ky", "кыргызского" to "ky", "кыргызском" to "ky", "кыргызски" to "ky", "kyrgyz" to "ky"
)

fun parseTranslation(text: String): TranslationRequest? {
    if (!Regex("(?i)(переведи|перевод|как\\s+(будет\\s+)?по|translate|how\\s+to\\s+say)").containsMatchIn(text)) return null
    val normalized = normalizeCommand(text)

    val toCode = Regex("""по-?([\p{L}]+)""").find(normalized)?.groupValues?.get(1)?.let { LANG_ALIASES[it] }
        ?: Regex("""на\s+([\p{L}]+)""").find(normalized)?.groupValues?.get(1)?.let { LANG_ALIASES[it] }
        ?: Regex("""to\s+([\p{L}]+)""").find(normalized)?.groupValues?.get(1)?.let { LANG_ALIASES[it] }
        ?: return null
    val fromCode = Regex("""с\s+([\p{L}]+)\s+на""").find(normalized)?.groupValues?.get(1)?.let { LANG_ALIASES[it] }
        ?: Regex("""from\s+([\p{L}]+)\s+to""").find(normalized)?.groupValues?.get(1)?.let { LANG_ALIASES[it] }
        ?: "ru"
    if (fromCode == toCode) return null

    val payload = normalized
        .replace(Regex("(^|\\s)(переведи|перевод|слово|translate)(\\s|$)"), " ")
        .replace(Regex("(^|\\s)как\\s+(будет\\s+)?по-?[\\p{L}]+(\\s|$)"), " ")
        .replace(Regex("(^|\\s)(на|с|to|from)\\s+[\\p{L}]+(\\s|$)"), " ")
        .replace(Regex("\\s+"), " ")
        .trim()

    if (payload.isBlank()) return null
    return TranslationRequest(payload, fromCode, toCode)
}

// --- Алфавиты ---

private val RU_ALPHABET = listOf('а','б','в','г','д','е','ё','ж','з','и','й','к','л','м','н','о','п','р','с','т','у','ф','х','ц','ч','ш','щ','ъ','ы','ь','э','ю','я')
private val EN_ALPHABET = (('a'..'z')).toList()
private val TT_ALPHABET = listOf('а','ә','б','в','г','д','е','ё','ж','җ','з','и','й','к','л','м','н','ң','о','ө','п','р','с','т','у','ү','ф','х','һ','ц','ч','ш','щ','ъ','ы','ь','э','ю','я')

fun getAlphabetInfo(text: String): String? {
    val norm = text.lowercase()
    val isRu = norm.contains("русск") || norm.contains("кириллиц") || norm.contains("russian")
    val isEn = norm.contains("английск") || norm.contains("латин") || norm.contains("english")
    val isTt = norm.contains("татар") || norm.contains("татарча") || norm.contains("tatar")
    val isAlphabet = norm.contains("алфавит") || norm.contains("букв") || norm.contains("alphabet") || norm.contains("letter")

    if (!isAlphabet) return null

    val posMatch = Regex("""(\d{1,2})\s*(?:-?я|-?ая|-th|-st|-nd|-rd)?\s*(?:буква|letter)""").find(norm) ?: Regex("""(?:буква|letter)\s*(\d{1,2})""").find(norm)
    if (posMatch != null) {
        val pos = posMatch.groupValues[1].toIntOrNull()
        if (pos != null) {
            if (isTt && pos in 1..39) return "🔤 $pos-я буква татарского алфавита: '${TT_ALPHABET[pos - 1].uppercaseChar()}'"
            if ((isEn || norm.contains("en")) && pos in 1..26) return "🔤 Letter #$pos of English alphabet: '${EN_ALPHABET[pos - 1].uppercaseChar()}'"
            if (pos in 1..33) return "🔤 $pos-я буква русского алфавита: '${RU_ALPHABET[pos - 1].uppercaseChar()}'"
        }
    }

    if (isTt) return "🔤 В татарском алфавите 39 букв (33 кириллица + Ә, Ө, Ү, Җ, Ң, Һ).\nӘ, Ө, Ү, Җ, Ң, Һ — специфические буквы."
    if (isRu) return "🔤 В русском алфавите 33 буквы (10 гласных, 21 согласная, 2 знака)."
    if (isEn) return "🔤 English alphabet has 26 letters (5 vowels: A, E, I, O, U, 21 consonants)."

    return "🔤 Алфавиты / Alphabets:\n• Русский: 33 буквы\n• English: 26 letters\n• Татарча: 39 хәреф (букв)"
}

// --- Поиск фактов для юнит-теста ---

val DEFAULT_AI_FACTS: List<Pair<String, String>> = listOf(
    "скорость света" to "299 792 458 м/с",
    "скорость звука" to "343 м/с",
    "сколько планет" to "8 планет",
    "столица россии" to "Москва",
    "татарский язык" to "Татарский язык — государственный язык Республики Татарстан.",
    "ты кто" to "Я ShellClock AI",
    "что ты умеешь" to "Открываю разделы и утилиты"
)

private fun matchScore(queryTokens: List<String>, keyTokens: List<String>): Int {
    val queryHas = informativeTokens(queryTokens)
    val keyHas = informativeTokens(keyTokens)
    if (keyHas.isEmpty() || queryHas.isEmpty()) return 0
    val shared = queryHas.intersect(keyHas).size
    if (shared == 0) return 0
    return (shared * 100) / maxOf(keyHas.size, queryHas.size)
}

private fun findFactKey(query: String, facts: List<Pair<String, String>>): Pair<String, Int>? {
    val queryTokens = tokenize(query)
    return facts
        .map { it.first to matchScore(queryTokens, tokenize(it.first)) }
        .filter { it.second >= 60 }
        .maxWithOrNull(compareBy<Pair<String, Int>> { it.second }.thenBy { tokenize(it.first).size })
}

fun findFact(query: String, facts: List<Pair<String, String>> = DEFAULT_AI_FACTS): String? {
    val queryTokens = tokenize(query)
    if (queryTokens.isEmpty()) return null
    val asksWho = queryTokens.any { it in listOf("кто", "ты", "себя", "теб", "who", "you") } &&
        queryTokens.any { it in listOf("уме", "може", "зов", "имя", "do", "are") }
    if (asksWho) facts.firstOrNull { it.first == "ты кто" || it.first == "что ты умеешь" }?.let { return it.second }

    return findFactKey(query, facts)?.first?.let { key -> facts.first { it.first == key }.second }
}

// --- Приветствия и благодарности ---

private val AI_GREETINGS = listOf(
    "привет", "приветик", "здравствуй", "здравствуйте", "хай", "hello", "hi", "hey",
    "сәлам", "исәнмесез", "сәламәтсезме", "hallo", "guten tag", "bonjour", "salut",
    "hola", "ciao", "merhaba", "selam", "сәлем", "salom", "nihao", "你好", "konnichiwa", "こんにちは"
)

private val AI_THANKS = listOf(
    "спасибо", "благодарю", "спс", "thanks", "thank you", "thx",
    "рәхмәт", "зур рәхмәт", "danke", "merci", "gracias", "grazie", "tesekkurler", "рахмет", "rahmat", "xiexie", "谢谢", "arigatou", "ありがとう"
)

private val AI_FAREWELLS = listOf(
    "пока", "до свидания", "до встречи", "bye", "goodbye",
    "сау бул", "сау булыгыз", "tschüss", "au revoir", "adios", "arrivederci", "hoscakal", "сау болыңыз", "xayr", "zaijian", "再见", "sayounara", "さようなра"
)

fun isGreeting(text: String): Boolean {
    val norm = normalizeCommand(text)
    if (norm.isEmpty() || norm.length > 60) return false
    return AI_GREETINGS.any { norm == it || norm.startsWith("$it ") }
}

fun isThanks(text: String): Boolean {
    val norm = normalizeCommand(text)
    return AI_THANKS.any { norm == it || norm.startsWith("$it ") }
}

fun isFarewell(text: String): Boolean {
    val norm = normalizeCommand(text)
    return AI_FAREWELLS.any { norm == it }
}

val AI_GREETING_REPLY = aiGreetingReply("ru")

// Язык входящего сообщения: от него зависит язык ответа помощника
fun detectTextLanguage(text: String): String {
    val trimmed = text.trim()
    if (trimmed.isEmpty()) return "ru"
    if (trimmed.any { it in '\u4E00'..'\u9FFF' }) return "zh"
    if (trimmed.any { it in '\u3040'..'\u30FF' }) return "ja"
    if (trimmed.any { it in '\uAC00'..'\uD7AF' }) return "ko"
    if (trimmed.any { it in '\u0400'..'\u04FF' }) {
        return if (trimmed.any { it.lowercaseChar() in "әөүҗңһ" }) "tt" else "ru"
    }
    if (trimmed.none { it.isLetter() }) return "ru"
    val words = trimmed.lowercase().split(Regex("[^\\p{L}]+")).filter { it.isNotBlank() }.toSet()
    val hints = listOf(
        "en" to setOf("hello", "hi", "hey", "what", "how", "is", "are", "the", "please", "thanks", "thank", "you", "time", "today", "who", "where", "why", "when", "alarm", "timer", "open", "flip", "coin"),
        "de" to setOf("ich", "du", "der", "die", "das", "und", "ist", "nicht", "wie", "was", "bitte", "danke", "guten", "tag", "uhr", "zeit"),
        "fr" to setOf("je", "tu", "le", "la", "les", "et", "est", "pas", "comment", "quoi", "merci", "bonjour", "heure", "temps"),
        "es" to setOf("yo", "el", "la", "los", "y", "es", "no", "como", "que", "gracias", "hola", "hora", "tiempo"),
        "it" to setOf("io", "il", "la", "gli", "e", "è", "non", "come", "che", "grazie", "ciao", "ora", "tempo"),
        "pt" to setOf("eu", "o", "a", "os", "e", "é", "não", "como", "que", "obrigado", "olá", "hora", "tempo"),
        "tr" to setOf("ben", "sen", "bir", "ve", "ne", "nasıl", "neden", "saat", "zaman", "merhaba", "teşekkürler"),
        "pl" to setOf("ja", "ty", "jest", "nie", "jak", "co", "czas", "godzina", "dziękuję", "cześć")
    )
    val best = hints.maxByOrNull { (_, wordsSet) -> words.count { it in wordsSet } }
    return if (best != null && words.any { it in best.second }) best.first else "en"
}

fun aiGreetingReply(language: String): String = when (language) {
    "en" -> "Hello! I'm {ai} — the multilingual ShellClock assistant. How can I help?"
    "tt" -> "Сәлам! Мин {ai} — ShellClockның күптелле ярдәмчесе. Ничек ярдәм итә алам?"
    "zh" -> "你好！我是 {ai} — ShellClock 的多语言助手。我能帮你什么？"
    "de" -> "Hallo! Ich bin {ai} — der mehrsprachige ShellClock-Assistent. Wie kann ich helfen?"
    "fr" -> "Bonjour ! Je suis {ai}, l'assistant multilingue de ShellClock. Comment puis-je aider ?"
    "es" -> "¡Hola! Soy {ai}, el asistente multilingüe de ShellClock. ¿En qué puedo ayudar?"
    "it" -> "Ciao! Sono {ai}, l'assistente multilingue di ShellClock. Come posso aiutare?"
    "pt" -> "Olá! Eu sou {ai}, o assistente multilíngue do ShellClock. Como posso ajudar?"
    "ja" -> "こんにちは！{ai} です — ShellClock の多言語アシスタントです。何をお手伝いしましょうか？"
    "tr" -> "Merhaba! Ben {ai} — ShellClock'un çok dilli asistanı. Nasıl yardımcı olabilirim?"
    "ko" -> "안녕하세요! 저는 {ai}, ShellClock의 다국어 도우미입니다. 무엇을 도와드릴까요?"
    "pl" -> "Cześć! Jestem {ai} — wielojęzyczny asystent ShellClock. Jak mogę pomóc?"
    else -> "Привет! Я {ai} — многоязычный помощник ShellClock. Чем могу помочь?"
}

fun aiThanksReply(language: String): String = when (language) {
    "en" -> "You're welcome! Ask me anything else!"
    "tt" -> "Рәхмәт! Тагын сорагыз!"
    "zh" -> "不客气！欢迎再问！"
    "de" -> "Gerne! Fragen Sie jederzeit!"
    "fr" -> "Je vous en prie ! N'hésitez pas à demander !"
    "es" -> "¡De nada! ¡Pregunta cuando quieras!"
    "it" -> "Prego! Chiedi pure!"
    "pt" -> "De nada! Pergunte quando quiser!"
    "ja" -> "どういたしまして！また聞いてください！"
    "tr" -> "Rica ederim! Yine sorabilirsiniz!"
    "ko" -> "천만에요! 언제든 물어보세요!"
    "pl" -> "Proszę bardzo! Pytaj dalej!"
    else -> "Пожалуйста! Обращайтесь ещё!"
}

fun aiFarewellReply(language: String): String = when (language) {
    "en" -> "Goodbye! Always at your service!"
    "tt" -> "Сау булыгыз! Һәрвакыт хезмәтегездә!"
    "zh" -> "再见！随时为您服务！"
    "de" -> "Auf Wiedersehen! Jederzeit zu Diensten!"
    "fr" -> "Au revoir ! Toujours à votre service !"
    "es" -> "¡Adiós! ¡Siempre a tu servicio!"
    "it" -> "Arrivederci! Sempre al tuo servizio!"
    "pt" -> "Até logo! Sempre à sua disposição!"
    "ja" -> "さようなら！いつでもお役に立ちます！"
    "tr" -> "Hoşça kalın! Her zaman hizmetinizdeyim!"
    "ko" -> "안녕히 가세요! 언제든 도와드리겠습니다!"
    "pl" -> "Do widzenia! Zawsze do usług!"
    else -> "До свидания! Всегда к вашим услугам!"
}

private val TAB_WORDS = listOf(
    Screen.Clock to listOf("часы", "главный экран", "сәгать", "clock", "home"),
    Screen.World to listOf("мир", "мировое время", "мировые часы", "дөнья", "world"),
    Screen.Alarm to listOf("будильник", "будильники", "alarm"),
    Screen.Stopwatch to listOf("секундомер", "stopwatch"),
    Screen.Timer to listOf("таймер", "timer")
)

private val UTILITY_WORDS = mapOf(
    "Фонарик" to listOf("фонарик", "фонарь", "вспышка", "flashlight", "torch"),
    "Компас" to listOf("компас", "compass"),
    "Заметки" to listOf("заметки", "заметка", "записать", "искәрмәләр", "notes"),
    "Калькулятор" to listOf("калькулятор", "calculator"),
    "Мемы" to listOf("мемы", "мем", "зал славы", "memes"),
    "AI" to listOf("ai", "ии", "sova ai")
)

fun containsWord(normalized: String, word: String): Boolean =
    Regex("(?<![\\p{L}\\p{N}])$word(?![\\p{L}\\p{N}])").containsMatchIn(normalized)

fun findUtility(text: String): String? {
    val normalized = normalizeCommand(text)
    return UTILITY_WORDS.entries
        .firstOrNull { (_, words) -> words.any { containsWord(normalized, it) } }
        ?.key
}

fun findTab(text: String): Screen? {
    val normalized = normalizeCommand(text)
    return TAB_WORDS.firstOrNull { (_, words) -> words.any { containsWord(normalized, it) } }?.first
}

// --- Дата и время ---

fun isDateQuestion(text: String): Boolean {
    val norm = text.lowercase()
    val tokens = tokenize(text)

    if (norm.contains("пи") || norm.contains("фибоначч") || norm.contains("степен") || norm.contains("корен")) return false

    val isExplicitDate = norm.contains("дата") || norm.contains("день недели") || norm.contains("какой сегодня день") ||
            norm.contains("какое сегодня число") || norm.contains("число месяца") || norm.contains("date") || norm.contains("today")
    val isDateToken = tokens.contains("дат") || (tokens.contains("числ") && (tokens.contains("сегодн") || tokens.contains("месяц")))
    return isExplicitDate || isDateToken || (tokens.contains("ден") && tokens.contains("недел"))
}

fun formatUserTime(timeZone: TimeZone, pattern: String, now: Date = Date()): String {
    val format = SimpleDateFormat(pattern, Locale("ru"))
    format.timeZone = timeZone
    return format.format(now)
}

fun describeNow(timeZone: TimeZone, now: Date = Date()): String {
    val offsetMinutes = timeZone.getOffset(now.time) / 60000
    val sign = if (offsetMinutes >= 0) "+" else "-"
    val offset = "UTC%s%02d:%02d".format(sign, Math.abs(offsetMinutes) / 60, Math.abs(offsetMinutes) % 60)
    val clock = formatUserTime(timeZone, "HH:mm:ss", now)
    return "Сейчас $clock.\nВаш часовой пояс: ${timeZone.getDisplayName(Locale("ru"))} ($offset)"
}

fun describeDate(timeZone: TimeZone, now: Date = Date()): String =
    "Сегодня ${formatUserTime(timeZone, "d MMMM yyyy, EEEE", now)}"

fun describeCity(city: CityTime, now: Date = Date()): String {
    val timeZone = TimeZone.getTimeZone(city.timezone)
    val offsetMinutes = timeZone.getOffset(now.time) / 60000
    val sign = if (offsetMinutes >= 0) "+" else "-"
    val offset = "UTC%s%02d:%02d".format(sign, Math.abs(offsetMinutes) / 60, Math.abs(offsetMinutes) % 60)
    val clock = formatUserTime(timeZone, "HH:mm", now)
    return "Сейчас в ${city.name} (${city.country}, ${city.area}): $clock\nЧасовой пояс: ${city.timezone} ($offset)"
}

// --- Курс валют ---

private val CURRENCY_WORDS = mapOf(
    "доллар" to "USD", "доллара" to "USD", "долларов" to "USD", "долларах" to "USD", "usd" to "USD", "dollar" to "USD",
    "евро" to "EUR", "eur" to "EUR", "euro" to "EUR",
    "рубль" to "RUB", "рубля" to "RUB", "рублей" to "RUB", "рублях" to "RUB", "rub" to "RUB", "ruble" to "RUB",
    "гривна" to "UAH", "гривнах" to "UAH", "uah" to "UAH",
    "тенге" to "KZT", "kzt" to "KZT",
    "юань" to "CNY", "cny" to "CNY", "yuan" to "CNY",
    "йена" to "JPY", "jpy" to "JPY", "yen" to "JPY",
    "лира" to "TRY", "try" to "TRY", "lira" to "TRY"
)

private fun currencyCode(word: String?): String? {
    val clean = normalizeCommand(word ?: "").split(' ').firstOrNull() ?: return null
    return CURRENCY_WORDS[clean]
}

fun parseCurrency(base: String?, target: String?): Pair<String, String> {
    val targetCode = currencyCode(target)
    val baseCode = currencyCode(base)
    val from = if (targetCode == "RUB" || targetCode == null) "USD" else targetCode
    val to = if (baseCode == null) "RUB" else baseCode
    return from to to
}

fun isCurrencyRequest(text: String): Boolean {
    val tokens = tokenize(text)
    val hasCurrencyWord = tokens.any { it in setOf("доллар", "евро", "бакс", "рубл", "гривн", "тенг", "юан", "йен", "лир", "валют", "usd", "eur") }
    val isExplicitCourse = text.lowercase().contains("курс доллара") || text.lowercase().contains("курс евро") || text.lowercase().contains("курс валют")
    return hasCurrencyWord || isExplicitCourse
}

fun describeCurrency(base: String, target: String, rate: Double): String {
    val rounded = Math.round(rate * 100.0) / 100.0
    return "Курс: 1 $target = $rounded $base"
}
