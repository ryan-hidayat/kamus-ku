package com.example.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.audio.PronunciationPlayer
import com.example.data.local.KamusDatabase
import com.example.data.preferences.ThemePreferencesRepository
import com.example.data.repository.DictionaryRepository
import com.example.domain.model.DictionaryEntry
import com.example.domain.model.SearchDirection
import com.example.domain.model.SearchHistoryItem
import com.example.domain.model.SearchResultItem
import com.example.domain.model.ThemeMode
import com.example.domain.model.WordLanguage
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class DictionaryViewModel(
    private val repository: DictionaryRepository,
    private val themePreferences: ThemePreferencesRepository,
    private val pronunciationPlayer: PronunciationPlayer
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _searchDirection = MutableStateFlow(SearchDirection.ALL)
    val searchDirection: StateFlow<SearchDirection> = _searchDirection.asStateFlow()

    private val _isSeeded = MutableStateFlow(false)
    val isSeeded: StateFlow<Boolean> = _isSeeded.asStateFlow()

    private val _playIntroGlow = MutableStateFlow(true)
    val playIntroGlow: StateFlow<Boolean> = _playIntroGlow.asStateFlow()

    fun onIntroGlowFinished() {
        _playIntroGlow.value = false
    }

    val themeMode: StateFlow<ThemeMode> = themePreferences.themeMode.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ThemeMode.SYSTEM
    )

    val searchResults: StateFlow<List<SearchResultItem>> = combine(
        _searchQuery,
        _searchDirection
    ) { query, direction -> query to direction }
        .flatMapLatest { (query, direction) ->
            repository.searchResults(query, direction)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val recentHistory: StateFlow<List<SearchHistoryItem>> = repository.observeSearchHistory()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val bookmarks: StateFlow<List<DictionaryEntry>> = repository.observeBookmarks()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val activeSpeechId: StateFlow<String?> = pronunciationPlayer.activeSpeechId
    val ttsMessages: SharedFlow<String> = pronunciationPlayer.messages

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            _isSeeded.value = true
        }
    }

    fun onQueryChange(query: String) {
        _searchQuery.value = query
    }

    fun onDirectionChange(direction: SearchDirection) {
        _searchDirection.value = direction
    }

    fun cycleThemeMode() {
        val next = when (themeMode.value) {
            ThemeMode.SYSTEM -> ThemeMode.LIGHT
            ThemeMode.LIGHT -> ThemeMode.DARK
            ThemeMode.DARK -> ThemeMode.SYSTEM
        }
        viewModelScope.launch {
            themePreferences.setThemeMode(next)
        }
    }

    fun observeEntry(entryId: Int): Flow<DictionaryEntry?> = repository.observeEntryById(entryId)

    suspend fun getSynonyms(
        entry: DictionaryEntry,
        isEnToIdDisplay: Boolean,
        preferredEnglishWord: String? = null
    ): Pair<List<String>, List<String>> =
        repository.getSynonymsForEntry(entry, isEnToIdDisplay, preferredEnglishWord)

    fun onEntryOpened(entry: DictionaryEntry) {
        viewModelScope.launch {
            repository.recordSearchHistory(entry)
        }
    }

    fun toggleBookmark(entryId: Int) {
        viewModelScope.launch {
            repository.toggleBookmark(entryId)
        }
    }

    fun removeHistoryItem(entryId: Int) {
        viewModelScope.launch {
            repository.removeHistoryItem(entryId)
        }
    }

    fun clearSearchHistory() {
        viewModelScope.launch {
            repository.clearSearchHistory()
        }
    }

    fun speak(speechId: String, text: String, language: WordLanguage) {
        pronunciationPlayer.speak(speechId, text, language)
    }

    fun stopSpeaking() {
        pronunciationPlayer.stop()
    }

    override fun onCleared() {
        super.onCleared()
        pronunciationPlayer.release()
    }

    class Factory(private val context: Context) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val appContext = context.applicationContext
            val db = KamusDatabase.getInstance(appContext)
            val repository = DictionaryRepository(appContext, db.dictionaryDao())
            val themePrefs = ThemePreferencesRepository(appContext)
            val player = PronunciationPlayer(appContext)
            return DictionaryViewModel(repository, themePrefs, player) as T
        }
    }
}
