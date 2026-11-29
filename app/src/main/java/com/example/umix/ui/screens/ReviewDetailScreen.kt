package com.example.umix.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.umix.data.Album
import com.example.umix.data.ProfileReview
import com.example.umix.data.UserProfile
import com.example.umix.ui.theme.*

/**
 * Avaliação publicada, em modo leitura: mesma cabeça da tela de avaliação, estrelas dadas
 * e o texto escrito. A seta leva para o produto do álbum (faixas e detalhes).
 *
 * @param album álbum real do iTunes; null se ainda não foi encontrado (a seta fica desativada)
 */
@Composable
fun ReviewDetailScreen(
    review: ProfileReview,
    album: Album?,
    author: UserProfile,
    onClose: () -> Unit,
    onOpenAlbum: (Album) -> Unit,
    onEdit: (Album) -> Unit
) {
    // Sem álbum real ainda: monta um provisório só para exibir título e artista
    val shown = album ?: Album(
        id = -1, title = review.title, artist = review.artist,
        coverUrl = null, year = null, genre = null, trackCount = null
    )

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
            AlbumHeader(album = shown, onClose = onClose)

            // ---------- Estrelas (somente leitura) ----------
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                repeat(5) { i ->
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = null,
                        tint = if (i < review.stars) UmixButtonYellow else UmixButtonYellow.copy(alpha = 0.28f),
                        modifier = Modifier.size(46.dp)
                    )
                }
            }

            // ---------- Seta para o álbum ----------
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .clip(CircleShape)
                    .background(UmixNavy)
                    .clickable(enabled = album != null) { album?.let(onOpenAlbum) }
                    .padding(start = 22.dp, end = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (album != null) "Ver faixas e detalhes do álbum" else "Carregando álbum…",
                    style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.SemiBold, fontSize = 13.sp),
                    color = UmixYellowBright,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .alpha(if (album != null) 1f else 0.4f)
                        .background(UmixYellowBright, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "Abrir detalhes do álbum",
                        tint = UmixInk,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // ---------- O que foi escrito ----------
            Spacer(Modifier.height(18.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 180.dp)
                    .background(UmixNavy, RoundedCornerShape(24.dp))
                    .padding(horizontal = 22.dp, vertical = 20.dp)
            ) {
                Text(
                    text = "@${author.username} avaliou",
                    style = TextStyle(fontFamily = Mono, fontWeight = FontWeight.Normal, fontSize = 10.sp),
                    color = UmixYellowBright
                )
                Spacer(Modifier.height(10.dp))
                if (review.text.isNotBlank()) {
                    Text(
                        text = review.text,
                        style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 19.sp),
                        color = UmixWhite
                    )
                } else {
                    Text(
                        text = "Nenhum comentário escrito, só as estrelas.",
                        style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.Normal, fontStyle = FontStyle.Italic, fontSize = 13.sp),
                        color = UmixWhite.copy(alpha = 0.6f)
                    )
                }
            }

            // ---------- Editar ----------
            if (album != null) {
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .clip(CircleShape)
                        .clickable { onEdit(album) }
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Outlined.Edit, contentDescription = null, tint = UmixAccentBlue, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Editar avaliação",
                        style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.SemiBold, fontSize = 12.sp),
                        color = UmixAccentBlue
                    )
                }
            }
        }
    }
}
