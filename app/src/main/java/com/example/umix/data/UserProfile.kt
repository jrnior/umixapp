package com.example.umix.data

/**
 * Dados exibidos na tela de Perfil. A tela só lê daqui; quem fornece o UserProfile do
 * usuário logado é o AccountRepository (hoje em sessão, no futuro o banco na nuvem).
 */
data class UserProfile(
    val name: String,
    val username: String,          // sem o "@"
    val email: String,
    val birthDate: String?,        // "dd/MM/aaaa"
    val sign: String?,             // signo (ex.: "virgem")
    val joinedYear: Int,
    val bio: String,
    val isPremium: Boolean,
    val avatarUrl: String?,
    val bannerUrl: String?,        // capa do topo (header premium)
    val postCount: Int,
    val followers: Int,
    val following: Int,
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
    val album: Album? = null
)

data class Playlist(val name: String, val trackCount: Int, val coverUrl: String?)

data class ProfileCommunity(
    val name: String,
    val members: Int,
    val highlight: Boolean,      // círculo amarelo (true) ou azul (false)
    val imageUri: String? = null,
    val description: String = "",
    val createdBy: String? = null // @usuário de quem criou
)

/** Perfil de uma conta recém-criada: só o que veio do cadastro, o resto vazio. */
fun newUserProfile(name: String, username: String, email: String, birthDigits: String): UserProfile {
    val birthDate = if (birthDigits.length == 8)
        "${birthDigits.substring(0, 2)}/${birthDigits.substring(2, 4)}/${birthDigits.substring(4)}" else null
    return UserProfile(
        name = name,
        username = username,
        email = email,
        birthDate = birthDate,
        sign = zodiacSign(birthDigits),
        joinedYear = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR),
        bio = "",
        isPremium = false,
        avatarUrl = null,
        bannerUrl = null,
        postCount = 0,
        followers = 0,
        following = 0,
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

/** Conta de exemplo já existente na sessão (login: junior@umix.com / junior123). */
val sampleUser = UserProfile(
    name = "Junior Gomes",
    username = "junior",
    email = "junior@umix.com",
    birthDate = "05/08/2000",
    sign = "leão",
    joinedYear = 2026,
    bio = "Colecionando álbuns e opiniões impopulares. Rock alternativo, MPB e o que tocar no modo shuffle…",
    isPremium = true,
    avatarUrl = null,
    bannerUrl = null,
    postCount = 58,
    followers = 1200,
    following = 340,
    artistOfMonth = ArtistOfMonth("Radiohead", 500, "Radiohead OK Computer"),
    reviews = listOf(
        ProfileReview("Radiohead OK Computer", "OK Computer", "Radiohead", 5),
        ProfileReview("Tame Impala Currents", "Currents", "Tame Impala", 4),
    ),
    playlists = listOf(
        Playlist("pensando no crush", 50, null),
        Playlist("pra chorar no ônibus", 19, null),
    ),
    communities = listOf(
        ProfileCommunity("Rock clássico", 3200, highlight = true),
        ProfileCommunity("Vinil & café", 1100, highlight = false),
        ProfileCommunity("MPB raiz", 860, highlight = true),
    ),
)
