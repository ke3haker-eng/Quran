package com.qurani.app.data.local

import android.content.Context
import android.content.Intent
import android.widget.Toast
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object SessionReportCardHelper {

    fun shareSessionReport(
        context: Context,
        title: String,
        totalWords: Int,
        mistakesCount: Int,
        accuracyPercent: Int
    ) {
        val width = 1080
        val height = 1080
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Deep emerald-charcoal background
        canvas.drawColor(Color.parseColor("#0B1613"))

        val cardRect = RectF(52f, 52f, (width - 52).toFloat(), (height - 52).toFloat())
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#132520") }
        canvas.drawRoundRect(cardRect, 48f, 48f, cardPaint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#C59B38")
            style = Paint.Style.STROKE
            strokeWidth = 3.5f
        }
        canvas.drawRoundRect(cardRect, 48f, 48f, borderPaint)

        val goldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E0B85A")
            textSize = 36f
            textAlign = Paint.Align.CENTER
            isFakeBoldText = true
        }
        canvas.drawText("تقرير جلسة التسميع", width / 2f, 150f, goldPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F8FAFC")
            textSize = 44f
            textAlign = Paint.Align.CENTER
            isFakeBoldText = true
        }
        canvas.drawText(title, width / 2f, 232f, titlePaint)

        val accColor = when {
            accuracyPercent >= 90 -> Color.parseColor("#4ADE80")
            accuracyPercent >= 75 -> Color.parseColor("#FBBF24")
            else -> Color.parseColor("#F87171")
        }

        // Accuracy ring
        val ringRect = RectF(width / 2f - 170f, 295f, width / 2f + 170f, 635f)
        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#243B34")
            style = Paint.Style.STROKE
            strokeWidth = 26f
        }
        canvas.drawOval(ringRect, trackPaint)

        val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accColor
            style = Paint.Style.STROKE
            strokeWidth = 26f
            strokeCap = Paint.Cap.ROUND
        }
        val sweep = (accuracyPercent.coerceIn(0, 100) / 100f) * 360f
        canvas.drawArc(ringRect, -90f, sweep, false, arcPaint)

        val accNumPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accColor
            textSize = 86f
            textAlign = Paint.Align.CENTER
            isFakeBoldText = true
        }
        canvas.drawText("$accuracyPercent%", width / 2f, 490f, accNumPaint)

        val accLblPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#B5DDD0")
            textSize = 28f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("نسبة الدقة", width / 2f, 540f, accLblPaint)

        // Two stat boxes: Total words & Mistakes
        val boxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0D1C18") }
        val leftBox = RectF(110f, 705f, 515f, 875f)
        val rightBox = RectF(565f, 705f, 970f, 875f)
        canvas.drawRoundRect(leftBox, 28f, 28f, boxPaint)
        canvas.drawRoundRect(rightBox, 28f, 28f, boxPaint)

        val statNumPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FFFFFF")
            textSize = 54f
            textAlign = Paint.Align.CENTER
            isFakeBoldText = true
        }
        val statLblPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#9EB8AF")
            textSize = 26f
            textAlign = Paint.Align.CENTER
        }

        canvas.drawText("$mistakesCount", leftBox.centerX(), 785f, statNumPaint)
        canvas.drawText("الأخطاء المسجّلة", leftBox.centerX(), 838f, statLblPaint)

        canvas.drawText("$totalWords", rightBox.centerX(), 785f, statNumPaint)
        canvas.drawText("مجموع الكلمات", rightBox.centerX(), 838f, statLblPaint)

        val dateStr = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#8CA69C")
            textSize = 26f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("تطبيق قرآني — Qurani  •  $dateStr", width / 2f, 965f, footerPaint)

        val outDir = File(context.cacheDir, "shared_reports").apply { mkdirs() }
        val fileName = QuraniStorageHelper.uniqueReportImageName()
        val outFile = File(outDir, fileName)
        FileOutputStream(outFile).use { fos ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 95, fos)
        }
        bitmap.recycle()
        val savedPublic = QuraniStorageHelper.copyFileToDownloads(
            context = context,
            sourceFile = outFile,
            subDir = QuraniStorageHelper.SUBDIR_REPORTS,
            displayName = fileName,
            mimeType = "image/png"
        )
        if (savedPublic) {
            Toast.makeText(context, "تم حفظ التقرير في Download/Qurani/Reports", Toast.LENGTH_SHORT).show()
        }

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, "تقرير تسميع: $title — الدقة $accuracyPercent% ($mistakesCount أخطاء)")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, title).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
