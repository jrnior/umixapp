package com.example.umix.data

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
}

object Notifications {
    val repository: NotificationRepository
        get() = if (FirebaseRuntime.isConfigured) FirebaseNotificationRepository else SessionNotificationRepository
}

object FirebaseNotificationRepository : NotificationRepository {
    private val db get() = FirebaseRuntime.firestore
    private val state = MutableStateFlow<List<AppNotification>>(emptyList())
    override val notifications: StateFlow<List<AppNotification>> = state.asStateFlow()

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

    override suspend fun loadFor(uid: String) {
        state.value = byUser[uid].orEmpty().sortedByDescending { it.createdAt }
    }

    override suspend fun push(targetUid: String, title: String, body: String, type: String) {
        val list = byUser.getOrPut(targetUid) { mutableListOf() }
        list.add(0, AppNotification(UUID.randomUUID().toString(), title, body, type))
        if (FirebaseRuntime.authOrNullUid() == targetUid || state.value.isNotEmpty()) {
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
