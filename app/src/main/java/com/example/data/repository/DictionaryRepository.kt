package com.example.data.repository

import android.content.Context
import com.example.data.local.DictionaryDao
import com.example.data.local.DictionaryEntryEntity
import com.example.data.local.SearchHistoryEntity
import com.example.data.local.SeedDictionaryItem
import com.example.domain.model.DictionaryEntry
import com.example.domain.model.GrammarExample
import com.example.domain.model.SearchDirection
import com.example.domain.model.SearchHistoryItem
import com.example.domain.model.SearchResultItem
import com.example.domain.model.TenseForm
import com.example.domain.model.WordLanguage
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okio.buffer
import okio.source

class DictionaryRepository(
    private val context: Context,
    private val dao: DictionaryDao
) {
    private val moshi = Moshi.Builder().build()
    private val seedListAdapter = moshi.adapter<List<SeedDictionaryItem>>(
        Types.newParameterizedType(List::class.java, SeedDictionaryItem::class.java)
    )
    private val tensesAdapter = moshi.adapter<List<TenseForm>>(
        Types.newParameterizedType(List::class.java, TenseForm::class.java)
    )
    private val examplesAdapter = moshi.adapter<List<GrammarExample>>(
        Types.newParameterizedType(List::class.java, GrammarExample::class.java)
    )

    private val seedMutex = Mutex()

    @Volatile
    private var seeded = false

    suspend fun ensureSeeded() {
        if (seeded) return
        seedMutex.withLock {
            if (seeded) return
            withContext(Dispatchers.IO) {
                val prefs = context.getSharedPreferences(PREFS_SEED, Context.MODE_PRIVATE)
                val storedVersion = prefs.getInt(KEY_SEED_VERSION, 0)
                val existingCount = dao.getEntryCount()

                if (existingCount == 0 || storedVersion < CURRENT_SEED_VERSION) {
                    val bookmarkedByKey = dao.getBookmarkedEntries()
                        .associateBy { it.word.lowercase() to it.language }

                    val items = context.assets.open("dictionary_seed.json").source().buffer().use { buffered ->
                        seedListAdapter.fromJson(buffered).orEmpty()
                    }
                    val entities = items.map { item ->
                        val previousBookmark = bookmarkedByKey[item.word.lowercase() to item.language]
                        DictionaryEntryEntity(
                            id = item.id,
                            word = item.word,
                            language = item.language,
                            translation = item.translation,
                            partOfSpeech = item.partOfSpeech,
                            ipa = item.ipa,
                            syllableSpelling = item.syllableSpelling,
                            letterSpelling = item.letterSpelling,
                            explanation = item.explanation,
                            tensesJson = tensesAdapter.toJson(item.tenses),
                            examplesJson = examplesAdapter.toJson(item.examples),
                            isBookmarked = previousBookmark != null,
                            bookmarkedAt = previousBookmark?.bookmarkedAt
                        )
                    }
                    dao.replaceAllEntries(entities)
                    prefs.edit().putInt(KEY_SEED_VERSION, CURRENT_SEED_VERSION).apply()
                }
                seeded = true
            }
        }
    }

    fun searchResults(query: String, direction: SearchDirection): Flow<List<SearchResultItem>> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            return dao.getBrowseEntries().map { list ->
                list.map { entity ->
                    val entry = entity.toDomain()
                    SearchResultItem(
                        entry = entry,
                        isEnToIdDisplay = direction == SearchDirection.EN_TO_ID ||
                            (direction == SearchDirection.ALL && entry.language == WordLanguage.ENGLISH)
                    )
                }
            }
        }

        val q = trimmed.lowercase()
        val isSingleWordQuery = !q.contains(' ')

        return dao.searchEntries(trimmed, direction.name).map { entities ->
            val domainEntries = entities.map { it.toDomain() }

            val candidatePairs = domainEntries.map { entry ->
                val isEnToId = when (direction) {
                    SearchDirection.ID_TO_EN -> false
                    SearchDirection.EN_TO_ID -> true
                    SearchDirection.ALL -> detectEnglishQueryMatch(entry, trimmed)
                }
                entry to isEnToId
            }

            if (isSingleWordQuery) {
                val exactItems = candidatePairs.mapNotNull { (entry, isEnToId) ->
                    if (!isEnToId) {
                        if (entry.word.equals(q, ignoreCase = true)) {
                            Triple(entry, false, 0)
                        } else {
                            null
                        }
                    } else {
                        val glosses = parseGlosses(entry.translation)
                        val exactGlossIdx = glosses.indexOfFirst {
                            stripLeadingTo(it).equals(q, ignoreCase = true)
                        }
                        val matchesVerbForm = entry.tenses.any { tense ->
                            tense.label.startsWith("Verb ") &&
                                tense.form.lowercase().split('/').any { it.trim() == q }
                        }
                        when {
                            exactGlossIdx >= 0 -> Triple(entry, true, exactGlossIdx)
                            matchesVerbForm -> Triple(entry, true, 0)
                            else -> null
                        }
                    }
                }

                if (exactItems.isNotEmpty()) {
                    val lexicalExact = exactItems.filter { isLexicalEntry(it.first) }
                    val pool = lexicalExact.ifEmpty { exactItems }

                    val enPool = pool.filter { it.second }
                    val idPool = pool.filter { !it.second }

                    val consolidated = mutableListOf<Pair<Int, SearchResultItem>>()

                    // Consolidate EN -> ID exact matches by (query, POS) so searching "ready" gives 1 crisp word with ID translation + synonyms
                    if (enPool.isNotEmpty()) {
                        val sortedEn = enPool.sortedWith(
                            compareBy<Triple<DictionaryEntry, Boolean, Int>> {
                                richnessScore(it.first, it.third)
                            }.thenBy { it.first.id }
                        )
                        val byPos = sortedEn.groupBy { it.first.partOfSpeech.lowercase() }
                        byPos.values.forEach { group ->
                            val primary = group.first().first
                            val primaryScore = richnessScore(primary, group.first().third)
                            val idSynonyms = group.drop(1)
                                .map { it.first.word }
                                .filter { !it.equals(primary.word, ignoreCase = true) }
                                .distinct()
                            val enSynonyms = parseGlosses(primary.translation)
                                .map { stripLeadingTo(it) }
                                .filter { it.isNotBlank() && !it.equals(q, ignoreCase = true) }
                                .distinct()
                            val matchedDisplayWord = parseGlosses(primary.translation)
                                .map { stripLeadingTo(it) }
                                .firstOrNull { it.equals(q, ignoreCase = true) }
                                ?: trimmed.lowercase()

                            consolidated.add(
                                primaryScore to SearchResultItem(
                                    entry = primary,
                                    isEnToIdDisplay = true,
                                    displayPrimaryOverride = matchedDisplayWord,
                                    displaySecondaryOverride = primary.word,
                                    targetSynonyms = idSynonyms,
                                    sourceSynonyms = enSynonyms
                                )
                            )
                        }
                    }

                    // Consolidate ID -> EN exact matches by (word, POS) and enrich with English + Indonesian synonyms
                    if (idPool.isNotEmpty()) {
                        val sortedId = idPool.sortedWith(
                            compareBy<Triple<DictionaryEntry, Boolean, Int>> {
                                richnessScore(it.first, 0)
                            }.thenBy { it.first.id }
                        )
                        val seenIdPos = mutableSetOf<String>()
                        for ((entry, _, _) in sortedId) {
                            val key = "${entry.word.lowercase()}|${entry.partOfSpeech.lowercase()}"
                            if (!seenIdPos.add(key)) continue

                            val glosses = parseGlosses(entry.translation)
                            val primaryEn = glosses.firstOrNull() ?: entry.translation
                            val primaryEnClean = stripLeadingTo(primaryEn)
                            val enSynonyms = glosses.drop(1)
                                .map { stripLeadingTo(it) }
                                .filter { it.isNotBlank() && !it.equals(primaryEnClean, ignoreCase = true) }
                                .distinct()
                            val idSynonyms = findIndonesianSynonyms(entry, primaryEnClean)

                            consolidated.add(
                                richnessScore(entry, 0) to SearchResultItem(
                                    entry = entry,
                                    isEnToIdDisplay = false,
                                    displayPrimaryOverride = entry.word,
                                    displaySecondaryOverride = primaryEn,
                                    targetSynonyms = enSynonyms,
                                    sourceSynonyms = idSynonyms
                                )
                            )
                        }
                    }

                    return@map consolidated
                        .sortedBy { it.first }
                        .map { it.second }
                }
            }

            // Prefix / partial query fallback (while user is still typing)
            candidatePairs.map { (entry, isEnToId) ->
                val glosses = parseGlosses(entry.translation)
                val primary = if (isEnToId && entry.language == WordLanguage.INDONESIAN) {
                    glosses.firstOrNull { stripLeadingTo(it).contains(q, ignoreCase = true) }
                        ?.let { stripLeadingTo(it) }
                        ?: glosses.firstOrNull()?.let { stripLeadingTo(it) }
                        ?: entry.translation
                } else {
                    entry.word
                }
                val secondary = if (isEnToId && entry.language == WordLanguage.INDONESIAN) {
                    entry.word
                } else {
                    glosses.firstOrNull() ?: entry.translation
                }
                val extraGlosses = glosses.drop(1)
                    .map { stripLeadingTo(it) }
                    .filter { it.isNotBlank() && !it.equals(stripLeadingTo(primary), ignoreCase = true) }
                    .distinct()
                SearchResultItem(
                    entry = entry,
                    isEnToIdDisplay = isEnToId,
                    displayPrimaryOverride = primary,
                    displaySecondaryOverride = secondary,
                    targetSynonyms = if (!isEnToId) extraGlosses else emptyList(),
                    sourceSynonyms = if (isEnToId) extraGlosses else emptyList()
                )
            }.sortedBy { item ->
                val primary = item.primaryText.lowercase()
                val matchesVerbForm = item.entry.tenses.any { tense ->
                    tense.label.startsWith("Verb ") &&
                        tense.form.lowercase().split('/').any { it.trim() == q || it.trim().startsWith("$q ") }
                }
                when {
                    primary == q || primary == "to $q" -> 0
                    matchesVerbForm -> 1
                    primary.startsWith("$q;") || primary.startsWith("to $q;") -> 2
                    primary.startsWith(q) -> 3
                    primary.split(';', ',', ' ').any { it.trim() == q } -> 4
                    else -> 5
                }
            }
        }.flowOn(Dispatchers.IO)
    }

    suspend fun getSynonymsForEntry(
        entry: DictionaryEntry,
        isEnToIdDisplay: Boolean,
        preferredEnglishWord: String? = null
    ): Pair<List<String>, List<String>> = withContext(Dispatchers.IO) {
        val glosses = parseGlosses(entry.translation)
        val anchorEn = preferredEnglishWord
            ?.takeIf { it.isNotBlank() }
            ?: glosses.firstOrNull()?.let { stripLeadingTo(it) }
            ?: ""
        val enSynonyms = glosses
            .map { stripLeadingTo(it) }
            .filter { it.isNotBlank() && !it.equals(anchorEn, ignoreCase = true) }
            .distinct()
        val idSynonyms = if (anchorEn.isNotBlank()) {
            findIndonesianSynonyms(entry, anchorEn)
        } else {
            emptyList()
        }
        if (isEnToIdDisplay) {
            idSynonyms to enSynonyms
        } else {
            enSynonyms to idSynonyms
        }
    }

    private suspend fun findIndonesianSynonyms(
        entry: DictionaryEntry,
        englishAnchor: String
    ): List<String> {
        val anchorLower = englishAnchor.lowercase()
        if (anchorLower.length < 2) return emptyList()
        val candidates = dao.findEntriesByEnglishGloss(anchorLower)
        return candidates.asSequence()
            .map { it.toDomain() }
            .filter { candidate ->
                !candidate.word.equals(entry.word, ignoreCase = true) &&
                    candidate.partOfSpeech.equals(entry.partOfSpeech, ignoreCase = true) &&
                    isLexicalEntry(candidate)
            }
            .mapNotNull { candidate ->
                val idx = parseGlosses(candidate.translation).indexOfFirst {
                    stripLeadingTo(it).equals(anchorLower, ignoreCase = true)
                }
                if (idx >= 0) candidate to idx else null
            }
            .sortedBy { (candidate, idx) -> richnessScore(candidate, idx) }
            .map { (candidate, _) -> candidate.word }
            .distinct()
            .take(5)
            .toList()
    }

    private fun parseGlosses(translation: String): List<String> =
        translation.split(';', ',')
            .map { it.trim() }
            .filter { it.isNotBlank() }

    private fun stripLeadingTo(gloss: String): String {
        val trimmed = gloss.trim()
        return if (trimmed.startsWith("to ", ignoreCase = true)) {
            trimmed.drop(3).trim()
        } else {
            trimmed
        }
    }

    private fun isMetaOrSentenceGloss(entry: DictionaryEntry): Boolean {
        val trans = entry.translation.trim()
        val lower = trans.lowercase()
        val metaPrefixes = listOf(
            "syllabic abbreviation",
            "initialism of",
            "abbreviation of",
            "acronym of",
            "alternative ",
            "used as ",
            "active of ",
            "passive of ",
            "imperative",
            "syncopic form",
            "apocopic form",
            "prokem form",
            "basic form of",
            "synonym of"
        )
        if (metaPrefixes.any { lower.startsWith(it) }) return true
        val firstGloss = parseGlosses(trans).firstOrNull().orEmpty()
        return firstGloss.split(' ').count { it.isNotBlank() } > 5
    }

    private fun isLexicalEntry(entry: DictionaryEntry): Boolean = !isMetaOrSentenceGloss(entry)

    private fun richnessScore(entry: DictionaryEntry, matchedGlossIndex: Int): Int {
        var score = matchedGlossIndex * 50
        if (isMetaOrSentenceGloss(entry)) score += 1000
        if (entry.examples.any { it.sentence.trim().contains(' ') }) score -= 40
        score -= entry.examples.size.coerceAtMost(5) * 8
        score -= entry.tenses.size.coerceAtMost(6) * 4
        if (entry.tenses.any {
                it.label.contains("Colloquial", ignoreCase = true) ||
                    it.label.contains("Archaic", ignoreCase = true) ||
                    it.label.contains("Dialectal", ignoreCase = true)
            }
        ) {
            score += 30
        }
        score += entry.word.length
        return score
    }

    private fun detectEnglishQueryMatch(entry: DictionaryEntry, query: String): Boolean {
        val q = query.lowercase()
        val idSide = if (entry.language == WordLanguage.INDONESIAN) entry.word.lowercase() else entry.translation.lowercase()
        val enSide = if (entry.language == WordLanguage.INDONESIAN) entry.translation.lowercase() else entry.word.lowercase()

        val idExact = idSide == q
        val enVerbExact = entry.tenses.any { tense ->
            tense.label.startsWith("Verb ") &&
                tense.form.lowercase().split('/').any { it.trim() == q || it.trim().startsWith("$q ") }
        }
        val enExact = enSide == q || enSide == "to $q" || enSide.split(';', ',').any { it.trim() == q || it.trim() == "to $q" } || enVerbExact

        if (idExact && !enExact) return false
        if (enExact && !idExact) return true

        val idMatches = idSide.contains(q)
        val enMatches = enSide.contains(q) || enVerbExact

        return when {
            enMatches && !idMatches -> true
            idMatches && !enMatches -> false
            idSide.startsWith(q) -> false
            else -> entry.language == WordLanguage.ENGLISH
        }
    }

    fun observeEntryById(id: Int): Flow<DictionaryEntry?> {
        return dao.observeEntryById(id).map { it?.toDomain() }
    }

    fun observeBookmarks(): Flow<List<DictionaryEntry>> {
        return dao.observeBookmarks().map { list -> list.map { it.toDomain() } }
    }

    fun observeSearchHistory(): Flow<List<SearchHistoryItem>> {
        return dao.observeSearchHistory().map { list ->
            list.map {
                SearchHistoryItem(
                    entryId = it.entryId,
                    word = it.word,
                    language = WordLanguage.fromCode(it.language),
                    translation = it.translation,
                    partOfSpeech = it.partOfSpeech,
                    searchedAt = it.searchedAt
                )
            }
        }
    }

    suspend fun toggleBookmark(entryId: Int) {
        withContext(Dispatchers.IO) {
            val current = dao.getEntryById(entryId) ?: return@withContext
            val nextState = !current.isBookmarked
            val timestamp = if (nextState) System.currentTimeMillis() else null
            dao.updateBookmark(entryId, nextState, timestamp)
        }
    }

    suspend fun recordSearchHistory(entry: DictionaryEntry) {
        withContext(Dispatchers.IO) {
            dao.upsertSearchHistory(
                SearchHistoryEntity(
                    entryId = entry.id,
                    word = entry.word,
                    language = entry.language.code,
                    translation = entry.translation,
                    partOfSpeech = entry.partOfSpeech,
                    searchedAt = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun removeHistoryItem(entryId: Int) {
        withContext(Dispatchers.IO) {
            dao.deleteSearchHistoryItem(entryId)
        }
    }

    suspend fun clearSearchHistory() {
        withContext(Dispatchers.IO) {
            dao.clearSearchHistory()
        }
    }

    private fun DictionaryEntryEntity.toDomain(): DictionaryEntry {
        val parsedTenses = runCatching { tensesAdapter.fromJson(tensesJson) }.getOrNull().orEmpty()
        val parsedExamples = runCatching { examplesAdapter.fromJson(examplesJson) }.getOrNull().orEmpty()
        return DictionaryEntry(
            id = id,
            word = word,
            language = WordLanguage.fromCode(language),
            translation = translation,
            partOfSpeech = partOfSpeech,
            ipa = ipa,
            syllableSpelling = syllableSpelling,
            letterSpelling = letterSpelling,
            explanation = explanation,
            tenses = parsedTenses,
            examples = parsedExamples,
            isBookmarked = isBookmarked,
            bookmarkedAt = bookmarkedAt
        )
    }

    private companion object {
        const val PREFS_SEED = "kamusku_seed_prefs"
        const val KEY_SEED_VERSION = "seed_version"
        const val CURRENT_SEED_VERSION = 4
    }
}
