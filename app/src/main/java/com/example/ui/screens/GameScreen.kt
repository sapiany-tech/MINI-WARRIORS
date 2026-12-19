package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppLanguage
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
    BackHandler {
        if (engine.isFinished) onExit() else engine.isPaused = !engine.isPaused
    }

    var frameTick by remember { mutableIntStateOf(0) }
    var recordedFinish by remember(engine) { mutableStateOf(false) }
    var joyX by remember { mutableFloatStateOf(0f) }
    var showEmoteSheet by remember { mutableStateOf(false) }

    var jumpHeld by remember { mutableStateOf(false) }
    var jumpJustQueued by remember { mutableStateOf(false) }
    var flyHeld by remember { mutableStateOf(false) }
    var fireHeld by remember { mutableStateOf(false) }
    var interactQueued by remember { mutableStateOf(false) }
    var grappleQueued by remember { mutableStateOf(false) }

    var canvasW by remember { mutableFloatStateOf(1280f) }
    var canvasH by remember { mutableFloatStateOf(720f) }

    // 60 FPS Game Loop synced cleanly to Choreographer frames
    LaunchedEffect(engine) {
        var lastNs = 0L
        var lanAccum = 0f
        while (true) {
            withFrameNanos { ns ->
                val dt = if (lastNs == 0L) 0.016f else ((ns - lastNs) / 1_000_000_000f).coerceIn(0.001f, 0.045f)
                lastNs = ns
                val input = GameInput(
                    moveX = joyX,
                    jumpPressed = jumpHeld,
                    jumpJustPressed = jumpJustQueued,
                    flyPressed = flyHeld,
                    firePressed = fireHeld,
                    interactJustPressed = interactQueued,
                    grappleJustPressed = grappleQueued
                )
                jumpJustQueued = false
                interactQueued = false
                grappleQueued = false

                val scale = (canvasH / 600f).coerceIn(0.65f, 1.55f)
                engine.step(dt, input, canvasW / scale, canvasH / scale)

                lanAccum += dt
                if (engine.isMultiplayerSession && lanAccum >= 0.08f) {
                    lanAccum = 0f
                    val p = engine.player
                    onPublishLanSnapshot(
                        RemotePlayerSnapshot(
                            playerId = p.id, nickname = p.nickname,
                            heroId = p.hero.id, skinId = p.skin.id,
                            x = p.x, y = p.y, facing = p.facing, isFlying = p.isFlying,
                            hp = p.hp, maxHp = p.maxHp, lives = p.lives, team = p.team, score = p.score
                        )
                    )
                }

                if (engine.isFinished && !recordedFinish) {
                    recordedFinish = true
                    engine.matchResult?.let(onMatchFinished)
                }
                frameTick++
            }
        }
    }

    val layout = profile.controlLayout
    val boss = engine.level.enemies.firstOrNull { it.alive && it.kind == EnemyKind.WORLD_BOSS }

    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(MwNavyDeep)) {
        val density = LocalDensity.current
        val maxWpx = with(density) { maxWidth.toPx() }
        val maxHpx = with(density) { maxHeight.toPx() }
        canvasW = maxWpx
        canvasH = maxHpx

        // Live 2D Cartoon World Canvas
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Read frameTick so Compose redraws smoothly each frame
            @Suppress("UNUSED_EXPRESSION") frameTick
            renderGame(engine)
        }

        // Top Compact HUD
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            // Left: HP / Energy / Fuel + Lives Hearts
            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xAA0E1C36))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    repeat(engine.startingLives.coerceAtMost(9)) { i ->
                        Icon(
                            imageVector = Icons.Filled.Favorite,
                            contentDescription = null,
                            tint = if (i < engine.player.lives) MwCoral else Color(0xFF334155),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    Icon(Icons.Filled.MonetizationOn, contentDescription = null, tint = MwGold, modifier = Modifier.size(15.dp))
                    Text("${engine.coinsCollected}", color = MwGold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                HudMeter(MwEmerald, engine.player.hp.toFloat() / engine.player.maxHp, "HP")
                HudMeter(MwCyan, engine.player.energy / engine.player.maxEnergy, "EN")
                HudMeter(MwOrange, engine.player.fuel / engine.player.maxFuel, "JP")
            }

            // Center: Boss HP Bar or Mode Objective / Timer
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (boss != null) {
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xBB0E1C36))
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                            .width(220.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            tr(lang, engine.world.bossNameAr, engine.world.bossNameEn),
                            color = MwGold,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(2.dp))
                        Box(
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).background(Color(0xFF334155))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth((boss.hp.toFloat() / boss.maxHp).coerceIn(0f, 1f))
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(MwCoral)
                            )
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xAA0E1C36)
                    ) {
                        val badge = when {
                            engine.isFriendsHub -> tr(lang, "ساحة الأصدقاء", "Friends Hub")
                            engine.mode == GameMode.SURVIVAL -> "${tr(lang, "موجة", "Wave")} ${engine.wave}"
                            engine.mode == GameMode.SKY_RACE -> "${tr(lang, "حلقات", "Rings")} ${engine.ringsPassed}"
                            engine.mode == GameMode.CAPTURE_THE_FLAG -> "B ${engine.blueScore} - ${engine.redScore} R"
                            engine.timeRemaining > 0f -> "${engine.timeRemaining.toInt()}s"
                            else -> tr(lang, engine.world.nameAr, engine.world.nameEn)
                        }
                        Text(
                            text = "$badge • ${engine.activeWeapon.nameEn}",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
                if (engine.isFriendsHub) {
                    Spacer(Modifier.height(6.dp))
                    Surface(
                        onClick = { showEmoteSheet = !showEmoteSheet },
                        shape = RoundedCornerShape(50.dp),
                        color = MwCyan.copy(alpha = 0.85f),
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

            // Right: Quick Consumables
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                GameCatalog.consumables.forEach { cons ->
                    val count = profile.consumableCounts[cons.id] ?: 0
                    Surface(
                        onClick = { if (count > 0) onUseConsumable(cons.id) },
                        shape = CircleShape,
                        color = Color(0xBB0E1C36),
                        border = androidx.compose.foundation.BorderStroke(1.5.dp, Color(cons.color)),
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("$count", color = Color(cons.color), fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                        }
                    }
                }
                Spacer(Modifier.width(52.dp)) // Space reserved for positioned Pause button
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

        // Customizable Touch Controls Layer
        if (!engine.isPaused && !engine.isFinished) {
            val joyCfg = layout[ControlButtonId.JOYSTICK] ?: defaultTouchLayout()[ControlButtonId.JOYSTICK]!!
            TouchJoystick(
                cfg = joyCfg,
                maxWpx = maxWpx,
                maxHpx = maxHpx,
                onMove = { joyX = it }
            )

            PositionedHoldButton(
                cfg = layout[ControlButtonId.FIRE]!!,
                maxWpx = maxWpx, maxHpx = maxHpx,
                icon = Icons.Filled.LocalFireDepartment,
                label = tr(lang, "إطلاق", "FIRE"),
                color = MwCoral,
                tag = "btn_fire",
                onHoldChange = { fireHeld = it }
            )
            PositionedHoldButton(
                cfg = layout[ControlButtonId.JUMP]!!,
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
            PositionedHoldButton(
                cfg = layout[ControlButtonId.FLY]!!,
                maxWpx = maxWpx, maxHpx = maxHpx,
                icon = Icons.Filled.FlightTakeoff,
                label = tr(lang, "طيران", "FLY"),
                color = MwCyan,
                tag = "btn_fly",
                onHoldChange = { flyHeld = it }
            )
            PositionedTapButton(
                cfg = layout[ControlButtonId.SWITCH_WEAPON]!!,
                maxWpx = maxWpx, maxHpx = maxHpx,
                icon = Icons.Filled.SwapHoriz,
                color = MwGold,
                tag = "btn_switch_weapon",
                onClick = { engine.switchWeapon() }
            )
            PositionedTapButton(
                cfg = layout[ControlButtonId.USE_GEAR]!!,
                maxWpx = maxWpx, maxHpx = maxHpx,
                icon = Icons.Filled.Handyman,
                color = MwOrange,
                tag = "btn_grapple",
                onClick = { grappleQueued = true }
            )
            PositionedTapButton(
                cfg = layout[ControlButtonId.INTERACT]!!,
                maxWpx = maxWpx, maxHpx = maxHpx,
                icon = Icons.Filled.TouchApp,
                color = Color(0xFFA855F7),
                tag = "btn_interact",
                onClick = { interactQueued = true }
            )
            PositionedTapButton(
                cfg = layout[ControlButtonId.PAUSE]!!,
                maxWpx = maxWpx, maxHpx = maxHpx,
                icon = Icons.Filled.Pause,
                color = Color(0xFF475569),
                tag = "btn_pause",
                onClick = { engine.isPaused = true }
            )
        }

        // Pause Overlay
        if (engine.isPaused && !engine.isFinished) {
            Box(
                modifier = Modifier.fillMaxSize().background(Color(0xAA0E1C36)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(24.dp))
                        .background(MwNavyCard)
                        .border(2.dp, MwCyan.copy(alpha = 0.5f), RoundedCornerShape(24.dp))
                        .padding(24.dp)
                        .width(280.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(tr(lang, "إيقاف مؤقت", "Paused"), style = MaterialTheme.typography.headlineMedium, color = Color.White)
                    Button(
                        onClick = { engine.isPaused = false },
                        colors = ButtonDefaults.buttonColors(containerColor = MwEmerald, contentColor = MwNavyDeep),
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(tr(lang, "متابعة", "Resume"), fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = onReplay,
                        colors = ButtonDefaults.buttonColors(containerColor = MwGold, contentColor = MwNavyDeep),
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(tr(lang, "إعادة الجولة", "Restart"), fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = onExit,
                        colors = ButtonDefaults.buttonColors(containerColor = MwCoral, contentColor = Color.White),
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) {
                        Text(tr(lang, "العودة للقائمة", "Main Menu"), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Match Result Summary Overlay
        engine.matchResult?.let { res ->
            Box(
                modifier = Modifier.fillMaxSize().background(Color(0xBB0E1C36)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(24.dp))
                        .background(MwNavyCard)
                        .border(2.dp, if (res.victory) MwGold else MwCoral, RoundedCornerShape(24.dp))
                        .padding(22.dp)
                        .width(340.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (res.victory) tr(lang, "انتصار رائع! 🎉", "VICTORY! 🎉")
                        else tr(lang, "حاول مرة أخرى! 💪", "ROUND OVER 💪"),
                        style = MaterialTheme.typography.headlineMedium,
                        color = if (res.victory) MwGold else MwCoral
                    )
                    Text(
                        "${tr(lang, res.world.nameAr, res.world.nameEn)} • ${tr(lang, res.mode.nameAr, res.mode.nameEn)}",
                        color = MwCyan, fontSize = 13.sp
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        ResultStat(tr(lang, "النقاط", "Score"), "${res.score}", Color.White)
                        ResultStat("MW Coins", "+${res.coinsEarned}", MwGold)
                        ResultStat(tr(lang, "الصناديق", "Chests"), "${res.chestsOpened}", MwEmerald)
                        ResultStat(tr(lang, "الأعداء", "Foes"), "${res.enemiesDefeated}", MwOrange)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = onReplay,
                            colors = ButtonDefaults.buttonColors(containerColor = MwGold, contentColor = MwNavyDeep),
                            modifier = Modifier.weight(1f).height(50.dp)
                        ) {
                            Text(tr(lang, "العب مجدداً", "Play Again"), fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = onExit,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF334155), contentColor = Color.White),
                            modifier = Modifier.weight(1f).height(50.dp)
                        ) {
                            Text(tr(lang, "القائمة", "Menu"), fontWeight = FontWeight.Bold)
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
        Text(tag, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(20.dp))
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

@Composable
private fun TouchJoystick(
    cfg: ControlButtonConfig,
    maxWpx: Float,
    maxHpx: Float,
    onMove: (Float) -> Unit
) {
    val baseSize = (96f * cfg.scale).dp
    val density = LocalDensity.current
    val basePx = with(density) { baseSize.toPx() }
    var knobX by remember { mutableFloatStateOf(0f) }
    var knobY by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = Modifier
            .offset {
                IntOffset(
                    (cfg.xFraction * maxWpx - basePx * 0.5f).roundToInt(),
                    (cfg.yFraction * maxHpx - basePx * 0.5f).roundToInt()
                )
            }
            .size(baseSize)
            .alpha(cfg.alpha)
            .clip(CircleShape)
            .background(Color(0x550E1C36))
            .border(2.dp, Color.White.copy(alpha = 0.5f), CircleShape)
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragEnd = {
                        knobX = 0f; knobY = 0f; onMove(0f)
                    },
                    onDragCancel = {
                        knobX = 0f; knobY = 0f; onMove(0f)
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val maxR = basePx * 0.36f
                        val nx = knobX + dragAmount.x
                        val ny = knobY + dragAmount.y
                        val dist = hypot(nx, ny).coerceAtLeast(1f)
                        if (dist > maxR) {
                            knobX = nx / dist * maxR
                            knobY = ny / dist * maxR
                        } else {
                            knobX = nx; knobY = ny
                        }
                        onMove((knobX / maxR).coerceIn(-1f, 1f))
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .offset { IntOffset(knobX.roundToInt(), knobY.roundToInt()) }
                .size(baseSize * 0.44f)
                .clip(CircleShape)
                .background(MwCyan.copy(alpha = 0.9f))
                .border(2.dp, Color.White, CircleShape)
        )
    }
}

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
    val sizeDp = (64f * cfg.scale).dp
    val density = LocalDensity.current
    val sizePx = with(density) { sizeDp.toPx() }
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    LaunchedEffect(pressed) { onHoldChange(pressed) }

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
            .background(color.copy(alpha = if (pressed) 0.95f else 0.72f))
            .border(2.dp, Color.White.copy(alpha = 0.75f), CircleShape)
            .clickable(interactionSource = interactionSource, indication = null) { }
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
    color: Color,
    tag: String,
    onClick: () -> Unit
) {
    val sizeDp = (48f * cfg.scale).dp
    val density = LocalDensity.current
    val sizePx = with(density) { sizeDp.toPx() }

    IconButton(
        onClick = onClick,
        modifier = Modifier
            .offset {
                IntOffset(
                    (cfg.xFraction * maxWpx - sizePx * 0.5f).roundToInt(),
                    (cfg.yFraction * maxHpx - sizePx * 0.5f).roundToInt()
                )
            }
            .size(sizeDp)
            .alpha(cfg.alpha)
            .clip(CircleShape)
            .background(color.copy(alpha = 0.8f))
            .border(1.5.dp, Color.White.copy(alpha = 0.7f), CircleShape)
            .testTag(tag)
    ) {
        Icon(icon, contentDescription = tag, tint = Color.White, modifier = Modifier.size(22.dp))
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
    var selectedId by remember { mutableStateOf(ControlButtonId.FIRE) }
    val selectedCfg = profile.controlLayout[selectedId] ?: defaultTouchLayout()[selectedId]!!

    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(MwNavyDeep)) {
        val density = LocalDensity.current
        val maxWpx = with(density) { maxWidth.toPx() }
        val maxHpx = with(density) { maxHeight.toPx() }

        // Draggable previews for every touch button
        profile.controlLayout.forEach { (id, cfg) ->
            val btnSize = (56f * cfg.scale).dp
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
                    .background(if (isSelected) MwGold else MwCyan.copy(alpha = 0.65f))
                    .border(2.dp, Color.White, CircleShape)
                    .pointerInput(id) {
                        detectDragGestures { change, drag ->
                            change.consume()
                            selectedId = id
                            val nx = ((cfg.xFraction * maxWpx + drag.x) / maxWpx).coerceIn(0.06f, 0.94f)
                            val ny = ((cfg.yFraction * maxHpx + drag.y) / maxHpx).coerceIn(0.10f, 0.90f)
                            onUpdate(id, cfg.copy(xFraction = nx, yFraction = ny))
                        }
                    }
                    .clickable { selectedId = id },
                contentAlignment = Alignment.Center
            ) {
                Text(id.name.take(4), color = MwNavyDeep, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
            }
        }

        // Top editing toolbar
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(12.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(MwNavyCard.copy(alpha = 0.94f))
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .width(420.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "${tr(lang, "اسحب الأزرار لتغيير موقعها", "Drag buttons to move")} • ${selectedId.name}",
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
                    valueRange = 0.72f..1.40f,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(tr(lang, "الشفافية", "Opacity"), color = Color.White, fontSize = 11.sp, modifier = Modifier.width(60.dp))
                Slider(
                    value = selectedCfg.alpha,
                    onValueChange = { onUpdate(selectedId, selectedCfg.copy(alpha = it)) },
                    valueRange = 0.35f..1.0f,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
