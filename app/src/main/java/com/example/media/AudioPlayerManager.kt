package com.example.media

import android.media.AudioAttributes
import android.media.MediaPlayer
import com.example.data.model.Track
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class AudioPlaybackState(
    val currentTrack: Track? = null,
    val queue: List<Track> = emptyList(),
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val playingOfflineFile: Boolean = false,
    val errorMessage: String? = null
) {
    val progress: Float
        get() = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
}

class AudioPlayerManager {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var mediaPlayer: MediaPlayer? = null
    private var tickerJob: Job? = null

    private val _state = MutableStateFlow(AudioPlaybackState())
    val state: StateFlow<AudioPlaybackState> = _state.asStateFlow()

    fun playTrack(
        track: Track,
        localFilePath: String? = null,
        queue: List<Track> = _state.value.queue.ifEmpty { listOf(track) },
        onTrackStarted: ((Track) -> Unit)? = null
    ) {
        val source = localFilePath?.takeIf { it.isNotBlank() } ?: track.audioUrl.trim()
        if (source.isBlank()) {
            _state.update {
                it.copy(
                    currentTrack = track,
                    queue = queue,
                    isPlaying = false,
                    isBuffering = false,
                    errorMessage = "No MP3 stream URL available for this release."
                )
            }
            return
        }

        releasePlayer()
        _state.update {
            it.copy(
                currentTrack = track,
                queue = queue,
                isPlaying = false,
                isBuffering = true,
                positionMs = 0L,
                durationMs = track.durationSeconds * 1000L,
                playingOfflineFile = !localFilePath.isNullOrBlank(),
                errorMessage = null
            )
        }

        try {
            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )
                setDataSource(source)
                setOnPreparedListener { mp ->
                    val dur = mp.duration.takeIf { it > 0 }?.toLong() ?: (track.durationSeconds * 1000L)
                    mp.start()
                    _state.update {
                        it.copy(
                            isPlaying = true,
                            isBuffering = false,
                            durationMs = dur,
                            errorMessage = null
                        )
                    }
                    startTicker()
                    onTrackStarted?.invoke(track)
                }
                setOnCompletionListener {
                    _state.update { it.copy(isPlaying = false, positionMs = it.durationMs) }
                    tickerJob?.cancel()
                    playNext(localPathResolver = null, onTrackStarted = onTrackStarted)
                }
                setOnErrorListener { _, what, extra ->
                    _state.update {
                        it.copy(
                            isPlaying = false,
                            isBuffering = false,
                            errorMessage = "Stream error ($what/$extra). Check connection or download MP3."
                        )
                    }
                    tickerJob?.cancel()
                    true
                }
                prepareAsync()
            }
            mediaPlayer = player
        } catch (e: Exception) {
            _state.update {
                it.copy(
                    isPlaying = false,
                    isBuffering = false,
                    errorMessage = e.localizedMessage ?: "Unable to stream audio"
                )
            }
        }
    }

    fun togglePlayPause() {
        val player = mediaPlayer ?: return
        try {
            if (player.isPlaying) {
                player.pause()
                tickerJob?.cancel()
                _state.update { it.copy(isPlaying = false) }
            } else if (!_state.value.isBuffering) {
                player.start()
                _state.update { it.copy(isPlaying = true) }
                startTicker()
            }
        } catch (_: Exception) {
        }
    }

    fun seekToFraction(fraction: Float) {
        val player = mediaPlayer ?: return
        val duration = _state.value.durationMs
        if (duration <= 0L) return
        val target = (fraction.coerceIn(0f, 1f) * duration).toInt()
        try {
            player.seekTo(target)
            _state.update { it.copy(positionMs = target.toLong()) }
        } catch (_: Exception) {
        }
    }

    fun playNext(
        localPathResolver: ((String) -> String?)? = null,
        onTrackStarted: ((Track) -> Unit)? = null
    ) {
        val current = _state.value.currentTrack ?: return
        val queue = _state.value.queue
        if (queue.isEmpty()) return
        val index = queue.indexOfFirst { it.id == current.id }
        val next = if (index in 0 until queue.lastIndex) queue[index + 1] else queue.first()
        playTrack(next, localPathResolver?.invoke(next.id), queue, onTrackStarted)
    }

    fun playPrevious(
        localPathResolver: ((String) -> String?)? = null,
        onTrackStarted: ((Track) -> Unit)? = null
    ) {
        val current = _state.value.currentTrack ?: return
        val queue = _state.value.queue
        if (queue.isEmpty()) return
        val index = queue.indexOfFirst { it.id == current.id }
        val prev = if (index > 0) queue[index - 1] else queue.last()
        playTrack(prev, localPathResolver?.invoke(prev.id), queue, onTrackStarted)
    }

    fun stop() {
        releasePlayer()
        _state.value = AudioPlaybackState()
    }

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = scope.launch {
            while (isActive) {
                val player = mediaPlayer
                if (player != null && _state.value.isPlaying) {
                    try {
                        val pos = player.currentPosition.toLong()
                        val dur = player.duration.takeIf { it > 0 }?.toLong() ?: _state.value.durationMs
                        _state.update { it.copy(positionMs = pos, durationMs = dur) }
                    } catch (_: Exception) {
                    }
                }
                delay(350L)
            }
        }
    }

    private fun releasePlayer() {
        tickerJob?.cancel()
        tickerJob = null
        try {
            mediaPlayer?.stop()
        } catch (_: Exception) {
        }
        try {
            mediaPlayer?.release()
        } catch (_: Exception) {
        }
        mediaPlayer = null
    }

    fun release() {
        releasePlayer()
    }
}
