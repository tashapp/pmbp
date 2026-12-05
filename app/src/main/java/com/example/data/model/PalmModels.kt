package com.example.data.model

enum class ShiftType(
    val apiValue: String,
    val labelEn: String,
    val labelAr: String
) {
    MORNING("Morning", "Morning", "صباحاً"),
    NIGHT("Night", "Night", "ليلاً");

    companion object {
        fun fromValue(value: String): ShiftType = when {
            value.equals("Night", ignoreCase = true) ||
                value.equals("Evening", ignoreCase = true) -> NIGHT
            else -> MORNING
        }
    }
}

enum class BeverageCategory(
    val labelEn: String,
    val labelAr: String
) {
    ALL("All", "الكل"),
    HOT_COFFEE("Hot Coffee", "قهوة ساخنة"),
    COLD_COFFEE("Cold Coffee", "قهوة مثلجة"),
    SIGNATURE_MILK("Signature Milk", "حليب مميز"),
    TEA_REFRESHER("Tea & Coolers", "شاي ومنعشات"),
    CUSTOM("Custom", "مخصص");

    companion object {
        fun fromName(name: String): BeverageCategory =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: CUSTOM
    }
}

enum class LanguageMode(val shortBadge: String, val label: String) {
    ENGLISH("EN", "English"),
    ARABIC("AR", "العربية")
}

enum class ThemeMode(val labelEn: String) {
    SYSTEM("Auto"),
    LIGHT("Light"),
    DARK("Dark")
}

data class ProductionLogItem(
    val name: String,
    val category: String,
    val qty: Double
)

fun LanguageMode.pick(en: String, ar: String): String = when (this) {
    LanguageMode.ENGLISH -> en
    LanguageMode.ARABIC -> ar
}

fun roundLiters(value: Double): Double {
    val clamped = if (value.isNaN() || value < 0.0) 0.0 else value
    return kotlin.math.round(clamped * 10.0) / 10.0
}

fun formatLiters(value: Double): String =
    String.format(java.util.Locale.US, "%.1f", roundLiters(value))
