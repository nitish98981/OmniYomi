package com.omniyomi.app.ui

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.omniyomi.app.data.LibraryStore
import com.omniyomi.app.model.MediaItemEntry
import com.omniyomi.app.source.ExtensionStore
import com.omniyomi.app.source.MediaDownloadHelper
import com.omniyomi.app.ui.screens.BrowseScreen
import com.omniyomi.app.ui.screens.ComicReaderScreen
import com.omniyomi.app.ui.screens.DetailScreen
import com.omniyomi.app.ui.screens.HistoryScreen
import com.omniyomi.app.ui.screens.LibraryScreen
import com.omniyomi.app.ui.screens.MoreScreen
import com.omniyomi.app.ui.screens.NovelReaderScreen
import com.omniyomi.app.ui.screens.VideoPlayerScreen

private sealed interface AppOverlay {
    data object None : AppOverlay
    data class Detail(val item: MediaItemEntry) : AppOverlay
    data class VideoPlayer(val item: MediaItemEntry, val playUrl: String) : AppOverlay
    data class ComicReader(val item: MediaItemEntry) : AppOverlay
    data class NovelReader(val item: MediaItemEntry, val readUrl: String) : AppOverlay
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OmniYomiApp() {
    val context = LocalContext.current
    val store = remember { LibraryStore(context) }
    val extensionStore = remember { ExtensionStore(context) }

    var selectedBottomTab by remember { mutableIntStateOf(1) } // Default to Browse
    var library by remember { mutableStateOf(store.getLibrary()) }
    var history by remember { mutableStateOf(store.getHistory()) }
    var defaultReaderMode by remember { mutableStateOf(store.getDefaultReaderMode()) }
    var customExtensions by remember { mutableStateOf(extensionStore.getExtensions()) }
    var overlay by remember { mutableStateOf<AppOverlay>(AppOverlay.None) }

    var requestedCategory by remember { mutableStateOf<String?>(null) }
    var requestedQuery by remember { mutableStateOf<String?>(null) }

    fun recordAndPlayVideo(item: MediaItemEntry) {
        history = store.addHistory(item)
        val offlineFile = MediaDownloadHelper.getDownloadedFile(context, item.id)
        val finalUrl = if (offlineFile != null && offlineFile.name.endsWith(".mp4")) {
            Uri.fromFile(offlineFile).toString()
        } else {
            item.streamUrl
        }
        overlay = AppOverlay.VideoPlayer(item, finalUrl)
    }

    fun recordAndReadComic(item: MediaItemEntry) {
        history = store.addHistory(item)
        overlay = AppOverlay.ComicReader(item)
    }

    fun recordAndReadNovel(item: MediaItemEntry) {
        history = store.addHistory(item)
        val offlineFile = MediaDownloadHelper.getDownloadedFile(context, item.id)
        val finalUrl = if (offlineFile != null && offlineFile.name.endsWith(".txt")) {
            Uri.fromFile(offlineFile).toString()
        } else {
            item.textUrl
        }
        overlay = AppOverlay.NovelReader(item, finalUrl)
    }

    BackHandler(enabled = overlay !is AppOverlay.None) {
        overlay = when (val current = overlay) {
            is AppOverlay.VideoPlayer -> if (current.item.isLocal) AppOverlay.None else AppOverlay.Detail(current.item)
            is AppOverlay.ComicReader -> if (current.item.isLocal) AppOverlay.None else AppOverlay.Detail(current.item)
            is AppOverlay.NovelReader -> if (current.item.isLocal) AppOverlay.None else AppOverlay.Detail(current.item)
            else -> AppOverlay.None
        }
    }

    when (val active = overlay) {
        is AppOverlay.VideoPlayer -> {
            VideoPlayerScreen(
                title = active.item.title,
                videoUrl = active.playUrl,
                onBack = {
                    overlay = if (active.item.isLocal) AppOverlay.None else AppOverlay.Detail(active.item)
                }
            )
            return
        }
        is AppOverlay.ComicReader -> {
            ComicReaderScreen(
                title = active.item.title,
                pages = active.item.comicPages,
                initialMode = defaultReaderMode,
                onBack = {
                    overlay = if (active.item.isLocal) AppOverlay.None else AppOverlay.Detail(active.item)
                }
            )
            return
        }
        is AppOverlay.NovelReader -> {
            NovelReaderScreen(
                title = active.item.title,
                textUrl = active.readUrl,
                onBack = {
                    overlay = if (active.item.isLocal) AppOverlay.None else AppOverlay.Detail(active.item)
                }
            )
            return
        }
        is AppOverlay.Detail -> {
            DetailScreen(
                item = active.item,
                isBookmarked = library.any { it.id == active.item.id },
                onBack = { overlay = AppOverlay.None },
                onToggleBookmark = { library = store.toggleLibrary(active.item) },
                onPlayVideo = ::recordAndPlayVideo,
                onReadComic = ::recordAndReadComic,
                onReadNovel = ::recordAndReadNovel,
                onReadManhwaSearch = { queryTitle ->
                    overlay = AppOverlay.None
                    selectedBottomTab = 1
                    requestedCategory = "manhwa"
                    requestedQuery = queryTitle
                }
            )
            return
        }
        AppOverlay.None -> Unit
    }

    val tabLabels = listOf("Library", "Browse", "History", "Extensions")

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("OmniYomi • ${tabLabels[selectedBottomTab]}") }
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = selectedBottomTab == 0,
                    onClick = { selectedBottomTab = 0 },
                    icon = { Icon(Icons.Filled.VideoLibrary, contentDescription = "Library") },
                    label = { Text("Library") }
                )
                NavigationBarItem(
                    selected = selectedBottomTab == 1,
                    onClick = { selectedBottomTab = 1 },
                    icon = { Icon(Icons.Filled.Explore, contentDescription = "Browse") },
                    label = { Text("Browse") }
                )
                NavigationBarItem(
                    selected = selectedBottomTab == 2,
                    onClick = { selectedBottomTab = 2 },
                    icon = { Icon(Icons.Filled.History, contentDescription = "History") },
                    label = { Text("History") }
                )
                NavigationBarItem(
                    selected = selectedBottomTab == 3,
                    onClick = { selectedBottomTab = 3 },
                    icon = { Icon(Icons.Filled.Extension, contentDescription = "Extensions") },
                    label = { Text("Extensions") }
                )
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when (selectedBottomTab) {
                0 -> LibraryScreen(
                    library = library,
                    onItemClick = { overlay = AppOverlay.Detail(it) }
                )
                1 -> BrowseScreen(
                    onItemClick = { overlay = AppOverlay.Detail(it) },
                    onOpenLocalVideo = ::recordAndPlayVideo,
                    onOpenLocalComic = ::recordAndReadComic,
                    onOpenLocalNovel = ::recordAndReadNovel,
                    customExtensions = customExtensions,
                    requestedCategory = requestedCategory,
                    requestedQuery = requestedQuery,
                    onRequestConsumed = {
                        requestedCategory = null
                        requestedQuery = null
                    }
                )
                2 -> HistoryScreen(
                    history = history,
                    onItemClick = { item ->
                        when {
                            item.isLocal && item.streamUrl.isNotBlank() -> recordAndPlayVideo(item)
                            item.isLocal && item.comicPages.isNotEmpty() -> recordAndReadComic(item)
                            item.isLocal && item.textUrl.isNotBlank() -> recordAndReadNovel(item)
                            else -> overlay = AppOverlay.Detail(item)
                        }
                    },
                    onClearHistory = {
                        store.clearHistory()
                        history = emptyList()
                    }
                )
                3 -> MoreScreen(
                    defaultReaderMode = defaultReaderMode,
                    onReaderModeChange = { newMode ->
                        defaultReaderMode = newMode
                        store.setDefaultReaderMode(newMode)
                    },
                    customExtensions = customExtensions,
                    onAddExtension = { name, url, type ->
                        customExtensions = extensionStore.addExtension(name, url, type)
                    },
                    onToggleExtension = { id ->
                        customExtensions = extensionStore.toggleExtension(id)
                    },
                    onRemoveExtension = { id ->
                        customExtensions = extensionStore.removeExtension(id)
                    }
                )
            }
        }
    }
}
