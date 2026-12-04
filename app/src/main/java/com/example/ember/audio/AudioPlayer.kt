package com.example.ember.audio

import android.content.Context
import android.media.MediaPlayer
import android.net.Uri
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

sealed interface PlaybackState {
    object Idle : PlaybackState
    data class Playing(val positionMs: Int, val durationMs: Int) : PlaybackState
    data class Paused(val positionMs: Int, val durationMs: Int) : PlaybackState
}

@Singleton
class AudioPlayer @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private var mediaPlayer: MediaPlayer? = null
    private val _state = MutableStateFlow<PlaybackState>(PlaybackState.Idle)
    val state: StateFlow<PlaybackState> = _state.asStateFlow()

    private val scope = CoroutineScope(Dispatchers.Main + Job())
    private var progressJob: Job? = null

    /** Returns false if the file can't be played (missing, or a format this phone can't decode). */
    fun play(file: File): Boolean {
        stop()
        val player = MediaPlayer()
        return try {
            player.setDataSource(context, Uri.fromFile(file))
            player.prepare()
            player.setOnCompletionListener { stop() }
            player.start()
            mediaPlayer = player
            startProgressUpdate()
            true
        } catch (e: Exception) {
            player.release()
            false
        }
    }

    fun pause() {
        mediaPlayer?.let {
            if (it.isPlaying) {
                it.pause()
                _state.update { _ -> 
                    PlaybackState.Paused(it.currentPosition, it.duration)
                }
                stopProgressUpdate()
            }
        }
    }

    fun resume() {
        mediaPlayer?.let {
            if (!it.isPlaying) {
                it.start()
                startProgressUpdate()
            }
        }
    }

    fun stop() {
        runCatching { mediaPlayer?.stop() }   // throws if it never really started
        mediaPlayer?.release()
        mediaPlayer = null
        _state.value = PlaybackState.Idle
        stopProgressUpdate()
    }

    private fun startProgressUpdate() {
        stopProgressUpdate()
        progressJob = scope.launch {
            while (mediaPlayer?.isPlaying == true) {
                mediaPlayer?.let { mp ->
                    _state.value = PlaybackState.Playing(mp.currentPosition, mp.duration)
                }
                delay(100)
            }
        }
    }

    private fun stopProgressUpdate() {
        progressJob?.cancel()
        progressJob = null
    }
}
