package com.example.animemultiverse.domain.model

/**
 * Вселенная героя. Определяет цветовую метку в UI и участвует в расчёте
 * синергии отряда (см. [domain.engine.SynergyCalculator]).
 */
enum class Universe(
    val displayName: String,
    val colorArgb: Long,
    val emblem: String,
) {
    SHINOBI(
        displayName = "Shinobi",
        colorArgb = 0xFFFF6E40,
        emblem = "忍",
    ),
    SOUL_REAPER(
        displayName = "Soul Reaper",
        colorArgb = 0xFF64B5F6,
        emblem = "魂",
    ),
    CURSED(
        displayName = "Cursed",
        colorArgb = 0xFF9575CD,
        emblem = "呪",
    ),
    HUNTER(
        displayName = "Hunter",
        colorArgb = 0xFF81C784,
        emblem = "狩",
    ),
    PIRATE(
        displayName = "Pirate",
        colorArgb = 0xFFFFD54F,
        emblem = "海",
    ),
}