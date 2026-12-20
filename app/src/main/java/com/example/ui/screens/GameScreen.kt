package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FlightTakeoff
import androidx.compose.material.icons.filled.Handyman
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ControlButtonConfig
import com.example.data.model.ControlButtonId
import com.example.data.model.GameCatalog
import com.example.data.model.GameMode
import com.example.data.model.PlayerProfile
import com.example.data.model.defaultTouchLayout
import com.example.engine.EnemyKind
import com.example.engine.GameEngine
import com.example.engine.GameInput
import com.example.engine.GameRenderer.renderGame
import com.example.engine.MatchResultSummary
import com.example.engine.RemotePlayerSnapshot
import com.example.ui.i18n.tr
import com.example.ui.theme.MwCoral
import com.example.ui.theme.MwCyan
import com.example.ui.theme.MwEmerald
import com.example.ui.theme.MwGold
import com.example.ui.theme.MwNavyCard
import com.example.ui.theme.MwNavyDeep
import com.example.ui.theme.MwOrange
import kotlin.math.hypot
import kotlin.math.roundToInt

@Composable
fun PlayGameScreen(
    engine: GameEngine,
    profile: PlayerProfile,
    onMatchFinished: (MatchResultSummary) -> Unit,
    onUseConsumable: (String) -> Boolean,
    onSendEmote: (String) -> Unit,
    onPublishLanSnapshot: (RemotePlayerSnapshot) -> Unit,
    onReplay: () -> Unit,
    onExit: () -> Unit
) {
    val lang = profile.language
    val isPaused = engine.isPaused
    val isFinished = engine.isFinished
    val matchResult = engine.matchResult

    BackHandler {
        if (engine.isFinished) onExit() else engine.isPaused = !engine.isPaused
    }

    var frameTick by remember { mutableIntStateOf(0) }
    var recordedFinish by remember(engine) { mutableStateOf(false) }

    // Dual multitouch joysticks: RIGHT = Movement, LEFT = 2D Flight Jetpack
    var moveJoyX by remember { mutableFloatStateOf(0f) }
    var flyJoyX by remember { mutableFloatStateOf(0f) }
    var flyJoyY by remember { mutableFloatStateOf(0f) }

    var showEmoteSheet by remember { mutableStateOf(false) }
    var jumpHeld by remember { mutableStateOf(false) }
    var jumpJustQueued by remember { mutableStateOf(false) }
    var fireHeld by remember { mutableStateOf(false) }
    var interactQueued by remember { mutableStateOf(false) }
    var grappleQueued by remember { mutableStateOf(false) }

    var canvasW by remember { mutableFloatStateOf(1280f) }
    var canvasH by remember { mutableFloatStateOf(720f) }

    // Reset held inputs whenever paused so nothing stays stuck on resume
    LaunchedEffect(isPaused) {
        if (isPaused) {
            moveJoyX = 0f
            flyJoyX = 0f
            flyJoyY = 0f
            jumpHeld = false
            fireHeld = false
        }
    }

    // 60 FPS Game Loop synced cleanly to Choreographer frames
    LaunchedEffect(engine) {
        var lastNs = 0L
        var lanAccum = 0f
        while (true) {
            withFrameNanos { ns ->
                val dt = if (lastNs == 0L) 0.016f else ((ns - lastNs) / 1_000_000_000f).coerceIn(0.001f, 0.045f)
                lastNs = ns
                val input = GameInput(
                    moveX = moveJoyX,
                    flyX = flyJoyX,
                    flyY = flyJoyY,
                    jumpPressed = jumpHeld,
                    jumpJustPressed = jumpJustQueued,
                    flyPressed = false,
                    firePressed = fireHeld,
                    interactJustPressed = interactQueued,
                    grappleJustPressed = grappleQueued
                )
                jumpJustQueued = false
                interactQueued = false
                grappleQueued = false

                val scale = (canvasH / 600f).coerceIn(0.65f, 1.55f)
                if (canvasW > 1f && canvasH > 1f) {
                    engine.step(dt, input, canvasW / scale, canvasH / scale)
                }

                lanAccum += dt
                if (engine.isMultiplayerSession && !engine.isPaused && lanAccum >= 0.08f) {
                    lanAccum = 0f
                    val p = engine.player
                    onPublishLanSnapshot(
                        RemotePlayerSnapshot(
                            playerId = p.id, nickname = p.nickname,
                            heroId = p.hero.id, skinId = p.skin.id,
                            x = p.x, y = p.y, facing = p.facing, isFlying = p.isFlying,
                            hp = p.hp, maxHp = p.maxHp, lives = p.lives, team = p.team, score = p.score,
                            badgeSymbol = p.badgeSymbol,
                            badgeColorHex = p.badgeColorHex,
                            vx = p.vx,
                            vy = p.vy,
                            isShooting = p.shootBlend > 0.25f,
                            isHurt = p.damageFlash > 0f,
                            emoteText = engine.activeEmote
                        )
                    )
                }

                if (engine.isFinished && !recordedFinish) {
                    recordedFinish = true
                    engine.matchResult?.let(onMatchFinished)
                }
                if (!engine.isPaused) {
                    frameTick++
                }
            }
        }
    }

    val defaults = remember { defaultTouchLayout() }
    val layout = profile.controlLayout
    val boss = engine.level.enemies.firstOrNull { it.alive && it.kind == EnemyKind.WORLD_BOSS }

    // Keep physical touch controls locked LTR so RIGHT is ALWAYS physical RIGHT and LEFT is ALWAYS physical LEFT
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize().background(MwNavyDeep)) {
            val density = LocalDensity.current
            val maxWpx = with(density) { maxWidth.toPx() }
            val maxHpx = with(density) { maxHeight.toPx() }
            canvasW = maxWpx
            canvasH = maxHpx

            // Live 2D World Canvas
            Canvas(modifier = Modifier.fillMaxSize()) {
                @Suppress("UNUSED_EXPRESSION") frameTick
                renderGame(engine)
            }

            // Top Compact HUD (Docked Pause Button on Top Right — ZERO Overlap!)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                // Left HUD: Clear HP Bar (current/max) + Energy + Jetpack + Coins
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xCC0E1C36))
                        .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    val hpRatio = (engine.player.hp.toFloat() / engine.player.maxHp.coerceAtLeast(1)).coerceIn(0f, 1f)
                    val hpBarColor = when {
                        hpRatio > 0.55f -> MwEmerald
                        hpRatio > 0.28f -> MwGold
                        else -> MwCoral
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Icon(
                            imageVector = Icons.Filled.Favorite,
                            contentDescription = null,
                            tint = hpBarColor,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            "${engine.player.hp}/${engine.player.maxHp}",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Spacer(Modifier.width(4.dp))
                        Icon(Icons.Filled.MonetizationOn, contentDescription = null, tint = MwGold, modifier = Modifier.size(15.dp))
                        Text("${engine.coinsCollected}", color = MwGold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    HudMeter(hpBarColor, hpRatio, "HP")
                    HudMeter(MwCyan, engine.player.energy / engine.player.maxEnergy.coerceAtLeast(1f), "EN")
                    HudMeter(MwOrange, engine.player.fuel / engine.player.maxFuel.coerceAtLeast(1f), "JP")
                }

                // Center HUD: Live Survival Time, Distance, Kills, Wave, Biome + Boss Bar
                val totalSec = engine.survivalTimeSec.toInt().coerceAtLeast(0)
                val mins = totalSec / 60
                val secs = totalSec % 60
                val timeStr = "%02d:%02d".format(mins, secs)
                val distMeters = engine.distanceTraveledMeters.toInt()
                val liveBiome = engine.currentBiome
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xCC0E1C36),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = if (engine.isFriendsHub) {
                                    tr(lang, "ساحة الأصدقاء • استكشاف مفتوح", "Friends Hub • Open World")
                                } else {
                                    "$timeStr • ${distMeters}m • KO ${engine.enemiesDefeated} • W${engine.wave}"
                                },
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "${tr(lang, liveBiome.nameAr, liveBiome.nameEn)} • ${engine.activeWeapon.nameEn}",
                                color = MwCyan,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    if (boss != null) {
                        Column(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xDD0E1C36))
                                .border(1.dp, MwCoral.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 4.dp)
                                .width(220.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                tr(lang, liveBiome.bossNameAr, liveBiome.bossNameEn),
                                color = MwGold,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(2.dp))
                            Box(
                                modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)).background(Color(0xFF334155))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth((boss.hp.toFloat() / boss.maxHp.coerceAtLeast(1)).coerceIn(0f, 1f))
                                        .height(7.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(MwCoral)
                                )
                            }
                        }
                    }
                    if (engine.isFriendsHub) {
                        Spacer(Modifier.height(6.dp))
                        Surface(
                            onClick = { showEmoteSheet = !showEmoteSheet },
                            shape = RoundedCornerShape(50.dp),
                            color = MwCyan.copy(alpha = 0.9f),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.ChatBubbleOutline, contentDescription = null, tint = MwNavyDeep, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(tr(lang, "عبارات آمنة", "Emotes"), color = MwNavyDeep, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                    }
                }

                // Right HUD: Quick Consumables + Docked Pause/Resume Button (Zero Overlap!)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GameCatalog.consumables.forEach { cons ->
                        val count = profile.consumableCounts[cons.id] ?: 0
                        val badgeLabel = when (cons.id) {
                            "cons_hp" -> "HP"
                            "cons_energy" -> "EN"
                            else -> "SH"
                        }
                        Surface(
                            onClick = { if (count > 0 && !isPaused && !isFinished) onUseConsumable(cons.id) },
                            shape = CircleShape,
                            color = Color(0xCC0E1C36),
                            border = androidx.compose.foundation.BorderStroke(1.5.dp, Color(cons.color)),
                            modifier = Modifier.size(48.dp).testTag("cons_${cons.id}")
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(badgeLabel, color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                Text("$count", color = Color(cons.color), fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                            }
                        }
                    }
                    Spacer(Modifier.width(4.dp))
                    IconButton(
                        onClick = { if (!isFinished) engine.isPaused = !engine.isPaused },
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(if (isPaused) MwEmerald else Color(0xEE334155))
                            .border(2.dp, Color.White.copy(alpha = 0.85f), CircleShape)
                            .testTag("btn_pause")
                    ) {
                        Icon(
                            imageVector = if (isPaused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                            contentDescription = tr(lang, "إيقاف مؤقت", "Pause"),
                            tint = if (isPaused) MwNavyDeep else Color.White,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
            }

            // Safe Preset Emotes Bar (Friends Hub — NO open chat!)
            if (showEmoteSheet) {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 96.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xEE0E1C36))
                        .padding(6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    GameCatalog.safePhrases.take(4).forEach { (ar, en) ->
                        val phrase = tr(lang, ar, en)
                        Surface(
                            onClick = {
                                engine.triggerSafeEmote(phrase)
                                onSendEmote(phrase)
                                showEmoteSheet = false
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = MwNavyCard,
                            modifier = Modifier.height(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                                Text(phrase, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }

            // Dual Multitouch Controls Layer
            // RIGHT: Movement Joystick + Jump + Interact
            // LEFT: 2D Jetpack Flight Joystick + Fire + Switch Weapon + Grapple
            if (!isPaused && !isFinished) {
                // RIGHT: Movement Joystick
                val moveCfg = layout[ControlButtonId.JOYSTICK] ?: defaults[ControlButtonId.JOYSTICK]!!
                MultiTouchJoystick(
                    cfg = moveCfg,
                    maxWpx = maxWpx,
                    maxHpx = maxHpx,
                    knobColor = MwEmerald,
                    label = tr(lang, "حركة", "MOVE"),
                    showHorizontalArrows = true,
                    tag = "joy_move",
                    onVectorChange = { x, _ -> moveJoyX = x }
                )

                // LEFT: 2D Flight Jetpack Joystick (Replaces old Fly button!)
                val flyCfg = layout[ControlButtonId.FLY] ?: defaults[ControlButtonId.FLY]!!
                MultiTouchJoystick(
                    cfg = flyCfg,
                    maxWpx = maxWpx,
                    maxHpx = maxHpx,
                    knobColor = MwCyan,
                    label = tr(lang, "طيران", "FLY"),
                    showFlightIcon = true,
                    tag = "joy_fly",
                    onVectorChange = { x, y ->
                        flyJoyX = x
                        flyJoyY = y
                    }
                )

                // LEFT: Fire button next to Flight Joystick
                PositionedHoldButton(
                    cfg = layout[ControlButtonId.FIRE] ?: defaults[ControlButtonId.FIRE]!!,
                    maxWpx = maxWpx, maxHpx = maxHpx,
                    icon = Icons.Filled.LocalFireDepartment,
                    label = tr(lang, "إطلاق", "FIRE"),
                    color = MwCoral,
                    tag = "btn_fire",
                    onHoldChange = { fireHeld = it }
                )

                // RIGHT: Jump button next to Movement Joystick
                PositionedHoldButton(
                    cfg = layout[ControlButtonId.JUMP] ?: defaults[ControlButtonId.JUMP]!!,
                    maxWpx = maxWpx, maxHpx = maxHpx,
                    icon = Icons.Filled.ArrowUpward,
                    label = tr(lang, "قفز", "JUMP"),
                    color = MwEmerald,
                    tag = "btn_jump",
                    onHoldChange = {
                        if (it && !jumpHeld) jumpJustQueued = true
                        jumpHeld = it
                    }
                )

                // LEFT: Switch Weapon & Grapple Hook
                PositionedTapButton(
                    cfg = layout[ControlButtonId.SWITCH_WEAPON] ?: defaults[ControlButtonId.SWITCH_WEAPON]!!,
                    maxWpx = maxWpx, maxHpx = maxHpx,
                    icon = Icons.Filled.SwapHoriz,
                    label = tr(lang, "سلاح", "GUN"),
                    color = MwGold,
                    tag = "btn_switch_weapon",
                    onClick = { engine.switchWeapon() }
                )
                PositionedTapButton(
                    cfg = layout[ControlButtonId.USE_GEAR] ?: defaults[ControlButtonId.USE_GEAR]!!,
                    maxWpx = maxWpx, maxHpx = maxHpx,
                    icon = Icons.Filled.Handyman,
                    label = tr(lang, "خطاف", "HOOK"),
                    color = MwOrange,
                    tag = "btn_grapple",
                    onClick = { grappleQueued = true }
                )

                // RIGHT: Open Chest / Interact
                PositionedTapButton(
                    cfg = layout[ControlButtonId.INTERACT] ?: defaults[ControlButtonId.INTERACT]!!,
                    maxWpx = maxWpx, maxHpx = maxHpx,
                    icon = Icons.Filled.TouchApp,
                    label = tr(lang, "فتح", "OPEN"),
                    color = Color(0xFFA855F7),
                    tag = "btn_interact",
                    onClick = { interactQueued = true }
                )
            }

            // Pause Overlay — reactive Compose state, guaranteed clickable above everything!
            if (isPaused && !isFinished) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xBB0E1C36))
                        .pointerInput(Unit) {
                            awaitEachGesture { awaitFirstDown(requireUnconsumed = true).consume() }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(24.dp))
                            .background(MwNavyCard)
                            .border(2.dp, MwCyan.copy(alpha = 0.6f), RoundedCornerShape(24.dp))
                            .padding(24.dp)
                            .width(290.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            tr(lang, "إيقاف مؤقت", "Paused"),
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White
                        )
                        Button(
                            onClick = { engine.isPaused = false },
                            colors = ButtonDefaults.buttonColors(containerColor = MwEmerald, contentColor = MwNavyDeep),
                            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("btn_resume")
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(tr(lang, "متابعة اللعب", "Resume"), fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = onReplay,
                            colors = ButtonDefaults.buttonColors(containerColor = MwGold, contentColor = MwNavyDeep),
                            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("btn_restart")
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(tr(lang, "إعادة الجولة", "Restart"), fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = onExit,
                            colors = ButtonDefaults.buttonColors(containerColor = MwCoral, contentColor = Color.White),
                            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("btn_pause_exit")
                        ) {
                            Text(tr(lang, "العودة للقائمة", "Main Menu"), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Death Statistics Overlay (triggered ONLY when player HP reaches 0!)
            matchResult?.let { res ->
                val st = res.survivalTimeSec.toInt().coerceAtLeast(0)
                val formattedTime = "%02d:%02d".format(st / 60, st % 60)
                Box(
                    modifier = Modifier.fillMaxSize().background(Color(0xD80E1C36)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(24.dp))
                            .background(MwNavyCard)
                            .border(2.dp, MwCoral, RoundedCornerShape(24.dp))
                            .padding(22.dp)
                            .width(360.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = tr(lang, "انتهت جولة البقاء", "SURVIVAL ENDED"),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MwCoral
                        )
                        Text(
                            "${tr(lang, res.world.nameAr, res.world.nameEn)} • ${tr(lang, "موجة", "Wave")} ${res.waveReached}",
                            color = MwCyan,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            ResultStat(tr(lang, "مدة البقاء", "Survived"), formattedTime, MwEmerald)
                            ResultStat(tr(lang, "الأعداء", "Defeated"), "${res.enemiesDefeated}", MwOrange)
                            ResultStat(tr(lang, "المسافة", "Distance"), "${res.distanceMeters}m", MwCyan)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            ResultStat(tr(lang, "أبعد نقطة", "Max Dist"), "${res.maxDistanceMeters}m", Color.White)
                            ResultStat("MW Coins", "+${res.coinsEarned}", MwGold)
                            ResultStat(tr(lang, "النقاط", "Score"), "${res.score}", Color.White)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = onReplay,
                                colors = ButtonDefaults.buttonColors(containerColor = MwGold, contentColor = MwNavyDeep),
                                modifier = Modifier.weight(1f).height(50.dp).testTag("btn_play_again")
                            ) {
                                Text(tr(lang, "العب مجدداً", "Play Again"), fontWeight = FontWeight.Bold)
                            }
                            Button(
                                onClick = onExit,
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF334155), contentColor = Color.White),
                                modifier = Modifier.weight(1f).height(50.dp).testTag("btn_result_menu")
                            ) {
                                Text(tr(lang, "القائمة", "Menu"), fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ResultStat(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = color, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
        Text(label, color = Color(0xFFCBD5E1), fontSize = 11.sp)
    }
}

@Composable
private fun HudMeter(color: Color, ratio: Float, tag: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(tag, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(22.dp))
        Box(
            modifier = Modifier
                .width(96.dp)
                .height(7.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Color(0xFF334155))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(ratio.coerceIn(0f, 1f))
                    .height(7.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(color)
            )
        }
    }
}

/**
 * True multitouch joystick using raw pointer events so players can move, fly, jump, and shoot simultaneously.
 */
@Composable
private fun MultiTouchJoystick(
    cfg: ControlButtonConfig,
    maxWpx: Float,
    maxHpx: Float,
    knobColor: Color,
    label: String,
    showHorizontalArrows: Boolean = false,
    showFlightIcon: Boolean = false,
    tag: String,
    onVectorChange: (Float, Float) -> Unit
) {
    val baseSize = (104f * cfg.scale).dp
    val density = LocalDensity.current
    val basePx = with(density) { baseSize.toPx() }
    val maxR = basePx * 0.34f
    var knobX by remember { mutableFloatStateOf(0f) }
    var knobY by remember { mutableFloatStateOf(0f) }
    var active by remember { mutableStateOf(false) }
    val currentOnChange by rememberUpdatedState(onVectorChange)

    Box(
        modifier = Modifier
            .offset {
                IntOffset(
                    (cfg.xFraction * maxWpx - basePx * 0.5f).roundToInt(),
                    (cfg.yFraction * maxHpx - basePx * 0.5f).roundToInt()
                )
            }
            .size(baseSize)
            .alpha(if (active) 1f else cfg.alpha)
            .clip(CircleShape)
            .background(Color(if (active) 0x880E1C36 else 0x550E1C36))
            .border(
                width = if (active) 3.dp else 2.dp,
                color = if (active) knobColor else Color.White.copy(alpha = 0.55f),
                shape = CircleShape
            )
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    active = true
                    val centerX = size.width * 0.5f
                    val centerY = size.height * 0.5f
                    fun updateFrom(px: Float, py: Float) {
                        val dx = px - centerX
                        val dy = py - centerY
                        val dist = hypot(dx, dy).coerceAtLeast(1f)
                        if (dist > maxR) {
                            knobX = dx / dist * maxR
                            knobY = dy / dist * maxR
                        } else {
                            knobX = dx
                            knobY = dy
                        }
                        currentOnChange(
                            (knobX / maxR).coerceIn(-1f, 1f),
                            (knobY / maxR).coerceIn(-1f, 1f)
                        )
                    }
                    updateFrom(down.position.x, down.position.y)
                    down.consume()
                    val pointerId = down.id
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                        if (!change.pressed) {
                            change.consume()
                            break
                        }
                        updateFrom(change.position.x, change.position.y)
                        change.consume()
                    }
                    active = false
                    knobX = 0f
                    knobY = 0f
                    currentOnChange(0f, 0f)
                }
            }
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        if (showHorizontalArrows) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = Color.White.copy(alpha = 0.45f), modifier = Modifier.size(16.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = Color.White.copy(alpha = 0.45f), modifier = Modifier.size(16.dp))
            }
        }
        if (showFlightIcon) {
            Icon(
                Icons.Filled.FlightTakeoff,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.35f),
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 8.dp).size(16.dp)
            )
        }
        Box(
            modifier = Modifier
                .offset { IntOffset(knobX.roundToInt(), knobY.roundToInt()) }
                .size(baseSize * 0.44f)
                .clip(CircleShape)
                .background(knobColor.copy(alpha = 0.92f))
                .border(2.dp, Color.White, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(label, color = MwNavyDeep, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold)
        }
    }
}

/**
 * True multitouch hold button using raw pointerInput instead of clickable() so it works
 * seamlessly while both thumbs drag the Movement & Flight joysticks.
 */
@Composable
private fun PositionedHoldButton(
    cfg: ControlButtonConfig,
    maxWpx: Float,
    maxHpx: Float,
    icon: ImageVector,
    label: String,
    color: Color,
    tag: String,
    onHoldChange: (Boolean) -> Unit
) {
    val sizeDp = (68f * cfg.scale).dp
    val density = LocalDensity.current
    val sizePx = with(density) { sizeDp.toPx() }
    var pressed by remember { mutableStateOf(false) }
    val currentOnHold by rememberUpdatedState(onHoldChange)

    Box(
        modifier = Modifier
            .offset {
                IntOffset(
                    (cfg.xFraction * maxWpx - sizePx * 0.5f).roundToInt(),
                    (cfg.yFraction * maxHpx - sizePx * 0.5f).roundToInt()
                )
            }
            .size(sizeDp)
            .alpha(if (pressed) 1f else cfg.alpha)
            .clip(CircleShape)
            .background(color.copy(alpha = if (pressed) 0.98f else 0.78f))
            .border(if (pressed) 3.dp else 2.dp, Color.White.copy(alpha = 0.85f), CircleShape)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    pressed = true
                    currentOnHold(true)
                    waitForUpOrCancellation()
                    pressed = false
                    currentOnHold(false)
                }
            }
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(24.dp))
            Text(label, color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun PositionedTapButton(
    cfg: ControlButtonConfig,
    maxWpx: Float,
    maxHpx: Float,
    icon: ImageVector,
    label: String,
    color: Color,
    tag: String,
    onClick: () -> Unit
) {
    val sizeDp = (52f * cfg.scale).dp
    val density = LocalDensity.current
    val sizePx = with(density) { sizeDp.toPx() }
    var pressed by remember { mutableStateOf(false) }
    val currentOnClick by rememberUpdatedState(onClick)

    Box(
        modifier = Modifier
            .offset {
                IntOffset(
                    (cfg.xFraction * maxWpx - sizePx * 0.5f).roundToInt(),
                    (cfg.yFraction * maxHpx - sizePx * 0.5f).roundToInt()
                )
            }
            .size(sizeDp)
            .alpha(if (pressed) 1f else cfg.alpha)
            .clip(CircleShape)
            .background(color.copy(alpha = if (pressed) 0.98f else 0.84f))
            .border(1.5.dp, Color.White.copy(alpha = 0.8f), CircleShape)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    pressed = true
                    val up = waitForUpOrCancellation()
                    pressed = false
                    if (up != null) currentOnClick()
                }
            }
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(20.dp))
            Text(label, color = Color.White, fontSize = 7.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun TouchControlEditorScreen(
    profile: PlayerProfile,
    onUpdate: (ControlButtonId, ControlButtonConfig) -> Unit,
    onReset: () -> Unit,
    onBack: () -> Unit
) {
    val lang = profile.language
    BackHandler(onBack = onBack)
    val editableButtons = remember {
        ControlButtonId.entries.filter { it != ControlButtonId.PAUSE }
    }
    var selectedId by remember { mutableStateOf(ControlButtonId.FLY) }
    val selectedCfg = profile.controlLayout[selectedId] ?: defaultTouchLayout()[selectedId]!!

    fun labelFor(id: ControlButtonId): String = when (id) {
        ControlButtonId.JOYSTICK -> tr(lang, "حركة", "MOVE")
        ControlButtonId.FLY -> tr(lang, "طيران", "FLY")
        ControlButtonId.FIRE -> tr(lang, "إطلاق", "FIRE")
        ControlButtonId.JUMP -> tr(lang, "قفز", "JUMP")
        ControlButtonId.SWITCH_WEAPON -> tr(lang, "سلاح", "GUN")
        ControlButtonId.USE_GEAR -> tr(lang, "خطاف", "HOOK")
        ControlButtonId.INTERACT -> tr(lang, "فتح", "OPEN")
        ControlButtonId.PAUSE -> tr(lang, "إيقاف", "PAUSE")
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize().background(MwNavyDeep)) {
            val density = LocalDensity.current
            val maxWpx = with(density) { maxWidth.toPx() }
            val maxHpx = with(density) { maxHeight.toPx() }

            // Side guide labels showing Left (Flight/Fire) vs Right (Movement/Jump)
            Text(
                tr(lang, "يسار: طيران وإطلاق", "LEFT: Fly & Fire"),
                color = MwCyan.copy(alpha = 0.55f),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.BottomStart).padding(16.dp)
            )
            Text(
                tr(lang, "يمين: حركة وقفز", "RIGHT: Move & Jump"),
                color = MwEmerald.copy(alpha = 0.55f),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp)
            )

            // Draggable previews for every customizable control
            editableButtons.forEach { id ->
                val cfg = profile.controlLayout[id] ?: defaultTouchLayout()[id]!!
                val currentCfg by rememberUpdatedState(cfg)
                val currentMaxW by rememberUpdatedState(maxWpx)
                val currentMaxH by rememberUpdatedState(maxHpx)
                val isJoystick = id == ControlButtonId.JOYSTICK || id == ControlButtonId.FLY
                val btnSize = ((if (isJoystick) 88f else 60f) * cfg.scale).dp
                val btnPx = with(density) { btnSize.toPx() }
                val isSelected = id == selectedId

                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                (cfg.xFraction * maxWpx - btnPx * 0.5f).roundToInt(),
                                (cfg.yFraction * maxHpx - btnPx * 0.5f).roundToInt()
                            )
                        }
                        .size(btnSize)
                        .alpha(cfg.alpha)
                        .clip(CircleShape)
                        .background(if (isSelected) MwGold else if (id == ControlButtonId.FLY) MwCyan.copy(alpha = 0.8f) else MwEmerald.copy(alpha = 0.72f))
                        .border(2.5.dp, Color.White, CircleShape)
                        .pointerInput(id) {
                            detectDragGestures { change, drag ->
                                change.consume()
                                selectedId = id
                                val c = currentCfg
                                val nx = ((c.xFraction * currentMaxW + drag.x) / currentMaxW).coerceIn(0.06f, 0.94f)
                                val ny = ((c.yFraction * currentMaxH + drag.y) / currentMaxH).coerceIn(0.22f, 0.90f)
                                onUpdate(id, c.copy(xFraction = nx, yFraction = ny))
                            }
                        }
                        .clickable { selectedId = id },
                    contentAlignment = Alignment.Center
                ) {
                    Text(labelFor(id), color = MwNavyDeep, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                }
            }

            // Top editing toolbar
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(12.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MwNavyCard.copy(alpha = 0.95f))
                    .border(1.dp, MwCyan.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .width(460.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "${tr(lang, "اسحب الأزرار • المحدد:", "Drag • Selected:")} ${labelFor(selectedId)}",
                        color = MwGold, fontWeight = FontWeight.Bold, fontSize = 12.sp
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Button(onClick = onReset, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF334155))) {
                            Text(tr(lang, "افتراضي", "Reset"), fontSize = 11.sp, color = Color.White)
                        }
                        Button(onClick = onBack, colors = ButtonDefaults.buttonColors(containerColor = MwEmerald, contentColor = MwNavyDeep)) {
                            Text(tr(lang, "حفظ", "Done"), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(tr(lang, "الحجم", "Size"), color = Color.White, fontSize = 11.sp, modifier = Modifier.width(60.dp))
                    Slider(
                        value = selectedCfg.scale,
                        onValueChange = { onUpdate(selectedId, selectedCfg.copy(scale = it)) },
                        valueRange = 0.72f..1.38f,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(tr(lang, "الشفافية", "Opacity"), color = Color.White, fontSize = 11.sp, modifier = Modifier.width(60.dp))
                    Slider(
                        value = selectedCfg.alpha,
                        onValueChange = { onUpdate(selectedId, selectedCfg.copy(alpha = it)) },
                        valueRange = 0.40f..1.0f,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}
