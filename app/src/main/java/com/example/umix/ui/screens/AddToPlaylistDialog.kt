package com.example.umix.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.umix.data.Album
import com.example.umix.data.Playlist
import com.example.umix.ui.components.AlbumArt
import com.example.umix.ui.theme.*

/**
 * Dialog para adicionar o álbum (ou suas faixas) a uma playlist existente, ou criar uma nova.
 */
@Composable
fun AddToPlaylistDialog(
    album: Album,
    playlists: List<Playlist>,
    onDismiss: () -> Unit,
    onSelectPlaylist: (Playlist) -> Unit,
    onCreateNewPlaylist: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(UmixCream)
                .padding(20.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Adicionar à playlist",
                    style = TextStyle(fontFamily = Fraunces, fontWeight = FontWeight.Bold, fontSize = 19.sp),
                    color = UmixTextDark,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Outlined.Close, contentDescription = "Fechar", tint = UmixInk)
                }
            }
            Text(
                text = "${album.title} · ${album.artist}",
                style = TextStyle(fontFamily = Montserrat, fontSize = 11.sp),
                color = UmixTextSoft,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(14.dp))

            if (playlists.isEmpty()) {
                Text(
                    text = "Você ainda não criou nenhuma playlist.",
                    style = TextStyle(fontFamily = Montserrat, fontSize = 12.sp),
                    color = UmixTextSoft,
                    modifier = Modifier.padding(vertical = 10.dp)
                )
            } else {
                Column(
                    modifier = Modifier
                        .heightIn(max = 260.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    playlists.forEach { pl ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(UmixCardYellow)
                                .clickable { onSelectPlaylist(pl) }
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AlbumArt(
                                colors = listOf(UmixAccentBlue, UmixNavy),
                                modifier = Modifier.size(40.dp),
                                shape = RoundedCornerShape(8.dp),
                                iconSize = 18.dp,
                                imageUrl = pl.coverUrl
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = pl.name,
                                    style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.SemiBold, fontSize = 13.sp),
                                    color = UmixTextDark,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val count = pl.tracks.size.coerceAtLeast(pl.trackCount)
                                Text(
                                    text = "$count ${if (count == 1) "faixa" else "faixas"}",
                                    style = TextStyle(fontFamily = Montserrat, fontSize = 10.sp),
                                    color = UmixTextSoft
                                )
                            }
                            Icon(Icons.Outlined.Add, contentDescription = null, tint = UmixNavy, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .clip(CircleShape)
                    .background(UmixNavy)
                    .clickable(onClick = onCreateNewPlaylist),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null, tint = UmixYellowBright, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Criar nova playlist",
                    style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.Bold, fontSize = 13.sp),
                    color = UmixYellowBright
                )
            }
        }
    }
}
