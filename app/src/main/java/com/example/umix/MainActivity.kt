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
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.umix.data.Accounts
import com.example.umix.data.Album
import com.example.umix.data.Communities
import com.example.umix.data.Playlist
import com.example.umix.data.PlaylistTrack
import com.example.umix.data.Posts
import com.example.umix.data.ProfileCommunity
import com.example.umix.data.ProfileReview
import com.example.umix.data.Track
import com.example.umix.data.UserProfile
import com.example.umix.ui.components.NavTab
import com.example.umix.ui.components.UmixBottomBar
import com.example.umix.ui.screens.AddToPlaylistDialog
import com.example.umix.ui.screens.AdminScreen
import com.example.umix.ui.screens.AlbumDetailScreen
import com.example.umix.ui.screens.CommunityDetailScreen
import com.example.umix.ui.screens.CreateCommunityScreen
import com.example.umix.ui.screens.CreatePlaylistScreen
import com.example.umix.ui.screens.EditProfileScreen
import com.example.umix.ui.screens.EvaluationScreen
import com.example.umix.ui.screens.EvaluationSearchPopup
import com.example.umix.ui.screens.FeedScreen
import com.example.umix.ui.screens.HomeScreen
import com.example.umix.ui.screens.HomeUiState
import com.example.umix.ui.screens.NotificationsDrawer
import com.example.umix.ui.screens.PaymentScreen
import com.example.umix.ui.screens.PlaylistDetailScreen
import com.example.umix.ui.screens.PremiumPlan
import com.example.umix.ui.screens.PremiumScreen
import com.example.umix.ui.screens.ProfileScreen
import com.example.umix.ui.screens.ProfileUiState
import com.example.umix.ui.screens.PublicProfileScreen
import com.example.umix.ui.screens.ReviewDetailScreen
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
    object Main : Screen()
    object Premium : Screen()
    object Payment : Screen()
    object AlbumDetail : Screen()
    object Evaluation : Screen()
    object CreateCommunity : Screen()
    object CommunityDetail : Screen()
    object CreatePlaylist : Screen()
    object PlaylistDetail : Screen()
    object Feed : Screen()
    object PublicProfile : Screen()
    object EditProfile : Screen()
    object ReviewDetail : Screen()
    object Admin : Screen()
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

    var user by remember { mutableStateOf<UserProfile?>(null) }
    var selectedAlbum by remember { mutableStateOf<Album?>(null) }
    var selectedReview by remember { mutableStateOf<ProfileReview?>(null) }
    var selectedReviewAuthor by remember { mutableStateOf<Triple<String, String, String>?>(null) } // name, username, uid
    var selectedCommunity by remember { mutableStateOf<ProfileCommunity?>(null) }
    var selectedPlaylist by remember { mutableStateOf<Playlist?>(null) }
    var selectedPlan by remember { mutableStateOf(PremiumPlan.Yearly) }
    var publicProfileTarget by remember { mutableStateOf<String?>(null) }

    var evalBack by remember { mutableStateOf<Screen>(Screen.Main) }
    var albumBack by remember { mutableStateOf<Screen>(Screen.Main) }
    var reviewBack by remember { mutableStateOf<Screen>(Screen.Main) }
    var communityBack by remember { mutableStateOf<Screen>(Screen.Main) }
    var publicProfileBack by remember { mutableStateOf<Screen>(Screen.Feed) }

    var showEvalSearch by remember { mutableStateOf(false) }
    var showNotifications by remember { mutableStateOf(false) }
    var addToPlaylistPayload by remember { mutableStateOf<Pair<Album, List<Track>>?>(null) }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    fun startSession(profile: UserProfile) {
        user = profile
        profileState = ProfileUiState()
        selectedAlbum = null
        tab = NavTab.Home
        currentScreen = Screen.Main
    }

    // Restaura sessão automaticamente se o usuário já estava autenticado no Firebase
    LaunchedEffect(Unit) {
        Accounts.repository.currentUser()?.let { restored ->
            startSession(restored)
        }
    }

    fun saveUser(updated: UserProfile) {
        user = updated
        scope.launch { Accounts.repository.update(updated) }
    }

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

    fun openAuthorProfile(uidOrUsername: String, from: Screen) {
        val u = user
        if (u != null && (uidOrUsername == u.uid || uidOrUsername.equals(u.username, ignoreCase = true))) {
            tab = NavTab.Profile
            currentScreen = Screen.Main
        } else {
            publicProfileTarget = uidOrUsername
            publicProfileBack = from
            currentScreen = Screen.PublicProfile
        }
    }

    val blurRadius by animateDpAsState(
        targetValue = if (showEvalSearch || showNotifications) 14.dp else 0.dp,
        animationSpec = tween(300),
        label = "popupBlur"
    )

    BackHandler(enabled = !showEvalSearch && !showNotifications && currentScreen !is Screen.Welcome && !(currentScreen is Screen.Main && tab == NavTab.Home)) {
        when (currentScreen) {
            is Screen.Main -> tab = NavTab.Home
            is Screen.Premium -> currentScreen = Screen.Main
            is Screen.Payment -> currentScreen = Screen.Premium
            is Screen.AlbumDetail -> currentScreen = albumBack
            is Screen.ReviewDetail -> currentScreen = reviewBack
            is Screen.CreateCommunity -> currentScreen = Screen.Main
            is Screen.CommunityDetail -> currentScreen = communityBack
            is Screen.CreatePlaylist -> currentScreen = Screen.Main
            is Screen.PlaylistDetail -> currentScreen = Screen.Main
            is Screen.Feed -> currentScreen = Screen.Main
            is Screen.PublicProfile -> currentScreen = publicProfileBack
            is Screen.EditProfile -> currentScreen = Screen.Main
            is Screen.Admin -> currentScreen = Screen.Main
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
                            Toast.makeText(context, "Use email ou cadastro para entrar no uMix", Toast.LENGTH_SHORT).show()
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
                                selectedReviewAuthor = Triple(u.name, u.username, u.uid)
                                reviewBack = Screen.Main
                                currentScreen = Screen.ReviewDetail
                            },
                            onFeedPostClick = { post ->
                                selectedReview = ProfileReview(
                                    query = "${post.album.artist} ${post.album.title}",
                                    title = post.album.title,
                                    artist = post.album.artist,
                                    stars = post.stars,
                                    text = post.text,
                                    album = post.album,
                                    postId = post.id
                                )
                                selectedAlbum = post.album
                                selectedReviewAuthor = Triple(post.authorName, post.authorUsername, post.authorUid)
                                reviewBack = Screen.Main
                                currentScreen = Screen.ReviewDetail
                            },
                            onFeedClick = { currentScreen = Screen.Feed },
                            onEvaluateClick = { showEvalSearch = true },
                            onNotificationsClick = { showNotifications = true },
                            onCreateCommunityClick = { currentScreen = Screen.CreateCommunity },
                            onCommunityClick = { c ->
                                selectedCommunity = c
                                communityBack = Screen.Main
                                currentScreen = Screen.CommunityDetail
                            },
                            onCreatePlaylistClick = { currentScreen = Screen.CreatePlaylist },
                            onPlaylistClick = { pl ->
                                selectedPlaylist = pl
                                currentScreen = Screen.PlaylistDetail
                            },
                            onAdminClick = { currentScreen = Screen.Admin },
                            onEditProfileClick = { currentScreen = Screen.EditProfile },
                            onLogout = {
                                scope.launch { Accounts.repository.signOut() }
                                currentScreen = Screen.Welcome
                            }
                        )
                    }
                    is Screen.Premium -> PremiumScreen(
                        onClose = { currentScreen = Screen.Main },
                        onSubscribe = { plan ->
                            selectedPlan = plan
                            currentScreen = Screen.Payment
                        }
                    )
                    is Screen.Payment -> user?.let { u ->
                        PaymentScreen(
                            plan = selectedPlan,
                            user = u,
                            onClose = { currentScreen = Screen.Premium },
                            onPaymentApproved = { updated ->
                                saveUser(updated)
                                tab = NavTab.Profile
                                currentScreen = Screen.Main
                            }
                        )
                    }
                    is Screen.AlbumDetail -> {
                        val album = selectedAlbum
                        if (album != null) {
                            AlbumDetailScreen(
                                album = album,
                                onClose = { currentScreen = albumBack },
                                onEvaluate = { openEvaluation(album, from = Screen.AlbumDetail) },
                                onAddToPlaylist = { tracks -> addToPlaylistPayload = album to tracks }
                            )
                        }
                    }
                    is Screen.CreateCommunity -> user?.let { u ->
                        CreateCommunityScreen(
                            user = u,
                            onClose = { currentScreen = Screen.Main },
                            onCreate = { community ->
                                scope.launch {
                                    Communities.repository.create(
                                        community.copy(
                                            createdByUid = u.uid,
                                            memberUids = listOf(u.uid),
                                            memberNames = listOf(u.name)
                                        )
                                    )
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
                    is Screen.CommunityDetail -> {
                        val comm = selectedCommunity
                        val u = user
                        if (comm != null && u != null) {
                            CommunityDetailScreen(
                                community = comm,
                                currentUser = u,
                                onClose = { currentScreen = communityBack },
                                onCommunityUpdated = { updated, isMember ->
                                    selectedCommunity = updated
                                    val updatedList = if (isMember) {
                                        listOf(updated) + u.communities.filterNot { it.name.equals(updated.name, ignoreCase = true) }
                                    } else {
                                        u.communities.filterNot { it.name.equals(updated.name, ignoreCase = true) }
                                    }
                                    saveUser(u.copy(communities = updatedList))
                                },
                                onAuthorClick = { target -> openAuthorProfile(target, Screen.CommunityDetail) }
                            )
                        }
                    }
                    is Screen.CreatePlaylist -> user?.let { u ->
                        CreatePlaylistScreen(
                            onClose = { currentScreen = Screen.Main },
                            onCreate = { playlist ->
                                saveUser(u.copy(playlists = listOf(playlist) + u.playlists))
                                Toast.makeText(context, "Playlist criada!", Toast.LENGTH_SHORT).show()
                                tab = NavTab.Profile
                                currentScreen = Screen.Main
                            }
                        )
                    }
                    is Screen.PlaylistDetail -> {
                        val pl = selectedPlaylist
                        val u = user
                        if (pl != null && u != null) {
                            val isOwner = u.playlists.any { it.id == pl.id || it.name == pl.name }
                            PlaylistDetailScreen(
                                playlist = pl,
                                isOwner = isOwner,
                                onClose = { currentScreen = Screen.Main },
                                onUpdate = { updated ->
                                    selectedPlaylist = updated
                                    saveUser(
                                        u.copy(
                                            playlists = u.playlists.map {
                                                if (it.id == updated.id || it.name == updated.name) updated else it
                                            }
                                        )
                                    )
                                },
                                onDelete = { toDelete ->
                                    saveUser(
                                        u.copy(
                                            playlists = u.playlists.filterNot { it.id == toDelete.id || it.name == toDelete.name }
                                        )
                                    )
                                    Toast.makeText(context, "Playlist removida", Toast.LENGTH_SHORT).show()
                                    currentScreen = Screen.Main
                                }
                            )
                        }
                    }
                    is Screen.Feed -> user?.let { u ->
                        FeedScreen(
                            currentUser = u,
                            onClose = { currentScreen = Screen.Main },
                            onPostClick = { post ->
                                selectedReview = ProfileReview(
                                    query = "${post.album.artist} ${post.album.title}",
                                    title = post.album.title,
                                    artist = post.album.artist,
                                    stars = post.stars,
                                    text = post.text,
                                    album = post.album,
                                    postId = post.id
                                )
                                selectedAlbum = post.album
                                selectedReviewAuthor = Triple(post.authorName, post.authorUsername, post.authorUid)
                                reviewBack = Screen.Feed
                                currentScreen = Screen.ReviewDetail
                            },
                            onAlbumClick = { album ->
                                selectedAlbum = album
                                albumBack = Screen.Feed
                                currentScreen = Screen.AlbumDetail
                            },
                            onAuthorClick = { target -> openAuthorProfile(target, Screen.Feed) }
                        )
                    }
                    is Screen.PublicProfile -> {
                        val target = publicProfileTarget
                        val u = user
                        if (target != null && u != null) {
                            PublicProfileScreen(
                                uidOrUsername = target,
                                currentUser = u,
                                onClose = { currentScreen = publicProfileBack },
                                onCurrentUserUpdated = { saveUser(it) },
                                onReviewClick = { review, album, authorProfile ->
                                    selectedReview = review
                                    selectedAlbum = album
                                    selectedReviewAuthor = Triple(authorProfile.name, authorProfile.username, authorProfile.uid)
                                    reviewBack = Screen.PublicProfile
                                    currentScreen = Screen.ReviewDetail
                                },
                                onCommunityClick = { comm ->
                                    selectedCommunity = comm
                                    communityBack = Screen.PublicProfile
                                    currentScreen = Screen.CommunityDetail
                                }
                            )
                        }
                    }
                    is Screen.ReviewDetail -> {
                        val review = selectedReview
                        val u = user
                        if (review != null && u != null) {
                            val author = selectedReviewAuthor ?: Triple(u.name, u.username, u.uid)
                            ReviewDetailScreen(
                                review = review,
                                album = selectedAlbum ?: albumOf(review),
                                authorName = author.first,
                                authorUsername = author.second,
                                authorUid = author.third,
                                currentUser = u,
                                onClose = { currentScreen = reviewBack },
                                onOpenAlbum = { album ->
                                    selectedAlbum = album
                                    albumBack = Screen.ReviewDetail
                                    currentScreen = Screen.AlbumDetail
                                },
                                onEdit = { album -> openEvaluation(album, from = Screen.ReviewDetail) },
                                onAuthorClick = { target -> openAuthorProfile(target, Screen.ReviewDetail) }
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
                            val existing = u.reviews.firstOrNull { albumOf(it)?.id == album.id }
                            EvaluationScreen(
                                album = album,
                                initialRating = existing?.stars ?: 0,
                                initialText = existing?.text.orEmpty(),
                                onClose = { closeEvaluation() },
                                onAddToPlaylist = { addToPlaylistPayload = album to emptyList() },
                                onSubmit = { rating, text ->
                                    scope.launch {
                                        val post = Posts.repository.publishReview(u, album, rating, text).getOrNull()
                                        val review = ProfileReview(
                                            query = "${album.artist} ${album.title}",
                                            title = album.title,
                                            artist = album.artist,
                                            stars = rating,
                                            text = text,
                                            album = album,
                                            postId = post?.id
                                        )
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
                                }
                            )
                        }
                    }
                    is Screen.Admin -> user?.let { u ->
                        AdminScreen(
                            currentUser = u,
                            onClose = { currentScreen = Screen.Main },
                            onCurrentUserUpdated = { saveUser(it) }
                        )
                    }
                }
            }
        }

        // Dialog para adicionar álbum/faixas a uma playlist existente
        val payload = addToPlaylistPayload
        val u = user
        if (payload != null && u != null) {
            AddToPlaylistDialog(
                album = payload.first,
                playlists = u.playlists,
                onDismiss = { addToPlaylistPayload = null },
                onSelectPlaylist = { pl ->
                    val (album, tracks) = payload
                    val toAdd = if (tracks.isNotEmpty()) {
                        tracks.map { t ->
                            PlaylistTrack(
                                id = t.id,
                                title = t.name,
                                artist = album.artist,
                                albumTitle = album.title,
                                coverUrl = album.coverUrl,
                                durationMillis = t.durationMillis,
                                previewUrl = t.previewUrl
                            )
                        }
                    } else {
                        listOf(
                            PlaylistTrack(
                                id = album.id,
                                title = album.title,
                                artist = album.artist,
                                albumTitle = album.title,
                                coverUrl = album.coverUrl
                            )
                        )
                    }
                    val merged = (pl.tracks + toAdd).distinctBy { it.id }
                    val updatedPl = pl.copy(
                        tracks = merged,
                        trackCount = merged.size,
                        coverUrl = pl.coverUrl ?: album.coverUrl
                    )
                    saveUser(
                        u.copy(
                            playlists = u.playlists.map {
                                if (it.id == pl.id || it.name == pl.name) updatedPl else it
                            }
                        )
                    )
                    addToPlaylistPayload = null
                    Toast.makeText(context, "Adicionado à “${pl.name}”!", Toast.LENGTH_SHORT).show()
                },
                onCreateNewPlaylist = {
                    addToPlaylistPayload = null
                    currentScreen = Screen.CreatePlaylist
                }
            )
        }

        NotificationsDrawer(
            visible = showNotifications && currentScreen is Screen.Main,
            userUid = user?.uid.orEmpty(),
            onDismiss = { showNotifications = false }
        )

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
    onFeedPostClick: (com.example.umix.data.FeedPost) -> Unit,
    onFeedClick: () -> Unit,
    onPremiumClick: () -> Unit,
    onEvaluateClick: () -> Unit,
    onNotificationsClick: () -> Unit,
    onCreateCommunityClick: () -> Unit,
    onCommunityClick: (ProfileCommunity) -> Unit,
    onCreatePlaylistClick: () -> Unit,
    onPlaylistClick: (Playlist) -> Unit,
    onAdminClick: () -> Unit,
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
                    onNotificationsClick = onNotificationsClick,
                    onFeedClick = onFeedClick,
                    onPostClick = onFeedPostClick,
                    onCommunityClick = onCommunityClick,
                    onSearchTabClick = { onTabChange(NavTab.Search) }
                )
                NavTab.Search -> SearchScreen(
                    state = searchState,
                    onAlbumClick = onAlbumClick,
                    onCommunityClick = onCommunityClick
                )
                NavTab.Profile -> ProfileScreen(
                    user = user,
                    state = profileState,
                    onAlbumClick = onAlbumClick,
                    onReviewClick = onReviewClick,
                    onEvaluateClick = onEvaluateClick,
                    onCreateCommunityClick = onCreateCommunityClick,
                    onCommunityClick = onCommunityClick,
                    onCreatePlaylistClick = onCreatePlaylistClick,
                    onPlaylistClick = onPlaylistClick,
                    onAdminClick = onAdminClick,
                    onFeedClick = onFeedClick,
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

private fun Screen.level(): Int = when (this) {
    is Screen.Welcome -> 0
    is Screen.SignIn -> 1
    is Screen.SignUp -> 2
    is Screen.Main -> 3
    is Screen.Feed -> 4
    is Screen.ReviewDetail -> 4
    is Screen.PublicProfile -> 4
    is Screen.Premium -> 5
    is Screen.Payment -> 6
    is Screen.AlbumDetail -> 5
    is Screen.CreateCommunity -> 5
    is Screen.CommunityDetail -> 5
    is Screen.CreatePlaylist -> 5
    is Screen.PlaylistDetail -> 5
    is Screen.EditProfile -> 5
    is Screen.Admin -> 5
    is Screen.Evaluation -> 6
}

private fun AnimatedContentTransitionScope<Screen>.screenTransition(): ContentTransform {
    val from = initialState
    val to = targetState
    val ease = FastOutSlowInEasing
    val isModalTo = to is Screen.Premium || to is Screen.CreateCommunity || to is Screen.CreatePlaylist ||
        to is Screen.EditProfile || to is Screen.Admin || to is Screen.Payment ||
        ((to is Screen.AlbumDetail || to is Screen.ReviewDetail || to is Screen.CommunityDetail || to is Screen.PlaylistDetail || to is Screen.Feed || to is Screen.PublicProfile) && from is Screen.Main)
    val isModalFrom = from is Screen.Premium || from is Screen.CreateCommunity || from is Screen.CreatePlaylist ||
        from is Screen.EditProfile || from is Screen.Admin || from is Screen.Payment ||
        ((from is Screen.AlbumDetail || from is Screen.ReviewDetail || from is Screen.CommunityDetail || from is Screen.PlaylistDetail || from is Screen.Feed || from is Screen.PublicProfile) && to is Screen.Main)

    return when {
        isModalTo ->
            (slideInVertically(tween(420, easing = ease)) { it / 4 } + fadeIn(tween(300))) togetherWith
                    (scaleOut(tween(420, easing = ease), targetScale = 0.94f) + fadeOut(tween(300)))

        isModalFrom ->
            ((scaleIn(tween(420, easing = ease), initialScale = 0.94f) + fadeIn(tween(300))) togetherWith
                    (slideOutVertically(tween(380, easing = ease)) { it / 4 } + fadeOut(tween(300))))
                .apply { targetContentZIndex = -1f }

        to is Screen.Main && (from is Screen.SignIn || from is Screen.SignUp) ->
            (fadeIn(tween(380, delayMillis = 60)) + scaleIn(tween(420, easing = ease), initialScale = 0.92f)) togetherWith
                    fadeOut(tween(220))

        to is Screen.Welcome && from is Screen.Main ->
            fadeIn(tween(350)) togetherWith (fadeOut(tween(250)) + scaleOut(tween(350), targetScale = 1.05f))

        else -> {
            val dir = if (to.level() > from.level()) 1 else -1
            (slideInHorizontally(tween(380, easing = ease)) { (it * 0.25f).toInt() * dir } +
                    fadeIn(tween(300, delayMillis = 60))) togetherWith
                    (slideOutHorizontally(tween(380, easing = ease)) { -(it * 0.25f).toInt() * dir } +
                            fadeOut(tween(200)))
        }
    }
}
