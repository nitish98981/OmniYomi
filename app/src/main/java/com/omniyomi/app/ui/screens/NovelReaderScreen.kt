package com.omniyomi.app.ui.screens

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.unit.sp
import com.omniyomi.app.data.LocalMediaHelper
import com.omniyomi.app.source.LegalHttp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NovelReaderScreen(
    title: String,
    textUrl: String,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var paragraphs by remember { mutableStateOf<List<String>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var fontSize by remember { mutableFloatStateOf(17f) }
    var themeIdx by remember { mutableIntStateOf(0) } // 0=Dark, 1=Sepia, 2=Light

    val bgColor = when (themeIdx) {
        1 -> Color(0xFFF4ECD8)
        2 -> Color(0xFFFAFAFA)
        else -> Color(0xFF12141B)
    }
    val textColor = when (themeIdx) {
        1 -> Color(0xFF3E3022)
        2 -> Color(0xFF1A1A1A)
        else -> Color(0xFFE4E6F0)
    }
    val themeName = listOf("Dark", "Sepia", "Light")[themeIdx]

    LaunchedEffect(textUrl) {
        isLoading = true
        errorMsg = null
        runCatching {
            val raw = if (textUrl.startsWith("http")) {
                LegalHttp.getText(textUrl)
            } else {
                LocalMediaHelper.readTextUri(context, Uri.parse(textUrl))
            }
            raw.replace("\r\n", "\n")
                .split(Regex("\\n\\s*\\n"))
                .map { it.trim() }
                .filter { it.isNotEmpty() }
        }.onSuccess {
            paragraphs = it
        }.onFailure {
            errorMsg = it.message ?: "Failed to load novel text."
        }
        isLoading = false
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { fontSize = (fontSize - 2f).coerceAtLeast(12f) }) {
                        Icon(Icons.Filled.Remove, contentDescription = "Smaller font")
                    }
                    IconButton(onClick = { fontSize = (fontSize + 2f).coerceAtMost(30f) }) {
                        Icon(Icons.Filled.Add, contentDescription = "Larger font")
                    }
                    TextButton(onClick = { themeIdx = (themeIdx + 1) % 3 }) {
                        Text(themeName)
                    }
                }
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(bgColor)
                .padding(padding)
        ) {
            when {
                isLoading -> CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                errorMsg != null -> Text(
                    text = "Error: $errorMsg",
                    color = Color.Red,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(24.dp)
                )
                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(paragraphs) { para ->
                            Text(
                                text = para,
                                color = textColor,
                                fontSize = fontSize.sp,
                                lineHeight = (fontSize * 1.55f).sp,
                                modifier = Modifier.padding(bottom = 14.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
