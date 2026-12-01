package com.example.animemultiverse.data.repository

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.animemultiverse.domain.model.Enemy
import com.example.animemultiverse.domain.model.GameState
import com.example.animemultiverse.domain.model.OwnedHero
import com.example.animemultiverse.domain.model.SynergyBonus
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject

private val Context.dataStore by preferencesDataStore(name = "game_progress_prefs")

class GameStateStorage(
    context: Context,
    private val catalog: HeroCatalogRepository
) {
    private val appContext = context.applicationContext

    private object PreferencesKeys {
        val STAGE = longPreferencesKey("stage")
        val HIGHEST_STAGE = longPreferencesKey("highest_stage")
        val GOLD = longPreferencesKey("gold")
        val GEMS = longPreferencesKey("gems")
        val TOTAL_GOLD_EARNED = longPreferencesKey("total_gold_earned")
        val TOTAL_KILLS = longPreferencesKey("total_kills")
        val OWNED_HEROES_JSON = stringPreferencesKey("owned_heroes_json")
        val ACTIVE_TEAM_IDS_JSON = stringPreferencesKey("active_team_ids_json")
        val LAST_TICK_TIMESTAMP = longPreferencesKey("last_tick_timestamp")
    }

    suspend fun saveGameState(state: GameState) {
        try {
            appContext.dataStore.edit { prefs ->
                prefs[PreferencesKeys.STAGE] = state.stage.toLong()
                prefs[PreferencesKeys.HIGHEST_STAGE] = state.highestStage.toLong()
                prefs[PreferencesKeys.GOLD] = state.gold
                prefs[PreferencesKeys.GEMS] = state.gems
                prefs[PreferencesKeys.TOTAL_GOLD_EARNED] = state.totalGoldEarned
                prefs[PreferencesKeys.TOTAL_KILLS] = state.totalKills
                prefs[PreferencesKeys.LAST_TICK_TIMESTAMP] = state.lastTickTimestamp

                val heroesArray = JSONArray()
                for (hero in state.ownedHeroes) {
                    val obj = JSONObject().apply {
                        put("templateId", hero.templateId)
                        put("level", hero.level)
                        put("stars", hero.stars)
                        put("currentCooldown", hero.currentCooldown)
                    }
                    heroesArray.put(obj)
                }
                prefs[PreferencesKeys.OWNED_HEROES_JSON] = heroesArray.toString()

                val teamArray = JSONArray()
                for (id in state.activeTeamIds) {
                    teamArray.put(id)
                }
                prefs[PreferencesKeys.ACTIVE_TEAM_IDS_JSON] = teamArray.toString()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    suspend fun loadGameState(): GameState {
        return try {
            val prefs = appContext.dataStore.data.first()
            if (!prefs.contains(PreferencesKeys.STAGE)) {
                return catalog.createInitialState()
            }

            val stage = prefs[PreferencesKeys.STAGE]?.toInt() ?: 1
            val highestStage = prefs[PreferencesKeys.HIGHEST_STAGE]?.toInt() ?: stage
            val gold = prefs[PreferencesKeys.GOLD] ?: 0L
            val gems = prefs[PreferencesKeys.GEMS] ?: 0L
            val totalGoldEarned = prefs[PreferencesKeys.TOTAL_GOLD_EARNED] ?: 0L
            val totalKills = prefs[PreferencesKeys.TOTAL_KILLS] ?: 0L
            val lastTickTimestamp = prefs[PreferencesKeys.LAST_TICK_TIMESTAMP]
                ?: System.currentTimeMillis()

            val heroesJsonStr = prefs[PreferencesKeys.OWNED_HEROES_JSON] ?: "[]"
            val ownedHeroes = mutableListOf<OwnedHero>()
            try {
                val jsonArray = JSONArray(heroesJsonStr)
                for (i in 0 until jsonArray.length()) {
                    val obj = jsonArray.optJSONObject(i) ?: continue
                    val templateId = obj.optString("templateId")
                    if (templateId.isNotEmpty()) {
                        ownedHeroes.add(
                            OwnedHero(
                                templateId = templateId,
                                level = obj.optInt("level", 1),
                                stars = obj.optInt("stars", 0),
                                currentCooldown = obj.optDouble("currentCooldown", 0.0)
                            )
                        )
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }

            val teamJsonStr = prefs[PreferencesKeys.ACTIVE_TEAM_IDS_JSON] ?: "[]"
            val activeTeamIds = mutableListOf<String>()
            try {
                val teamArray = JSONArray(teamJsonStr)
                for (i in 0 until teamArray.length()) {
                    val id = teamArray.optString(i)
                    if (id.isNotEmpty()) {
                        activeTeamIds.add(id)
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }

            val finalHeroes = if (ownedHeroes.isEmpty()) {
                catalog.createInitialState().ownedHeroes
            } else {
                ownedHeroes
            }

            val finalTeamIds = if (activeTeamIds.isEmpty()) {
                finalHeroes.map { it.templateId }.take(OwnedHero.MAX_TEAM_SIZE - 1)
            } else {
                activeTeamIds
            }

            val enemy = Enemy.forStage(stage)
            val synergies = SynergyBonus.calculate(
                finalTeamIds.mapNotNull { catalog.heroById(it)?.universe }
            )

            GameState(
                stage = stage,
                enemy = enemy,
                gold = gold,
                gems = gems,
                ownedHeroes = finalHeroes,
                activeTeamIds = finalTeamIds,
                activeSynergies = synergies,
                lastTickTimestamp = lastTickTimestamp,
                highestStage = highestStage,
                totalGoldEarned = totalGoldEarned,
                totalKills = totalKills
            )
        } catch (e: Exception) {
            e.printStackTrace()
            catalog.createInitialState()
        }
    }
}
