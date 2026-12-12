package com.omniyomi.app.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.net.Uri
import com.omniyomi.app.model.HistoryRecord
import com.omniyomi.app.model.MediaItemEntry
import com.omniyomi.app.model.ReaderMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipInputStream

class LibraryStore(context: Context) {
    private val prefs = context.getSharedPreferences("omniyomi_prefs", Context.MODE_PRIVATE)

    fun getLibrary(): List<MediaItemEntry> {
        val raw = prefs.getString("library_json", "[]") ?: "[]"
        val arr = runCatching { JSONArray(raw) }.getOrDefault(JSONArray())
        return buildList {
            for (i in 0 until arr.length()) {
                runCatching { add(MediaItemEntry.fromJson(arr.getJSONObject(i))) }
            }
        }
    }

    fun toggleLibrary(item: MediaItemEntry): List<MediaItemEntry> {
        val current = getLibrary().toMutableList()
        val idx = current.indexOfFirst { it.id == item.id }
        if (idx >= 0) current.removeAt(idx) else current.add(0, item)
        val arr = JSONArray()
        current.forEach { arr.put(it.toJson()) }
        prefs.edit().putString("library_json", arr.toString()).apply()
        return current
    }

    fun getHistory(): List<HistoryRecord> {
        val raw = prefs.getString("history_json", "[]") ?: "[]"
        val arr = runCatching { JSONArray(raw) }.getOrDefault(JSONArray())
        return buildList {
            for (i in 0 until arr.length()) {
                runCatching { add(HistoryRecord.fromJson(arr.getJSONObject(i))) }
            }
        }
    }

    fun addHistory(item: MediaItemEntry): List<HistoryRecord> {
        val current = getHistory().filterNot { it.item.id == item.id }.toMutableList()
        current.add(0, HistoryRecord(item, System.currentTimeMillis()))
        val trimmed = current.take(50)
        val arr = JSONArray()
        trimmed.forEach { arr.put(it.toJson()) }
        prefs.edit().putString("history_json", arr.toString()).apply()
        return trimmed
    }

    fun clearHistory() {
        prefs.edit().putString("history_json", "[]").apply()
    }

    fun getDefaultReaderMode(): ReaderMode {
        val saved = prefs.getString("reader_mode", ReaderMode.WEBTOON.name)
        return runCatching { ReaderMode.valueOf(saved ?: ReaderMode.WEBTOON.name) }
            .getOrDefault(ReaderMode.WEBTOON)
    }

    fun setDefaultReaderMode(mode: ReaderMode) {
        prefs.edit().putString("reader_mode", mode.name).apply()
    }
}

object LocalMediaHelper {

    suspend fun extractCbzPages(context: Context, uri: Uri): List<String> = withContext(Dispatchers.IO) {
        val outDir = File(context.cacheDir, "cbz_${uri.toString().hashCode()}")
        if (outDir.exists()) outDir.deleteRecursively()
        outDir.mkdirs()

        val extracted = mutableListOf<File>()
        context.contentResolver.openInputStream(uri)?.use { input ->
            ZipInputStream(input).use { zis ->
                var entry = zis.nextEntry
                var index = 0
                while (entry != null) {
                    val lower = entry.name.lowercase()
                    if (!entry.isDirectory && (lower.endsWith(".jpg") || lower.endsWith(".jpeg") ||
                            lower.endsWith(".png") || lower.endsWith(".webp"))
                    ) {
                        val safeName = File(entry.name).name
                        val outFile = File(outDir, String.format("%04d_%s", index++, safeName))
                        FileOutputStream(outFile).use { fos ->
                            zis.copyTo(fos)
                        }
                        extracted.add(outFile)
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
        }
        extracted.sortedBy { it.name }.map { it.absolutePath }
    }

    suspend fun readTextUri(context: Context, uri: Uri): String = withContext(Dispatchers.IO) {
        context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            ?: "Unable to read local text file."
    }

    /**
     * Sample legal comic chapter generator so users can immediately test
     * both Webtoon (Vertical) and Manga (Paged) reader modes without needing a CBZ file first.
     */
    suspend fun generateSampleComicPages(context: Context): List<String> = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "sample_comic")
        if (!dir.exists()) dir.mkdirs()

        val colors = listOf("#1E293B", "#312E81", "#1E3A5F", "#3B0764", "#14532D")
        val captions = listOf(
            "Chapter 1: Welcome to OmniYomi Reader",
            "Supports Smooth Vertical Webtoon / Manhwa Scroll",
            "Tap the Top Icon to Switch to Paged Manga Mode",
            "Import Any Local .CBZ or .ZIP Archive from Your Device",
            "End of Sample Chapter — Happy Reading!"
        )

        colors.mapIndexed { idx, hex ->
            val file = File(dir, "sample_page_${idx + 1}.png")
            if (!file.exists()) {
                val bmp = Bitmap.createBitmap(1080, 1600, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bmp)
                canvas.drawColor(Color.parseColor(hex))

                val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    style = Paint.Style.STROKE
                    strokeWidth = 10f
                }
                canvas.drawRect(40f, 40f, 1040f, 1560f, borderPaint)

                val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    textSize = 72f
                    textAlign = Paint.Align.CENTER
                    isFakeBoldText = true
                }
                canvas.drawText("PAGE ${idx + 1} / ${colors.size}", 540f, 650f, titlePaint)

                val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#CBD5E1")
                    textSize = 42f
                    textAlign = Paint.Align.CENTER
                }
                canvas.drawText(captions[idx], 540f, 800f, bodyPaint)

                FileOutputStream(file).use { out ->
                    bmp.compress(Bitmap.CompressFormat.PNG, 90, out)
                }
                bmp.recycle()
            }
            file.absolutePath
        }
    }
}
