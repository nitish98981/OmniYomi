package com.omniyomi.app.source

import android.content.Context
import android.os.Environment
import com.omniyomi.app.model.MediaItemEntry
import com.omniyomi.app.model.MediaType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.File
import java.io.FileOutputStream
import java.io.StringReader
import java.net.URI

data class CustomExtension(
    val id: String,
    val name: String,
    val feedUrl: String,
    val defaultType: MediaType,
    val enabled: Boolean = true
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("name", name)
        put("feedUrl", feedUrl)
        put("defaultType", defaultType.name)
        put("enabled", enabled)
    }

    companion object {
        fun fromJson(obj: JSONObject): CustomExtension {
            val type = runCatching {
                MediaType.valueOf(obj.optString("defaultType", MediaType.ANIME.name))
            }.getOrDefault(MediaType.ANIME)

            return CustomExtension(
                id = obj.optString("id"),
                name = obj.optString("name", "Custom Source"),
                feedUrl = obj.optString("feedUrl"),
                defaultType = type,
                enabled = obj.optBoolean("enabled", true)
            )
        }
    }
}

data class ChapterOrEpisode(
    val number: Int,
    val title: String,
    val subtitle: String = ""
)

/**
 * Legal Custom Extension Source:
 * Supports both JSON media catalogs and standard OPDS XML public-domain feeds.
 */
class CustomExtensionSource(private val ext: CustomExtension) : MediaSource {
    override val id: String = ext.id
    override val name: String = ext.name
    override val description: String = "Custom Legal Feed: ${ext.feedUrl}"
    override val supportedTypes: List<MediaType> = listOf(ext.defaultType)

    override suspend fun getPopular(page: Int): List<MediaItemEntry> {
        val raw = LegalHttp.getText(ext.feedUrl).trim()
        return if (raw.startsWith("{") || raw.startsWith("[")) {
            parseJsonCatalog(raw)
        } else {
            parseOpdsXml(raw, ext.feedUrl)
        }
    }

    override suspend fun search(query: String, page: Int): List<MediaItemEntry> {
        val all = getPopular(page)
        if (query.isBlank()) return all
        return all.filter {
            it.title.contains(query, ignoreCase = true) ||
                it.description.contains(query, ignoreCase = true)
        }
    }

    private fun parseJsonCatalog(raw: String): List<MediaItemEntry> {
        val array = if (raw.startsWith("[")) {
            JSONArray(raw)
        } else {
            val obj = JSONObject(raw)
            obj.optJSONArray("items")
                ?: obj.optJSONArray("data")
                ?: obj.optJSONArray("results")
                ?: JSONArray()
        }

        val list = mutableListOf<MediaItemEntry>()
        for (i in 0 until array.length()) {
            val item = array.optJSONObject(i) ?: continue
            val itemTitle = item.optString("title").ifBlank { continue }
            val parsedType = runCatching {
                MediaType.valueOf(item.optString("type", ext.defaultType.name).uppercase())
            }.getOrDefault(ext.defaultType)

            val pagesList = mutableListOf<String>()
            val pagesArr = item.optJSONArray("comicPages")
            if (pagesArr != null) {
                for (p in 0 until pagesArr.length()) {
                    val u = pagesArr.optString(p)
                    if (u.isNotBlank()) pagesList.add(u)
                }
            }

            list.add(
                MediaItemEntry(
                    id = "${ext.id}_${item.optString("id", i.toString())}",
                    sourceId = ext.id,
                    title = itemTitle,
                    type = parsedType,
                    coverUrl = item.optString("coverUrl", item.optString("cover")),
                    description = item.optString("description", item.optString("synopsis")),
                    score = item.optString("score"),
                    subtitle = item.optString("subtitle", ext.name),
                    streamUrl = item.optString("streamUrl", item.optString("videoUrl")),
                    textUrl = item.optString("textUrl"),
                    comicPages = pagesList,
                    externalUrl = item.optString("externalUrl", item.optString("url"))
                )
            )
        }
        return list
    }

    private fun parseOpdsXml(xml: String, baseUrl: String): List<MediaItemEntry> {
        val list = mutableListOf<MediaItemEntry>()
        val parser = XmlPullParserFactory.newInstance().newPullParser()
        parser.setInput(StringReader(xml))

        var inEntry = false
        var entryId = ""
        var title = ""
        var summary = ""
        var coverUrl = ""
        var textUrl = ""
        var streamUrl = ""
        var extUrl = ""

        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    val tag = parser.name?.lowercase().orEmpty()
                    if (tag == "entry") {
                        inEntry = true
                        entryId = ""
                        title = ""
                        summary = ""
                        coverUrl = ""
                        textUrl = ""
                        streamUrl = ""
                        extUrl = ""
                    } else if (inEntry) {
                        when (tag) {
                            "id" -> entryId = parser.nextText().trim()
                            "title" -> title = parser.nextText().trim()
                            "summary", "content" -> if (summary.isBlank()) {
                                summary = parser.nextText().trim()
                            }
                            "link" -> {
                                val rawHref = parser.getAttributeValue(null, "href").orEmpty()
                                val rel = parser.getAttributeValue(null, "rel").orEmpty().lowercase()
                                val mime = parser.getAttributeValue(null, "type").orEmpty().lowercase()
                                val href = resolveUrl(baseUrl, rawHref)
                                if (href.isNotBlank()) {
                                    when {
                                        rel.contains("image") || mime.startsWith("image/") -> {
                                            if (coverUrl.isBlank()) coverUrl = href
                                        }
                                        mime.startsWith("text/plain") -> {
                                            if (textUrl.isBlank()) textUrl = href
                                        }
                                        mime.startsWith("video/") -> {
                                            if (streamUrl.isBlank()) streamUrl = href
                                        }
                                        rel == "alternate" || extUrl.isBlank() -> {
                                            extUrl = href
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    if (parser.name?.equals("entry", ignoreCase = true) == true && inEntry) {
                        if (title.isNotBlank()) {
                            list.add(
                                MediaItemEntry(
                                    id = "${ext.id}_${entryId.ifBlank { title }.hashCode()}",
                                    sourceId = ext.id,
                                    title = title,
                                    type = ext.defaultType,
                                    coverUrl = coverUrl,
                                    description = summary.ifBlank { "Loaded from ${ext.name}" },
                                    score = "EXT",
                                    subtitle = ext.name,
                                    streamUrl = streamUrl,
                                    textUrl = textUrl,
                                    externalUrl = extUrl
                                )
                            )
                        }
                        inEntry = false
                    }
                }
            }
            eventType = parser.next()
        }
        return list
    }

    private fun resolveUrl(base: String, href: String): String {
        if (href.isBlank()) return ""
        return runCatching { URI(base).resolve(href).toString() }.getOrDefault(href)
    }
}

class ExtensionStore(context: Context) {
    private val prefs = context.getSharedPreferences("omniyomi_extensions", Context.MODE_PRIVATE)

    fun getExtensions(): List<CustomExtension> {
        val raw = prefs.getString("extensions_json", "[]") ?: "[]"
        val arr = runCatching { JSONArray(raw) }.getOrDefault(JSONArray())
        return buildList {
            for (i in 0 until arr.length()) {
                runCatching { add(CustomExtension.fromJson(arr.getJSONObject(i))) }
            }
        }
    }

    fun addExtension(name: String, feedUrl: String, type: MediaType): List<CustomExtension> {
        val cleanName = name.trim().ifBlank { "Custom Extension" }
        val cleanUrl = feedUrl.trim()
        val current = getExtensions().toMutableList()
        current.add(
            0,
            CustomExtension(
                id = "ext_${System.currentTimeMillis()}",
                name = cleanName,
                feedUrl = cleanUrl,
                defaultType = type,
                enabled = true
            )
        )
        save(current)
        return current
    }

    fun toggleExtension(id: String): List<CustomExtension> {
        val updated = getExtensions().map {
            if (it.id == id) it.copy(enabled = !it.enabled) else it
        }
        save(updated)
        return updated
    }

    fun removeExtension(id: String): List<CustomExtension> {
        val updated = getExtensions().filterNot { it.id == id }
        save(updated)
        return updated
    }

    fun getAllActiveSources(): List<MediaSource> {
        val custom = getExtensions()
            .filter { it.enabled && it.feedUrl.startsWith("http") }
            .map { CustomExtensionSource(it) }
        return SourceRegistry.sources + custom
    }

    private fun save(list: List<CustomExtension>) {
        val arr = JSONArray()
        list.forEach { arr.put(it.toJson()) }
        prefs.edit().putString("extensions_json", arr.toString()).apply()
    }
}

object MediaDownloadHelper {

    private fun getOfflineDir(context: Context): File {
        val base = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: context.filesDir
        val dir = File(base, "omniyomi_offline")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    private fun safeId(id: String): String = id.replace(Regex("[^A-Za-z0-9_-]"), "_")

    fun getDownloadedFile(context: Context, itemId: String): File? {
        val dir = getOfflineDir(context)
        val prefix = safeId(itemId)
        return dir.listFiles()?.firstOrNull {
            it.name == "$prefix.mp4" || it.name == "$prefix.txt"
        }
    }

    fun isDownloaded(context: Context, itemId: String): Boolean {
        return getDownloadedFile(context, itemId)?.exists() == true
    }

    suspend fun downloadMedia(context: Context, item: MediaItemEntry): File = withContext(Dispatchers.IO) {
        val isVideo = item.streamUrl.startsWith("http")
        val targetUrl = when {
            isVideo -> item.streamUrl
            item.textUrl.startsWith("http") -> item.textUrl
            else -> throw IllegalStateException("No downloadable legal file URL for this item.")
        }
        val ext = if (isVideo) "mp4" else "txt"
        val outFile = File(getOfflineDir(context), "${safeId(item.id)}.$ext")

        val request = Request.Builder()
            .url(targetUrl)
            .header("User-Agent", "OmniYomi/1.0")
            .build()

        LegalHttp.client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("Download failed: HTTP ${response.code}")
            }
            val body = response.body ?: throw IllegalStateException("Empty response")
            body.byteStream().use { input ->
                FileOutputStream(outFile).use { output ->
                    input.copyTo(output)
                }
            }
        }
        outFile
    }

    suspend fun fetchJikanEpisodes(itemId: String): List<ChapterOrEpisode> = withContext(Dispatchers.IO) {
        if (!itemId.startsWith("mal_anime_")) return@withContext emptyList()
        val malId = itemId.removePrefix("mal_anime_").toIntOrNull() ?: return@withContext emptyList()
        runCatching {
            val raw = LegalHttp.getText("https://api.jikan.moe/v4/anime/$malId/episodes?page=1")
            val data = JSONObject(raw).optJSONArray("data") ?: return@runCatching emptyList()
            buildList {
                for (i in 0 until data.length()) {
                    val ep = data.optJSONObject(i) ?: continue
                    val num = ep.optInt("mal_id", i + 1)
                    val epTitle = ep.optString("title", "Episode $num")
                    val aired = ep.optString("aired").take(10)
                    add(ChapterOrEpisode(number = num, title = epTitle, subtitle = aired))
                }
            }
        }.getOrDefault(emptyList())
    }
}
