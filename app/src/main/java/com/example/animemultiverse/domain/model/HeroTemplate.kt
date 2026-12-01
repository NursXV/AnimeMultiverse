package com.example.animemultiverse.domain.model

/**
 * Неизменяемый шаблон героя из каталога.
 *
 * @param baseAtk базовый урон автоатаки на 1 уровне
 * @param baseAtkSpeed множитель скорости атаки (1.0 = одна автоатака за тик атаки)
 * @param skillMultiplier множитель урона ультимейта относительно автоатаки
 * @param skillCooldownSec перезарядка ультимейта в секундах
 */
data class HeroTemplate(
    val id: String,
    val name: String,
    val title: String,
    val universe: Universe,
    val rarity: Rarity,
    val baseAtk: Double,
    val baseAtkSpeed: Double,
    val skillName: String,
    val skillMultiplier: Double,
    val skillCooldownSec: Double,
) {
    /** Атака на 1 уровне с учётом редкости. */
    val effectiveBaseAtk: Double get() = baseAtk * rarity.statMultiplier
}