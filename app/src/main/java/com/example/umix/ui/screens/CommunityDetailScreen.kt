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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.example.umix.data.Communities
import com.example.umix.data.CommunityTopic
import com.example.umix.data.Notifications
import com.example.umix.data.notifyNewTopic
import com.example.umix.data.ProfileCommunity
import com.example.umix.data.UserProfile
import com.example.umix.ui.theme.*
import kotlinx.coroutines.launch

/**
 * Tela de Comunidade (visualização + participar/sair + tópicos de discussão + criar tópico).
 */
@Composable
fun CommunityDetailScreen(
    community: ProfileCommunity,
    currentUser: UserProfile,
    onClose: () -> Unit,
    onCommunityUpdated: (ProfileCommunity, Boolean) -> Unit,
    onAuthorClick: (String) -> Unit,
    onTopicClick: (CommunityTopic) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val liveCommunities by Communities.repository.communities.collectAsState()
    val current = liveCommunities.firstOrNull {
        (community.id.isNotBlank() && it.id == community.id) || it.name.equals(community.name, ignoreCase = true)
    } ?: community

    val isMember = currentUser.uid in current.memberUids ||
        currentUser.communities.any { it.name.equals(current.name, ignoreCase = true) }

    var topics by remember { mutableStateOf<List<CommunityTopic>>(emptyList()) }
    var loadingTopics by remember { mutableStateOf(true) }
    var showNewTopic by remember { mutableStateOf(false) }
    var topicTitle by remember { mutableStateOf("") }
    var topicBody by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }

    LaunchedEffect(current.id) {
        if (current.id.isNotBlank()) {
            loadingTopics = true
            Communities.repository.getTopics(current.id)
                .onSuccess { topics = it }
            loadingTopics = false
        } else {
            loadingTopics = false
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
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            IconButton(
                onClick = onClose,
                modifier = Modifier
                    .align(Alignment.Start)
                    .offset(x = (-10).dp)
            ) {
                Icon(Icons.Outlined.Close, contentDescription = "Fechar", tint = UmixInk)
            }

            // Imagem / avatar da comunidade
            Box(
                modifier = Modifier
                    .size(160.dp)
                    .clip(RoundedCornerShape(32.dp))
                    .background(if (current.highlight) UmixYellowBright else UmixCommunityBlue),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Outlined.Group, contentDescription = null, tint = UmixNavy, modifier = Modifier.size(64.dp))
                if (current.imageUri != null) {
                    AsyncImage(
                        model = current.imageUri,
                        contentDescription = current.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            Text(
                text = current.name,
                style = TextStyle(fontFamily = Fraunces, fontWeight = FontWeight.Bold, fontSize = 24.sp),
                color = UmixInk,
                textAlign = TextAlign.Center
            )
            current.createdBy?.let { creator ->
                Text(
                    text = "Criado por @$creator",
                    style = TextStyle(fontFamily = Montserrat, fontSize = 13.sp),
                    color = UmixAccentBlue,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onAuthorClick(creator) }
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = "${formatCount(current.members)} ${if (current.members == 1) "membro" else "membros"}",
                style = UmixText.Mono10,
                color = UmixTextSoft
            )

            Spacer(Modifier.height(14.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(CircleShape)
                    .background(if (isMember) UmixCardYellow else UmixNavy)
                    .clickable(enabled = !busy && current.id.isNotBlank()) {
                        busy = true
                        scope.launch {
                            Communities.repository.toggleMembership(current.id, currentUser)
                                .onSuccess { updated ->
                                    val nowMember = currentUser.uid in updated.memberUids
                                    onCommunityUpdated(updated, nowMember)
                                    Toast.makeText(
                                        context,
                                        if (nowMember) "Você entrou em ${updated.name}!" else "Você saiu da comunidade",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                                .onFailure {
                                    Toast.makeText(context, it.message ?: "Erro ao atualizar participação", Toast.LENGTH_SHORT).show()
                                }
                            busy = false
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (isMember) "Participando ✓  (Toque para sair)" else "Participar da comunidade",
                    style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.Bold, fontSize = 13.sp),
                    color = if (isMember) UmixNavy else UmixYellowBright
                )
            }

            if (current.description.isNotBlank()) {
                Spacer(Modifier.height(18.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(UmixNavy, RoundedCornerShape(20.dp))
                        .padding(16.dp)
                ) {
                    Text(
                        text = current.description,
                        style = TextStyle(fontFamily = Montserrat, fontSize = 13.sp, lineHeight = 19.sp),
                        color = UmixWhite
                    )
                }
            }

            if (current.memberNames.isNotEmpty()) {
                Spacer(Modifier.height(18.dp))
                Text(
                    text = "Membros ativos",
                    style = TextStyle(fontFamily = Fraunces, fontWeight = FontWeight.Bold, fontSize = 15.sp),
                    color = UmixInk,
                    modifier = Modifier.align(Alignment.Start)
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    current.memberNames.take(4).forEach { memberName ->
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(UmixCardYellow)
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = memberName.substringBefore(' '),
                                style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.SemiBold, fontSize = 11.sp),
                                color = UmixTextDark,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // ---------- Tópicos da comunidade ----------
            Spacer(Modifier.height(22.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Tópicos da comunidade",
                    style = TextStyle(fontFamily = Fraunces, fontWeight = FontWeight.Bold, fontSize = 16.sp),
                    color = UmixInk
                )
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(UmixNavy)
                        .clickable { showNewTopic = !showNewTopic }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, tint = UmixYellowBright, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (showNewTopic) "Cancelar" else "Novo tópico",
                        style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.SemiBold, fontSize = 11.sp),
                        color = UmixYellowBright
                    )
                }
            }

            if (showNewTopic) {
                Spacer(Modifier.height(12.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(UmixCream)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BasicTextField(
                        value = topicTitle,
                        onValueChange = { if (it.length <= 80) topicTitle = it },
                        singleLine = true,
                        textStyle = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = UmixTextDark),
                        cursorBrush = SolidColor(UmixNavy),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(UmixCardYellow)
                            .padding(12.dp),
                        decorationBox = { inner ->
                            if (topicTitle.isEmpty()) Text("Título da discussão…", style = TextStyle(fontFamily = Montserrat, fontSize = 13.sp), color = UmixTextSoft)
                            inner()
                        }
                    )
                    BasicTextField(
                        value = topicBody,
                        onValueChange = { topicBody = it },
                        textStyle = TextStyle(fontFamily = Montserrat, fontSize = 13.sp, color = UmixTextDark),
                        cursorBrush = SolidColor(UmixNavy),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 76.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(UmixCardYellow)
                            .padding(12.dp),
                        decorationBox = { inner ->
                            if (topicBody.isEmpty()) Text("Escreva sua opinião ou pergunta…", style = TextStyle(fontFamily = Montserrat, fontSize = 12.sp), color = UmixTextSoft)
                            inner()
                        }
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp)
                            .clip(CircleShape)
                            .background(UmixNavy)
                            .clickable(enabled = !busy && current.id.isNotBlank()) {
                                if (topicTitle.isBlank()) {
                                    Toast.makeText(context, "Informe um título", Toast.LENGTH_SHORT).show()
                                    return@clickable
                                }
                                busy = true
                                scope.launch {
                                    Communities.repository.createTopic(current.id, currentUser, topicTitle, topicBody)
                                        .onSuccess { created ->
                                            topics = listOf(created) + topics
                                            // Avisa os outros membros (lista de membros mais atual possível)
                                            val fresh = Communities.repository.communities.value
                                                .firstOrNull { it.id == current.id } ?: current
                                            Notifications.repository.notifyNewTopic(fresh, created)
                                            topicTitle = ""
                                            topicBody = ""
                                            showNewTopic = false
                                            Toast.makeText(context, "Tópico publicado!", Toast.LENGTH_SHORT).show()
                                        }
                                        .onFailure {
                                            Toast.makeText(context, it.message ?: "Erro ao publicar tópico", Toast.LENGTH_SHORT).show()
                                        }
                                    busy = false
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Publicar tópico", style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.Bold, fontSize = 12.sp), color = UmixYellowBright)
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            when {
                loadingTopics -> Text("Carregando tópicos…", style = UmixText.Mono10)
                topics.isEmpty() -> Text(
                    text = "Nenhum tópico ainda. Inicie a primeira conversa desta comunidade!",
                    style = TextStyle(fontFamily = Montserrat, fontSize = 12.sp),
                    color = UmixTextSoft,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
                else -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    topics.forEach { topic ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(UmixNavy)
                                .clickable { onTopicClick(topic) }
                                .padding(16.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.LocalFireDepartment, contentDescription = null, tint = UmixYellowBright, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "@${topic.authorUsername}",
                                    style = TextStyle(fontFamily = Mono, fontSize = 10.sp),
                                    color = UmixYellowBright,
                                    modifier = Modifier.clickable {
                                        onAuthorClick(topic.authorUid.ifBlank { topic.authorUsername })
                                    }
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = topic.title,
                                style = TextStyle(fontFamily = Fraunces, fontWeight = FontWeight.Bold, fontSize = 15.sp),
                                color = UmixWhite
                            )
                            if (topic.body.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = topic.body,
                                    style = TextStyle(fontFamily = Montserrat, fontSize = 12.sp, lineHeight = 17.sp),
                                    color = Color(0xFFD0D5EE)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
