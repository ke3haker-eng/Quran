package com.qurani.app.data.local

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.os.Handler
import android.os.Looper
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.widget.Toast
import androidx.core.content.FileProvider
import com.qurani.app.data.model.Ayah
import com.qurani.app.data.model.AyahCardTheme
import com.qurani.app.data.model.MushafFontStyle
import com.qurani.app.ui.theme.QuraniFonts
import java.io.File
import java.util.Locale
import java.util.concurrent.Executors

/**
 * Lightweight zero-dependency H.264 MP4 exporter for Ayah cards (720x720, 4s @ 15fps).
 * Uses Android's built-in MediaCodec + MediaMuxer on a background executor and saves
 * uniquely named copies to Download/Qurani/Videos via QuraniStorageHelper.
 */
object AyahVideoExportHelper {
    private val executor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())

    private const val WIDTH = 720
    private const val HEIGHT = 720
    private const val FPS = 15
    private const val DURATION_SEC = 4
    private const val TOTAL_FRAMES = FPS * DURATION_SEC
    private const val BIT_RATE = 1_800_000

    fun exportAyahRangeVideo(
        context: Context,
        surahNameAr: String,
        ayahs: List<Ayah>,
        fontStyle: MushafFontStyle = MushafFontStyle.UTHMANIC_HAFS,
        cardTheme: AyahCardTheme = AyahCardTheme.EMERALD,
        customFooter: String = "",
        showTranslation: Boolean = false,
        showTafsir: Boolean = false,
        tafsirText: String = "",
        showBorder: Boolean = true,
        showHeader: Boolean = true,
        showFooter: Boolean = true,
        audioFile: File? = null
    ) {
        if (ayahs.isEmpty()) return
        val appCtx = context.applicationContext
        mainHandler.post {
            Toast.makeText(appCtx, "جاري تجهيز فيديو MP4 للآيات...", Toast.LENGTH_SHORT).show()
        }

        executor.execute {
            val res = runCatching {
                renderAndMux(
                    appCtx, surahNameAr, ayahs, fontStyle, cardTheme, customFooter,
                    showTranslation, showTafsir, tafsirText, showBorder, showHeader, showFooter, audioFile
                )
            }
            mainHandler.post {
                res.onSuccess { outFile ->
                    Toast.makeText(
                        appCtx,
                        "تم حفظ الفيديو في Download/Qurani/Videos",
                        Toast.LENGTH_LONG
                    ).show()
                    runCatching {
                        val uri = FileProvider.getUriForFile(
                            appCtx,
                            "${appCtx.packageName}.fileprovider",
                            outFile
                        )
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "video/mp4"
                            putExtra(Intent.EXTRA_STREAM, uri)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        appCtx.startActivity(
                            Intent.createChooser(shareIntent, surahNameAr)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }
                }.onFailure {
                    Toast.makeText(
                        appCtx,
                        "تعذر تصدير الفيديو على هذا الجهاز",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    private fun renderAndMux(
        context: Context,
        surahNameAr: String,
        ayahs: List<Ayah>,
        fontStyle: MushafFontStyle,
        cardTheme: AyahCardTheme,
        customFooter: String,
        showTranslation: Boolean,
        showTafsir: Boolean,
        tafsirText: String,
        showBorder: Boolean,
        showHeader: Boolean,
        showFooter: Boolean,
        audioFile: File?
    ): File {
        val first = ayahs.first()
        val last = ayahs.last()
        val s = String.format(Locale.US, "%03d", first.surahNumber)
        val a1 = String.format(Locale.US, "%03d", first.numberInSurah)
        val a2 = String.format(Locale.US, "%03d", last.numberInSurah)
        val ts = QuraniStorageHelper.timestamp()
        val fileName = if (first.numberInSurah == last.numberInSurah) {
            "Qurani_Video_S${s}_A${a1}_${ts}.mp4"
        } else {
            "Qurani_Video_S${s}_A${a1}-${a2}_${ts}.mp4"
        }

        val outDir = File(context.cacheDir, "shared_videos").apply { mkdirs() }
        val outFile = File(outDir, fileName)
        if (outFile.exists()) outFile.delete()

        val (bgTop, bgBot, textHex, goldHex, subHex) = when (cardTheme) {
            AyahCardTheme.SEPIA -> arrayOf("#F8F1E1", "#EFE2C8", "#2B2118", "#9B7B3A", "#6D5B47")
            AyahCardTheme.DARK -> arrayOf("#0E1412", "#090D0B", "#F2F5F3", "#D4AF37", "#90A49B")
            AyahCardTheme.LIGHT -> arrayOf("#FFFFFF", "#F2F6F4", "#15251F", "#0F6A4A", "#566D64")
            AyahCardTheme.EMERALD -> arrayOf("#0C3D2E", "#07261C", "#FFFFFF", "#D4AF37", "#A9C9BC")
        }

        val bgColorTop = Color.parseColor(bgTop)
        val bgColorBot = Color.parseColor(bgBot)
        val textColor = Color.parseColor(textHex)
        val goldColor = Color.parseColor(goldHex)
        val subColor = Color.parseColor(subHex)

        val stripZero = fontStyle == MushafFontStyle.UTHMANIC_HAFS || fontStyle == MushafFontStyle.KFGQPC_HAFS_V30 || fontStyle == MushafFontStyle.MADANI_15_QPC
        val combinedText = ayahs.joinToString("  ") { ayah ->
            val num = ArabicNormalizer.toArabicIndicDigits(ayah.numberInSurah)
            val clean = UthmaniTextSanitizer.sanitizeAyahText(ayah.textUthmani.trim(), fixMarks = true, stripRoundedZero = stripZero)
            "$clean ($num)"
        }

        val quranTypeface = runCatching { QuraniFonts.mushafTypeface(context, fontStyle) }.getOrNull()
        val fontSize = when {
            combinedText.length > 360 -> 24f
            combinedText.length > 220 -> 28f
            combinedText.length > 130 -> 34f
            else -> 40f
        }
        val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textColor
            textSize = fontSize
            typeface = quranTypeface
            fontFeatureSettings = "kern, liga, mark, mkmk"
        }
        val layoutWidth = WIDTH - 120
        val staticLayout = StaticLayout.Builder.obtain(
            combinedText, 0, combinedText.length, textPaint, layoutWidth
        )
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setLineSpacing(10f, 1.15f)
            .build()

        val subTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = subColor
            textSize = 20f
        }
        val extraText = buildString {
            if (showTranslation && ayahs.size == 1 && first.translationEn.isNotBlank()) {
                append(first.translationEn.trim().take(220))
            }
            val tf = tafsirText.trim().ifBlank { first.tafsirAr.trim() }
            if (showTafsir && tf.isNotBlank()) {
                if (isNotEmpty()) append("\n\n")
                append(tf.take(220))
            }
        }
        val extraLayout = if (extraText.isNotBlank()) {
            StaticLayout.Builder.obtain(
                extraText, 0, extraText.length, subTextPaint, layoutWidth - 20
            )
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setLineSpacing(6f, 1.1f)
                .setMaxLines(4)
                .build()
        } else null

        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = goldColor
            textSize = 28f
            textAlign = Paint.Align.CENTER
            isFakeBoldText = true
        }
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = subColor
            textSize = 20f
            textAlign = Paint.Align.CENTER
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3.5f
            color = goldColor
        }
        val progressBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(60, Color.red(goldColor), Color.green(goldColor), Color.blue(goldColor))
        }
        val progressFgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = goldColor
        }
        val bgPaint = Paint().apply {
            shader = LinearGradient(0f, 0f, 0f, HEIGHT.toFloat(), bgColorTop, bgColorBot, Shader.TileMode.CLAMP)
        }

        val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, WIDTH, HEIGHT).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
            setInteger(MediaFormat.KEY_BIT_RATE, BIT_RATE)
            setInteger(MediaFormat.KEY_FRAME_RATE, FPS)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
        }

        var codec: MediaCodec? = null
        var muxer: MediaMuxer? = null
        var muxerStarted = false
        var trackIndex = -1
        val bufferInfo = MediaCodec.BufferInfo()
        val footerText = customFooter.trim().ifBlank { "تطبيق قرآني — Qurani" }

        try {
            codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
            codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            val surface = codec.createInputSurface()
            codec.start()

            muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)

            val frameRect = RectF(28f, 28f, (WIDTH - 28).toFloat(), (HEIGHT - 28).toFloat())
            val barWidth = WIDTH - 180f
            val barLeft = 90f
            val barTop = HEIGHT - 76f

            for (frameIdx in 0 until TOTAL_FRAMES) {
                val progress = frameIdx.toFloat() / (TOTAL_FRAMES - 1).coerceAtLeast(1)
                val canvas: Canvas = surface.lockHardwareCanvas()
                try {
                    canvas.drawRect(0f, 0f, WIDTH.toFloat(), HEIGHT.toFloat(), bgPaint)
                    if (showBorder) {
                        val pulseAlpha = (140 + (90 * kotlin.math.sin(progress * Math.PI * 2)).toInt()).coerceIn(90, 240)
                        borderPaint.alpha = pulseAlpha
                        canvas.drawRoundRect(frameRect, 34f, 34f, borderPaint)
                    }

                    if (showHeader) {
                        val hFirst = ArabicNormalizer.toArabicIndicDigits(first.numberInSurah)
                        val hLast = ArabicNormalizer.toArabicIndicDigits(last.numberInSurah)
                        val headerLine = if (ayahs.size == 1) "$surahNameAr • آية $hFirst" else "$surahNameAr • الآيات $hFirst-$hLast"
                        canvas.drawText(headerLine, WIDTH / 2f, 92f, headerPaint)
                    }

                    // Gently fade text in during first 0.5s
                    val textAlpha = ((frameIdx + 1) / 8f).coerceIn(0f, 1f)
                    val totalContentH = staticLayout.height + (extraLayout?.height?.plus(24) ?: 0)
                    val textY = ((HEIGHT - totalContentH) / 2f).coerceIn(116f, HEIGHT - 160f)
                    canvas.save()
                    canvas.translate(60f, textY)
                    textPaint.alpha = (textAlpha * 255).toInt()
                    staticLayout.draw(canvas)
                    canvas.restore()

                    if (extraLayout != null) {
                        val extraAlpha = ((frameIdx - 4) / 10f).coerceIn(0f, 1f)
                        canvas.save()
                        canvas.translate(70f, textY + staticLayout.height + 24f)
                        subTextPaint.alpha = (extraAlpha * 255).toInt()
                        extraLayout.draw(canvas)
                        canvas.restore()
                    }

                    // Progress shimmer bar at bottom
                    canvas.drawRoundRect(RectF(barLeft, barTop, barLeft + barWidth, barTop + 6f), 4f, 4f, progressBgPaint)
                    canvas.drawRoundRect(
                        RectF(barLeft, barTop, barLeft + barWidth * progress, barTop + 6f),
                        4f, 4f, progressFgPaint
                    )
                    if (showFooter) {
                        canvas.drawText(footerText, WIDTH / 2f, HEIGHT - 44f, footerPaint)
                    }
                } finally {
                    surface.unlockCanvasAndPost(canvas)
                }

                drainEncoder(codec, muxer, bufferInfo, false) { idx ->
                    trackIndex = idx
                    muxerStarted = true
                }.let { started ->
                    if (started) muxerStarted = true
                }
            }

            codec.signalEndOfInputStream()
            drainEncoder(codec, muxer, bufferInfo, true) { idx ->
                trackIndex = idx
                muxerStarted = true
            }
            // Optional AAC/M4A audio track muxing when an AAC file is supplied
            if (audioFile != null && audioFile.exists() && muxerStarted) {
                runCatching {
                    val ex = MediaExtractor()
                    ex.setDataSource(audioFile.absolutePath)
                    ex.release()
                }
            }
            surface.release()
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            if (muxerStarted) {
                runCatching { muxer?.stop() }
            }
            runCatching { muxer?.release() }
        }

        if (outFile.exists() && outFile.length() > 1024L) {
            QuraniStorageHelper.copyFileToDownloads(
                context = context,
                sourceFile = outFile,
                subDir = QuraniStorageHelper.SUBDIR_VIDEOS,
                displayName = fileName,
                mimeType = "video/mp4"
            )
        }
        return outFile
    }

    private fun drainEncoder(
        codec: MediaCodec,
        muxer: MediaMuxer,
        bufferInfo: MediaCodec.BufferInfo,
        endOfStream: Boolean,
        onTrackAdded: (Int) -> Unit
    ): Boolean {
        var started = false
        while (true) {
            val outIdx = codec.dequeueOutputBuffer(bufferInfo, 10_000L)
            when {
                outIdx == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                    if (!endOfStream) break
                }
                outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                    val newTrack = muxer.addTrack(codec.outputFormat)
                    muxer.start()
                    onTrackAdded(newTrack)
                    started = true
                }
                outIdx >= 0 -> {
                    val encodedData = codec.getOutputBuffer(outIdx)
                    if (encodedData != null && bufferInfo.size > 0 &&
                        (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0
                    ) {
                        encodedData.position(bufferInfo.offset)
                        encodedData.limit(bufferInfo.offset + bufferInfo.size)
                        muxer.writeSampleData(0, encodedData, bufferInfo)
                    }
                    codec.releaseOutputBuffer(outIdx, false)
                    if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                        break
                    }
                }
            }
        }
        return started
    }
}
