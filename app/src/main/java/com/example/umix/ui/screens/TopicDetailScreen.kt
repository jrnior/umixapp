package com.example.umix.ui.screens

import android.text.format.DateUtils
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.example.umix.data.Accounts
import com.example.umix.data.CommunityTopic
import com.example.umix.data.ProfileCommunity
import com.example.umix.data.UserProfile
import com.example.umix.ui.components.CommunityAvatar
import com.example.umix.ui.theme.*

/**
 * Tópico de uma comunidade aberto por inteiro: título, texto, autor (toque abre o perfil)
 * e atalho para a comunidade.
 */
@Composable
fun TopicDetailScreen(
    topic: CommunityTopic,
    community: ProfileCommunity?,
    onClose: () -> Unit,
    onAuthorClick: (String) -> Unit,
    onCommunityClick: (ProfileCommunity) -> Unit
) {
    // Perfil público do autor, só para mostrar foto e selo premium (o tópico já tem nome e @)
    var author by remember(topic.authorUid) { mutableStateOf<UserProfile?>(null) }
    LaunchedEffect(topic.authorUid) {
        val key = topic.authorUid.ifBlank { topic.authorUsername }
        if (key.isNotBlank()) {
            Accounts.repository.getPublicProfile(key).onSuccess { author = it }
        }
    }
    val authorTarget = topic.authorUid.ifBlank { topic.authorUsername }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AlbumScreenBackground)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp)
            .padding(bottom = 32.dp)
    ) {
        IconButton(onClick = onClose, modifier = Modifier.offset(x = (-12).dp)) {
            Icon(Icons.Outlined.Close, contentDescription = "Fechar", tint = UmixInk)
        }

        // ---------- Comunidade ----------
        if (community != null) {
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(UmixCardYellow)
                    .clickable { onCommunityClick(community) }
                    .padding(start = 4.dp, end = 10.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CommunityAvatar(community, size = 24.dp, iconSize = 12.dp)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = community.name,
                    style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.SemiBold, fontSize = 12.sp),
                    color = UmixTextDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Abrir comunidade",
                    tint = UmixTextSoft,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(Modifier.height(16.dp))
        }

        // ---------- Título ----------
        Text(
            text = topic.title,
            style = TextStyle(fontFamily = Fraunces, fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 30.sp),
            color = UmixTextDark
        )

        // ---------- Autor (toque abre o perfil) ----------
        Spacer(Modifier.height(16.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(UmixWhite.copy(alpha = 0.6f))
                .clickable(enabled = authorTarget.isNotBlank()) { onAuthorClick(authorTarget) }
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SmallAvatar(name = author?.name ?: topic.authorName, url = author?.avatarUrl)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = author?.name ?: topic.authorName.ifBlank { "@${topic.authorUsername}" },
                        style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.Bold, fontSize = 14.sp),
                        color = UmixTextDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (author?.isPremium == true) {
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "premium",
                            style = TextStyle(fontFamily = Mono, fontSize = 8.sp),
                            color = UmixYellowBright,
                            modifier = Modifier
                                .background(UmixNavy, CircleShape)
                                .padding(horizontal = 8.dp, vertical = 1.dp)
                        )
                    }
                }
                Text(
                    text = "@${topic.authorUsername} · ${relativeTime(topic.createdAt)}",
                    style = TextStyle(fontFamily = Montserrat, fontSize = 11.sp),
                    color = UmixTextSoft,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = "ver perfil",
                style = UmixText.SeeMore
            )
        }

        // ---------- Texto ----------
        Spacer(Modifier.height(18.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 160.dp)
                .background(UmixNavy, RoundedCornerShape(24.dp))
                .padding(horizontal = 22.dp, vertical = 20.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.LocalFireDepartment, contentDescription = null, tint = UmixYellowBright, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "@${topic.authorUsername} iniciou a conversa",
                    style = TextStyle(fontFamily = Mono, fontSize = 10.sp),
                    color = UmixYellowBright
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = topic.body.ifBlank { "Sem texto, só o título." },
                style = TextStyle(fontFamily = Montserrat, fontSize = 14.sp, lineHeight = 21.sp),
                color = if (topic.body.isBlank()) Color(0xFFB3B9D6) else UmixWhite
            )
        }
    }
}

/** Avatar redondo pequeno (foto ou inicial). Usado no tópico e nas listas de seguidores. */
@Composable
internal fun SmallAvatar(name: String, url: String?, size: androidx.compose.ui.unit.Dp = 44.dp) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(UmixNavDark),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = name.firstOrNull()?.uppercase() ?: "?",
            style = TextStyle(fontFamily = Fraunces, fontWeight = FontWeight.Bold, fontSize = (size.value * 0.4f).sp),
            color = UmixYellowBright
        )
        if (url != null) {
            AsyncImage(
                model = url,
                contentDescription = "Foto de $name",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

/** "há 5 minutos", "ontem"... no idioma do aparelho. */
internal fun relativeTime(millis: Long): String =
    if (millis <= 0L) "" else DateUtils.getRelativeTimeSpanString(
        millis, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS
    ).toString()
