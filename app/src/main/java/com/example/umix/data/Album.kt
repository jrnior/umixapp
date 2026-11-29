package com.example.umix.data

data class Album(
    val id: Long,
    val title: String,
    val artist: String,
    val coverUrl: String?,
    val year: String?,
    val genre: String?,
    val trackCount: Int?
) {
    /** Capa em alta resolução (tela de detalhe). A iTunes devolve a mesma URL em vários tamanhos. */
    val largeCoverUrl: String?
        get() = coverUrl?.replace("300x300bb", "600x600bb")
}

/** Música avulsa (resultado da busca por gênero). */
data class Song(
    val id: Long,
    val name: String,
    val artist: String,
    val albumId: Long?,
    val albumTitle: String?,
    val coverUrl: String?,
    val year: String?,
    val genre: String?,
    val previewUrl: String?   // trecho de 30 s (para tocar no futuro)
) {
    /** Álbum da música, para abrir a tela de produto. */
    fun album(): Album? = albumId?.let {
        Album(
            id = it,
            title = albumTitle ?: name,
            artist = artist,
            coverUrl = coverUrl,
            year = year,
            genre = genre,
            trackCount = null
        )
    }
}

data class Track(
    val id: Long,
    val number: Int,
    val disc: Int,
    val name: String,
    val durationMillis: Long?,
    val previewUrl: String?   // prévia de 30 s do iTunes (null se a loja não oferece)
)
