package com.voiceshield.mobile.ui

import android.media.MediaPlayer
import com.voiceshield.mobile.data.CallRecord
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class PlaybackState(
    val callId: String? = null,
    val isLoading: Boolean = false,
    val isPlaying: Boolean = false,
    val errorMessage: String? = null,
)

class AudioPlaybackController {
    private var player: MediaPlayer? = null
    private val mutableState = MutableStateFlow(PlaybackState())
    val state: StateFlow<PlaybackState> = mutableState.asStateFlow()

    fun toggle(call: CallRecord) {
        val activePlayer = player
        if (mutableState.value.callId == call.id && activePlayer != null) {
            if (activePlayer.isPlaying) {
                activePlayer.pause()
                mutableState.value = mutableState.value.copy(isPlaying = false)
            } else {
                activePlayer.start()
                mutableState.value = mutableState.value.copy(isPlaying = true)
            }
            return
        }

        releasePlayer()
        mutableState.value = PlaybackState(callId = call.id, isLoading = true)

        val newPlayer = MediaPlayer()
        player = newPlayer
        runCatching {
            newPlayer.setDataSource(call.localPath)
            newPlayer.setOnPreparedListener {
                if (player !== it) return@setOnPreparedListener
                it.start()
                mutableState.value = PlaybackState(callId = call.id, isPlaying = true)
            }
            newPlayer.setOnCompletionListener {
                mutableState.value = PlaybackState(callId = call.id)
            }
            newPlayer.setOnErrorListener { _, _, _ ->
                mutableState.value = PlaybackState(
                    callId = call.id,
                    errorMessage = "This recording could not be played.",
                )
                true
            }
            newPlayer.prepareAsync()
        }.onFailure {
            releasePlayer()
            mutableState.value = PlaybackState(
                callId = call.id,
                errorMessage = it.message ?: "This recording could not be played.",
            )
        }
    }

    fun stop() {
        releasePlayer()
        mutableState.value = PlaybackState()
    }

    fun release() {
        stop()
    }

    private fun releasePlayer() {
        player?.let { current -> runCatching { current.release() } }
        player = null
    }
}
