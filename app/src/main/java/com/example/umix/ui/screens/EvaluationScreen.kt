package com.example.umix.ui.screens

import android.widget.Toast
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.umix.data.Album
import com.example.umix.ui.theme.*

/**
 * Tela de avaliação (frame "tela de avaliação" do Figma): mesma cabeça da tela de produto,
 * estrelas de 1 a 5 e caixa de review por escrito. "Avaliar Álbum" envia.
 */
@Composable
fun EvaluationScreen(
    album: Album,
    onClose: () -> Unit,
    onSubmit: (rating: Int, text: String) -> Unit,
    onAddToPlaylist: () -> Unit = {},
    initialRating: Int = 0,   // > 0 quando é edição de uma avaliação existente
    initialText: String = ""
) {
    var rating by remember(album.id) { mutableIntStateOf(initialRating) }
    var text by remember(album.id) { mutableStateOf(initialText) }
    val context = LocalContext.current
    val soon: () -> Unit = { Toast.makeText(context, "Use o detalhe do álbum para ouvir prévias", Toast.LENGTH_SHORT).show() }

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
                .padding(horizontal = 38.dp)
                .padding(bottom = 32.dp)
        ) {
            AlbumHeader(album = album, onClose = onClose)

            Spacer(Modifier.height(8.dp))
            StarRating(rating = rating, onRate = { rating = it })

            Spacer(Modifier.height(10.dp))
            ActionBar(
                onAdd = onAddToPlaylist,
                onEvaluate = {
                    if (rating == 0) {
                        Toast.makeText(context, "Escolha de 1 a 5 estrelas", Toast.LENGTH_SHORT).show()
                    } else {
                        onSubmit(rating, text.trim())
                    }
                },
                onPlay = soon
            )

            Spacer(Modifier.height(18.dp))
            ReviewBox(value = text, onValueChange = { text = it })
        }
    }
}

@Composable
private fun StarRating(rating: Int, onRate: (Int) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center
    ) {
        for (i in 1..5) {
            val filled = i <= rating
            // A estrela "pula" ao ser preenchida
            val scale by animateFloatAsState(
                targetValue = if (filled) 1f else 0.86f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
                label = "star$i"
            )
            Icon(
                imageVector = Icons.Rounded.Star,
                contentDescription = "$i estrela${if (i > 1) "s" else ""}",
                tint = if (filled) UmixButtonYellow else UmixButtonYellow.copy(alpha = 0.28f),
                modifier = Modifier
                    .size(54.dp)
                    .graphicsLayer { scaleX = scale; scaleY = scale }
                    .selectable(
                        selected = rating == i,
                        role = Role.RadioButton,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        // Tocar de novo na nota atual zera
                        onClick = { onRate(if (rating == i) 0 else i) }
                    )
            )
        }
    }
}

@Composable
private fun ReviewBox(value: String, onValueChange: (String) -> Unit) {
    val style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 19.sp, color = UmixWhite)
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        textStyle = style,
        cursorBrush = SolidColor(UmixYellowBright),
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 236.dp),
        decorationBox = { inner ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 236.dp)
                    .background(UmixNavy, RoundedCornerShape(24.dp))
                    .padding(horizontal = 22.dp, vertical = 20.dp),
                contentAlignment = Alignment.TopStart
            ) {
                if (value.isEmpty()) {
                    Text("O que você achou?", style = style)
                }
                inner()
            }
        }
    )
}
