package com.qurani.app.ui.theme

import android.content.Context
import android.graphics.Typeface
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import androidx.compose.ui.text.font.FontFamily
import com.qurani.app.data.model.MushafFontStyle

object QuraniFonts {
    private var kfgqpcHafsV30Family: FontFamily? = null
    private var uthmanicFamily: FontFamily? = null
    private var amiriFamily: FontFamily? = null
    private var madaniQuranFamily: FontFamily? = null
    private var uiArabicFamily: FontFamily? = null
    private val qcfPageCache = ConcurrentHashMap<Int, FontFamily>()

    fun mushaf(
        context: Context,
        style: MushafFontStyle = MushafFontStyle.KFGQPC_HAFS_V30,
        pageNumber: Int = 1
    ): FontFamily {
        return when (style) {
            MushafFontStyle.KFGQPC_HAFS_V30 -> kfgqpcHafsV30(context)
            MushafFontStyle.UTHMANIC_HAFS -> uthmanic(context)
            MushafFontStyle.AMIRI_QURAN -> amiriQuran(context)
            MushafFontStyle.MADANI_15_QPC -> uthmanic(context)
            MushafFontStyle.MADANI_QCF_V2 -> madaniQuran(context)
        }
    }

    fun qcfPageFont(context: Context, pageNumber: Int): FontFamily {
        val safePage = pageNumber.coerceIn(1, 604)
        qcfPageCache[safePage]?.let { return it }
        val file = File(context.filesDir, "qcf-v2-fonts/p$safePage.ttf")
        if (file.exists() && file.length() > 8_192L) {
            val loaded = runCatching {
                val tf = Typeface.createFromFile(file)
                FontFamily(tf)
            }.getOrNull()
            if (loaded != null) {
                qcfPageCache[safePage] = loaded
                return loaded
            }
        }
        return uthmanic(context)
    }

    fun mushafTypeface(context: Context, style: MushafFontStyle = MushafFontStyle.KFGQPC_HAFS_V30): Typeface {
        val assetPath = when (style) {
            MushafFontStyle.KFGQPC_HAFS_V30 -> "fonts/kfgqpc_hafs_v30.ttf"
            MushafFontStyle.UTHMANIC_HAFS -> "fonts/uthmanic_hafs.ttf"
            MushafFontStyle.AMIRI_QURAN -> "fonts/amiri_quran.ttf"
            MushafFontStyle.MADANI_15_QPC -> "fonts/uthmanic_hafs.ttf"
            MushafFontStyle.MADANI_QCF_V2 -> "fonts/madani_quran.ttf"
        }
        return runCatching {
            Typeface.createFromAsset(context.assets, assetPath)
        }.getOrElse {
            runCatching {
                Typeface.createFromAsset(context.assets, "fonts/amiri_quran.ttf")
            }.getOrElse { Typeface.SERIF }
        }
    }

    fun kfgqpcHafsV30(context: Context): FontFamily {
        kfgqpcHafsV30Family?.let { return it }
        val loaded = runCatching {
            val tf = Typeface.createFromAsset(context.assets, "fonts/kfgqpc_hafs_v30.ttf")
            FontFamily(tf)
        }.getOrElse { uthmanic(context) }
        kfgqpcHafsV30Family = loaded
        return loaded
    }

    fun uthmanic(context: Context): FontFamily {
        uthmanicFamily?.let { return it }
        val loaded = runCatching {
            val tf = Typeface.createFromAsset(context.assets, "fonts/uthmanic_hafs.ttf")
            FontFamily(tf)
        }.getOrElse { amiriQuran(context) }
        uthmanicFamily = loaded
        return loaded
    }

    fun madaniQuran(context: Context): FontFamily {
        madaniQuranFamily?.let { return it }
        val loaded = runCatching {
            val tf = Typeface.createFromAsset(context.assets, "fonts/madani_quran.ttf")
            FontFamily(tf)
        }.getOrElse { uthmanic(context) }
        madaniQuranFamily = loaded
        return loaded
    }

    fun amiriQuran(context: Context): FontFamily {
        amiriFamily?.let { return it }
        val loaded = runCatching {
            val tf = Typeface.createFromAsset(context.assets, "fonts/amiri_quran.ttf")
            FontFamily(tf)
        }.getOrElse { FontFamily.Serif }
        amiriFamily = loaded
        return loaded
    }

    fun uiArabic(context: Context): FontFamily {
        uiArabicFamily?.let { return it }
        val loaded = runCatching {
            val tf = Typeface.createFromAsset(context.assets, "fonts/ibm_plex_arabic_regular.ttf")
            FontFamily(tf)
        }.getOrElse { FontFamily.SansSerif }
        uiArabicFamily = loaded
        return loaded
    }
}
