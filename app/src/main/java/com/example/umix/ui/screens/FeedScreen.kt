package com.example.umix.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.example.umix.data.Album
import com.example.umix.data.FeedPost
import com.example.umix.data.Posts
import com.example.umix.data.UserProfile
import com.example.umix.ui.components.AlbumArt
import com.example.umix.ui.theme.*
import kotlinx.coroutines.launch

private enum class FeedFilter(val label: String) {
    All("Todos"),
    Following("Seguindo"),
    TopRated("Melhores notas")
}

/**
 * Tela de posts de outros usuários (feed da comunidade): mostra reviews públicas,
 * permite curtir, abrir detalhes para comentar, abrir o álbum e visitar o perfil do autor.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeedScreen(
    currentUser: UserProfile,
    onClose: () -> Unit,
    onPostClick: (FeedPost) -> Unit,
    onAlbumClick: (Album) -> Unit,
    onAuthorClick: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val allPosts by Posts.repository.posts.collectAsState()
    var filter by remember { mutableStateOf(FeedFilter.All) }
    var refreshing by remember { mutableStateOf(false) }

    var reportingPost by remember { mutableStateOf<FeedPost?>(null) }

    val filtered = remember(allPosts, filter, currentUser.followingUids) {
        when (filter) {
            FeedFilter.All -> allPosts
            FeedFilter.Following -> allPosts.filter {
                it.authorUid in currentUser.followingUids || it.authorUid == currentUser.uid
            }
            FeedFilter.TopRated -> allPosts.sortedByDescending { it.stars * 100 + it.likesCount }
        }
    }

    PullToRefreshBox(
        isRefreshing = refreshing,
        onRefresh = {
            scope.launch {
                refreshing = true
                kotlinx.coroutines.delay(700)
                refreshing = false
            }
        },
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(UmixCream)
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp)) {
                IconButton(onClick = onClose, modifier = Modifier.offset(x = (-10).dp)) {
                    Icon(Icons.Outlined.Close, contentDescription = "Fechar", tint = UmixInk)
                }
                Text(
                    text = "Posts da comunidade",
                    style = TextStyle(fontFamily = Fraunces, fontWeight = FontWeight.Bold, fontSize = 21.sp),
                    color = UmixTextDark
                )
            }

            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FeedFilter.entries.forEach { item ->
                    val selected = filter == item
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (selected) UmixNavy else UmixCardYellow)
                            .clickable { filter = item }
                            .padding(horizontal = 14.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = item.label,
                            style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.SemiBold, fontSize = 11.sp),
                            color = if (selected) UmixYellowBright else UmixTextDark
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            if (filtered.isEmpty()) {
                Text(
                    text = if (filter == FeedFilter.Following)
                        "Você ainda não segue ninguém com posts publicados. Explore a aba Todos!"
                    else
                        "Nenhum post publicado ainda.",
                    style = TextStyle(fontFamily = Montserrat, fontSize = 12.sp),
                    color = UmixTextSoft,
                    modifier = Modifier.padding(vertical = 16.dp)
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    filtered.forEach { post ->
                        val liked = currentUser.uid in post.likedBy
                        FeedPostCard(
                            post = post,
                            liked = liked,
                            onCardClick = { onPostClick(post) },
                            onAuthorClick = { onAuthorClick(post.authorUid.ifBlank { post.authorUsername }) },
                            onAlbumClick = { onAlbumClick(post.album) },
                            onLikeClick = {
                                scope.launch {
                                    Posts.repository.toggleLike(post.id, currentUser)
                                        .onFailure {
                                            Toast.makeText(context, it.message ?: "Erro ao curtir", Toast.LENGTH_SHORT).show()
                                        }
                                }
                            },
                            onReportClick = { reportingPost = post }
                        )
                    }
                }
            }
        }
    }

    reportingPost?.let { post ->
        com.example.umix.ui.components.ReportDialog(
            type = "post",
            targetId = post.id,
            targetTitle = "Review de @${post.authorUsername}: ${post.album.title}",
            currentUser = currentUser,
            onDismiss = { reportingPost = null },
            onReportSubmitted = { reportingPost = null }
        )
    }
}

@Composable
internal fun FeedPostCard(
    post: FeedPost,
    liked: Boolean,
    onCardClick: () -> Unit,
    onAuthorClick: () -> Unit,
    onAlbumClick: () -> Unit,
    onLikeClick: () -> Unit,
    onReportClick: () -> Unit = {}
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(UmixCardYellow)
            .clickable(onClick = onCardClick)
            .padding(14.dp)
    ) {
        // Autor
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onAuthorClick)
                .padding(vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(UmixNavy),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = post.authorName.firstOrNull()?.uppercase() ?: "?",
                    style = TextStyle(fontFamily = Fraunces, fontWeight = FontWeight.Bold, fontSize = 14.sp),
                    color = UmixYellowBright
                )
                if (post.authorAvatarUrl != null) {
                    AsyncImage(
                        model = post.authorAvatarUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = post.authorName,
                        style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.Bold, fontSize = 13.sp),
                        color = UmixTextDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (post.authorIsPremium) {
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "premium",
                            style = TextStyle(fontFamily = Mono, fontSize = 8.sp),
                            color = UmixYellowBright,
                            modifier = Modifier
                                .background(UmixNavy, CircleShape)
                                .padding(horizontal = 7.dp, vertical = 1.dp)
                        )
                    }
                }
                Text(
                    text = "@${post.authorUsername}",
                    style = TextStyle(fontFamily = Montserrat, fontSize = 10.sp),
                    color = UmixAccentBlue
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        // Álbum + nota
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(UmixCream)
                .clickable(onClick = onAlbumClick)
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AlbumArt(
                colors = listOf(UmixAccentBlue, UmixNavy),
                modifier = Modifier.size(48.dp),
                shape = RoundedCornerShape(10.dp),
                iconSize = 20.dp,
                imageUrl = post.album.coverUrl
            )
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = post.album.title,
                    style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.Bold, fontSize = 13.sp),
                    color = UmixTextDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = post.album.artist,
                    style = TextStyle(fontFamily = Montserrat, fontSize = 11.sp),
                    color = UmixTextSoft,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Row {
                    repeat(5) { i ->
                        Icon(
                            imageVector = if (i < post.stars) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                            contentDescription = null,
                            tint = UmixButtonYellow,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }
        }

        if (post.text.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = post.text,
                style = TextStyle(fontFamily = Montserrat, fontSize = 12.sp, lineHeight = 17.sp),
                color = UmixTextDark
            )
        }

        Spacer(Modifier.height(10.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onLikeClick)
                    .padding(horizontal = 6.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (liked) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                    contentDescription = "Curtir",
                    tint = if (liked) UmixRed else UmixTextSoft,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(Modifier.width(5.dp))
                Text("${post.likesCount}", style = UmixText.Mono10, color = UmixTextDark)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = "Comentários", tint = UmixTextSoft, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text("${post.commentsCount}", style = UmixText.Mono10, color = UmixTextDark)
            }
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onReportClick)
                    .padding(horizontal = 6.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Outlined.Flag, contentDescription = "Denunciar", tint = UmixTextSoft, modifier = Modifier.size(16.dp))
            }
        }
    }
}
