package com.qurani.app.voice

import android.content.Context
import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Offline Surah audio player powered by Media3 ExoPlayer.
 * Supports playback speed (0.75x - 1.5x) and loop mode for Hifz repetition.
 */
class OfflineAudioPlayer(private val context: Context) {

    private var player: ExoPlayer? = null

    private val _playingSurah = MutableStateFlow<Int?>(null)
    val playingSurah: StateFlow<Int?> = _playingSurah.asStateFlow()

    private val _playbackSpeed = MutableStateFlow(1.0f)
    val playbackSpeed: StateFlow<Float> = _playbackSpeed.asStateFlow()

    private val _isLooping = MutableStateFlow(false)
    val isLooping: StateFlow<Boolean> = _isLooping.asStateFlow()

    fun hasOfflineAudio(surahNumber: Int): Boolean {
        val filename = String.format("audio/%03d.mp3", surahNumber)
        return runCatching {
            context.assets.openFd(filename).use { true }
        }.getOrDefault(false)
    }

    fun setSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.75f, 1.5f)
        _playbackSpeed.value = clamped
        player?.playbackParameters = PlaybackParameters(clamped)
    }

    fun setLoop(loop: Boolean) {
        _isLooping.value = loop
        player?.repeatMode = if (loop) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
    }

    fun toggleSurah(surahNumber: Int) {
        if (_playingSurah.value == surahNumber) {
            stop()
            return
        }
        stop()
        if (!hasOfflineAudio(surahNumber)) return

        val filename = String.format("audio/%03d.mp3", surahNumber)
        val assetUri = Uri.parse("asset:///$filename")
        val exo = ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(assetUri))
            playbackParameters = PlaybackParameters(_playbackSpeed.value)
            repeatMode = if (_isLooping.value) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
            addListener(object : Player.Listener {
                override fun onPlaybackStateChanged(playbackState: Int) {
                    if (playbackState == Player.STATE_ENDED) {
                        _playingSurah.value = null
                    }
                }
            })
            prepare()
            playWhenReady = true
        }
        player = exo
        _playingSurah.value = surahNumber
    }

    fun stop() {
        runCatching {
            player?.stop()
            player?.release()
        }
        player = null
        _playingSurah.value = null
    }
}
