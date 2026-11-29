package com.example.umix.data

import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.UUID

interface NotificationRepository {
    val notifications: StateFlow<List<AppNotification>>
    suspend fun loadFor(uid: String)
    suspend fun push(targetUid: String, title: String, body: String, type: String = "info")
    suspend fun markAllRead(uid: String)

    /** Acompanha as notificações do usuário em tempo real (o sino atualiza sozinho). */
    fun listen(uid: String) {}

    /** Mesma notificação para várias pessoas (ex.: membros de uma comunidade). */
    suspend fun pushMany(targetUids: List<String>, title: String, body: String, type: String = "info") {
        targetUids.forEach { push(it, title, body, type) }
    }
}

/**
 * Avisa os membros de uma comunidade que saiu um tópico novo (menos quem escreveu).
 * Usa a regra que já existe em users/{uid}/notifications: título até 80 e texto até 300 caracteres.
 */
suspend fun NotificationRepository.notifyNewTopic(community: ProfileCommunity, topic: CommunityTopic) {
    val targets = community.memberUids.filter { it.isNotBlank() && it != topic.authorUid }.distinct()
    if (targets.isEmpty()) return
    pushMany(
        targetUids = targets,
        title = "Novo tópico em ${community.name}".take(80),
        body = "@${topic.authorUsername}: ${topic.title}".take(300),
        type = "community_topic"
    )
}

object Notifications {
    val repository: NotificationRepository
        get() = if (FirebaseRuntime.isConfigured) FirebaseNotificationRepository else SessionNotificationRepository
}

object FirebaseNotificationRepository : NotificationRepository {
    private val db get() = FirebaseRuntime.firestore
    private val state = MutableStateFlow<List<AppNotification>>(emptyList())
    override val notifications: StateFlow<List<AppNotification>> = state.asStateFlow()

    private var listenedUid: String? = null
    private var registration: ListenerRegistration? = null

    override fun listen(uid: String) {
        if (uid == listenedUid) return
        registration?.remove()
        registration = null
        listenedUid = uid
        state.value = emptyList()
        if (uid.isBlank()) return
        registration = db.collection("users").document(uid)
            .collection("notifications")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(30)
            .addSnapshotListener { snap, _ ->
                if (snap != null && listenedUid == uid) {
                    state.value = snap.documents.map { d ->
                        AppNotification(
                            id = d.id,
                            title = d.getString("title") ?: "",
                            body = d.getString("body") ?: "",
                            type = d.getString("type") ?: "info",
                            createdAt = d.getLong("createdAt") ?: 0L,
                            read = d.getBoolean("read") ?: false
                        )
                    }
                }
            }
    }

    /** Grava em lotes (até 450 por vez) em vez de uma escrita por pessoa. */
    override suspend fun pushMany(targetUids: List<String>, title: String, body: String, type: String) {
        targetUids.filter { it.isNotBlank() }.chunked(450).forEach { chunk ->
            runCatching {
                val batch = db.batch()
                val now = System.currentTimeMillis()
                chunk.forEach { uid ->
                    batch.set(
                        db.collection("users").document(uid).collection("notifications").document(),
                        mapOf(
                            "title" to title,
                            "body" to body,
                            "type" to type,
                            "createdAt" to now,
                            "read" to false
                        )
                    )
                }
                batch.commit().awaitResult()
            }
        }
    }

    override suspend fun loadFor(uid: String) {
        if (uid.isBlank()) return
        runCatching {
            val snap = db.collection("users").document(uid)
                .collection("notifications")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(30)
                .get()
                .awaitResult()
            state.value = snap.documents.map { d ->
                AppNotification(
                    id = d.id,
                    title = d.getString("title") ?: "",
                    body = d.getString("body") ?: "",
                    type = d.getString("type") ?: "info",
                    createdAt = d.getLong("createdAt") ?: 0L,
                    read = d.getBoolean("read") ?: false
                )
            }
        }
    }

    override suspend fun push(targetUid: String, title: String, body: String, type: String) {
        if (targetUid.isBlank()) return
        runCatching {
            db.collection("users").document(targetUid)
                .collection("notifications")
                .add(
                    mapOf(
                        "title" to title,
                        "body" to body,
                        "type" to type,
                        "createdAt" to System.currentTimeMillis(),
                        "read" to false
                    )
                )
                .awaitResult()
        }
    }

    override suspend fun markAllRead(uid: String) {
        if (uid.isBlank()) return
        runCatching {
            val unread = state.value.filter { !it.read }
            if (unread.isEmpty()) return
            val batch = db.batch()
            unread.forEach { n ->
                batch.update(
                    db.collection("users").document(uid).collection("notifications").document(n.id),
                    "read", true
                )
            }
            batch.commit().awaitResult()
            state.update { list -> list.map { it.copy(read = true) } }
        }
    }
}

object SessionNotificationRepository : NotificationRepository {
    private val byUser = mutableMapOf<String, MutableList<AppNotification>>()
    private val state = MutableStateFlow<List<AppNotification>>(emptyList())
    override val notifications: StateFlow<List<AppNotification>> = state.asStateFlow()
    private var listenedUid: String? = null

    override fun listen(uid: String) {
        listenedUid = uid
        state.value = byUser[uid].orEmpty().sortedByDescending { it.createdAt }
    }

    override suspend fun loadFor(uid: String) {
        state.value = byUser[uid].orEmpty().sortedByDescending { it.createdAt }
    }

    override suspend fun push(targetUid: String, title: String, body: String, type: String) {
        val list = byUser.getOrPut(targetUid) { mutableListOf() }
        list.add(0, AppNotification(UUID.randomUUID().toString(), title, body, type))
        // Só atualiza a tela se a notificação é de quem está logado
        if (listenedUid == targetUid || FirebaseRuntime.authOrNullUid() == targetUid) {
            state.value = list.toList()
        }
    }

    override suspend fun markAllRead(uid: String) {
        val list = byUser[uid] ?: return
        for (i in list.indices) {
            list[i] = list[i].copy(read = true)
        }
        state.value = list.toList()
    }
}

private fun FirebaseRuntime.authOrNullUid(): String? =
    if (isConfigured) auth.currentUser?.uid else null
