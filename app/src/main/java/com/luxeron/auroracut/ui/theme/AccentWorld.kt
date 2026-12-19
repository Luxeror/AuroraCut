package com.luxeron.auroracut.ui.theme

enum class AccentWorld(
    val title: String,
    val subtitle: String,
    val primaryHex: Long,
    val secondaryHex: Long,
    val highlightHex: Long
) {
    MOROK("Кровь", "Морок", 0xFF8B0000, 0xFFB3121A, 0xFFE01B24),
    NAV("Навь", "Мир теней", 0xFF2B3A4A, 0xFF536A7B, 0xFFC9D3D6),
    YAV("Явь", "Живой мир", 0xFFA8832E, 0xFFC49A45, 0xFFE8DCC4),
    PRAV("Правь", "Высший порядок", 0xFFAAB5BC, 0xFFD4DDE0, 0xFFFFFFFF)
}
