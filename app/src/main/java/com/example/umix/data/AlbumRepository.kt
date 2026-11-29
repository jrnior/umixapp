package com.example.umix.data

import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlin.coroutines.cancellation.CancellationException

class AlbumRepository(
    private val api: ItunesApi = NetworkModule.itunesApi
) {
    suspend fun search(term: String, limit: Int = 25): Result<List<Album>> = try {
        val albums = api.searchAlbums(term, limit = limit).results.mapNotNull { it.toAlbum() }
        Result.success(albums)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    /**
     * Para cada termo, o primeiro álbum encontrado (ou null se não achou / falhou).
     * Usado para trocar os dados de exemplo das telas por capas e dados reais.
     */
    suspend fun firstMatches(terms: List<String>): List<Album?> = coroutineScope {
        terms.map { term ->
            async { search(term, limit = 1).getOrNull()?.firstOrNull() }
        }.awaitAll()
    }

    /**
     * Busca músicas avulsas pelo termo (para adicionar em playlists).
     */
    suspend fun searchSongs(term: String, limit: Int = 20): Result<List<Song>> = try {
        val songs = api.searchSongs(term, limit = limit).results.mapNotNull { it.toSong() }
        Result.success(songs.distinctBy { it.id })
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    /**
     * Músicas de um gênero. Tenta primeiro pelo índice de gênero do iTunes e, se não vier nada,
     * cai para uma busca comum pelo termo (ex.: "sertanejo").
     */
    suspend fun songsByGenre(term: String, limit: Int = 25): Result<List<Song>> = try {
        val byGenre = api.searchSongs(term, attribute = "genreIndex", limit = limit).results.mapNotNull { it.toSong() }
        val songs = byGenre.ifEmpty {
            api.searchSongs(term, limit = limit).results.mapNotNull { it.toSong() }
        }
        Result.success(songs.distinctBy { it.id })
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    /** Faixas de um álbum, ordenadas por disco e número. */
    suspend fun tracks(albumId: Long): Result<List<Track>> = try {
        val tracks = api.lookupTracks(albumId).results
            .filter { it.wrapperType == "track" }
            .mapIndexed { index, item ->
                val number = item.trackNumber ?: (index + 1)
                val disc = item.discNumber ?: 1
                Track(
                    id = item.trackId ?: (disc * 1000L + number),
                    number = number,
                    disc = disc,
                    name = item.trackName.orEmpty(),
                    durationMillis = item.trackTimeMillis,
                    previewUrl = item.previewUrl
                )
            }
            .sortedWith(compareBy({ it.disc }, { it.number }))
        Result.success(tracks)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
}

private fun ItunesItem.toSong(): Song? {
    val id = trackId ?: return null
    if (kind != null && kind != "song") return null
    return Song(
        id = id,
        name = trackName.orEmpty(),
        artist = artistName.orEmpty(),
        albumId = collectionId,
        albumTitle = collectionName,
        coverUrl = artworkUrl100?.replace("100x100bb", "300x300bb"),
        year = releaseDate?.take(4),
        genre = primaryGenreName,
        previewUrl = previewUrl
    )
}

private fun ItunesItem.toAlbum(): Album? {
    val id = collectionId ?: return null
    return Album(
        id = id,
        title = collectionName.orEmpty(),
        artist = artistName.orEmpty(),
        coverUrl = artworkUrl100?.replace("100x100bb", "300x300bb"),
        year = releaseDate?.take(4),
        genre = primaryGenreName,
        trackCount = trackCount
    )
}
