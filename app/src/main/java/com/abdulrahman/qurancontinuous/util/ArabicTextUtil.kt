package com.abdulrahman.qurancontinuous.util

object ArabicTextUtil {
    private val ARABIC_DIGITS = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
    private val TASHKEEL_REGEX = Regex("[\\u0610-\\u061A\\u064B-\\u065F\\u0670\\u06D6-\\u06ED\\u0640]")

    fun toArabicIndicDigits(value: Int): String {
        val raw = value.toString()
        val sb = StringBuilder(raw.length)
        for (c in raw) {
            if (c in '0'..'9') sb.append(ARABIC_DIGITS[c - '0']) else sb.append(c)
        }
        return sb.toString()
    }

    /**
     * Normalizes Arabic text for instant fuzzy search:
     * strips all diacritics/tatweel, unifies Hamza/Alef variants, Ta Marbuta -> Ha, Alef Maqsura -> Ya.
     */
    fun normalizeForSearch(input: String): String {
        val stripped = TASHKEEL_REGEX.replace(input, "")
        val sb = StringBuilder(stripped.length)
        for (c in stripped) {
            when (c) {
                'أ', 'إ', 'آ', 'ٱ' -> sb.append('ا')
                'ة' -> sb.append('ه')
                'ى' -> sb.append('ي')
                'ؤ' -> sb.append('و')
                'ئ' -> sb.append('ي')
                else -> sb.append(c)
            }
        }
        return sb.toString().trim()
    }
}
