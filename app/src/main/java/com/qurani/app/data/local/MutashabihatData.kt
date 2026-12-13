package com.qurani.app.data.local

data class MutashabihPair(
    val id: Int,
    val titleAr: String,
    val titleEn: String,
    val refA: String,
    val verseA: String,
    val pageA: Int,
    val refB: String,
    val verseB: String,
    val pageB: Int,
    val differenceNoteAr: String,
    val differenceNoteEn: String
)

object MutashabihatData {
    val pairs = listOf(
        MutashabihPair(
            id = 1,
            titleAr = "أولئك أصحاب الجنة / النار",
            titleEn = "Companions of Paradise / Fire",
            refA = "البقرة ٣٩",
            verseA = "وَٱلَّذِينَ كَفَرُوا۟ وَكَذَّبُوا۟ بِـَٔايَـٰتِنَآ أُو۟لَـٰٓئِكَ أَصْحَـٰبُ ٱلنَّارِ ۖ هُمْ فِيهَا خَـٰلِدُونَ",
            pageA = 7,
            refB = "البقرة ٨٢",
            verseB = "وَٱلَّذِينَ ءَامَنُوا۟ وَعَمِلُوا۟ ٱلصَّـٰلِحَـٰتِ أُو۟لَـٰٓئِكَ أَصْحَـٰبُ ٱلْجَنَّةِ ۖ هُمْ فِيهَا خَـٰلِدُونَ",
            pageB = 12,
            differenceNoteAr = "في الأولى: أصحاب النار، وفي الثانية: أصحاب الجنة",
            differenceNoteEn = "First mentions Fire; second mentions Paradise."
        ),
        MutashabihPair(
            id = 2,
            titleAr = "وإذ قلنا للملائكة اسجدوا لآدم",
            titleEn = "Prostration of the Angels to Adam",
            refA = "البقرة ٣٤",
            verseA = "فَسَجَدُوٓا۟ إِلَّآ إِبْلِيسَ أَبَىٰ وَٱسْتَكْبَرَ وَكَانَ مِنَ ٱلْكَـٰفِرِينَ",
            pageA = 6,
            refB = "الكهف ٥٠",
            verseB = "فَسَجَدُوٓا۟ إِلَّآ إِبْلِيسَ كَانَ مِنَ ٱلْجِنِّ فَفَسَقَ عَنْ أَمْرِ رَبِّهِ",
            pageB = 299,
            differenceNoteAr = "في البقرة: أبى واستكبر وكان من الكافرين، وفي الكهف: كان من الجن ففسق",
            differenceNoteEn = "Al-Baqarah: refused and was arrogant; Al-Kahf: was of the jinn and disobeyed."
        ),
        MutashabihPair(
            id = 3,
            titleAr = "وإذ قال موسى لقومه",
            titleEn = "And when Musa said to his people",
            refA = "البقرة ٦٠",
            verseA = "وَإِذِ ٱسْتَسْقَىٰ مُوسَىٰ لِقَوْمِهِۦ فَقُلْنَا ٱضْرِب بِّعَصَاكَ ٱلْحَجَرَ",
            pageA = 9,
            refB = "الأعراف ١٦٠",
            verseB = "وَأَوْحَيْنَآ إِلَىٰ مُوسَىٰٓ إِذِ ٱسْتَسْقَىٰهُ قَوْمُهُۥٓ أَنِ ٱضْرِب بِّعَصَاكَ ٱلْحَجَرَ",
            pageB = 171,
            differenceNoteAr = "في البقرة: فقلنا اضرب، وفي الأعراف: أوحينا إلى موسى ... أن اضرب",
            differenceNoteEn = "Al-Baqarah uses direct address; Al-A'raf uses revelation phrasing."
        ),
        MutashabihPair(
            id = 4,
            titleAr = "بشر الذين آمنوا",
            titleEn = "Give good tidings to those who believe",
            refA = "البقرة ٢٥",
            verseA = "وَبَشِّرِ ٱلَّذِينَ ءَامَنُوا۟ وَعَمِلُوا۟ ٱلصَّـٰلِحَـٰتِ أَنَّ لَهُمْ جَنَّـٰتٍ تَجْرِى مِن تَحْتِهَا ٱلْأَنْهَـٰرُ",
            pageA = 5,
            refB = "آل عمران ١٥",
            verseB = "لِلَّذِينَ ٱتَّقَوْا۟ عِندَ رَبِّهِمْ جَنَّـٰتٌ تَجْرِى مِن تَحْتِهَا ٱلْأَنْهَـٰرُ خَـٰلِدِينَ فِيهَا",
            pageB = 51,
            differenceNoteAr = "في البقرة: آمنوا وعملوا الصالحات، وفي آل عمران: اتقوا عند ربهم",
            differenceNoteEn = "Al-Baqarah: believe and do righteous deeds; Al-Imran: are mindful of Allah."
        ),
        MutashabihPair(
            id = 5,
            titleAr = "فبأي آلاء ربكما تكذبان",
            titleEn = "So which of the favors of your Lord...",
            refA = "الرحمن ١٣",
            verseA = "فَبِأَىِّ ءَالَآءِ رَبِّكُمَا تُكَذِّبَانِ",
            pageA = 531,
            refB = "المرسلات ١٥",
            verseB = "وَيْلٌ يَوْمَئِذٍ لِّلْمُكَذِّبِينَ",
            pageB = 580,
            differenceNoteAr = "تكرار فاصلة الرحمن بصيغة الخطاب للمكلفين، والمرسلات بالوعيد للمكذبين",
            differenceNoteEn = "Al-Rahman addresses both jinn and mankind; Al-Mursalat warns the deniers."
        )
    )
}
