package com.example.umix.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.umix.data.Accounts
import com.example.umix.data.UserProfile
import com.example.umix.ui.theme.*
import kotlinx.coroutines.launch

enum class FollowTab(val label: String) { Followers("Seguidores"), Following("Seguindo") }

/**
 * Listas de seguidores e seguindo de um perfil (o seu ou de outra pessoa), com abas
 * e botão Seguir/Seguindo em cada linha.
 */
@Composable
fun FollowListScreen(
    owner: UserProfile,              // de quem são as listas
    currentUser: UserProfile,        // quem está usando o app
    initialTab: FollowTab,
    onClose: () -> Unit,
    onUserClick: (String) -> Unit,   // abre o perfil (uid)
    onCurrentUserUpdated: (UserProfile) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var tab by remember { mutableStateOf(initialTab) }

    // Se a lista é do próprio usuário, "seguindo" usa os dados mais atuais dele
    val followingUids = if (owner.uid == currentUser.uid) currentUser.followingUids else owner.followingUids

    var people by remember { mutableStateOf<List<UserProfile>?>(null) }
    var error by remember { mutableStateOf(false) }
    LaunchedEffect(tab, owner.uid) {
        people = null
        error = false
        val result = when (tab) {
            FollowTab.Followers -> Accounts.repository.listFollowers(owner.uid)
            FollowTab.Following -> Accounts.repository.listProfiles(followingUids)
        }
        result.onSuccess { people = it }.onFailure { error = true; people = emptyList() }
    }

    // Uid em processo de seguir/deixar de seguir (evita toque duplo)
    var busyUid by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(UmixCream)
            .safeDrawingPadding()
    ) {
        // ---------- Cabeçalho ----------
        Row(
            modifier = Modifier.padding(start = 8.dp, end = 20.dp, top = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onClose) {
                Icon(Icons.Outlined.Close, contentDescription = "Fechar", tint = UmixInk)
            }
            Column(Modifier.weight(1f)) {
                Text(
                    text = owner.name,
                    style = TextStyle(fontFamily = Fraunces, fontWeight = FontWeight.Bold, fontSize = 18.sp),
                    color = UmixTextDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text("@${owner.username}", style = TextStyle(fontFamily = Montserrat, fontSize = 11.sp), color = UmixTextSoft)
            }
        }

        // ---------- Abas ----------
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier
                .padding(horizontal = 20.dp)
                .fillMaxWidth()
                .height(42.dp)
                .background(UmixNavy, CircleShape)
                .padding(4.dp)
        ) {
            FollowTab.entries.forEach { t ->
                val selected = t == tab
                val count = if (t == FollowTab.Followers) owner.followers else followingUids.size
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(if (selected) UmixYellowBright else UmixNavy)
                        .clickable { tab = t },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${formatCount(count)} ${t.label.lowercase()}",
                        style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.SemiBold, fontSize = 12.sp),
                        color = if (selected) UmixInk else UmixWhite
                    )
                }
            }
        }

        // ---------- Lista ----------
        Spacer(Modifier.height(12.dp))
        val list = people
        when {
            list == null -> Box(Modifier.fillMaxWidth().padding(top = 40.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = UmixAccentBlue, strokeWidth = 2.dp, modifier = Modifier.size(26.dp))
            }
            error -> EmptyFollowText("Não foi possível carregar agora. Verifique sua conexão.")
            list.isEmpty() -> EmptyFollowText(
                when {
                    tab == FollowTab.Followers && owner.uid == currentUser.uid -> "Você ainda não tem seguidores."
                    tab == FollowTab.Followers -> "@${owner.username} ainda não tem seguidores."
                    owner.uid == currentUser.uid -> "Você ainda não segue ninguém. Visite perfis pelo Feed ou pelas comunidades!"
                    else -> "@${owner.username} ainda não segue ninguém."
                }
            )
            else -> LazyColumn(
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(list, key = { it.uid }) { person ->
                    PersonRow(
                        person = person,
                        isMe = person.uid == currentUser.uid,
                        isFollowing = person.uid in currentUser.followingUids,
                        busy = busyUid == person.uid,
                        onClick = { onUserClick(person.uid) },
                        onToggleFollow = {
                            busyUid = person.uid
                            scope.launch {
                                Accounts.repository.toggleFollow(currentUser, person.uid)
                                    .onSuccess(onCurrentUserUpdated)
                                    .onFailure {
                                        Toast.makeText(context, it.message ?: "Não foi possível seguir agora", Toast.LENGTH_SHORT).show()
                                    }
                                busyUid = null
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun PersonRow(
    person: UserProfile,
    isMe: Boolean,
    isFollowing: Boolean,
    busy: Boolean,
    onClick: () -> Unit,
    onToggleFollow: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(UmixCardYellow)
            .clickable(onClick = onClick)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SmallAvatar(name = person.name, url = person.avatarUrl, size = 42.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = person.name,
                    style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.Bold, fontSize = 13.sp),
                    color = UmixTextDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (person.isPremium) {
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
                text = "@${person.username}",
                style = TextStyle(fontFamily = Montserrat, fontSize = 11.sp),
                color = UmixTextSoft,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (isMe) {
            Text("você", style = UmixText.Mono10, color = UmixAccentBlue)
        } else {
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .height(32.dp)
                    .widthIn(min = 92.dp)
                    .clip(CircleShape)
                    .background(if (isFollowing) UmixCream else UmixNavy)
                    .clickable(enabled = !busy, onClick = onToggleFollow)
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                if (busy) {
                    CircularProgressIndicator(
                        color = if (isFollowing) UmixNavy else UmixYellowBright,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(14.dp)
                    )
                } else {
                    Text(
                        text = if (isFollowing) "Seguindo ✓" else "Seguir",
                        style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.SemiBold, fontSize = 11.sp),
                        color = if (isFollowing) UmixNavy else UmixYellowBright
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyFollowText(text: String) {
    Text(
        text = text,
        style = TextStyle(fontFamily = Montserrat, fontSize = 12.sp, lineHeight = 17.sp),
        color = UmixTextSoft,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 40.dp)
    )
}
