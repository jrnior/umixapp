package com.example.umix.data

import retrofit2.http.GET
import retrofit2.http.Query

interface ItunesApi {
    @GET("search")
    suspend fun searchAlbums(
        @Query("term") term: String,
        @Query("entity") entity: String = "album",
        @Query("country") country: String = "BR",
        @Query("limit") limit: Int = 25
    ): ItunesResponse

    /**
     * Músicas. Com attribute = "genreIndex" o termo é comparado ao gênero da faixa
     * (ex.: term = "Rock"); sem attribute, é uma busca comum por nome/artista.
     * Parâmetros nulos são omitidos pelo Retrofit.
     */
    @GET("search")
    suspend fun searchSongs(
        @Query("term") term: String,
        @Query("attribute") attribute: String? = null,
        @Query("entity") entity: String = "song",
        @Query("media") media: String = "music",
        @Query("country") country: String = "BR",
        @Query("limit") limit: Int = 25
    ): ItunesResponse

    /** Retorna o álbum (wrapperType = "collection") seguido das faixas (wrapperType = "track"). */
    @GET("lookup")
    suspend fun lookupTracks(
        @Query("id") albumId: Long,
        @Query("entity") entity: String = "song",
        @Query("country") country: String = "BR"
    ): ItunesResponse
}
