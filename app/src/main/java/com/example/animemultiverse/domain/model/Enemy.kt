package com.example.animemultiverse.domain.model

/**
 * Противник текущей волны.
 *
 * @param isBoss каждая 10-я волна — босс с повышенным HP и наградой в кристаллах
 * @param goldReward золото за убийство
 * @param gemReward кристаллы за убийство (ненулевые только у боссов)
 */
data class Enemy(
    val stage: Int,
    val name: String,
    val maxHp: Double,
    val currentHp: Double,
    val isBoss: Boolean,
    val goldReward: Long,
    val gemReward: Long = 0L,
) {
    val hpFraction: Float
        get() = if (maxHp <= 0.0) 0f else (currentHp / maxHp).coerceIn(0.0, 1.0).toFloat()

    val isAlive: Boolean get() = currentHp > 0.0

    /**
     * Наносит урон. Возвращает новую копию врага, HP не опускается ниже нуля.
     */
    fun damaged(amount: Double): Enemy {
        if (amount <= 0.0) return this
        return copy(currentHp = (currentHp - amount).coerceAtLeast(0.0))
    }

    companion object {
        /** Генератор врага для указанной волны: каждая 10-я — босс. */
        fun forStage(stage: Int): Enemy {
            val safeStage = stage.coerceAtLeast(1)
            val isBossStage = safeStage % 10 == 0
            val baseHp = 120.0 + (safeStage - 1) * 46.0
            val scaledHp = baseHp * (if (isBossStage) 6.5 else 1.0)
            val name = if (isBossStage) {
                "Shadow Sovereign Lv.$safeStage"
            } else {
                "${fodderNameFor(safeStage)} Lv.$safeStage"
            }
            return Enemy(
                stage = safeStage,
                name = name,
                maxHp = scaledHp,
                currentHp = scaledHp,
                isBoss = isBossStage,
                goldReward = (18L + safeStage * 5L) * (if (isBossStage) 5L else 1L),
                gemReward = if (isBossStage) 10L + safeStage / 10L * 2L else 0L,
            )
        }

        private val FODDER_NAMES = listOf(
            "Rogue Hollow",
            "Cursed Wraith",
            "Mutated Beast",
            "Rogue Shinobi",
            "Shadow Marauder",
        )

        private fun fodderNameFor(stage: Int): String =
            FODDER_NAMES[(stage - 1).mod(FODDER_NAMES.size)]
    }
}