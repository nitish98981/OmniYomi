package com.omniyomi.app.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.omniyomi.app.data.LocalMediaHelper
import com.omniyomi.app.model.MediaItemEntry
import com.omniyomi.app.model.MediaType
import com.omniyomi.app.source.SourceRegistry
import kotlinx.coroutines.launch

@Composable
fun BrowseScreen(
    onItemClick: (MediaItemEntry) -> Unit,
    onOpenLocalVideo: (MediaItemEntry) -> Unit,
    onOpenLocalComic: (MediaItemEntry) -> Unit,
    onOpenLocalNovel: (MediaItemEntry) -> Unit
) {
    val sources = SourceRegistry.sources
    val tabTitles = sources.map { it.name } + "Local Source"
    var selectedTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var items by remember { mutableStateOf<List<MediaItemEntry>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    fun loadCurrentSource(query: String = searchQuery) {
        if (selectedTab >= sources.size) return
        val source = sources[selectedTab]
        scope.launch {
            isLoading = true
            errorMsg = null
            runCatching {
                if (query.isBlank()) source.getPopular() else source.search(query.trim())
            }.onSuccess {
                items = it
            }.onFailure {
                errorMsg = it.message ?: "Failed to load content"
            }
            isLoading = false
        }
    }

    LaunchedEffect(selectedTab) {
        if (selectedTab < sources.size) {
            loadCurrentSource(searchQuery)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        ScrollableTabRow(
            selectedTabIndex = selectedTab,
            edgePadding = 12.dp,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            tabTitles.forEachIndexed { index, title ->
                Tab(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    text = { Text(title, maxLines = 1) }
                )
            }
        }

        if (selectedTab >= sources.size) {
            LocalSourcePanel(
                onOpenLocalVideo = onOpenLocalVideo,
                onOpenLocalComic = onOpenLocalComic,
                onOpenLocalNovel = onOpenLocalNovel
            )
            return
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search ${sources[selectedTab].name}...") },
            singleLine = true,
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = {
                        searchQuery = ""
                        loadCurrentSource("")
                    }) {
                        Icon(Icons.Filled.Close, contentDescription = "Clear")
                    }
                }
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { loadCurrentSource(searchQuery) }),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            shape = RoundedCornerShape(14.dp)
        )

        Box(modifier = Modifier.fillMaxSize()) {
            when {
                isLoading -> {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                }
                errorMsg != null -> {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Error: $errorMsg",
                            color = MaterialTheme.colorScheme.error
                        )
                        Spacer(Modifier.height(12.dp))
                        Button(onClick = { loadCurrentSource() }) {
                            Icon(Icons.Filled.Refresh, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Retry")
                        }
                    }
                }
                items.isEmpty() -> {
                    Text(
                        text = "No results found.",
                        modifier = Modifier.align(Alignment.Center),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                else -> {
                    MediaPosterGrid(
                        items = items,
                        onItemClick = onItemClick
                    )
                }
            }
        }
    }
}

@Composable
fun MediaPosterGrid(
    items: List<MediaItemEntry>,
    onItemClick: (MediaItemEntry) -> Unit
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 112.dp),
        contentPadding = PaddingValues(12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(items, key = { it.id }) { entry ->
            MediaPosterCard(entry = entry, onClick = { onItemClick(entry) })
        }
    }
}

@Composable
fun MediaPosterCard(
    entry: MediaItemEntry,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.68f)
        ) {
            if (entry.coverUrl.isNotBlank()) {
                AsyncImage(
                    model = entry.coverUrl,
                    contentDescription = entry.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = entry.type.label,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            // Type badge (top-left)
            Surface(
                color = Color(0xCC0D1017),
                shape = RoundedCornerShape(bottomEnd = 8.dp),
                modifier = Modifier.align(Alignment.TopStart)
            ) {
                Text(
                    text = entry.type.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                )
            }

            // Score badge (top-right)
            if (entry.score.isNotBlank()) {
                Surface(
                    color = Color(0xCC0D1017),
                    shape = RoundedCornerShape(bottomStart = 8.dp),
                    modifier = Modifier.align(Alignment.TopEnd)
                ) {
                    Text(
                        text = entry.score,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFFFD54F),
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                    )
                }
            }

            // Gradient title overlay (Aniyomi style)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color(0xEE0B0D13))
                        )
                    )
                    .padding(8.dp)
            ) {
                Text(
                    text = entry.title,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun LocalSourcePanel(
    onOpenLocalVideo: (MediaItemEntry) -> Unit,
    onOpenLocalComic: (MediaItemEntry) -> Unit,
    onOpenLocalNovel: (MediaItemEntry) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var extracting by remember { mutableStateOf(false) }

    fun persistPermission(uri: Uri) {
        try {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        } catch (_: Exception) {
        }
    }

    val videoPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            persistPermission(uri)
            val entry = MediaItemEntry(
                id = "local_video_${uri.toString().hashCode()}",
                sourceId = "local",
                title = uri.lastPathSegment?.substringAfterLast('/') ?: "Local Video",
                type = MediaType.ANIME,
                description = "Local video opened from your device storage.",
                subtitle = "Local Video",
                streamUrl = uri.toString(),
                isLocal = true
            )
            onOpenLocalVideo(entry)
        }
    }

    val comicPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            persistPermission(uri)
            scope.launch {
                extracting = true
                val pages = LocalMediaHelper.extractCbzPages(context, uri)
                extracting = false
                if (pages.isEmpty()) {
                    Toast.makeText(context, "No images found inside this CBZ/ZIP archive.", Toast.LENGTH_LONG).show()
                } else {
                    val entry = MediaItemEntry(
                        id = "local_comic_${uri.toString().hashCode()}",
                        sourceId = "local",
                        title = uri.lastPathSegment?.substringAfterLast('/') ?: "Local Manga/Manhwa",
                        type = MediaType.MANHWA,
                        description = "Local CBZ/ZIP comic (${pages.size} pages).",
                        subtitle = "${pages.size} pages",
                        comicPages = pages,
                        isLocal = true
                    )
                    onOpenLocalComic(entry)
                }
            }
        }
    }

    val novelPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            persistPermission(uri)
            val entry = MediaItemEntry(
                id = "local_novel_${uri.toString().hashCode()}",
                sourceId = "local",
                title = uri.lastPathSegment?.substringAfterLast('/') ?: "Local Novel",
                type = MediaType.NOVEL,
                description = "Local .txt novel opened from your device.",
                subtitle = "Local TXT",
                textUrl = uri.toString(),
                isLocal = true
            )
            onOpenLocalNovel(entry)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "Aniyomi-Style Local Source",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Apne device me saved Anime, Movies, Cartoons, Manga/Manhwa (.cbz/.zip) aur Novels (.txt) directly play ya read karein.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (extracting) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(10.dp))
                Text("Extracting comic pages...")
            }
        }

        LocalActionCard(
            icon = Icons.Filled.Movie,
            title = "Open Local Video (Anime / Movie / Cartoon)",
            subtitle = "Supports MP4, MKV, WebM via Media3 ExoPlayer",
            onClick = { videoPicker.launch(arrayOf("video/*")) }
        )

        LocalActionCard(
            icon = Icons.Filled.CollectionsBookmark,
            title = "Open Local Manga / Manhwa (.CBZ / .ZIP)",
            subtitle = "Supports Vertical Webtoon & Paged Manga modes",
            onClick = { comicPicker.launch(arrayOf("application/zip", "application/octet-stream", "*/*")) }
        )

        LocalActionCard(
            icon = Icons.AutoMirrored.Filled.MenuBook,
            title = "Open Local Novel (.TXT)",
            subtitle = "Read with Dark/Sepia/Light theme & font controls",
            onClick = { novelPicker.launch(arrayOf("text/plain")) }
        )

        OutlinedButton(
            onClick = {
                scope.launch {
                    val samplePages = LocalMediaHelper.generateSampleComicPages(context)
                    val sampleEntry = MediaItemEntry(
                        id = "sample_comic_demo",
                        sourceId = "local",
                        title = "OmniYomi Demo Chapter (Manga/Manhwa)",
                        type = MediaType.MANHWA,
                        description = "Built-in sample chapter to test Webtoon & Paged reader modes.",
                        subtitle = "${samplePages.size} pages",
                        comicPages = samplePages,
                        isLocal = true
                    )
                    onOpenLocalComic(sampleEntry)
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Filled.FolderOpen, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Test Built-in Manga / Manhwa Reader")
        }
    }
}

@Composable
private fun LocalActionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(32.dp)
            )
            Spacer(Modifier.width(14.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(2.dp))
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
