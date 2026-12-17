package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface DictionaryDao {

    @Query("SELECT COUNT(*) FROM dictionary_entries")
    suspend fun getEntryCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entries: List<DictionaryEntryEntity>)

    @Query("DELETE FROM dictionary_entries")
    suspend fun clearAllEntries()

    @Transaction
    suspend fun replaceAllEntries(entries: List<DictionaryEntryEntity>) {
        clearAllEntries()
        entries.chunked(500).forEach { batch ->
            insertAll(batch)
        }
    }

    @Query(
        """
        SELECT * FROM dictionary_entries
        WHERE (
          :direction = 'ALL' AND (
            LOWER(word) LIKE '%' || LOWER(:query) || '%'
            OR LOWER(translation) LIKE '%' || LOWER(:query) || '%'
            OR LOWER(tensesJson) LIKE '%"form":"' || LOWER(:query) || '"%'
            OR LOWER(tensesJson) LIKE '%"form":"' || LOWER(:query) || ' %'
            OR LOWER(tensesJson) LIKE '%"form":"% / ' || LOWER(:query) || '"%'
            OR LOWER(tensesJson) LIKE '%"label":"' || LOWER(:query) || '"%'
          )
        ) OR (
          :direction = 'ID_TO_EN' AND (
            (language = 'ID' AND LOWER(word) LIKE '%' || LOWER(:query) || '%')
            OR (language = 'EN' AND LOWER(translation) LIKE '%' || LOWER(:query) || '%')
            OR LOWER(tensesJson) LIKE '%"form":"' || LOWER(:query) || '"%'
            OR LOWER(tensesJson) LIKE '%"label":"' || LOWER(:query) || '"%'
          )
        ) OR (
          :direction = 'EN_TO_ID' AND (
            (language = 'EN' AND LOWER(word) LIKE '%' || LOWER(:query) || '%')
            OR (language = 'ID' AND LOWER(translation) LIKE '%' || LOWER(:query) || '%')
            OR (language = 'ID' AND (
              LOWER(tensesJson) LIKE '%"form":"' || LOWER(:query) || '"%'
              OR LOWER(tensesJson) LIKE '%"form":"' || LOWER(:query) || ' %'
              OR LOWER(tensesJson) LIKE '%"form":"% / ' || LOWER(:query) || '"%'
              OR LOWER(tensesJson) LIKE '%"label":"' || LOWER(:query) || '"%'
            ))
          )
        )
        ORDER BY
          CASE
            WHEN :direction != 'EN_TO_ID' AND LOWER(word) = LOWER(:query) THEN 0
            WHEN LOWER(translation) = LOWER(:query) THEN 1
            WHEN LOWER(translation) = 'to ' || LOWER(:query) THEN 1
            WHEN LOWER(tensesJson) LIKE '%"form":"' || LOWER(:query) || '"%' THEN 2
            WHEN LOWER(tensesJson) LIKE '%"form":"' || LOWER(:query) || ' / %' THEN 2
            WHEN LOWER(tensesJson) LIKE '%"form":"% / ' || LOWER(:query) || '"%' THEN 2
            WHEN LOWER(translation) LIKE LOWER(:query) || ',%' THEN 2
            WHEN LOWER(translation) LIKE LOWER(:query) || ';%' THEN 2
            WHEN LOWER(translation) LIKE 'to ' || LOWER(:query) || ',%' THEN 2
            WHEN LOWER(translation) LIKE 'to ' || LOWER(:query) || ';%' THEN 2
            WHEN LOWER(translation) LIKE '%, ' || LOWER(:query) THEN 2
            WHEN LOWER(translation) LIKE '%; ' || LOWER(:query) THEN 2
            WHEN LOWER(translation) LIKE '%, ' || LOWER(:query) || ',%' THEN 2
            WHEN LOWER(translation) LIKE '%; ' || LOWER(:query) || ';%' THEN 2
            WHEN LOWER(translation) LIKE '%, to ' || LOWER(:query) THEN 2
            WHEN LOWER(translation) LIKE '%, to ' || LOWER(:query) || ',%' THEN 2
            WHEN :direction != 'EN_TO_ID' AND LOWER(word) LIKE LOWER(:query) || '%' THEN 3
            WHEN LOWER(tensesJson) LIKE '%"form":"' || LOWER(:query) || ' %' THEN 3
            WHEN LOWER(translation) LIKE LOWER(:query) || ' %' THEN 4
            WHEN LOWER(translation) LIKE '%, ' || LOWER(:query) || '%' THEN 4
            WHEN LOWER(translation) LIKE '%; ' || LOWER(:query) || '%' THEN 4
            WHEN LOWER(translation) LIKE LOWER(:query) || '%' THEN 5
            ELSE 6
          END,
          LENGTH(translation) ASC,
          LENGTH(word) ASC,
          word ASC
        LIMIT 80
        """
    )
    fun searchEntries(query: String, direction: String): Flow<List<DictionaryEntryEntity>>

    @Query(
        """
        SELECT * FROM dictionary_entries
        WHERE LOWER(translation) LIKE '%' || LOWER(:gloss) || '%'
        ORDER BY LENGTH(translation) ASC, word ASC
        LIMIT 40
        """
    )
    suspend fun findEntriesByEnglishGloss(gloss: String): List<DictionaryEntryEntity>

    @Query(
        """
        SELECT * FROM dictionary_entries
        ORDER BY word ASC
        LIMIT 30
        """
    )
    fun getBrowseEntries(): Flow<List<DictionaryEntryEntity>>

    @Query("SELECT * FROM dictionary_entries WHERE id = :id LIMIT 1")
    fun observeEntryById(id: Int): Flow<DictionaryEntryEntity?>

    @Query("SELECT * FROM dictionary_entries WHERE id = :id LIMIT 1")
    suspend fun getEntryById(id: Int): DictionaryEntryEntity?

    @Query("SELECT * FROM dictionary_entries WHERE isBookmarked = 1 ORDER BY bookmarkedAt DESC, word ASC")
    fun observeBookmarks(): Flow<List<DictionaryEntryEntity>>

    @Query("SELECT * FROM dictionary_entries WHERE isBookmarked = 1")
    suspend fun getBookmarkedEntries(): List<DictionaryEntryEntity>

    @Query("UPDATE dictionary_entries SET isBookmarked = :bookmarked, bookmarkedAt = :bookmarkedAt WHERE id = :id")
    suspend fun updateBookmark(id: Int, bookmarked: Boolean, bookmarkedAt: Long?)

    @Query("SELECT * FROM search_history ORDER BY searchedAt DESC LIMIT 20")
    fun observeSearchHistory(): Flow<List<SearchHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSearchHistory(item: SearchHistoryEntity)

    @Query("DELETE FROM search_history WHERE entryId = :entryId")
    suspend fun deleteSearchHistoryItem(entryId: Int)

    @Query("DELETE FROM search_history")
    suspend fun clearSearchHistory()
}
