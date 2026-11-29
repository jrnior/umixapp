package com.example.umix

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.umix.data.Album
import com.example.umix.data.ProfileReview
import com.example.umix.data.UserProfile
import com.example.umix.data.Accounts
import com.example.umix.data.Communities
import com.example.umix.ui.components.NavTab
import com.example.umix.ui.components.UmixBottomBar
import com.example.umix.ui.screens.AlbumDetailScreen
import com.example.umix.ui.screens.CreateCommunityScreen
import com.example.umix.ui.screens.EditProfileScreen
import com.example.umix.ui.screens.EvaluationScreen
import com.example.umix.ui.screens.EvaluationSearchPopup
import com.example.umix.ui.screens.HomeScreen
import com.example.umix.ui.screens.HomeUiState
import com.example.umix.ui.screens.NotificationsDrawer
import com.example.umix.ui.screens.ProfileScreen
import com.example.umix.ui.screens.ReviewDetailScreen
import com.example.umix.ui.screens.ProfileUiState
import com.example.umix.ui.screens.PremiumScreen
import com.example.umix.ui.screens.SearchScreen
import com.example.umix.ui.screens.SearchUiState
import com.example.umix.ui.screens.SignInScreen
import com.example.umix.ui.screens.SignUpScreen
import com.example.umix.ui.screens.WelcomeScreen
import com.example.umix.ui.theme.UmixCream
import com.example.umix.ui.theme.UmixTheme
import kotlinx.coroutines.launch

sealed class Screen {
    object Welcome : Screen()
    object SignIn : Screen()
    object SignUp : Screen()
    object Main : Screen()        // Início / Buscar / Perfil (com a barra de navegação)
    object Premium : Screen()
    object AlbumDetail : Screen() // Produto do álbum (aberto ao tocar num álbum)
    object Evaluation : Screen()
    object CreateCommunity : Screen()
    object EditProfile : Screen()
    object ReviewDetail : Screen() // Avaliação publicada (leitura)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            UmixTheme {
                UMixApp()
            }
        }
    }
}

@Composable
fun UMixApp() {
    var currentScreen by remember { mutableStateOf<Screen>(Screen.Welcome) }
    var tab by remember { mutableStateOf(NavTab.Home) }
    val searchState = remember { SearchUiState() }
    val homeState = remember { HomeUiState() }
    var profileState by remember { mutableStateOf(ProfileUiState()) }
    // Usuário logado (vem do AccountRepository no login/cadastro)
    var user by remember { mutableStateOf<UserProfile?>(null) }
    var selectedAlbum by remember { mutableStateOf<Album?>(null) }
    var selectedReview by remember { mutableStateOf<ProfileReview?>(null) }
    // Para onde voltar ao fechar cada tela (Main = Perfil/aba atual)
    var evalBack by remember { mutableStateOf<Screen>(Screen.Main) }
    var albumBack by remember { mutableStateOf<Screen>(Screen.Main) }
    var showEvalSearch by remember { mutableStateOf(false) } // pop-up "sobre o que quer falar hoje?"
    var showNotifications by remember { mutableStateOf(false) } // menu lateral de notificações
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // Entra no app com a conta recebida, zerando o que era do usuário anterior
    fun startSession(profile: UserProfile) {
        user = profile
        profileState = ProfileUiState()
        selectedAlbum = null
        tab = NavTab.Home
        currentScreen = Screen.Main
    }

    // Atualiza a tela e salva na conta (hoje em sessão; no futuro, na nuvem)
    fun saveUser(updated: UserProfile) {
        user = updated
        scope.launch { Accounts.repository.update(updated) }
    }

    // Álbum de uma review: o guardado nela ou o achado no iTunes pelo Perfil
    fun albumOf(review: ProfileReview): Album? = review.album ?: profileState.reviewAlbums[review.query]

    fun closeEvaluation() {
        if (evalBack is Screen.Main) tab = NavTab.Profile
        currentScreen = evalBack
    }

    fun openEvaluation(album: Album, from: Screen) {
        selectedAlbum = album
        evalBack = from
        currentScreen = Screen.Evaluation
    }

    // Desfoque do app quando o pop-up está aberto (Modifier.blur funciona no Android 12+;
    // nas versões anteriores fica só o véu escuro do pop-up)
    val blurRadius by animateDpAsState(
        targetValue = if (showEvalSearch || showNotifications) 14.dp else 0.dp,
        animationSpec = tween(300),
        label = "popupBlur"
    )

    // Botão voltar do sistema (o pop-up tem o próprio BackHandler)
    BackHandler(enabled = !showEvalSearch && !showNotifications && currentScreen !is Screen.Welcome && !(currentScreen is Screen.Main && tab == NavTab.Home)) {
        when (currentScreen) {
            is Screen.Main -> tab = NavTab.Home
            is Screen.Premium -> currentScreen = Screen.Main
            is Screen.AlbumDetail -> currentScreen = albumBack
            is Screen.ReviewDetail -> currentScreen = Screen.Main
            is Screen.CreateCommunity -> currentScreen = Screen.Main
            is Screen.EditProfile -> currentScreen = Screen.Main
            is Screen.Evaluation -> closeEvaluation()
            else -> currentScreen = Screen.Welcome
        }
    }

    Box(Modifier.fillMaxSize()) {
    Surface(
        modifier = Modifier
            .fillMaxSize()
            .then(if (blurRadius > 0.dp) Modifier.blur(blurRadius) else Modifier),
        color = UmixCream
    ) {
        AnimatedContent(
            targetState = currentScreen,
            transitionSpec = { screenTransition() },
            label = "screens"
        ) { screen ->
            when (screen) {
                is Screen.Welcome -> WelcomeScreen(
                    onSignUpClick = { currentScreen = Screen.SignUp },
                    onSignInClick = { currentScreen = Screen.SignIn },
                    onGoogleClick = {
                        Toast.makeText(context, "Login com Google em breve", Toast.LENGTH_SHORT).show()
                    }
                )
                is Screen.SignIn -> SignInScreen(
                    onLoginSuccess = ::startSession,
                    onGoToSignUp = { currentScreen = Screen.SignUp }
                )
                is Screen.SignUp -> SignUpScreen(
                    onSignUpSuccess = ::startSession,
                    onGoToSignIn = { currentScreen = Screen.SignIn }
                )
                is Screen.Main -> user?.let { u ->
                    MainShell(
                        tab = tab,
                        onTabChange = { tab = it },
                        searchState = searchState,
                        homeState = homeState,
                        profileState = profileState,
                        user = u,
                        onPremiumClick = { currentScreen = Screen.Premium },
                        onAlbumClick = {
                            selectedAlbum = it
                            albumBack = Screen.Main
                            currentScreen = Screen.AlbumDetail
                        },
                        onReviewClick = { review, album ->
                            selectedReview = review
                            selectedAlbum = album
                            currentScreen = Screen.ReviewDetail
                        },
                        onEvaluateClick = { showEvalSearch = true },
                        onNotificationsClick = { showNotifications = true },
                        onCreateCommunityClick = { currentScreen = Screen.CreateCommunity },
                        onEditProfileClick = { currentScreen = Screen.EditProfile },
                        // O perfil continua em memória até o próximo login (evita "piscar" na animação)
                        onLogout = { currentScreen = Screen.Welcome }
                    )
                }
                is Screen.Premium -> PremiumScreen(
                    onClose = { currentScreen = Screen.Main },
                    onSubscribe = { plan ->
                        Toast.makeText(
                            context,
                            "Plano ${plan.label} selecionado. Pagamento em breve!",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                )
                is Screen.AlbumDetail -> {
                    val album = selectedAlbum
                    if (album != null) {
                        AlbumDetailScreen(
                            album = album,
                            onClose = { currentScreen = albumBack },
                            onEvaluate = { openEvaluation(album, from = Screen.AlbumDetail) }
                        )
                    }
                }
                is Screen.CreateCommunity -> user?.let { u ->
                    CreateCommunityScreen(
                        user = u,
                        onClose = { currentScreen = Screen.Main },
                        onCreate = { community ->
                            scope.launch {
                                // Registra para todos (Home/Busca) e adiciona ao perfil de quem criou
                                Communities.repository.create(community)
                                    .onSuccess {
                                        saveUser(u.copy(communities = listOf(it) + u.communities))
                                        Toast.makeText(context, "Comunidade criada!", Toast.LENGTH_SHORT).show()
                                        tab = NavTab.Profile
                                        currentScreen = Screen.Main
                                    }
                                    .onFailure {
                                        Toast.makeText(context, it.message ?: "Erro ao criar comunidade", Toast.LENGTH_SHORT).show()
                                    }
                            }
                        }
                    )
                }
                is Screen.ReviewDetail -> {
                    val review = selectedReview
                    val u = user
                    if (review != null && u != null) {
                        ReviewDetailScreen(
                            review = review,
                            // Pode ter carregado depois de abrir: tenta de novo a cada recomposição
                            album = selectedAlbum ?: albumOf(review),
                            author = u,
                            onClose = { currentScreen = Screen.Main },
                            onOpenAlbum = { album ->
                                selectedAlbum = album
                                albumBack = Screen.ReviewDetail
                                currentScreen = Screen.AlbumDetail
                            },
                            onEdit = { album -> openEvaluation(album, from = Screen.ReviewDetail) }
                        )
                    }
                }
                is Screen.EditProfile -> user?.let { u ->
                    EditProfileScreen(
                        user = u,
                        onClose = { currentScreen = Screen.Main },
                        onSave = { updated ->
                            saveUser(updated)
                            Toast.makeText(context, "Perfil atualizado!", Toast.LENGTH_SHORT).show()
                            tab = NavTab.Profile
                            currentScreen = Screen.Main
                        }
                    )
                }
                is Screen.Evaluation -> {
                    val album = selectedAlbum
                    val u = user
                    if (album != null && u != null) {
                        // Se já avaliou este álbum, abre preenchido (editar)
                        val existing = u.reviews.firstOrNull { albumOf(it)?.id == album.id }
                        EvaluationScreen(
                            album = album,
                            initialRating = existing?.stars ?: 0,
                            initialText = existing?.text.orEmpty(),
                            onClose = { closeEvaluation() },
                            onSubmit = { rating, text ->
                                // Publica no perfil (no topo dos Posts) e leva o usuário até lá
                                val review = ProfileReview(
                                    query = "${album.artist} ${album.title}",
                                    title = album.title,
                                    artist = album.artist,
                                    stars = rating,
                                    text = text,
                                    album = album
                                )
                                // Avaliar de novo o mesmo álbum substitui a review anterior
                                val isNew = existing == null
                                saveUser(
                                    u.copy(
                                        reviews = listOf(review) + u.reviews.filter { albumOf(it)?.id != album.id },
                                        postCount = u.postCount + if (isNew) 1 else 0
                                    )
                                )
                                Toast.makeText(context, "Avaliação publicada!", Toast.LENGTH_SHORT).show()
                                tab = NavTab.Profile
                                currentScreen = Screen.Main
                            }
                        )
                    }
                }
            }
        }
    }

    // Menu lateral de notificações (aberto pelo sino da Home)
    NotificationsDrawer(
        visible = showNotifications && currentScreen is Screen.Main,
        onDismiss = { showNotifications = false }
    )

    // Pop-up de busca para avaliar (fica por cima de tudo, com o app desfocado atrás)
    EvaluationSearchPopup(
        visible = showEvalSearch && currentScreen is Screen.Main,
        recent = user?.reviews.orEmpty().mapNotNull { albumOf(it) },
        onDismiss = { showEvalSearch = false },
        onAlbumSelected = { album ->
            showEvalSearch = false
            openEvaluation(album, from = Screen.Main)
        }
    )
    }
}

/**
 * Casca do app logado: o conteúdo troca de aba com animação e a barra de navegação
 * fica fixa por cima, animando só a pílula selecionada.
 */
@Composable
fun MainShell(
    tab: NavTab,
    onTabChange: (NavTab) -> Unit,
    searchState: SearchUiState,
    homeState: HomeUiState,
    profileState: ProfileUiState,
    user: UserProfile,
    onAlbumClick: (Album) -> Unit,
    onReviewClick: (ProfileReview, Album?) -> Unit,
    onPremiumClick: () -> Unit,
    onEvaluateClick: () -> Unit,
    onNotificationsClick: () -> Unit,
    onCreateCommunityClick: () -> Unit,
    onEditProfileClick: () -> Unit,
    onLogout: () -> Unit,
) {
    Box(Modifier.fillMaxSize().background(UmixCream)) {
        AnimatedContent(
            targetState = tab,
            modifier = Modifier.fillMaxSize(),
            transitionSpec = {
                val dir = if (targetState.ordinal > initialState.ordinal) 1 else -1
                (slideInHorizontally(tween(340, easing = FastOutSlowInEasing)) { (it * 0.18f).toInt() * dir } +
                        fadeIn(tween(300, delayMillis = 50))) togetherWith
                        (slideOutHorizontally(tween(340, easing = FastOutSlowInEasing)) { -(it * 0.18f).toInt() * dir } +
                                fadeOut(tween(160)))
            },
            label = "tabs"
        ) { current ->
            when (current) {
                NavTab.Home -> HomeScreen(
                    state = homeState,
                    onPremiumClick = onPremiumClick,
                    onAlbumClick = onAlbumClick,
                    onNotificationsClick = onNotificationsClick
                )
                NavTab.Search -> SearchScreen(state = searchState, onAlbumClick = onAlbumClick)
                NavTab.Profile -> ProfileScreen(
                    user = user,
                    state = profileState,
                    onAlbumClick = onAlbumClick,
                    onReviewClick = onReviewClick,
                    onEvaluateClick = onEvaluateClick,
                    onCreateCommunityClick = onCreateCommunityClick,
                    onEditProfileClick = onEditProfileClick,
                    onLogout = onLogout
                )
            }
        }
        UmixBottomBar(
            selected = tab,
            onSelect = onTabChange,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 12.dp)
        )
    }
}

// ----------------------------- Transições entre telas -----------------------------
private fun Screen.level(): Int = when (this) {
    is Screen.Welcome -> 0
    is Screen.SignIn -> 1
    is Screen.SignUp -> 2
    is Screen.Main -> 3
    is Screen.ReviewDetail -> 4
    is Screen.Premium -> 5
    is Screen.AlbumDetail -> 5
    is Screen.CreateCommunity -> 5
    is Screen.EditProfile -> 5
    is Screen.Evaluation -> 6
}

private fun AnimatedContentTransitionScope<Screen>.screenTransition(): ContentTransform {
    val from = initialState
    val to = targetState
    val ease = FastOutSlowInEasing
    return when {
        // Premium e o produto do álbum sobem de baixo como um "modal"; a tela de trás recua levemente
        to is Screen.Premium || to is Screen.CreateCommunity || to is Screen.EditProfile || ((to is Screen.AlbumDetail || to is Screen.ReviewDetail) && from is Screen.Main) ->
            (slideInVertically(tween(420, easing = ease)) { it / 4 } + fadeIn(tween(300))) togetherWith
                    (scaleOut(tween(420, easing = ease), targetScale = 0.94f) + fadeOut(tween(300)))

        // Fechar Premium/produto: ele desce por cima enquanto a tela de trás volta ao tamanho normal
        from is Screen.Premium || from is Screen.CreateCommunity || from is Screen.EditProfile || ((from is Screen.AlbumDetail || from is Screen.ReviewDetail) && to is Screen.Main) ->
            ((scaleIn(tween(420, easing = ease), initialScale = 0.94f) + fadeIn(tween(300))) togetherWith
                    (slideOutVertically(tween(380, easing = ease)) { it / 4 } + fadeOut(tween(300))))
                .apply { targetContentZIndex = -1f }

        // Entrar no app depois do login/cadastro: zoom suave
        to is Screen.Main && (from is Screen.SignIn || from is Screen.SignUp) ->
            (fadeIn(tween(380, delayMillis = 60)) + scaleIn(tween(420, easing = ease), initialScale = 0.92f)) togetherWith
                    fadeOut(tween(220))

        // Sair (logout): esmaece de volta para a tela inicial
        to is Screen.Welcome && from is Screen.Main ->
            fadeIn(tween(350)) togetherWith (fadeOut(tween(250)) + scaleOut(tween(350), targetScale = 1.05f))

        // Demais: deslize horizontal na direção da navegação
        else -> {
            val dir = if (to.level() > from.level()) 1 else -1
            (slideInHorizontally(tween(380, easing = ease)) { (it * 0.25f).toInt() * dir } +
                    fadeIn(tween(300, delayMillis = 60))) togetherWith
                    (slideOutHorizontally(tween(380, easing = ease)) { -(it * 0.25f).toInt() * dir } +
                            fadeOut(tween(200)))
        }
    }
}
