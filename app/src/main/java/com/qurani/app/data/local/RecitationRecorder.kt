package com.qurani.app.data.local

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class RecordedMistakeStamp(
    val offsetMs: Long,
    val surahNumber: Int,
    val ayahNumber: Int,
    val expectedWord: String,
    val spokenWord: String
)

data class SavedRecordingMeta(
    val fileName: String,
    val createdAtMs: Long,
    val durationMs: Long,
    val title: String,
    val starred: Boolean,
    val mistakes: List<RecordedMistakeStamp>
)

/**
 * Lightweight hardware-accelerated AAC/M4A recorder for Hifz recitation sessions.
 * Mono 44.1 kHz @ 64 kbps (~28 MB per hour, near-zero CPU/battery overhead).
 */
class RecitationRecorder(private val context: Context) {

    private var recorder: MediaRecorder? = null
    private var currentFile: File? = null
    private var startedAtMs: Long = 0L
    private val stamps = mutableListOf<RecordedMistakeStamp>()

    private fun recordingsDir(): File {
        return File(context.filesDir, "recordings").apply { mkdirs() }
    }

    fun isRecording(): Boolean = recorder != null

    fun currentElapsedMs(): Long {
        return if (startedAtMs > 0L && recorder != null) {
            (System.currentTimeMillis() - startedAtMs).coerceAtLeast(0L)
        } else 0L
    }

    fun maxAmplitude(): Int {
        return runCatching { recorder?.maxAmplitude ?: 0 }.getOrDefault(0)
    }

    fun addMistakeStamp(surahNumber: Int, ayahNumber: Int, expectedWord: String, spokenWord: String) {
        if (recorder == null) return
        stamps.add(
            RecordedMistakeStamp(
                offsetMs = currentElapsedMs(),
                surahNumber = surahNumber,
                ayahNumber = ayahNumber,
                expectedWord = expectedWord,
                spokenWord = spokenWord
            )
        )
    }

    fun startRecording(sessionLabel: String): Boolean {
        stopAndSave(sessionLabel)
        return runCatching {
            val dir = recordingsDir()
            val outFile = File(dir, "rec_${System.currentTimeMillis()}.m4a")
            val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            mr.setAudioSource(MediaRecorder.AudioSource.MIC)
            mr.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            mr.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            mr.setAudioChannels(1)
            mr.setAudioSamplingRate(44100)
            mr.setAudioEncodingBitRate(64000)
            mr.setOutputFile(outFile.absolutePath)
            mr.prepare()
            mr.start()
            recorder = mr
            currentFile = outFile
            startedAtMs = System.currentTimeMillis()
            stamps.clear()
            true
        }.getOrDefault(false)
    }

    fun stopAndSave(title: String = "جلسة تسميع"): SavedRecordingMeta? {
        val mr = recorder ?: return null
        val file = currentFile ?: return null
        val durationMs = currentElapsedMs()
        recorder = null
        currentFile = null
        startedAtMs = 0L

        runCatching {
            mr.stop()
        }
        runCatching {
            mr.release()
        }

        if (!file.exists() || file.length() < 1024L) {
            runCatching { file.delete() }
            stamps.clear()
            return null
        }

        val meta = SavedRecordingMeta(
            fileName = file.name,
            createdAtMs = System.currentTimeMillis(),
            durationMs = durationMs,
            title = title,
            starred = false,
            mistakes = stamps.toList()
        )
        stamps.clear()
        saveMeta(meta)
        runCatching {
            val safeLabel = title.replace(Regex("[^a-zA-Z0-9\u0600-\u06FF_-]"), "_").take(24).ifBlank { "Rec" }
            val exportName = QuraniStorageHelper.uniqueAudioName(safeLabel)
            QuraniStorageHelper.copyFileToDownloads(
                context = context,
                sourceFile = file,
                subDir = QuraniStorageHelper.SUBDIR_AUDIO,
                displayName = exportName,
                mimeType = "audio/mp4"
            )
        }
        return meta
    }

    fun pruneOldRecordings(maxAgeDays: Int) {
        if (maxAgeDays <= 0) return
        val cutoff = System.currentTimeMillis() - (maxAgeDays * 86_400_000L)
        val dir = recordingsDir()
        val files = dir.listFiles() ?: return
        for (f in files) {
            if (!f.name.endsWith(".m4a")) continue
            val meta = loadMeta(f.name)
            if (meta?.starred == true) continue
            if (f.lastModified() < cutoff) {
                runCatching { f.delete() }
                runCatching { File(dir, "${f.name}.json").delete() }
            }
        }
    }

    fun listRecordings(): List<SavedRecordingMeta> {
        val dir = recordingsDir()
        val files = dir.listFiles() ?: return emptyList()
        return files
            .filter { it.name.endsWith(".m4a") && it.exists() }
            .mapNotNull { f ->
                loadMeta(f.name) ?: SavedRecordingMeta(
                    fileName = f.name,
                    createdAtMs = f.lastModified(),
                    durationMs = 0L,
                    title = "جلسة تسميع",
                    starred = false,
                    mistakes = emptyList()
                )
            }
            .sortedByDescending { it.createdAtMs }
    }

    fun getRecordingFile(fileName: String): File = File(recordingsDir(), fileName)

    fun toggleStar(fileName: String) {
        val meta = loadMeta(fileName) ?: return
        saveMeta(meta.copy(starred = !meta.starred))
    }

    fun deleteRecording(fileName: String) {
        val dir = recordingsDir()
        runCatching { File(dir, fileName).delete() }
        runCatching { File(dir, "$fileName.json").delete() }
    }

    private fun saveMeta(meta: SavedRecordingMeta) {
        val json = JSONObject().apply {
            put("fileName", meta.fileName)
            put("createdAtMs", meta.createdAtMs)
            put("durationMs", meta.durationMs)
            put("title", meta.title)
            put("starred", meta.starred)
            val arr = JSONArray()
            meta.mistakes.forEach { m ->
                arr.put(
                    JSONObject().apply {
                        put("offsetMs", m.offsetMs)
                        put("surahNumber", m.surahNumber)
                        put("ayahNumber", m.ayahNumber)
                        put("expectedWord", m.expectedWord)
                        put("spokenWord", m.spokenWord)
                    }
                )
            }
            put("mistakes", arr)
        }
        runCatching {
            File(recordingsDir(), "${meta.fileName}.json").writeText(json.toString())
        }
    }

    private fun loadMeta(fileName: String): SavedRecordingMeta? {
        val f = File(recordingsDir(), "$fileName.json")
        if (!f.exists()) return null
        return runCatching {
            val o = JSONObject(f.readText())
            val arr = o.optJSONArray("mistakes") ?: JSONArray()
            val list = buildList {
                for (i in 0 until arr.length()) {
                    val m = arr.getJSONObject(i)
                    add(
                        RecordedMistakeStamp(
                            offsetMs = m.optLong("offsetMs", 0L),
                            surahNumber = m.optInt("surahNumber", 1),
                            ayahNumber = m.optInt("ayahNumber", 1),
                            expectedWord = m.optString("expectedWord", ""),
                            spokenWord = m.optString("spokenWord", "")
                        )
                    )
                }
            }
            SavedRecordingMeta(
                fileName = o.optString("fileName", fileName),
                createdAtMs = o.optLong("createdAtMs", 0L),
                durationMs = o.optLong("durationMs", 0L),
                title = o.optString("title", "جلسة تسميع"),
                starred = o.optBoolean("starred", false),
                mistakes = list
            )
        }.getOrNull()
    }
}
