package com.example.animemultiverse.domain.model

/**
 * Редкость героя. [statMultiplier] применяется к базовым характеристикам,
 * [colorArgb] используется UI-слоем для неоновой подсветки карточек.
 */
enum class Rarity(
    val displayName: String,
    val statMultiplier: Double,
    val colorArgb: Long,
    val upgradeCostBase: Long,
    val critChanceBonus: Double,
) {
    R(
        displayName = "R",
        statMultiplier = 1.0,
        colorArgb = 0xFF8FA3B8,
        upgradeCostBase = 22L,
        critChanceBonus = 0.0,
    ),
    SR(
        displayName = "SR",
        statMultiplier = 1.45,
        colorArgb = 0xFF4FC3F7,
        upgradeCostBase = 55L,
        critChanceBonus = 0.03,
    ),
    SSR(
        displayName = "SSR",
        statMultiplier = 2.10,
        colorArgb = 0xFFB388FF,
        upgradeCostBase = 130L,
        critChanceBonus = 0.06,
    ),
    UR(
        displayName = "UR",
        statMultiplier = 3.20,
        colorArgb = 0xFFFFB86B,
        upgradeCostBase = 300L,
        critChanceBonus = 0.10,
    ),
}