package com.omniyomi.app.source

import com.omniyomi.app.model.MediaItemEntry
import com.omniyomi.app.model.MediaType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

object LegalHttp {
    val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    suspend fun getText(url: String): String = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "OmniYomi/1.0 (Android Legal Media Hub)")
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("HTTP ${response.code}: ${response.message}")
            }
            response.body?.string().orEmpty()
        }
    }
}

class JikanAnimeSource : MediaSource {
    override val id = "jikan_anime"
    override val name = "Anime (MAL)"
    override val description = "Legal Anime & Movie catalog powered by Jikan / MyAnimeList API"
    override val supportedTypes = listOf(MediaType.ANIME, MediaType.MOVIE)

    override suspend fun getPopular(page: Int): List<MediaItemEntry> {
        val json = LegalHttp.getText("https://api.jikan.moe/v4/top/anime?page=$page&limit=20&sfw=true")
        return parseAnimeList(json)
    }

    override suspend fun search(query: String, page: Int): List<MediaItemEntry> {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val json = LegalHttp.getText("https://api.jikan.moe/v4/anime?q=$encoded&page=$page&limit=20&sfw=true")
        return parseAnimeList(json)
    }

    private fun parseAnimeList(raw: String): List<MediaItemEntry> {
        val root = JSONObject(raw)
        val data = root.optJSONArray("data") ?: return emptyList()
        val list = mutableListOf<MediaItemEntry>()
        for (i in 0 until data.length()) {
            val item = data.optJSONObject(i) ?: continue
            val malId = item.optInt("mal_id")
            val title = item.optString("title", "Untitled Anime")
            val synopsis = item.optString("synopsis", "No synopsis available.")
            val rawType = item.optString("type", "TV")
            val episodes = item.optInt("episodes", 0)
            val scoreVal = item.optDouble("score", 0.0)
            val cover = item.optJSONObject("images")
                ?.optJSONObject("jpg")
                ?.optString("large_image_url")
                .orEmpty()

            list.add(
                MediaItemEntry(
                    id = "mal_anime_$malId",
                    sourceId = id,
                    title = title,
                    type = if (rawType.equals("Movie", true)) MediaType.MOVIE else MediaType.ANIME,
                    coverUrl = cover,
                    description = synopsis,
                    score = if (scoreVal > 0) String.format("%.1f", scoreVal) else "",
                    subtitle = "$rawType • ${if (episodes > 0) "$episodes eps" else "Ongoing"}",
                    externalUrl = item.optString("url")
                )
            )
        }
        return list
    }
}

class JikanMangaSource : MediaSource {
    override val id = "jikan_manga"
    override val name = "Manga / Manhwa"
    override val description = "Legal Manga, Manhwa & Light Novel catalog via Jikan API"
    override val supportedTypes = listOf(MediaType.MANGA, MediaType.MANHWA, MediaType.NOVEL)

    override suspend fun getPopular(page: Int): List<MediaItemEntry> {
        val json = LegalHttp.getText("https://api.jikan.moe/v4/top/manga?page=$page&limit=20&sfw=true")
        return parseMangaList(json)
    }

    override suspend fun search(query: String, page: Int): List<MediaItemEntry> {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val json = LegalHttp.getText("https://api.jikan.moe/v4/manga?q=$encoded&page=$page&limit=20&sfw=true")
        return parseMangaList(json)
    }

    private fun parseMangaList(raw: String): List<MediaItemEntry> {
        val root = JSONObject(raw)
        val data = root.optJSONArray("data") ?: return emptyList()
        val list = mutableListOf<MediaItemEntry>()
        for (i in 0 until data.length()) {
            val item = data.optJSONObject(i) ?: continue
            val malId = item.optInt("mal_id")
            val title = item.optString("title", "Untitled")
            val synopsis = item.optString("synopsis", "No synopsis available.")
            val rawType = item.optString("type", "Manga")
            val chapters = item.optInt("chapters", 0)
            val scoreVal = item.optDouble("score", 0.0)
            val cover = item.optJSONObject("images")
                ?.optJSONObject("jpg")
                ?.optString("large_image_url")
                .orEmpty()

            val mappedType = when {
                rawType.contains("Manhwa", true) || rawType.contains("Manhua", true) -> MediaType.MANHWA
                rawType.contains("Novel", true) -> MediaType.NOVEL
                else -> MediaType.MANGA
            }

            list.add(
                MediaItemEntry(
                    id = "mal_manga_$malId",
                    sourceId = id,
                    title = title,
                    type = mappedType,
                    coverUrl = cover,
                    description = synopsis,
                    score = if (scoreVal > 0) String.format("%.1f", scoreVal) else "",
                    subtitle = "$rawType • ${if (chapters > 0) "$chapters ch" else "Ongoing"}",
                    externalUrl = item.optString("url")
                )
            )
        }
        return list
    }
}

class GutendexNovelSource : MediaSource {
    override val id = "gutendex_novels"
    override val name = "Novels (Free)"
    override val description = "70,000+ free legal public-domain Novels from Project Gutenberg"
    override val supportedTypes = listOf(MediaType.NOVEL)

    override suspend fun getPopular(page: Int): List<MediaItemEntry> {
        val json = LegalHttp.getText("https://gutendex.com/books/?languages=en&page=$page")
        return parseBooks(json)
    }

    override suspend fun search(query: String, page: Int): List<MediaItemEntry> {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val json = LegalHttp.getText("https://gutendex.com/books/?search=$encoded&page=$page")
        return parseBooks(json)
    }

    private fun parseBooks(raw: String): List<MediaItemEntry> {
        val root = JSONObject(raw)
        val results = root.optJSONArray("results") ?: return emptyList()
        val list = mutableListOf<MediaItemEntry>()
        for (i in 0 until results.length()) {
            val book = results.optJSONObject(i) ?: continue
            val bookId = book.optInt("id")
            val title = book.optString("title", "Untitled Novel")
            val authorsArr = book.optJSONArray("authors")
            val author = if (authorsArr != null && authorsArr.length() > 0) {
                authorsArr.optJSONObject(0)?.optString("name", "Unknown Author").orEmpty()
            } else {
                "Public Domain Author"
            }

            val formats = book.optJSONObject("formats") ?: JSONObject()
            val cover = formats.optString("image/jpeg")
            val textUrl = listOf(
                formats.optString("text/plain; charset=utf-8"),
                formats.optString("text/plain; charset=us-ascii"),
                formats.optString("text/plain")
            ).firstOrNull { it.startsWith("http") && !it.endsWith(".zip") }.orEmpty()

            val subjectsArr = book.optJSONArray("subjects")
            val subjects = buildList {
                if (subjectsArr != null) {
                    for (j in 0 until minOf(3, subjectsArr.length())) {
                        add(subjectsArr.optString(j))
                    }
                }
            }.joinToString(" • ")

            list.add(
                MediaItemEntry(
                    id = "gutenberg_$bookId",
                    sourceId = id,
                    title = title,
                    type = MediaType.NOVEL,
                    coverUrl = cover,
                    description = if (subjects.isNotBlank()) {
                        "Author: $author\n\nGenres/Topics: $subjects\n\nFree public-domain edition via Project Gutenberg."
                    } else {
                        "Author: $author\n\nFree public-domain edition via Project Gutenberg."
                    },
                    score = "FREE",
                    subtitle = author,
                    textUrl = textUrl,
                    externalUrl = "https://www.gutenberg.org/ebooks/$bookId"
                )
            )
        }
        return list
    }
}

class OpenCinemaSource : MediaSource {
    override val id = "open_cinema"
    override val name = "Movies & Cartoons"
    override val description = "Creative Commons & Open-License animated cartoons and films (Direct In-App Streaming)"
    override val supportedTypes = listOf(MediaType.CARTOON, MediaType.MOVIE)

    private val catalog = listOf(
        MediaItemEntry(
            id = "open_big_buck_bunny",
            sourceId = id,
            title = "Big Buck Bunny",
            type = MediaType.CARTOON,
            coverUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/images/BigBuckBunny.jpg",
            description = "Blender Foundation ka iconic Creative Commons 3D animated comedy short film. Direct in-app Media3 ExoPlayer me HD play karein!",
            score = "CC-BY",
            subtitle = "Cartoon • 10 min • Open License",
            streamUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4",
            externalUrl = "https://peach.blender.org/"
        ),
        MediaItemEntry(
            id = "open_sintel",
            sourceId = id,
            title = "Sintel",
            type = MediaType.MOVIE,
            coverUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/images/Sintel.jpg",
            description = "Ek fantasy animated movie jisme Sintel apne kho gaye baby dragon Scales ko dhoondhne ki journey par nikalti hai. (Blender Open Movie - CC-BY)",
            score = "CC-BY",
            subtitle = "Animated Movie • 15 min",
            streamUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/Sintel.mp4",
            externalUrl = "https://durian.blender.org/"
        ),
        MediaItemEntry(
            id = "open_elephants_dream",
            sourceId = id,
            title = "Elephants Dream",
            type = MediaType.CARTOON,
            coverUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/images/ElephantsDream.jpg",
            description = "Duniya ki pehli open-source 3D animated sci-fi short film. Proog aur Emo ki surreal machine-world story.",
            score = "CC-BY",
            subtitle = "Sci-Fi Cartoon • 11 min",
            streamUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ElephantsDream.mp4",
            externalUrl = "https://orange.blender.org/"
        ),
        MediaItemEntry(
            id = "open_tears_of_steel",
            sourceId = id,
            title = "Tears of Steel",
            type = MediaType.MOVIE,
            coverUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/images/TearsOfSteel.jpg",
            description = "Amsterdam me set ek sci-fi VFX live-action short movie jahan warriors aur scientists duniya ko destructive robots se bachate hain.",
            score = "CC-BY",
            subtitle = "Sci-Fi Movie • 12 min",
            streamUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/TearsOfSteel.mp4",
            externalUrl = "https://mango.blender.org/"
        )
    )

    override suspend fun getPopular(page: Int): List<MediaItemEntry> = catalog

    override suspend fun search(query: String, page: Int): List<MediaItemEntry> {
        return catalog.filter {
            it.title.contains(query, ignoreCase = true) ||
                it.description.contains(query, ignoreCase = true)
        }
    }
}
