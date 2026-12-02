package com.example.umix.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.umix.data.Album
import com.example.umix.data.PostComment
import com.example.umix.data.FeedPost
import com.example.umix.data.Posts
import com.example.umix.data.ProfileReview
import com.example.umix.data.UserProfile
import com.example.umix.ui.theme.*
import kotlinx.coroutines.launch

/**
 * Avaliação publicada em modo leitura (funciona tanto para o usuário logado quanto para posts de outros usuários):
 * - Cabeçalho do álbum
 * - Estrelas e texto da avaliação
 * - Curtida e comentários reais (Firestore / sessão)
 * - Acesso ao perfil do autor e aos detalhes do álbum
 */
@Composable
fun ReviewDetailScreen(
    review: ProfileReview,
    album: Album?,
    authorName: String,
    authorUsername: String,
    authorUid: String,
    currentUser: UserProfile,
    onClose: () -> Unit,
    onOpenAlbum: (Album) -> Unit,
    onEdit: (Album) -> Unit,
    onAuthorClick: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val allPosts by Posts.repository.posts.collectAsState()

    val shown = album ?: Album(
        id = -1, title = review.title, artist = review.artist,
        coverUrl = null, year = null, genre = null, trackCount = null
    )

    val linkedPostId = review.postId ?: allPosts.firstOrNull {
        it.authorUsername.equals(authorUsername, ignoreCase = true) &&
            it.album.title.equals(review.title, ignoreCase = true)
    }?.id
    // Review antiga que já saiu dos 80 posts mais recentes: busca o post direto pelo id
    var fetchedPost by remember(linkedPostId) { mutableStateOf<FeedPost?>(null) }
    val inList = linkedPostId?.let { id -> allPosts.firstOrNull { it.id == id } }
    LaunchedEffect(linkedPostId, inList == null) {
        if (linkedPostId != null && inList == null) {
            Posts.repository.getPost(linkedPostId).onSuccess { fetchedPost = it }
        }
    }
    val livePost = inList ?: fetchedPost
    val liked = livePost?.let { currentUser.uid in it.likedBy } ?: false

    var comments by remember(linkedPostId) { mutableStateOf<List<PostComment>>(emptyList()) }
    var commentText by remember { mutableStateOf("") }
    var sendingComment by remember { mutableStateOf(false) }
    var reportingItem by remember { mutableStateOf<Pair<String, Pair<String, String>>?>(null) }

    LaunchedEffect(linkedPostId) {
        if (!linkedPostId.isNullOrBlank()) {
            Posts.repository.getComments(linkedPostId).onSuccess { comments = it }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AlbumScreenBackground)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 32.dp)
                .padding(bottom = 32.dp)
        ) {
            AlbumHeader(album = shown, onClose = onClose)

            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                repeat(5) { i ->
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = null,
                        tint = if (i < review.stars) UmixButtonYellow else UmixButtonYellow.copy(alpha = 0.28f),
                        modifier = Modifier.size(44.dp)
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .clip(CircleShape)
                    .background(UmixNavy)
                    .clickable(enabled = album != null && album.id > 0) { album?.let(onOpenAlbum) }
                    .padding(start = 22.dp, end = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (album != null && album.id > 0) "Ver faixas e detalhes do álbum" else "Carregando álbum…",
                    style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.SemiBold, fontSize = 13.sp),
                    color = UmixYellowBright,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .alpha(if (album != null && album.id > 0) 1f else 0.4f)
                        .background(UmixYellowBright, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "Abrir detalhes do álbum",
                        tint = UmixInk,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(Modifier.height(18.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 140.dp)
                    .background(UmixNavy, RoundedCornerShape(24.dp))
                    .padding(horizontal = 20.dp, vertical = 18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "$authorName (@$authorUsername) avaliou",
                        style = TextStyle(fontFamily = Mono, fontWeight = FontWeight.Normal, fontSize = 10.sp),
                        color = UmixYellowBright,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onAuthorClick(authorUid.ifBlank { authorUsername }) }
                    )
                    Icon(
                        imageVector = Icons.Outlined.Flag,
                        contentDescription = "Denunciar Avaliação",
                        tint = UmixYellowBright.copy(alpha = 0.7f),
                        modifier = Modifier
                            .size(16.dp)
                            .clickable {
                                reportingItem = "post" to ((linkedPostId ?: review.title) to "Avaliação de @$authorUsername: ${review.title}")
                            }
                    )
                    Spacer(Modifier.width(8.dp))
                    if (livePost != null) {
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable {
                                    // Post fora da lista: atualiza a cópia local na hora
                                    if (inList == null) {
                                        fetchedPost = livePost.toggledLike(currentUser.uid)
                                    }
                                    scope.launch {
                                        Posts.repository.toggleLike(livePost.id, currentUser)
                                            .onFailure {
                                                if (inList == null) fetchedPost = livePost
                                                Toast.makeText(context, it.message ?: "Erro ao curtir", Toast.LENGTH_SHORT).show()
                                            }
                                    }
                                }
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (liked) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription = if (liked) "Descurtir" else "Curtir",
                                tint = if (liked) UmixRed else UmixWhite,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "${livePost.likesCount}",
                                style = TextStyle(fontFamily = Mono, fontSize = 10.sp),
                                color = UmixWhite
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                if (review.text.isNotBlank()) {
                    Text(
                        text = review.text,
                        style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 19.sp),
                        color = UmixWhite
                    )
                } else {
                    Text(
                        text = "Nenhum comentário escrito, só as estrelas.",
                        style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.Normal, fontStyle = FontStyle.Italic, fontSize = 13.sp),
                        color = UmixWhite.copy(alpha = 0.6f)
                    )
                }
            }

            if (album != null && album.id > 0 && authorUsername.equals(currentUser.username, ignoreCase = true)) {
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .clip(CircleShape)
                        .clickable { onEdit(album) }
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Outlined.Edit, contentDescription = null, tint = UmixAccentBlue, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Editar avaliação",
                        style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.SemiBold, fontSize = 12.sp),
                        color = UmixAccentBlue
                    )
                }
            }

            // ---------- Comentários ----------
            if (linkedPostId != null) {
                Spacer(Modifier.height(18.dp))
                Text(
                    text = "Comentários (${comments.size})",
                    style = TextStyle(fontFamily = Fraunces, fontWeight = FontWeight.Bold, fontSize = 15.sp),
                    color = UmixInk
                )
                Spacer(Modifier.height(8.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(UmixCream)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BasicTextField(
                        value = commentText,
                        onValueChange = { commentText = it },
                        textStyle = TextStyle(fontFamily = Montserrat, fontSize = 12.sp, color = UmixTextDark),
                        cursorBrush = SolidColor(UmixNavy),
                        modifier = Modifier.weight(1f),
                        decorationBox = { inner ->
                            if (commentText.isEmpty()) {
                                Text("Escreva um comentário…", style = TextStyle(fontFamily = Montserrat, fontSize = 12.sp), color = UmixTextSoft)
                            }
                            inner()
                        }
                    )
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(UmixNavy)
                            .clickable(enabled = !sendingComment) {
                                if (commentText.isBlank()) return@clickable
                                sendingComment = true
                                scope.launch {
                                    Posts.repository.addComment(linkedPostId, currentUser, commentText)
                                        .onSuccess { added ->
                                            comments = comments + added
                                            commentText = ""
                                        }
                                        .onFailure {
                                            Toast.makeText(context, it.message ?: "Erro ao comentar", Toast.LENGTH_SHORT).show()
                                        }
                                    sendingComment = false
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.Send, contentDescription = "Enviar", tint = UmixYellowBright, modifier = Modifier.size(16.dp))
                    }
                }

                Spacer(Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    comments.forEach { c ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(UmixCardYellow)
                                .padding(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "@${c.authorUsername}",
                                    style = TextStyle(fontFamily = Mono, fontWeight = FontWeight.Bold, fontSize = 10.sp),
                                    color = UmixAccentBlue,
                                    modifier = Modifier.clickable { onAuthorClick(c.authorUid.ifBlank { c.authorUsername }) }
                                )

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(
                                        imageVector = Icons.Outlined.Flag,
                                        contentDescription = "Denunciar Comentário",
                                        tint = UmixTextSoft,
                                        modifier = Modifier
                                            .size(14.dp)
                                            .clickable {
                                                reportingItem = "comment" to ("${linkedPostId}/${c.id}" to "Comentário de @${c.authorUsername}: ${c.text.take(30)}")
                                            }
                                    )

                                    if (currentUser.isAdmin || currentUser.uid == c.authorUid) {
                                        Icon(
                                            imageVector = Icons.Outlined.Delete,
                                            contentDescription = "Excluir Comentário",
                                            tint = UmixRed,
                                            modifier = Modifier
                                                .size(14.dp)
                                                .clickable {
                                                    scope.launch {
                                                        Posts.repository.deleteComment(linkedPostId, c.id)
                                                        comments = comments.filterNot { it.id == c.id }
                                                        Toast.makeText(context, "Comentário excluído", Toast.LENGTH_SHORT).show()
                                                    }
                                                }
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = c.text,
                                style = TextStyle(fontFamily = Montserrat, fontSize = 12.sp),
                                color = UmixTextDark
                            )
                        }
                    }
                }
            }
        }

        reportingItem?.let { (type, target) ->
            com.example.umix.ui.components.ReportDialog(
                type = type,
                targetId = target.first,
                targetTitle = target.second,
                currentUser = currentUser,
                onDismiss = { reportingItem = null },
                onReportSubmitted = { reportingItem = null }
            )
        }
    }
}

/** Cópia do post com a curtida de `uid` invertida (usada para resposta instantânea na tela). */
internal fun FeedPost.toggledLike(uid: String): FeedPost {
    val newLikedBy = if (uid in likedBy) likedBy - uid else (likedBy + uid).distinct()
    return copy(likedBy = newLikedBy, likesCount = newLikedBy.size)
}
