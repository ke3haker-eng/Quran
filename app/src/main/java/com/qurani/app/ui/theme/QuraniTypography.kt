package com.qurani.app.ui.theme

import android.content.Context
import android.graphics.Typeface
import androidx.compose.ui.text.font.FontFamily
import com.qurani.app.data.model.MushafFontStyle

object QuraniFonts {
    private var uthmanicFamily: FontFamily? = null
    private var amiriFamily: FontFamily? = null
    private var uiArabicFamily: FontFamily? = null

    fun mushaf(context: Context, style: MushafFontStyle = MushafFontStyle.UTHMANIC_HAFS): FontFamily {
        return when (style) {
            MushafFontStyle.UTHMANIC_HAFS -> uthmanic(context)
            MushafFontStyle.AMIRI_QURAN -> amiriQuran(context)
        }
    }

    fun mushafTypeface(context: Context, style: MushafFontStyle = MushafFontStyle.UTHMANIC_HAFS): Typeface {
        val assetPath = when (style) {
            MushafFontStyle.UTHMANIC_HAFS -> "fonts/uthmanic_hafs.ttf"
            MushafFontStyle.AMIRI_QURAN -> "fonts/amiri_quran.ttf"
        }
        return runCatching {
            Typeface.createFromAsset(context.assets, assetPath)
        }.getOrElse {
            runCatching {
                Typeface.createFromAsset(context.assets, "fonts/amiri_quran.ttf")
            }.getOrElse { Typeface.SERIF }
        }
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
