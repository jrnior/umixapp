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
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.LifecycleOwner
import com.example.umix.data.AlbumRepository
import com.example.umix.data.Playlist
import com.example.umix.data.PlaylistTrack
import com.example.umix.data.Song
import com.example.umix.player.rememberPreviewPlayer
import com.example.umix.ui.components.AlbumArt
import com.example.umix.ui.theme.*
import kotlinx.coroutines.delay

/**
 * Detalhe da playlist: mostra capa, descrição, toca prévias de 30 s das faixas,
 * permite adicionar/remover músicas e excluir a playlist (quando do próprio usuário).
 */
@Composable
fun PlaylistDetailScreen(
    playlist: Playlist,
    isOwner: Boolean,
    onClose: () -> Unit,
    onUpdate: (Playlist) -> Unit,
    onDelete: (Playlist) -> Unit
) {
    val context = LocalContext.current
    val player = rememberPreviewPlayer(context as? LifecycleOwner)
    val albumRepository = remember { AlbumRepository() }
    var showSearch by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<Song>>(emptyList()) }
    var searching by remember { mutableStateOf(false) }

    player.onError = {
        Toast.makeText(context, "Não foi possível tocar a prévia.", Toast.LENGTH_SHORT).show()
    }

    LaunchedEffect(query.trim(), showSearch) {
        if (!showSearch || query.trim().length < 2) {
            results = emptyList()
            searching = false
            return@LaunchedEffect
        }
        searching = true
        delay(350)
        albumRepository.searchSongs(query.trim(), limit = 10)
            .onSuccess { results = it }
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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onClose, modifier = Modifier.offset(x = (-10).dp)) {
                    Icon(Icons.Outlined.Close, contentDescription = "Fechar", tint = UmixInk)
                }
                Spacer(Modifier.weight(1f))
                if (isOwner) {
                    IconButton(onClick = { onDelete(playlist) }) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Excluir playlist", tint = UmixRed)
                    }
                }
            }

            AlbumArt(
                colors = listOf(ColorPairPurple, UmixNavy),
                modifier = Modifier.size(190.dp),
                shape = RoundedCornerShape(28.dp),
                iconSize = 56.dp,
                imageUrl = playlist.coverUrl ?: playlist.tracks.firstOrNull { it.coverUrl != null }?.coverUrl
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = playlist.name,
                style = TextStyle(fontFamily = Fraunces, fontWeight = FontWeight.Bold, fontSize = 24.sp),
                color = UmixInk,
                textAlign = TextAlign.Center
            )
            if (playlist.description.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = playlist.description,
                    style = TextStyle(fontFamily = Montserrat, fontSize = 12.sp),
                    color = UmixTextSoft,
                    textAlign = TextAlign.Center
                )
            }
            Spacer(Modifier.height(4.dp))
            val totalTracks = playlist.tracks.size.coerceAtLeast(playlist.trackCount)
            Text(
                text = "$totalTracks ${if (totalTracks == 1) "faixa" else "faixas"}",
                style = UmixText.Mono10,
                color = UmixAccentBlue
            )

            if (isOwner) {
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(UmixNavy)
                        .clickable { showSearch = !showSearch }
                        .padding(horizontal = 16.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, tint = UmixYellowBright, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (showSearch) "Fechar busca" else "Adicionar músicas",
                        style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.SemiBold, fontSize = 12.sp),
                        color = UmixYellowBright
                    )
                }
            }

            if (showSearch && isOwner) {
                Spacer(Modifier.height(12.dp))
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    textStyle = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.Medium, fontSize = 13.sp, color = UmixTextDark),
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
                            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                                if (query.isEmpty()) Text("Buscar música para adicionar…", style = TextStyle(fontFamily = Montserrat, fontSize = 12.sp), color = UmixTextSoft)
                                inner()
                            }
                        }
                    }
                )
                if (searching) {
                    Spacer(Modifier.height(6.dp))
                    Text("Buscando…", style = UmixText.Mono10)
                }
                if (results.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(UmixCream)
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        results.forEach { song ->
                            val already = playlist.tracks.any { it.id == song.id }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(enabled = !already) {
                                        val nextTracks = playlist.tracks + PlaylistTrack(
                                            id = song.id,
                                            title = song.name,
                                            artist = song.artist,
                                            albumTitle = song.albumTitle,
                                            coverUrl = song.coverUrl,
                                            previewUrl = song.previewUrl
                                        )
                                        onUpdate(
                                            playlist.copy(
                                                tracks = nextTracks,
                                                trackCount = nextTracks.size,
                                                coverUrl = playlist.coverUrl ?: song.coverUrl
                                            )
                                        )
                                        Toast.makeText(context, "Adicionada à playlist!", Toast.LENGTH_SHORT).show()
                                    }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AlbumArt(
                                    colors = listOf(UmixCardYellow, UmixYellowBright),
                                    modifier = Modifier.size(36.dp),
                                    shape = RoundedCornerShape(8.dp),
                                    iconSize = 16.dp,
                                    imageUrl = song.coverUrl
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(song.name, style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.SemiBold, fontSize = 12.sp), color = UmixTextDark, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(song.artist, style = TextStyle(fontFamily = Montserrat, fontSize = 10.sp), color = UmixTextSoft, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Text(
                                    text = if (already) "Já está" else "+ Add",
                                    style = TextStyle(fontFamily = Mono, fontWeight = FontWeight.Bold, fontSize = 10.sp),
                                    color = if (already) UmixTextSoft else UmixAccentBlue
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(22.dp))
            if (playlist.tracks.isEmpty()) {
                Text(
                    text = "Esta playlist ainda não tem músicas adicionadas.",
                    style = TextStyle(fontFamily = Montserrat, fontSize = 12.sp),
                    color = UmixTextSoft,
                    textAlign = TextAlign.Center
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(UmixCream.copy(alpha = 0.92f))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    playlist.tracks.forEachIndexed { index, track ->
                        if (index > 0) HorizontalDivider(color = UmixDivider)
                        val isCurrent = player.currentId == track.id
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    val url = track.previewUrl
                                    if (url == null) {
                                        Toast.makeText(context, "Prévia indisponível para esta faixa", Toast.LENGTH_SHORT).show()
                                    } else {
                                        player.toggle(track.id, url)
                                    }
                                }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(Modifier.size(28.dp), contentAlignment = Alignment.Center) {
                                when {
                                    isCurrent && player.isLoading -> CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp, color = UmixAccentBlue)
                                    track.previewUrl != null -> Icon(
                                        imageVector = if (isCurrent && player.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = null,
                                        tint = if (isCurrent) UmixAccentBlue else UmixNavy,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    else -> Text("${index + 1}", style = UmixText.Mono10, color = UmixTextSoft)
                                }
                            }
                            Spacer(Modifier.width(8.dp))
                            AlbumArt(
                                colors = listOf(UmixCardYellow, UmixYellowBright),
                                modifier = Modifier.size(38.dp),
                                shape = RoundedCornerShape(8.dp),
                                iconSize = 16.dp,
                                imageUrl = track.coverUrl
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = track.title,
                                    style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.SemiBold, fontSize = 13.sp),
                                    color = if (isCurrent) UmixAccentBlue else UmixTextDark,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = track.artist,
                                    style = TextStyle(fontFamily = Montserrat, fontSize = 10.sp),
                                    color = UmixTextSoft,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (isOwner) {
                                Icon(
                                    Icons.Outlined.Close,
                                    contentDescription = "Remover faixa",
                                    tint = UmixRed.copy(alpha = 0.75f),
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clickable {
                                            val updatedTracks = playlist.tracks.filterNot { it.id == track.id }
                                            onUpdate(playlist.copy(tracks = updatedTracks, trackCount = updatedTracks.size))
                                        }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private val ColorPairPurple = androidx.compose.ui.graphics.Color(0xFF6F5BA8)
