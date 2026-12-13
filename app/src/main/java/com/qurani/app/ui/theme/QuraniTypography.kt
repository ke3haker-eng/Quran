package com.qurani.app.ui.theme

import android.content.Context
import android.graphics.Typeface
import androidx.compose.ui.text.font.FontFamily

object QuraniFonts {
    private var uthmanicFamily: FontFamily? = null
    private var uiArabicFamily: FontFamily? = null

    fun uthmanic(context: Context): FontFamily {
        uthmanicFamily?.let { return it }
        val loaded = runCatching {
            val tf = Typeface.createFromAsset(context.assets, "fonts/uthmanic_hafs.ttf")
            FontFamily(tf)
        }.getOrElse { FontFamily.Serif }
        uthmanicFamily = loaded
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
