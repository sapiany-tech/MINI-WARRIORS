package com.example.engine

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import com.example.data.model.CompanionType
import com.example.data.model.GameCatalog
import com.example.data.model.GameMode
import com.example.data.model.WorldDef
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

object GameRenderer {

    fun DrawScope.renderGame(engine: GameEngine) {
        val world = engine.world
        val camX = engine.cameraX + if (engine.shakeTimer > 0f) (Random.nextFloat() - 0.5f) * 10f else 0f
        val camY = engine.cameraY + if (engine.shakeTimer > 0f) (Random.nextFloat() - 0.5f) * 8f else 0f
        val scaleY = size.height / 600f
        val scale = scaleY.coerceIn(0.65f, 1.55f)

        // 1. Multi-layer Parallax Sky & Biomes (All 7 Worlds visually distinct!)
        drawParallaxBackground(world, camX, engine.worldTime)

        // Transform world coordinates -> screen coordinates
        drawWorldSpace(engine, camX, camY, scale)
    }

    private fun DrawScope.drawParallaxBackground(world: WorldDef, camX: Float, time: Float) {
        drawRect(
            brush = Brush.verticalGradient(
                listOf(Color(world.skyTop), Color(world.skyBottom))
            )
        )

        // Sun / Planet / Aurora by world
        when (world.index) {
            5 -> { // Space Station: twinkling stars + glowing planet
                for (i in 0..38) {
                    val sx = ((i * 173f - camX * 0.05f) % size.width + size.width) % size.width
                    val sy = (i * 89f) % (size.height * 0.72f)
                    val twinkle = 0.45f + 0.55f * abs(sin(time * 2f + i))
                    drawCircle(Color.White.copy(alpha = twinkle), radius = if (i % 4 == 0) 2.6f else 1.5f, center = Offset(sx, sy))
                }
                drawCircle(
                    brush = Brush.radialGradient(listOf(Color(0xFF38BDF8), Color(0xFF1E3A8A)), center = Offset(size.width * 0.78f, size.height * 0.25f), radius = 110f),
                    radius = 90f,
                    center = Offset(size.width * 0.78f, size.height * 0.25f)
                )
            }
            2 -> { // Frozen World: soft aurora shimmer
                drawRect(
                    brush = Brush.horizontalGradient(
                        listOf(Color.Transparent, Color(0x5522D3EE), Color(0x4434D399), Color.Transparent)
                    ),
                    topLeft = Offset(0f, size.height * 0.08f),
                    size = Size(size.width, size.height * 0.22f)
                )
            }
            else -> {
                val sunX = size.width * 0.78f
                val sunY = size.height * 0.20f
                drawCircle(Color(0x33FFFFFF), radius = 78f, center = Offset(sunX, sunY))
                drawCircle(Color(0xFFFFF3B0), radius = 44f, center = Offset(sunX, sunY))
            }
        }

        // Far drifting clouds
        val cloudColor = if (world.index == 4 || world.index == 5) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.72f)
        for (i in 0..6) {
            val cx = ((i * 280f - camX * 0.12f - time * 10f) % (size.width + 260f) + (size.width + 260f)) % (size.width + 260f) - 130f
            val cy = size.height * (0.14f + (i % 3) * 0.09f)
            drawRoundRect(cloudColor, topLeft = Offset(cx, cy), size = Size(105f, 28f), cornerRadius = CornerRadius(18f, 18f))
            drawCircle(cloudColor, radius = 22f, center = Offset(cx + 32f, cy))
            drawCircle(cloudColor, radius = 17f, center = Offset(cx + 62f, cy + 2f))
        }

        // Far parallax mountains / pyramids / ruins / volcanoes
        val farPath = Path()
        val farBaseY = size.height * 0.76f
        val stepFar = 220f
        val offsetFar = (camX * 0.22f) % stepFar
        var x = -stepFar - offsetFar
        var idx = 0
        while (x < size.width + stepFar) {
            val peakH = when (world.index) {
                1 -> 130f + (idx % 2) * 35f // Pyramids
                4 -> 165f + (idx % 3) * 30f // Volcano peaks
                5 -> 95f // Station towers
                else -> 115f + (idx % 3) * 42f
            }
            if (world.index == 1) {
                farPath.moveTo(x, farBaseY)
                farPath.lineTo(x + stepFar * 0.5f, farBaseY - peakH)
                farPath.lineTo(x + stepFar, farBaseY)
                farPath.close()
            } else {
                farPath.moveTo(x, size.height)
                farPath.lineTo(x, farBaseY)
                farPath.lineTo(x + stepFar * 0.5f, farBaseY - peakH)
                farPath.lineTo(x + stepFar, farBaseY)
                farPath.lineTo(x + stepFar, size.height)
                farPath.close()
            }
            x += stepFar
            idx++
        }
        drawPath(farPath, Color(world.mountainFar).copy(alpha = 0.72f))

        // Near hills layer
        val nearBaseY = size.height * 0.84f
        val stepNear = 180f
        val offNear = (camX * 0.42f) % stepNear
        var nx = -stepNear - offNear
        var nIdx = 0
        while (nx < size.width + stepNear) {
            val h = 65f + (nIdx % 3) * 28f
            drawOval(
                color = Color(world.mountainNear).copy(alpha = 0.85f),
                topLeft = Offset(nx - 40f, nearBaseY - h),
                size = Size(stepNear + 80f, h * 2.1f)
            )
            nx += stepNear
            nIdx++
        }
    }

    private fun DrawScope.drawWorldSpace(engine: GameEngine, camX: Float, camY: Float, scale: Float) {
        val level = engine.level
        val world = engine.world
        fun sx(wx: Float): Float = (wx - camX) * scale
        fun sy(wy: Float): Float = (wy - camY) * scale

        // Platforms
        for (p in level.platforms) {
            val left = sx(p.x)
            val width = p.w * scale
            if (left + width < -40f || left > size.width + 40f) continue
            val top = sy(p.y)
            val height = p.h * scale

            when (p.type) {
                PlatformType.GROUND -> {
                    drawRoundRect(Color(world.groundBody), Offset(left, top), Size(width, height), CornerRadius(8f * scale))
                    drawRoundRect(Color(world.groundTop), Offset(left, top), Size(width, 22f * scale), CornerRadius(8f * scale))
                    // Cute surface highlights
                    var gx = left + 18f * scale
                    while (gx < left + width - 22f * scale) {
                        drawCircle(Color.White.copy(alpha = 0.22f), 4f * scale, Offset(gx, top + 9f * scale))
                        gx += 46f * scale
                    }
                }
                PlatformType.BOUNCE_PAD -> {
                    drawRoundRect(Color(0xFFFFB703), Offset(left, top), Size(width, height), CornerRadius(10f * scale))
                    drawRoundRect(Color(0xFFFF4D6D), Offset(left + 6f * scale, top - 4f * scale), Size(width - 12f * scale, 9f * scale), CornerRadius(6f * scale))
                }
                PlatformType.SECRET_LEDGE -> {
                    drawRoundRect(Color(0xFF8B5CF6).copy(alpha = 0.9f), Offset(left, top), Size(width, height), CornerRadius(9f * scale))
                    drawRoundRect(Color(0xFF22D3EE), Offset(left, top), Size(width, 7f * scale), CornerRadius(6f * scale))
                }
                else -> {
                    drawRoundRect(Color(world.groundBody), Offset(left, top + 4f * scale), Size(width, height - 4f * scale), CornerRadius(10f * scale))
                    drawRoundRect(Color(world.groundTop), Offset(left, top), Size(width, 10f * scale), CornerRadius(8f * scale))
                }
            }
        }

        // Hazards (safe cartoon glow spikes)
        for (h in level.hazards) {
            val left = sx(h.x)
            val width = h.w * scale
            if (left + width < 0f || left > size.width) continue
            val top = sy(h.y)
            val path = Path()
            val spikes = 4
            val sw = width / spikes
            for (i in 0 until spikes) {
                val x0 = left + i * sw
                path.moveTo(x0, top + h.h * scale)
                path.lineTo(x0 + sw * 0.5f, top)
                path.lineTo(x0 + sw, top + h.h * scale)
                path.close()
            }
            drawPath(path, Color(world.hazardColor))
        }

        // Goal Gate (Adventure / Sky Race)
        if (!engine.isFriendsHub && (engine.mode == GameMode.ADVENTURE_COOP || engine.mode == GameMode.SKY_RACE)) {
            val gx = sx(level.goalX)
            val gy = sy(level.goalY)
            drawRoundRect(Color(0xFFFFB703), Offset(gx - 28f * scale, gy - 30f * scale), Size(56f * scale, 120f * scale), CornerRadius(18f * scale))
            drawRoundRect(Color(0xFF22D3EE).copy(alpha = 0.72f), Offset(gx - 18f * scale, gy - 18f * scale), Size(36f * scale, 102f * scale), CornerRadius(14f * scale))
        }

        // Capture the Flag bases
        if (engine.mode == GameMode.CAPTURE_THE_FLAG) {
            drawFlag(sx(level.blueFlagX), sy(level.groundY), Color(0xFF38BDF8), scale)
            if (!engine.player.carryingFlag) {
                drawFlag(sx(level.redFlagX), sy(level.groundY), Color(0xFFFF4D6D), scale)
            }
        }

        // Sky Race Rings
        for (r in level.skyRings) {
            if (r.passed) continue
            val rx = sx(r.x)
            if (rx < -80f || rx > size.width + 80f) continue
            drawCircle(Color(0xFF22D3EE), r.radius * scale, Offset(rx, sy(r.y)), style = Stroke(width = 7f * scale))
            drawCircle(Color(0xFFFFD166), (r.radius - 7f) * scale, Offset(rx, sy(r.y)), style = Stroke(width = 2.5f * scale))
        }

        // Coins
        for (c in level.coins) {
            if (c.collected) continue
            val cx = sx(c.x)
            if (cx < -30f || cx > size.width + 30f) continue
            val cy = sy(c.y + sin(engine.worldTime * 4.5f + c.bobOffset) * 5f)
            drawCircle(Color(0xFFFFB703), 12f * scale, Offset(cx, cy))
            drawCircle(Color(0xFFFFF3B0), 7.5f * scale, Offset(cx, cy))
        }

        // Treasure Chests (Fox companion reveals sparkles on secret chests!)
        val showFoxHint = engine.companionDef?.type == CompanionType.FOX
        for (ch in level.chests) {
            val cx = sx(ch.x)
            if (cx < -60f || cx > size.width + 60f) continue
            val cy = sy(ch.y)
            val bodyCol = if (ch.opened) Color(0xFF64748B) else if (ch.isSecret) Color(0xFFA855F7) else Color(0xFFD97706)
            drawRoundRect(bodyCol, Offset(cx, cy), Size(38f * scale, 30f * scale), CornerRadius(6f * scale))
            drawRoundRect(Color(0xFFFFD166), Offset(cx, cy + 12f * scale), Size(38f * scale, 5f * scale))
            drawCircle(Color(0xFFFFD166), 4.5f * scale, Offset(cx + 19f * scale, cy + 15f * scale))
            if (!ch.opened && (ch.isSecret || showFoxHint)) {
                val pulse = 0.4f + 0.5f * abs(sin(engine.worldTime * 5f + ch.id))
                drawCircle(Color(0xFFFFD166).copy(alpha = pulse * 0.45f), 26f * scale, Offset(cx + 19f * scale, cy + 14f * scale))
            }
        }

        // Enemies & Multi-phase World Bosses
        for (e in level.enemies) {
            if (!e.alive) continue
            val ex = sx(e.x)
            if (ex + e.w * scale < -60f || ex > size.width + 60f) continue
            val ey = sy(e.y)
            drawEnemy(e, ex, ey, scale, Color(world.enemyPrimary), Color(world.bossColor), engine.worldTime)
        }

        // Bots
        for (b in engine.bots) {
            drawHeroActor(b, sx(b.x), sy(b.y), scale, engine.worldTime)
        }

        // Remote Multiplayer Players (LAN Hotspot/Wi-Fi)
        for (rp in engine.remotePlayers.values) {
            val h = GameCatalog.heroById(rp.heroId)
            val s = GameCatalog.skinById(rp.skinId)
            val dummy = PlayerActor(
                id = rp.playerId, nickname = rp.nickname, hero = h, skin = s,
                x = rp.x, y = rp.y, hp = rp.hp, maxHp = rp.maxHp,
                energy = 100f, maxEnergy = 100f, fuel = 100f, maxFuel = 100f,
                lives = rp.lives, facing = rp.facing, isFlying = rp.isFlying, team = rp.team
            )
            drawHeroActor(dummy, sx(rp.x), sy(rp.y), scale, engine.worldTime)
        }

        // Companion
        engine.companionDef?.let { comp ->
            val cx = sx(engine.companionX)
            val cy = sy(engine.companionY)
            drawCircle(Color(comp.color), 13f * scale, Offset(cx, cy))
            drawCircle(Color(comp.accentColor), 6f * scale, Offset(cx + 4f * scale, cy - 2f * scale))
            drawCircle(Color.White, 3f * scale, Offset(cx + 5f * scale, cy - 3f * scale))
        }

        // Local Hero Player
        if (!engine.player.isDeadOut && engine.player.respawnTimer <= 0f) {
            // Grappling Hook Rope
            if (engine.player.grappleActive) {
                drawLine(
                    color = Color(0xFF22D3EE),
                    start = Offset(sx(engine.player.x + engine.player.w * 0.5f), sy(engine.player.y + 18f)),
                    end = Offset(sx(engine.player.grappleTargetX), sy(engine.player.grappleTargetY)),
                    strokeWidth = 4f * scale
                )
            }
            val blinkSkip = engine.player.invulnTimer > 0f && ((engine.worldTime * 16f).toInt() % 2 == 0)
            if (!blinkSkip) {
                drawHeroActor(engine.player, sx(engine.player.x), sy(engine.player.y), scale, engine.worldTime)
            }
            // Active bubble shield
            if (engine.player.shieldTimer > 0f) {
                drawCircle(
                    color = Color(0x5522D3EE),
                    radius = 36f * scale,
                    center = Offset(sx(engine.player.x + engine.player.w * 0.5f), sy(engine.player.y + engine.player.h * 0.5f))
                )
                drawCircle(
                    color = Color(0xFF22D3EE),
                    radius = 36f * scale,
                    center = Offset(sx(engine.player.x + engine.player.w * 0.5f), sy(engine.player.y + engine.player.h * 0.5f)),
                    style = Stroke(width = 3f * scale)
                )
            }
            // Safe Emote bubble above hero
            engine.activeEmote?.let { msg ->
                drawCanvasText(
                    msg,
                    sx(engine.player.x + engine.player.w * 0.5f),
                    sy(engine.player.y - 24f),
                    Color.White,
                    14f * scale
                )
            }
        }

        // Projectiles
        for (pr in engine.projectiles) {
            val px = sx(pr.x)
            val py = sy(pr.y)
            drawCircle(Color(pr.color).copy(alpha = 0.35f), (pr.radius + 5f) * scale, Offset(px, py))
            drawCircle(Color(pr.color), pr.radius * scale, Offset(px, py))
            drawCircle(Color.White.copy(alpha = 0.75f), (pr.radius * 0.42f) * scale, Offset(px - 2f, py - 2f))
        }

        // Particles (confetti / jetpack sparks / bursts)
        for (pt in engine.particles) {
            val alpha = (pt.life / pt.maxLife).coerceIn(0f, 1f)
            drawCircle(Color(pt.color).copy(alpha = alpha), pt.size * scale, Offset(sx(pt.x), sy(pt.y)))
        }

        // Floating damage & coin texts
        for (ft in engine.floatingTexts) {
            drawCanvasText(ft.text, sx(ft.x), sy(ft.y), Color(ft.color), 13.5f * scale)
        }
    }

    private fun DrawScope.drawHeroActor(actor: PlayerActor, x: Float, y: Float, scale: Float, time: Float) {
        val primary = Color(if (actor.skin.tintPrimary != 0L) actor.skin.tintPrimary else actor.hero.primaryColor)
        val secondary = Color(if (actor.skin.tintSecondary != 0L) actor.skin.tintSecondary else actor.hero.secondaryColor)
        val visor = Color(actor.hero.visorColor)
        val w = actor.w * scale
        val h = actor.h * scale
        val bob = if (actor.animState == HeroAnimState.WALK || actor.animState == HeroAnimState.RUN) sin(time * 16f) * 3f * scale else 0f

        // Parachute canopy when gliding
        if (actor.isGliding) {
            drawArc(
                color = Color(0xFFFFB703),
                startAngle = 180f, sweepAngle = 180f, useCenter = true,
                topLeft = Offset(x - 16f * scale, y - 40f * scale),
                size = Size(w + 32f * scale, 40f * scale)
            )
            drawLine(Color.White, Offset(x, y - 20f * scale), Offset(x + 8f * scale, y + 10f * scale), 2f * scale)
            drawLine(Color.White, Offset(x + w, y - 20f * scale), Offset(x + w - 8f * scale, y + 10f * scale), 2f * scale)
        }

        // Jetpack tank + flame
        val jpX = if (actor.facing > 0f) x - 8f * scale else x + w - 4f * scale
        drawRoundRect(secondary, Offset(jpX, y + 18f * scale + bob), Size(12f * scale, 22f * scale), CornerRadius(5f * scale))
        if (actor.isFlying) {
            drawOval(Color(0xFFFF6B2B), Offset(jpX - 2f * scale, y + 38f * scale), Size(16f * scale, 22f * scale))
            drawOval(Color(0xFFFFF3B0), Offset(jpX + 2f * scale, y + 38f * scale), Size(8f * scale, 13f * scale))
        }

        // Hero legs
        val stride = if (actor.animState == HeroAnimState.RUN || actor.animState == HeroAnimState.WALK) sin(time * 18f) * 6f * scale else 0f
        drawRoundRect(secondary, Offset(x + 6f * scale + stride * 0.4f, y + h - 14f * scale), Size(10f * scale, 14f * scale), CornerRadius(4f * scale))
        drawRoundRect(secondary, Offset(x + w - 16f * scale - stride * 0.4f, y + h - 14f * scale), Size(10f * scale, 14f * scale), CornerRadius(4f * scale))

        // Armored Body
        drawRoundRect(
            color = if (actor.damageFlash > 0f) Color.White else primary,
            topLeft = Offset(x + 3f * scale, y + 18f * scale + bob),
            size = Size(w - 6f * scale, 26f * scale),
            cornerRadius = CornerRadius(10f * scale)
        )

        // Helmet Head
        drawCircle(primary, 16f * scale, Offset(x + w * 0.5f, y + 14f * scale + bob))
        val visorOffset = if (actor.facing > 0f) 4f * scale else -14f * scale
        drawRoundRect(visor, Offset(x + w * 0.5f + visorOffset, y + 8f * scale + bob), Size(12f * scale, 9f * scale), CornerRadius(4f * scale))

        // Golden Star crest on helmet
        drawCircle(Color(0xFFFFD166), 3.6f * scale, Offset(x + w * 0.5f, y + 2f * scale + bob))

        // Carrying CTF flag
        if (actor.carryingFlag) {
            drawFlag(x + w * 0.5f, y - 4f * scale, Color(0xFFFF4D6D), scale * 0.7f)
        }

        // Small name label for bots/remote players
        if (actor.id != "local_player") {
            drawCanvasText(actor.nickname, x + w * 0.5f, y - 10f * scale, Color.White, 11f * scale)
        }
    }

    private fun DrawScope.drawEnemy(
        e: EnemyEntity, x: Float, y: Float, scale: Float,
        enemyColor: Color, bossColor: Color, time: Float
    ) {
        val w = e.w * scale
        val h = e.h * scale
        val baseColor = when {
            e.hitFlash > 0f -> Color.White
            e.snareTimer > 0f -> Color(0xFF4ADE80)
            e.slowTimer > 0f -> Color(0xFF67E8F9)
            e.kind == EnemyKind.WORLD_BOSS -> bossColor
            e.kind == EnemyKind.ARMORED_GUARD -> Color(0xFF475569)
            e.kind == EnemyKind.TREASURE_GUARDIAN -> Color(0xFFFFB703)
            else -> enemyColor
        }

        drawRoundRect(baseColor, Offset(x, y), Size(w, h), CornerRadius((if (e.kind == EnemyKind.WORLD_BOSS) 22f else 12f) * scale))
        // Glowing playful cartoon eyes
        val eyeY = y + h * 0.34f
        drawCircle(Color.White, (if (e.kind == EnemyKind.WORLD_BOSS) 11f else 5.5f) * scale, Offset(x + w * 0.32f, eyeY))
        drawCircle(Color.White, (if (e.kind == EnemyKind.WORLD_BOSS) 11f else 5.5f) * scale, Offset(x + w * 0.68f, eyeY))
        drawCircle(Color(0xFF0F172A), (if (e.kind == EnemyKind.WORLD_BOSS) 5f else 2.6f) * scale, Offset(x + w * 0.32f + e.facing * 2f * scale, eyeY))
        drawCircle(Color(0xFF0F172A), (if (e.kind == EnemyKind.WORLD_BOSS) 5f else 2.6f) * scale, Offset(x + w * 0.68f + e.facing * 2f * scale, eyeY))

        // Flying wings
        if (e.kind == EnemyKind.FLYING_SCOUT) {
            val flap = sin(time * 22f) * 9f * scale
            drawOval(Color(0xFFCBD5E1), Offset(x - 10f * scale, y + 6f * scale + flap), Size(14f * scale, 9f * scale))
            drawOval(Color(0xFFCBD5E1), Offset(x + w - 4f * scale, y + 6f * scale - flap), Size(14f * scale, 9f * scale))
        }

        // Boss crown & weak point glow
        if (e.kind == EnemyKind.WORLD_BOSS) {
            drawCircle(Color(0xFFFFD166), 14f * scale, Offset(x + w * 0.5f, y - 6f * scale))
            if (e.phase == 2) {
                drawCircle(Color(0xFFFF4D6D).copy(alpha = 0.35f), w * 0.62f, Offset(x + w * 0.5f, y + h * 0.5f), style = Stroke(width = 4f * scale))
            }
        }

        // Mini HP bar above damaged enemy
        if (e.hp < e.maxHp && e.kind != EnemyKind.WORLD_BOSS) {
            val ratio = (e.hp.toFloat() / e.maxHp).coerceIn(0f, 1f)
            drawRoundRect(Color(0xAA0F172A), Offset(x, y - 10f * scale), Size(w, 6f * scale), CornerRadius(3f * scale))
            drawRoundRect(Color(0xFFFF4D6D), Offset(x, y - 10f * scale), Size(w * ratio, 6f * scale), CornerRadius(3f * scale))
        }
    }

    private fun DrawScope.drawFlag(x: Float, groundY: Float, color: Color, scale: Float) {
        drawRect(Color.White, Offset(x - 2f * scale, groundY - 82f * scale), Size(4f * scale, 82f * scale))
        val path = Path().apply {
            moveTo(x + 2f * scale, groundY - 80f * scale)
            lineTo(x + 42f * scale, groundY - 64f * scale)
            lineTo(x + 2f * scale, groundY - 48f * scale)
            close()
        }
        drawPath(path, color)
    }

    private fun DrawScope.drawCanvasText(text: String, x: Float, y: Float, color: Color, sizePx: Float) {
        val paint = android.graphics.Paint().apply {
            isAntiAlias = true
            textAlign = android.graphics.Paint.Align.CENTER
            textSize = sizePx.coerceAtLeast(18f)
            isFakeBoldText = true
            this.color = android.graphics.Color.argb(
                (color.alpha * 255).toInt(),
                (color.red * 255).toInt(),
                (color.green * 255).toInt(),
                (color.blue * 255).toInt()
            )
            setShadowLayer(4f, 0f, 2f, android.graphics.Color.BLACK)
        }
        drawContext.canvas.nativeCanvas.drawText(text, x, y, paint)
    }
}
