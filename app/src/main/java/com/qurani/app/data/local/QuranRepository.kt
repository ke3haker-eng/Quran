package com.qurani.app.data.local

import android.content.Context
import com.qurani.app.data.model.Ayah
import com.qurani.app.data.model.QuranPage
import com.qurani.app.data.model.Surah
import com.qurani.app.data.model.WordToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.jsonPrimitive

@Serializable
data class AlQuranApiResponse(
    val code: Int = 200,
    val data: AlQuranData? = null
)

@Serializable
data class AlQuranData(
    val surahs: List<AlQuranSurahDto> = emptyList()
)

@Serializable
data class AlQuranSurahDto(
    val number: Int,
    val name: String,
    val englishName: String,
    val englishNameTranslation: String = "",
    val revelationType: String = "",
    val ayahs: List<AlQuranAyahDto> = emptyList()
)

@Serializable
data class AlQuranAyahDto(
    val number: Int,
    val text: String,
    val numberInSurah: Int,
    val juz: Int,
    val page: Int,
    val sajda: JsonElement? = null
)

class QuranRepository(private val context: Context) {

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    private var cachedSurahs: List<Surah> = emptyList()
    private var cachedPages: Map<Int, QuranPage> = emptyMap()
    private var cachedJuzStartPages: Map<Int, Int> = emptyMap()
    private var allTokens: List<WordToken> = emptyList()

    suspend fun loadIfNeeded() = withContext(Dispatchers.IO) {
        if (cachedSurahs.isNotEmpty()) return@withContext

        val uthmaniText = readAssetOrFallback("quran/quran_uthmani.json", "quran/quran_fallback.json")
        val enText = readAssetOrNull("quran/quran_en.json")
        val tafsirText = readAssetOrNull("quran/tafsir_muyassar.json")

        val arResp = json.decodeFromString<AlQuranApiResponse>(uthmaniText)
        val enResp = enText?.let { runCatching { json.decodeFromString<AlQuranApiResponse>(it) }.getOrNull() }
        val tafsirResp = tafsirText?.let { runCatching { json.decodeFromString<AlQuranApiResponse>(it) }.getOrNull() }

        val enMap = HashMap<Pair<Int, Int>, String>()
        enResp?.data?.surahs?.forEach { s ->
            s.ayahs.forEach { a -> enMap[s.number to a.numberInSurah] = a.text }
        }

        val tafsirMap = HashMap<Pair<Int, Int>, String>()
        tafsirResp?.data?.surahs?.forEach { s ->
            s.ayahs.forEach { a -> tafsirMap[s.number to a.numberInSurah] = a.text }
        }

        val surahs = mutableListOf<Surah>()
        val pageAyahs = sortedMapOf<Int, MutableList<Ayah>>()
        val juzStart = sortedMapOf<Int, Int>()
        val tokensAcc = mutableListOf<WordToken>()
        var globalWordIdx = 0

        arResp.data?.surahs?.forEach { sDto ->
            val ayahs = sDto.ayahs.map { aDto ->
                val cleanedText = stripInlineBismillahIfNeeded(
                    surahNumber = sDto.number,
                    ayahNumber = aDto.numberInSurah,
                    rawText = aDto.text
                )
                val rawWords = cleanedText.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
                val tokens = rawWords.mapNotNull { word ->
                    val norm = ArabicNormalizer.normalizeForComparison(word)
                    if (norm.isEmpty()) null else {
                        val tok = WordToken(
                            globalIndex = globalWordIdx++,
                            surahNumber = sDto.number,
                            ayahNumber = aDto.numberInSurah,
                            pageNumber = aDto.page,
                            originalText = word,
                            normalizedText = norm
                        )
                        tokensAcc.add(tok)
                        tok
                    }
                }
                val isSajda = aDto.sajda?.let { el ->
                    runCatching { el.jsonPrimitive.booleanOrNull == true }.getOrDefault(false)
                } ?: false

                val ayah = Ayah(
                    globalNumber = aDto.number,
                    surahNumber = sDto.number,
                    numberInSurah = aDto.numberInSurah,
                    textUthmani = cleanedText,
                    translationEn = enMap[sDto.number to aDto.numberInSurah] ?: "",
                    tafsirAr = tafsirMap[sDto.number to aDto.numberInSurah] ?: "",
                    juz = aDto.juz,
                    page = aDto.page,
                    sajda = isSajda,
                    words = tokens
                )
                pageAyahs.getOrPut(aDto.page) { mutableListOf() }.add(ayah)
                if (!juzStart.containsKey(aDto.juz)) {
                    juzStart[aDto.juz] = aDto.page
                }
                ayah
            }
            surahs.add(
                Surah(
                    number = sDto.number,
                    nameAr = sDto.name,
                    nameEn = sDto.englishName,
                    englishTranslation = sDto.englishNameTranslation,
                    revelationType = sDto.revelationType,
                    ayahs = ayahs
                )
            )
        }

        val surahLookup = surahs.associateBy { it.number }
        val pages = pageAyahs.mapValues { (pageNum, list) ->
            val first = list.first()
            val s = surahLookup[first.surahNumber]
            QuranPage(
                pageNumber = pageNum,
                juzNumber = first.juz,
                primarySurahNumber = first.surahNumber,
                primarySurahNameAr = s?.nameAr ?: "",
                primarySurahNameEn = s?.nameEn ?: "",
                ayahs = list
            )
        }

        cachedSurahs = surahs
        cachedPages = pages
        cachedJuzStartPages = juzStart
        allTokens = tokensAcc
    }

    /**
     * alquran.cloud prepends "بِسْمِ ٱللَّهِ ٱلرَّحْمَـٰنِ ٱلرَّحِيمِ " to Ayah 1 of Surahs 2..114.
     * Strip it cleanly so Surah banners and centered Bismillah render separately like a printed Mushaf.
     */
    private fun stripInlineBismillahIfNeeded(surahNumber: Int, ayahNumber: Int, rawText: String): String {
        if (surahNumber == 1 || surahNumber == 9 || ayahNumber != 1) return rawText.trim()
        val parts = rawText.trim().split(Regex("\\s+"))
        if (parts.size > 4) {
            val firstFourNorm = parts.take(4).joinToString(" ") { ArabicNormalizer.normalizeForComparison(it) }
            if (firstFourNorm == "بسم الله الرحمن الرحيم") {
                return parts.drop(4).joinToString(" ").trim()
            }
        }
        return rawText.trim()
    }

    fun getSurahs(): List<Surah> = cachedSurahs
    fun getPagesList(): List<QuranPage> = cachedPages.values.toList()
    fun getPage(pageNumber: Int): QuranPage? = cachedPages[pageNumber]
    fun getSurahStartPage(surahNumber: Int): Int =
        cachedSurahs.firstOrNull { it.number == surahNumber }?.ayahs?.firstOrNull()?.page ?: 1
    fun getJuzStartPage(juzNumber: Int): Int = cachedJuzStartPages[juzNumber] ?: 1
    fun getAllTokens(): List<WordToken> = allTokens

    fun search(query: String, limit: Int = 40): List<Ayah> {
        if (query.isBlank()) return emptyList()
        val normQ = ArabicNormalizer.normalizeForComparison(query)
        val lowerQ = query.trim().lowercase()
        val results = mutableListOf<Ayah>()
        for (surah in cachedSurahs) {
            for (ayah in surah.ayahs) {
                val normAyah = ayah.words.joinToString(" ") { it.normalizedText }
                if ((normQ.isNotEmpty() && normAyah.contains(normQ)) ||
                    ayah.translationEn.lowercase().contains(lowerQ) ||
                    surah.nameEn.lowercase().contains(lowerQ) ||
                    surah.nameAr.contains(query.trim())
                ) {
                    results.add(ayah)
                    if (results.size >= limit) return results
                }
            }
        }
        return results
    }

    private fun readAssetOrFallback(primary: String, fallback: String): String {
        return readAssetOrNull(primary) ?: context.assets.open(fallback).bufferedReader().use { it.readText() }
    }

    private fun readAssetOrNull(path: String): String? {
        return runCatching {
            context.assets.open(path).bufferedReader().use { it.readText() }
        }.getOrNull()
    }
}
