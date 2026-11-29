package com.example.umix.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.umix.data.Accounts
import com.example.umix.data.Communities
import com.example.umix.data.PaymentRecord
import com.example.umix.data.Payments
import com.example.umix.data.Posts
import com.example.umix.data.UserProfile
import com.example.umix.ui.theme.*
import kotlinx.coroutines.launch

private enum class AdminTab(val label: String) {
    Dashboard("Resumo"),
    Users("Usuários"),
    Posts("Posts"),
    Communities("Comunidades"),
    Payments("Pagamentos")
}

/**
 * Painel de Administração (Tela de ADM):
 * - Resumo com métricas gerais
 * - Gestão de usuários (Premium, ADM, Banimento)
 * - Moderação de posts/avaliações
 * - Gestão de comunidades (Destaque / Exclusão)
 * - Histórico e aprovação de pagamentos Mercado Pago
 */
@Composable
fun AdminScreen(
    currentUser: UserProfile,
    onClose: () -> Unit,
    onCurrentUserUpdated: (UserProfile) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var tab by remember { mutableStateOf(AdminTab.Dashboard) }
    var users by remember { mutableStateOf<List<UserProfile>>(emptyList()) }
    var paymentList by remember { mutableStateOf<List<PaymentRecord>>(emptyList()) }
    val posts by Posts.repository.posts.collectAsState()
    val communities by Communities.repository.communities.collectAsState()
    var userSearch by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(true) }

    fun reloadAll() {
        scope.launch {
            loading = true
            Accounts.repository.listAllUsers().onSuccess { users = it }
            Payments.repository.listAllPayments().onSuccess { paymentList = it }
            Posts.repository.refresh()
            Communities.repository.refresh()
            loading = false
        }
    }

    LaunchedEffect(Unit) { reloadAll() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(UmixCream)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 32.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onClose, modifier = Modifier.offset(x = (-10).dp)) {
                Icon(Icons.Outlined.Close, contentDescription = "Fechar", tint = UmixInk)
            }
            Icon(Icons.Outlined.AdminPanelSettings, contentDescription = null, tint = UmixNavy, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                text = "Painel ADM",
                style = TextStyle(fontFamily = Fraunces, fontWeight = FontWeight.Bold, fontSize = 21.sp),
                color = UmixTextDark,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = { reloadAll() }) {
                Icon(Icons.Outlined.Refresh, contentDescription = "Atualizar", tint = UmixNavy)
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AdminTab.entries.forEach { item ->
                val selected = tab == item
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (selected) UmixNavy else UmixCardYellow)
                        .clickable { tab = item }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = item.label,
                        style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.SemiBold, fontSize = 11.sp),
                        color = if (selected) UmixYellowBright else UmixTextDark
                    )
                }
            }
        }

        Spacer(Modifier.height(18.dp))
        if (loading && users.isEmpty()) {
            Text("Carregando dados do painel…", style = UmixText.Mono10)
        }

        when (tab) {
            AdminTab.Dashboard -> {
                val premiumUsers = users.count { it.isPremium }
                val approvedPayments = paymentList.filter { it.status == "approved" }
                val totalRevenue = approvedPayments.sumOf { it.amount }
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        AdminMetricCard("Usuários", "${users.size}", "${premiumUsers} premium", Modifier.weight(1f))
                        AdminMetricCard("Posts", "${posts.size}", "avaliações públicas", Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        AdminMetricCard("Comunidades", "${communities.size}", "ativas no app", Modifier.weight(1f))
                        AdminMetricCard("Receita MP", "R$ ${"%.2f".format(totalRevenue)}", "${approvedPayments.size} aprovados", Modifier.weight(1f))
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(UmixCardYellow)
                            .padding(14.dp)
                    ) {
                        Column {
                            Text("Sessão ADM", style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.Bold, fontSize = 13.sp), color = UmixTextDark)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Logado como ${currentUser.name} (@${currentUser.username}) · ${currentUser.email}",
                                style = TextStyle(fontFamily = Montserrat, fontSize = 11.sp),
                                color = UmixTextSoft
                            )
                        }
                    }
                }
            }

            AdminTab.Users -> {
                BasicTextField(
                    value = userSearch,
                    onValueChange = { userSearch = it },
                    singleLine = true,
                    textStyle = TextStyle(fontFamily = Montserrat, fontSize = 13.sp, color = UmixTextDark),
                    cursorBrush = SolidColor(UmixNavy),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp),
                    decorationBox = { inner ->
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(14.dp))
                                .background(UmixCardYellow)
                                .padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Outlined.Search, contentDescription = null, tint = UmixTextSoft, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Box(Modifier.weight(1f)) {
                                if (userSearch.isEmpty()) Text("Filtrar por nome, @usuário ou email…", style = TextStyle(fontFamily = Montserrat, fontSize = 12.sp), color = UmixTextSoft)
                                inner()
                            }
                        }
                    }
                )
                Spacer(Modifier.height(12.dp))
                val q = userSearch.trim()
                val shown = users.filter {
                    q.isEmpty() || it.name.contains(q, true) || it.username.contains(q, true) || it.email.contains(q, true)
                }
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    shown.forEach { u ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(UmixCardYellow)
                                .padding(14.dp)
                        ) {
                            Text(
                                text = "${u.name} (@${u.username})",
                                style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.Bold, fontSize = 13.sp),
                                color = UmixTextDark
                            )
                            Text(
                                text = u.email,
                                style = TextStyle(fontFamily = Montserrat, fontSize = 11.sp),
                                color = UmixTextSoft
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                AdminTogglePill(
                                    label = if (u.isPremium) "Premium ✓" else "Comum",
                                    active = u.isPremium,
                                    onClick = {
                                        scope.launch {
                                            val next = !u.isPremium
                                            Accounts.repository.updateUserFlags(u.uid, next, u.isAdmin, u.isBanned)
                                                .onSuccess {
                                                    users = users.map { if (it.uid == u.uid) it.copy(isPremium = next) else it }
                                                    if (u.uid == currentUser.uid) onCurrentUserUpdated(currentUser.copy(isPremium = next))
                                                }
                                        }
                                    }
                                )
                                AdminTogglePill(
                                    label = if (u.isAdmin) "ADM ✓" else "Tornar ADM",
                                    active = u.isAdmin,
                                    onClick = {
                                        if (u.uid == currentUser.uid) {
                                            Toast.makeText(context, "Não é possível remover seu próprio ADM", Toast.LENGTH_SHORT).show()
                                            return@AdminTogglePill
                                        }
                                        scope.launch {
                                            val next = !u.isAdmin
                                            Accounts.repository.updateUserFlags(u.uid, u.isPremium, next, u.isBanned)
                                                .onSuccess {
                                                    users = users.map { if (it.uid == u.uid) it.copy(isAdmin = next) else it }
                                                }
                                        }
                                    }
                                )
                                AdminTogglePill(
                                    label = if (u.isBanned) "Banido" else "Banir",
                                    active = u.isBanned,
                                    danger = true,
                                    onClick = {
                                        if (u.uid == currentUser.uid) {
                                            Toast.makeText(context, "Você não pode banir a si mesmo", Toast.LENGTH_SHORT).show()
                                            return@AdminTogglePill
                                        }
                                        scope.launch {
                                            val next = !u.isBanned
                                            Accounts.repository.updateUserFlags(u.uid, u.isPremium, u.isAdmin, next)
                                                .onSuccess {
                                                    users = users.map { if (it.uid == u.uid) it.copy(isBanned = next) else it }
                                                }
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }

            AdminTab.Posts -> {
                if (posts.isEmpty()) {
                    Text("Nenhum post para moderar.", style = TextStyle(fontFamily = Montserrat, fontSize = 12.sp), color = UmixTextSoft)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        posts.forEach { p ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(UmixCardYellow)
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = "${p.album.title} (${p.stars}★) · @${p.authorUsername}",
                                        style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.Bold, fontSize = 12.sp),
                                        color = UmixTextDark,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = p.text.ifBlank { "(Sem texto)" },
                                        style = TextStyle(fontFamily = Montserrat, fontSize = 11.sp),
                                        color = UmixTextSoft,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        scope.launch {
                                            Posts.repository.deletePost(p.id)
                                                .onSuccess { Toast.makeText(context, "Post removido", Toast.LENGTH_SHORT).show() }
                                        }
                                    }
                                ) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remover post", tint = UmixRed)
                                }
                            }
                        }
                    }
                }
            }

            AdminTab.Communities -> {
                if (communities.isEmpty()) {
                    Text("Nenhuma comunidade cadastrada.", style = TextStyle(fontFamily = Montserrat, fontSize = 12.sp), color = UmixTextSoft)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        communities.forEach { c ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(UmixCardYellow)
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = c.name,
                                        style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.Bold, fontSize = 13.sp),
                                        color = UmixTextDark
                                    )
                                    Text(
                                        text = "${c.members} membros · @${c.createdBy ?: "sistema"}",
                                        style = TextStyle(fontFamily = Montserrat, fontSize = 11.sp),
                                        color = UmixTextSoft
                                    )
                                }
                                AdminTogglePill(
                                    label = if (c.highlight) "Destaque ★" else "Normal",
                                    active = c.highlight,
                                    onClick = {
                                        scope.launch {
                                            Communities.repository.toggleHighlight(c.id)
                                        }
                                    }
                                )
                                IconButton(
                                    onClick = {
                                        scope.launch {
                                            Communities.repository.deleteCommunity(c.id)
                                                .onSuccess { Toast.makeText(context, "Comunidade removida", Toast.LENGTH_SHORT).show() }
                                        }
                                    }
                                ) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Excluir comunidade", tint = UmixRed)
                                }
                            }
                        }
                    }
                }
            }

            AdminTab.Payments -> {
                if (paymentList.isEmpty()) {
                    Text("Nenhum pagamento registrado.", style = TextStyle(fontFamily = Montserrat, fontSize = 12.sp), color = UmixTextSoft)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        paymentList.forEach { pay ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(UmixCardYellow)
                                    .padding(14.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "@${pay.username} · Plano ${pay.plan}",
                                        style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.Bold, fontSize = 13.sp),
                                        color = UmixTextDark,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "R$ ${"%.2f".format(pay.amount)}",
                                        style = TextStyle(fontFamily = Mono, fontWeight = FontWeight.Bold, fontSize = 12.sp),
                                        color = UmixNavy
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "${pay.method} · Status: ${pay.status.uppercase()}",
                                    style = TextStyle(fontFamily = Montserrat, fontSize = 11.sp),
                                    color = if (pay.status == "approved") UmixAccentBlue else UmixTextSoft
                                )
                                if (pay.status != "approved") {
                                    HorizontalDivider(Modifier.padding(vertical = 8.dp), color = UmixDivider)
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(UmixNavy)
                                            .clickable {
                                                scope.launch {
                                                    Payments.repository.approvePaymentManually(pay.id)
                                                        .onSuccess { updated ->
                                                            paymentList = paymentList.map { if (it.id == pay.id) updated else it }
                                                            reloadAll()
                                                            Toast.makeText(context, "Pagamento aprovado e Premium ativado!", Toast.LENGTH_SHORT).show()
                                                        }
                                                }
                                            }
                                            .padding(horizontal = 14.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = "Aprovar manualmente",
                                            style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.Bold, fontSize = 11.sp),
                                            color = UmixYellowBright
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminMetricCard(title: String, value: String, subtitle: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(UmixNavy)
            .padding(14.dp)
    ) {
        Text(title, style = TextStyle(fontFamily = Mono, fontSize = 10.sp), color = UmixYellowBright)
        Spacer(Modifier.height(6.dp))
        Text(value, style = TextStyle(fontFamily = Fraunces, fontWeight = FontWeight.Bold, fontSize = 22.sp), color = UmixWhite)
        Text(subtitle, style = TextStyle(fontFamily = Montserrat, fontSize = 10.sp), color = UmixWhite.copy(alpha = 0.72f))
    }
}

@Composable
private fun AdminTogglePill(
    label: String,
    active: Boolean,
    danger: Boolean = false,
    onClick: () -> Unit
) {
    val bg = when {
        danger && active -> UmixRed
        active -> UmixNavy
        else -> UmixCream
    }
    val fg = when {
        danger && active -> UmixWhite
        active -> UmixYellowBright
        danger -> UmixRed
        else -> UmixTextDark
    }
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Text(
            text = label,
            style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.Bold, fontSize = 10.sp),
            color = fg
        )
    }
}
