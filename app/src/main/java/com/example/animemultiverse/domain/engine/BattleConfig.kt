package com.example.animemultiverse.domain.engine

/**
 * Числовые константы боевого движка, вынесенные отдельно для балансировки.
 */
object BattleConfig {
    /** Длительность одного тика игрового цикла. */
    const val TICK_MILLIS: Long = 100L

    /** Длительность тика в секундах (используется для отката кулдаунов). */
    const val TICK_SECONDS: Double = TICK_MILLIS / 1000.0

    /** Базовая частота автоатак героя (атак в секунду при atkSpeed = 1.0). */
    const val BASE_ATTACKS_PER_SECOND: Double = 1.2

    /** Базовый шанс крита автоатаки. */
    const val BASE_CRIT_CHANCE: Double = 0.12

    /** Множитель критического урона. */
    const val CRIT_DAMAGE_MULTIPLIER: Double = 2.0

    /** Как часто можно тапать вручную (кулдаун тапа в секундах). */
    const val MANUAL_TAP_COOLDOWN_SEC: Double = 0.15

    /** Множитель урона ручного тапа относительно автоатаки отряда. */
    const val MANUAL_TAP_MULTIPLIER: Double = 0.55

    /** Каждая N-я волна — босс. */
    const val BOSS_EVERY_N_STAGES: Int = 10

    /** Максимальное число попапов урона, удерживаемых в состоянии. */
    const val MAX_POPUPS: Int = 24

    /** Сколько попапов создаётся за один тик максимум (защита от флуда UI). */
    const val MAX_POPUPS_PER_TICK: Int = 4
}