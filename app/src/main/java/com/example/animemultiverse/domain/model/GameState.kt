package com.example.animemultiverse.domain.model

/**
 * Полное снимаемое состояние игры, отдаваемое движком в UI.
 *
 * @param activeTeamIds до 4 идентификаторов героев в активном отряде
 * @param activeSynergies активные бонусы вселенных текущего отряда
 * @param lastTickTimestamp время последнего тика (System.currentTimeMillis)
 * @param highestStage максимальная достигнутая волна (для статистики)
 */
data class GameState(
    val stage: Int = 1,
    val enemy: Enemy = Enemy.forStage(1),
    val gold: Long = 0L,
    val gems: Long = 0L,
    val ownedHeroes: List<OwnedHero> = emptyList(),
    val activeTeamIds: List<String> = emptyList(),
    val activeSynergies: List<SynergyBonus> = emptyList(),
    val lastTickTimestamp: Long = 0L,
    val highestStage: Int = 1,
    val totalGoldEarned: Long = 0L,
    val totalKills: Long = 0L,
    val prestigeCount: Int = 0,
    val birthdayGiftClaimed: Boolean = false,
) {
    val prestigeMultiplier: Double get() = 1.0 + prestigeCount * 0.25

    val isTeamFull: Boolean get() = activeTeamIds.size >= OwnedHero.MAX_TEAM_SIZE

    fun ownedHero(templateId: String): OwnedHero? =
        ownedHeroes.firstOrNull { it.templateId == templateId }

    fun isInActiveTeam(templateId: String): Boolean =
        activeTeamIds.contains(templateId)

    /** Первый свободный слот отряда или -1, если отряд укомплектован. */
    fun firstFreeSlotIndex(): Int {
        if (activeTeamIds.size >= OwnedHero.MAX_TEAM_SIZE) return -1
        return activeTeamIds.size
    }
}