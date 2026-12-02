package com.example.umix.data

import java.util.UUID

/**
 * Dados exibidos na tela de Perfil. A tela só lê daqui; quem fornece o UserProfile do
 * usuário logado é o AccountRepository (Firebase Auth + Firestore quando configurado,
 * ou sessão em memória quando sem google-services.json).
 */
data class UserProfile(
    val uid: String = "",
    val name: String,
    val username: String,          // sem o "@"
    val email: String,
    val birthDate: String?,        // "dd/MM/aaaa"
    val sign: String?,             // signo (ex.: "virgem")
    val joinedYear: Int,
    val bio: String,
    val isPremium: Boolean,
    val isAdmin: Boolean = false,
    val isBanned: Boolean = false,
    val avatarUrl: String?,
    val bannerUrl: String?,        // capa do topo (header premium)
    val accentColor: String? = null, // cor customizada do perfil premium (ex: "#F4A261")
    val badges: List<String> = emptyList(), // medalhas do perfil (ex: "VIP", "Curador")
    val postCount: Int,
    val followers: Int,
    val following: Int,
    val followingUids: List<String> = emptyList(),
    val artistOfMonth: ArtistOfMonth?,
    val reviews: List<ProfileReview>,
    val playlists: List<Playlist>,
    val communities: List<ProfileCommunity>,
) {
    /** Primeiro nome, usado em "escolhido por ...". */
    val firstName: String get() = name.substringBefore(' ')
}

/** `query` é o termo usado para buscar a foto/capa no iTunes. */
data class ArtistOfMonth(val name: String, val plays: Int, val query: String)

/**
 * Review publicada pelo usuário. `query` acha o álbum real (capa + abrir detalhe) quando
 * `album` ainda não é conhecido; reviews feitas no app já guardam o `album`.
 */
data class ProfileReview(
    val query: String,
    val title: String,
    val artist: String,
    val stars: Int,
    val text: String = "",
    val album: Album? = null,
    val postId: String? = null
)

data class PlaylistTrack(
    val id: Long,
    val title: String,
    val artist: String,
    val albumTitle: String? = null,
    val coverUrl: String? = null,
    val durationMillis: Long? = null,
    val previewUrl: String? = null
)

data class Playlist(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val trackCount: Int,
    val coverUrl: String?,
    val description: String = "",
    val tracks: List<PlaylistTrack> = emptyList()
)

data class ProfileCommunity(
    val id: String = "",
    val name: String,
    val members: Int,
    val highlight: Boolean,      // círculo amarelo (true) ou azul (false)
    val imageUri: String? = null,
    val description: String = "",
    val createdBy: String? = null, // @usuário de quem criou
    val createdByUid: String = "",
    val memberUids: List<String> = emptyList(),
    val memberNames: List<String> = emptyList()
)

/** Post público no feed (avaliações de todos os usuários). */
data class FeedPost(
    val id: String,
    val authorUid: String,
    val authorName: String,
    val authorUsername: String,
    val authorAvatarUrl: String? = null,
    val authorIsPremium: Boolean = false,
    val album: Album,
    val stars: Int,
    val text: String,
    val likesCount: Int = 0,
    val likedBy: List<String> = emptyList(),
    val commentsCount: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

data class PostComment(
    val id: String,
    val postId: String,
    val authorUid: String,
    val authorName: String,
    val authorUsername: String,
    val authorIsPremium: Boolean = false,
    val text: String,
    val createdAt: Long = System.currentTimeMillis()
)

data class CommunityTopic(
    val id: String,
    val communityId: String,
    val title: String,
    val body: String,
    val authorUid: String,
    val authorName: String,
    val authorUsername: String,
    val commentsCount: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

data class PaymentRecord(
    val id: String,
    val uid: String,
    val userEmail: String,
    val username: String,
    val plan: String,
    val method: String,
    val amount: Double,
    val status: String,         // "pending", "approved", "rejected"
    val mpPaymentId: String? = null,
    val qrCode: String? = null,
    val checkoutUrl: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

data class AppNotification(
    val id: String,
    val title: String,
    val body: String,
    val type: String = "info",
    val createdAt: Long = System.currentTimeMillis(),
    val read: Boolean = false
)

/** Perfil de uma conta recém-criada: só o que veio do cadastro, o resto vazio. */
fun newUserProfile(
    name: String,
    username: String,
    email: String,
    birthDigits: String,
    uid: String = UUID.randomUUID().toString(),
    isAdmin: Boolean = false
): UserProfile {
    val birthDate = if (birthDigits.length == 8)
        "${birthDigits.substring(0, 2)}/${birthDigits.substring(2, 4)}/${birthDigits.substring(4)}" else null
    return UserProfile(
        uid = uid,
        name = name,
        username = username,
        email = email,
        birthDate = birthDate,
        sign = zodiacSign(birthDigits),
        joinedYear = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR),
        bio = "",
        isPremium = false,
        isAdmin = isAdmin,
        isBanned = false,
        avatarUrl = null,
        bannerUrl = null,
        postCount = 0,
        followers = 0,
        following = 0,
        followingUids = emptyList(),
        artistOfMonth = null,
        reviews = emptyList(),
        playlists = emptyList(),
        communities = emptyList(),
    )
}

/** Signo a partir de "ddMMaaaa" (só dia e mês importam). */
fun zodiacSign(birthDigits: String): String? {
    if (birthDigits.length < 4) return null
    val day = birthDigits.substring(0, 2).toIntOrNull() ?: return null
    val month = birthDigits.substring(2, 4).toIntOrNull() ?: return null
    val md = month * 100 + day // ex.: 23 de agosto -> 823
    return when {
        md >= 1222 || md <= 119 -> "capricórnio"
        md <= 218 -> "aquário"
        md <= 320 -> "peixes"
        md <= 419 -> "áries"
        md <= 520 -> "touro"
        md <= 620 -> "gêmeos"
        md <= 722 -> "câncer"
        md <= 822 -> "leão"
        md <= 922 -> "virgem"
        md <= 1022 -> "libra"
        md <= 1121 -> "escorpião"
        else -> "sagitário"
    }
}

/** "Maria Clara!" -> "maria_clara" (usado como @). */
fun toHandle(name: String): String =
    java.text.Normalizer.normalize(name.trim().lowercase(), java.text.Normalizer.Form.NFD)
        .replace(Regex("\\p{Mn}+"), "")      // tira acentos
        .replace(Regex("\\s+"), "_")
        .replace(Regex("[^a-z0-9_.]"), "")
        .take(24)

/** Conta ADM de exemplo na sessão (login: junior@umix.com / junior123). */
val sampleUser = UserProfile(
    uid = "uid_junior",
    name = "Junior Souza",
    username = "junior",
    email = "junior@umix.com",
    birthDate = "05/08/2000",
    sign = "leão",
    joinedYear = 2026,
    bio = "Colecionando álbuns e opiniões impopulares. Rock alternativo, MPB e o que tocar no modo shuffle…",
    isPremium = true,
    isAdmin = true,
    avatarUrl = null,
    bannerUrl = null,
    postCount = 2,
    followers = 1200,
    following = 340,
    followingUids = listOf("uid_bruno", "uid_lissandra"),
    artistOfMonth = ArtistOfMonth("Radiohead", 500, "Radiohead OK Computer"),
    reviews = listOf(
        ProfileReview(
            query = "Radiohead OK Computer",
            title = "OK Computer",
            artist = "Radiohead",
            stars = 5,
            text = "Um clássico absoluto que continua atual décadas depois.",
            postId = "post_junior_1"
        ),
        ProfileReview(
            query = "Tame Impala Currents",
            title = "Currents",
            artist = "Tame Impala",
            stars = 4,
            text = "Produção impecável, sintetizadores hipnóticos do começo ao fim.",
            postId = "post_junior_2"
        ),
    ),
    playlists = listOf(
        Playlist(
            id = "pl_crush",
            name = "pensando no crush",
            trackCount = 2,
            coverUrl = null,
            description = "Para ouvir olhando pela janela.",
            tracks = listOf(
                PlaylistTrack(101, "Let It Happen", "Tame Impala", "Currents", durationMillis = 466000),
                PlaylistTrack(102, "Karma Police", "Radiohead", "OK Computer", durationMillis = 261000)
            )
        ),
        Playlist(
            id = "pl_onibus",
            name = "pra chorar no ônibus",
            trackCount = 1,
            coverUrl = null,
            description = "Melancolia no fone de ouvido.",
            tracks = listOf(
                PlaylistTrack(103, "No Surprises", "Radiohead", "OK Computer", durationMillis = 229000)
            )
        ),
    ),
    communities = listOf(
        ProfileCommunity(
            id = "comm_rock",
            name = "Rock clássico",
            members = 3200,
            highlight = true,
            description = "Discutindo guitarras, vinis e álbuns históricos do rock.",
            createdBy = "junior",
            createdByUid = "uid_junior",
            memberUids = listOf("uid_junior", "uid_bruno"),
            memberNames = listOf("Junior Souza", "Bruno Assis")
        ),
        ProfileCommunity(
            id = "comm_vinil",
            name = "Vinil & café",
            members = 1100,
            highlight = false,
            description = "Colecionadores de LP, prensagens e recomendações de domingo.",
            createdBy = "bruno",
            createdByUid = "uid_bruno",
            memberUids = listOf("uid_junior", "uid_bruno"),
            memberNames = listOf("Junior Souza", "Bruno Assis")
        ),
        ProfileCommunity(
            id = "comm_mpb",
            name = "MPB raiz",
            members = 860,
            highlight = true,
            description = "Clássicos e novidades da música popular brasileira.",
            createdBy = "clara_mpb",
            createdByUid = "uid_clara",
            memberUids = listOf("uid_junior", "uid_clara"),
            memberNames = listOf("Junior Souza", "Clara Mendes")
        ),
    ),
)

val sampleOtherUsers = listOf(
    UserProfile(
        uid = "uid_bruno",
        name = "Bruno Assis",
        username = "bruno",
        email = "bruno@umix.com",
        birthDate = "14/03/1999",
        sign = "peixes",
        joinedYear = 2025,
        bio = "Pop, R&B e lançamentos da sexta-feira. Sempre de olho nas novidades!",
        isPremium = true,
        isAdmin = true,
        avatarUrl = null,
        bannerUrl = null,
        postCount = 14,
        followers = 840,
        following = 210,
        artistOfMonth = ArtistOfMonth("Anitta", 310, "Anitta Versions of Me"),
        reviews = listOf(
            ProfileReview(
                query = "Anitta Equilibrium",
                title = "Equilibrium",
                artist = "Anitta",
                stars = 4,
                text = "“Equilibrium” prova que o retorno não precisa repetir a fórmula.",
                postId = "post_bruno_1"
            )
        ),
        playlists = listOf(
            Playlist("pl_bruno_1", "Sextou Pop", 1, null, "Hits para animar o fim de semana.")
        ),
        communities = listOf(sampleUser.communities[0], sampleUser.communities[1])
    ),
    UserProfile(
        uid = "uid_lissandra",
        name = "Lissandra Esther",
        username = "lissandra",
        email = "lissandra@umix.com",
        birthDate = "10/10/2002",
        sign = "libra",
        joinedYear = 2026,
        bio = "Amante de indie rock, pop alternativo e novidades musicais.",
        isPremium = true,
        isAdmin = true,
        avatarUrl = null,
        bannerUrl = null,
        postCount = 5,
        followers = 650,
        following = 180,
        artistOfMonth = null,
        reviews = emptyList(),
        playlists = emptyList(),
        communities = emptyList()
    ),
    UserProfile(
        uid = "uid_clara",
        name = "Clara Mendes",
        username = "clara_mpb",
        email = "clara@umix.com",
        birthDate = "22/09/2001",
        sign = "virgem",
        joinedYear = 2026,
        bio = "MPB, K-Pop e trilhas sonoras. Avaliando cada faixa com carinho.",
        isPremium = false,
        isAdmin = false,
        avatarUrl = null,
        bannerUrl = null,
        postCount = 9,
        followers = 430,
        following = 195,
        artistOfMonth = ArtistOfMonth("BTS", 420, "BTS Proof"),
        reviews = listOf(
            ProfileReview(
                query = "BTS Arirang",
                title = "Arirang",
                artist = "BTS",
                stars = 5,
                text = "Vocal e produção absurdos! Melhor lançamento do semestre.",
                postId = "post_clara_1"
            )
        ),
        playlists = emptyList(),
        communities = listOf(sampleUser.communities[2])
    )
)
