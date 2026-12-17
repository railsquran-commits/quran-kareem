package com.qurankareem.offline.util

import java.util.Locale

private val AR_DIGITS = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')

fun String.toArabicDigits(): String = buildString(length) {
    for (c in this@toArabicDigits) append(if (c in '0'..'9') AR_DIGITS[c - '0'] else c)
}

fun Long.toArabicDigits(): String = toString().toArabicDigits()

fun Int.toArabicDigits(): String = toString().toArabicDigits()

fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "٠ بايت"
    val kb = 1024.0
    val mb = kb * 1024
    val gb = mb * 1024
    return when {
        bytes >= gb -> String.format(Locale.US, "%.2f", bytes / gb).toArabicDigits() + " جيجا"
        bytes >= mb -> String.format(Locale.US, "%.1f", bytes / mb).toArabicDigits() + " ميجا"
        else -> String.format(Locale.US, "%.0f", bytes / kb).toArabicDigits() + " كيلوبايت"
    }
}

fun formatDuration(ms: Long): String {
    val total = (ms / 1000).coerceAtLeast(0)
    val m = total / 60
    val s = total % 60
    return "${m.toArabicDigits()}:${s.toString().padStart(2, '0').toArabicDigits()}"
}

/** Normalizes Arabic text for forgiving search (hamza, taa marbuta, diacritics, tatweel). */
fun normalizeArabic(input: String): String = buildString(input.length) {
    for (raw in input) {
        val c = when (raw) {
            'أ', 'إ', 'آ', 'ٱ', 'ٲ', 'ٳ' -> 'ا'
            'ى', 'ي', 'ۍ', 'ئ' -> 'ي'
            'ة' -> 'ه'
            'ؤ' -> 'و'
            else -> raw
        }
        if (c in '\u064B'..'\u065F' || c == '\u0670' || c == '\u0640' || c == '\u06D6' || c == '\u0617') continue
        append(c.lowercaseChar())
    }
}

fun styleLabel(style: String): String = when (style) {
    "murattal" -> "مرتل"
    "mujawwad" -> "مجود"
    "muallim" -> "معلم"
    "featured" -> "مميز"
    "archival" -> "أرشيفي"
    "recordings" -> "تسجيلات متاحة"
    "user" -> "صوتي"
    else -> style
}
