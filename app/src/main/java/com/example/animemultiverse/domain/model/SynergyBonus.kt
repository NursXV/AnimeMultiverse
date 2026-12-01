package com.example.animemultiverse.domain.model

/**
 * Бонус синергии за количество героев одной вселенной в активном отряде.
 *
 * Например, 2 героя SHINOBI в отряде дают +8% к атаке всем героям.
 */
data class SynergyBonus(
    val universe: Universe,
    val heroCount: Int,
    val atkBonusPercent: Double,
    val atkSpeedBonusPercent: Double = 0.0,
) {
    /** Итоговый множитель урона (1.08 для +8%). */
    val atkMultiplier: Double get() = 1.0 + atkBonusPercent

    /** Итоговый множитель скорости автотеки (1.03 для +3%). */
    val atkSpeedMultiplier: Double get() = 1.0 + atkSpeedBonusPercent

    val description: String
        get() = buildString {
            append(universe.displayName)
            append(" x")
            append(heroCount)
            append(": +")
            append((atkBonusPercent * 100).toInt())
            append("% ATK")
            if (atkSpeedBonusPercent > 0.0) {
                append(", +")
                append((atkSpeedBonusPercent * 100).toInt())
                append("% SPD")
            }
        }

    companion object {
        /**
         * Рассчитывает синергии для набора вселенных активного отряда.
         * Возвращает только активные бонусы (2+ героя одной вселенной).
         */
        fun calculate(universes: List<Universe>): List<SynergyBonus> =
            universes.groupingBy { it }
                .eachCount()
                .mapNotNull { (universe, count) ->
                    when {
                        count >= 4 -> SynergyBonus(
                            universe = universe,
                            heroCount = count,
                            atkBonusPercent = 0.30,
                            atkSpeedBonusPercent = 0.10,
                        )

                        count == 3 -> SynergyBonus(
                            universe = universe,
                            heroCount = count,
                            atkBonusPercent = 0.18,
                            atkSpeedBonusPercent = 0.05,
                        )

                        count == 2 -> SynergyBonus(
                            universe = universe,
                            heroCount = count,
                            atkBonusPercent = 0.08,
                        )

                        else -> null
                    }
                }
                .sortedByDescending { it.heroCount }
    }
}