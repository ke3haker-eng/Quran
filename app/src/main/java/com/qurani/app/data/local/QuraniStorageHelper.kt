package com.qurani.app.data.local

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Centralized user-visible Downloads storage organizer for Qurani:
 * - Download/Qurani/Audio   (recitation .m4a recordings)
 * - Download/Qurani/Images  (extracted ayah & range cards .png)
 * - Download/Qurani/Reports (session accuracy report cards .png)
 * - Download/Qurani/Videos  (reserved for exported recitation videos .mp4)
 */
object QuraniStorageHelper {
    const val ROOT_NAME = "Qurani"
    const val SUBDIR_AUDIO = "Audio"
    const val SUBDIR_IMAGES = "Images"
    const val SUBDIR_REPORTS = "Reports"
    const val SUBDIR_VIDEOS = "Videos"

    fun timestamp(): String {
        return SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
    }

    fun uniqueAyahImageName(surahNumber: Int, startAyah: Int, endAyah: Int = startAyah): String {
        val s = String.format(Locale.US, "%03d", surahNumber)
        val a1 = String.format(Locale.US, "%03d", startAyah)
        val a2 = String.format(Locale.US, "%03d", endAyah)
        val ts = timestamp()
        return if (startAyah == endAyah) {
            "Qurani_S${s}_A${a1}_${ts}.png"
        } else {
            "Qurani_S${s}_A${a1}-${a2}_${ts}.png"
        }
    }

    fun uniqueReportImageName(): String = "Qurani_Report_${timestamp()}.png"

    fun uniqueAudioName(prefix: String = "Rec"): String = "Qurani_${prefix}_${timestamp()}.m4a"

    fun relativePathFor(subDir: String): String =
        "${Environment.DIRECTORY_DOWNLOADS}/$ROOT_NAME/$subDir"

    fun copyFileToDownloads(
        context: Context,
        sourceFile: File,
        subDir: String,
        displayName: String,
        mimeType: String
    ): Boolean {
        if (!sourceFile.exists() || sourceFile.length() == 0L) return false
        return runCatching {
            val bytes = FileInputStream(sourceFile).use { it.readBytes() }
            saveBytesToDownloads(context, subDir, displayName, mimeType, bytes)
        }.getOrDefault(false)
    }

    fun saveBytesToDownloads(
        context: Context,
        subDir: String,
        displayName: String,
        mimeType: String,
        bytes: ByteArray
    ): Boolean {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val resolver = context.contentResolver
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, displayName)
                    put(MediaStore.Downloads.MIME_TYPE, mimeType)
                    put(MediaStore.Downloads.RELATIVE_PATH, relativePathFor(subDir))
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return false
                resolver.openOutputStream(uri)?.use { out ->
                    out.write(bytes)
                    out.flush()
                }
                values.clear()
                values.put(MediaStore.Downloads.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                true
            } else {
                @Suppress("DEPRECATION")
                val root = File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                    "$ROOT_NAME/$subDir"
                ).apply { mkdirs() }
                val dest = File(root, displayName)
                FileOutputStream(dest).use { out ->
                    out.write(bytes)
                    out.flush()
                }
                true
            }
        }.getOrDefault(false)
    }

    fun ensureFolderStructure(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            listOf(SUBDIR_AUDIO, SUBDIR_IMAGES, SUBDIR_REPORTS, SUBDIR_VIDEOS).forEach { sub ->
                @Suppress("DEPRECATION")
                runCatching {
                    File(
                        Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                        "$ROOT_NAME/$sub"
                    ).mkdirs()
                }
            }
        }
    }

    fun countFilesInSubDir(context: Context, subDir: String): Int {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val targetRel = "${relativePathFor(subDir)}/"
                val projection = arrayOf(MediaStore.Downloads._ID)
                val selection = "${MediaStore.Downloads.RELATIVE_PATH} LIKE ?"
                val args = arrayOf("$targetRel%")
                context.contentResolver.query(
                    MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                    projection,
                    selection,
                    args,
                    null
                )?.use { cursor -> cursor.count } ?: 0
            } else {
                @Suppress("DEPRECATION")
                val dir = File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                    "$ROOT_NAME/$subDir"
                )
                if (dir.exists()) dir.listFiles()?.count { it.isFile } ?: 0 else 0
            }
        }.getOrDefault(0)
    }
}
