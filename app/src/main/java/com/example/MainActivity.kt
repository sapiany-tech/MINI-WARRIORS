package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AppLanguage
import com.example.data.model.GameMode
import com.example.ui.AppScreen
import com.example.ui.GameViewModel
import com.example.ui.screens.AboutUsScreen
import com.example.ui.screens.AchievementsScreen
import com.example.ui.screens.ChallengesScreen
import com.example.ui.screens.CharactersScreen
import com.example.ui.screens.CompanionsScreen
import com.example.ui.screens.DevPinDialog
import com.example.ui.screens.DeveloperConsoleScreen
import com.example.ui.screens.EquipmentScreen
import com.example.ui.screens.FriendsHubScreen
import com.example.ui.screens.InventoryScreen
import com.example.ui.screens.MainMenuScreen
import com.example.ui.screens.MultiplayerLobbyScreen
import com.example.ui.screens.PlayGameScreen
import com.example.ui.screens.PlayerIdentityDialog
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.ShopScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.TouchControlEditorScreen
import com.example.ui.screens.WeaponsScreen
import com.example.ui.screens.WorldsAndModesScreen
import com.example.ui.theme.MiniWarriorsTheme
import com.example.ui.theme.MwGold
import com.example.ui.theme.MwNavyCard
import com.example.ui.theme.MwNavyDeep
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    private val viewModel: GameViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        hideSystemBars()
        setContent {
            MiniWarriorsTheme {
                MiniWarriorsApp(viewModel)
            }
        }
    }

    override fun onPause() {
        super.onPause()
        viewModel.sound.stopMusic()
        viewModel.activeEngine.value?.isPaused = true
    }

    override fun onResume() {
        super.onResume()
        hideSystemBars()
        val p = viewModel.profile.value
        if (p.musicEnabled) {
            val worldIdx = if (viewModel.screen.value == AppScreen.PLAY_GAME) {
                viewModel.activeEngine.value?.world?.index ?: -1
            } else -1
            viewModel.sound.startWorldMusic(worldIdx)
        }
    }

    private fun hideSystemBars() {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }
}

@Composable
private fun MiniWarriorsApp(vm: GameViewModel) {
    val profile by vm.profile.collectAsStateWithLifecycle()
    val screen by vm.screen.collectAsStateWithLifecycle()
    val selectedMode by vm.selectedMode.collectAsStateWithLifecycle()
    val engine by vm.activeEngine.collectAsStateWithLifecycle()
    val lanState by vm.lanState.collectAsStateWithLifecycle()
    val toast by vm.toastMessage.collectAsStateWithLifecycle()
    val devPinOpen by vm.devPinDialogOpen.collectAsStateWithLifecycle()
    val nameDialogOpen by vm.nameDialogOpen.collectAsStateWithLifecycle()

    val layoutDir = if (profile.language == AppLanguage.AR) LayoutDirection.Rtl else LayoutDirection.Ltr

    LaunchedEffect(toast) {
        if (toast != null) {
            delay(2300L)
            vm.clearToast()
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides layoutDir) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MwNavyDeep)
                .windowInsetsPadding(
                    if (screen == AppScreen.PLAY_GAME || screen == AppScreen.SPLASH) WindowInsets(0, 0, 0, 0)
                    else WindowInsets.safeDrawing
                )
        ) {
            when (screen) {
                AppScreen.SPLASH -> SplashScreen(
                    lang = profile.language,
                    onComplete = { vm.finishSplash() }
                )

                AppScreen.MENU -> MainMenuScreen(
                    profile = profile,
                    onPlayNow = { vm.launchMatch(profile.selectedWorldId, selectedMode) },
                    onAdventure = { vm.selectMode(GameMode.ADVENTURE_COOP); vm.navigate(AppScreen.WORLDS) },
                    onSurvival = { vm.launchMatch(profile.selectedWorldId, GameMode.SURVIVAL) },
                    onNavigate = { vm.navigate(it) },
                    onToggleLanguage = {
                        vm.setLanguage(if (profile.language == AppLanguage.AR) AppLanguage.EN else AppLanguage.AR)
                    },
                    onSecretDevTap = { vm.openDevPinDialog() },
                    onEditIdentity = { vm.openNameDialog() }
                )

                AppScreen.PLAY_GAME -> {
                    val active = engine
                    if (active != null) {
                        PlayGameScreen(
                            engine = active,
                            profile = profile,
                            onMatchFinished = { vm.recordMatchCompleted(it) },
                            onUseConsumable = { vm.consumeItemInGame(it) },
                            onSendEmote = { vm.lan.sendEmote(profile.nickname, it) },
                            onPublishLanSnapshot = { vm.lan.publishLocalSnapshot(it) },
                            onReplay = {
                                vm.launchMatch(
                                    worldId = active.world.id,
                                    mode = active.mode,
                                    isFriendsHub = active.isFriendsHub,
                                    isMultiplayer = active.isMultiplayerSession
                                )
                            },
                            onExit = { vm.goBack() }
                        )
                    } else {
                        LaunchedEffect(Unit) { vm.navigate(AppScreen.MENU) }
                    }
                }

                AppScreen.WORLDS -> WorldsAndModesScreen(
                    profile = profile,
                    selectedMode = selectedMode,
                    onSelectMode = { vm.selectMode(it) },
                    onBuyOrSelectWorld = { vm.buyOrSelectWorld(it) },
                    onLivesChange = { vm.setDefaultLives(it) },
                    onLaunch = { wId, mode -> vm.launchMatch(wId, mode) },
                    onBack = { vm.goBack() }
                )

                AppScreen.CHARACTERS -> CharactersScreen(
                    profile = profile,
                    onBuyOrSelectHero = { vm.buyOrSelectHero(it) },
                    onUpgradeHero = { vm.upgradeHero(it) },
                    onBuyOrSelectSkin = { vm.buyOrSelectSkin(it) },
                    onBack = { vm.goBack() }
                )

                AppScreen.WEAPONS -> WeaponsScreen(
                    profile = profile,
                    onBuyOrEquipWeapon = { vm.buyOrEquipWeapon(it) },
                    onUpgradeWeapon = { vm.upgradeWeapon(it) },
                    onBack = { vm.goBack() }
                )

                AppScreen.EQUIPMENT -> EquipmentScreen(
                    profile = profile,
                    onBuyOrEquip = { vm.buyOrEquipEquipment(it) },
                    onBuyConsumable = { vm.buyConsumable(it) },
                    onBack = { vm.goBack() }
                )

                AppScreen.INVENTORY -> InventoryScreen(
                    profile = profile,
                    onNavigate = { vm.navigate(it) },
                    onBack = { vm.goBack() }
                )

                AppScreen.COMPANIONS -> CompanionsScreen(
                    profile = profile,
                    onBuyOrSelect = { vm.buyOrSelectCompanion(it) },
                    onUpgrade = { vm.upgradeCompanion(it) },
                    onBack = { vm.goBack() }
                )

                AppScreen.SHOP -> ShopScreen(
                    profile = profile,
                    onBuyHero = { vm.buyOrSelectHero(it) },
                    onBuyWeapon = { vm.buyOrEquipWeapon(it) },
                    onBuyEquipment = { vm.buyOrEquipEquipment(it) },
                    onBuySkin = { vm.buyOrSelectSkin(it) },
                    onBuyCompanion = { vm.buyOrSelectCompanion(it) },
                    onBuyConsumable = { vm.buyConsumable(it) },
                    onOpenDevPin = { vm.openDevPinDialog() },
                    onBack = { vm.goBack() }
                )

                AppScreen.CHALLENGES -> ChallengesScreen(
                    profile = profile,
                    progressFor = { vm.metricProgress(it) },
                    onClaim = { vm.claimChallenge(it) },
                    onBack = { vm.goBack() }
                )

                AppScreen.ACHIEVEMENTS -> AchievementsScreen(
                    profile = profile,
                    progressFor = { vm.metricProgress(it) },
                    onClaim = { vm.claimAchievement(it) },
                    onBack = { vm.goBack() }
                )

                AppScreen.MULTIPLAYER -> MultiplayerLobbyScreen(
                    profile = profile,
                    lanState = lanState,
                    onHost = { wId, mode -> vm.hostLanRoom(wId, mode) },
                    onJoin = { ip, port -> vm.joinLanRoom(ip, port) },
                    onStartDiscovery = { vm.lan.startDiscovery() },
                    onStopDiscovery = { vm.lan.stopDiscovery() },
                    onEditIdentity = { vm.openNameDialog() },
                    onUpdateHostSettings = { wId, mode -> vm.lan.updateHostSettings(wId, mode) },
                    onStartMatch = {
                        vm.lan.startMultiplayerMatch()
                        val st = vm.lan.state.value
                        vm.launchMatch(st.selectedWorldId, st.selectedMode, st.sharedSeed, isMultiplayer = true)
                    },
                    onLeave = { vm.lan.leaveRoom() },
                    onSendEmote = { vm.lan.sendEmote(profile.nickname, it) },
                    onBack = { vm.goBack() }
                )

                AppScreen.FRIENDS_HUB -> FriendsHubScreen(
                    profile = profile,
                    onEnterPlaza = {
                        vm.launchMatch(
                            worldId = "green_valley",
                            mode = GameMode.ADVENTURE_COOP,
                            seed = 2026L,
                            isFriendsHub = true,
                            isMultiplayer = vm.lanState.value.connected
                        )
                    },
                    onOpenMultiplayer = { vm.navigate(AppScreen.MULTIPLAYER) },
                    onBack = { vm.goBack() }
                )

                AppScreen.SETTINGS -> SettingsScreen(
                    profile = profile,
                    onLanguage = { vm.setLanguage(it) },
                    onNickname = { vm.setNickname(it) },
                    onLives = { vm.setDefaultLives(it) },
                    onGraphics = { vm.setGraphicsQuality(it) },
                    onAudio = { se, me, sv, mv -> vm.setAudio(se, me, sv, mv) },
                    onOpenControlEditor = { vm.navigate(AppScreen.CONTROL_EDITOR) },
                    onExportBackup = { vm.exportBackup() },
                    onImportBackup = { vm.importBackup(it) },
                    onResetProgress = { vm.resetAllProgress() },
                    onSecretDevTrigger = { vm.openDevPinDialog() },
                    onBack = { vm.goBack() }
                )

                AppScreen.CONTROL_EDITOR -> TouchControlEditorScreen(
                    profile = profile,
                    onUpdate = { id, cfg -> vm.updateControlButton(id, cfg) },
                    onReset = { vm.resetTouchLayout() },
                    onBack = { vm.goBack() }
                )

                AppScreen.ABOUT_US -> AboutUsScreen(
                    profile = profile,
                    onBack = { vm.goBack() }
                )

                AppScreen.DEV_CONSOLE -> DeveloperConsoleScreen(
                    profile = profile,
                    onToggleUnlimitedCoins = { vm.devToggleUnlimitedCoins() },
                    onUnlockAll = { vm.devUnlockEverything() },
                    onTestBoss = { vm.launchMatch(profile.selectedWorldId, GameMode.BOSS_BATTLE) },
                    onTestSeed = { seed -> vm.launchMatch(profile.selectedWorldId, GameMode.ADVENTURE_COOP, seed = seed) },
                    onResetNormal = { vm.resetAllProgress() },
                    onBack = { vm.goBack() }
                )
            }

            if (devPinOpen) {
                DevPinDialog(
                    lang = profile.language,
                    onDismiss = { vm.dismissDevPinDialog() },
                    onSubmit = { vm.verifyDevPin(it) }
                )
            }

            if (nameDialogOpen) {
                PlayerIdentityDialog(
                    profile = profile,
                    canDismiss = profile.hasEnteredName,
                    onSave = { name, sym, colorHex -> vm.savePlayerIdentity(name, sym, colorHex) },
                    onDismiss = { vm.dismissNameDialog() }
                )
            }

            toast?.let { msg ->
                Surface(
                    shape = RoundedCornerShape(50.dp),
                    color = MwNavyCard,
                    border = androidx.compose.foundation.BorderStroke(1.5.dp, MwGold),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 18.dp)
                ) {
                    Text(
                        text = msg,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                    )
                }
            }
        }
    }
}
