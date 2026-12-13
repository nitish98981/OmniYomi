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

data class ChapterOrEpisode(
    val number: Int,
    val season: Int = 1,
    val title: String,
    val streamUrl: String = "",
    val subtitleUrl: String = "",
    val textUrl: String = "",
    val comicPages: List<String> = emptyList()
) {
    fun toJson(): JSONObject {
        val pages = JSONArray()
        comicPages.forEach { pages.put(it) }
        return JSONObject().apply {
            put("number", number)
            put("season", season)
            put("title", title)
            put("streamUrl", streamUrl)
            put("subtitleUrl", subtitleUrl)
            put("textUrl", textUrl)
            put("comicPages", pages)
        }
    }

    companion object {
        fun fromJson(obj: JSONObject): ChapterOrEpisode {
            val pages = mutableListOf<String>()
            val arr = obj.optJSONArray("comicPages")
            if (arr != null) {
                for (i in 0 until arr.length()) pages.add(arr.optString(i))
            }
            return ChapterOrEpisode(
                number = obj.optInt("number", 1),
                season = obj.optInt("season", 1),
                title = obj.optString("title", "Episode"),
                streamUrl = obj.optString("streamUrl"),
                subtitleUrl = obj.optString("subtitleUrl"),
                textUrl = obj.optString("textUrl"),
                comicPages = pages
            )
        }
    }
}

data class CustomExtensionConfig(
    val id: String,
    val name: String,
    val repoUrl: String,
    val description: String = "Custom JSON Extension",
    val enabled: Boolean = true
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("name", name)
        put("repoUrl", repoUrl)
        put("description", description)
        put("enabled", enabled)
    }

    companion object {
        fun fromJson(obj: JSONObject): CustomExtensionConfig = CustomExtensionConfig(
            id = obj.optString("id"),
            name = obj.optString("name", "Custom Source"),
            repoUrl = obj.optString("repoUrl"),
            description = obj.optString("description", "Custom JSON Extension"),
            enabled = obj.optBoolean("enabled", true)
        )
    }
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
    val subtitleUrl: String = "",
    val textUrl: String = "",
    val comicPages: List<String> = emptyList(),
    val episodes: List<ChapterOrEpisode> = emptyList(),
    val externalUrl: String = "",
    val isLocal: Boolean = false
) {
    fun toJson(): JSONObject {
        val pagesArray = JSONArray()
        comicPages.forEach { pagesArray.put(it) }
        val epsArray = JSONArray()
        episodes.forEach { epsArray.put(it.toJson()) }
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
            put("subtitleUrl", subtitleUrl)
            put("textUrl", textUrl)
            put("comicPages", pagesArray)
            put("episodes", epsArray)
            put("externalUrl", externalUrl)
            put("isLocal", isLocal)
        }
    }

    companion object {
        fun fromJson(obj: JSONObject): MediaItemEntry {
            val pages = mutableListOf<String>()
            val arr = obj.optJSONArray("comicPages")
            if (arr != null) {
                for (i in 0 until arr.length()) pages.add(arr.optString(i))
            }
            val eps = mutableListOf<ChapterOrEpisode>()
            val epsArr = obj.optJSONArray("episodes")
            if (epsArr != null) {
                for (i in 0 until epsArr.length()) {
                    epsArr.optJSONObject(i)?.let { eps.add(ChapterOrEpisode.fromJson(it)) }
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
                subtitleUrl = obj.optString("subtitleUrl"),
                textUrl = obj.optString("textUrl"),
                comicPages = pages,
                episodes = eps,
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
