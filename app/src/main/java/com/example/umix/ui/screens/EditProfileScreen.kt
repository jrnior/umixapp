package com.example.umix.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.example.umix.data.UserProfile
import com.example.umix.ui.components.UmixButton
import com.example.umix.ui.components.UmixTextField
import com.example.umix.ui.theme.*

private const val BioMaxLength = 160

private val ProfileColors = listOf(
    null to "Padrão",
    "#F4A261" to "Ouro Âmbar",
    "#9D4EDD" to "Roxo Neon",
    "#2A9D8F" to "Esmeralda",
    "#E76F51" to "Carmim",
    "#00B4D8" to "Ciano"
)

private val AvailableBadges = listOf("👑 VIP", "🎵 Curador", "💿 Colecionador", "🎧 Ouvinte Alpha", "⚡ Headliner")

/**
 * Tela de Edição do Perfil com diferenciação estrita de permissões:
 * - Usuário Free: apenas foto estática, nome de exibição e bio.
 * - Usuário Premium: capa/banner (estático ou GIF), foto (estático ou GIF), @username, cores do perfil e medalhas.
 */
@Composable
fun EditProfileScreen(
    user: UserProfile,
    onClose: () -> Unit,
    onSave: (UserProfile) -> Unit
) {
    val context = LocalContext.current
    var name by remember { mutableStateOf(user.name) }
    var username by remember { mutableStateOf(user.username) }
    var bio by remember { mutableStateOf(user.bio) }
    var avatar by remember { mutableStateOf(user.avatarUrl) }
    var banner by remember { mutableStateOf(user.bannerUrl) }
    var selectedColor by remember { mutableStateOf(user.accentColor) }
    var selectedBadges by remember { mutableStateOf(user.badges) }

    val imageOnly = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)

    val pickAvatar = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            val uriStr = uri.toString()
            if (!user.isPremium && uriStr.lowercase().contains(".gif")) {
                Toast.makeText(context, "GIFs e fotos animadas de perfil são exclusivos para assinantes uMix Premium 👑", Toast.LENGTH_LONG).show()
            } else {
                avatar = uriStr
            }
        }
    }

    val pickBanner = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            val uriStr = uri.toString()
            if (!user.isPremium && uriStr.lowercase().contains(".gif")) {
                Toast.makeText(context, "GIFs e capas animadas são exclusivos para assinantes uMix Premium 👑", Toast.LENGTH_LONG).show()
            } else {
                banner = uriStr
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(UmixCream)
            .safeDrawingPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 32.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose, modifier = Modifier.offset(x = (-12).dp)) {
                Icon(Icons.Outlined.Close, contentDescription = "Fechar", tint = UmixInk)
            }
            Text(
                text = "Editar perfil",
                style = TextStyle(fontFamily = Fraunces, fontWeight = FontWeight.Bold, fontSize = 20.sp),
                color = UmixTextDark
            )
        }
        Spacer(Modifier.height(10.dp))

        // ---------- Banner + foto ----------
        Box(Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(118.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Brush.linearGradient(listOf(UmixAccentBlue, UmixNavDark)))
                    .clickable {
                        if (user.isPremium) {
                            pickBanner.launch(imageOnly)
                        } else {
                            Toast.makeText(context, "A personalização de capa do perfil é exclusiva uMix Premium 👑", Toast.LENGTH_LONG).show()
                        }
                    }
            ) {
                if (banner != null) {
                    AsyncImage(
                        model = banner,
                        contentDescription = "Banner",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize()
                    )
                }
                EditBadge(
                    if (user.isPremium) "trocar capa (GIF ok)" else "capa (Exclusivo Premium 👑)",
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                )
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 12.dp)
                    .offset(y = 44.dp)
                    .clip(CircleShape)
                    .clickable { pickAvatar.launch(imageOnly) }
            ) {
                Avatar(name = name.ifBlank { user.name }, url = avatar)
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(4.dp)
                        .size(26.dp)
                        .background(UmixNavy, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Outlined.CameraAlt, contentDescription = "Trocar foto", tint = UmixYellowBright, modifier = Modifier.size(14.dp))
                }
            }
        }
        Spacer(Modifier.height(44.dp + 24.dp))

        // ---------- Campos ----------
        UmixTextField(
            label = "Nome de exibição:",
            value = name,
            onValueChange = { if (it.length <= 40) name = it },
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words)
        )

        Spacer(Modifier.height(14.dp))
        if (user.isPremium) {
            UmixTextField(
                label = "Nome de usuário (@handle):",
                value = username,
                onValueChange = { username = it.filter { ch -> ch.isLetterOrDigit() || ch == '_' }.lowercase().take(24) }
            )
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(UmixCardYellow)
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Icon(Icons.Outlined.Lock, contentDescription = null, tint = UmixTextSoft, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Column {
                    Text("@${user.username}", style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.Bold, fontSize = 13.sp), color = UmixTextDark)
                    Text("Alteração de @username é um recurso uMix Premium 👑", style = TextStyle(fontFamily = Montserrat, fontSize = 10.sp), color = UmixTextSoft)
                }
            }
        }

        Spacer(Modifier.height(18.dp))
        Text("Bio:", style = UmixText.FieldLabel, modifier = Modifier.padding(start = 10.dp, bottom = 4.dp))
        val bioStyle = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 19.sp, color = UmixWhite)
        BasicTextField(
            value = bio,
            onValueChange = { if (it.length <= BioMaxLength) bio = it },
            textStyle = bioStyle,
            cursorBrush = SolidColor(UmixYellowBright),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            modifier = Modifier.fillMaxWidth(),
            decorationBox = { inner ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 110.dp)
                        .background(UmixNavy, RoundedCornerShape(24.dp))
                        .padding(horizontal = 18.dp, vertical = 14.dp)
                ) {
                    if (bio.isEmpty()) Text("Conte um pouco sobre você e o que você ouve…", style = bioStyle.copy(color = UmixWhite.copy(alpha = 0.6f)))
                    inner()
                }
            }
        )

        // ---------- Cor do Perfil (Premium) ----------
        Spacer(Modifier.height(20.dp))
        Text("Cor do Perfil ${if (user.isPremium) "👑" else "(Exclusivo Premium 👑)"}:", style = UmixText.FieldLabel, modifier = Modifier.padding(start = 10.dp, bottom = 6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ProfileColors.forEach { (colorHex, _) ->
                val isSelected = selectedColor == colorHex
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(if (colorHex == null) UmixNavy else Color(android.graphics.Color.parseColor(colorHex)))
                        .border(if (isSelected) 3.dp else 1.dp, if (isSelected) UmixYellowBright else UmixDivider, CircleShape)
                        .clickable {
                            if (user.isPremium) {
                                selectedColor = colorHex
                            } else {
                                Toast.makeText(context, "Cores customizadas do perfil são exclusivas para assinantes Premium 👑", Toast.LENGTH_SHORT).show()
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (isSelected) {
                        Text("✓", style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.Bold, fontSize = 14.sp), color = UmixWhite)
                    }
                }
            }
        }

        // ---------- Medalhas do Perfil (Premium) ----------
        Spacer(Modifier.height(20.dp))
        Text("Medalhas do Perfil ${if (user.isPremium) "👑" else "(Exclusivo Premium 👑)"}:", style = UmixText.FieldLabel, modifier = Modifier.padding(start = 10.dp, bottom = 6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            AvailableBadges.forEach { badge ->
                val isSelected = badge in selectedBadges
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (isSelected) UmixNavy else UmixCardYellow)
                        .border(1.dp, if (isSelected) UmixNavy else UmixDivider, CircleShape)
                        .clickable {
                            if (user.isPremium) {
                                selectedBadges = if (isSelected) selectedBadges - badge else selectedBadges + badge
                            } else {
                                Toast.makeText(context, "Medalhas do perfil são exclusivas para assinantes Premium 👑", Toast.LENGTH_SHORT).show()
                            }
                        }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = badge,
                        style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.Bold, fontSize = 11.sp),
                        color = if (isSelected) UmixYellowBright else UmixTextDark
                    )
                }
            }
        }

        Spacer(Modifier.height(28.dp))
        UmixButton(
            text = "Salvar Perfil",
            onClick = {
                if (name.isBlank()) {
                    Toast.makeText(context, "O nome não pode ficar vazio", Toast.LENGTH_SHORT).show()
                } else if (username.isBlank()) {
                    Toast.makeText(context, "O nome de usuário não pode ficar vazio", Toast.LENGTH_SHORT).show()
                } else {
                    onSave(
                        user.copy(
                            name = name.trim(),
                            username = username.trim().lowercase(),
                            bio = bio.trim(),
                            avatarUrl = avatar,
                            bannerUrl = if (user.isPremium) banner else user.bannerUrl,
                            accentColor = if (user.isPremium) selectedColor else null,
                            badges = if (user.isPremium) selectedBadges else emptyList()
                        )
                    )
                }
            }
        )
    }
}

@Composable
private fun EditBadge(text: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .background(UmixNavy.copy(alpha = 0.6f), CircleShape)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Outlined.CameraAlt, contentDescription = null, tint = UmixWhite, modifier = Modifier.size(12.dp))
        Spacer(Modifier.width(4.dp))
        Text(text, style = TextStyle(fontFamily = Mono, fontWeight = FontWeight.Normal, fontSize = 9.sp), color = UmixWhite)
    }
}
