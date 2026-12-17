package com.example.domain.model

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class TenseForm(
    val label: String,
    val form: String,
    val note: String = ""
)

@JsonClass(generateAdapter = true)
data class GrammarExample(
    val sentence: String,
    val translation: String,
    val grammarNote: String
)

enum class WordLanguage(val code: String) {
    INDONESIAN("ID"),
    ENGLISH("EN");

    companion object {
        fun fromCode(code: String): WordLanguage =
            if (code.equals("ID", ignoreCase = true)) INDONESIAN else ENGLISH
    }
}

enum class SearchDirection {
    ALL,
    ID_TO_EN,
    EN_TO_ID
}

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

data class DictionaryEntry(
    val id: Int,
    val word: String,
    val language: WordLanguage,
    val translation: String,
    val partOfSpeech: String,
    val ipa: String,
    val syllableSpelling: String,
    val letterSpelling: String,
    val explanation: String,
    val tenses: List<TenseForm>,
    val examples: List<GrammarExample>,
    val isBookmarked: Boolean,
    val bookmarkedAt: Long?
)

data class SearchResultItem(
    val entry: DictionaryEntry,
    val isEnToIdDisplay: Boolean,
    val displayPrimaryOverride: String? = null,
    val displaySecondaryOverride: String? = null,
    val targetSynonyms: List<String> = emptyList(),
    val sourceSynonyms: List<String> = emptyList()
) {
    val primaryText: String
        get() = displayPrimaryOverride ?: if (isEnToIdDisplay && entry.language == WordLanguage.INDONESIAN) {
            entry.translation
        } else if (!isEnToIdDisplay && entry.language == WordLanguage.ENGLISH) {
            entry.translation
        } else {
            entry.word
        }

    val secondaryText: String
        get() = displaySecondaryOverride ?: if (isEnToIdDisplay && entry.language == WordLanguage.INDONESIAN) {
            entry.word
        } else if (!isEnToIdDisplay && entry.language == WordLanguage.ENGLISH) {
            entry.word
        } else {
            entry.translation
        }

    val displayLanguage: WordLanguage
        get() = if (isEnToIdDisplay) WordLanguage.ENGLISH else WordLanguage.INDONESIAN
}

data class SearchHistoryItem(
    val entryId: Int,
    val word: String,
    val language: WordLanguage,
    val translation: String,
    val partOfSpeech: String,
    val searchedAt: Long
)
