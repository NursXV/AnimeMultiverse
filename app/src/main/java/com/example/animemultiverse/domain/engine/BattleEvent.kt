package com.example.animemultiverse.domain.engine

import com.example.animemultiverse.domain.model.DamagePopup
import com.example.animemultiverse.domain.model.Rarity

/**
 * Разовые события боя, которые UI проигрывает как эффекты (без хранения в состоянии).
 */
sealed interface BattleEvent {

    /** Урон по врагу — UI показывает попап. */
    data class DamageDealt(val popup: DamagePopup) : BattleEvent

    /** Враг повержен; [nextStage] — волна, которая начнётся после паузы. */
    data class EnemyDefeated(
        val stage: Int,
        val goldReward: Long,
        val gemReward: Long,
        val wasBoss: Boolean,
        val nextStage: Int,
    ) : BattleEvent

    /** Герой применил ультимейт. */
    data class SkillCast(
        val heroTemplateId: String,
        val heroName: String,
        val skillName: String,
    ) : BattleEvent

    /** Недостаточно ресурсов или неверный слот. */
    data class ActionRejected(val reason: String) : BattleEvent

    /** Успешное перерождение. */
    data class Prestiged(val count: Int, val multiplier: Double) : BattleEvent

    /** Ошибка/событие прокачки героя. */
    data class HeroUpgraded(
        val heroTemplateId: String,
        val newLevel: Int,
        val newStars: Int,
        val spentGold: Long,
    ) : BattleEvent

    /** Результат призыва героя за кристаллы. */
    data class HeroSummoned(
        val heroTemplateId: String,
        val heroName: String,
        val rarity: Rarity,
        val isDuplicate: Boolean,
        val newStars: Int,
        val spentGems: Long,
    ) : BattleEvent
}