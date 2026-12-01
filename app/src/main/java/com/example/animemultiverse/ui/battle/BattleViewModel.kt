package com.example.animemultiverse.ui.battle

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.animemultiverse.data.repository.GameStateStorage
import com.example.animemultiverse.data.repository.HeroCatalogRepository
import com.example.animemultiverse.domain.engine.BattleEvent
import com.example.animemultiverse.domain.engine.IdleBattleEngine
import com.example.animemultiverse.domain.model.DamagePopup
import com.example.animemultiverse.domain.model.GameState
import com.example.animemultiverse.domain.model.HeroTemplate
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Мост между движком боя и Compose. Держит движок живым в пределах
 * [viewModelScope], пробрасывает действия игрока и события в UI.
 */
class BattleViewModel(
    application: Application,
) : AndroidViewModel(application) {

    private val catalog = HeroCatalogRepository()
    private val storage = GameStateStorage(application, catalog)
    private val engine = IdleBattleEngine(catalog, storage = storage)

    /** Основное состояние боя. */
    val state: StateFlow<GameState> = engine.state

    /** Активные попапы урона. */
    val popups: StateFlow<List<DamagePopup>> = engine.popups
    val offlineReward = engine.offlineReward

    private val _lastSummonedHero = MutableStateFlow<BattleEvent.HeroSummoned?>(null)
    val lastSummonedHero: StateFlow<BattleEvent.HeroSummoned?> = _lastSummonedHero.asStateFlow()

    private val _birthdayGiftDialog = MutableStateFlow(false)
    val birthdayGiftDialog: StateFlow<Boolean> = _birthdayGiftDialog.asStateFlow()

    private val _toast = MutableStateFlow<String?>(null)
    val toast: StateFlow<String?> = _toast.asStateFlow()

    private var toastClearJob: Job? = null

    /** Каталог для экрана прокачки/команды. */
    val catalogHeroes: List<HeroTemplate> = catalog.allHeroes()

    init {
        viewModelScope.launch {
            val savedState = try {
                storage.loadGameState()
            } catch (e: Exception) {
                e.printStackTrace()
                catalog.createInitialState()
            }
            try {
                engine.setState(savedState)
                if (!savedState.birthdayGiftClaimed && engine.claimBirthdayGift()) {
                    _birthdayGiftDialog.value = true
                }
                engine.applyOfflineProgress()
            } catch (e: Exception) {
                e.printStackTrace()
                engine.setState(catalog.createInitialState())
            }
            try {
                engine.start(viewModelScope)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        observeEvents()
    }

    private fun observeEvents() {
        viewModelScope.launch {
            try {
                engine.events.collect { event ->
                    when (event) {
                        is BattleEvent.ActionRejected -> _toast.value = event.reason
                        is BattleEvent.HeroUpgraded -> _toast.value =
                            "Уровень ${event.newLevel} · звезды ${event.newStars}"
                        is BattleEvent.HeroSummoned -> {
                            _lastSummonedHero.value = event
                            _toast.value = if (event.isDuplicate) {
                                "ДУБЛИКАТ [${event.rarity.displayName}]: ${event.heroName} ★${event.newStars}!"
                            } else {
                                "ПРИЗЫВ [${event.rarity.displayName}]: ${event.heroName}!"
                            }
                        }
                        is BattleEvent.SkillCast -> _toast.value = "${event.skillName}!"
                        is BattleEvent.Prestiged -> _toast.value =
                            "ПЕРЕРОЖДЕНИЕ #${event.count}! Урон x${"%.2f".format(event.multiplier)}"
                        is BattleEvent.EnemyDefeated -> {
                            _toast.value = if (event.wasBoss) {
                                "БОСС ПОВЕРЖЕН! +${event.gemReward} кристаллов"
                            } else {
                                "Волна ${event.stage} очищена · +${event.goldReward} золота"
                            }
                        }
                        is BattleEvent.DamageDealt -> Unit
                    }
                    scheduleToastClear()
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun scheduleToastClear() {
        toastClearJob?.cancel()
        toastClearJob = viewModelScope.launch {
            delay(TOAST_DURATION_MILLIS)
            _toast.value = null
        }
    }

    fun onManualAttack() = engine.onManualAttack()

    fun onUpgradeHero(heroId: String) {
        engine.upgradeHero(heroId)
    }

    fun onSummonHero() {
        engine.summonHero()
    }

    fun onEquipHero(heroId: String, slotIndex: Int) {
        engine.equipHeroToSlot(heroId, slotIndex)
    }

    fun onPrestige() = engine.performPrestige()

    fun onDismissBirthdayGift() {
        _birthdayGiftDialog.value = false
    }

    fun onDismissOfflineReward() = engine.dismissOfflineReward()

    fun onPopupConsumed(popupId: Long) = engine.consumePopup(popupId)

    fun dismissSummonResult() {
        _lastSummonedHero.value = null
    }

    fun templateFor(templateId: String): HeroTemplate? = catalog.heroById(templateId)

    fun clearToast() {
        _toast.value = null
    }

    override fun onCleared() {
        try {
            engine.stop()
        } catch (e: Exception) {
            e.printStackTrace()
        }
        super.onCleared()
    }

    companion object {
        /** Сколько живёт строка-статус в UI. */
        private const val TOAST_DURATION_MILLIS: Long = 1_600L
    }
}
