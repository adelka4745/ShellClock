package com.sova.shellclock

// Офлайн-поиск по базе знаний: точный ключ, синонимы, BM25-подобный скоринг и исправление опечаток.

data class AiFactMatch(
    val fact: AiFact,
    val confidence: Double,
    val matchedKey: String
)

private const val EXACT_KEY_SCORE = 200.0
private val HAN_CHAR = Regex("[\\u3400-\\u4DBF\\u4E00-\\u9FFF\\uF900-\\uFAFF]")

private fun isHan(word: String): Boolean = HAN_CHAR.containsMatchIn(word)

private fun isHanChar(c: Char): Boolean = c in '\u3400'..'\u4DBF' || c in '\u4E00'..'\u9FFF' || c in '\uF900'..'\uFAFF'

private fun hanOnly(text: String): String = text.filter(::isHanChar)

private fun levenshtein(left: String, right: String, limit: Int): Int {
    if (left == right) return 0
    if (kotlin.math.abs(left.length - right.length) > limit) return limit + 1
    var previous = IntArray(right.length + 1) { it }
    var current = IntArray(right.length + 1)
    for (i in 1..left.length) {
        current[0] = i
        var rowMin = current[0]
        for (j in 1..right.length) {
            val cost = if (left[i - 1] == right[j - 1]) 0 else 1
            current[j] = minOf(current[j - 1] + 1, previous[j] + 1, previous[j - 1] + cost)
            if (current[j] < rowMin) rowMin = current[j]
        }
        if (rowMin > limit) return limit + 1
        val swap = previous
        previous = current
        current = swap
    }
    return previous[right.length]
}

// Опечатка допускается для слов длиной 4+ (1 правка) и 7+ (2 правки).
private fun maxTypos(word: String): Int = when {
    word.length >= 7 -> 2
    word.length >= 4 -> 1
    else -> 0
}

private class KnowledgeIndex(val source: List<AiFact>, extraKeys: Map<Int, List<String>> = emptyMap()) {
    // Ключи факта на других языках (assets/ai_answers/keys) добавляются к родным ключам из AiKnowledge
    val allKeys: List<List<String>> = source.mapIndexed { index, fact -> fact.keys + extraKeys[index].orEmpty() }
    val tokenKeys: List<List<Set<String>>> = allKeys.map { keys -> keys.map { informativeTokens(tokenize(it)) } }
    private val hanKeys: List<List<List<String>>> = allKeys.map { keys ->
        keys.map { key -> normalizeCommand(key).split(" ").filter { it.isNotBlank() } }
    }

    fun keysOf(factIndex: Int): List<String> = allKeys[factIndex]

    val documentFrequency: Map<String, Int> = buildMap {
        tokenKeys.forEach { keySets ->
            keySets.flatMap { it }.toSet().forEach { token -> put(token, (get(token) ?: 0) + 1) }
        }
    }
    val averageLength: Double = tokenKeys.flatten().sumOf { it.size }.toDouble() / tokenKeys.size.coerceAtLeast(1)

    fun idf(token: String): Double =
        kotlin.math.ln(1.0 + (source.size - (documentFrequency[token] ?: 0) + 0.5) / ((documentFrequency[token] ?: 0) + 0.5))

    fun hanKeyContains(index: Int, text: String): String? {
        val haystack = hanKeys[index]
        val subject = HAN_QUESTION_WORDS.fold(text) { acc, word -> acc.replace(word, " ") }.trim()
        val subjectHan = hanOnly(subject)
        for ((keyIndex, parts) in haystack.withIndex()) {
            val match = parts.any { part ->
                if (!isHan(part) || part.length < 2) false
                else if (subject.length >= 2 && text.contains(part)) true
                else if (part == subject) true
                else {
                    val partHan = hanOnly(part)
                    partHan.length >= 2 && subjectHan.length >= 2 &&
                        (subjectHan.contains(partHan) || partHan.contains(subjectHan))
                }
            }
            if (match) return allKeys[index][keyIndex]
        }
        return null
    }
}

private var cachedKnowledgeIndex: Pair<Map<Int, List<String>>, KnowledgeIndex>? = null

private fun knowledgeIndexFor(facts: List<AiFact>, extraKeys: Map<Int, List<String>>): KnowledgeIndex {
    if (facts !== AI_KNOWLEDGE) return KnowledgeIndex(facts, extraKeys)
    val cached = cachedKnowledgeIndex
    if (cached != null && cached.first === extraKeys) return cached.second
    val built = KnowledgeIndex(facts, extraKeys)
    cachedKnowledgeIndex = extraKeys to built
    return built
}

private fun bm25(queryTokens: Set<String>, documentTokens: Set<String>, index: KnowledgeIndex): Double {
    if (queryTokens.isEmpty() || documentTokens.isEmpty()) return 0.0
    val k1 = 1.2
    val b = 0.75
    val lengthNorm = k1 * (1 - b + b * documentTokens.size / index.averageLength.coerceAtLeast(1.0))
    return queryTokens.sumOf { token ->
        if (token !in documentTokens) 0.0 else index.idf(token) * (k1 + 1) / (documentTokens.size / (documentTokens.size + lengthNorm) + k1) * 1.0
    }
}

// Похожесть на уровне слова: 1.0 для совпадения, ниже для исправленных опечаток.
private fun tokenSimilarity(query: String, candidate: String): Double {
    if (query == candidate) return 1.0
    val typos = maxTypos(query)
    if (typos == 0 || candidate.length < 3) return 0.0
    val distance = levenshtein(query, candidate, typos)
    return if (distance <= typos) {
        1.0 - 0.15 * distance
    } else {
        // «татар» vs «татарстан»: короткое слово — начало длинного
        val prefixLength = minOf(query.length, candidate.length)
        if (prefixLength >= 5 && (query.startsWith(candidate) || candidate.startsWith(query))) 0.8 else 0.0
    }
}

private fun keyScore(queryTokens: Set<String>, keyIndex: Int, factIndex: Int, index: KnowledgeIndex): Double {
    val keyTokens = index.tokenKeys[factIndex][keyIndex]
    if (keyTokens.isEmpty() || queryTokens.isEmpty()) return 0.0
    val direct = queryTokens.count { it in keyTokens }
    if (direct == 0) {
        // всё совпадение — опечатки: ищем похожие слова в ключе
        val fuzzy = queryTokens.maxOfOrNull { queryToken ->
            keyTokens.maxOfOrNull { keyToken -> tokenSimilarity(queryToken, keyToken) } ?: 0.0
        } ?: 0.0
        return fuzzy * 0.5 * queryTokens.size
    }
    val coverage = direct.toDouble() / keyTokens.size
    val queryCoverage = direct.toDouble() / queryTokens.size
    val bm25 = bm25(queryTokens, keyTokens, index)
    return coverage * 60 + queryCoverage * 40 + bm25
}

// Уверенность 0..1: насколько покрыт запрос.
// Покрытие ключа важно не меньше покрытия запроса: иначе «скорость» уверенно получала ответ
// про скорость света — ключ покрыт полностью, хотя спросили про другое.
private fun keyConfidence(queryTokens: Set<String>, keyTokens: Set<String>, exact: Boolean): Double {
    if (keyTokens.isEmpty() || queryTokens.isEmpty()) return 0.0
    var matches = 0.0
    for (q in queryTokens) {
        if (q in keyTokens) {
            matches += 1.0
        } else {
            val fuzzyMatch = keyTokens.any { k -> levenshtein(q, k, maxTypos(q)) <= maxTypos(q) && maxTypos(q) > 0 }
            if (fuzzyMatch) matches += 0.9
        }
    }
    if (matches == 0.0) return 0.0
    val queryCoverage = matches / queryTokens.size
    val keyCoverage = matches / keyTokens.size
    if (queryTokens.size == 1 && keyTokens.size > 1) {
        return (keyCoverage * 0.7).coerceIn(0.0, 1.0)
    }
    return (queryCoverage * 0.5 + keyCoverage * 0.5).coerceIn(0.0, 1.0)
}

// Слова латиницей или кириллицей находим по словам, иероглифы — по подстроке внутри ключа.
// Иначе запрос «kotlin是什么» не находил ключ «kotlin» и «手电筒» терялся в ключе фразы.
// Иероглифические вопросные слова отбрасываем: «什么是时区» и «时区» — один и тот же вопрос.
private val HAN_QUESTION_WORDS = listOf("什么是", "是什么", "什么叫", "请问", "是多少", "什么意思", "怎么样")

private fun queryMatchesKey(normalized: String, key: String): Boolean {
    val keyNormalized = normalizeCommand(key)
    if (keyNormalized.isEmpty() || !isHan(normalized)) return false
    if (keyNormalized == normalized) return true
    val subject = HAN_QUESTION_WORDS.fold(normalized) { text, word -> text.replace(word, " ") }.trim()
    if (subject.length < 2) return false
    return keyNormalized.split(' ').any { isHan(it) && it.length > 1 && it == subject }
}

/** Лучшее совпадение с уровнем уверенности или null, если ничего не найдено. */
fun findKnowledge(
    query: String,
    facts: List<AiFact> = AI_KNOWLEDGE,
    extraKeys: Map<Int, List<String>> = if (facts === AI_KNOWLEDGE) AiLocalizedKeys.current() else emptyMap()
): AiFactMatch? {
    val tokens = tokenize(query)
    val queryTokens = informativeTokens(tokens)
    val normalized = normalizeCommand(query)
    if (queryTokens.isEmpty() && !isHan(normalized) || normalized.length < 2) return null

    val index = knowledgeIndexFor(facts, extraKeys)

    // 1) точный ключ
    for (factIndex in facts.indices) {
        val fact = facts[factIndex]
        for (key in index.keysOf(factIndex)) {
            if (normalizeCommand(key) == normalized) {
                return AiFactMatch(fact, 1.0, key)
            }
        }
    }

    // 2) иероглифический вопрос: «什么是光速» ищет по ключу «光速»
    if (isHan(normalized)) {
        for (factIndex in facts.indices) {
            val fact = facts[factIndex]
            val key = index.keysOf(factIndex).firstOrNull { queryMatchesKey(normalized, it) } ?: continue
            return AiFactMatch(fact, 1.0, key)
        }
    }

    // 3) иероглифы — по подстроке
    if (isHan(normalized)) {
        for (factIndex in facts.indices) {
            val key = index.hanKeyContains(factIndex, normalized) ?: continue
            return AiFactMatch(facts[factIndex], 0.9, key)
        }
    }

    // 4) взвешенное совпадение токенов с опечатками
    var best: AiFactMatch? = null
    var bestScore = 0.0
    for (factIndex in facts.indices) {
        for (keyIndex in index.keysOf(factIndex).indices) {
            val score = keyScore(queryTokens, keyIndex, factIndex, index)
            if (score > bestScore) {
                val keyTokens = index.tokenKeys[factIndex][keyIndex]
                val exactTokens = queryTokens.intersect(keyTokens).isNotEmpty()
                val confidence = if (exactTokens) keyConfidence(queryTokens, keyTokens, exact = false)
                else (score / 20.0).coerceIn(0.0, 0.5)
                bestScore = score
                best = AiFactMatch(facts[factIndex], confidence, index.keysOf(factIndex)[keyIndex])
            }
        }
    }
    return best
}

const val KNOWLEDGE_CONFIDENCE_THRESHOLD = 0.45

/** Совместимый вариант поиска: только сам факт. */
fun searchKnowledge(query: String, facts: List<AiFact> = AI_KNOWLEDGE): AiFact? = findKnowledge(query, facts)?.fact

/** Ответ базы знаний. Если факт не найден или уверенность низкая — null, тогда отвечает сеть или модель API. */
fun resolveKnowledge(
    query: String,
    facts: List<AiFact> = AI_KNOWLEDGE,
    detailed: Boolean = false
): Pair<String, Double>? {
    val match = findKnowledge(query, facts) ?: return null
    if (match.confidence < KNOWLEDGE_CONFIDENCE_THRESHOLD) return null
    val answer = if (detailed || asksForDetails(query)) match.fact.detailed ?: match.fact.answer else match.fact.answer
    return answer to match.confidence
}

/** Подробная версия факта: «расскажи подробнее» про уже найденную тему. */
fun detailedFact(query: String, facts: List<AiFact> = AI_KNOWLEDGE): Pair<String, Double>? {
    val match = findKnowledge(query, facts) ?: return null
    if (match.confidence < KNOWLEDGE_CONFIDENCE_THRESHOLD) return null
    return (match.fact.detailed ?: match.fact.answer) to match.confidence
}

const val KNOWLEDGE_UNCERTAIN_REPLY =
    "Не уверен, что правильно понял вопрос. Уточните, пожалуйста: например «что такое фотосинтез», «скорость света» или «кто ты». " +
        "Not sure I understood — try «speed of light», « кто такой Гагарин». 中文可以问「什么是光合作用」。"

fun asksForDetails(query: String): Boolean {
    val normalized = normalizeCommand(query)
    return listOf(
        "подробн", "подробнее", "детальн", "расскажи больше", "more details", "in detail",
        "详细", "толыграк", "mehr details", "ausführlich", "plus de détails", "en détail",
        "más detalles", "en detalle", "più dettagli", "in dettaglio", "mais detalhes",
        "em detalhe", "詳しく", "자세히", "daha fazla", "ayrıntılı", "szczegóły", "szczegółowo"
    ).any { normalized.contains(it) }
}
