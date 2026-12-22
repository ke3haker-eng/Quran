package com.qurani.app.data.local

import android.content.Context
import android.content.Intent
import android.widget.Toast
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.qurani.app.data.model.Ayah
import com.qurani.app.data.model.AyahCardTheme
import com.qurani.app.data.model.MushafFontStyle
import com.qurani.app.ui.theme.QuraniFonts
import java.io.File
import java.io.FileOutputStream

object AyahShareHelper {

    fun shareAyahCard(
        context: Context,
        ayah: Ayah,
        surahNameAr: String,
        fontStyle: MushafFontStyle,
        isDark: Boolean
    ) {
        shareAyahRangeCard(
            context = context,
            ayahs = listOf(ayah),
            surahNameAr = surahNameAr,
            fontStyle = fontStyle,
            isDark = isDark
        )
    }

    fun shareAyahRangeCard(
        context: Context,
        ayahs: List<Ayah>,
        surahNameAr: String,
        fontStyle: MushafFontStyle,
        isDark: Boolean,
        cardTheme: AyahCardTheme = if (isDark) AyahCardTheme.DARK else AyahCardTheme.SEPIA,
        customFooter: String = "",
        showTranslation: Boolean = false,
        showTafsir: Boolean = false,
        tafsirText: String = "",
        showBorder: Boolean = true,
        showHeader: Boolean = true,
        showFooter: Boolean = true
    ) {
        if (ayahs.isEmpty()) return
        val sorted = ayahs.sortedBy { it.numberInSurah }
        val first = sorted.first()
        val last = sorted.last()
        val isSingle = sorted.size == 1

        val width = 1080
        val padding = 88
        val contentWidth = width - padding * 2

        val bgColor = when (cardTheme) {
            AyahCardTheme.DARK -> Color.parseColor("#0D1519")
            AyahCardTheme.EMERALD -> Color.parseColor("#062319")
            AyahCardTheme.LIGHT -> Color.parseColor("#F3F4F6")
            AyahCardTheme.SEPIA -> Color.parseColor("#F5ECD8")
        }
        val cardColor = when (cardTheme) {
            AyahCardTheme.DARK -> Color.parseColor("#162126")
            AyahCardTheme.EMERALD -> Color.parseColor("#0D3B2C")
            AyahCardTheme.LIGHT -> Color.parseColor("#FFFFFF")
            AyahCardTheme.SEPIA -> Color.parseColor("#FAF6EC")
        }
        val textColor = when (cardTheme) {
            AyahCardTheme.DARK, AyahCardTheme.EMERALD -> Color.parseColor("#F8FAFC")
            AyahCardTheme.LIGHT, AyahCardTheme.SEPIA -> Color.parseColor("#141518")
        }
        val accentColor = when (cardTheme) {
            AyahCardTheme.EMERALD -> Color.parseColor("#E0B85A")
            AyahCardTheme.LIGHT -> Color.parseColor("#0E8A5F")
            else -> Color.parseColor("#C59B38")
        }
        val secondaryColor = when (cardTheme) {
            AyahCardTheme.DARK -> Color.parseColor("#A0AAB4")
            AyahCardTheme.EMERALD -> Color.parseColor("#B5DDD0")
            AyahCardTheme.LIGHT -> Color.parseColor("#5B636E")
            AyahCardTheme.SEPIA -> Color.parseColor("#6B707B")
        }

        val mushafTf = QuraniFonts.mushafTypeface(context, fontStyle)
        val firstNumAr = ArabicNormalizer.toArabicIndicDigits(first.numberInSurah)
        val lastNumAr = ArabicNormalizer.toArabicIndicDigits(last.numberInSurah)

        // Build clean combined passage text (no ornate bracket glyphs that render as vertical [ ] in Hafs/KFGQPC fonts)
        val stripZero = fontStyle == MushafFontStyle.UTHMANIC_HAFS || fontStyle == MushafFontStyle.KFGQPC_HAFS_V30 || fontStyle == MushafFontStyle.MADANI_15_QPC
        val combinedText = if (isSingle) {
            UthmaniTextSanitizer.sanitizeAyahText(first.textUthmani.trim(), fixMarks = true, stripRoundedZero = stripZero)
        } else {
            sorted.joinToString("  ") { a ->
                val num = ArabicNormalizer.toArabicIndicDigits(a.numberInSurah)
                val clean = UthmaniTextSanitizer.sanitizeAyahText(a.textUthmani.trim(), fixMarks = true, stripRoundedZero = stripZero)
                "$clean ($num)"
            }
        }

        // Auto-scale Arabic font size cleanly by total length & ayah count
        val totalLen = combinedText.length
        val autoTextSize = when {
            isSingle && totalLen <= 75 -> 58f
            isSingle && totalLen <= 140 -> 52f
            totalLen <= 180 -> 48f
            totalLen <= 320 -> 42f
            totalLen <= 520 -> 36f
            totalLen <= 820 -> 32f
            totalLen <= 1200 -> 28f
            else -> 25f
        }
        val lineMult = if (autoTextSize >= 44f) 1.38f else 1.34f
        val lineExtra = if (autoTextSize >= 44f) 16f else 12f

        val ayahPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textColor
            textSize = autoTextSize
            typeface = mushafTf
            fontFeatureSettings = "kern, liga, mark, mkmk"
        }

        val ayahLayout = StaticLayout.Builder.obtain(
            combinedText, 0, combinedText.length, ayahPaint, contentWidth - 44
        )
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setLineSpacing(lineExtra, lineMult)
            .build()

        val translationPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = secondaryColor
            textSize = if (isSingle) 30f else 24f
        }
        val translationLayout = if (showTranslation && isSingle && first.translationEn.isNotBlank()) {
            StaticLayout.Builder.obtain(
                first.translationEn, 0, first.translationEn.length, translationPaint, contentWidth - 56
            )
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setLineSpacing(8f, 1.28f)
                .build()
        } else null

        val tafsirPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = secondaryColor
            textSize = 26f
            typeface = mushafTf
        }
        val cleanTafsir = tafsirText.trim()
        val tafsirLayout = if (showTafsir && cleanTafsir.isNotBlank()) {
            StaticLayout.Builder.obtain(
                cleanTafsir, 0, cleanTafsir.length, tafsirPaint, contentWidth - 56
            )
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setLineSpacing(10f, 1.32f)
                .build()
        } else null

        val headerAreaH = if (showHeader) 152f else 64f
        val footerAreaH = if (showFooter) 130f else 64f
        val transGap = if (translationLayout != null) 42f else 0f
        val transH = translationLayout?.height?.toFloat() ?: 0f
        val tafsirGap = if (tafsirLayout != null) 38f else 0f
        val tafsirH = tafsirLayout?.height?.toFloat() ?: 0f
        val blockH = ayahLayout.height.toFloat() + transGap + transH + tafsirGap + tafsirH

        val totalHeight = (headerAreaH + blockH + footerAreaH + padding * 2).toInt().coerceIn(820, 2400)

        val bitmap = Bitmap.createBitmap(width, totalHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(bgColor)

        val cardRect = RectF(44f, 44f, (width - 44).toFloat(), (totalHeight - 44).toFloat())
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cardColor }
        canvas.drawRoundRect(cardRect, 40f, 40f, cardPaint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        if (showBorder) canvas.drawRoundRect(cardRect, 40f, 40f, borderPaint)

        val headerTitle = if (isSingle) {
            "$surahNameAr  •  آية $firstNumAr"
        } else {
            "$surahNameAr  •  الآيات $firstNumAr - $lastNumAr"
        }
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            textSize = 36f
            textAlign = Paint.Align.CENTER
            typeface = mushafTf
        }
        if (showHeader) canvas.drawText(headerTitle, width / 2f, 136f, headerPaint)

        val availTop = 44f + headerAreaH
        val availBot = totalHeight - 44f - footerAreaH
        val startY = availTop + ((availBot - availTop) - blockH) / 2f

        canvas.save()
        canvas.translate((padding + 22).toFloat(), startY)
        ayahLayout.draw(canvas)
        canvas.restore()

        var nextY = startY + ayahLayout.height
        if (translationLayout != null) {
            nextY += transGap
            canvas.save()
            canvas.translate((padding + 28).toFloat(), nextY)
            translationLayout.draw(canvas)
            canvas.restore()
            nextY += transH
        }
        if (tafsirLayout != null) {
            nextY += tafsirGap
            canvas.save()
            canvas.translate((padding + 28).toFloat(), nextY)
            tafsirLayout.draw(canvas)
            canvas.restore()
        }

        if (showFooter) {
            val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = secondaryColor
                textSize = 26f
                textAlign = Paint.Align.CENTER
            }
            val footerText = customFooter.trim().ifBlank { "تطبيق قرآني — Qurani" }
            canvas.drawText(footerText, width / 2f, (totalHeight - 86).toFloat(), footerPaint)
        }

        val outDir = File(context.cacheDir, "shared_ayahs").apply { mkdirs() }
        val fileName = QuraniStorageHelper.uniqueAyahImageName(
            surahNumber = first.surahNumber,
            startAyah = first.numberInSurah,
            endAyah = last.numberInSurah
        )
        val outFile = File(outDir, fileName)
        FileOutputStream(outFile).use { fos ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 95, fos)
        }
        bitmap.recycle()
        val savedPublic = QuraniStorageHelper.copyFileToDownloads(
            context = context,
            sourceFile = outFile,
            subDir = QuraniStorageHelper.SUBDIR_IMAGES,
            displayName = fileName,
            mimeType = "image/png"
        )
        if (savedPublic) {
            Toast.makeText(context, "تم حفظ الصورة في Download/Qurani/Images", Toast.LENGTH_SHORT).show()
        }

        val shareRef = if (isSingle) "[$surahNameAr: $firstNumAr]" else "[$surahNameAr: $firstNumAr-$lastNumAr]"
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, "$combinedText\n$shareRef")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, surahNameAr).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
