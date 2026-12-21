package com.abdulrahman.qurancontinuous.data.model

enum class TafsirTab(val title: String) {
    MUYASSAR("الميسر"),
    MUKHTASAR("المختصر"),
    JALALAYN("الجلالين"),
    WORDS("الكلمات")
}

data class SurahInfo(
    val id: Int,
    val name: String,
    val type: String,
    val ayahCount: Int,
    val juz: Int
)

data class AyahData(
    val surahId: Int,
    val number: Int,
    val text: String,
    val juz: Int
)

data class AyahTafsir(
    val surahId: Int,
    val surahName: String,
    val ayahNumber: Int,
    val ayahText: String,
    val muyassar: String,
    val mukhtasar: String,
    val jalalayn: String,
    val words: String
) {
    fun textFor(tab: TafsirTab): String = when (tab) {
        TafsirTab.MUYASSAR -> muyassar
        TafsirTab.MUKHTASAR -> mukhtasar
        TafsirTab.JALALAYN -> jalalayn
        TafsirTab.WORDS -> words
    }.ifBlank { "لا توجد كلمات غريبة في هذه الآية." }
}

data class ReadingPosition(
    val surahId: Int = 1,
    val scrollY: Int = 0
)

data class AppSettings(
    val isDarkTheme: Boolean = true,
    val fontSizeSp: Float = 22.5f, // 18sp .. 34sp (default 22.5sp -> ~15-18 lines/screen)
    val autoScrollSpeed: Float = 1.0f // 0.3x .. 3.0x
) {
    /** Compact Mushaf line-spacing multiplier (1.08f with includeFontPadding = false). */
    val lineSpacingMultiplier: Float
        get() = 1.08f
}
