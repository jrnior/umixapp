package com.example.umix.player

import android.media.AudioAttributes
import android.media.MediaPlayer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner

/**
 * Toca as prévias de 30 s do iTunes (previewUrl) por streaming, uma de cada vez.
 * Os estados são observáveis pelo Compose (a UI se atualiza sozinha).
 */
class PreviewPlayer {
    /** Id da faixa carregada (tocando, pausada ou carregando); null = nada. */
    var currentId by mutableStateOf<Long?>(null)
        private set
    var isPlaying by mutableStateOf(false)
        private set
    var isLoading by mutableStateOf(false)
        private set

    /** Chamado quando uma prévia termina (para tocar a próxima). */
    var onCompletion: ((finishedId: Long) -> Unit)? = null

    /** Chamado quando a prévia não pôde ser tocada (sem internet, URL inválida...). */
    var onError: (() -> Unit)? = null

    private var player: MediaPlayer? = null

    /** Toca a faixa; se já é a atual, alterna entre pausar e continuar. */
    fun toggle(id: Long, url: String) {
        if (id == currentId && player != null) {
            if (isLoading) return
            if (isPlaying) pause() else resume()
            return
        }
        start(id, url)
    }

    fun start(id: Long, url: String) {
        stop()
        currentId = id
        isLoading = true
        // Sem apply/run: dentro deles "isPlaying" e "stop()" seriam os do MediaPlayer, não os desta classe
        val mp = MediaPlayer()
        player = mp
        try {
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            mp.setOnPreparedListener { prepared ->
                if (player !== prepared) return@setOnPreparedListener // já trocou de faixa
                isLoading = false
                prepared.start()
                isPlaying = true
            }
            mp.setOnCompletionListener {
                val finished = currentId
                stop()
                if (finished != null) onCompletion?.invoke(finished)
            }
            mp.setOnErrorListener { _, _, _ ->
                stop()
                onError?.invoke()
                true
            }
            mp.setDataSource(url)
            mp.prepareAsync()
        } catch (e: Exception) {
            stop()
            onError?.invoke()
        }
    }

    fun pause() {
        val mp = player
        if (mp != null && isPlaying) mp.pause()
        isPlaying = false
    }

    fun resume() {
        val p = player ?: return
        if (!isLoading) {
            p.start()
            isPlaying = true
        }
    }

    /** Para e libera o áudio. */
    fun stop() {
        val mp = player
        player = null
        if (mp != null) {
            mp.setOnPreparedListener(null)
            mp.setOnCompletionListener(null)
            mp.setOnErrorListener(null)
            runCatching { mp.stop() }
            mp.release()
        }
        currentId = null
        isPlaying = false
        isLoading = false
    }

    /** Progresso de 0 a 1 da prévia atual. */
    fun progress(): Float {
        val p = player ?: return 0f
        if (isLoading) return 0f
        return runCatching {
            val duration = p.duration
            if (duration > 0) p.currentPosition.toFloat() / duration else 0f
        }.getOrDefault(0f)
    }
}

/**
 * Player ligado à tela: para ao sair dela e pausa quando o app vai para segundo plano.
 */
@Composable
fun rememberPreviewPlayer(lifecycleOwner: LifecycleOwner?): PreviewPlayer {
    val player = remember { PreviewPlayer() }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) player.pause()
        }
        lifecycleOwner?.lifecycle?.addObserver(observer)
        onDispose {
            lifecycleOwner?.lifecycle?.removeObserver(observer)
            player.stop()
        }
    }
    return player
}
