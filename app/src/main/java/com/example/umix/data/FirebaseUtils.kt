package com.example.umix.data

import android.content.Context
import com.google.android.gms.tasks.Task
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Controla se o Firebase (google-services.json) está configurado neste build/instância.
 * Quando configurado, todos os repositórios usam Firebase Auth + Cloud Firestore reais;
 * caso contrário, mantém o fallback em sessão para o app abrir sem travar.
 */
object FirebaseRuntime {
    @Volatile
    var isConfigured: Boolean = false
        private set

    fun init(context: Context) {
        isConfigured = try {
            FirebaseApp.getApps(context).isNotEmpty() || FirebaseApp.initializeApp(context) != null
        } catch (_: Exception) {
            false
        }
    }

    val auth: FirebaseAuth
        get() = FirebaseAuth.getInstance()

    val firestore: FirebaseFirestore
        get() = FirebaseFirestore.getInstance()
}

/** Converte qualquer Task do Play Services/Firebase em chamada suspend sem dependência extra. */
suspend fun <T> Task<T>.awaitResult(): T = suspendCancellableCoroutine { cont ->
    addOnSuccessListener { result ->
        if (cont.isActive) cont.resume(result)
    }
    addOnFailureListener { error ->
        if (cont.isActive) cont.resumeWithException(error)
    }
    addOnCanceledListener {
        if (cont.isActive) cont.cancel()
    }
}
