package com.example.umix.data

import kotlinx.serialization.Serializable

@Serializable
data class ItunesResponse(
    val resultCount: Int = 0,
    val results: List<ItunesItem> = emptyList()
)

@Serializable
data class ItunesItem(
    val wrapperType: String? = null,
    val collectionId: Long? = null,
    val collectionName: String? = null,
    val artistName: String? = null,
    val artworkUrl100: String? = null,
    val releaseDate: String? = null,
    val trackCount: Int? = null,
    val primaryGenreName: String? = null,
    // Campos presentes quando wrapperType = "track" (busca/lookup com entity=song)
    val trackId: Long? = null,
    val kind: String? = null,           // "song", "music-video"...
    val trackName: String? = null,
    val previewUrl: String? = null,
    val trackNumber: Int? = null,
    val discNumber: Int? = null,
    val trackTimeMillis: Long? = null
)
