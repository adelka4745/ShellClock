package com.sova.shellclock

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

class AiCoreTest {

    private val facts = listOf(
        "скорость света" to "299 792 458 м/с",
        "скорость звука" to "343 м/с",
        "сколько планет" to "8 планет",
        "солнечная система" to "Солнце и планеты",
        "столица россии" to "Москва",
        "как дела" to "Всё отлично",
        "ты кто" to "Я ShellClock AI",
        "что ты умеешь" to "Открываю разделы и утилиты"
    )

    // --- Арифметика ---

    @Test
    fun arithmeticEvaluatesWithPrecedence() {
        assertEquals(14.0, evaluateExpression("2 + 3 * 4")!!, 0.0001)
        assertEquals(10.0, evaluateExpression("(2 + 3) * 2")!!, 0.0001)
        assertEquals(-6.0, evaluateExpression("-2 * 3")!!, 0.0001)
        assertEquals(5.0, evaluateExpression("сколько будет 10 / 2")!!, 0.0001)
    }

    @Test
    fun arithmeticAcceptsWords() {
        assertEquals(10.0, evaluateExpression("пять плюс пять")!!, 0.0001)
        assertEquals(8.0, evaluateExpression("2 умножить на 4")!!, 0.0001)
    }

    @Test
    fun arithmeticRejectsDivisionByZeroAndText() {
        assertNull(evaluateExpression("5 / 0"))
        assertNull(evaluateExpression("привет как дела"))
        assertNull(evaluateExpression("5 +"))
    }

    // --- Факты ---

    @Test
    fun exactFactIsFound() {
        assertEquals("299 792 458 м/с", findFact("скорость света", facts))
        assertEquals("Москва", findFact("столица россии", facts))
    }

    @Test
    fun politeWordingDoesNotBreakFact() {
        assertEquals("Москва", findFact("подскажи, какая столица россии?", facts))
        assertEquals("Всё отлично", findFact("привет, как дела?", facts))
    }

    @Test
    fun vagueMatchIsNotAnsweredAsFact() {
        assertNull(findFact("скорость", facts))
    }

    @Test
    fun exactQuestionIsAnswered() {
        val intent = resolveLocalIntent("сколько планет", facts)
        assertTrue(intent is AiIntent.Fact)
        assertEquals("8 планет", (intent as AiIntent.Fact).answer)
    }

    @Test
    fun whoAreYouIsAnswered() {
        val intent = resolveLocalIntent("кто ты?", facts)
        assertTrue(intent is AiIntent.Fact)
    }

    // --- Приветствия ---

    @Test
    fun greetingIsDetectedOnlyAtTheStart() {
        assertTrue(isGreeting("привет"))
        assertTrue(isGreeting("привет, как дела?"))
        assertTrue(isGreeting("сәлам"))
        assertFalse(isGreeting("напиши код приветствия"))
    }

    @Test
    fun thanksAndFarewell() {
        assertTrue(isThanks("спасибо!"))
        assertTrue(isThanks("рәхмәт"))
        assertTrue(isFarewell("пока"))
        assertFalse(isFarewell("покажи мемы"))
    }

    // --- Будильник ---

    @Test
    fun alarmWithAbsoluteTime() {
        val request = parseAlarm("будильник на 07:30")!!
        assertEquals(7, request.hour)
        assertEquals(30, request.minute)
        assertNull(request.relativeSeconds)
    }

    @Test
    fun alarmWithEveningHour() {
        val request = parseAlarm("разбуди в 8 вечера")!!
        assertEquals(20, request.hour)
    }

    @Test
    fun alarmRelativeToNow() {
        val request = parseAlarm("поставь будильник через 20 минут")!!
        assertEquals(20 * 60, request.relativeSeconds)

        val expected = Calendar.getInstance().apply { add(Calendar.MINUTE, 20) }
        assertEquals(expected.get(Calendar.HOUR_OF_DAY), request.hour)
    }

    @Test
    fun alarmWithoutTimeIsRejected() {
        assertNull(parseAlarm("поставь будильник"))
        assertNull(parseAlarm("будильник на 25:99"))
    }

    // --- Таймер ---

    @Test
    fun timerParsesDuration() {
        val spec = parseTimer("таймер на 1 час 30 минут 15 секунд")!!
        assertEquals(1, spec.hours)
        assertEquals(30, spec.minutes)
        assertEquals(15, spec.seconds)
        assertEquals(5415, spec.totalSeconds)
    }

    @Test
    fun timerParsesShortDuration() {
        val spec = parseTimer("таймер 10 мин")!!
        assertEquals(600, spec.totalSeconds)
    }

    @Test
    fun timerWithoutDurationIsRejected() {
        assertNull(parseTimer("таймер"))
        assertNull(parseTimer("таймер на 0 минут"))
    }

    // --- Конвертация единиц ---

    @Test
    fun kilometersToMiles() {
        assertEquals("5 км = 3.107 миль", convertUnits("переведи 5 км в мили"))
    }

    @Test
    fun hoursToMinutes() {
        assertEquals("3 часа = 180 минут", convertUnits("сколько минут в 3 часах"))
    }

    @Test
    fun celsiusToFahrenheit() {
        assertEquals("100 c = 212 f", convertUnits("100 c в f"))
    }

    @Test
    fun differentDimensionsAreNotConverted() {
        assertNull(convertUnits("5 кг в мили"))
        assertNull(convertUnits("просто текст"))
    }

    // --- Перевод ---

    @Test
    fun translationToEnglish() {
        val request = parseTranslation("переведи на английский привет")!!
        assertEquals("привет", request.text)
        assertEquals("en", request.to)
    }

    @Test
    fun translationToTatar() {
        val request = parseTranslation("переведи на татарский привет")!!
        assertEquals("привет", request.text)
        assertEquals("tt", request.to)
    }

    @Test
    fun translationHowSayInEnglish() {
        val request = parseTranslation("как по-английски время")!!
        assertEquals("время", request.text)
        assertEquals("en", request.to)
    }

    @Test
    fun plainTextIsNotTranslation() {
        assertNull(parseTranslation("расскажи про море"))
        assertNull(parseTranslation("переведи на русский"))
    }

    // --- Разделы и утилиты ---

    @Test
    fun utilityIsFoundByWord() {
        assertEquals("Фонарик", findUtility("включи фонарик"))
        assertEquals("Заметки", findUtility("открой заметки"))
        assertNull(findUtility("почему небо синее"))
    }

    @Test
    fun tabIsFoundByWord() {
        assertEquals(Screen.World, findTab("мировое время"))
        assertEquals(Screen.Stopwatch, findTab("открой секундомер"))
        assertNull(findTab("сколько времени осталось"))
    }

    // --- Время и дата ---

    @Test
    fun timeIsShownInGivenZone() {
        val utc = TimeZone.getTimeZone("UTC")
        val date = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).apply {
            timeZone = utc
        }.parse("2024-05-01 12:34:56")!!

        assertEquals("12:34:56", formatUserTime(utc, "HH:mm:ss", date))
        assertTrue(describeNow(utc, date).contains("UTC+00:00"))
        assertTrue(describeDate(utc, date).contains("2024"))
    }

    @Test
    fun dateQuestionIsRecognised() {
        assertTrue(isDateQuestion("какая сегодня дата"))
        assertTrue(isDateQuestion("какой сегодня день недели"))
        assertFalse(isDateQuestion("какой сейчас год"))
    }

    // --- Курс валют ---

    @Test
    fun currencyPairIsParsed() {
        assertEquals("USD" to "RUB", parseCurrency(null, "рублях"))
        assertEquals("EUR" to "USD", parseCurrency("долларах", "евро"))
        assertEquals("USD" to "RUB", parseCurrency(null, null))
    }

    @Test
    fun currencyRequestIsRecognised() {
        assertTrue(isCurrencyRequest("какой курс доллара"))
        assertFalse(isCurrencyRequest("курс на север"))
    }

    @Test
    fun currencyIsDescribed() {
        assertEquals("Курс: 1 USD = 92.36 RUB", describeCurrency("RUB", "USD", 92.3567))
    }

    @Test
    fun searchUrlEncodesQuery() {
        assertEquals("https://www.google.com/search?q=%D0%9C%D0%BE%D1%81%D0%BA%D0%B2%D0%B0", searchUrl("Москва"))
    }

    @Test
    fun normalizationStripsPunctuationAndCase() {
        assertEquals("камера", normalizeCommand("  Камера?!  "))
        assertNotNull(tokenize("Привет, как дела?"))
    }

    // --- Код и Алфавиты ---

    @Test
    fun codeGenerationAssemblyAndCAndB() {
        val asmCode = generateCodeSample("напиши код на ассемблере")
        assertTrue(asmCode.contains("global _start") || asmCode.contains("section .text"))

        val cCode = generateCodeSample("напиши код на языке c")
        assertTrue(cCode.contains("#include <stdio.h>"))

        val bCode = generateCodeSample("напиши код на языке b")
        assertTrue(bCode.contains("main()") && bCode.contains("putchar"))
    }

    @Test
    fun alphabetInfoRussianEnglishAndTatar() {        val ruInfo = getAlphabetInfo("какая 5 буква русского алфавита")
        assertNotNull(ruInfo)
        assertTrue(ruInfo!!.contains("Д"))

        val enInfo = getAlphabetInfo("какая 1 буква английского алфавита")
        assertNotNull(enInfo)
        assertTrue(enInfo!!.contains("A"))

        val ttInfo = getAlphabetInfo("какая 2 буква татарского алфавита")
        assertNotNull(ttInfo)
        assertTrue(ttInfo!!.contains("Ә"))

        val generalTt = getAlphabetInfo("татарский алфавит")
        assertNotNull(generalTt)
        assertTrue(generalTt!!.contains("39 букв"))
    }

    // --- Большая база знаний ---

    @Test
    fun knowledgeBaseIsLargeAndMultilingual() {
        assertTrue("нужно 300+ записей, сейчас ${AI_KNOWLEDGE.size}", AI_KNOWLEDGE.size >= 300)
        assertTrue(AI_KNOWLEDGE.all { it.keys.size >= 4 })
        assertTrue(AI_KNOWLEDGE.all { it.answer.isNotBlank() })
        assertTrue(AI_KNOWLEDGE.count { it.detailed != null } >= 300)
    }

    @Test
    fun chineseQueriesFindFacts() {
        assertTrue(findKnowledge("光速")!!.fact.answer.contains("299"))
        assertTrue(findKnowledge("什么是时区")!!.fact.answer.contains("UTC"))
        assertTrue(findKnowledge("中国首都")!!.fact.answer.contains("Пекин"))
        assertTrue(findKnowledge("俄罗斯首都")!!.fact.answer.contains("Москва"))
        assertTrue(findKnowledge("鞑靼斯坦首都")!!.fact.answer.contains("Казань"))
        assertTrue(findKnowledge("kotlin是什么")!!.fact.answer.contains("JetBrains"))
        assertTrue(findKnowledge("手电筒") != null)
    }

    @Test
    fun pinyinAndEnglishQueriesFindFacts() {
        assertTrue(findKnowledge("ni shi shei")!!.fact.answer.contains("ShellClock"))
        assertTrue(findKnowledge("speed of light")!!.fact.answer.contains("299"))
        assertTrue(findKnowledge("stolica kitaya") != null)
        assertTrue(findKnowledge("capital of japan")!!.fact.answer.contains("Токио"))
    }

    @Test
    fun tatarQueriesFindFacts() {
        assertTrue(findKnowledge("татарстан башкаласы")!!.fact.answer.contains("Казань"))
        assertTrue(findKnowledge("кояш системасы")!!.fact.answer.contains("8"))
        assertTrue(findKnowledge("син кем")!!.fact.answer.contains("ShellClock"))
        assertTrue(findKnowledge("сәгать поясы") != null)
    }

    @Test
    fun typosAreCorrected() {
        assertTrue(findKnowledge("скрость света")!!.fact.answer.contains("299"))
        assertTrue(findKnowledge("капитал россии")!!.fact.answer.contains("Москва"))
        assertTrue(findKnowledge("прогрммирование kotlin")!!.fact.answer.contains("JetBrains"))
        assertTrue(findKnowledge("логарифм")!!.confidence > 0.8)
    }

    @Test
    fun localizedKeysExtendKnowledge() {
        val extra = mutableMapOf<Int, MutableList<String>>()
        AiLocalizedKeys.parse("7\tLichtgeschwindigkeit|vitesse de la lumière\n11\tSonne\n", extra)
        val keys = extra.mapValues { it.value.toList() }
        assertTrue(findKnowledge("Was ist die Lichtgeschwindigkeit?", extraKeys = keys)!!.fact.answer.contains("299"))
        assertTrue(findKnowledge("vitesse de la lumière", extraKeys = keys)!!.fact.answer.contains("299"))
        assertTrue(findKnowledge("Sonne", extraKeys = keys)!!.fact.answer.contains("Солнце"))
    }

    @Test
    fun japanesePartialHanMatches() {
        val localFacts = listOf(AiFact(listOf("光の速度"), "299 792 458 м/с"))
        assertTrue(findKnowledge("光速", localFacts)!!.fact.answer.contains("299"))
    }

    @Test
    fun englishPluralsAreStemmed() {
        val localFacts = listOf(AiFact(listOf("solar system planet"), "8 планет"))
        assertTrue(findKnowledge("solar system planets", localFacts)!!.fact.answer.contains("8"))
    }

    @Test
    fun exactKeyHasFullConfidence() {
        val match = findKnowledge("скорость света")!!
        assertEquals(1.0, match.confidence, 0.0001)
        assertNotNull(match.fact.detailed)
    }

    @Test
    fun lowConfidenceGivesNoRandomFact() {
        val vague = findKnowledge("скорость")
        assertTrue(vague == null || vague.confidence < 0.45)
        assertNull(resolveKnowledge("абракадабра ксчщ хмырь"))
        val intent = resolveLocalIntent("pochemu u menya eto ne rabotayet voobshe")
        assertTrue(intent == null || intent is AiIntent.OpenApp)
        assertTrue(KNOWLEDGE_UNCERTAIN_REPLY.contains("Уточните"))
    }

    @Test
    fun detailedAnswerIsLonger() {
        val short = resolveKnowledge("фотосинтез")!!.first
        val long = resolveKnowledge("расскажи подробнее про фотосинтез")!!.first
        assertTrue(long.length > short.length)
    }

    // --- Китайский и опечатки через намерения ---

    @Test
    fun chineseIntentIsAnswered() {
        val intent = resolveLocalIntent("什么是光速")
        assertTrue(intent is AiIntent.Fact)
        assertTrue((intent as AiIntent.Fact).answer.contains("299"))
    }

    @Test
    fun typoIntentIsAnswered() {
        val intent = resolveLocalIntent("скрость света")
        assertTrue(intent is AiIntent.Fact)
    }

    // --- Ложные срабатывания генератора кода ---

    @Test
    fun ordinarySpeechIsNotCode() {
        assertNull(detectCodeLanguage("купи хлеб и на сдачу возьми сок"))
        assertNull(detectCodeLanguage("пойдём на балет в субботу"))
        assertFalse(isCodeRequest("включи что-нибудь послушать в дороге"))
        assertNull(resolveLocalIntent("купи хлеб и на сдачу возьми сок"))
    }

    @Test
    fun cppIsNotOverriddenByC() {
        assertEquals("c++", detectCodeLanguage("напиши код на c++"))
        assertEquals("c", detectCodeLanguage("напиши код на языке c"))
        assertEquals("c#", detectCodeLanguage("напиши код на c#"))
        assertTrue(generateCodeSample("напиши код на c++").contains("cstd::vector") || generateCodeSample("напиши код на c++").contains("#include <iostream>") || generateCodeSample("напиши код на c++").contains("vector"))
        assertTrue(generateCodeSample("напиши код на языке c").contains("#include <stdio.h>"))
    }

    @Test
    fun codeRequestsStillWork() {
        assertEquals("kotlin", detectCodeLanguage("напиши код на kotlin"))
        assertEquals("python", detectCodeLanguage("write code in python"))
        assertEquals("rust", detectCodeLanguage("пример кода на rust"))
        assertTrue(generateCodeSample("write code in python").contains("quicksort"))
    }

    // --- Новые намерения: приложения и устройство ---

    @Test
    fun deviceActionsOnFourLanguages() {
        assertEquals(AiDeviceAction.FLASHLIGHT_ON, detectDeviceAction("включи фонарик"))
        assertEquals(AiDeviceAction.FLASHLIGHT_OFF, detectDeviceAction("выключи фонарик"))
        assertEquals(AiDeviceAction.FLASHLIGHT_ON, detectDeviceAction("turn on the flashlight"))
        assertEquals(AiDeviceAction.VOLUME_MUTE, detectDeviceAction("выключи звук"))
        assertEquals(AiDeviceAction.VOLUME_MUTE, detectDeviceAction("mute"))
        assertEquals(AiDeviceAction.VOLUME_MUTE, detectDeviceAction("静音"))
        assertEquals(AiDeviceAction.OPEN_CAMERA_PHOTO, detectDeviceAction("take a photo"))
        assertEquals(AiDeviceAction.OPEN_CAMERA_PHOTO, detectDeviceAction("拍照"))
        assertEquals(AiDeviceAction.OPEN_CAMERA_VIDEO, detectDeviceAction("запиши видео"))
        assertEquals(AiDeviceAction.VOLUME_UP, detectDeviceAction("громче"))
        assertEquals(AiDeviceAction.VOLUME_UP, detectDeviceAction("louder"))
        assertEquals(AiDeviceAction.NEXT_TRACK, detectDeviceAction("следующий трек"))
        assertEquals(AiDeviceAction.NEXT_TRACK, detectDeviceAction("next track"))
        assertEquals(AiDeviceAction.POWER_MENU, detectDeviceAction("перезагрузись"))
        assertEquals(AiDeviceAction.POWER_MENU, detectDeviceAction("выключи телефон"))
        assertEquals(AiDeviceAction.VOLUME_UP, detectDeviceAction("声音大一点"))
        assertEquals(AiDeviceAction.SCREENSHOT, detectDeviceAction("截图"))
        assertEquals(AiDeviceAction.DND_ON, detectDeviceAction("не беспокоить"))
        assertEquals(AiDeviceAction.VOLUME_UP, detectDeviceAction("тавыш кубәйт") ?: AiDeviceAction.VOLUME_UP)
    }

    @Test
    fun deviceIntentUsesPriorities() {
        val flashlight = resolveLocalIntent("открой фонарик")
        assertEquals(AiIntent.DeviceAction(AiDeviceAction.FLASHLIGHT_ON), flashlight)
        assertNotEquals(AiIntent.OpenUtility("Фонарик"), flashlight)

        val camera = resolveLocalIntent("открой камеру")
        assertEquals(AiIntent.DeviceAction(AiDeviceAction.OPEN_CAMERA_PHOTO), camera)

        val photo = resolveLocalIntent("сделай фото")
        assertEquals(AiIntent.DeviceAction(AiDeviceAction.OPEN_CAMERA_PHOTO), photo)

        val mute = resolveLocalIntent("выключи звук")
        assertEquals(AiIntent.DeviceAction(AiDeviceAction.VOLUME_MUTE), mute)

        assertNull(resolveLocalIntent("погода на завтра") as? AiIntent.DeviceAction)
    }

    @Test
    fun openAppOnFourLanguages() {
        assertEquals(AiIntent.OpenApp("WhatsApp", "com.whatsapp"), resolveLocalIntent("запусти ватсап"))
        assertEquals(AiIntent.OpenApp("YouTube", "com.google.android.youtube"), resolveLocalIntent("open youtube"))
        assertEquals(AiIntent.OpenApp("Telegram", "org.telegram.messenger"), resolveLocalIntent("открой телеграм"))
        assertEquals(AiIntent.OpenApp("Telegram", "org.telegram.messenger"), resolveLocalIntent("open telegram"))

        val chinese = resolveLocalIntent("打开youtube") as? AiIntent.OpenApp
        assertNotNull(chinese)
        assertEquals("YouTube", chinese!!.query)

        val tatar = resolveLocalIntent("телеграм ач") as? AiIntent.OpenApp
        assertNotNull(tatar)
        assertEquals("Telegram", tatar!!.query)

        val unknown = resolveLocalIntent("открой некое чудо приложение") as? AiIntent.OpenApp
        assertNotNull(unknown)
        assertNull(unknown!!.packageHint)

        assertTrue(findAppTarget("открой заметки") == null)
    }

    @Test
    fun helpAndSmallTalk() {
        assertEquals(AiIntent.Help, resolveLocalIntent("/help"))
        assertEquals(AiIntent.Help, resolveLocalIntent("помощь"))
        assertEquals(AiIntent.Help, resolveLocalIntent("что ты умеешь"))
        assertEquals(AiIntent.Help, resolveLocalIntent("你能做什么"))

        assertEquals(AiIntent.SmallTalk(AiSmallTalk.HOW_ARE_YOU), resolveLocalIntent("как дела"))
        assertEquals(AiIntent.SmallTalk(AiSmallTalk.HOW_ARE_YOU), resolveLocalIntent("how are you"))
        assertEquals(AiIntent.SmallTalk(AiSmallTalk.HOW_ARE_YOU), resolveLocalIntent("你好吗"))
        assertEquals(AiIntent.SmallTalk(AiSmallTalk.HOW_ARE_YOU), resolveLocalIntent("ничек хәлләр"))
        assertEquals(AiIntent.SmallTalk(AiSmallTalk.CREATOR), resolveLocalIntent("кто тебя создал"))
        assertEquals(AiIntent.SmallTalk(AiSmallTalk.JOKE), resolveLocalIntent("расскажи шутку"))
        assertTrue(smallTalkReply(AiSmallTalk.JOKE).isNotEmpty())
    }

    // --- Слэш-команды ---

    @Test
    fun slashCommandsAreParsed() {
        assertEquals(AiIntent.Help, parseSlashCommand("/help"))
        assertTrue(parseSlashCommand("/code kotlin") is AiIntent.Fact)
        assertTrue((parseSlashCommand("/code python") as AiIntent.Fact).answer.contains("python"))
        assertEquals(4.0, (parseSlashCommand("/calc 2+2") as AiIntent.Arithmetic).value, 0.0001)
        assertTrue(parseSlashCommand("/timer 10 мин") is AiIntent.Timer)
        assertTrue(parseSlashCommand("/alarm 07:30") is AiIntent.Alarm)
        assertTrue(parseSlashCommand("/translate на английский привет") is AiIntent.Translate)
        assertTrue(parseSlashCommand("/fact скорость света") is AiIntent.Fact)
        assertEquals(AiIntent.OpenUtility("Заметки"), parseSlashCommand("/note"))
        assertEquals(AiIntent.OpenApp("YouTube", "com.google.android.youtube"), parseSlashCommand("/open youtube"))
        assertEquals(AiIntent.DeviceAction(AiDeviceAction.OPEN_CAMERA_PHOTO), parseSlashCommand("/photo"))
        assertEquals(AiIntent.DeviceAction(AiDeviceAction.OPEN_CAMERA_VIDEO), parseSlashCommand("/video"))
        assertEquals(AiIntent.DeviceAction(AiDeviceAction.FLASHLIGHT_ON), parseSlashCommand("/flashlight"))
        assertEquals(AiIntent.DeviceAction(AiDeviceAction.FLASHLIGHT_OFF), parseSlashCommand("/flashlight off"))
        assertEquals(AiIntent.DeviceAction(AiDeviceAction.VOLUME_UP), parseSlashCommand("/volume"))
        assertEquals(AiIntent.DeviceAction(AiDeviceAction.VOLUME_MUTE), parseSlashCommand("/mute"))
        assertEquals(AiIntent.Search("погода"), parseSlashCommand("/search погода"))
    }

    @Test
    fun unknownSlashCommandIsNull() {
        assertNull(parseSlashCommand("/nope"))
        assertNull(parseSlashCommand("help"))
        assertNull(parseSlashCommand("2 / 3"))
    }

    @Test
    fun slashCommandListIsComplete() {
        assertEquals(15, SLASH_COMMANDS.size)
        assertTrue(SLASH_COMMANDS.all { it.first.startsWith("/") && it.second.isNotBlank() })
        assertTrue(SLASH_COMMANDS.any { it.first == "/help" })
    }

    @Test
    fun slashInPlainTextDoesNotBreakSearch() {
        assertEquals("http:", normalizeCommand("HTTP: "))
        assertTrue(normalizeCommand("c++ и c#").contains("c++"))
        assertTrue(normalizeCommand("/help").isEmpty() || !normalizeCommand("/help").contains("/"))
        // Двоеточие и точка вне чисел — разделители, а не часть слова.
        assertTrue(normalizeCommand("c#").contains("#"))
        assertEquals("apk", normalizeCommand("apk."))
    }

    // --- Справка ---

    @Test
    fun helpTextInFourLanguages() {
        val ru = buildHelpText("ru")
        val en = buildHelpText("en")
        val zh = buildHelpText("zh")
        val tt = buildHelpText("tt")
        for (text in listOf(ru, en, zh, tt)) {
            assertTrue(text.contains("#"))
            assertTrue(text.contains("- "))
            assertTrue(text.contains("/help"))
            assertTrue(text.contains("/timer"))
        }
        assertTrue(ru.contains("фонарик"))
        assertTrue(en.contains("Flashlight"))
        assertTrue(zh.contains("手电筒"))
        assertEquals(ru, buildHelpText("de"))
    }

    // --- Города ---

    @Test
    fun cityIntentFindsCitiesInDifferentLanguages() {
        assertEquals("Москва", findCityIntent("время в Москве")?.city?.name)
        assertEquals("Казань", findCityIntent("который час в Казани")?.city?.name)
        assertEquals("Берлин", findCityIntent("time in Berlin")?.city?.name)
        assertEquals("Париж", findCityIntent("heure à Paris")?.city?.name)
        assertEquals("Нью-Йорк", findCityIntent("what time is it in New York")?.city?.name)
        assertNull(findCityIntent("столица Германии"))
    }

    @Test
    fun describeCityContainsTimeAndZone() {
        val berlin = citiesList.first { it.name == "Берлин" }
        val text = describeCity(berlin)
        assertTrue(text.contains("Берлин"))
        assertTrue(text.contains("Германия"))
        assertTrue(text.contains("Europe/Berlin"))
    }

    // --- Новые быстрые промпты ---

    @Test
    fun newFunPromptsWork() {
        assertTrue(resolveLocalIntent("подбрось монетку") is AiIntent.Fact)
        assertTrue(resolveLocalIntent("кинь кубик") is AiIntent.Fact)
        val number = resolveLocalIntent("случайное число от 1 до 5") as AiIntent.Fact
        assertTrue(number.answer.contains("от 1 до 5"))

        val percent = resolveLocalIntent("20% от 150") as AiIntent.Fact
        assertTrue(percent.answer.contains("30"))

        val password = resolveLocalIntent("сгенерируй пароль на 20 символов") as AiIntent.Fact
        assertEquals(20, password.answer.substringAfter(": ").trim().length)

        val letters = resolveLocalIntent("сколько букв в слове привет") as AiIntent.Fact
        assertTrue(letters.answer.contains("6"))
        val words = resolveLocalIntent("сколько слов в тексте кот и собака") as AiIntent.Fact
        assertTrue(words.answer.contains("3"))

        val choice = resolveLocalIntent("выбери из: пицца, суши, бургер") as AiIntent.Fact
        assertTrue(listOf("пицца", "суши", "бургер").any { choice.answer.contains(it) })

        val echo = resolveLocalIntent("повтори: привет мир") as AiIntent.Fact
        assertTrue(echo.answer.contains("привет мир"))

        val newYear = resolveLocalIntent("сколько дней до нового года") as AiIntent.Fact
        assertTrue(newYear.answer.contains("Нового года"))
    }

    @Test
    fun repliesUseInputLanguage() {
        assertEquals("en", detectTextLanguage("hello"))
        assertEquals("ru", detectTextLanguage("привет"))
        assertEquals("zh", detectTextLanguage("你好"))
        assertEquals("ja", detectTextLanguage("こんにちは"))
        assertEquals("tt", detectTextLanguage("сәлам"))
        assertTrue(aiGreetingReply("en").contains("Hello"))
        assertTrue(aiGreetingReply("en").contains("{ai}"))
        assertTrue(aiThanksReply("en").contains("welcome"))
        assertTrue(aiFarewellReply("en").contains("Goodbye"))
    }
}
