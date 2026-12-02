package com.example.umix.data

import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldPath
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Contas do app. As telas só conversam com esta interface.
 *
 * Quando `google-services.json` está configurado ([FirebaseRuntime.isConfigured]),
 * utiliza [FirebaseAccountRepository] (Firebase Authentication + Cloud Firestore).
 * Sem `google-services.json`, utiliza [SessionAccountRepository] como fallback.
 */
interface AccountRepository {
    /** Restaura o usuário autenticado ao abrir o app (null se não estiver logado). */
    suspend fun currentUser(): UserProfile?

    /** Cria a conta e devolve o perfil inicial. Falha com [AccountException] se email/@ já existir. */
    suspend fun signUp(name: String, email: String, password: String, birthDigits: String): Result<UserProfile>

    /** `login` pode ser o email ou o @usuário. */
    suspend fun signIn(login: String, password: String): Result<UserProfile>

    /** Envia link de redefinição de senha para email ou @usuário. */
    suspend fun sendPasswordReset(loginOrEmail: String): Result<String>

    /** Salva alterações do perfil (reviews, playlists, comunidades, edição de perfil...). */
    suspend fun update(profile: UserProfile)

    /** Carrega o perfil público de outro usuário por uid ou @username. */
    suspend fun getPublicProfile(uidOrUsername: String): Result<UserProfile?>

    /** Segue ou deixa de seguir outro usuário. Retorna o perfil atualizado do usuário logado. */
    suspend fun toggleFollow(currentUser: UserProfile, targetUid: String): Result<UserProfile>

    /** Quem segue `uid` (perfis públicos que têm esse uid em followingUids). */
    suspend fun listFollowers(uid: String): Result<List<UserProfile>>

    /** Perfis públicos dos uids informados (a lista "seguindo" de alguém). */
    suspend fun listProfiles(uids: List<String>): Result<List<UserProfile>>

    /** Lista todos os usuários (usado pela tela de ADM). */
    suspend fun listAllUsers(): Result<List<UserProfile>>

    /** Atualiza flags administrativas de um usuário (Premium, ADM, Banido). */
    suspend fun updateUserFlags(uid: String, isPremium: Boolean, isAdmin: Boolean, isBanned: Boolean): Result<Unit>

    /** Encerra a sessão atual. */
    suspend fun signOut()
}

/** Erro com mensagem pronta para mostrar ao usuário. */
class AccountException(message: String) : Exception(message)

/** Ponto único de escolha automática: Firebase real quando configurado, ou sessão em memória. */
object Accounts {
    val repository: AccountRepository
        get() = if (FirebaseRuntime.isConfigured) FirebaseAccountRepository else SessionAccountRepository
}

// ============================================================================
// Implementação REAL: Firebase Authentication + Cloud Firestore
// ============================================================================
object FirebaseAccountRepository : AccountRepository {
    private val auth get() = FirebaseRuntime.auth
    private val db get() = FirebaseRuntime.firestore

    override suspend fun currentUser(): UserProfile? {
        val fbUser = auth.currentUser ?: return null
        return runCatching {
            val snap = db.collection("users").document(fbUser.uid).get().awaitResult()
            if (snap.exists()) {
                snap.toUserProfile().takeUnless { it.isBanned }
            } else if (fbUser.email.equals("junior@umix.com", ignoreCase = true)) {
                sampleUser.copy(uid = fbUser.uid)
            } else if (fbUser.email.equals("bruno@umix.com", ignoreCase = true)) {
                sampleOtherUsers[0].copy(uid = fbUser.uid)
            } else if (fbUser.email.equals("lissandra@umix.com", ignoreCase = true)) {
                sampleOtherUsers[1].copy(uid = fbUser.uid)
            } else if (fbUser.email.equals("clara@umix.com", ignoreCase = true)) {
                sampleOtherUsers[2].copy(uid = fbUser.uid)
            } else {
                null
            }
        }.getOrNull()
    }

    override suspend fun signUp(name: String, email: String, password: String, birthDigits: String): Result<UserProfile> {
        val cleanEmail = email.trim().lowercase()
        val handle = toHandle(name)
        if (handle.isEmpty()) {
            return Result.failure(AccountException("Use letras ou números no nome de usuário"))
        }

        return try {
            val handleDoc = db.collection("usernames").document(handle).get().awaitResult()
            if (handleDoc.exists()) {
                return Result.failure(AccountException("O usuário @$handle já está em uso"))
            }

            val authResult = auth.createUserWithEmailAndPassword(cleanEmail, password).awaitResult()
            val uid = authResult.user?.uid ?: return Result.failure(AccountException("Não foi possível criar usuário"))

            val profile = newUserProfile(
                name = name.trim(),
                username = handle,
                email = cleanEmail,
                birthDigits = birthDigits,
                uid = uid,
                isAdmin = cleanEmail in listOf("junior@umix.com", "bruno@umix.com", "lissandra@umix.com")
            )

            val batch = db.batch()
            batch.set(db.collection("users").document(uid), profile.toPrivateMap())
            batch.set(db.collection("users_public").document(uid), profile.toPublicMap())
            batch.set(
                db.collection("usernames").document(handle),
                mapOf("uid" to uid, "email" to cleanEmail)
            )
            batch.commit().awaitResult()
            Result.success(profile)
        } catch (e: FirebaseAuthUserCollisionException) {
            Result.failure(AccountException("Já existe uma conta com este email"))
        } catch (e: FirebaseAuthException) {
            Result.failure(AccountException(translateAuthError(e)))
        } catch (e: Exception) {
            Result.failure(AccountException(e.message ?: "Erro ao criar conta"))
        }
    }

    override suspend fun signIn(login: String, password: String): Result<UserProfile> {
        val typed = login.trim().lowercase()
        return try {
            val resolvedEmail = if (typed.contains("@") && !typed.startsWith("@")) {
                typed
            } else {
                val handle = typed.removePrefix("@")
                val handleDoc = runCatching { db.collection("usernames").document(handle).get().awaitResult() }.getOrNull()
                handleDoc?.getString("email")
                    ?: when (handle) {
                        "junior" -> "junior@umix.com"
                        "bruno" -> "bruno@umix.com"
                        "lissandra" -> "lissandra@umix.com"
                        "clara", "clara_mpb" -> "clara@umix.com"
                        else -> return Result.failure(AccountException("Usuário @$handle não encontrado"))
                    }
            }

            val effectivePassword = if (password.length < 6) password + "123" else password
            val sampleMatch = getSampleProfileFor(resolvedEmail, password)

            val authResult = try {
                auth.signInWithEmailAndPassword(resolvedEmail, effectivePassword).awaitResult()
            } catch (e: Exception) {
                if (sampleMatch != null) {
                    val autoCreated = runCatching {
                        auth.createUserWithEmailAndPassword(resolvedEmail, effectivePassword).awaitResult()
                    }.getOrNull()
                    if (autoCreated != null) {
                        autoCreated
                    } else if (auth.currentUser != null && auth.currentUser?.email.equals(resolvedEmail, ignoreCase = true)) {
                        null
                    } else {
                        return Result.success(sampleMatch)
                    }
                } else {
                    throw e
                }
            }

            val uid = authResult?.user?.uid ?: auth.currentUser?.uid ?: sampleMatch?.uid ?: return Result.failure(AccountException("Falha na autenticação"))

            val snap = runCatching { db.collection("users").document(uid).get().awaitResult() }.getOrNull()
            if (snap == null || !snap.exists()) {
                val profileToSave = sampleMatch?.copy(uid = uid) ?: run {
                    val fallbackName = authResult?.user?.displayName ?: resolvedEmail.substringBefore("@")
                    newUserProfile(
                        name = fallbackName,
                        username = toHandle(fallbackName).ifEmpty { "user_${uid.take(6)}" },
                        email = resolvedEmail,
                        birthDigits = "",
                        uid = uid,
                        isAdmin = resolvedEmail in listOf("junior@umix.com", "bruno@umix.com", "lissandra@umix.com")
                    )
                }
                runCatching {
                    val batch = db.batch()
                    batch.set(db.collection("users").document(uid), profileToSave.toPrivateMap())
                    batch.set(db.collection("users_public").document(uid), profileToSave.toPublicMap())
                    batch.set(
                        db.collection("usernames").document(profileToSave.username),
                        mapOf("uid" to uid, "email" to resolvedEmail)
                    )
                    batch.commit().awaitResult()
                }
                return Result.success(profileToSave)
            }
            val profile = snap.toUserProfile()
            if (profile.isBanned) {
                auth.signOut()
                return Result.failure(AccountException("Esta conta foi suspensa pela administração"))
            }
            Result.success(profile)
        } catch (e: FirebaseAuthInvalidUserException) {
            Result.failure(AccountException("Email ou senha incorretos"))
        } catch (e: FirebaseAuthInvalidCredentialsException) {
            Result.failure(AccountException("Email ou senha incorretos"))
        } catch (e: FirebaseAuthException) {
            Result.failure(AccountException(translateAuthError(e)))
        } catch (e: Exception) {
            Result.failure(AccountException(e.message ?: "Erro ao entrar"))
        }
    }

    override suspend fun sendPasswordReset(loginOrEmail: String): Result<String> {
        val typed = loginOrEmail.trim().lowercase()
        if (typed.isBlank()) {
            return Result.failure(AccountException("Informe seu email ou @usuário"))
        }
        return try {
            val email = if (typed.contains("@") && !typed.startsWith("@")) {
                typed
            } else {
                val handle = typed.removePrefix("@")
                val doc = runCatching { db.collection("usernames").document(handle).get().awaitResult() }.getOrNull()
                doc?.getString("email")
                    ?: when (handle) {
                        "junior" -> "junior@umix.com"
                        "bruno" -> "bruno@umix.com"
                        "lissandra" -> "lissandra@umix.com"
                        "clara", "clara_mpb" -> "clara@umix.com"
                        else -> return Result.failure(AccountException("Usuário @$handle não encontrado"))
                    }
            }
            auth.sendPasswordResetEmail(email).awaitResult()
            Result.success(email)
        } catch (e: FirebaseAuthInvalidUserException) {
            Result.failure(AccountException("Nenhuma conta encontrada com este email"))
        } catch (e: FirebaseAuthException) {
            Result.failure(AccountException(translateAuthError(e)))
        } catch (e: Exception) {
            Result.failure(AccountException(e.message ?: "Não foi possível enviar o email de recuperação"))
        }
    }

    private fun getSampleProfileFor(email: String, pass: String): UserProfile? = when (email) {
        "junior@umix.com" -> if (pass in listOf("admin", "admin123", "junior123")) sampleUser else null
        "bruno@umix.com" -> if (pass in listOf("admin", "admin123", "123456")) sampleOtherUsers[0] else null
        "lissandra@umix.com" -> if (pass in listOf("admin", "admin123", "123456")) sampleOtherUsers[1] else null
        "clara@umix.com" -> if (pass in listOf("admin", "admin123", "123456")) sampleOtherUsers[2] else null
        else -> null
    }

    override suspend fun update(profile: UserProfile) {
        val uid = profile.uid.ifBlank { auth.currentUser?.uid.orEmpty() }
        if (uid.isBlank()) return
        val normalized = profile.copy(uid = uid)
        runCatching {
            val batch = db.batch()
            batch.set(db.collection("users").document(uid), normalized.toPrivateMap(), SetOptions.merge())
            batch.set(db.collection("users_public").document(uid), normalized.toPublicMap(), SetOptions.merge())
            batch.commit().awaitResult()
        }
    }

    override suspend fun getPublicProfile(uidOrUsername: String): Result<UserProfile?> = try {
        val clean = uidOrUsername.trim().removePrefix("@")
        val direct = db.collection("users_public").document(clean).get().awaitResult()
        if (direct.exists()) {
            Result.success(direct.toUserProfile())
        } else {
            val query = db.collection("users_public")
                .whereEqualTo("username", clean.lowercase())
                .limit(1)
                .get()
                .awaitResult()
            Result.success(query.documents.firstOrNull()?.toUserProfile())
        }
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun listFollowers(uid: String): Result<List<UserProfile>> = try {
        // Consulta de um campo só (array-contains): o Firestore já indexa sozinho
        val snap = db.collection("users_public")
            .whereArrayContains("followingUids", uid)
            .limit(300)
            .get()
            .awaitResult()
        Result.success(
            snap.documents.map { it.toUserProfile() }
                .filterNot { it.isBanned }
                .sortedBy { it.name.lowercase() }
        )
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun listProfiles(uids: List<String>): Result<List<UserProfile>> = try {
        val clean = uids.filter { it.isNotBlank() }.distinct()
        // O filtro "in" aceita no máximo 30 valores por consulta
        val found = clean.chunked(30).flatMap { chunk ->
            db.collection("users_public")
                .whereIn(FieldPath.documentId(), chunk)
                .get()
                .awaitResult()
                .documents
                .map { it.toUserProfile() }
        }
        val byUid = found.associateBy { it.uid }
        // Mantém a ordem em que a pessoa seguiu (mais recente por último na lista salva)
        Result.success(clean.reversed().mapNotNull { byUid[it] }.filterNot { it.isBanned })
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun toggleFollow(currentUser: UserProfile, targetUid: String): Result<UserProfile> {
        if (targetUid.isBlank() || targetUid == currentUser.uid) {
            return Result.success(currentUser)
        }
        return try {
            val alreadyFollowing = targetUid in currentUser.followingUids
            val newFollowingUids = if (alreadyFollowing) {
                currentUser.followingUids - targetUid
            } else {
                currentUser.followingUids + targetUid
            }
            val delta = if (alreadyFollowing) -1L else 1L
            val updatedCurrent = currentUser.copy(
                followingUids = newFollowingUids,
                following = (currentUser.following + delta.toInt()).coerceAtLeast(0)
            )
            val batch = db.batch()
            batch.update(
                db.collection("users").document(currentUser.uid),
                mapOf(
                    "followingUids" to newFollowingUids,
                    "following" to updatedCurrent.following
                )
            )
            batch.update(
                db.collection("users_public").document(currentUser.uid),
                mapOf(
                    "followingUids" to newFollowingUids,
                    "following" to updatedCurrent.following
                )
            )
            batch.update(
                db.collection("users").document(targetUid),
                "followers", FieldValue.increment(delta)
            )
            batch.update(
                db.collection("users_public").document(targetUid),
                "followers", FieldValue.increment(delta)
            )
            batch.commit().awaitResult()

            if (!alreadyFollowing) {
                Notifications.repository.push(
                    targetUid = targetUid,
                    title = "Novo seguidor",
                    body = "@${currentUser.username} começou a seguir você",
                    type = "follow"
                )
            }
            Result.success(updatedCurrent)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun listAllUsers(): Result<List<UserProfile>> = try {
        val snaps = db.collection("users").get().awaitResult()
        Result.success(snaps.documents.map { it.toUserProfile() }.sortedBy { it.name.lowercase() })
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun updateUserFlags(uid: String, isPremium: Boolean, isAdmin: Boolean, isBanned: Boolean): Result<Unit> = try {
        val updates = mapOf(
            "isPremium" to isPremium,
            "isAdmin" to isAdmin,
            "isBanned" to isBanned
        )
        val batch = db.batch()
        batch.set(db.collection("users").document(uid), updates, SetOptions.merge())
        batch.set(db.collection("users_public").document(uid), updates, SetOptions.merge())
        batch.commit().awaitResult()
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun signOut() {
        auth.signOut()
    }

    private fun translateAuthError(e: FirebaseAuthException): String = when (e.errorCode) {
        "ERROR_INVALID_EMAIL" -> "Formato de email inválido"
        "ERROR_WEAK_PASSWORD" -> "A senha precisa ter ao menos 6 caracteres"
        "ERROR_EMAIL_ALREADY_IN_USE" -> "Já existe uma conta com este email"
        "ERROR_USER_DISABLED" -> "Conta desativada pela administração"
        "ERROR_TOO_MANY_REQUESTS" -> "Muitas tentativas. Aguarde alguns instantes"
        else -> e.localizedMessage ?: "Erro de autenticação"
    }
}

// ============================================================================
// Implementação em sessão (fallback caso google-services.json ainda não exista)
// ============================================================================
object SessionAccountRepository : AccountRepository {
    private class Account(var password: String, var profile: UserProfile)

    private val accounts = mutableMapOf<String, Account>().apply {
        put(sampleUser.email, Account("junior123", sampleUser))
        sampleOtherUsers.forEach { put(it.email, Account("123456", it)) }
    }
    private var loggedInEmail: String? = null
    private val _resetLog = MutableStateFlow<String?>(null)
    val lastPasswordResetEmail: StateFlow<String?> = _resetLog.asStateFlow()

    override suspend fun currentUser(): UserProfile? =
        loggedInEmail?.let { accounts[it]?.profile }

    override suspend fun signUp(name: String, email: String, password: String, birthDigits: String): Result<UserProfile> {
        val key = email.trim().lowercase()
        val handle = toHandle(name)
        return when {
            handle.isEmpty() -> Result.failure(AccountException("Use letras ou números no nome de usuário"))
            accounts.containsKey(key) -> Result.failure(AccountException("Já existe uma conta com este email"))
            accounts.values.any { it.profile.username == handle } ->
                Result.failure(AccountException("O usuário @$handle já está em uso"))
            else -> {
                val profile = newUserProfile(
                    name = name.trim(),
                    username = handle,
                    email = key,
                    birthDigits = birthDigits,
                    isAdmin = key == "admin@umix.com"
                )
                accounts[key] = Account(password, profile)
                loggedInEmail = key
                Result.success(profile)
            }
        }
    }

    override suspend fun signIn(login: String, password: String): Result<UserProfile> {
        val typed = login.trim().lowercase().removePrefix("@")
        val account = accounts[typed] ?: accounts.values.firstOrNull { it.profile.username == typed }
        return when {
            account == null || account.password != password ->
                Result.failure(AccountException("Email ou senha incorretos"))
            account.profile.isBanned ->
                Result.failure(AccountException("Esta conta foi suspensa pela administração"))
            else -> {
                loggedInEmail = account.profile.email
                Result.success(account.profile)
            }
        }
    }

    override suspend fun sendPasswordReset(loginOrEmail: String): Result<String> {
        val typed = loginOrEmail.trim().lowercase().removePrefix("@")
        if (typed.isBlank()) {
            return Result.failure(AccountException("Informe seu email ou @usuário"))
        }
        val account = accounts[typed] ?: accounts.values.firstOrNull { it.profile.username == typed }
            ?: return Result.failure(AccountException("Nenhuma conta encontrada para “$loginOrEmail”"))
        _resetLog.value = account.profile.email
        return Result.success(account.profile.email)
    }

    override suspend fun update(profile: UserProfile) {
        accounts[profile.email.lowercase()]?.profile = profile
    }

    override suspend fun getPublicProfile(uidOrUsername: String): Result<UserProfile?> {
        val clean = uidOrUsername.trim().removePrefix("@")
        val found = accounts.values.firstOrNull {
            it.profile.uid == clean || it.profile.username.equals(clean, ignoreCase = true)
        }?.profile
        return Result.success(found)
    }

    override suspend fun listFollowers(uid: String): Result<List<UserProfile>> =
        Result.success(
            accounts.values.map { it.profile }
                .filter { uid in it.followingUids }
                .sortedBy { it.name.lowercase() }
        )

    override suspend fun listProfiles(uids: List<String>): Result<List<UserProfile>> {
        val byUid = accounts.values.map { it.profile }.associateBy { it.uid }
        return Result.success(uids.distinct().reversed().mapNotNull { byUid[it] })
    }

    override suspend fun toggleFollow(currentUser: UserProfile, targetUid: String): Result<UserProfile> {
        if (targetUid == currentUser.uid) return Result.success(currentUser)
        val already = targetUid in currentUser.followingUids
        val updated = currentUser.copy(
            followingUids = if (already) currentUser.followingUids - targetUid else currentUser.followingUids + targetUid,
            following = (currentUser.following + if (already) -1 else 1).coerceAtLeast(0)
        )
        update(updated)
        accounts.values.firstOrNull { it.profile.uid == targetUid }?.let { target ->
            target.profile = target.profile.copy(
                followers = (target.profile.followers + if (already) -1 else 1).coerceAtLeast(0)
            )
        }
        return Result.success(updated)
    }

    override suspend fun listAllUsers(): Result<List<UserProfile>> =
        Result.success(accounts.values.map { it.profile }.sortedBy { it.name.lowercase() })

    override suspend fun updateUserFlags(uid: String, isPremium: Boolean, isAdmin: Boolean, isBanned: Boolean): Result<Unit> {
        val target = accounts.values.firstOrNull { it.profile.uid == uid }
            ?: return Result.failure(AccountException("Usuário não encontrado"))
        target.profile = target.profile.copy(isPremium = isPremium, isAdmin = isAdmin, isBanned = isBanned)
        return Result.success(Unit)
    }

    override suspend fun signOut() {
        loggedInEmail = null
    }
}

// ============================================================================
// Conversão Firestore <-> Modelos Kotlin
// ============================================================================
internal fun UserProfile.toPublicMap(): Map<String, Any?> = mapOf(
    "uid" to uid,
    "name" to name,
    "username" to username,
    "sign" to sign,
    "joinedYear" to joinedYear,
    "bio" to bio,
    "isPremium" to isPremium,
    "isAdmin" to isAdmin,
    "isBanned" to isBanned,
    "avatarUrl" to avatarUrl,
    "bannerUrl" to bannerUrl,
    "accentColor" to accentColor,
    "badges" to badges,
    "postCount" to postCount,
    "followers" to followers,
    "following" to following,
    "followingUids" to followingUids,
    "artistOfMonth" to artistOfMonth?.let {
        mapOf("name" to it.name, "plays" to it.plays, "query" to it.query)
    },
    "reviews" to reviews.map { it.toMap() },
    "playlists" to playlists.map { it.toMap() },
    "communities" to communities.map { it.toMap() }
)

internal fun UserProfile.toPrivateMap(): Map<String, Any?> =
    toPublicMap() + mapOf(
        "email" to email,
        "birthDate" to birthDate
    )

internal fun ProfileReview.toMap(): Map<String, Any?> = mapOf(
    "query" to query,
    "title" to title,
    "artist" to artist,
    "stars" to stars,
    "text" to text,
    "postId" to postId,
    "album" to album?.toMap()
)

internal fun Album.toMap(): Map<String, Any?> = mapOf(
    "id" to id,
    "title" to title,
    "artist" to artist,
    "coverUrl" to coverUrl,
    "year" to year,
    "genre" to genre,
    "trackCount" to trackCount
)

internal fun Playlist.toMap(): Map<String, Any?> = mapOf(
    "id" to id,
    "name" to name,
    "trackCount" to tracks.size.coerceAtLeast(trackCount),
    "coverUrl" to coverUrl,
    "description" to description,
    "tracks" to tracks.map {
        mapOf(
            "id" to it.id,
            "title" to it.title,
            "artist" to it.artist,
            "albumTitle" to it.albumTitle,
            "coverUrl" to it.coverUrl,
            "durationMillis" to it.durationMillis,
            "previewUrl" to it.previewUrl
        )
    }
)

internal fun ProfileCommunity.toMap(): Map<String, Any?> = mapOf(
    "id" to id,
    "name" to name,
    "members" to members,
    "highlight" to highlight,
    "imageUri" to imageUri,
    "description" to description,
    "createdBy" to createdBy,
    "createdByUid" to createdByUid,
    "memberUids" to memberUids,
    "memberNames" to memberNames
)

@Suppress("UNCHECKED_CAST")
internal fun DocumentSnapshot.toUserProfile(): UserProfile {
    val artistMap = get("artistOfMonth") as? Map<String, Any?>
    val artistOfMonth = artistMap?.let {
        ArtistOfMonth(
            name = it["name"] as? String ?: "",
            plays = (it["plays"] as? Number)?.toInt() ?: 0,
            query = it["query"] as? String ?: ""
        )
    }
    val reviews = (get("reviews") as? List<Map<String, Any?>>).orEmpty().map { mapToReview(it) }
    val playlists = (get("playlists") as? List<Map<String, Any?>>).orEmpty().map { mapToPlaylist(it) }
    val communities = (get("communities") as? List<Map<String, Any?>>).orEmpty().map { mapToCommunity(it) }
    return UserProfile(
        uid = getString("uid") ?: id,
        name = getString("name") ?: "",
        username = getString("username") ?: "",
        email = getString("email") ?: "",
        birthDate = getString("birthDate"),
        sign = getString("sign"),
        joinedYear = (getLong("joinedYear") ?: 2026L).toInt(),
        bio = getString("bio") ?: "",
        isPremium = getBoolean("isPremium") ?: false,
        isAdmin = getBoolean("isAdmin") ?: false,
        isBanned = getBoolean("isBanned") ?: false,
        avatarUrl = getString("avatarUrl"),
        bannerUrl = getString("bannerUrl"),
        accentColor = getString("accentColor"),
        badges = (get("badges") as? List<*>)?.filterIsInstance<String>().orEmpty(),
        postCount = (getLong("postCount") ?: 0L).toInt(),
        followers = (getLong("followers") ?: 0L).toInt(),
        following = (getLong("following") ?: 0L).toInt(),
        followingUids = (get("followingUids") as? List<*>)?.filterIsInstance<String>().orEmpty(),
        artistOfMonth = artistOfMonth,
        reviews = reviews,
        playlists = playlists,
        communities = communities
    )
}

@Suppress("UNCHECKED_CAST")
internal fun mapToAlbum(map: Map<String, Any?>): Album = Album(
    id = (map["id"] as? Number)?.toLong() ?: -1L,
    title = map["title"] as? String ?: "",
    artist = map["artist"] as? String ?: "",
    coverUrl = map["coverUrl"] as? String,
    year = map["year"] as? String,
    genre = map["genre"] as? String,
    trackCount = (map["trackCount"] as? Number)?.toInt()
)

@Suppress("UNCHECKED_CAST")
internal fun mapToReview(map: Map<String, Any?>): ProfileReview {
    val albumMap = map["album"] as? Map<String, Any?>
    return ProfileReview(
        query = map["query"] as? String ?: "",
        title = map["title"] as? String ?: "",
        artist = map["artist"] as? String ?: "",
        stars = (map["stars"] as? Number)?.toInt() ?: 0,
        text = map["text"] as? String ?: "",
        album = albumMap?.let(::mapToAlbum),
        postId = map["postId"] as? String
    )
}

@Suppress("UNCHECKED_CAST")
internal fun mapToPlaylist(map: Map<String, Any?>): Playlist {
    val tracks = (map["tracks"] as? List<Map<String, Any?>>).orEmpty().map { t ->
        PlaylistTrack(
            id = (t["id"] as? Number)?.toLong() ?: 0L,
            title = t["title"] as? String ?: "",
            artist = t["artist"] as? String ?: "",
            albumTitle = t["albumTitle"] as? String,
            coverUrl = t["coverUrl"] as? String,
            durationMillis = (t["durationMillis"] as? Number)?.toLong(),
            previewUrl = t["previewUrl"] as? String
        )
    }
    return Playlist(
        id = map["id"] as? String ?: "",
        name = map["name"] as? String ?: "",
        trackCount = (map["trackCount"] as? Number)?.toInt() ?: tracks.size,
        coverUrl = map["coverUrl"] as? String,
        description = map["description"] as? String ?: "",
        tracks = tracks
    )
}

@Suppress("UNCHECKED_CAST")
internal fun mapToCommunity(map: Map<String, Any?>, docId: String = ""): ProfileCommunity = ProfileCommunity(
    id = (map["id"] as? String).takeUnless { it.isNullOrBlank() } ?: docId,
    name = map["name"] as? String ?: "",
    members = (map["members"] as? Number)?.toInt() ?: 1,
    highlight = map["highlight"] as? Boolean ?: false,
    imageUri = map["imageUri"] as? String,
    description = map["description"] as? String ?: "",
    createdBy = map["createdBy"] as? String,
    createdByUid = map["createdByUid"] as? String ?: "",
    memberUids = (map["memberUids"] as? List<*>)?.filterIsInstance<String>().orEmpty(),
    memberNames = (map["memberNames"] as? List<*>)?.filterIsInstance<String>().orEmpty()
)
