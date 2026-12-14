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
import java.io.File

/**
 * Offline Surah audio player powered by Media3 ExoPlayer.
 * Checks user-downloaded reciter files in internal storage first, then bundled assets (Surahs 67-114).
 */
class OfflineAudioPlayer(private val context: Context) {

    private var player: ExoPlayer? = null

    private val _playingSurah = MutableStateFlow<Int?>(null)
    val playingSurah: StateFlow<Int?> = _playingSurah.asStateFlow()

    private val _playbackSpeed = MutableStateFlow(1.0f)
    val playbackSpeed: StateFlow<Float> = _playbackSpeed.asStateFlow()

    private val _isLooping = MutableStateFlow(false)
    val isLooping: StateFlow<Boolean> = _isLooping.asStateFlow()

    fun hasBundledAudio(surahNumber: Int): Boolean {
        val filename = String.format("audio/%03d.mp3", surahNumber)
        return runCatching {
            context.assets.openFd(filename).use { true }
        }.getOrDefault(false)
    }

    private fun getDownloadedFile(surahNumber: Int, reciterId: String): File {
        return File(context.filesDir, "audio/$reciterId/${String.format("%03d.mp3", surahNumber)}")
    }

    fun hasOfflineAudio(surahNumber: Int, reciterId: String = "afs"): Boolean {
        val local = getDownloadedFile(surahNumber, reciterId)
        if (local.exists() && local.length() > 8192L) return true
        return hasBundledAudio(surahNumber)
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

    fun toggleSurah(surahNumber: Int, reciterId: String = "afs") {
        if (_playingSurah.value == surahNumber) {
            stop()
            return
        }
        stop()

        val localFile = getDownloadedFile(surahNumber, reciterId)
        val mediaUri: Uri = when {
            localFile.exists() && localFile.length() > 8192L -> Uri.fromFile(localFile)
            hasBundledAudio(surahNumber) -> Uri.parse("asset:///${String.format("audio/%03d.mp3", surahNumber)}")
            else -> return
        }

        val exo = ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(mediaUri))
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
