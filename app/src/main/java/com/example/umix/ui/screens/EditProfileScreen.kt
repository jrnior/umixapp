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
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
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

/** Edição do perfil: banner, foto, nome de exibição e bio. O @, email e signo vêm do cadastro. */
@Composable
fun EditProfileScreen(
    user: UserProfile,
    onClose: () -> Unit,
    onSave: (UserProfile) -> Unit
) {
    val context = LocalContext.current
    var name by remember { mutableStateOf(user.name) }
    var bio by remember { mutableStateOf(user.bio) }
    var avatar by remember { mutableStateOf(user.avatarUrl) }
    var banner by remember { mutableStateOf(user.bannerUrl) }

    val imageOnly = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
    val pickAvatar = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) avatar = uri.toString()
    }
    val pickBanner = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) banner = uri.toString()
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

        // ---------- Banner + foto (toque para trocar) ----------
        Box(Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(118.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Brush.linearGradient(listOf(UmixAccentBlue, UmixNavDark)))
                    .clickable { pickBanner.launch(imageOnly) }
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
                    "trocar banner",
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
        Text(
            text = "@${user.username}  ·  ${user.email}",
            style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.Normal, fontSize = 10.sp),
            color = UmixTextSoft,
            modifier = Modifier.padding(start = 10.dp, top = 6.dp)
        )

        Spacer(Modifier.height(20.dp))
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
                        .heightIn(min = 130.dp)
                        .background(UmixNavy, RoundedCornerShape(24.dp))
                        .padding(horizontal = 18.dp, vertical = 16.dp)
                ) {
                    if (bio.isEmpty()) Text("Conte um pouco sobre você e o que você ouve…", style = bioStyle.copy(color = UmixWhite.copy(alpha = 0.6f)))
                    inner()
                }
            }
        )
        Text(
            text = "${bio.length}/$BioMaxLength",
            style = UmixText.Mono10,
            modifier = Modifier
                .align(Alignment.End)
                .padding(top = 4.dp, end = 10.dp)
        )

        Spacer(Modifier.height(24.dp))
        UmixButton(
            text = "Salvar",
            onClick = {
                if (name.isBlank()) {
                    Toast.makeText(context, "O nome não pode ficar vazio", Toast.LENGTH_SHORT).show()
                } else {
                    onSave(user.copy(name = name.trim(), bio = bio.trim(), avatarUrl = avatar, bannerUrl = banner))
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
