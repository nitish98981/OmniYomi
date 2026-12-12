package com.omniyomi.app.model

import org.json.JSONArray
import org.json.JSONObject

enum class MediaType(val label: String) {
    ANIME("Anime"),
    MANGA("Manga"),
    MANHWA("Manhwa"),
    NOVEL("Novel"),
    MOVIE("Movie"),
    CARTOON("Cartoon")
}

enum class ReaderMode(val label: String) {
    WEBTOON("Webtoon (Vertical)"),
    PAGED("Manga (Paged)")
}

data class MediaItemEntry(
    val id: String,
    val sourceId: String,
    val title: String,
    val type: MediaType,
    val coverUrl: String = "",
    val description: String = "",
    val score: String = "",
    val subtitle: String = "",
    val streamUrl: String = "",
    val textUrl: String = "",
    val comicPages: List<String> = emptyList(),
    val externalUrl: String = "",
    val isLocal: Boolean = false
) {
    fun toJson(): JSONObject {
        val pagesArray = JSONArray()
        comicPages.forEach { pagesArray.put(it) }
        return JSONObject().apply {
            put("id", id)
            put("sourceId", sourceId)
            put("title", title)
            put("type", type.name)
            put("coverUrl", coverUrl)
            put("description", description)
            put("score", score)
            put("subtitle", subtitle)
            put("streamUrl", streamUrl)
            put("textUrl", textUrl)
            put("comicPages", pagesArray)
            put("externalUrl", externalUrl)
            put("isLocal", isLocal)
        }
    }

    companion object {
        fun fromJson(obj: JSONObject): MediaItemEntry {
            val pages = mutableListOf<String>()
            val arr = obj.optJSONArray("comicPages")
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    pages.add(arr.optString(i))
                }
            }
            val parsedType = runCatching {
                MediaType.valueOf(obj.optString("type", MediaType.ANIME.name))
            }.getOrDefault(MediaType.ANIME)

            return MediaItemEntry(
                id = obj.optString("id"),
                sourceId = obj.optString("sourceId"),
                title = obj.optString("title"),
                type = parsedType,
                coverUrl = obj.optString("coverUrl"),
                description = obj.optString("description"),
                score = obj.optString("score"),
                subtitle = obj.optString("subtitle"),
                streamUrl = obj.optString("streamUrl"),
                textUrl = obj.optString("textUrl"),
                comicPages = pages,
                externalUrl = obj.optString("externalUrl"),
                isLocal = obj.optBoolean("isLocal", false)
            )
        }
    }
}

data class HistoryRecord(
    val item: MediaItemEntry,
    val timestamp: Long
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("item", item.toJson())
        put("timestamp", timestamp)
    }

    companion object {
        fun fromJson(obj: JSONObject): HistoryRecord = HistoryRecord(
            item = MediaItemEntry.fromJson(obj.getJSONObject("item")),
            timestamp = obj.optLong("timestamp", System.currentTimeMillis())
        )
    }
}
