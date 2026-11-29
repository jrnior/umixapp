package com.example.umix.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.umix.data.Album
import com.example.umix.data.AlbumRepository
import com.example.umix.data.Communities
import com.example.umix.data.UserProfile
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.Favorite
import com.example.umix.data.Notifications
import com.example.umix.data.CommunityTopic
import com.example.umix.data.FeedPost
import com.example.umix.data.Posts
import com.example.umix.data.ProfileCommunity
import com.example.umix.ui.components.CommunityAvatar
import com.example.umix.ui.components.AlbumArt
import com.example.umix.ui.components.UmixLogo
import com.example.umix.ui.theme.*

// ---------- Destaques editoriais da semana (carregados via iTunes API) ----------
private data class AlbumUi(val query: String, val title: String, val artist: String, val rating: String, val colors: List<Color>)

private val albums = listOf(
    AlbumUi("Anitta Equilibrium", "Equilibrium", "Anitta", "4.6", listOf(Color(0xFFEBDCC8), Color(0xFFC9473A))),
    AlbumUi("BTS Arirang", "Arirang", "BTS", "4.2", listOf(Color(0xFF454A63), Color(0xFF14172B))),
    AlbumUi("Enhypen The Sin: Bliss", "The sin: Bliss", "Enhypen", "3.9", listOf(Color(0xFFF2D93A), Color(0xFF8A7300))),
)

/** Álbuns em destaque vindos do iTunes (mesma ordem de `albums`). Fica fora da tela para sobreviver à troca de abas. */
class HomeUiState {
    var featured by mutableStateOf<List<Album?>>(List(albums.size) { null })
    var loaded by mutableStateOf(false)

    // "Tópicos do momento": os mais recentes escritos por usuários nas comunidades
    var topics by mutableStateOf<List<CommunityTopic>>(emptyList())
    var topicsLoading by mutableStateOf(true)
}

@Composable
fun HomeScreen(
    state: HomeUiState,
    currentUser: UserProfile? = null,
    onPremiumClick: () -> Unit,
    onAlbumClick: (Album) -> Unit,
    onNotificationsClick: () -> Unit,
    onFeedClick: () -> Unit = {},
    onPostClick: (FeedPost) -> Unit = {},
    onCommunityClick: (ProfileCommunity) -> Unit = {},
    onTopicClick: (CommunityTopic) -> Unit = {},
    onSearchTabClick: () -> Unit = {}
) {
    val communities by Communities.repository.communities.collectAsState()
    val feedPosts by Posts.repository.posts.collectAsState()
    val notifications by Notifications.repository.notifications.collectAsState()
    val unread = notifications.count { !it.read }
    val context = LocalContext.current
    val soon: () -> Unit = { Toast.makeText(context, "Em breve", Toast.LENGTH_SHORT).show() }
    val scope = rememberCoroutineScope()

    fun like(post: FeedPost) {
        val me = currentUser ?: return
        scope.launch {
            Posts.repository.toggleLike(post.id, me).onFailure {
                Toast.makeText(context, it.message ?: "Erro ao curtir", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // Recarrega ao abrir a Home e quando a lista de comunidades muda
    LaunchedEffect(communities.size) {
        Communities.repository.recentTopics(limit = 6)
            .onSuccess { state.topics = it }
        state.topicsLoading = false
    }

    // Busca a capa e os dados reais de cada álbum em destaque (uma vez por sessão do app)
    LaunchedEffect(Unit) {
        if (state.loaded) return@LaunchedEffect
        val results = AlbumRepository().firstMatches(albums.map { it.query })
        state.featured = results
        state.loaded = results.any { it != null }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(UmixCream)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 112.dp) // espaço para a barra de navegação flutuante
    ) {
        HomeHeader(onPremiumClick = onPremiumClick, onBellClick = onNotificationsClick, unread = unread)

        Spacer(Modifier.height(10.dp))
        SectionHeader("Na crítica essa semana", onSeeMore = onSearchTabClick)
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            albums.forEachIndexed { index, ui ->
                val real = state.featured.getOrNull(index)
                AlbumCard(
                    album = ui,
                    real = real,
                    modifier = Modifier.weight(1f),
                    onClick = { real?.let(onAlbumClick) }
                )
            }
        }

        Spacer(Modifier.height(22.dp))
        SectionHeader("Reviews em alta", onSeeMore = onFeedClick)
        Spacer(Modifier.height(10.dp))
        val topReviews = feedPosts.take(2)
        if (topReviews.isEmpty()) {
            Text(
                text = "Nenhuma review publicada ainda.",
                style = TextStyle(fontFamily = Montserrat, fontSize = 12.sp),
                color = UmixTextSoft,
                modifier = Modifier.padding(horizontal = 20.dp)
            )
        } else {
            Row(
                modifier = Modifier
                    .padding(horizontal = 20.dp)
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                topReviews.forEach { post ->
                    ReviewCard(
                        post = post,
                        liked = currentUser != null && currentUser.uid in post.likedBy,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        onClick = { onPostClick(post) },
                        // Sem usuário logado não há coração clicável
                        onLikeClick = ({ like(post) }).takeIf { currentUser != null }
                    )
                }
                if (topReviews.size == 1) Spacer(Modifier.weight(1f))
            }
        }

        Spacer(Modifier.height(22.dp))
        SectionHeader("Tópicos do momento", onSeeMore = onSearchTabClick)
        Spacer(Modifier.height(10.dp))
        when {
            state.topics.isNotEmpty() -> LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(state.topics, key = { "${it.communityId}/${it.id}" }) { topic ->
                    TopicCard(
                        topic = topic,
                        communityName = communities.firstOrNull { it.id == topic.communityId }?.name,
                        modifier = Modifier
                            .width(172.dp)
                            .height(140.dp),
                        onClick = { onTopicClick(topic) }
                    )
                }
            }
            state.topicsLoading -> Text(
                text = "Carregando tópicos…",
                style = UmixText.Mono10,
                modifier = Modifier.padding(horizontal = 20.dp)
            )
            else -> Text(
                text = "Nenhum tópico ainda. Entre numa comunidade e comece a conversa!",
                style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.Normal, fontSize = 12.sp),
                color = UmixTextSoft,
                modifier = Modifier.padding(horizontal = 20.dp)
            )
        }

        Spacer(Modifier.height(22.dp))
        // No Figma este título está em serifa (os outros estão em sans)
        SectionHeader("Comunidades pra você", onSeeMore = onSearchTabClick, serif = true)
        Spacer(Modifier.height(12.dp))
        if (communities.isEmpty()) {
            Text(
                text = "Nenhuma comunidade criada ainda. Crie a primeira pelo seu Perfil!",
                style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.Normal, fontSize = 12.sp),
                color = UmixTextSoft,
                modifier = Modifier.padding(horizontal = 20.dp)
            )
        } else {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                items(communities, key = { it.id.ifBlank { it.name } }) { c ->
                    CommunityBubble(c, onClick = { onCommunityClick(c) })
                }
            }
        }

        Spacer(Modifier.height(18.dp))
        DiscoverButton(onClick = onFeedClick)
    }
}

// ---------- Cabeçalho ----------
@Composable
private fun HomeHeader(onPremiumClick: () -> Unit, onBellClick: () -> Unit, unread: Int = 0) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        UmixLogo(width = 40.dp)
        Spacer(Modifier.width(6.dp))
        Text("uMix", style = UmixText.HeaderWordmark)
        Spacer(Modifier.weight(1f))

        // "Seja Premium" -> abre a tela de assinatura
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(UmixNavy)
                .clickable(onClick = onPremiumClick)
                .padding(horizontal = 13.dp, vertical = 8.dp)
        ) {
            Text(
                text = "Seja Premium",
                style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.SemiBold, fontSize = 12.sp),
                color = UmixYellow
            )
        }
        Spacer(Modifier.width(10.dp))
        // Sem clip no Box de fora: o contador fica um pouco para fora do círculo
        Box(Modifier.size(38.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(UmixCardYellow)
                    .clickable(onClick = onBellClick),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Notifications,
                    contentDescription = if (unread > 0) "Notificações, $unread novas" else "Notificações",
                    tint = UmixTextDark,
                    modifier = Modifier.size(19.dp)
                )
            }
            // Contador de não lidas
            if (unread > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 3.dp, y = (-3).dp)
                        .defaultMinSize(minWidth = 17.dp, minHeight = 17.dp)
                        .background(UmixNavy, CircleShape)
                        .padding(horizontal = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (unread > 9) "9+" else unread.toString(),
                        style = TextStyle(fontFamily = Mono, fontWeight = FontWeight.Bold, fontSize = 9.sp),
                        color = UmixYellowBright
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String, onSeeMore: () -> Unit, serif: Boolean = false) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = if (serif) UmixText.SectionTitleSerif else UmixText.SectionTitle
        )
        Text(
            text = "ver mais",
            style = UmixText.SeeMore,
            modifier = Modifier
                .clickable(onClick = onSeeMore)
                .padding(vertical = 4.dp)
        )
    }
}

// ---------- Cards ----------
@Composable
private fun AlbumCard(album: AlbumUi, real: Album?, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Column(modifier.clip(RoundedCornerShape(16.dp)).clickable(enabled = real != null, onClick = onClick)) {
        AlbumArt(
            colors = album.colors,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(105f / 97f),
            imageUrl = real?.coverUrl
        ) {
            Text(
                text = album.rating,
                style = TextStyle(fontFamily = Mono, fontWeight = FontWeight.Bold, fontSize = 10.sp),
                color = UmixYellow,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(8.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(UmixNavy)
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = real?.title ?: album.title,
            style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.Bold, fontSize = 12.sp),
            color = UmixTextDark,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = real?.artist ?: album.artist,
            style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.Normal, fontSize = 11.sp),
            color = UmixTextSoft,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ReviewCard(
    post: FeedPost,
    liked: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onLikeClick: (() -> Unit)?
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(UmixCardYellow)
            .clickable(onClick = onClick)
            .padding(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .background(UmixNavy, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = post.authorName.firstOrNull()?.uppercase() ?: "?",
                    style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.Bold, fontSize = 11.sp),
                    color = UmixYellow
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = post.authorName,
                style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.Medium, fontSize = 12.sp),
                color = UmixTextDark,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.height(4.dp))
        Row {
            repeat(5) { i ->
                Icon(
                    imageVector = if (i < post.stars) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                    contentDescription = null,
                    tint = UmixButtonYellow,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = post.text.ifBlank { "${post.album.title} — ${post.album.artist}" },
            style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.Normal, fontSize = 11.sp, lineHeight = 15.sp),
            color = UmixTextSoft,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis
        )
        // Curtir direto do card (o toque no coração não abre a review)
        Spacer(Modifier.weight(1f))
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .clip(CircleShape)
                .then(if (onLikeClick != null) Modifier.clickable(onClick = onLikeClick) else Modifier)
                .padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (liked) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                contentDescription = if (liked) "Descurtir" else "Curtir",
                tint = if (liked) UmixRed else UmixTextSoft,
                modifier = Modifier.size(15.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text("${post.likesCount}", style = UmixText.Mono10, color = UmixTextDark)
        }
    }
}

@Composable
private fun TopicCard(topic: CommunityTopic, communityName: String?, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(UmixNavy)
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.LocalFireDepartment,
                    contentDescription = null,
                    tint = UmixYellow,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = communityName ?: "comunidade",
                    style = TextStyle(fontFamily = Mono, fontSize = 10.sp),
                    color = UmixYellow,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = topic.title,
                style = TextStyle(fontFamily = Fraunces, fontWeight = FontWeight.Bold, fontSize = 14.sp, lineHeight = 18.sp),
                color = UmixWhite,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = "iniciado por @${topic.authorUsername}",
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.Normal, fontSize = 9.sp),
            color = Color(0xFFB3B9D6)
        )
    }
}

@Composable
private fun CommunityBubble(community: ProfileCommunity, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .width(84.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CommunityAvatar(community, size = 68.dp, iconSize = 22.dp)
        Spacer(Modifier.height(6.dp))
        Text(
            text = community.name,
            style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.Medium, fontSize = 12.sp),
            color = UmixTextDark,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun DiscoverButton(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .padding(horizontal = 20.dp)
            .fillMaxWidth()
            .height(52.dp)
            .clip(CircleShape)
            .background(UmixAccentBlue)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "Descubra mais",
            style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.SemiBold, fontSize = 15.sp),
            color = UmixWhite
        )
        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
            contentDescription = null,
            tint = UmixWhite,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 22.dp)
                .size(20.dp)
        )
    }
}
