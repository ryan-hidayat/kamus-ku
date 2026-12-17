package com.example

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.domain.model.ThemeMode
import com.example.ui.DictionaryViewModel
import com.example.ui.screens.BookmarksScreen
import com.example.ui.screens.EntryDetailScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.theme.KamusKuTheme

const val ROUTE_SEARCH = "search"
const val ROUTE_ENTRY_DETAIL = "entry_detail/{entryId}?reverse={reverse}&focus={focus}"
const val ROUTE_BOOKMARKS = "bookmarks"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: DictionaryViewModel = viewModel(
                factory = DictionaryViewModel.Factory(applicationContext)
            )
            val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val isDark = when (themeMode) {
                ThemeMode.SYSTEM -> systemDark
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            DisposableEffect(isDark) {
                val transparent = Color.Transparent.toArgb()
                enableEdgeToEdge(
                    statusBarStyle = if (isDark) {
                        SystemBarStyle.dark(transparent)
                    } else {
                        SystemBarStyle.light(transparent, transparent)
                    },
                    navigationBarStyle = if (isDark) {
                        SystemBarStyle.dark(transparent)
                    } else {
                        SystemBarStyle.light(transparent, transparent)
                    }
                )
                onDispose {}
            }

            KamusKuTheme(darkTheme = isDark) {
                KamusKuApp(viewModel = viewModel, themeMode = themeMode)
            }
        }
    }
}

@Composable
fun KamusKuApp(
    viewModel: DictionaryViewModel,
    themeMode: ThemeMode
) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val query by viewModel.searchQuery.collectAsStateWithLifecycle()
    val direction by viewModel.searchDirection.collectAsStateWithLifecycle()
    val results by viewModel.searchResults.collectAsStateWithLifecycle()
    val recentHistory by viewModel.recentHistory.collectAsStateWithLifecycle()
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
    val activeSpeechId by viewModel.activeSpeechId.collectAsStateWithLifecycle()
    val playIntroGlow by viewModel.playIntroGlow.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        viewModel.ttsMessages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { _ ->
        NavHost(
            navController = navController,
            startDestination = ROUTE_SEARCH,
            modifier = Modifier.fillMaxSize(),
            enterTransition = {
                slideInHorizontally(
                    initialOffsetX = { it / 8 },
                    animationSpec = tween(220)
                ) + fadeIn(animationSpec = tween(220))
            },
            exitTransition = {
                fadeOut(animationSpec = tween(160))
            },
            popEnterTransition = {
                fadeIn(animationSpec = tween(200))
            },
            popExitTransition = {
                slideOutHorizontally(
                    targetOffsetX = { it / 8 },
                    animationSpec = tween(200)
                ) + fadeOut(animationSpec = tween(180))
            }
        ) {
            composable(route = ROUTE_SEARCH) {
                SearchScreen(
                    query = query,
                    direction = direction,
                    results = results,
                    recentHistory = recentHistory,
                    bookmarkCount = bookmarks.size,
                    themeMode = themeMode,
                    activeSpeechId = activeSpeechId,
                    playIntroGlow = playIntroGlow,
                    onIntroGlowFinished = viewModel::onIntroGlowFinished,
                    onQueryChange = viewModel::onQueryChange,
                    onDirectionChange = viewModel::onDirectionChange,
                    onEntryClick = { item ->
                        viewModel.onEntryOpened(item.entry)
                        val focus = Uri.encode(item.primaryText)
                        navController.navigate("entry_detail/${item.entry.id}?reverse=${item.isEnToIdDisplay}&focus=$focus")
                    },
                    onHistoryItemClick = { entryId ->
                        navController.navigate("entry_detail/$entryId?reverse=false")
                    },
                    onRemoveHistoryItem = viewModel::removeHistoryItem,
                    onClearHistory = viewModel::clearSearchHistory,
                    onSpeakWord = viewModel::speak,
                    onBookmarksClick = {
                        navController.navigate(ROUTE_BOOKMARKS)
                    },
                    onToggleTheme = viewModel::cycleThemeMode
                )
            }

            composable(
                route = ROUTE_ENTRY_DETAIL,
                arguments = listOf(
                    navArgument("entryId") { type = NavType.IntType },
                    navArgument("reverse") {
                        type = NavType.BoolType
                        defaultValue = false
                    },
                    navArgument("focus") {
                        type = NavType.StringType
                        defaultValue = ""
                    }
                )
            ) { backStackEntry ->
                val entryId = backStackEntry.arguments?.getInt("entryId") ?: -1
                val reverse = backStackEntry.arguments?.getBoolean("reverse") ?: false
                val focus = backStackEntry.arguments?.getString("focus").orEmpty()
                val entry by viewModel.observeEntry(entryId)
                    .collectAsStateWithLifecycle(initialValue = null)
                val synonymsPair by produceState(
                    initialValue = emptyList<String>() to emptyList<String>(),
                    key1 = entry,
                    key2 = reverse,
                    key3 = focus
                ) {
                    val current = entry
                    value = if (current != null) {
                        viewModel.getSynonyms(
                            entry = current,
                            isEnToIdDisplay = reverse || current.language == com.example.domain.model.WordLanguage.ENGLISH,
                            preferredEnglishWord = if (reverse) focus else null
                        )
                    } else {
                        emptyList<String>() to emptyList()
                    }
                }
                EntryDetailScreen(
                    entry = entry,
                    reverseToEnId = reverse,
                    focusWord = focus.ifBlank { null },
                    targetSynonyms = synonymsPair.first,
                    sourceSynonyms = synonymsPair.second,
                    activeSpeechId = activeSpeechId,
                    onBack = {
                        viewModel.stopSpeaking()
                        navController.popBackStack()
                    },
                    onToggleBookmark = viewModel::toggleBookmark,
                    onSpeak = viewModel::speak
                )
            }

            composable(route = ROUTE_BOOKMARKS) {
                BookmarksScreen(
                    bookmarks = bookmarks,
                    activeSpeechId = activeSpeechId,
                    onBack = {
                        viewModel.stopSpeaking()
                        navController.popBackStack()
                    },
                    onEntryClick = { entry ->
                        viewModel.onEntryOpened(entry)
                        navController.navigate("entry_detail/${entry.id}?reverse=false")
                    },
                    onRemoveBookmark = viewModel::toggleBookmark,
                    onSpeakWord = viewModel::speak
                )
            }
        }
    }
}
