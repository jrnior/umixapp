package com.example.umix.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.example.umix.data.Album
import com.example.umix.data.AlbumRepository
import com.example.umix.data.Playlist
import com.example.umix.data.ProfileCommunity
import com.example.umix.data.ProfileReview
import com.example.umix.data.UserProfile
import com.example.umix.ui.components.AlbumArt
import com.example.umix.ui.theme.*

/** Capas reais (iTunes) usadas no perfil. Fica no app para sobreviver à troca de abas. */
class ProfileUiState {
    var reviewAlbums by mutableStateOf<Map<String, Album?>>(emptyMap()) // query -> álbum
    var artistAlbum by mutableStateOf<Album?>(null)
    var loadedFor by mutableStateOf<String?>(null) // username já carregado
}

private val BannerHeight = 118.dp
private val AvatarSize = 88.dp
private val AvatarOverlap = 44.dp

// Cores de reserva para capas sem imagem
private val PlaylistFallbacks = listOf(
    listOf(Color(0xFF6F5BA8), Color(0xFF232B54)),
    listOf(Color(0xFF7D9A86), Color(0xFF2E3A33)),
)

@Composable
fun ProfileScreen(
    user: UserProfile,
    state: ProfileUiState,
    onAlbumClick: (Album) -> Unit,
    onReviewClick: (ProfileReview, Album?) -> Unit,
    onEvaluateClick: () -> Unit,
    onCreateCommunityClick: () -> Unit,
    onCommunityClick: (ProfileCommunity) -> Unit = {},
    onCreatePlaylistClick: () -> Unit = {},
    onPlaylistClick: (Playlist) -> Unit = {},
    onAdminClick: () -> Unit = {},
    onFeedClick: () -> Unit = {},
    onEditProfileClick: () -> Unit,
    onFollowListClick: (FollowTab) -> Unit = {},
    onLogout: () -> Unit
) {
    val context = LocalContext.current

    LaunchedEffect(user.username) {
        if (state.loadedFor == user.username) return@LaunchedEffect
        val repository = AlbumRepository()
        val queries = user.reviews.filter { it.album == null }.map { it.query }
        val reviews = repository.firstMatches(queries)
        val artist = user.artistOfMonth?.let { repository.firstMatches(listOf(it.query)).first() }
        state.reviewAlbums = state.reviewAlbums + queries.zip(reviews)
        state.artistAlbum = artist
        if (reviews.any { it != null } || artist != null) state.loadedFor = user.username
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(UmixCream)
            .verticalScroll(rememberScrollState())
            .padding(bottom = 112.dp) // espaço para a barra de navegação flutuante
    ) {
        // ---------- Banner + avatar ----------
        Box(Modifier.fillMaxWidth()) {
            Banner(user.bannerUrl)
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (user.isAdmin) {
                    BannerAction(Icons.Outlined.AdminPanelSettings, "Painel ADM", onAdminClick)
                }
                BannerAction(Icons.Outlined.Edit, "Editar perfil", onEditProfileClick)
                BannerAction(Icons.AutoMirrored.Outlined.Logout, "Sair", onLogout)
            }
            Avatar(
                name = user.name,
                url = user.avatarUrl,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 12.dp)
                    .offset(y = AvatarOverlap)
            )
        }
        Spacer(Modifier.height(AvatarOverlap + 6.dp))

        Column(Modifier.padding(horizontal = 18.dp)) {
            // ---------- Nome + selo premium ----------
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = user.name,
                    style = TextStyle(fontFamily = Fraunces, fontWeight = FontWeight.Bold, fontSize = 20.sp),
                    color = UmixTextDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (user.isPremium) {
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "premium",
                        style = TextStyle(fontFamily = Mono, fontWeight = FontWeight.Normal, fontSize = 9.sp),
                        color = UmixYellowBright,
                        modifier = Modifier
                            .offset(y = (-6).dp)
                            .background(UmixNavy, CircleShape)
                            .padding(horizontal = 12.dp, vertical = 2.dp)
                    )
                }
                user.badges.forEach { badge ->
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = badge,
                        style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.Bold, fontSize = 9.sp),
                        color = UmixNavy,
                        modifier = Modifier
                            .offset(y = (-6).dp)
                            .background(UmixYellowBright, RoundedCornerShape(6.dp))
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }

            // ---------- signo · entrou em · @usuário ----------
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                val meta = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.Normal, fontSize = 10.sp)
                Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = UmixAccentBlue, modifier = Modifier.size(13.dp))
                Spacer(Modifier.width(6.dp))
                val parts = listOfNotNull(user.sign, "entrou em ${user.joinedYear}", "@${user.username}")
                Text(
                    text = parts.joinToString("   ·   "),
                    style = meta,
                    color = UmixTextSoft,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // ---------- Bio ----------
            Spacer(Modifier.height(10.dp))
            if (user.bio.isNotBlank()) {
                Text(
                    text = user.bio,
                    style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.Normal, fontSize = 11.sp, lineHeight = 16.sp),
                    color = UmixTextDark,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            } else {
                // Conta nova: convite para completar o perfil
                Text(
                    text = "+ Adicione uma bio para se apresentar",
                    style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.Medium, fontSize = 11.sp),
                    color = UmixAccentBlue,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onEditProfileClick)
                        .padding(vertical = 2.dp)
                )
            }

            // ---------- Números ----------
            Spacer(Modifier.height(14.dp))
            Row {
                Stat(formatCount(user.postCount), "posts")
                Stat(formatCount(user.followers), "seguidores", onClick = { onFollowListClick(FollowTab.Followers) })
                Stat(formatCount(user.following), "seguindo", onClick = { onFollowListClick(FollowTab.Following) })
            }

            // ---------- Avaliar ----------
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .clip(CircleShape)
                    .background(UmixNavy)
                    .clickable(onClick = onEvaluateClick),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Star, contentDescription = null, tint = UmixYellowBright, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Avaliar um álbum",
                    style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.SemiBold, fontSize = 13.sp),
                    color = UmixYellowBright
                )
            }

            // ---------- Artista do mês ----------
            user.artistOfMonth?.let { artist ->
                Spacer(Modifier.height(16.dp))
                ProfileSectionTitle("Artista do mês")
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(UmixNavy)
                        .clickable(enabled = state.artistAlbum != null) { state.artistAlbum?.let(onAlbumClick) }
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AlbumArt(
                        colors = listOf(UmixAccentBlue, UmixNavDark),
                        modifier = Modifier.size(50.dp),
                        shape = CircleShape,
                        iconSize = 20.dp,
                        imageUrl = state.artistAlbum?.coverUrl
                    )
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text(
                            text = "escolhido por ${user.firstName}",
                            style = TextStyle(fontFamily = Mono, fontWeight = FontWeight.Normal, fontSize = 9.sp),
                            color = UmixYellowBright
                        )
                        Text(
                            text = artist.name,
                            style = TextStyle(fontFamily = Fraunces, fontWeight = FontWeight.Bold, fontSize = 16.sp),
                            color = UmixWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "ouvida ${artist.plays}x este mês",
                            style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.Normal, fontSize = 10.sp),
                            color = Color(0xFFB3B9D6)
                        )
                    }
                }
            }

            // ---------- Posts ----------
            if (user.reviews.isEmpty()) {
                Spacer(Modifier.height(18.dp))
                ProfileSectionTitle("Posts", onSeeMore = onFeedClick)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Nenhuma avaliação ainda. Toque em “Avaliar um álbum” para publicar a primeira.",
                    style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.Normal, fontSize = 11.sp, lineHeight = 16.sp),
                    color = UmixTextSoft
                )
            } else {
                Spacer(Modifier.height(18.dp))
                ProfileSectionTitle("Posts", onSeeMore = onFeedClick)
                Spacer(Modifier.height(10.dp))
                user.reviews.forEachIndexed { index, review ->
                    if (index > 0) {
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 14.dp),
                            thickness = 1.dp,
                            color = UmixDivider
                        )
                    }
                    val real = review.album ?: state.reviewAlbums[review.query]
                    PostRow(review, real, onClick = { onReviewClick(review, real) })
                }
                HorizontalDivider(
                    modifier = Modifier.padding(top = 14.dp),
                    thickness = 1.dp,
                    color = UmixDivider
                )
            }

            // ---------- Playlists ----------
            Spacer(Modifier.height(16.dp))
            ProfileSectionTitle("Playlists", onSeeMore = onCreatePlaylistClick, seeMoreLabel = "+ nova")
            Spacer(Modifier.height(10.dp))
            if (user.playlists.isEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(UmixCardYellow)
                        .clickable(onClick = onCreatePlaylistClick)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, tint = UmixNavy, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "Criar sua primeira playlist",
                        style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.SemiBold, fontSize = 12.sp),
                        color = UmixTextDark
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    user.playlists.chunked(2).forEachIndexed { rowIndex, row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            row.forEachIndexed { i, playlist ->
                                PlaylistCard(
                                    playlist = playlist,
                                    fallback = PlaylistFallbacks[(rowIndex * 2 + i) % PlaylistFallbacks.size],
                                    modifier = Modifier.weight(1f),
                                    onClick = { onPlaylistClick(playlist) }
                                )
                            }
                            if (row.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }

            // ---------- Comunidades favoritadas ----------
            // Sempre visível: mesmo sem comunidades o usuário pode criar uma
            Spacer(Modifier.height(18.dp))
            ProfileSectionTitle("Comunidades favoritadas")
        }
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            CreateCommunityCircle(onClick = onCreateCommunityClick)
            user.communities.forEach { CommunityCircle(it, onClick = { onCommunityClick(it) }) }
        }
    }
}

// ---------- Banner / avatar ----------
@Composable
private fun BannerAction(icon: androidx.compose.ui.graphics.vector.ImageVector, description: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(UmixNavy.copy(alpha = 0.55f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = description, tint = UmixWhite, modifier = Modifier.size(17.dp))
    }
}

@Composable
internal fun Banner(url: String?) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Brush.linearGradient(listOf(UmixAccentBlue, UmixNavDark)))
    ) {
        if (url != null) {
            AsyncImage(
                model = url,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
        }
        // Altura do banner + área da barra de status (o app é edge-to-edge)
        Spacer(
            Modifier
                .statusBarsPadding()
                .height(BannerHeight)
        )
    }
}

@Composable
internal fun Avatar(name: String, url: String?, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(AvatarSize)
            .clip(CircleShape)
            .background(UmixCardYellow)
            .border(3.dp, UmixCream, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = name.firstOrNull()?.uppercase() ?: "?",
            style = TextStyle(fontFamily = Fraunces, fontWeight = FontWeight.Bold, fontSize = 34.sp),
            color = UmixNavy
        )
        if (url != null) {
            AsyncImage(
                model = url,
                contentDescription = "Foto de perfil",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().clip(CircleShape)
            )
        }
    }
}

// ---------- Blocos ----------
@Composable
private fun Stat(value: String, label: String, width: Dp = 84.dp, onClick: (() -> Unit)? = null) {
    Column(
        Modifier
            .width(width)
            .clip(RoundedCornerShape(8.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
    ) {
        Text(
            text = value,
            style = TextStyle(fontFamily = Fraunces, fontWeight = FontWeight.Bold, fontSize = 15.sp),
            color = UmixTextDark
        )
        Text(
            text = label,
            style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.Normal, fontSize = 9.sp),
            color = UmixTextSoft
        )
    }
}

@Composable
private fun ProfileSectionTitle(
    text: String,
    onSeeMore: (() -> Unit)? = null,
    seeMoreLabel: String = "ver mais"
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = text,
            style = TextStyle(fontFamily = Fraunces, fontWeight = FontWeight.Bold, fontSize = 15.sp),
            color = UmixTextDark
        )
        if (onSeeMore != null) {
            Text(
                text = seeMoreLabel,
                style = UmixText.SeeMore,
                modifier = Modifier
                    .clickable(onClick = onSeeMore)
                    .padding(vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun PostRow(review: ProfileReview, real: Album?, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AlbumArt(
            colors = listOf(UmixCardYellow, UmixYellowBright),
            modifier = Modifier.size(42.dp),
            shape = RoundedCornerShape(8.dp),
            iconSize = 18.dp,
            imageUrl = real?.coverUrl
        )
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = real?.title ?: review.title,
                style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.SemiBold, fontSize = 12.sp),
                color = UmixTextDark,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = real?.artist ?: review.artist,
                style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.Normal, fontSize = 10.sp),
                color = UmixTextSoft,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Row {
                repeat(5) { i ->
                    Icon(
                        imageVector = if (i < review.stars) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                        contentDescription = null,
                        tint = UmixButtonYellow,
                        modifier = Modifier.size(11.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun PlaylistCard(playlist: Playlist, fallback: List<Color>, modifier: Modifier, onClick: () -> Unit) {
    Column(modifier.clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick)) {
        AlbumArt(
            colors = fallback,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(140f / 138f),
            shape = RoundedCornerShape(12.dp),
            iconSize = 32.dp,
            imageUrl = playlist.coverUrl
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = playlist.name,
            style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.SemiBold, fontSize = 11.sp),
            color = UmixTextDark,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = "${playlist.trackCount} faixas",
            style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.Normal, fontSize = 9.sp),
            color = UmixTextSoft
        )
    }
}

@Composable
private fun CommunityCircle(community: ProfileCommunity, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .width(80.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(60.dp)
                .clip(CircleShape)
                .background(if (community.highlight) UmixYellowBright else UmixCommunityBlue),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Outlined.Group, contentDescription = null, tint = UmixNavy, modifier = Modifier.size(18.dp))
            if (community.imageUri != null) {
                AsyncImage(
                    model = community.imageUri,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = community.name,
            style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.SemiBold, fontSize = 10.sp),
            color = UmixTextDark,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = "${formatCount(community.members)} membros",
            style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.Normal, fontSize = 9.sp),
            color = UmixTextSoft
        )
    }
}

/** Primeiro item da fila de comunidades: círculo tracejado com "+" que abre a criação. */
@Composable
private fun CreateCommunityCircle(onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .width(80.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(60.dp)
                .drawBehind {
                    drawCircle(
                        color = UmixNavy,
                        radius = size.minDimension / 2 - 1.dp.toPx(),
                        style = Stroke(
                            width = 1.5.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()))
                        )
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Outlined.Add, contentDescription = null, tint = UmixNavy, modifier = Modifier.size(24.dp))
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Criar",
            style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.SemiBold, fontSize = 10.sp),
            color = UmixTextDark,
            textAlign = TextAlign.Center
        )
        Text(
            text = "comunidade",
            style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.Normal, fontSize = 9.sp),
            color = UmixTextSoft
        )
    }
}

/** 58 -> "58", 1200 -> "1,2k", 3000 -> "3k", 2500000 -> "2,5M". */
internal fun formatCount(n: Int): String {
    fun short(value: Double, suffix: String): String {
        val rounded = Math.round(value * 10) / 10.0
        val text = if (rounded % 1.0 == 0.0) rounded.toLong().toString() else rounded.toString().replace('.', ',')
        return text + suffix
    }
    return when {
        n >= 1_000_000 -> short(n / 1_000_000.0, "M")
        n >= 1_000 -> short(n / 1_000.0, "k")
        else -> n.toString()
    }
}
