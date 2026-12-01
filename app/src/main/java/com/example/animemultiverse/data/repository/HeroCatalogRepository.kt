package com.example.animemultiverse.data.repository

import com.example.animemultiverse.domain.model.GameState
import com.example.animemultiverse.domain.model.HeroTemplate
import com.example.animemultiverse.domain.model.OwnedHero
import com.example.animemultiverse.domain.model.Rarity
import com.example.animemultiverse.domain.model.SynergyBonus
import com.example.animemultiverse.domain.model.Universe

/**
 * Источник данных каталога героев. На этом этапе каталог статический
 * (in-memory), позже может быть заменён на Room/сеть без изменения движка.
 */
class HeroCatalogRepository {

    private val catalog: Map<String, HeroTemplate> = HEROES.associateBy { it.id }

    /** Все шаблоны героев, отсортированные по редкости (сначала сильные). */
    fun allHeroes(): List<HeroTemplate> =
        HEROES.sortedWith(
            compareByDescending<HeroTemplate> { it.rarity.ordinal }
                .thenBy { it.name }
        )

    fun heroById(templateId: String): HeroTemplate? = catalog[templateId]

    fun heroesByUniverse(universe: Universe): List<HeroTemplate> =
        HEROES.filter { it.universe == universe }

    /**
     * Стартовое состояние новой игры: игрок получает нескольких героев R/SR,
     * из них первые 3 уже стоят в отряде.
     */
    fun createInitialState(): GameState {
        val starterIds = listOf(
            STARTER_SHINOBI,
            STARTER_SOUL_REAPER,
            STARTER_CURSED,
            STARTER_PIRATE,
        )
        val starterHeroes = starterIds.mapNotNull { id ->
            catalog[id]?.let { tmpl ->
                OwnedHero(
                    templateId = tmpl.id,
                    level = 1,
                    stars = 0,
                    currentCooldown = 0.0,
                )
            }
        }
        val activeTeamIds = starterHeroes.map { it.templateId }
            .take(OwnedHero.MAX_TEAM_SIZE - 1)
        val synergies = SynergyBonus.calculate(
            activeTeamIds.mapNotNull { catalog[it]?.universe }
        )
        return GameState(
            stage = 1,
            gold = 250L,
            gems = 0L,
            ownedHeroes = starterHeroes,
            // Один слот оставлен свободным, чтобы игрок сразу проверил equipHeroToSlot.
            activeTeamIds = activeTeamIds,
            activeSynergies = synergies,
            lastTickTimestamp = System.currentTimeMillis(),
        )
    }

    companion object {
        const val STARTER_SHINOBI = "naruto_burst"
        const val STARTER_SOUL_REAPER = "ichigo_getsuga"
        const val STARTER_CURSED = "gojo_purple"
        const val STARTER_PIRATE = "luffy_gear"

        /**
         * 10 разноплановых героев: от R до UR, из всех пяти вселенных,
         * каждый с уникальным активным навыком.
         */
        val HEROES: List<HeroTemplate> = listOf(
            HeroTemplate(
                id = "naruto_burst",
                name = "Naruto",
                title = "Rasengan Burst",
                universe = Universe.SHINOBI,
                rarity = Rarity.R,
                baseAtk = 12.0,
                baseAtkSpeed = 1.0,
                skillName = "Rasenshuriken",
                skillMultiplier = 4.5,
                skillCooldownSec = 6.0,
            ),
            HeroTemplate(
                id = "sasuke_chidori",
                name = "Sasuke",
                title = "Chidori Fang",
                universe = Universe.SHINOBI,
                rarity = Rarity.SR,
                baseAtk = 17.0,
                baseAtkSpeed = 1.1,
                skillName = "Kirin Strike",
                skillMultiplier = 5.2,
                skillCooldownSec = 7.0,
            ),
            HeroTemplate(
                id = "ichigo_getsuga",
                name = "Ichigo",
                title = "Getsuga Fang",
                universe = Universe.SOUL_REAPER,
                rarity = Rarity.R,
                baseAtk = 13.5,
                baseAtkSpeed = 1.0,
                skillName = "Getsuga Tensho",
                skillMultiplier = 4.8,
                skillCooldownSec = 6.5,
            ),
            HeroTemplate(
                id = "byakuya_senbon",
                name = "Byakuya",
                title = "Thousand Blades",
                universe = Universe.SOUL_REAPER,
                rarity = Rarity.SSR,
                baseAtk = 22.0,
                baseAtkSpeed = 1.2,
                skillName = "Senbonzakura",
                skillMultiplier = 6.0,
                skillCooldownSec = 8.0,
            ),
            HeroTemplate(
                id = "gojo_purple",
                name = "Gojo",
                title = "Limitless Hollow",
                universe = Universe.CURSED,
                rarity = Rarity.SSR,
                baseAtk = 26.0,
                baseAtkSpeed = 1.25,
                skillName = "Hollow Purple",
                skillMultiplier = 7.5,
                skillCooldownSec = 9.0,
            ),
            HeroTemplate(
                id = "yuji_blackflash",
                name = "Yuji",
                title = "Black Flash",
                universe = Universe.CURSED,
                rarity = Rarity.R,
                baseAtk = 11.5,
                baseAtkSpeed = 1.15,
                skillName = "Divergent Fist",
                skillMultiplier = 4.2,
                skillCooldownSec = 5.5,
            ),
            HeroTemplate(
                id = "gon_jajanken",
                name = "Gon",
                title = "Jajanken Rock",
                universe = Universe.HUNTER,
                rarity = Rarity.SR,
                baseAtk = 18.0,
                baseAtkSpeed = 1.15,
                skillName = "Jajanken Rock",
                skillMultiplier = 5.6,
                skillCooldownSec = 7.5,
            ),
            HeroTemplate(
                id = "killua_godspeed",
                name = "Killua",
                title = "Godspeed",
                universe = Universe.HUNTER,
                rarity = Rarity.SR,
                baseAtk = 15.0,
                baseAtkSpeed = 1.5,
                skillName = "Godspeed Whirlwind",
                skillMultiplier = 4.4,
                skillCooldownSec = 6.0,
            ),
            HeroTemplate(
                id = "luffy_gear",
                name = "Luffy",
                title = "Gear Fifth",
                universe = Universe.PIRATE,
                rarity = Rarity.SR,
                baseAtk = 19.0,
                baseAtkSpeed = 1.1,
                skillName = "Bajrang Gun",
                skillMultiplier = 6.5,
                skillCooldownSec = 8.0,
            ),
            HeroTemplate(
                id = "zoro_ashura",
                name = "Zoro",
                title = "Asura Nine Blades",
                universe = Universe.PIRATE,
                rarity = Rarity.UR,
                baseAtk = 30.0,
                baseAtkSpeed = 1.35,
                skillName = "Ashura Ichibugin",
                skillMultiplier = 9.0,
                skillCooldownSec = 10.0,
            ),
            HeroTemplate(
                id = "abay_steppe_rift",
                name = "Abay",
                title = "Steppe Rift",
                universe = Universe.HUNTER,
                rarity = Rarity.UR,
                baseAtk = 42.0,
                baseAtkSpeed = 1.3,
                skillName = "Степной Разлом",
                skillMultiplier = 12.0,
                skillCooldownSec = 10.0,
            ),
        )
    }
}