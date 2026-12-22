package com.qurani.app.voice

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File

/**
 * Offline Surah audio player backed by Media3 MediaSessionService + MediaController.
 * Supports background playback, system notification seekbar, pause/resume, +/-10s seek,
 * and instant switching between downloaded reciters while preserving playback position.
 */
class OfflineAudioPlayer(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null
    private var positionPollJob: Job? = null
    private var pendingSeekMs: Long = 0L

    private val _playingSurah = MutableStateFlow<Int?>(null)
    val playingSurah: StateFlow<Int?> = _playingSurah.asStateFlow()

    private val _playingReciterId = MutableStateFlow("afs")
    val playingReciterId: StateFlow<String> = _playingReciterId.asStateFlow()

    private val _isPaused = MutableStateFlow(false)
    val isPaused: StateFlow<Boolean> = _isPaused.asStateFlow()

    private val _playbackPositionMs = MutableStateFlow(0L)
    val playbackPositionMs: StateFlow<Long> = _playbackPositionMs.asStateFlow()

    private val _playbackDurationMs = MutableStateFlow(0L)
    val playbackDurationMs: StateFlow<Long> = _playbackDurationMs.asStateFlow()

    private val _playbackSpeed = MutableStateFlow(1.0f)
    val playbackSpeed: StateFlow<Float> = _playbackSpeed.asStateFlow()

    private val _isLooping = MutableStateFlow(false)
    val isLooping: StateFlow<Boolean> = _isLooping.asStateFlow()

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            if (_playingSurah.value != null) {
                _isPaused.value = !isPlaying
            }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            val ctrl = controller ?: return
            if (playbackState == Player.STATE_READY) {
                val dur = ctrl.duration.coerceAtLeast(0L)
                if (dur > 0L) _playbackDurationMs.value = dur
                if (pendingSeekMs > 0L) {
                    ctrl.seekTo(pendingSeekMs.coerceIn(0L, dur.coerceAtLeast(pendingSeekMs)))
                    pendingSeekMs = 0L
                }
            } else if (playbackState == Player.STATE_ENDED) {
                _playingSurah.value = null
                _isPaused.value = false
                _playbackPositionMs.value = 0L
                _playbackDurationMs.value = 0L
                positionPollJob?.cancel()
            }
        }
    }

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

    fun getAvailableRecitersForSurah(surahNumber: Int): List<ReciterInfo> {
        return OnlineReciterCatalog.getAllReciters(context).filter { rec ->
            val local = getDownloadedFile(surahNumber, rec.id)
            (local.exists() && local.length() > 8192L) || (rec.id == "afs" && hasBundledAudio(surahNumber))
        }
    }

    private fun ensureController(onReady: (MediaController) -> Unit) {
        val existing = controller
        if (existing != null) {
            onReady(existing)
            return
        }
        val token = SessionToken(context, ComponentName(context, QuraniPlaybackService::class.java))
        val future = controllerFuture ?: MediaController.Builder(context, token).buildAsync().also {
            controllerFuture = it
        }
        future.addListener({
            runCatching {
                val ctrl = future.get()
                if (controller !== ctrl) {
                    controller = ctrl
                    ctrl.addListener(playerListener)
                }
                onReady(ctrl)
            }
        }, ContextCompat.getMainExecutor(context))
    }

    fun setSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.75f, 1.5f)
        _playbackSpeed.value = clamped
        controller?.playbackParameters = PlaybackParameters(clamped)
    }

    fun setLoop(loop: Boolean) {
        _isLooping.value = loop
        controller?.repeatMode = if (loop) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
    }

    fun toggleSurah(
        surahNumber: Int,
        reciterId: String = "afs",
        surahName: String = "",
        reciterName: String = ""
    ) {
        if (_playingSurah.value == surahNumber && _playingReciterId.value == reciterId) {
            stop()
            return
        }
        playSurah(
            surahNumber = surahNumber,
            reciterId = reciterId,
            surahName = surahName,
            reciterName = reciterName,
            startPositionMs = 0L
        )
    }

    fun playSurah(
        surahNumber: Int,
        reciterId: String,
        surahName: String,
        reciterName: String,
        startPositionMs: Long = 0L
    ) {
        val localFile = getDownloadedFile(surahNumber, reciterId)
        val mediaUri: Uri = when {
            localFile.exists() && localFile.length() > 8192L -> Uri.fromFile(localFile)
            hasBundledAudio(surahNumber) -> Uri.parse("asset:///${String.format("audio/%03d.mp3", surahNumber)}")
            else -> return
        }

        val resolvedSurah = surahName.ifBlank { "سورة $surahNumber" }
        val resolvedReciter = reciterName.ifBlank {
            OnlineReciterCatalog.findById(context, reciterId)?.nameAr ?: "قرآني"
        }
        val mediaItem = MediaItem.Builder()
            .setUri(mediaUri)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(resolvedSurah)
                    .setArtist(resolvedReciter)
                    .setDisplayTitle(resolvedSurah)
                    .build()
            )
            .build()

        pendingSeekMs = startPositionMs.coerceAtLeast(0L)
        _playingSurah.value = surahNumber
        _playingReciterId.value = reciterId
        _isPaused.value = false
        _playbackPositionMs.value = pendingSeekMs

        ensureController { ctrl ->
            ctrl.setMediaItem(mediaItem)
            ctrl.playbackParameters = PlaybackParameters(_playbackSpeed.value)
            ctrl.repeatMode = if (_isLooping.value) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
            ctrl.prepare()
            ctrl.playWhenReady = true
            startPositionPolling()
        }
    }

    fun switchReciter(newReciterId: String, surahName: String, reciterName: String) {
        val surah = _playingSurah.value ?: return
        val currentPos = _playbackPositionMs.value.coerceAtLeast(0L)
        playSurah(
            surahNumber = surah,
            reciterId = newReciterId,
            surahName = surahName,
            reciterName = reciterName,
            startPositionMs = currentPos
        )
    }

    fun togglePauseResume() {
        val ctrl = controller ?: return
        if (ctrl.isPlaying) {
            ctrl.pause()
            _isPaused.value = true
        } else {
            ctrl.play()
            _isPaused.value = false
        }
    }

    fun seekTo(positionMs: Long) {
        val ctrl = controller ?: return
        val dur = ctrl.duration.coerceAtLeast(0L)
        val target = if (dur > 0L) positionMs.coerceIn(0L, dur) else positionMs.coerceAtLeast(0L)
        ctrl.seekTo(target)
        _playbackPositionMs.value = target
    }

    fun seekBy(deltaMs: Long) {
        val ctrl = controller ?: return
        seekTo(ctrl.currentPosition + deltaMs)
    }

    private fun startPositionPolling() {
        positionPollJob?.cancel()
        positionPollJob = scope.launch {
            while (isActive && _playingSurah.value != null) {
                controller?.let { ctrl ->
                    val dur = ctrl.duration.coerceAtLeast(0L)
                    val pos = ctrl.currentPosition.coerceAtLeast(0L)
                    if (dur > 0L) _playbackDurationMs.value = dur
                    _playbackPositionMs.value = pos
                }
                delay(250L)
            }
        }
    }

    fun stop() {
        positionPollJob?.cancel()
        positionPollJob = null
        pendingSeekMs = 0L
        runCatching {
            controller?.stop()
            controller?.clearMediaItems()
        }
        _playingSurah.value = null
        _isPaused.value = false
        _playbackPositionMs.value = 0L
        _playbackDurationMs.value = 0L
    }

    fun release() {
        stop()
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        controller = null
    }
}
