package com.example.umix.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.PlayArrow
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.umix.data.Album
import com.example.umix.data.AlbumRepository
import com.example.umix.data.Track
import com.example.umix.player.rememberPreviewPlayer
import com.example.umix.ui.components.AlbumArt
import com.example.umix.ui.theme.*
import androidx.lifecycle.LifecycleOwner
import kotlinx.coroutines.delay

private val SideLine = androidx.compose.ui.graphics.Color(0xFF53586E)

/**
 * Tela de produto do álbum (frame "pagamentos" do Figma, reaproveitado como modelo).
 * Serve para qualquer álbum retornado pela API do iTunes: capa, título, artista,
 * barra de ações e lista de faixas (buscadas via lookup).
 */
@Composable
fun AlbumDetailScreen(
    album: Album,
    onClose: () -> Unit,
    onEvaluate: () -> Unit
) {
    val context = LocalContext.current
    val soon: () -> Unit = { Toast.makeText(context, "Em breve", Toast.LENGTH_SHORT).show() }

    // Faixas: null = carregando
    val repository = remember { AlbumRepository() }
    var tracks by remember(album.id) { mutableStateOf<List<Track>?>(null) }
    var error by remember(album.id) { mutableStateOf(false) }
    LaunchedEffect(album.id) {
        repository.tracks(album.id)
            .onSuccess { tracks = it }
            .onFailure { error = true }
    }

    // ---------- Prévias (30 s do iTunes) ----------
    val player = rememberPreviewPlayer(context as? LifecycleOwner)
    val playable = tracks.orEmpty().filter { it.previewUrl != null }
    // Ao terminar uma prévia, segue para a próxima faixa do álbum que tenha prévia
    player.onCompletion = { finishedId ->
        val index = playable.indexOfFirst { it.id == finishedId }
        playable.getOrNull(index + 1)?.let { next -> player.start(next.id, next.previewUrl!!) }
    }
    player.onError = {
        Toast.makeText(context, "Não foi possível tocar a prévia. Verifique sua conexão.", Toast.LENGTH_SHORT).show()
    }
    fun playTrack(track: Track) {
        val url = track.previewUrl
        if (url == null) {
            Toast.makeText(context, "Prévia indisponível para esta faixa", Toast.LENGTH_SHORT).show()
        } else {
            player.toggle(track.id, url)
        }
    }
    // Barra de progresso da faixa atual (atualiza enquanto toca)
    var progress by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(player.currentId, player.isPlaying) {
        if (player.currentId == null) progress = 0f
        while (player.isPlaying) {
            progress = player.progress()
            delay(200)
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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 38.dp)
                .padding(bottom = 32.dp)
        ) {
            AlbumHeader(album = album, onClose = onClose)

            Spacer(Modifier.height(14.dp))
            ActionBar(
                onAdd = soon,
                onEvaluate = onEvaluate,
                // Play da barra: continua/pausa a faixa atual ou começa pela primeira com prévia
                onPlay = {
                    val current = playable.firstOrNull { it.id == player.currentId }
                    when {
                        current != null -> playTrack(current)
                        playable.isNotEmpty() -> playTrack(playable.first())
                        tracks == null -> Toast.makeText(context, "Carregando faixas…", Toast.LENGTH_SHORT).show()
                        else -> Toast.makeText(context, "Este álbum não tem prévias disponíveis", Toast.LENGTH_SHORT).show()
                    }
                },
                isPlaying = player.isPlaying || player.isLoading
            )

            Spacer(Modifier.height(30.dp))
            val loaded = tracks
            when {
                loaded != null && loaded.isNotEmpty() ->
                    splitSides(loaded).forEachIndexed { index, side ->
                        if (index > 0) Spacer(Modifier.height(18.dp))
                        SideHeader("Lado ${('A' + index)}")
                        side.forEach { track ->
                            val isCurrent = track.id == player.currentId
                            TrackRow(
                                track = track,
                                isCurrent = isCurrent,
                                isPlaying = isCurrent && player.isPlaying,
                                isLoading = isCurrent && player.isLoading,
                                progress = if (isCurrent) progress else 0f,
                                onClick = { playTrack(track) }
                            )
                        }
                    }
                loaded != null -> StatusText("Nenhuma faixa disponível para este álbum.")
                error -> StatusText("Não foi possível carregar as faixas. Verifique sua conexão.")
                else -> StatusText("Carregando faixas…")
            }
        }
    }
}

/** Fundo creme -> amarelo das telas de álbum (produto e avaliação). */
internal val AlbumScreenBackground = Brush.verticalGradient(
    0f to UmixCream,
    0.45f to UmixCream,
    1f to UmixYellowBright
)

/** X de fechar + capa grande + título + artista (compartilhado entre produto e avaliação). */
@Composable
internal fun AlbumHeader(album: Album, onClose: () -> Unit) {
    IconButton(
        onClick = onClose,
        modifier = Modifier.offset(x = (-14).dp)
    ) {
        Icon(Icons.Outlined.Close, contentDescription = "Fechar", tint = UmixInk)
    }
    Spacer(Modifier.height(10.dp))

    AlbumArt(
        colors = listOf(UmixCardYellow, UmixYellowBright),
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(294f / 270f),
        shape = RoundedCornerShape(32.dp),
        iconSize = 64.dp,
        imageUrl = album.largeCoverUrl
    )

    Spacer(Modifier.height(10.dp))
    Text(
        text = album.title,
        style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.SemiBold, fontSize = 22.sp, lineHeight = 26.sp),
        color = UmixInk,
        textAlign = TextAlign.Center,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.fillMaxWidth()
    )
    Text(
        text = album.artist,
        style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.Normal, fontSize = 18.sp),
        color = UmixInk,
        textAlign = TextAlign.Center,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.fillMaxWidth()
    )
}

/** Pílula azul-marinho: "+" | Avaliar Álbum | play. */
@Composable
internal fun ActionBar(
    onAdd: () -> Unit,
    onEvaluate: () -> Unit,
    onPlay: () -> Unit,
    isPlaying: Boolean = false
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .background(UmixNavy, CircleShape)
            .padding(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RoundAction(Icons.Outlined.Add, "Adicionar à lista", onAdd)
        Box(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 6.dp)
                .fillMaxHeight()
                .background(UmixYellowBright, CircleShape)
                .clickable(onClick = onEvaluate),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Avaliar Álbum",
                style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.SemiBold, fontSize = 13.sp),
                color = UmixInk
            )
        }
        RoundAction(
            if (isPlaying) Icons.Rounded.Pause else Icons.Outlined.PlayArrow,
            if (isPlaying) "Pausar prévia" else "Ouvir prévia",
            onPlay
        )
    }
}

@Composable
private fun RoundAction(icon: ImageVector, description: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .border(1.dp, UmixTextSoft, CircleShape)
            .background(UmixNavy, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = description, tint = UmixWhite, modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun SideHeader(text: String) {
    Text(
        text = text,
        style = TextStyle(fontFamily = Mono, fontWeight = FontWeight.Bold, fontSize = 18.sp),
        color = UmixInk
    )
    HorizontalDivider(
        modifier = Modifier.padding(top = 2.dp, bottom = 6.dp),
        thickness = 1.dp,
        color = SideLine
    )
}

@Composable
private fun TrackRow(
    track: Track,
    isCurrent: Boolean,
    isPlaying: Boolean,
    isLoading: Boolean,
    progress: Float,
    onClick: () -> Unit
) {
    val hasPreview = track.previewUrl != null
    val textColor = if (isCurrent) UmixAccentBlue else UmixInk
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 3.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // Indicador: play (tem prévia) / pause (tocando) / girando (carregando)
            Box(Modifier.size(22.dp), contentAlignment = Alignment.CenterStart) {
                when {
                    isLoading -> CircularProgressIndicator(
                        modifier = Modifier.size(14.dp),
                        strokeWidth = 2.dp,
                        color = UmixAccentBlue
                    )
                    hasPreview -> Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isPlaying) "Pausar ${track.name}" else "Ouvir prévia de ${track.name}",
                        tint = if (isCurrent) UmixAccentBlue else UmixInk.copy(alpha = 0.35f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Text(
                text = track.name,
                style = TextStyle(fontFamily = Mono, fontWeight = FontWeight.Bold, fontSize = 15.sp),
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(12.dp))
            Text(
                text = formatDuration(track.durationMillis),
                style = TextStyle(fontFamily = Mono, fontWeight = FontWeight.Bold, fontSize = 15.sp),
                color = textColor
            )
        }
        // Progresso da prévia (só na faixa atual)
        if (isCurrent) {
            Box(
                modifier = Modifier
                    .padding(start = 22.dp, top = 4.dp)
                    .fillMaxWidth()
                    .height(3.dp)
                    .clip(CircleShape)
                    .background(UmixAccentBlue.copy(alpha = 0.18f))
            ) {
                Box(
                    Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(progress.coerceIn(0f, 1f))
                        .background(UmixAccentBlue, CircleShape)
                )
            }
        }
    }
}

@Composable
private fun StatusText(text: String) {
    Text(
        text = text,
        style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.Normal, fontSize = 12.sp),
        color = UmixTextSoft,
        modifier = Modifier.padding(vertical = 8.dp)
    )
}

/** Álbuns com vários discos viram um "lado" por disco; disco único é dividido ao meio (A/B). */
private fun splitSides(tracks: List<Track>): List<List<Track>> {
    val byDisc = tracks.groupBy { it.disc }.toSortedMap().values.toList()
    if (byDisc.size > 1) return byDisc
    if (tracks.size <= 1) return listOf(tracks)
    val half = (tracks.size + 1) / 2
    return listOf(tracks.take(half), tracks.drop(half))
}

private fun formatDuration(millis: Long?): String {
    if (millis == null) return "--:--"
    val totalSeconds = millis / 1000
    return "%d:%02d".format(totalSeconds / 60, totalSeconds % 60)
}
