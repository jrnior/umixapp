package com.example.umix.data

import com.google.firebase.firestore.Query
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.UUID

/**
 * Comunidades criadas pelos usuários do app (visíveis para todos, na Home e na Busca).
 */
interface CommunityRepository {
    val communities: StateFlow<List<ProfileCommunity>>

    suspend fun refresh()
    suspend fun create(community: ProfileCommunity): Result<ProfileCommunity>
    suspend fun toggleMembership(communityId: String, user: UserProfile): Result<ProfileCommunity>
    suspend fun getTopics(communityId: String): Result<List<CommunityTopic>>

    /** Tópicos mais recentes de todas as comunidades (para "Tópicos do momento" na Home). */
    suspend fun recentTopics(limit: Int = 6): Result<List<CommunityTopic>>
    suspend fun createTopic(communityId: String, user: UserProfile, title: String, body: String): Result<CommunityTopic>
    suspend fun toggleHighlight(communityId: String): Result<Unit>
    suspend fun deleteCommunity(communityId: String): Result<Unit>
}

object Communities {
    val repository: CommunityRepository
        get() = if (FirebaseRuntime.isConfigured) FirebaseCommunityRepository else SessionCommunityRepository
}

object FirebaseCommunityRepository : CommunityRepository {
    private val db get() = FirebaseRuntime.firestore
    private val state = MutableStateFlow<List<ProfileCommunity>>(emptyList())
    private var listening = false

    override val communities: StateFlow<List<ProfileCommunity>>
        get() {
            ensureListening()
            return state.asStateFlow()
        }

    private fun ensureListening() {
        if (listening) return
        listening = true
        db.collection("communities")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snap, _ ->
                if (snap != null) {
                    state.value = snap.documents.mapNotNull { doc ->
                        doc.data?.let { mapToCommunity(it, doc.id) }
                    }
                }
            }
    }

    override suspend fun refresh() {
        runCatching {
            val snap = db.collection("communities")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .get()
                .awaitResult()
            state.value = snap.documents.mapNotNull { doc ->
                doc.data?.let { mapToCommunity(it, doc.id) }
            }
        }
    }

    override suspend fun create(community: ProfileCommunity): Result<ProfileCommunity> {
        return try {
            val existing = db.collection("communities")
                .whereEqualTo("nameLower", community.name.trim().lowercase())
                .limit(1)
                .get()
                .awaitResult()
            if (!existing.isEmpty) {
                return Result.failure(AccountException("Já existe uma comunidade chamada “${community.name}”"))
            }
            val docRef = db.collection("communities").document()
            val uid = community.createdByUid.ifBlank { FirebaseRuntime.auth.currentUser?.uid.orEmpty() }
            val created = community.copy(
                id = docRef.id,
                createdByUid = uid,
                memberUids = if (uid.isNotBlank()) listOf(uid) else community.memberUids,
                members = community.members.coerceAtLeast(1)
            )
            val data = created.toMap() + mapOf(
                "nameLower" to created.name.trim().lowercase(),
                "createdAt" to System.currentTimeMillis()
            )
            docRef.set(data).awaitResult()
            Result.success(created)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun toggleMembership(communityId: String, user: UserProfile): Result<ProfileCommunity> {
        return try {
            val ref = db.collection("communities").document(communityId)
            val snap = ref.get().awaitResult()
            val current = snap.data?.let { mapToCommunity(it, snap.id) }
                ?: return Result.failure(AccountException("Comunidade não encontrada"))
            val uid = user.uid
            val isMember = uid in current.memberUids
            val newUids = if (isMember) current.memberUids - uid else (current.memberUids + uid).distinct()
            val newNames = if (isMember) current.memberNames - user.name else (current.memberNames + user.name).distinct()
            val newCount = (current.members + if (isMember) -1 else 1).coerceAtLeast(0)
            ref.update(
                mapOf(
                    "memberUids" to newUids,
                    "memberNames" to newNames,
                    "members" to newCount
                )
            ).awaitResult()
            Result.success(current.copy(memberUids = newUids, memberNames = newNames, members = newCount))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getTopics(communityId: String): Result<List<CommunityTopic>> = try {
        Result.success(fetchTopics(communityId, limit = null))
    } catch (e: Exception) {
        Result.failure(e)
    }

    /**
     * Lê os tópicos das comunidades mais recentes, uma por uma, e junta tudo.
     * Não usa consulta "collection group" de propósito: ela exigiria uma regra nova no Firestore.
     */
    override suspend fun recentTopics(limit: Int): Result<List<CommunityTopic>> = try {
        if (state.value.isEmpty()) refresh()
        val comms = state.value.take(15)
        val lists = coroutineScope {
            comms.map { c ->
                async { runCatching { fetchTopics(c.id, limit = 3L) }.getOrDefault(emptyList()) }
            }.awaitAll()
        }
        Result.success(lists.flatten().sortedByDescending { it.createdAt }.take(limit))
    } catch (e: Exception) {
        Result.failure(e)
    }

    private suspend fun fetchTopics(communityId: String, limit: Long?): List<CommunityTopic> {
        var query = db.collection("communities")
            .document(communityId)
            .collection("topics")
            .orderBy("createdAt", Query.Direction.DESCENDING)
        if (limit != null) query = query.limit(limit)
        val snap = query.get().awaitResult()
        return snap.documents.map { doc ->
            CommunityTopic(
                id = doc.id,
                communityId = communityId,
                title = doc.getString("title") ?: "",
                body = doc.getString("body") ?: "",
                authorUid = doc.getString("authorUid") ?: "",
                authorName = doc.getString("authorName") ?: "",
                authorUsername = doc.getString("authorUsername") ?: "",
                commentsCount = (doc.getLong("commentsCount") ?: 0L).toInt(),
                createdAt = doc.getLong("createdAt") ?: 0L
            )
        }
    }

    override suspend fun createTopic(communityId: String, user: UserProfile, title: String, body: String): Result<CommunityTopic> = try {
        val docRef = db.collection("communities").document(communityId).collection("topics").document()
        val topic = CommunityTopic(
            id = docRef.id,
            communityId = communityId,
            title = title.trim(),
            body = body.trim(),
            authorUid = user.uid,
            authorName = user.name,
            authorUsername = user.username,
            commentsCount = 0,
            createdAt = System.currentTimeMillis()
        )
        docRef.set(
            mapOf(
                "title" to topic.title,
                "body" to topic.body,
                "authorUid" to topic.authorUid,
                "authorName" to topic.authorName,
                "authorUsername" to topic.authorUsername,
                "commentsCount" to 0,
                "createdAt" to topic.createdAt
            )
        ).awaitResult()
        Result.success(topic)
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun toggleHighlight(communityId: String): Result<Unit> = try {
        val ref = db.collection("communities").document(communityId)
        val current = ref.get().awaitResult().getBoolean("highlight") ?: false
        ref.update("highlight", !current).awaitResult()
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun deleteCommunity(communityId: String): Result<Unit> = try {
        db.collection("communities").document(communityId).delete().awaitResult()
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }
}

object SessionCommunityRepository : CommunityRepository {
    private val state = MutableStateFlow(sampleUser.communities)
    private val topicsMap = mutableMapOf(
        "comm_rock" to mutableListOf(
            CommunityTopic(
                id = "topic_1",
                communityId = "comm_rock",
                title = "Qual o melhor álbum do Radiohead?",
                body = "OK Computer ou In Rainbows? Quero saber a opinião da galera.",
                authorUid = "uid_junior",
                authorName = "Junior Gomes",
                authorUsername = "junior",
                commentsCount = 12,
                createdAt = System.currentTimeMillis() - 86_400_000
            )
        ),
        "comm_mpb" to mutableListOf(
            CommunityTopic(
                id = "topic_2",
                communityId = "comm_mpb",
                title = "Clássicos indispensáveis dos anos 70",
                body = "Clube da Esquina, Acabou Chorare e Construção no topo!",
                authorUid = "uid_clara",
                authorName = "Clara Mendes",
                authorUsername = "clara_mpb",
                commentsCount = 8,
                createdAt = System.currentTimeMillis() - 43_200_000
            )
        )
    )

    override val communities: StateFlow<List<ProfileCommunity>> = state.asStateFlow()

    override suspend fun refresh() = Unit

    override suspend fun create(community: ProfileCommunity): Result<ProfileCommunity> {
        if (state.value.any { it.name.equals(community.name, ignoreCase = true) }) {
            return Result.failure(AccountException("Já existe uma comunidade chamada “${community.name}”"))
        }
        val created = community.copy(id = community.id.ifBlank { "comm_${UUID.randomUUID()}" })
        state.update { listOf(created) + it }
        return Result.success(created)
    }

    override suspend fun toggleMembership(communityId: String, user: UserProfile): Result<ProfileCommunity> {
        val current = state.value.firstOrNull { it.id == communityId }
            ?: return Result.failure(AccountException("Comunidade não encontrada"))
        val isMember = user.uid in current.memberUids
        val updated = current.copy(
            memberUids = if (isMember) current.memberUids - user.uid else (current.memberUids + user.uid).distinct(),
            memberNames = if (isMember) current.memberNames - user.name else (current.memberNames + user.name).distinct(),
            members = (current.members + if (isMember) -1 else 1).coerceAtLeast(0)
        )
        state.update { list -> list.map { if (it.id == communityId) updated else it } }
        return Result.success(updated)
    }

    override suspend fun getTopics(communityId: String): Result<List<CommunityTopic>> =
        Result.success(topicsMap[communityId].orEmpty().sortedByDescending { it.createdAt })

    override suspend fun recentTopics(limit: Int): Result<List<CommunityTopic>> =
        Result.success(topicsMap.values.flatten().sortedByDescending { it.createdAt }.take(limit))

    override suspend fun createTopic(communityId: String, user: UserProfile, title: String, body: String): Result<CommunityTopic> {
        val topic = CommunityTopic(
            id = "topic_${UUID.randomUUID()}",
            communityId = communityId,
            title = title.trim(),
            body = body.trim(),
            authorUid = user.uid,
            authorName = user.name,
            authorUsername = user.username,
            commentsCount = 0
        )
        topicsMap.getOrPut(communityId) { mutableListOf() }.add(0, topic)
        return Result.success(topic)
    }

    override suspend fun toggleHighlight(communityId: String): Result<Unit> {
        state.update { list -> list.map { if (it.id == communityId) it.copy(highlight = !it.highlight) else it } }
        return Result.success(Unit)
    }

    override suspend fun deleteCommunity(communityId: String): Result<Unit> {
        state.update { list -> list.filterNot { it.id == communityId } }
        return Result.success(Unit)
    }
}
