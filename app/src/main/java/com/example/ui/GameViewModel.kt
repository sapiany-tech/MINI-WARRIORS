package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.SoundEngine
import com.example.data.local.AppDatabase
import com.example.data.local.MatchHistoryEntity
import com.example.data.local.SaveRepository
import com.example.data.model.AppLanguage
import com.example.data.model.ChallengeDef
import com.example.data.model.AchievementDef
import com.example.data.model.ControlButtonConfig
import com.example.data.model.ControlButtonId
import com.example.data.model.EquipmentSlot
import com.example.data.model.GameCatalog
import com.example.data.model.GameMode
import com.example.data.model.GraphicsQuality
import com.example.data.model.PlayerProfile
import com.example.data.model.defaultTouchLayout
import com.example.engine.GameEngine
import com.example.engine.MatchResultSummary
import com.example.net.LanMultiplayerManager
import com.example.net.LanRole
import com.example.net.LanState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class AppScreen {
    SPLASH,
    MENU,
    PLAY_GAME,
    WORLDS,
    CHARACTERS,
    WEAPONS,
    EQUIPMENT,
    INVENTORY,
    COMPANIONS,
    SHOP,
    CHALLENGES,
    ACHIEVEMENTS,
    MULTIPLAYER,
    FRIENDS_HUB,
    SETTINGS,
    CONTROL_EDITOR,
    ABOUT_US,
    DEV_CONSOLE
}

class GameViewModel(application: Application) : AndroidViewModel(application) {
    private val db = AppDatabase.getInstance(application)
    private val repo = SaveRepository(application, db.saveDao())
    val sound = SoundEngine()
    val lan = LanMultiplayerManager(application)

    private val _profile = MutableStateFlow(PlayerProfile())
    val profile: StateFlow<PlayerProfile> = _profile.asStateFlow()

    private val _recentMatches = MutableStateFlow<List<MatchHistoryEntity>>(emptyList())
    val recentMatches: StateFlow<List<MatchHistoryEntity>> = _recentMatches.asStateFlow()

    private val _screen = MutableStateFlow(AppScreen.SPLASH)
    val screen: StateFlow<AppScreen> = _screen.asStateFlow()

    private val _selectedMode = MutableStateFlow(GameMode.ADVENTURE_COOP)
    val selectedMode: StateFlow<GameMode> = _selectedMode.asStateFlow()

    private val _activeEngine = MutableStateFlow<GameEngine?>(null)
    val activeEngine: StateFlow<GameEngine?> = _activeEngine.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _devPinDialogOpen = MutableStateFlow(false)
    val devPinDialogOpen: StateFlow<Boolean> = _devPinDialogOpen.asStateFlow()

    private val _nameDialogOpen = MutableStateFlow(false)
    val nameDialogOpen: StateFlow<Boolean> = _nameDialogOpen.asStateFlow()

    val lanState: StateFlow<LanState> = lan.state

    private var lastObservedJoinTick: Long = 0L
    private var lastObservedEmote: Pair<String, String>? = null

    init {
        viewModelScope.launch {
            val loaded = repo.loadProfileOnce()
            _profile.value = loaded
            syncAudio(loaded)
        }
        viewModelScope.launch {
            repo.recentMatches.collect { _recentMatches.value = it }
        }
        viewModelScope.launch {
            lan.state.collect { st ->
                if (st.lastPlayerJoinTick > lastObservedJoinTick) {
                    if (lastObservedJoinTick >= 0L && st.role != LanRole.NONE && st.players.size > 1) {
                        sound.playPlayerJoined()
                    }
                    lastObservedJoinTick = st.lastPlayerJoinTick
                }
                if (st.lastEmote != null && st.lastEmote != lastObservedEmote) {
                    lastObservedEmote = st.lastEmote
                    if (st.role != LanRole.NONE) {
                        sound.playEmotePop()
                    }
                }
                if (st.matchStarted && st.role == LanRole.CLIENT && _screen.value != AppScreen.PLAY_GAME) {
                    launchMatch(
                        worldId = st.selectedWorldId,
                        mode = st.selectedMode,
                        seed = st.sharedSeed,
                        isMultiplayer = true
                    )
                    lan.resetMatchStartedFlag()
                }
            }
        }
        viewModelScope.launch {
            lan.remoteSnapshots.collect { list ->
                _activeEngine.value?.updateRemotePlayers(list)
            }
        }
    }

    fun finishSplash() {
        _screen.value = AppScreen.MENU
        sound.startWorldMusic(-1)
        if (!_profile.value.hasEnteredName) {
            _nameDialogOpen.value = true
        }
    }

    fun navigate(target: AppScreen) {
        sound.playUiClick()
        _screen.value = target
        if (target == AppScreen.MENU) {
            sound.startWorldMusic(-1)
        }
    }

    fun goBack() {
        when (_screen.value) {
            AppScreen.SPLASH, AppScreen.MENU -> Unit
            AppScreen.CONTROL_EDITOR -> _screen.value = AppScreen.SETTINGS
            AppScreen.PLAY_GAME -> {
                _activeEngine.value = null
                _screen.value = AppScreen.MENU
                sound.startWorldMusic(-1)
            }
            else -> {
                _screen.value = AppScreen.MENU
                sound.startWorldMusic(-1)
            }
        }
    }

    fun selectMode(mode: GameMode) {
        _selectedMode.value = mode
        sound.playUiClick()
    }

    fun launchMatch(
        worldId: String = _profile.value.selectedWorldId,
        mode: GameMode = _selectedMode.value,
        seed: Long = System.currentTimeMillis() and 0xFFFFFL,
        isFriendsHub: Boolean = false,
        isMultiplayer: Boolean = false
    ) {
        val p = _profile.value
        val world = GameCatalog.worldById(worldId)
        val engine = GameEngine(
            profile = p,
            world = world,
            mode = mode,
            seed = seed,
            isFriendsHub = isFriendsHub,
            isMultiplayerSession = isMultiplayer,
            sound = sound
        )
        _activeEngine.value = engine
        _selectedMode.value = mode
        _screen.value = AppScreen.PLAY_GAME
        sound.startWorldMusic(world.index)
    }

    fun recordMatchCompleted(summary: MatchResultSummary) {
        val p = _profile.value
        val newXp = p.xp + summary.xpEarned
        val levelUps = newXp / 300
        val finalLevel = p.level + levelUps
        val remXp = newXp % 300
        val prevExplore = p.worldExplorationPercent[summary.world.id] ?: 0
        val newExplore = (prevExplore + (if (summary.victory) 35 else 15)).coerceAtMost(100)
        val newSecrets = (p.worldSecretsFound[summary.world.id] ?: 0) + summary.chestsOpened

        val newStats = p.stats.copy(
            totalCoinsEarned = p.stats.totalCoinsEarned + summary.coinsEarned,
            totalChestsOpened = p.stats.totalChestsOpened + summary.chestsOpened,
            totalEnemiesDefeated = p.stats.totalEnemiesDefeated + summary.enemiesDefeated,
            totalBossesDefeated = p.stats.totalBossesDefeated + summary.bossesDefeated,
            totalFlyMeters = p.stats.totalFlyMeters + summary.flyMeters,
            matchesWon = p.stats.matchesWon + (if (summary.victory) 1 else 0),
            flawlessWins = p.stats.flawlessWins + (if (summary.victory && summary.livesLost == 0) 1 else 0),
            multiplayerMatches = p.stats.multiplayerMatches + (if (_activeEngine.value?.isMultiplayerSession == true) 1 else 0),
            dailyCoins = p.stats.dailyCoins + summary.coinsEarned,
            dailyEnemies = p.stats.dailyEnemies + summary.enemiesDefeated,
            weeklyChests = p.stats.weeklyChests + summary.chestsOpened,
            weeklyMatchesWon = p.stats.weeklyMatchesWon + (if (summary.victory) 1 else 0)
        )

        updateProfile(
            p.copy(
                coins = if (p.unlimitedCoins) 999999 else p.coins + summary.coinsEarned,
                level = finalLevel,
                xp = remXp,
                worldExplorationPercent = p.worldExplorationPercent + (summary.world.id to newExplore),
                worldSecretsFound = p.worldSecretsFound + (summary.world.id to newSecrets),
                stats = newStats
            )
        )
        viewModelScope.launch {
            repo.recordMatch(
                modeId = summary.mode.id,
                worldId = summary.world.id,
                score = summary.score,
                coinsEarned = summary.coinsEarned,
                victory = summary.victory
            )
        }
    }

    private fun canAfford(price: Int): Boolean =
        _profile.value.unlimitedCoins || _profile.value.coins >= price

    private fun deduct(price: Int): Int =
        if (_profile.value.unlimitedCoins) _profile.value.coins else (_profile.value.coins - price).coerceAtLeast(0)

    fun buyOrSelectHero(heroId: String) {
        val p = _profile.value
        val hero = GameCatalog.heroById(heroId)
        if (heroId in p.unlockedHeroIds) {
            val next = p.copy(selectedHeroId = heroId)
            updateProfile(next)
            syncLanIdentity(next)
            sound.playUiClick()
        } else if (canAfford(hero.price)) {
            updateProfile(
                p.copy(
                    coins = deduct(hero.price),
                    unlockedHeroIds = p.unlockedHeroIds + heroId,
                    heroLevels = p.heroLevels + (heroId to 1),
                    selectedHeroId = heroId
                )
            )
            sound.playChest()
            showToast(if (p.language == AppLanguage.AR) "تم فتح ${hero.nameAr}!" else "${hero.name} unlocked!")
        } else showNotEnoughCoins()
    }

    fun upgradeHero(heroId: String) {
        val p = _profile.value
        if (heroId !in p.unlockedHeroIds) return
        val lvl = p.heroLevels[heroId] ?: 1
        if (lvl >= 10) return
        val cost = 120 * lvl
        if (canAfford(cost)) {
            val nextLvl = lvl + 1
            val hero = GameCatalog.heroById(heroId)
            updateProfile(p.copy(coins = deduct(cost), heroLevels = p.heroLevels + (heroId to nextLvl)))
            sound.playChest()
            showToast(if (p.language == AppLanguage.AR) "تمت ترقية ${hero.nameAr} إلى Lv.$nextLvl!" else "${hero.name} → Lv.$nextLvl!")
        } else showNotEnoughCoins()
    }

    fun buyOrSelectWorld(worldId: String) {
        val p = _profile.value
        val w = GameCatalog.worldById(worldId)
        if (worldId in p.unlockedWorldIds) {
            updateProfile(p.copy(selectedWorldId = worldId))
            sound.playUiClick()
        } else if (canAfford(w.unlockPrice)) {
            updateProfile(
                p.copy(
                    coins = deduct(w.unlockPrice),
                    unlockedWorldIds = p.unlockedWorldIds + worldId,
                    selectedWorldId = worldId
                )
            )
            sound.playChest()
        } else showNotEnoughCoins()
    }

    fun buyOrEquipWeapon(weaponId: String) {
        val p = _profile.value
        val w = GameCatalog.weaponById(weaponId)
        if (weaponId in p.unlockedWeaponIds) {
            val current = p.selectedWeaponIds.toMutableList()
            if (weaponId !in current) {
                if (current.size >= 3) current[current.lastIndex] = weaponId else current.add(weaponId)
            }
            val activeIdx = current.indexOf(weaponId).coerceAtLeast(0)
            updateProfile(p.copy(selectedWeaponIds = current, activeWeaponIndex = activeIdx))
            sound.playUiClick()
        } else if (canAfford(w.price)) {
            val updated = (p.selectedWeaponIds + weaponId).distinct().takeLast(3)
            updateProfile(
                p.copy(
                    coins = deduct(w.price),
                    unlockedWeaponIds = p.unlockedWeaponIds + weaponId,
                    weaponLevels = p.weaponLevels + (weaponId to 1),
                    selectedWeaponIds = updated,
                    activeWeaponIndex = updated.indexOf(weaponId).coerceAtLeast(0)
                )
            )
            sound.playChest()
        } else showNotEnoughCoins()
    }

    fun upgradeWeapon(weaponId: String) {
        val p = _profile.value
        if (weaponId !in p.unlockedWeaponIds) return
        val lvl = p.weaponLevels[weaponId] ?: 1
        if (lvl >= 10) return
        val cost = 110 * lvl
        if (canAfford(cost)) {
            val nextLvl = lvl + 1
            val w = GameCatalog.weaponById(weaponId)
            updateProfile(p.copy(coins = deduct(cost), weaponLevels = p.weaponLevels + (weaponId to nextLvl)))
            sound.playChest()
            showToast(if (p.language == AppLanguage.AR) "تمت ترقية ${w.nameAr} إلى Lv.$nextLvl!" else "${w.nameEn} → Lv.$nextLvl!")
        } else showNotEnoughCoins()
    }

    fun buyOrEquipEquipment(equipId: String) {
        val p = _profile.value
        val eq = GameCatalog.equipmentById(equipId)
        if (equipId in p.unlockedEquipmentIds) {
            updateProfile(p.copy(equippedBySlot = p.equippedBySlot + (eq.slot to eq.id)))
            sound.playUiClick()
        } else if (canAfford(eq.price)) {
            updateProfile(
                p.copy(
                    coins = deduct(eq.price),
                    unlockedEquipmentIds = p.unlockedEquipmentIds + equipId,
                    equippedBySlot = p.equippedBySlot + (eq.slot to eq.id)
                )
            )
            sound.playChest()
        } else showNotEnoughCoins()
    }

    fun buyConsumable(id: String) {
        val p = _profile.value
        val c = GameCatalog.consumableById(id)
        if (canAfford(c.price)) {
            val count = (p.consumableCounts[id] ?: 0) + 1
            updateProfile(p.copy(coins = deduct(c.price), consumableCounts = p.consumableCounts + (id to count)))
            sound.playCoin()
        } else showNotEnoughCoins()
    }

    fun consumeItemInGame(id: String): Boolean {
        val p = _profile.value
        val count = p.consumableCounts[id] ?: 0
        if (count <= 0) return false
        val def = GameCatalog.consumableById(id)
        val used = _activeEngine.value?.useConsumable(def.type) ?: false
        if (used) {
            updateProfile(p.copy(consumableCounts = p.consumableCounts + (id to (count - 1))))
        }
        return used
    }

    fun buyOrSelectCompanion(compId: String) {
        val p = _profile.value
        val comp = GameCatalog.companionById(compId) ?: return
        if (compId in p.unlockedCompanionIds) {
            val next = if (p.selectedCompanionId == compId) null else compId
            updateProfile(p.copy(selectedCompanionId = next))
            sound.playUiClick()
        } else if (canAfford(comp.price)) {
            updateProfile(
                p.copy(
                    coins = deduct(comp.price),
                    unlockedCompanionIds = p.unlockedCompanionIds + compId,
                    companionLevels = p.companionLevels + (compId to 1),
                    selectedCompanionId = compId
                )
            )
            sound.playChest()
        } else showNotEnoughCoins()
    }

    fun upgradeCompanion(compId: String) {
        val p = _profile.value
        if (compId !in p.unlockedCompanionIds) return
        val lvl = p.companionLevels[compId] ?: 1
        if (lvl >= 5) return
        val cost = 150 * lvl
        if (canAfford(cost)) {
            val nextLvl = lvl + 1
            val c = GameCatalog.companionById(compId)
            updateProfile(p.copy(coins = deduct(cost), companionLevels = p.companionLevels + (compId to nextLvl)))
            sound.playChest()
            val cName = if (p.language == AppLanguage.AR) (c?.nameAr ?: compId) else (c?.nameEn ?: compId)
            showToast(if (p.language == AppLanguage.AR) "تمت ترقية $cName إلى Lv.$nextLvl!" else "$cName → Lv.$nextLvl!")
        } else showNotEnoughCoins()
    }

    fun buyOrSelectSkin(skinId: String) {
        val p = _profile.value
        val s = GameCatalog.skinById(skinId)
        if (skinId in p.unlockedSkinIds) {
            val next = p.copy(selectedSkinId = skinId)
            updateProfile(next)
            syncLanIdentity(next)
            sound.playUiClick()
        } else if (canAfford(s.price)) {
            updateProfile(
                p.copy(
                    coins = deduct(s.price),
                    unlockedSkinIds = p.unlockedSkinIds + skinId,
                    selectedSkinId = skinId
                )
            )
            sound.playChest()
        } else showNotEnoughCoins()
    }

    fun metricProgress(key: String): Int {
        val p = _profile.value
        val st = p.stats
        return when (key) {
            "daily_coins" -> st.dailyCoins
            "daily_enemies" -> st.dailyEnemies
            "weekly_chests" -> st.weeklyChests
            "weekly_wins" -> st.weeklyMatchesWon
            "worlds_played" -> p.worldExplorationPercent.count { it.value > 0 }
            "worlds_unlocked" -> p.unlockedWorldIds.size
            "chests" -> st.totalChestsOpened
            "enemies" -> st.totalEnemiesDefeated
            "bosses" -> st.totalBossesDefeated
            "fly_meters" -> st.totalFlyMeters
            "matches_won" -> st.matchesWon
            "no_loss_win" -> st.flawlessWins
            "mp_matches" -> st.multiplayerMatches
            "total_coins" -> st.totalCoinsEarned
            else -> 0
        }
    }

    fun claimChallenge(ch: ChallengeDef) {
        val p = _profile.value
        if (ch.id in p.claimedChallengeIds || metricProgress(ch.metricKey) < ch.target) return
        updateProfile(
            p.copy(
                coins = p.coins + ch.rewardCoins,
                claimedChallengeIds = p.claimedChallengeIds + ch.id
            )
        )
        sound.playVictory()
        showToast("+${ch.rewardCoins} MW Coins!")
    }

    fun claimAchievement(ach: AchievementDef) {
        val p = _profile.value
        if (ach.id in p.claimedAchievementIds || metricProgress(ach.metricKey) < ach.target) return
        updateProfile(
            p.copy(
                coins = p.coins + ach.rewardCoins,
                claimedAchievementIds = p.claimedAchievementIds + ach.id
            )
        )
        sound.playVictory()
        showToast("+${ach.rewardCoins} MW Coins!")
    }

    // Player Identity (Name + Badge Symbol + Signature Color)
    fun openNameDialog() {
        _nameDialogOpen.value = true
    }

    fun dismissNameDialog() {
        _nameDialogOpen.value = false
    }

    fun savePlayerIdentity(name: String, badgeSymbol: String, badgeColorHex: Long) {
        val clean = name.trim().take(16).ifBlank { "Hero" }
        val p = _profile.value
        val next = p.copy(
            nickname = clean,
            hasEnteredName = true,
            playerBadgeSymbol = badgeSymbol,
            playerBadgeColorHex = badgeColorHex
        )
        updateProfile(next)
        syncLanIdentity(next)
        _activeEngine.value?.player?.let { actor ->
            actor.badgeSymbol = badgeSymbol
            actor.badgeColorHex = badgeColorHex
        }
        _nameDialogOpen.value = false
        sound.playChest()
        showToast(
            if (p.language == AppLanguage.AR) "مرحباً $badgeSymbol $clean!" else "Welcome $badgeSymbol $clean!"
        )
    }

    fun hostLanRoom(worldId: String, mode: GameMode) {
        val p = _profile.value
        lan.hostRoom(
            nickname = p.nickname,
            heroId = p.selectedHeroId,
            skinId = p.selectedSkinId,
            worldId = worldId,
            mode = mode,
            badgeSymbol = p.playerBadgeSymbol,
            badgeColorHex = p.playerBadgeColorHex
        )
        sound.playChest()
    }

    fun joinLanRoom(ip: String, port: Int) {
        val p = _profile.value
        lan.joinRoom(
            hostIp = ip,
            port = port,
            nickname = p.nickname,
            heroId = p.selectedHeroId,
            skinId = p.selectedSkinId,
            badgeSymbol = p.playerBadgeSymbol,
            badgeColorHex = p.playerBadgeColorHex
        )
        sound.playUiClick()
    }

    private fun syncLanIdentity(p: PlayerProfile) {
        val currentTeam = lan.state.value.players.firstOrNull { it.id == lan.localPlayerId }?.team ?: 0
        lan.updateLocalIdentity(
            nickname = p.nickname,
            heroId = p.selectedHeroId,
            skinId = p.selectedSkinId,
            team = currentTeam,
            badgeSymbol = p.playerBadgeSymbol,
            badgeColorHex = p.playerBadgeColorHex
        )
    }

    // Settings
    fun setLanguage(lang: AppLanguage) = updateProfile(_profile.value.copy(language = lang))
    fun setNickname(name: String) {
        val clean = name.trim().take(16).ifBlank { "Hero" }
        val next = _profile.value.copy(nickname = clean, hasEnteredName = true)
        updateProfile(next)
        syncLanIdentity(next)
        sound.playUiClick()
        showToast(if (_profile.value.language == AppLanguage.AR) "تم حفظ الاسم: $clean" else "Saved name: $clean")
    }
    fun setDefaultLives(lives: Int) = updateProfile(_profile.value.copy(defaultLives = lives.coerceIn(1, 9)))
    fun setGraphicsQuality(q: GraphicsQuality) = updateProfile(_profile.value.copy(graphicsQuality = q))

    fun setAudio(sfxEnabled: Boolean, musicEnabled: Boolean, sfxVol: Float, musicVol: Float) {
        val next = _profile.value.copy(
            sfxEnabled = sfxEnabled,
            musicEnabled = musicEnabled,
            sfxVolume = sfxVol,
            musicVolume = musicVol
        )
        updateProfile(next)
        syncAudio(next)
    }

    fun updateControlButton(id: ControlButtonId, cfg: ControlButtonConfig) {
        updateProfile(_profile.value.copy(controlLayout = _profile.value.controlLayout + (id to cfg)))
    }

    fun resetTouchLayout() {
        updateProfile(_profile.value.copy(controlLayout = defaultTouchLayout()))
        sound.playUiClick()
    }

    suspend fun exportBackup(): String = repo.exportBackupJson(_profile.value)

    fun importBackup(json: String) {
        viewModelScope.launch {
            val loaded = repo.importBackupJson(json)
            if (loaded != null) {
                _profile.value = loaded
                syncAudio(loaded)
                showToast(if (loaded.language == AppLanguage.AR) "تم استرجاع النسخة الاحتياطية بنجاح!" else "Backup restored!")
            } else {
                showToast(if (_profile.value.language == AppLanguage.AR) "ملف النسخة الاحتياطية غير صالح" else "Invalid backup data")
            }
        }
    }

    // Hidden Developer Console ("010203" verified as String!)
    fun openDevPinDialog() {
        _devPinDialogOpen.value = true
    }

    fun dismissDevPinDialog() {
        _devPinDialogOpen.value = false
    }

    fun verifyDevPin(input: String): Boolean {
        val matches = input.trim() == SaveRepository.DEVELOPER_CODE_STRING
        if (matches) {
            _devPinDialogOpen.value = false
            updateProfile(_profile.value.copy(devConsoleUnlockedOnce = true))
            _screen.value = AppScreen.DEV_CONSOLE
            sound.playVictory()
        } else {
            showToast(if (_profile.value.language == AppLanguage.AR) "الرمز غير صحيح" else "Incorrect code")
        }
        return matches
    }

    fun devToggleUnlimitedCoins() {
        val p = _profile.value
        val next = !p.unlimitedCoins
        updateProfile(p.copy(unlimitedCoins = next, coins = if (next) 999999 else 500))
    }

    fun devUnlockEverything() {
        val p = _profile.value
        updateProfile(
            p.copy(
                coins = 999999,
                unlimitedCoins = true,
                unlockedHeroIds = GameCatalog.heroes.map { it.id }.toSet(),
                unlockedWorldIds = GameCatalog.worlds.map { it.id }.toSet(),
                unlockedWeaponIds = GameCatalog.weapons.map { it.id }.toSet(),
                unlockedEquipmentIds = GameCatalog.equipment.map { it.id }.toSet(),
                unlockedCompanionIds = GameCatalog.companions.map { it.id }.toSet(),
                unlockedSkinIds = GameCatalog.skins.map { it.id }.toSet(),
                consumableCounts = mapOf("cons_hp" to 25, "cons_energy" to 25, "cons_shield" to 25)
            )
        )
        sound.playVictory()
        showToast(if (p.language == AppLanguage.AR) "تم فتح كل المحتوى!" else "Everything unlocked!")
    }

    fun resetAllProgress() {
        viewModelScope.launch {
            val fresh = repo.resetAllData()
            _profile.value = fresh
            syncAudio(fresh)
            showToast(if (fresh.language == AppLanguage.AR) "تمت إعادة البيانات للحالة الطبيعية" else "Progress reset to default")
        }
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    private fun showNotEnoughCoins() {
        showToast(
            if (_profile.value.language == AppLanguage.AR) "عملات MW غير كافية!" else "Not enough MW Coins!"
        )
    }

    private fun showToast(msg: String) {
        _toastMessage.value = msg
    }

    private fun syncAudio(p: PlayerProfile) {
        sound.configure(p.sfxEnabled, p.musicEnabled, p.sfxVolume, p.musicVolume)
    }

    private fun updateProfile(next: PlayerProfile) {
        _profile.value = next
        viewModelScope.launch { repo.saveProfile(next) }
    }

    override fun onCleared() {
        super.onCleared()
        sound.release()
        lan.leaveRoom()
    }
}
