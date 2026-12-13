package com.qurani.app.data.local

data class ZikrItem(
    val id: Int,
    val categoryAr: String,
    val categoryEn: String,
    val textAr: String,
    val targetCount: Int
)

object AzkarData {
    val items = listOf(
        ZikrItem(1, "أذكار الصباح", "Morning", "أَصْبَحْنَا وَأَصْبَحَ الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ، لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ", 1),
        ZikrItem(2, "أذكار الصباح", "Morning", "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ", 100),
        ZikrItem(3, "أذكار المساء", "Evening", "أَمْسَيْنَا وَأَمْسَى الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ، لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ", 1),
        ZikrItem(4, "التسبيح", "Tasbih", "سُبْحَانَ اللَّهِ", 33),
        ZikrItem(5, "التسبيح", "Tasbih", "الْحَمْدُ لِلَّهِ", 33),
        ZikrItem(6, "التسبيح", "Tasbih", "اللَّهُ أَكْبَرُ", 34),
        ZikrItem(7, "الاستغفار", "Istighfar", "أَسْتَغْفِرُ اللَّهَ الْعَظِيمَ وَأَتُوبُ إِلَيْهِ", 100)
    )
}
