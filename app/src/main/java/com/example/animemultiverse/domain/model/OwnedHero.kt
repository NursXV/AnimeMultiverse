package com.example.animemultiverse.domain.model

/**
 * Герой во владении игрока.
 *
 * @param templateId ссылка на [HeroTemplate.id]
 * @param stars звёзды (0..5), каждая звезда даёт +15% к атаке
 * @param currentCooldown оставшееся время перезарядки ультимейта в секундах
 */
data class OwnedHero(
    val templateId: String,
    val level: Int = 1,
    val stars: Int = 0,
    val currentCooldown: Double = 0.0,
) {
    /** Множитель от уровня: +10% к атаке за каждый уровень выше первого. */
    val levelMultiplier: Double get() = 1.0 + (level - 1) * 0.10

    /** Множитель от звёзд: +15% к атаке за каждую звезду. */
    val starMultiplier: Double get() = 1.0 + stars * 0.15

    /** Итоговая атака героя без учёта синергии. */
    fun attackWith(template: HeroTemplate): Double =
        template.effectiveBaseAtk * levelMultiplier * starMultiplier

    /** Скорость атаки с учётом звёзд. */
    fun attackSpeedWith(template: HeroTemplate): Double =
        template.baseAtkSpeed * (1.0 + stars * 0.05)

    /** Стоимость следующей прокачки в золоте. */
    fun upgradeCost(template: HeroTemplate): Long {
        val base = template.rarity.upgradeCostBase
        val growth = 1.0 + level * 0.18
        return (base * growth).toLong().coerceAtLeast(1L)
    }

    val isSkillReady: Boolean get() = currentCooldown <= 0.0

    /** Прогресс перезарядки ультимейта в диапазоне 0..1 (1 = готов). */
    fun cooldownProgress(template: HeroTemplate): Float {
        if (template.skillCooldownSec <= 0.0) return 1f
        val ratio = 1.0 - (currentCooldown / template.skillCooldownSec)
        return ratio.coerceIn(0.0, 1.0).toFloat()
    }

    fun upgraded(): OwnedHero {
        val newLevel = level + 1
        val newStars = if (newLevel % 5 == 0) (stars + 1).coerceAtMost(MAX_STARS) else stars
        return copy(level = newLevel, stars = newStars)
    }

    companion object {
        const val MAX_STARS: Int = 5
        const val MAX_TEAM_SIZE: Int = 4
    }
}