package com.qurani.app.voice

import android.content.Context
import android.media.MediaPlayer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class OfflineAudioPlayer(private val context: Context) {
    private var mediaPlayer: MediaPlayer? = null

    private val _playingSurah = MutableStateFlow<Int?>(null)
    val playingSurah: StateFlow<Int?> = _playingSurah.asStateFlow()

    fun hasOfflineAudio(surahNumber: Int): Boolean {
        val filename = String.format("audio/%03d.mp3", surahNumber)
        return runCatching {
            context.assets.openFd(filename).use { true }
        }.getOrDefault(false)
    }

    fun toggleSurah(surahNumber: Int) {
        if (_playingSurah.value == surahNumber) {
            stop()
            return
        }
        stop()
        val filename = String.format("audio/%03d.mp3", surahNumber)
        runCatching {
            val afd = context.assets.openFd(filename)
            mediaPlayer = MediaPlayer().apply {
                setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                afd.close()
                setOnCompletionListener {
                    _playingSurah.value = null
                }
                prepare()
                start()
            }
            _playingSurah.value = surahNumber
        }
    }

    fun stop() {
        runCatching {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        }
        mediaPlayer = null
        _playingSurah.value = null
    }
}
