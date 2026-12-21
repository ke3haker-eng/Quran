package com.qurani.app.data.local

/**
 * Exact set of the 15 Sajdah Tilawah (prostration) ayah positions in the Quran.
 */
object SajdahData {
    private val SAJDAH_KEYS = setOf(
        "7:206",   // Al-A'raf
        "13:15",   // Ar-Ra'd
        "16:50",   // An-Nahl
        "17:109",  // Al-Isra
        "19:58",   // Maryam
        "22:18",   // Al-Hajj (1)
        "22:77",   // Al-Hajj (2)
        "25:60",   // Al-Furqan
        "27:26",   // An-Naml
        "32:15",   // As-Sajdah
        "38:24",   // Sad
        "41:38",   // Fussilat
        "53:62",   // An-Najm
        "84:21",   // Al-Inshiqaq
        "96:19"    // Al-Alaq
    )

    fun isSajdah(surahNumber: Int, ayahNumber: Int): Boolean {
        return "$surahNumber:$ayahNumber" in SAJDAH_KEYS
    }
}
