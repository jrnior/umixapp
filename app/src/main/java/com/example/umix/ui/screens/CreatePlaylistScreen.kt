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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.QueueMusic
import androidx.compose.material.icons.outlined.Search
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
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.example.umix.data.AlbumRepository
import com.example.umix.data.Playlist
import com.example.umix.data.PlaylistTrack
import com.example.umix.data.Song
import com.example.umix.ui.components.AlbumArt
import com.example.umix.ui.theme.*
import kotlinx.coroutines.delay
import java.util.UUID

/**
 * Tela de criação de playlists: capa opcional (ou capa automática da primeira faixa),
 * nome, descrição e busca de músicas reais no iTunes para montar a lista.
 */
@Composable
fun CreatePlaylistScreen(
    onClose: () -> Unit,
    onCreate: (Playlist) -> Unit
) {
    val context = LocalContext.current
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var coverUri by remember { mutableStateOf<String?>(null) }
    var selectedTracks by remember { mutableStateOf<List<PlaylistTrack>>(emptyList()) }

    var searchQuery by remember { mutableStateOf("") }
    var searchResults by remember { mutableStateOf<List<Song>>(emptyList()) }
    var searching by remember { mutableStateOf(false) }
    val albumRepository = remember { AlbumRepository() }

    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) coverUri = uri.toString()
    }

    LaunchedEffect(searchQuery.trim()) {
        val term = searchQuery.trim()
        if (term.length < 2) {
            searchResults = emptyList()
            searching = false
            return@LaunchedEffect
        }
        searching = true
        delay(350)
        albumRepository.searchSongs(term, limit = 12)
            .onSuccess { searchResults = it }
        searching = false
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onClose, modifier = Modifier.offset(x = (-10).dp)) {
                    Icon(Icons.Outlined.Close, contentDescription = "Fechar", tint = UmixInk)
                }
                Text(
                    text = "Nova Playlist",
                    style = TextStyle(fontFamily = Fraunces, fontWeight = FontWeight.Bold, fontSize = 20.sp),
                    color = UmixInk
                )
            }

            Spacer(Modifier.height(10.dp))

            // Capa da playlist
            val effectiveCover = coverUri ?: selectedTracks.firstOrNull { it.coverUrl != null }?.coverUrl
            Box(
                modifier = Modifier
                    .size(180.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(Color(0xFFD9D9D9))
                    .clickable {
                        pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                contentAlignment = Alignment.Center
            ) {
                if (effectiveCover != null) {
                    AsyncImage(
                        model = effectiveCover,
                        contentDescription = "Capa da playlist",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Outlined.QueueMusic, contentDescription = null, tint = UmixNavDark, modifier = Modifier.size(60.dp))
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "toque para escolher capa",
                            style = TextStyle(fontFamily = Mono, fontSize = 10.sp),
                            color = UmixNavDark.copy(alpha = 0.65f)
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            val nameStyle = TextStyle(
                fontFamily = Montserrat, fontWeight = FontWeight.Bold, fontSize = 22.sp,
                color = UmixInk, textAlign = TextAlign.Center
            )
            BasicTextField(
                value = name,
                onValueChange = { if (it.length <= 45) name = it },
                singleLine = true,
                textStyle = nameStyle,
                cursorBrush = SolidColor(UmixNavy),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth(),
                decorationBox = { inner ->
                    Box(contentAlignment = Alignment.Center) {
                        if (name.isEmpty()) Text("Nome da playlist", style = nameStyle.copy(color = UmixInk.copy(alpha = 0.35f)))
                        inner()
                    }
                }
            )

            Spacer(Modifier.height(16.dp))
            val descStyle = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 19.sp, color = UmixWhite)
            BasicTextField(
                value = description,
                onValueChange = { if (it.length <= 160) description = it },
                textStyle = descStyle,
                cursorBrush = SolidColor(UmixYellowBright),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth(),
                decorationBox = { inner ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 96.dp)
                            .background(UmixNavy, RoundedCornerShape(20.dp))
                            .padding(horizontal = 18.dp, vertical = 14.dp)
                    ) {
                        if (description.isEmpty()) {
                            Text("Qual é a vibe dessa playlist?", style = descStyle.copy(color = UmixWhite.copy(alpha = 0.6f)))
                        }
                        inner()
                    }
                }
            )

            Spacer(Modifier.height(20.dp))
            Text(
                text = "Adicionar músicas (${selectedTracks.size})",
                style = TextStyle(fontFamily = Fraunces, fontWeight = FontWeight.Bold, fontSize = 16.sp),
                color = UmixInk,
                modifier = Modifier.align(Alignment.Start)
            )
            Spacer(Modifier.height(8.dp))

            // Campo de busca de músicas no iTunes
            BasicTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                singleLine = true,
                textStyle = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.Medium, fontSize = 13.sp, color = UmixTextDark),
                cursorBrush = SolidColor(UmixNavy),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp),
                decorationBox = { inner ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(14.dp))
                            .background(UmixCardYellow)
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Outlined.Search, contentDescription = null, tint = UmixTextSoft, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = "Buscar música ou artista…",
                                    style = TextStyle(fontFamily = Montserrat, fontSize = 12.sp),
                                    color = UmixTextSoft
                                )
                            }
                            inner()
                        }
                        if (searchQuery.isNotEmpty()) {
                            Icon(
                                Icons.Outlined.Close,
                                contentDescription = "Limpar",
                                tint = UmixTextSoft,
                                modifier = Modifier
                                    .size(18.dp)
                                    .clickable { searchQuery = "" }
                            )
                        }
                    }
                }
            )

            if (searching) {
                Spacer(Modifier.height(8.dp))
                Text("Buscando faixas…", style = UmixText.Mono10)
            }

            if (searchResults.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(UmixCream.copy(alpha = 0.92f))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    searchResults.forEach { song ->
                        val added = selectedTracks.any { it.id == song.id }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    selectedTracks = if (added) {
                                        selectedTracks.filterNot { it.id == song.id }
                                    } else {
                                        selectedTracks + PlaylistTrack(
                                            id = song.id,
                                            title = song.name,
                                            artist = song.artist,
                                            albumTitle = song.albumTitle,
                                            coverUrl = song.coverUrl,
                                            previewUrl = song.previewUrl
                                        )
                                    }
                                }
                                .padding(vertical = 4.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AlbumArt(
                                colors = listOf(UmixCardYellow, UmixYellowBright),
                                modifier = Modifier.size(38.dp),
                                shape = RoundedCornerShape(8.dp),
                                iconSize = 16.dp,
                                imageUrl = song.coverUrl
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = song.name,
                                    style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.SemiBold, fontSize = 12.sp),
                                    color = UmixTextDark,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = song.artist,
                                    style = TextStyle(fontFamily = Montserrat, fontSize = 10.sp),
                                    color = UmixTextSoft,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (added) UmixNavy else UmixYellowBright)
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = if (added) "Adicionada" else "+ Add",
                                    style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.Bold, fontSize = 10.sp),
                                    color = if (added) UmixYellowBright else UmixInk
                                )
                            }
                        }
                    }
                }
            }

            if (selectedTracks.isNotEmpty()) {
                Spacer(Modifier.height(16.dp))
                Text(
                    text = "Faixas na playlist",
                    style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.Bold, fontSize = 13.sp),
                    color = UmixTextDark,
                    modifier = Modifier.align(Alignment.Start)
                )
                Spacer(Modifier.height(8.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(UmixCardYellow)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    selectedTracks.forEachIndexed { index, track ->
                        if (index > 0) HorizontalDivider(color = UmixDivider)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.MusicNote, contentDescription = null, tint = UmixNavy, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Column(Modifier.weight(1f)) {
                                Text(track.title, style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.SemiBold, fontSize = 12.sp), color = UmixTextDark, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(track.artist, style = TextStyle(fontFamily = Montserrat, fontSize = 10.sp), color = UmixTextSoft, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Icon(
                                Icons.Outlined.Close,
                                contentDescription = "Remover",
                                tint = UmixRed,
                                modifier = Modifier
                                    .size(18.dp)
                                    .clickable { selectedTracks = selectedTracks.filterNot { it.id == track.id } }
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(26.dp))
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
                                Toast.makeText(context, "Dê um nome para a playlist", Toast.LENGTH_SHORT).show()
                            } else {
                                onCreate(
                                    Playlist(
                                        id = UUID.randomUUID().toString(),
                                        name = name.trim(),
                                        trackCount = selectedTracks.size,
                                        coverUrl = effectiveCover,
                                        description = description.trim(),
                                        tracks = selectedTracks
                                    )
                                )
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Add, contentDescription = null, tint = UmixInk, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Criar playlist",
                            style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.SemiBold, fontSize = 13.sp),
                            color = UmixInk
                        )
                    }
                }
            }
        }
    }
}
