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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.omniyomi.app.source.CustomExtension
import com.omniyomi.app.source.CustomExtensionSource
import com.omniyomi.app.source.ExtensionStore
import com.omniyomi.app.source.GutendexNovelSource
import com.omniyomi.app.source.JikanAnimeSource
import com.omniyomi.app.source.JikanMangaSource
import com.omniyomi.app.source.OpenCinemaSource
import kotlinx.coroutines.launch

private data class BrowseCategoryTab(
    val id: String,
    val label: String,
    val customExt: CustomExtension? = null
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrowseScreen(
    onItemClick: (MediaItemEntry) -> Unit,
    onOpenLocalVideo: (MediaItemEntry) -> Unit,
    onOpenLocalComic: (MediaItemEntry) -> Unit,
    onOpenLocalNovel: (MediaItemEntry) -> Unit,
    customExtensions: List<CustomExtension> = emptyList(),
    requestedCategory: String? = null,
    requestedQuery: String? = null,
    onRequestConsumed: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val activeExtensions = remember(customExtensions) {
        if (customExtensions.isNotEmpty()) {
            customExtensions.filter { it.enabled && it.feedUrl.startsWith("http") }
        } else {
            ExtensionStore(context).getExtensions().filter { it.enabled && it.feedUrl.startsWith("http") }
        }
    }

    val categories = remember(activeExtensions) {
        buildList {
            add(BrowseCategoryTab("anime", "Anime"))
            add(BrowseCategoryTab("cartoon", "Cartoon"))
            add(BrowseCategoryTab("manga", "Manga"))
            add(BrowseCategoryTab("manhwa", "Manhwa"))
            add(BrowseCategoryTab("movie", "Movie"))
            add(BrowseCategoryTab("novel", "Novel"))
            add(BrowseCategoryTab("local", "Local"))
            activeExtensions.forEach { ext ->
                add(BrowseCategoryTab(ext.id, ext.name, ext))
            }
        }
    }

    var selectedCatId by remember { mutableStateOf("anime") }
    var searchQuery by remember { mutableStateOf("") }
    var items by remember { mutableStateOf<List<MediaItemEntry>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var showCategorySheet by remember { mutableStateOf(false) }

    val activeTab = categories.firstOrNull { it.id == selectedCatId } ?: categories.first()

    fun loadCategory(tab: BrowseCategoryTab, query: String) {
        if (tab.id == "local") return
        scope.launch {
            isLoading = true
            errorMsg = null
            runCatching {
                val q = query.trim()
                when {
                    tab.customExt != null -> {
                        val src = CustomExtensionSource(tab.customExt)
                        if (q.isBlank()) src.getPopular() else src.search(q)
                    }
                    tab.id == "anime" -> {
                        val src = JikanAnimeSource()
                        if (q.isBlank()) src.getPopular() else src.search(q)
                    }
                    tab.id == "manga" -> {
                        val src = JikanMangaSource()
                        if (q.isBlank()) src.getPopular() else src.search(q)
                    }
                    tab.id == "manhwa" -> {
                        val src = JikanMangaSource()
                        src.search(if (q.isBlank()) "manhwa" else q)
                    }
                    tab.id == "cartoon" -> {
                        val src = OpenCinemaSource()
                        if (q.isBlank()) src.getPopular() else src.search(q)
                    }
                    tab.id == "movie" -> {
                        val openMovies = OpenCinemaSource().getPopular().filter { it.type == MediaType.MOVIE }
                        val jikanMovies = runCatching {
                            JikanAnimeSource().search(if (q.isBlank()) "movie" else q)
                                .filter { it.type == MediaType.MOVIE }
                        }.getOrDefault(emptyList())
                        if (q.isBlank()) openMovies + jikanMovies
                        else (openMovies.filter { it.title.contains(q, true) } + jikanMovies)
                    }
                    tab.id == "novel" -> {
                        val src = GutendexNovelSource()
                        if (q.isBlank()) src.getPopular() else src.search(q)
                    }
                    else -> emptyList()
                }
            }.onSuccess {
                items = it
            }.onFailure {
                errorMsg = it.message ?: "Failed to load content"
            }
            isLoading = false
        }
    }

    LaunchedEffect(requestedCategory, requestedQuery) {
        if (requestedCategory != null) {
            selectedCatId = requestedCategory
            searchQuery = requestedQuery.orEmpty()
            val targetTab = categories.firstOrNull { it.id == requestedCategory } ?: categories.first()
            loadCategory(targetTab, requestedQuery.orEmpty())
            onRequestConsumed()
        }
    }

    LaunchedEffect(selectedCatId) {
        if (requestedCategory == null && activeTab.id != "local") {
            loadCategory(activeTab, searchQuery)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Search Bar (only for online/extension tabs)
        if (activeTab.id != "local") {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search ${activeTab.label}...") },
                singleLine = true,
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = {
                            searchQuery = ""
                            loadCategory(activeTab, "")
                        }) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear")
                        }
                    }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { loadCategory(activeTab, searchQuery) }),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                shape = RoundedCornerShape(14.dp)
            )
        }

        // Main Content Area (2-Column Big Grid as per Sketch 2)
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when {
                activeTab.id == "local" -> {
                    LocalSourcePanel(
                        onOpenLocalVideo = onOpenLocalVideo,
                        onOpenLocalComic = onOpenLocalComic,
                        onOpenLocalNovel = onOpenLocalNovel
                    )
                }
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
                        Button(onClick = { loadCategory(activeTab, searchQuery) }) {
                            Icon(Icons.Filled.Refresh, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Retry")
                        }
                    }
                }
                items.isEmpty() -> {
                    Text(
                        text = "No results found in ${activeTab.label}.",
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

        // Sketch 2 Bottom Category Dock ("Category <-- (O)" + horizontal bar: Cartoon, Manga, ...)
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "Category",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Selected: ${activeTab.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    // Circular Category Button (matches sketch right circle)
                    Surface(
                        onClick = { showCategorySheet = true },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Category,
                                contentDescription = "All Categories",
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }

                HorizontalDivider()

                // Quick Category Strip: Cartoon, Manga, Manhwa, Anime, Novel, Movie, Local, Extensions
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(categories, key = { it.id }) { cat ->
                        FilterChip(
                            selected = cat.id == selectedCatId,
                            onClick = { selectedCatId = cat.id },
                            leadingIcon = if (cat.customExt != null) {
                                {
                                    Icon(
                                        imageVector = Icons.Filled.Extension,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            } else null,
                            label = { Text(cat.label) }
                        )
                    }
                }
            }
        }
    }

    if (showCategorySheet) {
        ModalBottomSheet(onDismissRequest = { showCategorySheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Select Category / Extension",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                categories.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { cat ->
                            val isSelected = cat.id == selectedCatId
                            Card(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable {
                                        selectedCatId = cat.id
                                        showCategorySheet = false
                                    },
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isSelected) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant
                                    }
                                ),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (cat.customExt != null) {
                                        Icon(
                                            Icons.Filled.Extension,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                    }
                                    Text(
                                        text = cat.label,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        if (pair.size == 1) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
                Spacer(Modifier.height(20.dp))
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
        columns = GridCells.Fixed(2),
        contentPadding = PaddingValues(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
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
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.72f)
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

            Surface(
                color = Color(0xCC0D1017),
                shape = RoundedCornerShape(bottomEnd = 10.dp),
                modifier = Modifier.align(Alignment.TopStart)
            ) {
                Text(
                    text = entry.type.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }

            if (entry.score.isNotBlank()) {
                Surface(
                    color = Color(0xCC0D1017),
                    shape = RoundedCornerShape(bottomStart = 10.dp),
                    modifier = Modifier.align(Alignment.TopEnd)
                ) {
                    Text(
                        text = entry.score,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFFFD54F),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color(0xEE0B0D13))
                        )
                    )
                    .padding(10.dp)
            ) {
                Text(
                    text = entry.title,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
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
                description = "Local video opened from device storage.",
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
                description = "Local .txt novel opened from device.",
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
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Local Source (Offline Files)",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Phone me saved Videos, Manga/Manhwa (.cbz/.zip) aur Novels (.txt) directly play/read karein.",
            style = MaterialTheme.typography.bodySmall,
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
            subtitle = "MP4, MKV, WebM + .SRT/.VTT Subtitles",
            onClick = { videoPicker.launch(arrayOf("video/*")) }
        )

        LocalActionCard(
            icon = Icons.Filled.CollectionsBookmark,
            title = "Open Local Manga / Manhwa (.CBZ / .ZIP)",
            subtitle = "Vertical Webtoon & Paged Manga Reader",
            onClick = { comicPicker.launch(arrayOf("application/zip", "application/octet-stream", "*/*")) }
        )

        LocalActionCard(
            icon = Icons.AutoMirrored.Filled.MenuBook,
            title = "Open Local Novel (.TXT)",
            subtitle = "Dark / Sepia / Light theme + Font size",
            onClick = { novelPicker.launch(arrayOf("text/plain")) }
        )

        OutlinedButton(
            onClick = {
                scope.launch {
                    val samplePages = LocalMediaHelper.generateSampleComicPages(context)
                    val sampleEntry = MediaItemEntry(
                        id = "sample_comic_demo",
                        sourceId = "local",
                        title = "OmniYomi Demo Chapter (Manhwa)",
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
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(30.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(2.dp))
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
