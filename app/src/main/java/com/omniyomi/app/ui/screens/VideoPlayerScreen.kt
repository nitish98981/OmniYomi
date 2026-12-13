package com.omniyomi.app.ui.screens

import android.net.Uri
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.ClosedCaptionDisabled
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackParameters
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView

@Composable
fun VideoPlayerScreen(
    title: String,
    videoUrl: String,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val speeds = listOf(1.0f, 1.25f, 1.5f, 2.0f)
    var speedIdx by remember { mutableIntStateOf(0) }
    var subtitlesEnabled by remember { mutableStateOf(true) }
    var loadedSubtitleUri by remember { mutableStateOf<Uri?>(null) }

    val exoPlayer = remember(videoUrl) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(videoUrl))
            prepare()
            playWhenReady = true
        }
    }

    val subtitlePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val fileName = uri.lastPathSegment?.lowercase().orEmpty()
            val mimeType = when {
                fileName.endsWith(".vtt") -> MimeTypes.TEXT_VTT
                fileName.endsWith(".ass") || fileName.endsWith(".ssa") -> MimeTypes.TEXT_SSA
                else -> MimeTypes.APPLICATION_SUBRIP
            }

            val subtitleConfig = MediaItem.SubtitleConfiguration.Builder(uri)
                .setMimeType(mimeType)
                .setLanguage("en")
                .setLabel("Custom Subtitle")
                .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
                .build()

            val currentPos = exoPlayer.currentPosition
            val wasPlaying = exoPlayer.playWhenReady

            val updatedMedia = MediaItem.Builder()
                .setUri(videoUrl)
                .setSubtitleConfigurations(listOf(subtitleConfig))
                .build()

            exoPlayer.setMediaItem(updatedMedia, currentPos)
            exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                .buildUpon()
                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                .build()
            exoPlayer.prepare()
            exoPlayer.playWhenReady = wasPlaying

            loadedSubtitleUri = uri
            subtitlesEnabled = true
            Toast.makeText(context, "Subtitle added!", Toast.LENGTH_SHORT).show()
        }
    }

    DisposableEffect(exoPlayer) {
        onDispose {
            exoPlayer.release()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    player = exoPlayer
                    useController = true
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .background(Color(0x99000000))
                .padding(horizontal = 6.dp, vertical = 4.dp)
                .align(Alignment.TopCenter),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = Color.White
                )
            }

            Text(
                text = title,
                color = Color.White,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            // Add .srt / .vtt / .ass Subtitle File
            IconButton(
                onClick = { subtitlePicker.launch(arrayOf("*/*")) }
            ) {
                Icon(
                    imageVector = Icons.Filled.Subtitles,
                    contentDescription = "Add Subtitle",
                    tint = if (loadedSubtitleUri != null) Color(0xFF7B9CFF) else Color.White
                )
            }

            // Toggle Subtitles ON / OFF
            IconButton(
                onClick = {
                    subtitlesEnabled = !subtitlesEnabled
                    exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                        .buildUpon()
                        .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, !subtitlesEnabled)
                        .build()
                    val msg = if (subtitlesEnabled) "Subtitles ON" else "Subtitles OFF"
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                }
            ) {
                Icon(
                    imageVector = if (subtitlesEnabled) {
                        Icons.Filled.ClosedCaption
                    } else {
                        Icons.Filled.ClosedCaptionDisabled
                    },
                    contentDescription = "Toggle CC",
                    tint = if (subtitlesEnabled) Color.White else Color.Gray
                )
            }

            // Speed Control
            TextButton(onClick = {
                speedIdx = (speedIdx + 1) % speeds.size
                exoPlayer.setPlaybackParameters(PlaybackParameters(speeds[speedIdx]))
            }) {
                Icon(Icons.Filled.Speed, contentDescription = "Speed", tint = Color.White)
                Spacer(Modifier.width(2.dp))
                Text("${speeds[speedIdx]}x", color = Color.White)
            }
        }
    }
}
