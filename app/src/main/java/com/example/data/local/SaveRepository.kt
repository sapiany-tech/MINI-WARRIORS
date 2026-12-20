package com.example.data.local

import android.content.Context
import com.example.data.model.AppLanguage
import com.example.data.model.ControlButtonConfig
import com.example.data.model.ControlButtonId
import com.example.data.model.EquipmentSlot
import com.example.data.model.GraphicsQuality
import com.example.data.model.PlayerProfile
import com.example.data.model.PlayerStats
import com.example.data.model.defaultTouchLayout
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Calendar

class SaveRepository(
    private val context: Context,
    private val saveDao: SaveDao
) {
    companion object {
        const val CURRENT_SCHEMA_VERSION = 2
        private const val BACKUP_FILE_NAME = "mini_warriors_backup.json"
        // Stored explicitly as String so leading zero is NEVER stripped!
        const val DEVELOPER_CODE_STRING = "010203"
    }

    val recentMatches: Flow<List<MatchHistoryEntity>> = saveDao.observeRecentMatches()

    fun observeProfile(): Flow<PlayerProfile> = saveDao.observeSave().map { entity ->
        val raw = if (entity != null) {
            decodeProfileSafely(entity.payloadJson)
        } else {
            null
        }
        refreshDailyWeeklyKeys(raw ?: recoverFromBackupOrDefault())
    }

    suspend fun loadProfileOnce(): PlayerProfile = withContext(Dispatchers.IO) {
        val entity = saveDao.getSaveOnce()
        val decoded = entity?.let { decodeProfileSafely(it.payloadJson) }
        val profile = refreshDailyWeeklyKeys(decoded ?: recoverFromBackupOrDefault())
        if (entity == null || decoded == null) {
            saveProfile(profile)
        }
        profile
    }

    suspend fun saveProfile(profile: PlayerProfile) = withContext(Dispatchers.IO) {
        val stamped = profile.copy(
            schemaVersion = CURRENT_SCHEMA_VERSION,
            stats = profile.stats.copy(
                lastSeenTimestampMs = maxOf(profile.stats.lastSeenTimestampMs, System.currentTimeMillis())
            )
        )
        val json = encodeProfile(stamped)
        saveDao.upsertSave(
            PlayerSaveEntity(
                id = 1,
                schemaVersion = CURRENT_SCHEMA_VERSION,
                payloadJson = json,
                updatedAtMs = System.currentTimeMillis()
            )
        )
        // Maintain rolling local backup copy for corrupt-save recovery
        runCatching {
            File(context.filesDir, BACKUP_FILE_NAME).writeText(json, Charsets.UTF_8)
        }
    }

    suspend fun recordMatch(
        modeId: String,
        worldId: String,
        score: Int,
        coinsEarned: Int,
        victory: Boolean
    ) = withContext(Dispatchers.IO) {
        saveDao.insertMatch(
            MatchHistoryEntity(
                modeId = modeId,
                worldId = worldId,
                score = score,
                coinsEarned = coinsEarned,
                victory = victory,
                timestampMs = System.currentTimeMillis()
            )
        )
    }

    suspend fun exportBackupJson(profile: PlayerProfile): String = withContext(Dispatchers.IO) {
        encodeProfile(profile)
    }

    suspend fun importBackupJson(json: String): PlayerProfile? = withContext(Dispatchers.IO) {
        val parsed = decodeProfileSafely(json) ?: return@withContext null
        saveProfile(parsed)
        parsed
    }

    suspend fun resetAllData(): PlayerProfile = withContext(Dispatchers.IO) {
        val fresh = refreshDailyWeeklyKeys(PlayerProfile())
        saveDao.clearMatchHistory()
        saveProfile(fresh)
        fresh
    }

    private fun recoverFromBackupOrDefault(): PlayerProfile {
        val backupFile = File(context.filesDir, BACKUP_FILE_NAME)
        if (backupFile.exists()) {
            val content = runCatching { backupFile.readText(Charsets.UTF_8) }.getOrNull()
            if (!content.isNullOrBlank()) {
                decodeProfileSafely(content)?.let { return it }
            }
        }
        return PlayerProfile()
    }

    private fun refreshDailyWeeklyKeys(profile: PlayerProfile): PlayerProfile {
        val now = System.currentTimeMillis()
        // Basic clock rollback guard: ignore backward jumps when rotating offline quests
        val effectiveNow = maxOf(now, profile.stats.lastSeenTimestampMs)
        val cal = Calendar.getInstance().apply { timeInMillis = effectiveNow }
        val dayKey = "${cal.get(Calendar.YEAR)}-${cal.get(Calendar.DAY_OF_YEAR)}"
        val weekKey = "${cal.get(Calendar.YEAR)}-W${cal.get(Calendar.WEEK_OF_YEAR)}"

        var updatedStats = profile.stats.copy(lastSeenTimestampMs = effectiveNow)
        var claimed = profile.claimedChallengeIds
        var changed = false

        if (profile.stats.lastDailyKey != dayKey) {
            updatedStats = updatedStats.copy(
                dailyCoins = 0,
                dailyEnemies = 0,
                lastDailyKey = dayKey
            )
            claimed = claimed.filterNot { it.startsWith("daily_") }.toSet()
            changed = true
        }
        if (profile.stats.lastWeeklyKey != weekKey) {
            updatedStats = updatedStats.copy(
                weeklyChests = 0,
                weeklyMatchesWon = 0,
                lastWeeklyKey = weekKey
            )
            claimed = claimed.filterNot { it.startsWith("weekly_") }.toSet()
            changed = true
        }
        return if (changed) {
            profile.copy(stats = updatedStats, claimedChallengeIds = claimed)
        } else {
            profile
        }
    }

    private fun encodeProfile(p: PlayerProfile): String {
        val root = JSONObject()
        root.put("schemaVersion", CURRENT_SCHEMA_VERSION)
        root.put("nickname", p.nickname)
        root.put("hasEnteredName", p.hasEnteredName)
        root.put("playerBadgeSymbol", p.playerBadgeSymbol)
        root.put("playerBadgeColorHex", p.playerBadgeColorHex)
        root.put("level", p.level)
        root.put("xp", p.xp)
        root.put("coins", p.coins)
        root.put("unlimitedCoins", p.unlimitedCoins)
        root.put("defaultLives", p.defaultLives)
        root.put("selectedHeroId", p.selectedHeroId)
        root.put("selectedWorldId", p.selectedWorldId)
        root.put("selectedWeaponIds", JSONArray(p.selectedWeaponIds))
        root.put("activeWeaponIndex", p.activeWeaponIndex)
        root.put("selectedSkinId", p.selectedSkinId)
        root.put("selectedCompanionId", p.selectedCompanionId ?: JSONObject.NULL)
        root.put("unlockedHeroIds", JSONArray(p.unlockedHeroIds.toList()))
        root.put("unlockedWorldIds", JSONArray(p.unlockedWorldIds.toList()))
        root.put("unlockedWeaponIds", JSONArray(p.unlockedWeaponIds.toList()))
        root.put("unlockedEquipmentIds", JSONArray(p.unlockedEquipmentIds.toList()))
        root.put("unlockedCompanionIds", JSONArray(p.unlockedCompanionIds.toList()))
        root.put("unlockedSkinIds", JSONArray(p.unlockedSkinIds.toList()))
        root.put("heroLevels", mapIntToJson(p.heroLevels))
        root.put("weaponLevels", mapIntToJson(p.weaponLevels))
        root.put("companionLevels", mapIntToJson(p.companionLevels))
        root.put("equippedBySlot", JSONObject().apply {
            p.equippedBySlot.forEach { (slot, id) -> put(slot.name, id) }
        })
        root.put("consumableCounts", mapIntToJson(p.consumableCounts))
        root.put("worldExplorationPercent", mapIntToJson(p.worldExplorationPercent))
        root.put("worldSecretsFound", mapIntToJson(p.worldSecretsFound))
        root.put("claimedChallengeIds", JSONArray(p.claimedChallengeIds.toList()))
        root.put("claimedAchievementIds", JSONArray(p.claimedAchievementIds.toList()))
        root.put("stats", JSONObject().apply {
            put("totalCoinsEarned", p.stats.totalCoinsEarned)
            put("totalChestsOpened", p.stats.totalChestsOpened)
            put("totalEnemiesDefeated", p.stats.totalEnemiesDefeated)
            put("totalBossesDefeated", p.stats.totalBossesDefeated)
            put("totalFlyMeters", p.stats.totalFlyMeters)
            put("matchesWon", p.stats.matchesWon)
            put("flawlessWins", p.stats.flawlessWins)
            put("multiplayerMatches", p.stats.multiplayerMatches)
            put("dailyCoins", p.stats.dailyCoins)
            put("dailyEnemies", p.stats.dailyEnemies)
            put("weeklyChests", p.stats.weeklyChests)
            put("weeklyMatchesWon", p.stats.weeklyMatchesWon)
            put("lastDailyKey", p.stats.lastDailyKey)
            put("lastWeeklyKey", p.stats.lastWeeklyKey)
            put("lastSeenTimestampMs", p.stats.lastSeenTimestampMs)
        })
        root.put("language", p.language.name)
        root.put("graphicsQuality", p.graphicsQuality.name)
        root.put("sfxEnabled", p.sfxEnabled)
        root.put("musicEnabled", p.musicEnabled)
        root.put("sfxVolume", p.sfxVolume.toDouble())
        root.put("musicVolume", p.musicVolume.toDouble())
        root.put("devConsoleUnlockedOnce", p.devConsoleUnlockedOnce)
        root.put("controlLayout", JSONObject().apply {
            p.controlLayout.forEach { (id, cfg) ->
                put(id.name, JSONObject().apply {
                    put("x", cfg.xFraction.toDouble())
                    put("y", cfg.yFraction.toDouble())
                    put("s", cfg.scale.toDouble())
                    put("a", cfg.alpha.toDouble())
                })
            }
        })
        return root.toString()
    }

    private fun decodeProfileSafely(json: String): PlayerProfile? {
        return runCatching {
            val root = JSONObject(json)
            val base = PlayerProfile()
            val statsObj = root.optJSONObject("stats")
            val stats = if (statsObj != null) {
                PlayerStats(
                    totalCoinsEarned = statsObj.optInt("totalCoinsEarned", 0),
                    totalChestsOpened = statsObj.optInt("totalChestsOpened", 0),
                    totalEnemiesDefeated = statsObj.optInt("totalEnemiesDefeated", 0),
                    totalBossesDefeated = statsObj.optInt("totalBossesDefeated", 0),
                    totalFlyMeters = statsObj.optInt("totalFlyMeters", 0),
                    matchesWon = statsObj.optInt("matchesWon", 0),
                    flawlessWins = statsObj.optInt("flawlessWins", 0),
                    multiplayerMatches = statsObj.optInt("multiplayerMatches", 0),
                    dailyCoins = statsObj.optInt("dailyCoins", 0),
                    dailyEnemies = statsObj.optInt("dailyEnemies", 0),
                    weeklyChests = statsObj.optInt("weeklyChests", 0),
                    weeklyMatchesWon = statsObj.optInt("weeklyMatchesWon", 0),
                    lastDailyKey = statsObj.optString("lastDailyKey", ""),
                    lastWeeklyKey = statsObj.optString("lastWeeklyKey", ""),
                    lastSeenTimestampMs = statsObj.optLong("lastSeenTimestampMs", 0L)
                )
            } else base.stats

            val equippedObj = root.optJSONObject("equippedBySlot")
            val equipped = base.equippedBySlot.toMutableMap()
            equippedObj?.keys()?.forEach { key ->
                runCatching { EquipmentSlot.valueOf(key) }.getOrNull()?.let { slot ->
                    equipped[slot] = equippedObj.optString(key, equipped[slot] ?: "")
                }
            }

            val parsedVersion = root.optInt("schemaVersion", 1)
            val layoutDefaults = defaultTouchLayout().toMutableMap()
            if (parsedVersion >= CURRENT_SCHEMA_VERSION) {
                val layoutObj = root.optJSONObject("controlLayout")
                layoutObj?.keys()?.forEach { key ->
                    runCatching { ControlButtonId.valueOf(key) }.getOrNull()?.let { id ->
                        val cfg = layoutObj.optJSONObject(key)
                        val fallback = layoutDefaults[id]!!
                        if (cfg != null) {
                            val rx = cfg.optDouble("x", fallback.xFraction.toDouble()).toFloat()
                            val ry = cfg.optDouble("y", fallback.yFraction.toDouble()).toFloat()
                            val rs = cfg.optDouble("s", fallback.scale.toDouble()).toFloat()
                            val ra = cfg.optDouble("a", fallback.alpha.toDouble()).toFloat()
                            layoutDefaults[id] = ControlButtonConfig(
                                xFraction = (if (rx.isFinite()) rx else fallback.xFraction).coerceIn(0.05f, 0.96f),
                                yFraction = (if (ry.isFinite()) ry else fallback.yFraction).coerceIn(0.08f, 0.92f),
                                scale = (if (rs.isFinite()) rs else fallback.scale).coerceIn(0.7f, 1.45f),
                                alpha = (if (ra.isFinite()) ra else fallback.alpha).coerceIn(0.35f, 1f)
                            )
                        }
                    }
                }
            }

            val rawComp = root.opt("selectedCompanionId")
            val rawCompStr = if (rawComp == null || rawComp == JSONObject.NULL) null else rawComp.toString()
            val unlockedCompanions = jsonToStringList(root.optJSONArray("unlockedCompanionIds")).toMutableSet().apply {
                if (isEmpty()) addAll(base.unlockedCompanionIds)
                if (parsedVersion < CURRENT_SCHEMA_VERSION) add("fox")
            }
            val companionLevels = jsonToIntMap(root.optJSONObject("companionLevels")).toMutableMap().apply {
                if (isEmpty()) putAll(base.companionLevels)
                if (parsedVersion < CURRENT_SCHEMA_VERSION && !containsKey("fox")) put("fox", 1)
            }
            val compId = if (parsedVersion < CURRENT_SCHEMA_VERSION && (rawCompStr == null || rawCompStr == "robot")) {
                "fox"
            } else {
                rawCompStr ?: "fox"
            }

            PlayerProfile(
                schemaVersion = CURRENT_SCHEMA_VERSION,
                nickname = root.optString("nickname", base.nickname).take(16).ifBlank { "Hero" },
                hasEnteredName = root.optBoolean("hasEnteredName", false),
                playerBadgeSymbol = root.optString("playerBadgeSymbol", base.playerBadgeSymbol).ifBlank { base.playerBadgeSymbol },
                playerBadgeColorHex = root.optLong("playerBadgeColorHex", base.playerBadgeColorHex),
                level = root.optInt("level", 1).coerceAtLeast(1),
                xp = root.optInt("xp", 0).coerceAtLeast(0),
                coins = root.optInt("coins", base.coins).coerceAtLeast(0),
                unlimitedCoins = root.optBoolean("unlimitedCoins", false),
                defaultLives = root.optInt("defaultLives", 3).coerceIn(1, 9),
                selectedHeroId = root.optString("selectedHeroId", base.selectedHeroId),
                selectedWorldId = root.optString("selectedWorldId", base.selectedWorldId),
                selectedWeaponIds = jsonToStringList(root.optJSONArray("selectedWeaponIds")).ifEmpty { base.selectedWeaponIds },
                activeWeaponIndex = root.optInt("activeWeaponIndex", 0).coerceAtLeast(0),
                selectedSkinId = root.optString("selectedSkinId", base.selectedSkinId),
                selectedCompanionId = compId,
                unlockedHeroIds = jsonToStringList(root.optJSONArray("unlockedHeroIds")).toSet().ifEmpty { base.unlockedHeroIds },
                unlockedWorldIds = jsonToStringList(root.optJSONArray("unlockedWorldIds")).toSet().ifEmpty { base.unlockedWorldIds },
                unlockedWeaponIds = jsonToStringList(root.optJSONArray("unlockedWeaponIds")).toSet().ifEmpty { base.unlockedWeaponIds },
                unlockedEquipmentIds = jsonToStringList(root.optJSONArray("unlockedEquipmentIds")).toSet().ifEmpty { base.unlockedEquipmentIds },
                unlockedCompanionIds = unlockedCompanions,
                unlockedSkinIds = jsonToStringList(root.optJSONArray("unlockedSkinIds")).toSet().ifEmpty { base.unlockedSkinIds },
                heroLevels = jsonToIntMap(root.optJSONObject("heroLevels")).ifEmpty { base.heroLevels },
                weaponLevels = jsonToIntMap(root.optJSONObject("weaponLevels")).ifEmpty { base.weaponLevels },
                companionLevels = companionLevels,
                equippedBySlot = equipped,
                consumableCounts = jsonToIntMap(root.optJSONObject("consumableCounts")).ifEmpty { base.consumableCounts },
                worldExplorationPercent = jsonToIntMap(root.optJSONObject("worldExplorationPercent")).ifEmpty { base.worldExplorationPercent },
                worldSecretsFound = jsonToIntMap(root.optJSONObject("worldSecretsFound")),
                claimedChallengeIds = jsonToStringList(root.optJSONArray("claimedChallengeIds")).toSet(),
                claimedAchievementIds = jsonToStringList(root.optJSONArray("claimedAchievementIds")).toSet(),
                stats = stats,
                language = runCatching { AppLanguage.valueOf(root.optString("language", "AR")) }.getOrDefault(AppLanguage.AR),
                graphicsQuality = runCatching { GraphicsQuality.valueOf(root.optString("graphicsQuality", "AUTO")) }.getOrDefault(GraphicsQuality.AUTO),
                sfxEnabled = root.optBoolean("sfxEnabled", true),
                musicEnabled = root.optBoolean("musicEnabled", true),
                sfxVolume = root.optDouble("sfxVolume", 0.85).toFloat().coerceIn(0f, 1f),
                musicVolume = root.optDouble("musicVolume", 0.45).toFloat().coerceIn(0f, 1f),
                controlLayout = layoutDefaults,
                devConsoleUnlockedOnce = root.optBoolean("devConsoleUnlockedOnce", false)
            )
        }.getOrNull()
    }

    private fun mapIntToJson(map: Map<String, Int>): JSONObject = JSONObject().apply {
        map.forEach { (k, v) -> put(k, v) }
    }

    private fun jsonToStringList(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val s = arr.optString(i, "")
                if (s.isNotBlank()) add(s)
            }
        }
    }

    private fun jsonToIntMap(obj: JSONObject?): Map<String, Int> {
        if (obj == null) return emptyMap()
        val result = mutableMapOf<String, Int>()
        obj.keys().forEach { key -> result[key] = obj.optInt(key, 0) }
        return result
    }
}
