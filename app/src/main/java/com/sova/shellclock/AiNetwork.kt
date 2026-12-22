package com.sova.shellclock

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

// Сетевые ответы для AI и экрана утилит.
// Раньше таймаутов не было вовсе: при плохой сети запрос висел до системного предела,
// а AI успевал показать «Открываю поиск…» и уйти в браузер, даже когда Википедия ответила не по делу.
// Теперь всё выполняется в IO-диспетчере, с таймаутами и понятным текстом ошибки.

private const val CONNECT_TIMEOUT_MS = 6000
private const val READ_TIMEOUT_MS = 8000
private const val USER_AGENT = "ShellClockAI/1.0 (https://github.com/adelka4745/ShellClock)"

const val NETWORK_ERROR = "Не удалось получить данные: нет связи или сервер не отвечает. Попробуйте позже или найдите в Google."

// Запрос с таймаутами, закрытием соединения и кодом ответа.
// Бросает исключение на любой сбой — вызывающий решает, как его показать.
private suspend fun httpGet(url: String): String = withContext(Dispatchers.IO) {
    val connection = (URL(url).openConnection() as HttpURLConnection).apply {
        requestMethod = "GET"
        connectTimeout = CONNECT_TIMEOUT_MS
        readTimeout = READ_TIMEOUT_MS
        setRequestProperty("User-Agent", USER_AGENT)
    }
    try {
        val code = connection.responseCode
        if (code != HttpURLConnection.HTTP_OK) {
            throw java.io.IOException("HTTP $code: $url")
        }
        connection.inputStream.bufferedReader().use { it.readText() }
    } finally {
        connection.disconnect()
    }
}

// Краткое определение из Википедии. null — статьи нет или ответ пустой.
suspend fun fetchWikipediaSummary(query: String, language: String = "ru"): String? = try {
    val lang = language.takeIf { it in setOf("ru", "en", "zh", "tt", "de", "fr", "es", "it", "pt", "ja", "tr", "ko", "pl") } ?: "en"
    val encoded = URLEncoder.encode(query, "UTF-8").replace("+", "%20")
    val body = httpGet("https://$lang.wikipedia.org/api/rest_v1/page/summary/$encoded")
    JSONObject(body).optString("extract", "").ifBlank { null }
} catch (e: Exception) {
    null
}

// Курс ЦБ РФ: код валюты к рублю. Исключение — не удалось загрузить.
suspend fun fetchCurrencyRate(code: String): Double {
    val body = httpGet("https://www.cbr-xml-daily.ru/daily_json.js")
    return JSONObject(body).getJSONObject("Valute").getJSONObject(code.uppercase()).getDouble("Value")
}

// Курсы для экрана утилит: готовый текст или объяснение, что пошло не так
suspend fun fetchCurrencyRatesText(): String = try {
    val body = httpGet("https://www.cbr-xml-daily.ru/daily_json.js")
    val valute = JSONObject(body).getJSONObject("Valute")
    val usd = valute.getJSONObject("USD").getDouble("Value")
    val eur = valute.getJSONObject("EUR").getDouble("Value")
    "USD: ${String.format("%.2f", usd)} ₽\nEUR: ${String.format("%.2f", eur)} ₽"
} catch (e: Exception) {
    NETWORK_ERROR
}

// Перевод через HTTP-API Яндекса: без ключа, но требует точного совпадения языков
suspend fun fetchTranslation(text: String, from: String, to: String): String? = try {
    val params = "lang=$from-$to&text=" + URLEncoder.encode(text, "UTF-8")
    val body = httpGet("https://translate.yandex.net/api/v1/tr.json/translate?$params")
    val codes = JSONObject(body).optJSONArray("code")
    if (codes != null && codes.length() > 0 && codes.getInt(0) != 200) null else {
        JSONObject(body).optJSONArray("text")?.optString(0)?.ifBlank { null }
    }
} catch (e: Exception) {
    null
}

// Сниппеты веб-выдачи DuckDuckGo (HTML-версия, без ключа). Пустой список — ничего не найдено или сервис недоступен.
suspend fun fetchWebSnippets(query: String): List<String> = try {
    val encoded = URLEncoder.encode(query, "UTF-8")
    val html = httpGet("https://html.duckduckgo.com/html/?q=$encoded")
    SNIPPET_REGEX.findAll(html)
        .map { decodeHtml(it.groupValues[1]) }
        .filter { it.isNotBlank() }
        .take(3)
        .toList()
} catch (e: Exception) {
    emptyList()
}

private val SNIPPET_REGEX = Regex("""class="result__snippet"[^>]*>(.*?)</(?:a|div)>""", RegexOption.DOT_MATCHES_ALL)

private fun decodeHtml(raw: String): String = raw
    .replace(Regex("<[^>]+>"), "")
    .replace("&amp;", "&")
    .replace("&quot;", "\"")
    .replace("&#x27;", "'")
    .replace("&#39;", "'")
    .replace(Regex("\\s+"), " ")
    .trim()

suspend fun searchAnswer(question: String, language: String = "ru"): String {
    val article = fetchWikipediaSummary(question, language)
    if (article != null) return article
    val snippets = fetchWebSnippets(question)
    if (snippets.isNotEmpty()) return snippets.joinToString("\n\n")
    return NETWORK_ERROR
}
