package com.example.umix.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.umix.data.Album
import com.example.umix.data.AlbumRepository
import com.example.umix.ui.components.AlbumArt
import com.example.umix.ui.theme.*
import kotlinx.coroutines.delay

/**
 * Pop-up centralizado "sobre o que quer falar hoje?" (frame do Figma).
 * O desfoque do fundo é aplicado por quem chama (MainActivity), aqui só ficam o véu e o card.
 * Sem texto digitado mostra as últimas avaliações; ao digitar, busca álbuns no iTunes.
 */
@Composable
fun EvaluationSearchPopup(
    visible: Boolean,
    recent: List<Album>,
    onDismiss: () -> Unit,
    onAlbumSelected: (Album) -> Unit
) {
    BackHandler(enabled = visible, onBack = onDismiss)

    // Véu escuro: tocar fora fecha
    AnimatedVisibility(visible = visible, enter = fadeIn(tween(250)), exit = fadeOut(tween(200))) {
        Box(
            Modifier
                .fillMaxSize()
                .background(UmixNavDark.copy(alpha = 0.35f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .imePadding()
            .padding(horizontal = 20.dp, vertical = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(250)) + scaleIn(tween(300), initialScale = 0.9f),
            exit = fadeOut(tween(180)) + scaleOut(tween(200), targetScale = 0.94f)
        ) {
            PopupCard(recent = recent, onAlbumSelected = onAlbumSelected)
        }
    }
}

@Composable
private fun PopupCard(recent: List<Album>, onAlbumSelected: (Album) -> Unit) {
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<Album>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf(false) }
    val repository = remember { AlbumRepository() }
    val focusRequester = remember { FocusRequester() }
    val term = query.trim()

    // Abre já com o teclado no campo
    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    // Busca com espera de 400 ms (cancela a anterior ao digitar)
    LaunchedEffect(term) {
        if (term.length < 2) {
            results = emptyList(); loading = false; error = false
            return@LaunchedEffect
        }
        loading = true; error = false
        delay(400)
        repository.search(term, limit = 10)
            .onSuccess { results = it }
            .onFailure { error = true }
        loading = false
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(36.dp))
            .background(
                Brush.verticalGradient(
                    0f to UmixCream,
                    0.55f to UmixCream,
                    1f to UmixYellowBright
                )
            )
            // Impede que o toque no card feche o pop-up
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
            .padding(horizontal = 26.dp)
            .padding(top = 48.dp, bottom = 36.dp)
    ) {
        PopupSearchField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.focusRequester(focusRequester)
        )

        Spacer(Modifier.height(38.dp))
        val searching = term.length >= 2
        Text(
            text = if (searching) "Resultados" else "Últimas avaliações",
            style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.Bold, fontSize = 19.sp),
            color = UmixTextDark
        )
        Spacer(Modifier.height(12.dp))

        Column(
            modifier = Modifier
                .heightIn(max = 340.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val items = if (searching) results else recent.take(5)
            items.forEachIndexed { index, album ->
                PopupAlbumRow(
                    rank = if (searching) null else index + 1,
                    album = album,
                    onClick = { onAlbumSelected(album) }
                )
            }
            when {
                searching && loading -> PopupStatus("Buscando…")
                searching && error -> PopupStatus("Não foi possível buscar agora. Verifique sua conexão.")
                searching && results.isEmpty() -> PopupStatus("Nenhum álbum para “$term”")
                !searching && recent.isEmpty() -> PopupStatus("Você ainda não avaliou nada. Busque um álbum acima!")
            }
        }
    }
}

@Composable
private fun PopupSearchField(value: String, onValueChange: (String) -> Unit, modifier: Modifier = Modifier) {
    val focusManager = LocalFocusManager.current
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        textStyle = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.Medium, fontSize = 14.sp, color = UmixTextDark),
        cursorBrush = SolidColor(UmixNavy),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp),
        decorationBox = { inner ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(16.dp))
                    .background(UmixCardYellow)
                    .padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Outlined.Search, contentDescription = null, tint = UmixTextSoft, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(22.dp))
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty()) {
                        Text(
                            text = "sobre o que quer falar hoje?",
                            style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.Normal, fontSize = 14.sp),
                            color = UmixTextSoft.copy(alpha = 0.75f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    inner()
                }
                if (value.isNotEmpty()) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Limpar busca",
                        tint = UmixTextSoft,
                        modifier = Modifier
                            .size(18.dp)
                            .clickable { onValueChange("") }
                    )
                }
            }
        }
    )
}

@Composable
private fun PopupAlbumRow(rank: Int?, album: Album, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (rank != null) {
            Text(
                text = rank.toString(),
                style = TextStyle(fontFamily = Fraunces, fontWeight = FontWeight.Bold, fontSize = 18.sp),
                color = UmixAccentBlue,
                modifier = Modifier.width(28.dp)
            )
        }
        AlbumArt(
            colors = listOf(UmixCardYellow, UmixYellowBright),
            modifier = Modifier.size(50.dp),
            shape = RoundedCornerShape(10.dp),
            iconSize = 20.dp,
            imageUrl = album.coverUrl
        )
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = album.title,
                style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.SemiBold, fontSize = 14.sp),
                color = UmixTextDark,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = album.artist,
                style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.Normal, fontSize = 12.sp),
                color = UmixTextSoft,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        album.year?.let { Text(text = it, style = UmixText.Mono10, color = UmixAccentBlue) }
    }
}

@Composable
private fun PopupStatus(text: String) {
    Text(
        text = text,
        style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.Normal, fontSize = 12.sp),
        color = UmixTextSoft,
        modifier = Modifier.padding(vertical = 4.dp)
    )
}
