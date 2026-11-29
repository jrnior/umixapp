package com.example.umix.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.umix.data.Album
import com.example.umix.data.AlbumRepository
import com.example.umix.data.Communities
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import com.example.umix.data.Posts
import com.example.umix.data.FeedPost
import com.example.umix.data.ProfileCommunity
import com.example.umix.data.Song
import com.example.umix.ui.components.CommunityAvatar
import com.example.umix.ui.components.AlbumArt
import com.example.umix.ui.components.ChipAccent
import com.example.umix.ui.components.UmixChip
import com.example.umix.ui.theme.*
import kotlinx.coroutines.delay

/** Estado da busca: fica no app (fora da tela) para sobreviver à troca de abas. */
class SearchUiState {
    var query by mutableStateOf("")
    // Gênero escolhido (um por vez; tocar de novo desmarca) e músicas já carregadas por gênero
    var selectedGenre by mutableStateOf<String?>(null)
    var genreSongs by mutableStateOf<Map<String, List<Song>>>(emptyMap())
    var genreLoading by mutableStateOf(false)
    var genreError by mutableStateOf(false)
    var genreExpanded by mutableStateOf(false)

    // Resultados da busca de álbuns (iTunes)
    var albums by mutableStateOf<List<Album>>(emptyList())
    var loading by mutableStateOf(false)
    var error by mutableStateOf(false)
    var lastQuery by mutableStateOf("")
}


// ---------- Dados de exemplo ----------
/** Gêneros como no Apple Music. `term` é o nome do gênero na loja do iTunes (Brasil). */
private data class Genre(val label: String, val term: String, val accent: ChipAccent)

private val genres = listOf(
    Genre("Pop", "Pop", ChipAccent.Blue),
    Genre("Sertanejo", "Sertanejo", ChipAccent.Yellow),
    Genre("Funk", "Funk", ChipAccent.Blue),
    Genre("MPB", "MPB", ChipAccent.Yellow),
    Genre("Rock", "Rock", ChipAccent.Blue),
    Genre("Hip-Hop/Rap", "Hip-Hop/Rap", ChipAccent.Yellow),
    Genre("Pagode", "Pagode", ChipAccent.Blue),
    Genre("Samba", "Samba", ChipAccent.Yellow),
    Genre("K-Pop", "K-Pop", ChipAccent.Blue),
    Genre("Eletrônica", "Eletrônica", ChipAccent.Yellow),
    Genre("R&B/Soul", "R&B/Soul", ChipAccent.Blue),
    Genre("Alternativo", "Alternativo", ChipAccent.Yellow),
    Genre("Jazz", "Jazz", ChipAccent.Blue),
    Genre("Gospel", "Gospel", ChipAccent.Yellow),
    Genre("Reggae", "Reggae", ChipAccent.Blue),
)

private const val GenrePreviewCount = 8

/** Álbum do "Top comentados": soma dos comentários de todas as reviews dele no Feed. */
private data class TopCommented(val album: Album, val comments: Int)

private const val TopCommentedCount = 5

/** Agrupa os posts do Feed por álbum e ordena pelo total de comentários (só álbuns com ao menos 1). */
private fun topCommented(posts: List<FeedPost>): List<TopCommented> =
    posts.groupBy { it.album.id }
        .map { (_, list) -> TopCommented(list.first().album, list.sumOf { it.commentsCount }) }
        .filter { it.comments > 0 }
        .sortedByDescending { it.comments }
        .take(TopCommentedCount)

@Composable
fun SearchScreen(
    state: SearchUiState,
    onAlbumClick: (Album) -> Unit = {},
    onCommunityClick: (ProfileCommunity) -> Unit = {}
) {
    val query = state.query.trim()
    // Só comunidades criadas por usuários do app
    val communities by Communities.repository.communities.collectAsState()
    fun matches(vararg fields: String) = query.isEmpty() || fields.any { it.contains(query, ignoreCase = true) }
    // "Top comentados" a partir das reviews reais do Feed (atualiza sozinho)
    val feedPosts by Posts.repository.posts.collectAsState()
    val top = remember(feedPosts) { topCommented(feedPosts) }
    val visibleTop = top.filter { matches(it.album.title, it.album.artist) }

    // Busca no iTunes: espera 400 ms parado de digitar (o LaunchedEffect cancela a busca anterior)
    val repository = remember { AlbumRepository() }
    val searching = query.length >= 2

    // Músicas do gênero selecionado (guardadas em cache para não buscar de novo)
    LaunchedEffect(state.selectedGenre) {
        val label = state.selectedGenre ?: return@LaunchedEffect
        state.genreExpanded = false
        if (state.genreSongs.containsKey(label)) return@LaunchedEffect
        val genre = genres.first { it.label == label }
        state.genreLoading = true
        state.genreError = false
        repository.songsByGenre(genre.term)
            .onSuccess { state.genreSongs = state.genreSongs + (label to it) }
            .onFailure { state.genreError = true }
        state.genreLoading = false
    }
    LaunchedEffect(query) {
        if (query.length < 2) {
            state.albums = emptyList()
            state.loading = false
            state.error = false
            state.lastQuery = ""
            return@LaunchedEffect
        }
        if (query == state.lastQuery) {
            state.loading = false
            return@LaunchedEffect
        }
        state.loading = true
        state.error = false
        delay(400)
        repository.search(query)
            .onSuccess {
                state.albums = it
                state.lastQuery = query
            }
            .onFailure { state.error = true }
        state.loading = false
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(UmixCream)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp)
            .padding(top = 16.dp, bottom = 112.dp)
    ) {
        Text(
            text = "Buscar",
            style = TextStyle(fontFamily = Fraunces, fontWeight = FontWeight.Bold, fontSize = 24.sp),
            color = UmixTextDark
        )
        Spacer(Modifier.height(14.dp))
        SearchField(query = state.query, onQueryChange = { state.query = it })


        Spacer(Modifier.height(22.dp))
        SearchSectionTitle("Gêneros")
        Spacer(Modifier.height(10.dp))
        ChipGrid(
            tags = genres.map { it.label to it.accent },
            selected = listOfNotNull(state.selectedGenre),
            onToggle = { label -> state.selectedGenre = if (state.selectedGenre == label) null else label }
        )

        // Músicas do gênero escolhido
        AnimatedVisibility(
            visible = state.selectedGenre != null,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            val label = state.selectedGenre
            val songs = label?.let { state.genreSongs[it] }.orEmpty()
            Column {
                Spacer(Modifier.height(18.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    SearchSectionTitle("Músicas de ${label.orEmpty()}")
                    Spacer(Modifier.weight(1f))
                    if (songs.size > GenrePreviewCount) {
                        Text(
                            text = if (state.genreExpanded) "ver menos" else "ver mais",
                            style = UmixText.SeeMore,
                            modifier = Modifier
                                .clickable { state.genreExpanded = !state.genreExpanded }
                                .padding(vertical = 4.dp)
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                val shown = if (state.genreExpanded) songs else songs.take(GenrePreviewCount)
                shown.forEach { song ->
                    SongRow(song) { song.album()?.let(onAlbumClick) }
                }
                when {
                    state.genreLoading && songs.isEmpty() -> SearchStatusText("Carregando músicas…")
                    state.genreError && songs.isEmpty() -> SearchStatusText("Não foi possível carregar agora. Verifique sua conexão.")
                    !state.genreLoading && songs.isEmpty() -> SearchStatusText("Nenhuma música encontrada para este gênero.")
                }
            }
        }

        Spacer(Modifier.height(22.dp))
        SearchSectionTitle("Comunidades em alta")
        Spacer(Modifier.height(14.dp))
        if (communities.none { matches(it.name) }) {
            SearchStatusText(
                if (communities.isEmpty()) "Nenhuma comunidade criada ainda. Crie a primeira pelo seu Perfil!"
                else "Nenhuma comunidade para “$query”"
            )
        }
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            communities.forEach { c ->
                key(c.name) {
                    AnimatedVisibility(
                        visible = matches(c.name),
                        enter = fadeIn() + expandHorizontally(),
                        exit = fadeOut() + shrinkHorizontally()
                    ) {
                        CommunityItem(c, Modifier.padding(end = 24.dp), onClick = { onCommunityClick(c) })
                    }
                }
            }
        }

        Spacer(Modifier.height(22.dp))
        if (searching) {
            SearchSectionTitle("Álbuns")
            Spacer(Modifier.height(8.dp))
            state.albums.forEach { album -> AlbumResultRow(album) { onAlbumClick(album) } }
            when {
                state.loading -> SearchStatusText("Buscando…")
                state.error -> SearchStatusText("Não foi possível buscar agora. Verifique sua conexão.")
                state.albums.isEmpty() -> SearchStatusText("Nenhum álbum para “$query”")
            }
        } else {
            SearchSectionTitle("Top comentados")
            Spacer(Modifier.height(8.dp))
            top.forEachIndexed { index, item ->
                key(item.album.id) {
                    AnimatedVisibility(
                        visible = item in visibleTop,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        TopCommentRow(rank = index + 1, item = item, onClick = { onAlbumClick(item.album) })
                    }
                }
            }
            when {
                top.isEmpty() -> SearchStatusText("Nenhum álbum comentado ainda. Comente uma review no Feed!")
                visibleTop.isEmpty() -> SearchStatusText("Nenhum resultado para “${state.query.trim()}”")
            }
        }
    }
}

@Composable
private fun SearchSectionTitle(text: String) {
    Text(text = text, style = UmixText.SectionTitleSerif.copy(fontSize = 15.sp))
}

@Composable
private fun SearchField(query: String, onQueryChange: (String) -> Unit) {
    val focusManager: FocusManager = LocalFocusManager.current
    BasicTextField(
        value = query,
        onValueChange = onQueryChange,
        singleLine = true,
        textStyle = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.Medium, fontSize = 13.sp, color = UmixTextDark),
        cursorBrush = SolidColor(UmixNavy),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
        modifier = Modifier
            .fillMaxWidth()
            .height(45.dp),
        decorationBox = { inner ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(14.dp))
                    .background(UmixCardYellow.copy(alpha = 0.8f))
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = null,
                    tint = UmixTextSoft,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(8.dp))
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (query.isEmpty()) {
                        Text(
                            text = "artistas, álbuns, pessoas, comunidades",
                            style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.Normal, fontSize = 12.sp),
                            color = UmixTextSoft,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    inner()
                }
                AnimatedVisibility(
                    visible = query.isNotEmpty(),
                    enter = fadeIn() + scaleIn(initialScale = 0.6f),
                    exit = fadeOut() + scaleOut(targetScale = 0.6f)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Limpar busca",
                        tint = UmixTextSoft,
                        modifier = Modifier
                            .size(18.dp)
                            .clickable { onQueryChange("") }
                    )
                }
            }
        }
    )
}

/** Chips em linhas de 3, como no Figma. */
@Composable
private fun ChipGrid(
    tags: List<Pair<String, ChipAccent>>,
    selected: List<String>,
    onToggle: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
        tags.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                row.forEach { (label, accent) ->
                    UmixChip(
                        text = label,
                        accent = accent,
                        selected = label in selected,
                        onToggle = { onToggle(label) }
                    )
                }
            }
        }
    }
}

@Composable
private fun CommunityItem(community: ProfileCommunity, modifier: Modifier = Modifier, onClick: () -> Unit = {}) {
    Column(
        modifier = modifier
            .width(96.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CommunityAvatar(community, size = 72.dp, iconSize = 20.dp)
        Spacer(Modifier.height(6.dp))
        Text(
            text = community.name,
            style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.SemiBold, fontSize = 10.sp),
            color = UmixTextDark,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = "${formatCount(community.members)} ${if (community.members == 1) "membro" else "membros"}",
            style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.Normal, fontSize = 9.sp),
            color = UmixTextSoft
        )
    }
}

@Composable
private fun TopCommentRow(rank: Int, item: TopCommented, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = rank.toString(),
            style = TextStyle(fontFamily = Fraunces, fontWeight = FontWeight.Bold, fontSize = 15.sp),
            color = UmixAccentBlue,
            modifier = Modifier.width(24.dp)
        )
        AlbumArt(
            colors = listOf(UmixCardYellow, UmixYellowBright),
            modifier = Modifier.size(40.dp),
            shape = RoundedCornerShape(8.dp),
            iconSize = 18.dp,
            imageUrl = item.album.coverUrl
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = item.album.title,
                style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.Bold, fontSize = 13.sp),
                color = UmixTextDark,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = item.album.artist,
                style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.Normal, fontSize = 10.sp),
                color = UmixTextSoft,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        // Ícone + número: deixa claro que é a contagem de comentários
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Outlined.ChatBubbleOutline,
                contentDescription = null,
                tint = UmixAccentBlue,
                modifier = Modifier.size(12.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = item.comments.toString(),
                style = UmixText.Mono10,
                color = UmixAccentBlue,
                modifier = Modifier.semantics { contentDescription = "${item.comments} comentários" }
            )
        }
    }
}

@Composable
private fun SearchStatusText(text: String) {
    Text(
        text = text,
        style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.Normal, fontSize = 12.sp),
        color = UmixTextSoft,
        modifier = Modifier.padding(vertical = 8.dp)
    )
}

/** Música do gênero: capa, nome, artista · álbum e ano. Toque abre o álbum. */
@Composable
private fun SongRow(song: Song, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = song.albumId != null, onClick = onClick)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AlbumArt(
            colors = listOf(UmixCardYellow, UmixYellowBright),
            modifier = Modifier.size(40.dp),
            shape = RoundedCornerShape(8.dp),
            iconSize = 18.dp,
            imageUrl = song.coverUrl
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = song.name,
                style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.Bold, fontSize = 13.sp),
                color = UmixTextDark,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = listOfNotNull(song.artist, song.albumTitle).joinToString(" · "),
                style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.Normal, fontSize = 10.sp),
                color = UmixTextSoft,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        song.year?.let { Text(text = it, style = UmixText.Mono10, color = UmixAccentBlue) }
    }
}

/** Mesma linha do "Top comentados", mas com os dados do iTunes (capa real, título, artista e ano). */
@Composable
private fun AlbumResultRow(album: Album, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AlbumArt(
            colors = listOf(UmixCardYellow, UmixYellowBright),
            modifier = Modifier.size(40.dp),
            shape = RoundedCornerShape(8.dp),
            iconSize = 18.dp,
            imageUrl = album.coverUrl
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = album.title,
                style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.Bold, fontSize = 13.sp),
                color = UmixTextDark,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = album.artist,
                style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.Normal, fontSize = 10.sp),
                color = UmixTextSoft,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        album.year?.let { Text(text = it, style = UmixText.Mono10, color = UmixAccentBlue) }
    }
}