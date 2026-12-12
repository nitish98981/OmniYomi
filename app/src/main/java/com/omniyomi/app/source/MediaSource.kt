package com.omniyomi.app.source

import com.omniyomi.app.model.MediaItemEntry
import com.omniyomi.app.model.MediaType

/**
 * Aniyomi-inspired modular Source interface.
 * Aap yahan koi bhi legal API, OPDS catalog, ya licensed feed plug-in kar sakte hain.
 */
interface MediaSource {
    val id: String
    val name: String
    val description: String
    val supportedTypes: List<MediaType>

    suspend fun getPopular(page: Int = 1): List<MediaItemEntry>
    suspend fun search(query: String, page: Int = 1): List<MediaItemEntry>
}

object SourceRegistry {
    val sources: List<MediaSource> = listOf(
        JikanAnimeSource(),
        JikanMangaSource(),
        GutendexNovelSource(),
        OpenCinemaSource()
    )
}
