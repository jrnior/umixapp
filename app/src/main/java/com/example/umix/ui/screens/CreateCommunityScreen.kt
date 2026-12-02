package com.example.umix.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Group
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
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.example.umix.data.ProfileCommunity
import com.example.umix.data.UserProfile
import com.example.umix.ui.theme.*

private val ImagePlaceholder = Color(0xFFD9D9D9)

/**
 * Criação de comunidade (frame "tela de comunidades" do Figma): imagem, nome,
 * "Criado por", descrição e membros (no início, só quem criou).
 */
@Composable
fun CreateCommunityScreen(
    user: UserProfile,
    onClose: () -> Unit,
    onCreate: (ProfileCommunity) -> Unit
) {
    val context = LocalContext.current
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var imageUri by remember { mutableStateOf<String?>(null) }

    // Seletor de fotos do sistema (não precisa de permissão)
    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) imageUri = uri.toString()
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
                    .offset(x = (-2).dp)
            ) {
                Icon(Icons.Outlined.Close, contentDescription = "Fechar", tint = UmixInk)
            }
            Spacer(Modifier.height(10.dp))

            // ---------- Imagem ----------
            Box(
                modifier = Modifier
                    .padding(horizontal = 26.dp)
                    .fillMaxWidth()
                    .aspectRatio(294f / 292f)
                    .clip(RoundedCornerShape(32.dp))
                    .background(ImagePlaceholder)
                    .clickable {
                        pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                contentAlignment = Alignment.Center
            ) {
                if (imageUri != null) {
                    AsyncImage(
                        model = imageUri,
                        contentDescription = "Imagem da comunidade",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Outlined.Group, contentDescription = null, tint = UmixNavDark, modifier = Modifier.size(96.dp))
                        Text(
                            text = "toque para escolher uma imagem",
                            style = TextStyle(fontFamily = Mono, fontWeight = FontWeight.Normal, fontSize = 10.sp),
                            color = UmixNavDark.copy(alpha = 0.6f)
                        )
                    }
                }
            }

            // ---------- Nome ----------
            Spacer(Modifier.height(10.dp))
            val nameStyle = TextStyle(
                fontFamily = Montserrat, fontWeight = FontWeight.Bold, fontSize = 24.sp,
                color = UmixInk, textAlign = TextAlign.Center
            )
            BasicTextField(
                value = name,
                onValueChange = { if (it.length <= 40) name = it },
                singleLine = true,
                textStyle = nameStyle,
                cursorBrush = SolidColor(UmixNavy),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                modifier = Modifier.fillMaxWidth(),
                decorationBox = { inner ->
                    Box(contentAlignment = Alignment.Center) {
                        if (name.isEmpty()) Text("Nome", style = nameStyle.copy(color = UmixInk.copy(alpha = 0.35f)))
                        inner()
                    }
                }
            )
            Text(
                text = "Criado por: @${user.username}",
                style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.Normal, fontSize = 18.sp),
                color = UmixInk,
                textAlign = TextAlign.Center
            )

            // ---------- Descrição ----------
            Spacer(Modifier.height(24.dp))
            val descStyle = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 19.sp, color = UmixWhite)
            BasicTextField(
                value = description,
                onValueChange = { description = it },
                textStyle = descStyle,
                cursorBrush = SolidColor(UmixYellowBright),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth(),
                decorationBox = { inner ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 224.dp)
                            .background(UmixNavy, RoundedCornerShape(24.dp))
                            .padding(horizontal = 18.dp, vertical = 20.dp)
                    ) {
                        if (description.isEmpty()) Text("Conte um pouco sobre sua comunidade:", style = descStyle)
                        inner()
                    }
                }
            )

            // ---------- Membros ----------
            Spacer(Modifier.height(16.dp))
            Text(
                text = "Membros:",
                style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.Normal, fontSize = 18.sp),
                color = UmixInk
            )
            Spacer(Modifier.height(14.dp))
            // Grade de 4 por linha; na criação só existe o criador
            val members = listOf(user)
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                members.chunked(4).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { MemberChip(it, Modifier.weight(1f)) }
                        repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }

            // ---------- Criar ----------
            Spacer(Modifier.height(28.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(CircleShape)
                    .background(UmixNavy)
                    .padding(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(UmixYellowBright)
                        .clickable {
                            if (name.isBlank()) {
                                Toast.makeText(context, "Dê um nome para a comunidade", Toast.LENGTH_SHORT).show()
                            } else {
                                onCreate(
                                    ProfileCommunity(
                                        name = name.trim(),
                                        members = 1,
                                        highlight = user.communities.size % 2 == 1,
                                        imageUri = imageUri,
                                        description = description.trim(),
                                        createdBy = user.username
                                    )
                                )
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Criar comunidade",
                        style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.SemiBold, fontSize = 13.sp),
                        color = UmixInk
                    )
                }
            }
        }
    }
}

/** Avatar pequeno + "Nome S." (como "Bruno B." no Figma). */
@Composable
private fun MemberChip(member: UserProfile, modifier: Modifier = Modifier) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(UmixNavDark),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = member.name.firstOrNull()?.uppercase() ?: "?",
                style = TextStyle(fontFamily = Fraunces, fontWeight = FontWeight.Bold, fontSize = 12.sp),
                color = UmixYellowBright
            )
            if (member.avatarUrl != null) {
                AsyncImage(
                    model = member.avatarUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        Spacer(Modifier.width(5.dp))
        Text(
            text = shortName(member.name),
            style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.Bold, fontSize = 11.sp),
            color = UmixInk,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** "Junior Souza" -> "Junior S." */
private fun shortName(name: String): String {
    val parts = name.trim().split(Regex("\\s+"))
    return if (parts.size >= 2) "${parts.first()} ${parts.last().first()}." else parts.first()
}
