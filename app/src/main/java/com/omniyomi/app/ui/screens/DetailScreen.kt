package com.omniyomi.app.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.omniyomi.app.model.MediaItemEntry
import com.omniyomi.app.model.MediaType
import com.omniyomi.app.source.ChapterOrEpisode
import com.omniyomi.app.source.MediaDownloadHelper
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailScreen(
    item: MediaItemEntry,
    isBookmarked: Boolean,
    onBack: () -> Unit,
    onToggleBookmark: () -> Unit,
    onPlayVideo: (MediaItemEntry) -> Unit,
    onReadComic: (MediaItemEntry) -> Unit,
    onReadNovel: (MediaItemEntry) -> Unit,
    onReadManhwaSearch: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var isDownloaded by remember(item.id) { mutableStateOf(MediaDownloadHelper.isDownloaded(context, item.id)) }
    var isDownloading by remember { mutableStateOf(false) }
    var episodes by remember(item.id) { mutableStateOf<List<ChapterOrEpisode>>(emptyList()) }
    var loadingEpisodes by remember(item.id) { mutableStateOf(false) }

    val canDownloadDirectly = item.streamUrl.startsWith("http") || item.textUrl.startsWith("http")

    LaunchedEffect(item.id) {
        loadingEpisodes = true
        val fetched = MediaDownloadHelper.fetchJikanEpisodes(item.id)
        episodes = if (fetched.isNotEmpty()) {
            fetched
        } else {
            listOf(
                ChapterOrEpisode(
                    number = 1,
                    title = when {
                        item.streamUrl.isNotBlank() -> "${item.title} (Full Video)"
                        item.textUrl.isNotBlank() -> "${item.title} (Full Novel)"
                        item.comicPages.isNotEmpty() -> "${item.title} (${item.comicPages.size} Pages)"
                        else -> "${item.title} - Official Details"
                    },
                    subtitle = item.subtitle.ifBlank { item.type.label }
                )
            )
        }
        loadingEpisodes = false
    }

    fun triggerPrimaryOpen() {
        when {
            item.streamUrl.isNotBlank() -> onPlayVideo(item)
            item.textUrl.isNotBlank() -> onReadNovel(item)
            item.comicPages.isNotEmpty() -> onReadComic(item)
            item.externalUrl.isNotBlank() -> {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(item.externalUrl)))
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(item.type.label) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = onToggleBookmark) {
                        Icon(
                            imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                            contentDescription = "Bookmark",
                            tint = if (isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    if (item.externalUrl.isNotBlank()) {
                        IconButton(onClick = {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(item.externalUrl)))
                        }) {
                            Icon(Icons.Filled.OpenInNew, contentDescription = "Official Source")
                        }
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            // Sketch 1 Top Hero Card (Media Type + Big Title over Cover)
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    if (item.coverUrl.isNotBlank()) {
                        AsyncImage(
                            model = item.coverUrl,
                            contentDescription = item.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color(0x66101218), Color(0xEE101218))
                                )
                            )
                    )

                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(18.dp)
                    ) {
                        Text(
                            text = item.type.label,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                textDecoration = TextDecoration.Underline
                            ),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (item.subtitle.isNotBlank() || item.score.isNotBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = listOfNotNull(
                                    item.subtitle.takeIf { it.isNotBlank() },
                                    item.score.takeIf { it.isNotBlank() }?.let { "Rating: $it" }
                                ).joinToString(" • "),
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFD0D5E8)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            // Sketch 1 Action Bar: [Read Manhwa / Watch] + Circular Download Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when {
                    item.streamUrl.isNotBlank() -> {
                        Button(
                            onClick = { onPlayVideo(item) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(if (isDownloaded) "Watch Offline" else "Watch Now")
                        }
                    }
                    item.textUrl.isNotBlank() -> {
                        Button(
                            onClick = { onReadNovel(item) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(if (isDownloaded) "Read Offline" else "Read Novel")
                        }
                    }
                    item.comicPages.isNotEmpty() -> {
                        Button(
                            onClick = { onReadComic(item) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Read Manhwa")
                        }
                    }
                    else -> {
                        Button(
                            onClick = { onReadManhwaSearch(item.title) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Read Manhwa")
                        }
                    }
                }

                // Secondary Read Manhwa shortcut when viewing a playable anime/movie
                if (item.streamUrl.isNotBlank() &&
                    (item.type == MediaType.ANIME || item.type == MediaType.MOVIE)
                ) {
                    OutlinedButton(
                        onClick = { onReadManhwaSearch(item.title) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text("Manhwa")
                    }
                }

                // Circular Download Button (matches Sketch 1 right side icon)
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Surface(
                        onClick = {
                            if (isDownloading) return@Surface
                            if (!canDownloadDirectly) {
                                Toast.makeText(
                                    context,
                                    "Direct legal file not attached. Use Open Cinema, Free Novels, Local Source, or a Custom Extension.",
                                    Toast.LENGTH_LONG
                                ).show()
                                return@Surface
                            }
                            scope.launch {
                                isDownloading = true
                                runCatching {
                                    MediaDownloadHelper.downloadMedia(context, item)
                                }.onSuccess {
                                    isDownloaded = true
                                    Toast.makeText(context, "Downloaded for offline use!", Toast.LENGTH_SHORT).show()
                                }.onFailure { err ->
                                    Toast.makeText(context, "Download failed: ${err.message}", Toast.LENGTH_LONG).show()
                                }
                                isDownloading = false
                            }
                        },
                        shape = CircleShape,
                        color = if (isDownloaded) Color(0xFF1F5E3B) else MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            when {
                                isDownloading -> CircularProgressIndicator(
                                    modifier = Modifier.size(22.dp),
                                    strokeWidth = 2.dp
                                )
                                isDownloaded -> Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = "Downloaded",
                                    tint = Color(0xFF81E6A5)
                                )
                                else -> Icon(
                                    imageVector = Icons.Filled.Download,
                                    contentDescription = "Download",
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = if (isDownloaded) "Saved" else "Download",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            // Sketch 1 Header Row: "Ch - 1" (Left)  &  "Se - 1" (Right)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (item.type == MediaType.ANIME || item.type == MediaType.CARTOON || item.type == MediaType.MOVIE) {
                        "Ep - ${episodes.size}"
                    } else {
                        "Ch - ${episodes.size}"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = "Se - 1",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            HorizontalDivider()

            if (loadingEpisodes) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                }
            } else {
                episodes.take(30).forEach { ep ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { triggerPrimaryOpen() }
                            .padding(vertical = 14.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Ch ${ep.number} • ${ep.title}",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (ep.subtitle.isNotBlank()) {
                                Text(
                                    text = ep.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Icon(
                            imageVector = if (item.streamUrl.isNotBlank()) Icons.Filled.PlayArrow else Icons.AutoMirrored.Filled.MenuBook,
                            contentDescription = "Open",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                }
            }

            Spacer(Modifier.height(20.dp))
            Text(
                text = "Synopsis",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = item.description.ifBlank { "No description available." },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}
