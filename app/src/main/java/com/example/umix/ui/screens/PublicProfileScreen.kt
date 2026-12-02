package com.example.umix.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Flag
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.example.umix.data.Accounts
import com.example.umix.data.Album
import com.example.umix.data.ProfileCommunity
import com.example.umix.data.ProfileReview
import com.example.umix.data.UserProfile
import com.example.umix.ui.components.AlbumArt
import com.example.umix.ui.theme.*
import kotlinx.coroutines.launch

/**
 * Perfil público de outro usuário: permite visualizar bio, estatísticas, posts,
 * playlists, comunidades e seguir / deixar de seguir.
 */
@Composable
fun PublicProfileScreen(
    uidOrUsername: String,
    currentUser: UserProfile,
    onClose: () -> Unit,
    onCurrentUserUpdated: (UserProfile) -> Unit,
    onReviewClick: (ProfileReview, Album?, UserProfile) -> Unit,
    onCommunityClick: (ProfileCommunity) -> Unit,
    onFollowListClick: (UserProfile, FollowTab) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var target by remember(uidOrUsername) { mutableStateOf<UserProfile?>(null) }
    var loading by remember(uidOrUsername) { mutableStateOf(true) }
    var busyFollow by remember { mutableStateOf(false) }
    var showReportDialog by remember { mutableStateOf(false) }

    LaunchedEffect(uidOrUsername) {
        loading = true
        Accounts.repository.getPublicProfile(uidOrUsername)
            .onSuccess { target = it }
        loading = false
    }

    val loaded = target
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(UmixCream)
            .verticalScroll(rememberScrollState())
            .padding(bottom = 36.dp)
    ) {
        Box(Modifier.fillMaxWidth()) {
            Banner(loaded?.bannerUrl)
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .statusBarsPadding()
                    .padding(10.dp)
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(UmixNavy.copy(alpha = 0.6f))
                    .clickable(onClick = onClose),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Outlined.Close, contentDescription = "Fechar", tint = UmixWhite, modifier = Modifier.size(18.dp))
            }
            if (loaded != null) {
                Avatar(
                    name = loaded.name,
                    url = loaded.avatarUrl,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 12.dp)
                        .offset(y = 44.dp)
                )
            }
        }
        Spacer(Modifier.height(50.dp))

        when {
            loading -> Text(
                text = "Carregando perfil…",
                style = TextStyle(fontFamily = Montserrat, fontSize = 13.sp),
                color = UmixTextSoft,
                modifier = Modifier.padding(20.dp)
            )
            loaded == null -> Text(
                text = "Perfil não encontrado.",
                style = TextStyle(fontFamily = Montserrat, fontSize = 13.sp),
                color = UmixTextSoft,
                modifier = Modifier.padding(20.dp)
            )
            else -> Column(Modifier.padding(horizontal = 18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = loaded.name,
                        style = TextStyle(fontFamily = Fraunces, fontWeight = FontWeight.Bold, fontSize = 20.sp),
                        color = UmixTextDark
                    )
                    if (loaded.isPremium) {
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "premium",
                            style = TextStyle(fontFamily = Mono, fontSize = 9.sp),
                            color = UmixYellowBright,
                            modifier = Modifier
                                .background(UmixNavy, CircleShape)
                                .padding(horizontal = 10.dp, vertical = 2.dp)
                        )
                    }
                    loaded.badges.forEach { badge ->
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = badge,
                            style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.Bold, fontSize = 9.sp),
                            color = UmixNavy,
                            modifier = Modifier
                                .background(UmixYellowBright, RoundedCornerShape(6.dp))
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = UmixAccentBlue, modifier = Modifier.size(13.dp))
                    Spacer(Modifier.width(6.dp))
                    val parts = listOfNotNull(loaded.sign, "entrou em ${loaded.joinedYear}", "@${loaded.username}")
                    Text(parts.joinToString("   ·   "), style = TextStyle(fontFamily = Montserrat, fontSize = 10.sp), color = UmixTextSoft)
                }

                if (loaded.bio.isNotBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Text(loaded.bio, style = TextStyle(fontFamily = Montserrat, fontSize = 12.sp, lineHeight = 17.sp), color = UmixTextDark)
                }

                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(26.dp)) {
                    PublicStat(formatCount(loaded.postCount), "posts")
                    PublicStat(formatCount(loaded.followers), "seguidores") { onFollowListClick(loaded, FollowTab.Followers) }
                    PublicStat(formatCount(loaded.following), "seguindo") { onFollowListClick(loaded, FollowTab.Following) }
                }

                if (loaded.uid != currentUser.uid) {
                    val isFollowing = loaded.uid in currentUser.followingUids
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clip(CircleShape)
                                .background(if (isFollowing) UmixCardYellow else UmixNavy)
                                .clickable(enabled = !busyFollow) {
                                    busyFollow = true
                                    scope.launch {
                                        Accounts.repository.toggleFollow(currentUser, loaded.uid)
                                            .onSuccess { updatedMe ->
                                                onCurrentUserUpdated(updatedMe)
                                                val nowFollowing = loaded.uid in updatedMe.followingUids
                                                target = loaded.copy(
                                                    followers = (loaded.followers + if (nowFollowing) 1 else -1).coerceAtLeast(0)
                                                )
                                            }
                                            .onFailure {
                                                Toast.makeText(context, it.message ?: "Erro ao seguir", Toast.LENGTH_SHORT).show()
                                            }
                                        busyFollow = false
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (isFollowing) "Seguindo ✓" else "Seguir",
                                style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.Bold, fontSize = 13.sp),
                                color = if (isFollowing) UmixNavy else UmixYellowBright
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(UmixCardYellow)
                                .clickable { showReportDialog = true },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Outlined.Flag, contentDescription = "Denunciar Perfil", tint = UmixRed, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                Spacer(Modifier.height(18.dp))
                Text("Posts", style = TextStyle(fontFamily = Fraunces, fontWeight = FontWeight.Bold, fontSize = 15.sp), color = UmixTextDark)
                Spacer(Modifier.height(8.dp))
                if (loaded.reviews.isEmpty()) {
                    Text("Nenhuma avaliação publicada ainda.", style = TextStyle(fontFamily = Montserrat, fontSize = 11.sp), color = UmixTextSoft)
                } else {
                    loaded.reviews.forEachIndexed { idx, review ->
                        if (idx > 0) HorizontalDivider(Modifier.padding(vertical = 10.dp), color = UmixDivider)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onReviewClick(review, review.album, loaded) }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AlbumArt(
                                colors = listOf(UmixCardYellow, UmixYellowBright),
                                modifier = Modifier.size(42.dp),
                                shape = RoundedCornerShape(8.dp),
                                iconSize = 18.dp,
                                imageUrl = review.album?.coverUrl
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(review.title, style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.SemiBold, fontSize = 12.sp), color = UmixTextDark)
                                Text(review.artist, style = TextStyle(fontFamily = Montserrat, fontSize = 10.sp), color = UmixTextSoft)
                                Row {
                                    repeat(5) { i ->
                                        Icon(
                                            if (i < review.stars) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                            contentDescription = null,
                                            tint = UmixButtonYellow,
                                            modifier = Modifier.size(11.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (loaded.communities.isNotEmpty()) {
                    Spacer(Modifier.height(18.dp))
                    Text("Comunidades", style = TextStyle(fontFamily = Fraunces, fontWeight = FontWeight.Bold, fontSize = 15.sp), color = UmixTextDark)
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        loaded.communities.forEach { c ->
                            Column(
                                modifier = Modifier
                                    .width(78.dp)
                                    .clickable { onCommunityClick(c) },
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(CircleShape)
                                        .background(if (c.highlight) UmixYellowBright else UmixCommunityBlue),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Outlined.Group, contentDescription = null, tint = UmixNavy, modifier = Modifier.size(18.dp))
                                    if (c.imageUri != null) {
                                        AsyncImage(model = c.imageUri, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(c.name, style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.SemiBold, fontSize = 10.sp), color = UmixTextDark, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showReportDialog && loaded != null) {
        com.example.umix.ui.components.ReportDialog(
            type = "user",
            targetId = loaded.uid,
            targetTitle = "${loaded.name} (@${loaded.username})",
            currentUser = currentUser,
            onDismiss = { showReportDialog = false },
            onReportSubmitted = { showReportDialog = false }
        )
    }
}

@Composable
private fun PublicStat(value: String, label: String, onClick: (() -> Unit)? = null) {
    Column(
        Modifier
            .clip(RoundedCornerShape(8.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
    ) {
        Text(value, style = TextStyle(fontFamily = Fraunces, fontWeight = FontWeight.Bold, fontSize = 15.sp), color = UmixTextDark)
        Text(label, style = TextStyle(fontFamily = Montserrat, fontSize = 9.sp), color = UmixTextSoft)
    }
}
