package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.domain.model.GrammarExample
import com.example.domain.model.TenseForm
import com.squareup.moshi.JsonClass

@Entity(
    tableName = "dictionary_entries",
    indices = [
        Index(value = ["word"]),
        Index(value = ["translation"]),
        Index(value = ["language"])
    ]
)
data class DictionaryEntryEntity(
    @PrimaryKey val id: Int,
    val word: String,
    val language: String,
    val translation: String,
    val partOfSpeech: String,
    val ipa: String,
    val syllableSpelling: String,
    val letterSpelling: String,
    val explanation: String,
    val tensesJson: String,
    val examplesJson: String,
    val isBookmarked: Boolean = false,
    val bookmarkedAt: Long? = null
)

@Entity(tableName = "search_history")
data class SearchHistoryEntity(
    @PrimaryKey val entryId: Int,
    val word: String,
    val language: String,
    val translation: String,
    val partOfSpeech: String,
    val searchedAt: Long
)

@JsonClass(generateAdapter = true)
data class SeedDictionaryItem(
    val id: Int,
    val word: String,
    val language: String,
    val translation: String,
    val partOfSpeech: String,
    val ipa: String,
    val syllableSpelling: String,
    val letterSpelling: String,
    val explanation: String,
    val tenses: List<TenseForm>,
    val examples: List<GrammarExample>
)
