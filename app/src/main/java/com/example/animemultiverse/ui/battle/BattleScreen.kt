package com.example.animemultiverse.ui.battle

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.animemultiverse.domain.engine.BattleEvent
import com.example.animemultiverse.domain.engine.IdleBattleEngine
import com.example.animemultiverse.domain.model.DamagePopup
import com.example.animemultiverse.domain.model.Enemy
import com.example.animemultiverse.domain.model.GameState
import com.example.animemultiverse.domain.model.HeroTemplate
import com.example.animemultiverse.domain.model.OwnedHero
import com.example.animemultiverse.ui.theme.AnimeMultiverseTheme
import com.example.animemultiverse.ui.theme.CritDamage
import com.example.animemultiverse.ui.theme.NeonCyan
import com.example.animemultiverse.ui.theme.NeonGold
import com.example.animemultiverse.ui.theme.NeonLime
import com.example.animemultiverse.ui.theme.NeonMagenta
import com.example.animemultiverse.ui.theme.NeonSurface
import com.example.animemultiverse.ui.theme.NeonSurfaceElevated
import com.example.animemultiverse.ui.theme.NeonViolet
import com.example.animemultiverse.ui.theme.NeonVoid
import com.example.animemultiverse.ui.theme.NormalDamage
import com.example.animemultiverse.ui.theme.SkillDamage
import com.example.animemultiverse.ui.theme.TextPrimary
import com.example.animemultiverse.ui.theme.TextSecondary

/**
 * Основной экран боя. Показывает волну, врага, попапы урона,
 * активный отряд с кулдаунами ультимейтов и кнопку прокачки.
 */
@Composable
fun BattleScreen(
    modifier: Modifier = Modifier,
    viewModel: BattleViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val popups by viewModel.popups.collectAsStateWithLifecycle()
    val toast by viewModel.toast.collectAsStateWithLifecycle()
    val lastSummonedHero by viewModel.lastSummonedHero.collectAsStateWithLifecycle()
    val offlineReward by viewModel.offlineReward.collectAsStateWithLifecycle()
    val birthdayGiftDialog by viewModel.birthdayGiftDialog.collectAsStateWithLifecycle()

    BattleScreenContent(
        state = state,
        popups = popups,
        toast = toast,
        lastSummonedHero = lastSummonedHero,
        offlineReward = offlineReward,
        onDismissOfflineReward = viewModel::onDismissOfflineReward,
        showBirthdayGift = birthdayGiftDialog,
        onDismissBirthdayGift = viewModel::onDismissBirthdayGift,
        catalogHeroes = viewModel.catalogHeroes,
        templateFor = viewModel::templateFor,
        onManualAttack = viewModel::onManualAttack,
        onUpgradeHero = viewModel::onUpgradeHero,
        onSummonHero = viewModel::onSummonHero,
        onEquipHero = viewModel::onEquipHero,
        onPopupConsumed = viewModel::onPopupConsumed,
        onDismissSummonResult = viewModel::dismissSummonResult,
        onPrestige = viewModel::onPrestige,
        modifier = modifier,
    )
}

@Composable
fun BattleScreenContent(
    state: GameState,
    popups: List<DamagePopup>,
    toast: String?,
    lastSummonedHero: BattleEvent.HeroSummoned? = null,
    offlineReward: com.example.animemultiverse.domain.engine.OfflineReward? = null,
    onDismissOfflineReward: () -> Unit = {},
    showBirthdayGift: Boolean = false,
    onDismissBirthdayGift: () -> Unit = {},
    catalogHeroes: List<HeroTemplate>,
    templateFor: (String) -> HeroTemplate?,
    onManualAttack: () -> Unit,
    onUpgradeHero: (String) -> Unit,
    onSummonHero: () -> Unit,
    onEquipHero: (String, Int) -> Unit,
    onPopupConsumed: (Long) -> Unit,
    onDismissSummonResult: () -> Unit = {},
    onPrestige: () -> Boolean = { false },
    modifier: Modifier = Modifier,
) {
    var showStats by remember { mutableStateOf(false) }
    val leadHeroId = state.activeTeamIds.firstOrNull()
    val leadTemplate = leadHeroId?.let(templateFor)
    val leadOwned = leadHeroId?.let(state::ownedHero)
    val upgradeLabel = if (leadTemplate != null && leadOwned != null) {
        "ПРОКАЧАТЬ: ${leadTemplate.name} · Lv.${leadOwned.level}"
    } else {
        "ПРОКАЧАТЬ ГЕРОЯ"
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(NeonVoid, NeonSurface, NeonVoid)
                )
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        StageHeader(state = state, onStatsClick = { showStats = true })
        EnemyCard(
            enemy = state.enemy,
            popups = popups,
            onEnemyTap = onManualAttack,
            onPopupConsumed = onPopupConsumed,
            modifier = Modifier.weight(1f),
        )
        ToastLine(toast = toast)
        ActiveTeamRow(
            state = state,
            templateFor = templateFor,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Button(
                onClick = { leadHeroId?.let(onUpgradeHero) },
                modifier = Modifier.weight(1.15f),
                colors = ButtonDefaults.buttonColors(
                    containerColor = NeonViolet,
                    contentColor = Color.White,
                ),
                shape = RoundedCornerShape(14.dp),
            ) {
                Text(
                    text = upgradeLabel,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(vertical = 6.dp),
                    maxLines = 1,
                )
            }
            Button(
                onClick = onSummonHero,
                modifier = Modifier.weight(1f),
                enabled = state.gems >= IdleBattleEngine.SUMMON_COST_GEMS,
                colors = ButtonDefaults.buttonColors(
                    containerColor = NeonCyan,
                    contentColor = NeonVoid,
                    disabledContainerColor = NeonSurfaceElevated,
                    disabledContentColor = TextSecondary,
                ),
                shape = RoundedCornerShape(14.dp),
            ) {
                Text(
                    text = "ПРИЗЫВ · ${IdleBattleEngine.SUMMON_COST_GEMS} 💎",
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(vertical = 6.dp),
                    maxLines = 1,
                )
            }
        }
        HeroUpgradeList(
            state = state,
            catalogHeroes = catalogHeroes,
            onUpgradeHero = onUpgradeHero,
            onEquipHero = onEquipHero,
            modifier = Modifier.weight(0.9f),
        )
    }

    if (showStats) {
        StatsPrestigeDialog(state, templateFor, onPrestige) { showStats = false }
    }

    if (showBirthdayGift) {
        BirthdayGiftDialog(onDismissBirthdayGift)
    }

    if (offlineReward != null) {
        OfflineRewardDialog(offlineReward, onDismissOfflineReward)
    }
    if (lastSummonedHero != null) {
        SummonResultDialog(
            event = lastSummonedHero,
            template = templateFor(lastSummonedHero.heroTemplateId),
            onDismiss = onDismissSummonResult,
        )
    }
}

@Composable
private fun BirthdayGiftDialog(onClaim: () -> Unit) {
    Dialog(onDismissRequest = onClaim) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(Brush.verticalGradient(listOf(NeonViolet, NeonVoid)))
                .border(1.dp, NeonGold, RoundedCornerShape(24.dp))
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text("🎁", fontSize = 48.sp)
            Text(
                "С ДНЁМ РОЖДЕНИЯ, ABAY!",
                color = NeonGold,
                fontSize = 22.sp,
                fontWeight = FontWeight.Black,
                textAlign = TextAlign.Center,
            )
            Text(
                "От друга — самые тёплые поздравления! Пусть впереди будут только победы.",
                color = TextPrimary,
                textAlign = TextAlign.Center,
            )
            Text(
                "+50 💎 кристаллов уже начислены! В призыве тебя ждёт именной UR-герой Abay с ультой «Степной Разлом».",
                color = NeonCyan,
                textAlign = TextAlign.Center,
                fontWeight = FontWeight.SemiBold,
            )
            Button(
                onClick = onClaim,
                colors = ButtonDefaults.buttonColors(containerColor = NeonGold, contentColor = NeonVoid),
                shape = RoundedCornerShape(14.dp),
            ) {
                Text("ЗАБРАТЬ ПОДАРОК", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun StatsPrestigeDialog(
    state: GameState,
    templateFor: (String) -> HeroTemplate?,
    onPrestige: () -> Boolean,
    onDismiss: () -> Unit,
) {
    val dps = state.activeTeamIds.sumOf { id ->
        val owned = state.ownedHero(id) ?: return@sumOf 0.0
        val template = templateFor(id) ?: return@sumOf 0.0
        owned.attackWith(template) * template.skillMultiplier * state.prestigeMultiplier
    }
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(NeonSurfaceElevated)
                .border(2.dp, NeonMagenta, RoundedCornerShape(24.dp))
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("СТАТЫ И ПЕРЕРОЖДЕНИЕ", color = NeonMagenta, fontWeight = FontWeight.Black)
            Text("СИНЕРГИИ ОТРЯДА", color = NeonCyan, fontWeight = FontWeight.Bold)
            if (state.activeSynergies.isEmpty()) {
                Text("Собери 2+ героев одной вселенной для бонуса", color = TextSecondary)
            } else {
                state.activeSynergies.forEach { Text("• ${it.description}", color = TextPrimary) }
            }
            Text("ОБЩАЯ СТАТИСТИКА", color = NeonCyan, fontWeight = FontWeight.Bold)
            Text("DPS отряда: ${"%.1f".format(dps)}", color = TextPrimary)
            Text("Множитель перерождения: x${"%.2f".format(state.prestigeMultiplier)}", color = NeonGold)
            Text("Рекорд волны: ${state.highestStage}\nУбито врагов: ${state.totalKills}\nЗаработано золота: ${state.totalGoldEarned}", color = TextSecondary)
            Button(
                onClick = { if (onPrestige()) onDismiss() },
                enabled = state.stage >= IdleBattleEngine.PRESTIGE_REQUIRED_STAGE,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = NeonMagenta),
            ) {
                Text("ПЕРЕРОЖДЕНИЕ (+25% УРОНА и +15 💎)", color = Color.White, fontWeight = FontWeight.Bold)
            }
            Text("Доступно с 30 волны", color = TextSecondary, fontSize = 12.sp)
        }
    }
}

@Composable
private fun OfflineRewardDialog(reward: com.example.animemultiverse.domain.engine.OfflineReward, onDismiss: () -> Unit) {
    val hours = reward.elapsedSeconds / 3600
    val minutes = (reward.elapsedSeconds % 3600) / 60
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NeonSurfaceElevated,
        titleContentColor = NeonCyan,
        textContentColor = TextPrimary,
        title = { Text("С ВОЗВРАЩЕНИЕМ!", fontWeight = FontWeight.Black) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Пока вас не было: ${hours}ч ${minutes}мин", color = TextSecondary)
                Text("+${reward.goldEarned} золота", color = NeonGold, fontWeight = FontWeight.Bold)
                Text("Пройдено волн: ${reward.stagesCleared}", color = NeonCyan)
            }
        },
        confirmButton = {
            Button(onClick = onDismiss, colors = ButtonDefaults.buttonColors(containerColor = NeonMagenta)) {
                Text("ЗАБРАТЬ", color = Color.White, fontWeight = FontWeight.Bold)
            }
        },
    )
}

@Composable
private fun SummonResultDialog(
    event: BattleEvent.HeroSummoned,
    template: HeroTemplate?,
    onDismiss: () -> Unit,
) {
    val rarityColor = Color(event.rarity.colorArgb)
    val universeColor = template?.let { Color(it.universe.colorArgb) } ?: rarityColor

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(
                    Brush.verticalGradient(listOf(universeColor.copy(alpha = 0.28f), NeonSurfaceElevated))
                )
                .border(2.dp, rarityColor, RoundedCornerShape(28.dp))
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = template?.universe?.emblem ?: "✦",
                fontSize = 52.sp,
                color = universeColor,
                fontWeight = FontWeight.Black,
            )
            Text(
                text = if (event.isDuplicate) "ДУБЛИКАТ · ★${event.newStars}!" else "НОВЫЙ ГЕРОЙ!",
                color = NeonGold,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.5.sp,
            )
            Text(
                text = event.heroName,
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary,
                fontWeight = FontWeight.Black,
                textAlign = TextAlign.Center,
            )
            Text(
                text = "${template?.universe?.displayName ?: "UNKNOWN"} · ${event.rarity.displayName}",
                color = rarityColor,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
            )
            if (template != null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(NeonVoid.copy(alpha = 0.55f))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text("ATK  ${template.effectiveBaseAtk.toLong()}", color = TextPrimary)
                    Text(
                        "УЛЬТА  ${template.skillName} · x${"%.1f".format(template.skillMultiplier)}",
                        color = SkillDamage,
                        fontWeight = FontWeight.Bold,
                    )
                    Text("Перезарядка: ${"%.1f".format(template.skillCooldownSec)} сек", color = TextSecondary)
                }
            }
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = rarityColor),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("КРУТО!", color = NeonVoid, fontWeight = FontWeight.Black)
            }
        }
    }
}

@Composable
private fun StageHeader(state: GameState, onStatsClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column {
            Text(
                text = "WAVE ${state.stage}",
                style = MaterialTheme.typography.headlineLarge,
                color = NeonCyan,
            )
            Text(
                text = "Рекорд: ${state.highestStage}",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "СТАТЫ",
                color = NeonMagenta,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(NeonMagenta.copy(alpha = 0.14f))
                    .border(1.dp, NeonMagenta, RoundedCornerShape(10.dp))
                    .clickable(onClick = onStatsClick)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
            )
            CurrencyChip(text = state.gold.toString(), color = NeonGold)
            CurrencyChip(text = state.gems.toString(), color = NeonCyan)
        }
    }
}

@Composable
private fun CurrencyChip(text: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(NeonSurfaceElevated)
            .border(1.dp, color.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = color,
        )
    }
}

// ------------------------------------------------------------------ враг

@Composable
private fun EnemyCard(
    enemy: Enemy,
    popups: List<DamagePopup>,
    onEnemyTap: () -> Unit,
    onPopupConsumed: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = if (enemy.isBoss) NeonMagenta else NeonCyan
    val animatedHp by animateFloatAsState(
        targetValue = enemy.hpFraction,
        animationSpec = tween(durationMillis = 180),
        label = "enemyHp",
    )
    val isRespawning = enemy.currentHp <= 0.0
    var cardWidthPx by remember { mutableIntStateOf(0) }
    val shakeX = remember { Animatable(0f) }
    val haptic = LocalHapticFeedback.current
    val knownPopupIds = remember { mutableSetOf<Long>() }

    LaunchedEffect(popups) {
        val newPopups = popups.filter { knownPopupIds.add(it.id) }
        if (newPopups.isNotEmpty()) {
            shakeX.animateTo(-3f, tween(35))
            shakeX.animateTo(3f, tween(55))
            shakeX.animateTo(-2f, tween(45))
            shakeX.animateTo(0f, tween(65))
            if (newPopups.any { it.isCrit || it.isSkill }) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer { translationX = shakeX.value }
            .clip(RoundedCornerShape(20.dp))
            .background(NeonSurfaceElevated)
            .border(1.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onEnemyTap()
            }
            .onSizeChanged { cardWidthPx = it.width },
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = if (enemy.isBoss) "BOSS" else "ENEMY",
                style = MaterialTheme.typography.labelSmall,
                color = accent,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = enemy.name,
                style = MaterialTheme.typography.headlineSmall,
                color = TextPrimary,
                textAlign = TextAlign.Center,
            )
            if (isRespawning) {
                Text(
                    text = "SUMMONING NEXT WAVE...",
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    textAlign = TextAlign.Center,
                )
            } else {
                HpBar(
                    fraction = animatedHp,
                    color = if (enemy.isBoss) NeonMagenta else NeonLime,
                )
                Text(
                    text = "${enemy.currentHp.toLong()} / ${enemy.maxHp.toLong()}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                )
            }
        }

        // Попапы урона поверх карточки
        popups.forEach { popup ->
            key(popup.id) {
                val progress = remember { Animatable(0f) }
                LaunchedEffect(popup.id) {
                    progress.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(
                            durationMillis = popup.lifetimeMillis.toInt(),
                            easing = LinearEasing,
                        ),
                    )
                    onPopupConsumed(popup.id)
                }
                val color = when {
                    popup.isSkill -> SkillDamage
                    popup.isCrit -> CritDamage
                    else -> NormalDamage
                }
                Text(
                    text = popup.displayText,
                    color = color,
                    fontWeight = FontWeight.Black,
                    fontSize = if (popup.isCrit || popup.isSkill) 22.sp else 16.sp,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .graphicsLayer {
                            // Раскладываем попапы по ширине карточки: 10%..70%
                            val spreadStart = cardWidthPx * 0.10f
                            val spreadWidth = cardWidthPx * 0.60f
                            translationX = spreadStart +
                                spreadWidth * popup.xFraction.coerceIn(0f, 1f)
                            translationY = 40.dp.toPx() + progress.value * 120.dp.toPx()
                            alpha = 1f - progress.value
                            scaleX = 1f + (1f - progress.value) * 0.25f
                            scaleY = scaleX
                        },
                )
            }
        }
    }
}

@Composable
private fun HpBar(fraction: Float, color: Color) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(12.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(NeonVoid),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        listOf(color.copy(alpha = 0.7f), color)
                    )
                ),
        )
    }
}

@Composable
private fun ToastLine(toast: String?) {
    if (toast == null) {
        Spacer(modifier = Modifier.height(0.dp))
        return
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(NeonCyan.copy(alpha = 0.12f))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = toast,
            style = MaterialTheme.typography.labelSmall,
            color = NeonCyan,
            textAlign = TextAlign.Center,
        )
    }
}

// ------------------------------------------------------------- активный отряд

@Composable
private fun ActiveTeamRow(
    state: GameState,
    templateFor: (String) -> HeroTemplate?,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        repeat(OwnedHero.MAX_TEAM_SIZE) { slot ->
            val heroId = state.activeTeamIds.getOrNull(slot)
            val owned = heroId?.let(state::ownedHero)
            val template = heroId?.let(templateFor)
            Box(modifier = Modifier.weight(1f)) {
                HeroSlot(
                    owned = owned,
                    template = template,
                    slotIndex = slot,
                )
            }
        }
    }
}

@Composable
private fun HeroSlot(
    owned: OwnedHero?,
    template: HeroTemplate?,
    slotIndex: Int,
) {
    val accent = template?.rarity?.let { Color(it.colorArgb) } ?: NeonVoid
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(NeonSurfaceElevated)
            .border(1.dp, accent.copy(alpha = if (template == null) 0.2f else 0.7f), RoundedCornerShape(14.dp))
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = template?.universe?.emblem ?: "+",
            fontSize = 20.sp,
            color = if (template == null) TextSecondary else accent,
            fontWeight = FontWeight.Black,
        )
        Text(
            text = template?.name ?: "Пусто",
            style = MaterialTheme.typography.labelSmall,
            color = if (template == null) TextSecondary else TextPrimary,
            maxLines = 1,
        )
        if (owned != null && template != null) {
            Text(
                text = "Lv.${owned.level} · ${template.rarity.displayName}",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
                maxLines = 1,
            )
            CooldownBar(
                progress = owned.cooldownProgress(template),
                ready = owned.isSkillReady,
            )
        } else {
            Text(
                text = "slot ${slotIndex + 1}",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
            )
        }
    }
}

@Composable
private fun CooldownBar(progress: Float, ready: Boolean) {
    val animated by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(120),
        label = "cooldown",
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(NeonVoid),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(animated.coerceIn(0f, 1f))
                .fillMaxSize()
                .background(if (ready) NeonGold else NeonViolet),
        )
    }
}

// ---------------------------------------------------------------- прокачка

@Composable
private fun HeroUpgradeList(
    state: GameState,
    catalogHeroes: List<HeroTemplate>,
    onUpgradeHero: (String) -> Unit,
    onEquipHero: (String, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val ownedIds = state.ownedHeroes.map { it.templateId }.toSet()
    val visibleHeroes = catalogHeroes.filter { it.id in ownedIds }

    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(items = visibleHeroes, key = { it.id }) { template ->
            val owned = state.ownedHero(template.id)
            HeroUpgradeRow(
                template = template,
                owned = owned,
                gold = state.gold,
                inTeam = state.isInActiveTeam(template.id),
                onUpgrade = { onUpgradeHero(template.id) },
                onEquip = {
                    val slot = state.firstFreeSlotIndex()
                    onEquipHero(template.id, if (slot >= 0) slot else 0)
                },
            )
        }
    }
}

@Composable
private fun HeroUpgradeRow(
    template: HeroTemplate,
    owned: OwnedHero?,
    gold: Long,
    inTeam: Boolean,
    onUpgrade: () -> Unit,
    onEquip: () -> Unit,
) {
    val accent = Color(template.rarity.colorArgb)
    val cost = owned?.upgradeCost(template) ?: 0L
    val canAfford = gold >= cost

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(NeonSurface)
            .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(accent.copy(alpha = 0.18f))
                .border(1.dp, accent, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = template.universe.emblem,
                color = accent,
                fontWeight = FontWeight.Black,
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "${template.name} · ${template.rarity.displayName}",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                maxLines = 1,
            )
            Text(
                text = owned?.let { "Lv.${it.level}  ★${it.stars}" } ?: "Не получен",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
            )
        }

        SmallActionButton(
            label = if (inTeam) "В БОЮ" else "В СЛОТ",
            color = if (inTeam) NeonLime else NeonCyan,
            enabled = !inTeam,
            onClick = onEquip,
        )
        SmallActionButton(
            label = "$cost G",
            color = if (canAfford) NeonGold else TextSecondary,
            enabled = canAfford && owned != null,
            onClick = onUpgrade,
        )
    }
}

@Composable
private fun SmallActionButton(
    label: String,
    color: Color,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(color.copy(alpha = if (enabled) 0.18f else 0.06f))
            .border(1.dp, color.copy(alpha = if (enabled) 0.9f else 0.25f), RoundedCornerShape(10.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (enabled) color else color.copy(alpha = 0.4f),
            fontWeight = FontWeight.Bold,
        )
    }
}

@Preview(showBackground = true, widthDp = 400, heightDp = 900)
@Composable
private fun BattleScreenPreview() {
    val catalog = com.example.animemultiverse.data.repository.HeroCatalogRepository()
    val state = catalog.createInitialState()
    AnimeMultiverseTheme {
        BattleScreenContent(
            state = state,
            popups = emptyList(),
            toast = "Волна 1 очищена · +23 золота",
            catalogHeroes = catalog.allHeroes(),
            templateFor = catalog::heroById,
            onManualAttack = {},
            onUpgradeHero = {},
            onSummonHero = {},
            onEquipHero = { _, _ -> },
            onPopupConsumed = {},
        )
    }
}