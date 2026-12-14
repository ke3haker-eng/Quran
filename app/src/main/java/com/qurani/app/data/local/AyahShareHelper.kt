package com.qurani.app.data.local

import android.content.Context
import android.content.Intent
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
        val width = 1080
        val padding = 88
        val contentWidth = width - padding * 2

        val bgColor = if (isDark) Color.parseColor("#16181D") else Color.parseColor("#F5ECD8")
        val cardColor = if (isDark) Color.parseColor("#20232A") else Color.parseColor("#FAF6EC")
        val textColor = if (isDark) Color.parseColor("#F6F7F9") else Color.parseColor("#141518")
        val accentColor = Color.parseColor("#C59B38")
        val secondaryColor = if (isDark) Color.parseColor("#9BA1AE") else Color.parseColor("#6B707B")

        val mushafTf = QuraniFonts.mushafTypeface(context, fontStyle)

        val ayahPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textColor
            textSize = 54f
            typeface = mushafTf
        }

        val ayahFormatted = "${ayah.textUthmani} ﴿${ArabicNormalizer.toArabicIndicDigits(ayah.numberInSurah)}﴾"
        val ayahLayout = StaticLayout.Builder.obtain(
            ayahFormatted, 0, ayahFormatted.length, ayahPaint, contentWidth - 40
        )
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setLineSpacing(14f, 1.35f)
            .build()

        val translationPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = secondaryColor
            textSize = 30f
        }
        val translationLayout = if (ayah.translationEn.isNotBlank()) {
            StaticLayout.Builder.obtain(
                ayah.translationEn, 0, ayah.translationEn.length, translationPaint, contentWidth - 40
            )
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setLineSpacing(6f, 1.25f)
                .build()
        } else null

        val headerHeight = 140
        val footerHeight = 120
        val transHeight = (translationLayout?.height ?: 0) + if (translationLayout != null) 48 else 0
        val totalHeight = (headerHeight + ayahLayout.height + transHeight + footerHeight + padding * 2)
            .coerceAtLeast(720)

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
        canvas.drawRoundRect(cardRect, 40f, 40f, borderPaint)

        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            textSize = 36f
            textAlign = Paint.Align.CENTER
            typeface = mushafTf
        }
        canvas.drawText(
            "$surahNameAr  •  آية ${ArabicNormalizer.toArabicIndicDigits(ayah.numberInSurah)}",
            width / 2f,
            130f,
            headerPaint
        )

        canvas.save()
        canvas.translate((padding + 20).toFloat(), (padding + 100).toFloat())
        ayahLayout.draw(canvas)
        canvas.restore()

        if (translationLayout != null) {
            canvas.save()
            canvas.translate((padding + 20).toFloat(), (padding + 100 + ayahLayout.height + 36).toFloat())
            translationLayout.draw(canvas)
            canvas.restore()
        }

        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = secondaryColor
            textSize = 26f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("تطبيق قرآني — Qurani", width / 2f, (totalHeight - 82).toFloat(), footerPaint)

        val outDir = File(context.cacheDir, "shared_ayahs").apply { mkdirs() }
        val outFile = File(outDir, "ayah_${ayah.surahNumber}_${ayah.numberInSurah}.png")
        FileOutputStream(outFile).use { fos ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 95, fos)
        }
        bitmap.recycle()

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, "$ayahFormatted\n[$surahNameAr: ${ayah.numberInSurah}]")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, surahNameAr).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
