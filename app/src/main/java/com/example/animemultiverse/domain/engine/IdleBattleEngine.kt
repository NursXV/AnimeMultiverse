package com.example.animemultiverse.domain.engine

import com.example.animemultiverse.data.repository.GameStateStorage
import com.example.animemultiverse.data.repository.HeroCatalogRepository
import com.example.animemultiverse.domain.model.DamagePopup
import com.example.animemultiverse.domain.model.Enemy
import com.example.animemultiverse.domain.model.GameState
import com.example.animemultiverse.domain.model.HeroTemplate
import com.example.animemultiverse.domain.model.OwnedHero
import com.example.animemultiverse.domain.model.Rarity
import com.example.animemultiverse.domain.model.SynergyBonus
import com.example.animemultiverse.domain.model.Universe
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.random.Random

/**
 * Ядро idle-боя.
 *
 * Движок полностью управляет состоянием боя, UI лишь читает [state]/[popups]
 * и реагирует на [events]. Анимации не хранятся в домене.
 *
 * Цикл: тик 100 мс -> откат кулдаунов -> автоатаки -> применение ультимейтов
 * при готовности -> проверка смерти врага -> спавн следующей волны.
 */
data class OfflineReward(val elapsedSeconds: Long, val goldEarned: Long, val stagesCleared: Int)

class IdleBattleEngine(
    private val catalog: HeroCatalogRepository,
    private val storage: GameStateStorage? = null,
    private val tickMillis: Long = BattleConfig.TICK_MILLIS,
    private val random: Random = Random.Default,
) {

    private val _state = MutableStateFlow(catalog.createInitialState())
    val state: StateFlow<GameState> = _state.asStateFlow()

    private val _popups = MutableStateFlow<List<DamagePopup>>(emptyList())
    val popups: StateFlow<List<DamagePopup>> = _popups.asStateFlow()

    private val _offlineReward = MutableStateFlow<OfflineReward?>(null)
    val offlineReward: StateFlow<OfflineReward?> = _offlineReward.asStateFlow()

    private val _events = MutableSharedFlow<BattleEvent>(
        replay = 0,
        extraBufferCapacity = 64,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    val events: SharedFlow<BattleEvent> = _events.asSharedFlow()

    /** Накопители автоатак по каждому герою отряда. */
    private val attackAccumulators = mutableMapOf<String, Double>()

    private val persistenceScope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    private var popupSequence = 0L
    private var elapsedSeconds = 0.0
    private var respawnTimerSeconds = 0.0
    private var manualTapCooldown = 0.0
    private var loopJob: Job? = null

    val isRunning: Boolean get() = loopJob?.isActive == true

    fun setState(newState: GameState) {
        try {
            _state.value = newState
            attackAccumulators.clear()
            respawnTimerSeconds = 0.0
        } catch (e: Exception) {
            e.printStackTrace()
            _state.value = catalog.createInitialState()
            attackAccumulators.clear()
            respawnTimerSeconds = 0.0
        }
    }

    fun claimBirthdayGift(): Boolean {
        val current = _state.value
        if (current.birthdayGiftClaimed) return false
        val updated = current.copy(gems = current.gems + 50L, birthdayGiftClaimed = true)
        _state.value = updated
        persistState(updated)
        return true
    }

    private fun persistState(state: GameState) {
        persistenceScope.launch {
            try {
                storage?.saveGameState(state)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun dismissOfflineReward() {
        _offlineReward.value = null
    }

    fun applyOfflineProgress(nowMillis: Long = System.currentTimeMillis()) {
        val current = _state.value
        val elapsed = ((nowMillis - current.lastTickTimestamp) / 1000L)
            .coerceIn(0L, MAX_OFFLINE_SECONDS)
        if (elapsed < MIN_OFFLINE_SECONDS) return

        val team = current.activeTeamIds.mapNotNull { id ->
            val owned = current.ownedHero(id) ?: return@mapNotNull null
            val template = catalog.heroById(id) ?: return@mapNotNull null
            owned to template
        }
        val dps = team.sumOf { (owned, template) ->
            val multiplier = current.activeSynergies.firstOrNull { it.universe == template.universe }?.atkMultiplier ?: 1.0
            val speed = current.activeSynergies.firstOrNull { it.universe == template.universe }?.atkSpeedMultiplier ?: 1.0
            val prestigeMultiplier = current.prestigeMultiplier
            val basic = owned.attackWith(template) * BattleConfig.BASE_ATTACKS_PER_SECOND * owned.attackSpeedWith(template) * speed * multiplier * prestigeMultiplier
            val skill = if (template.skillCooldownSec > 0.0) owned.attackWith(template) * template.skillMultiplier * multiplier * prestigeMultiplier / template.skillCooldownSec else 0.0
            basic + skill
        }
        if (dps <= 0.0) return

        val simulatedDamage = dps * elapsed * OFFLINE_EFFICIENCY
        var remainingDamage = simulatedDamage
        var stage = current.stage
        var clears = 0
        while (clears < MAX_OFFLINE_STAGE_SIMULATION) {
            val enemy = Enemy.forStage(stage)
            if (remainingDamage < enemy.maxHp) break
            remainingDamage -= enemy.maxHp
            clears++
            stage++
        }
        val goldEarned = team.let { _ ->
            val averageReward = (18L + current.stage.coerceAtLeast(1) * 5L).toDouble()
            (clears * averageReward).toLong().coerceAtLeast(0L)
        }
        val newStage = (stage - 1).coerceAtLeast(current.stage)
        val updated = current.copy(
            stage = newStage,
            enemy = Enemy.forStage(newStage),
            gold = current.gold + goldEarned,
            highestStage = maxOf(current.highestStage, newStage),
            totalGoldEarned = current.totalGoldEarned + goldEarned,
            totalKills = current.totalKills + clears,
            lastTickTimestamp = nowMillis,
        )
        _state.value = updated
        persistState(updated)
        _offlineReward.value = OfflineReward(elapsed, goldEarned, clears)
    }

    /** Запускает игровой цикл в переданной области видимости. */
    fun start(scope: CoroutineScope) {
        if (isRunning) return
        loopJob = scope.launch {
            while (isActive) {
                try {
                    val frameStart = System.currentTimeMillis()
                    advanceTick(BattleConfig.TICK_SECONDS)
                    val spent = System.currentTimeMillis() - frameStart
                    delay((tickMillis - spent).coerceAtLeast(0L))
                } catch (e: Exception) {
                    e.printStackTrace()
                    delay(1000L)
                }
            }
        }
    }

    /** Останавливает цикл, сохраняя состояние. */
    fun stop() {
        loopJob?.cancel()
        loopJob = null
    }

    // ---------------------------------------------------------------- геттеры

    fun templateFor(hero: OwnedHero): HeroTemplate? = catalog.heroById(hero.templateId)

    fun teamHeroes(): List<Pair<OwnedHero, HeroTemplate>> =
        _state.value.activeTeamIds.mapNotNull { id ->
            val owned = _state.value.ownedHero(id) ?: return@mapNotNull null
            val template = catalog.heroById(id) ?: return@mapNotNull null
            owned to template
        }

    /** Текущая суммарная атака отряда (для UI-статистики). */
    fun teamTotalAttack(): Double = teamHeroes().sumOf { (owned, template) ->
        owned.attackWith(template) * synergyMultiplierFor(template.universe) * _state.value.prestigeMultiplier
    }

    private fun synergyMultiplierFor(universe: Universe): Double =
        _state.value.activeSynergies
            .firstOrNull { it.universe == universe }
            ?.atkMultiplier ?: 1.0

    fun canPrestige(): Boolean = _state.value.stage >= PRESTIGE_REQUIRED_STAGE

    fun performPrestige(): Boolean {
        val current = _state.value
        if (current.stage < PRESTIGE_REQUIRED_STAGE) {
            _events.tryEmit(BattleEvent.ActionRejected("Перерождение доступно с 30 волны!"))
            return false
        }
        val next = current.copy(
            stage = 1,
            enemy = Enemy.forStage(1),
            gold = PRESTIGE_STARTING_GOLD,
            gems = current.gems + PRESTIGE_GEM_REWARD,
            prestigeCount = current.prestigeCount + 1,
            lastTickTimestamp = System.currentTimeMillis(),
            ownedHeroes = current.ownedHeroes.map { it.copy(currentCooldown = 0.0) },
        )
        _state.value = next
        attackAccumulators.clear()
        respawnTimerSeconds = 0.0
        manualTapCooldown = 0.0
        persistState(next)
        _events.tryEmit(BattleEvent.Prestiged(next.prestigeCount, next.prestigeMultiplier))
        return true
    }

    private fun synergySpeedFor(universe: Universe): Double =
        _state.value.activeSynergies
            .firstOrNull { it.universe == universe }
            ?.atkSpeedMultiplier ?: 1.0

    // ------------------------------------------------------------- игровой тик

    /**
     * Один шаг симуляции. Публичный для тестов и для отладки покадрово.
     *
     * @param dtSec прошедшее время в секундах
     */
    fun advanceTick(dtSec: Double = BattleConfig.TICK_SECONDS) {
        if (dtSec <= 0.0) return

        elapsedSeconds += dtSec
        manualTapCooldown = (manualTapCooldown - dtSec).coerceAtLeast(0.0)

        var current = _state.value

        // 1. Пауза между волнами: враг мёртв, ждём респавн.
        if (!current.enemy.isAlive) {
            respawnTimerSeconds -= dtSec
            if (respawnTimerSeconds <= 0.0) {
                current = spawnStage(current, current.stage + 1)
                _state.value = current
            }
            return
        }

        val team = current.activeTeamIds.mapNotNull { id ->
            val owned = current.ownedHero(id) ?: return@mapNotNull null
            val template = catalog.heroById(id) ?: return@mapNotNull null
            owned to template
        }
        if (team.isEmpty()) return

        val newPopups = mutableListOf<DamagePopup>()
        val pendingEvents = mutableListOf<BattleEvent>()

        var totalDamage = 0.0
        var enemy = current.enemy

        // 2. Автоатаки + откат и применение ультимейтов.
        val updatedHeroes = current.ownedHeroes.map { owned ->
            val slotHero = team.firstOrNull { it.first.templateId == owned.templateId }
                ?: return@map ownedHeroesFallback(owned, dtSec)

            val template = slotHero.second
            val atkMultiplier = synergyMultiplierFor(template.universe)
            val spdMultiplier = synergySpeedFor(template.universe)

            // откат ультимейта
            var cooldown = (owned.currentCooldown - dtSec).coerceAtLeast(0.0)

            // автоатака через накопитель прогресса
            val attacksPerSec =
                BattleConfig.BASE_ATTACKS_PER_SECOND * owned.attackSpeedWith(template) * spdMultiplier
            val acc = (attackAccumulators[owned.templateId] ?: 0.0) + attacksPerSec * dtSec
            val wholeAttacks = acc.toInt()
            attackAccumulators[owned.templateId] = acc - wholeAttacks

            repeat(wholeAttacks) {
                val crit = random.nextDouble() < (BattleConfig.BASE_CRIT_CHANCE + template.rarity.critChanceBonus)
                var dmg = owned.attackWith(template) * atkMultiplier * current.prestigeMultiplier
                if (crit) dmg *= BattleConfig.CRIT_DAMAGE_MULTIPLIER
                totalDamage += dmg
                if (newPopups.size < BattleConfig.MAX_POPUPS_PER_TICK) {
                    newPopups += DamagePopup(
                        id = ++popupSequence,
                        amount = dmg.toLong().coerceAtLeast(1L),
                        isCrit = crit,
                        isSkill = false,
                        xFraction = 0.25f + random.nextFloat() * 0.5f,
                    )
                }
            }

            // ультимейт при готовности
            if (cooldown <= 0.0 && template.skillCooldownSec > 0.0) {
                val skillDmg = owned.attackWith(template) * template.skillMultiplier * atkMultiplier * current.prestigeMultiplier
                totalDamage += skillDmg
                if (newPopups.size < BattleConfig.MAX_POPUPS_PER_TICK) {
                    newPopups += DamagePopup(
                        id = ++popupSequence,
                        amount = skillDmg.toLong().coerceAtLeast(1L),
                        isCrit = false,
                        isSkill = true,
                        xFraction = 0.15f + random.nextFloat() * 0.7f,
                    )
                }
                pendingEvents += BattleEvent.SkillCast(
                    heroTemplateId = template.id,
                    heroName = template.name,
                    skillName = template.skillName,
                )
                cooldown = template.skillCooldownSec
            }

            owned.copy(currentCooldown = cooldown)
        }

        // 3. Применяем урон к врагу.
        if (totalDamage > 0.0) {
            enemy = enemy.damaged(totalDamage)
        }

        var nextState = current.copy(
            ownedHeroes = updatedHeroes,
            enemy = enemy,
            lastTickTimestamp = System.currentTimeMillis(),
        )

        // 4. Смерть врага.
        if (!enemy.isAlive) {
            val wasBoss = enemy.isBoss
            nextState = nextState.copy(
                gold = nextState.gold + enemy.goldReward,
                gems = nextState.gems + enemy.gemReward,
                totalGoldEarned = nextState.totalGoldEarned + enemy.goldReward,
                totalKills = nextState.totalKills + 1,
            )
            respawnTimerSeconds = RESPAWN_DELAY_SECONDS
            attackAccumulators.clear()
            persistState(nextState)
            pendingEvents += BattleEvent.EnemyDefeated(
                stage = enemy.stage,
                goldReward = enemy.goldReward,
                gemReward = enemy.gemReward,
                wasBoss = wasBoss,
                nextStage = enemy.stage + 1,
            )
        }

        _state.value = nextState
        emitPopups(newPopups)
        pendingEvents.forEach { _events.tryEmit(it) }
    }

    private fun ownedHeroesFallback(owned: OwnedHero, dtSec: Double): OwnedHero =
        owned.copy(currentCooldown = (owned.currentCooldown - dtSec).coerceAtLeast(0.0))

    private fun spawnStage(base: GameState, stage: Int): GameState {
        attackAccumulators.clear()
        val enemy = Enemy.forStage(stage)
        val syn = SynergyBonus.calculate(
            base.activeTeamIds.mapNotNull { catalog.heroById(it)?.universe }
        )
        val next = base.copy(
            stage = stage,
            enemy = enemy,
            activeSynergies = syn,
            highestStage = maxOf(base.highestStage, stage),
            lastTickTimestamp = System.currentTimeMillis(),
            ownedHeroes = base.ownedHeroes.map { it.copy(currentCooldown = 0.0) },
        )
        persistState(next)
        return next
    }

    private fun emitPopups(newPopups: List<DamagePopup>) {
        if (newPopups.isEmpty()) return
        _popups.value = (_popups.value + newPopups).takeLast(BattleConfig.MAX_POPUPS)
    }

    /** Убирает попап после проигрывания анимации. */
    fun consumePopup(popupId: Long) {
        _popups.value = _popups.value.filterNot { it.id == popupId }
    }

    fun clearPopups() {
        _popups.value = emptyList()
    }

    // ------------------------------------------------------- действия игрока

    /**
     * Ручной тап по врагу: мгновенный урон вне игрового цикла.
     * Урон масштабируется от суммарной атаки отряда; имеет собственный кулдаун.
     */
    fun onManualAttack() {
        if (manualTapCooldown > 0.0) return
        val current = _state.value
        if (!current.enemy.isAlive) return

        val team = teamHeroes()
        if (team.isEmpty()) return

        manualTapCooldown = BattleConfig.MANUAL_TAP_COOLDOWN_SEC

        val rawAttack = team.sumOf { (owned, template) ->
            owned.attackWith(template) * synergyMultiplierFor(template.universe)
        }
        val crit = random.nextDouble() < BattleConfig.BASE_CRIT_CHANCE
        var dmg = rawAttack * current.prestigeMultiplier * BattleConfig.MANUAL_TAP_MULTIPLIER * TAP_BASELINE_TICKS
        if (crit) dmg *= BattleConfig.CRIT_DAMAGE_MULTIPLIER
        dmg = dmg.coerceAtLeast(1.0)

        val popup = DamagePopup(
            id = ++popupSequence,
            amount = dmg.toLong().coerceAtLeast(1L),
            isCrit = crit,
            isSkill = false,
            xFraction = 0.2f + random.nextFloat() * 0.6f,
        )

        val enemy = current.enemy.damaged(dmg)
        var nextState = current.copy(enemy = enemy, lastTickTimestamp = System.currentTimeMillis())

        if (!enemy.isAlive) {
            val wasBoss = enemy.isBoss
            nextState = nextState.copy(
                gold = nextState.gold + enemy.goldReward,
                gems = nextState.gems + enemy.gemReward,
                totalGoldEarned = nextState.totalGoldEarned + enemy.goldReward,
                totalKills = nextState.totalKills + 1,
            )
            respawnTimerSeconds = RESPAWN_DELAY_SECONDS
            attackAccumulators.clear()
            persistState(nextState)
            _events.tryEmit(
                BattleEvent.EnemyDefeated(
                    stage = enemy.stage,
                    goldReward = enemy.goldReward,
                    gemReward = enemy.gemReward,
                    wasBoss = wasBoss,
                    nextStage = enemy.stage + 1,
                )
            )
        }

        _state.value = nextState
        emitPopups(listOf(popup))
        _events.tryEmit(BattleEvent.DamageDealt(popup))
    }

    /**
     * Прокачка героя за золото. Каждые 5 уровней герой получает звезду.
     *
     * @return true если прокачка прошла успешно
     */
    fun upgradeHero(heroId: String): Boolean {
        val current = _state.value
        val owned = current.ownedHero(heroId)
        val template = catalog.heroById(heroId)
        if (owned == null || template == null) {
            _events.tryEmit(BattleEvent.ActionRejected("Герой не найден"))
            return false
        }
        if (owned.level >= MAX_LEVEL) {
            _events.tryEmit(BattleEvent.ActionRejected("${template.name}: максимальный уровень"))
            return false
        }

        val cost = owned.upgradeCost(template)
        if (current.gold < cost) {
            _events.tryEmit(
                BattleEvent.ActionRejected("Не хватает золота: нужно $cost")
            )
            return false
        }

        val upgraded = owned.upgraded()
        val nextState = current.copy(
            gold = current.gold - cost,
            ownedHeroes = current.ownedHeroes.map { if (it.templateId == heroId) upgraded else it },
            lastTickTimestamp = System.currentTimeMillis(),
        )
        _state.value = nextState
        persistState(nextState)
        _events.tryEmit(
            BattleEvent.HeroUpgraded(
                heroTemplateId = heroId,
                newLevel = upgraded.level,
                newStars = upgraded.stars,
                spentGold = cost,
            )
        )
        return true
    }

    /**
     * Призыв героя за кристаллы.
     *
     * Редкость выпадает по весам [RARITY_SUMMON_WEIGHTS], внутри редкости герой
     * выбирается равновероятно. Дубликат повышает звёзды уже имеющегося героя.
     *
     * @return true если призыв прошёл успешно
     */
    fun summonHero(costGems: Long = SUMMON_COST_GEMS): Boolean {
        val current = _state.value
        if (current.gems < costGems) {
            _events.tryEmit(
                BattleEvent.ActionRejected("Не хватает кристаллов: нужно $costGems")
            )
            return false
        }

        val template = rollSummonHero()
        if (template == null) {
            _events.tryEmit(BattleEvent.ActionRejected("Каталог героев пуст"))
            return false
        }

        val existing = current.ownedHero(template.id)
        val isDuplicate = existing != null
        val newStars = existing
            ?.let { (it.stars + 1).coerceAtMost(OwnedHero.MAX_STARS) }
            ?: 0

        val updatedHeroes = if (existing != null) {
            current.ownedHeroes.map {
                if (it.templateId == template.id) it.copy(stars = newStars) else it
            }
        } else {
            current.ownedHeroes + OwnedHero(
                templateId = template.id,
                level = 1,
                stars = 0,
                currentCooldown = 0.0,
            )
        }

        val nextState = current.copy(
            gems = current.gems - costGems,
            ownedHeroes = updatedHeroes,
            lastTickTimestamp = System.currentTimeMillis(),
        )
        _state.value = nextState
        persistState(nextState)

        _events.tryEmit(
            BattleEvent.HeroSummoned(
                heroTemplateId = template.id,
                heroName = template.name,
                rarity = template.rarity,
                isDuplicate = isDuplicate,
                newStars = newStars,
                spentGems = costGems,
            )
        )
        return true
    }

    /** Взвешенный ролл героя: сначала редкость, затем равномерно внутри неё. */
    private fun rollSummonHero(): HeroTemplate? {
        val all = catalog.allHeroes()
        if (all.isEmpty()) return null

        val roll = random.nextDouble() * RARITY_SUMMON_WEIGHTS.values.sum()
        var accumulated = 0.0
        var picked: Rarity? = null
        for ((rarity, weight) in RARITY_SUMMON_WEIGHTS.entries) {
            accumulated += weight
            if (roll < accumulated) {
                picked = rarity
                break
            }
        }

        val pool = all
            .filter { it.rarity == (picked ?: Rarity.R) }
            .ifEmpty { all }
        return pool[random.nextInt(pool.size)]
    }

    /**
     * Ставит героя в слот отряда (0..3). Если герой уже стоит в другом слоте —
     * слоты меняются местами. Если слот выходит за размер отряда — отряд расширяется.
     */
    fun equipHeroToSlot(heroId: String, slotIndex: Int): Boolean {
        val current = _state.value
        if (catalog.heroById(heroId) == null) return false
        if (current.ownedHero(heroId) == null) {
            _events.tryEmit(BattleEvent.ActionRejected("Герой не принадлежит вам"))
            return false
        }
        if (slotIndex < 0 || slotIndex >= OwnedHero.MAX_TEAM_SIZE) {
            _events.tryEmit(BattleEvent.ActionRejected("Неверный слот отряда"))
            return false
        }

        val slots = current.activeTeamIds.toMutableList()
        while (slots.size < OwnedHero.MAX_TEAM_SIZE) {
            val nextHero = current.ownedHeroes
                .map { it.templateId }
                .firstOrNull { it !in slots }
            if (nextHero == null) break
            slots.add(nextHero)
        }

        val existingIndex = slots.indexOf(heroId)
        if (existingIndex >= 0) {
            val displaced = slots[slotIndex]
            slots[slotIndex] = heroId
            slots[existingIndex] = displaced
        } else {
            slots[slotIndex] = heroId
        }

        val teamIds = slots.distinct().take(OwnedHero.MAX_TEAM_SIZE)
        val synergies = SynergyBonus.calculate(
            teamIds.mapNotNull { catalog.heroById(it)?.universe }
        )

        val nextState = current.copy(
            activeTeamIds = teamIds,
            activeSynergies = synergies,
            lastTickTimestamp = System.currentTimeMillis(),
        )
        _state.value = nextState
        persistState(nextState)
        return true
    }

    companion object {
        const val RESPAWN_DELAY_SECONDS: Double = 0.6
        const val PRESTIGE_REQUIRED_STAGE: Int = 30
        private const val PRESTIGE_STARTING_GOLD: Long = 250L
        private const val PRESTIGE_GEM_REWARD: Long = 15L

        /** Максимальный уровень героя. */
        const val MAX_LEVEL: Int = 100

        /** Множитель урона тапа относительно тика автоатак отряда. */
        const val TAP_BASELINE_TICKS: Double = 3.0

        /** Стоимость одного призыва героя в кристаллах. */
        const val SUMMON_COST_GEMS: Long = 10L
        private const val MAX_OFFLINE_SECONDS = 28_800L
        private const val MIN_OFFLINE_SECONDS = 30L
        private const val OFFLINE_EFFICIENCY = 0.4
        private const val MAX_OFFLINE_STAGE_SIMULATION = 100_000

        /** Веса выпадения редкостей при призыве (сумма = 1.0). */
        val RARITY_SUMMON_WEIGHTS: Map<Rarity, Double> = linkedMapOf(
            Rarity.R to 0.55,
            Rarity.SR to 0.30,
            Rarity.SSR to 0.12,
            Rarity.UR to 0.03,
        )
    }
}
