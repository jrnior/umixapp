package com.example.umix.data

import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.Query
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.UUID

/**
 * Feed público de reviews/posts de todos os usuários do uMix.
 */
interface PostRepository {
    val posts: StateFlow<List<FeedPost>>

    suspend fun refresh()
    suspend fun publishReview(user: UserProfile, album: Album, stars: Int, text: String): Result<FeedPost>
    suspend fun toggleLike(postId: String, currentUser: UserProfile): Result<Unit>

    /** Um post pelo id (para reviews antigas que já saíram da lista dos 80 mais recentes). */
    suspend fun getPost(postId: String): Result<FeedPost?>
    suspend fun getComments(postId: String): Result<List<PostComment>>
    suspend fun addComment(postId: String, user: UserProfile, text: String): Result<PostComment>
    suspend fun deleteComment(postId: String, commentId: String): Result<Unit>
    suspend fun deletePost(postId: String): Result<Unit>
}

object Posts {
    val repository: PostRepository
        get() = if (FirebaseRuntime.isConfigured) FirebasePostRepository else SessionPostRepository
}

object FirebasePostRepository : PostRepository {
    private val db get() = FirebaseRuntime.firestore
    private val state = MutableStateFlow<List<FeedPost>>(emptyList())
    private var listening = false

    override val posts: StateFlow<List<FeedPost>>
        get() {
            ensureListening()
            return state.asStateFlow()
        }

    private fun ensureListening() {
        if (listening) return
        listening = true
        db.collection("posts")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(80)
            .addSnapshotListener { snap, _ ->
                if (snap != null) {
                    state.value = snap.documents.map { it.toFeedPost() }
                }
            }
    }

    override suspend fun refresh() {
        runCatching {
            val snap = db.collection("posts")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(80)
                .get()
                .awaitResult()
            state.value = snap.documents.map { it.toFeedPost() }
        }
    }

    override suspend fun publishReview(user: UserProfile, album: Album, stars: Int, text: String): Result<FeedPost> = try {
        val docId = "${user.uid}_${album.id}"
        val existing = db.collection("posts").document(docId).get().awaitResult()
        val now = System.currentTimeMillis()
        val post = FeedPost(
            id = docId,
            authorUid = user.uid,
            authorName = user.name,
            authorUsername = user.username,
            authorAvatarUrl = user.avatarUrl,
            authorIsPremium = user.isPremium,
            album = album,
            stars = stars,
            text = text,
            likesCount = (existing.getLong("likesCount") ?: 0L).toInt(),
            likedBy = (existing.get("likedBy") as? List<*>)?.filterIsInstance<String>().orEmpty(),
            commentsCount = (existing.getLong("commentsCount") ?: 0L).toInt(),
            createdAt = now
        )
        val data = mapOf(
            "authorUid" to post.authorUid,
            "authorName" to post.authorName,
            "authorUsername" to post.authorUsername,
            "authorAvatarUrl" to post.authorAvatarUrl,
            "authorIsPremium" to post.authorIsPremium,
            "album" to post.album.toMap(),
            "stars" to post.stars,
            "text" to post.text,
            "likesCount" to post.likesCount,
            "likedBy" to post.likedBy,
            "commentsCount" to post.commentsCount,
            "createdAt" to post.createdAt
        )
        db.collection("posts").document(docId).set(data).awaitResult()
        Result.success(post)
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun toggleLike(postId: String, currentUser: UserProfile): Result<Unit> {
        // 1. Resposta instantânea: troca o coração na tela antes de falar com o servidor
        flipLocally(postId, currentUser.uid)
        return try {
            // 2. Transação: lê e grava juntos, então toques rápidos ou de várias pessoas
            //    ao mesmo tempo não bagunçam a contagem (usa só likedBy/likesCount, já permitidos nas regras)
            val ref = db.collection("posts").document(postId)
            val outcome = db.runTransaction { tx ->
                val snap = tx.get(ref)
                if (!snap.exists()) throw AccountException("Post não encontrado")
                val likedBy = (snap.get("likedBy") as? List<*>)?.filterIsInstance<String>().orEmpty()
                val already = currentUser.uid in likedBy
                val updated = if (already) likedBy - currentUser.uid else (likedBy + currentUser.uid).distinct()
                tx.update(ref, mapOf("likedBy" to updated, "likesCount" to updated.size))
                LikeOutcome(
                    liked = !already,
                    authorUid = snap.getString("authorUid").orEmpty(),
                    albumTitle = (snap.get("album") as? Map<*, *>)?.get("title") as? String ?: "sua avaliação"
                )
            }.awaitResult()

            if (outcome.liked && outcome.authorUid.isNotBlank() && outcome.authorUid != currentUser.uid) {
                Notifications.repository.push(
                    targetUid = outcome.authorUid,
                    title = "Nova curtida",
                    body = "@${currentUser.username} curtiu sua avaliação de ${outcome.albumTitle}",
                    type = "like"
                )
            }
            Result.success(Unit)
        } catch (e: Exception) {
            // Deu errado: desfaz a troca feita na tela
            flipLocally(postId, currentUser.uid)
            Result.failure(AccountException("Não foi possível curtir agora. Verifique sua conexão."))
        }
    }

    private class LikeOutcome(val liked: Boolean, val authorUid: String, val albumTitle: String)

    private fun flipLocally(postId: String, uid: String) {
        state.update { list ->
            list.map { post ->
                if (post.id != postId) post else {
                    val already = uid in post.likedBy
                    val newLikedBy = if (already) post.likedBy - uid else (post.likedBy + uid).distinct()
                    post.copy(likedBy = newLikedBy, likesCount = newLikedBy.size)
                }
            }
        }
    }

    override suspend fun getPost(postId: String): Result<FeedPost?> = try {
        val snap = db.collection("posts").document(postId).get().awaitResult()
        Result.success(if (snap.exists()) snap.toFeedPost() else null)
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun getComments(postId: String): Result<List<PostComment>> = try {
        val snap = db.collection("posts")
            .document(postId)
            .collection("comments")
            .orderBy("createdAt", Query.Direction.ASCENDING)
            .get()
            .awaitResult()
        val list = snap.documents.map { d ->
            PostComment(
                id = d.id,
                postId = postId,
                authorUid = d.getString("authorUid") ?: "",
                authorName = d.getString("authorName") ?: "",
                authorUsername = d.getString("authorUsername") ?: "",
                authorIsPremium = d.getBoolean("authorIsPremium") ?: false,
                text = d.getString("text") ?: "",
                createdAt = d.getLong("createdAt") ?: 0L
            )
        }
        Result.success(list)
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun addComment(postId: String, user: UserProfile, text: String): Result<PostComment> = try {
        val postRef = db.collection("posts").document(postId)
        val commentRef = postRef.collection("comments").document()
        val now = System.currentTimeMillis()
        val comment = PostComment(
            id = commentRef.id,
            postId = postId,
            authorUid = user.uid,
            authorName = user.name,
            authorUsername = user.username,
            authorIsPremium = user.isPremium,
            text = text.trim(),
            createdAt = now
        )
        val batch = db.batch()
        batch.set(
            commentRef,
            mapOf(
                "authorUid" to comment.authorUid,
                "authorName" to comment.authorName,
                "authorUsername" to comment.authorUsername,
                "authorIsPremium" to comment.authorIsPremium,
                "text" to comment.text,
                "createdAt" to comment.createdAt
            )
        )
        batch.update(postRef, "commentsCount", FieldValue.increment(1))
        batch.commit().awaitResult()

        val postSnap = postRef.get().awaitResult()
        val authorUid = postSnap.getString("authorUid").orEmpty()
        if (authorUid.isNotBlank() && authorUid != user.uid) {
            Notifications.repository.push(
                targetUid = authorUid,
                title = "Novo comentário",
                body = "@${user.username} comentou: “${comment.text.take(60)}”",
                type = "comment"
            )
        }
        Result.success(comment)
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun deleteComment(postId: String, commentId: String): Result<Unit> = try {
        db.collection("posts").document(postId)
            .collection("comments").document(commentId)
            .delete().awaitResult()
        db.collection("posts").document(postId)
            .update("commentsCount", FieldValue.increment(-1)).awaitResult()
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun deletePost(postId: String): Result<Unit> = try {
        db.collection("posts").document(postId).delete().awaitResult()
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    @Suppress("UNCHECKED_CAST")
    private fun DocumentSnapshot.toFeedPost(): FeedPost {
        val albumMap = get("album") as? Map<String, Any?> ?: emptyMap()
        return FeedPost(
            id = id,
            authorUid = getString("authorUid") ?: "",
            authorName = getString("authorName") ?: "",
            authorUsername = getString("authorUsername") ?: "",
            authorAvatarUrl = getString("authorAvatarUrl"),
            authorIsPremium = getBoolean("authorIsPremium") ?: false,
            album = mapToAlbum(albumMap),
            stars = (getLong("stars") ?: 0L).toInt(),
            text = getString("text") ?: "",
            likesCount = (getLong("likesCount") ?: 0L).toInt(),
            likedBy = (get("likedBy") as? List<*>)?.filterIsInstance<String>().orEmpty(),
            commentsCount = (getLong("commentsCount") ?: 0L).toInt(),
            createdAt = getLong("createdAt") ?: 0L
        )
    }
}

object SessionPostRepository : PostRepository {
    private val initialPosts = listOf(
        FeedPost(
            id = "post_bruno_1",
            authorUid = "uid_bruno",
            authorName = "Bruno Batista",
            authorUsername = "bruno",
            authorIsPremium = true,
            album = Album(
                id = 17350001L,
                title = "Equilibrium",
                artist = "Anitta",
                coverUrl = null,
                year = "2026",
                genre = "Pop",
                trackCount = 12
            ),
            stars = 4,
            text = "“Equilibrium” prova que o retorno não precisa repetir a fórmula. Ótimos vocais e produção ousada.",
            likesCount = 24,
            commentsCount = 2,
            createdAt = System.currentTimeMillis() - 3_600_000
        ),
        FeedPost(
            id = "post_clara_1",
            authorUid = "uid_clara",
            authorName = "Clara Mendes",
            authorUsername = "clara_mpb",
            authorIsPremium = false,
            album = Album(
                id = 17350002L,
                title = "Arirang",
                artist = "BTS",
                coverUrl = null,
                year = "2026",
                genre = "K-Pop",
                trackCount = 14
            ),
            stars = 5,
            text = "Vocal e produção absurdos! Melhor lançamento do semestre até agora.",
            likesCount = 41,
            commentsCount = 1,
            createdAt = System.currentTimeMillis() - 7_200_000
        ),
        FeedPost(
            id = "post_junior_1",
            authorUid = "uid_junior",
            authorName = "Junior Souza",
            authorUsername = "junior",
            authorIsPremium = true,
            album = Album(
                id = 1097861387L,
                title = "OK Computer",
                artist = "Radiohead",
                coverUrl = null,
                year = "1997",
                genre = "Alternativo",
                trackCount = 12
            ),
            stars = 5,
            text = "Um clássico absoluto que continua atual décadas depois.",
            likesCount = 58,
            commentsCount = 0,
            createdAt = System.currentTimeMillis() - 86_400_000
        )
    )

    private val state = MutableStateFlow(initialPosts)
    private val commentsMap = mutableMapOf(
        "post_bruno_1" to mutableListOf(
            PostComment("c1", "post_bruno_1", "uid_clara", "Clara Mendes", "clara_mpb", false, "Concordo demais! Faixa 3 é viciante."),
            PostComment("c2", "post_bruno_1", "uid_junior", "Junior Souza", "junior", true, "Produção impecável mesmo.")
        ),
        "post_clara_1" to mutableListOf(
            PostComment("c3", "post_clara_1", "uid_bruno", "Bruno Assis", "bruno", true, "Já coloquei na minha playlist!")
        )
    )

    override val posts: StateFlow<List<FeedPost>> = state.asStateFlow()

    override suspend fun refresh() = Unit

    override suspend fun publishReview(user: UserProfile, album: Album, stars: Int, text: String): Result<FeedPost> {
        val id = "${user.uid}_${album.id}"
        val existing = state.value.firstOrNull { it.id == id }
        val post = FeedPost(
            id = id,
            authorUid = user.uid,
            authorName = user.name,
            authorUsername = user.username,
            authorAvatarUrl = user.avatarUrl,
            authorIsPremium = user.isPremium,
            album = album,
            stars = stars,
            text = text,
            likesCount = existing?.likesCount ?: 0,
            likedBy = existing?.likedBy.orEmpty(),
            commentsCount = existing?.commentsCount ?: 0
        )
        state.update { list -> listOf(post) + list.filterNot { it.id == id } }
        return Result.success(post)
    }

    override suspend fun getPost(postId: String): Result<FeedPost?> =
        Result.success(state.value.firstOrNull { it.id == postId })

    override suspend fun toggleLike(postId: String, currentUser: UserProfile): Result<Unit> {
        state.update { list ->
            list.map { post ->
                if (post.id != postId) post else {
                    val already = currentUser.uid in post.likedBy
                    val newLikedBy = if (already) post.likedBy - currentUser.uid else (post.likedBy + currentUser.uid).distinct()
                    post.copy(likedBy = newLikedBy, likesCount = newLikedBy.size)
                }
            }
        }
        return Result.success(Unit)
    }

    override suspend fun getComments(postId: String): Result<List<PostComment>> =
        Result.success(commentsMap[postId].orEmpty())

    override suspend fun addComment(postId: String, user: UserProfile, text: String): Result<PostComment> {
        val comment = PostComment(
            id = UUID.randomUUID().toString(),
            postId = postId,
            authorUid = user.uid,
            authorName = user.name,
            authorUsername = user.username,
            authorIsPremium = user.isPremium,
            text = text.trim()
        )
        commentsMap.getOrPut(postId) { mutableListOf() }.add(comment)
        state.update { list ->
            list.map { if (it.id == postId) it.copy(commentsCount = it.commentsCount + 1) else it }
        }
        return Result.success(comment)
    }

    override suspend fun deleteComment(postId: String, commentId: String): Result<Unit> {
        commentsMap[postId]?.removeAll { it.id == commentId }
        state.update { list ->
            list.map { if (it.id == postId) it.copy(commentsCount = (it.commentsCount - 1).coerceAtLeast(0)) else it }
        }
        return Result.success(Unit)
    }

    override suspend fun deletePost(postId: String): Result<Unit> {
        state.update { list -> list.filterNot { it.id == postId } }
        return Result.success(Unit)
    }
}
