package com.example.engine

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import com.example.data.model.CompanionType
import com.example.data.model.GameCatalog
import com.example.data.model.WorldDef
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.sin
import kotlin.random.Random

object GameRenderer {

    private fun posMod(v: Float, m: Float): Float {
        if (m <= 0f) return 0f
        val r = v % m
        return if (r < 0f) r + m else r
    }

    fun DrawScope.renderGame(engine: GameEngine) {
        if (size.width <= 1f || size.height <= 1f) return
        val biome = engine.currentBiome
        val rawCamX = engine.cameraX + if (engine.shakeTimer > 0f) (Random.nextFloat() - 0.5f) * 10f else 0f
        val rawCamY = engine.cameraY + if (engine.shakeTimer > 0f) (Random.nextFloat() - 0.5f) * 8f else 0f
        val camX = if (rawCamX.isFinite()) rawCamX else 0f
        val camY = if (rawCamY.isFinite()) rawCamY else 0f
        val scaleY = size.height / 600f
        val scale = (if (scaleY.isFinite()) scaleY else 1f).coerceIn(0.65f, 1.55f)

        // 1. Seamless Infinite Sky & Altitude-Responsive Atmosphere (ZERO black void anywhere!)
        drawParallaxBackground(biome, camX, camY, engine.worldTime)

        // 2. Transform world coordinates -> screen coordinates
        drawWorldSpace(engine, biome, camX, camY, scale)
    }

    private fun DrawScope.drawParallaxBackground(world: WorldDef, camX: Float, camY: Float, time: Float) {
        // Altitude factor: 0 near ground, 1 high in stratosphere
        val altitude = ((-camY - 80f) / 1400f).coerceIn(0f, 1f)
        val topSky = lerp(Color(world.skyTop), Color(0xFF09122C), altitude * 0.85f)
        val bottomSky = lerp(Color(world.skyBottom), Color(0xFF1E3A5F), altitude * 0.65f)

        drawRect(
            brush = Brush.verticalGradient(listOf(topSky, bottomSky))
        )

        // Twinkling high-altitude / space stars
        val starAlphaBase = if (world.index == 5) 0.95f else (altitude * 1.15f).coerceIn(0f, 1f)
        if (starAlphaBase > 0.08f) {
            for (i in 0..42) {
                val sx = posMod(i * 173f - camX * 0.04f, size.width)
                val sy = posMod(i * 97f - camY * 0.03f, size.height)
                val twinkle = (0.4f + 0.6f * abs(sin(time * 2.2f + i))) * starAlphaBase
                drawCircle(
                    color = Color.White.copy(alpha = twinkle),
                    radius = if (i % 5 == 0) 2.5f else 1.4f,
                    center = Offset(sx, sy)
                )
            }
        }

        // Sun / Planet / Aurora by biome
        val celestialY = (size.height * 0.22f + altitude * 80f).coerceAtMost(size.height * 0.65f)
        when (world.index) {
            5 -> {
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0xFF38BDF8), Color(0xFF1E3A8A)),
                        center = Offset(size.width * 0.78f, celestialY),
                        radius = 115f
                    ),
                    radius = 92f,
                    center = Offset(size.width * 0.78f, celestialY)
                )
            }
            2 -> {
                drawRect(
                    brush = Brush.horizontalGradient(
                        listOf(Color.Transparent, Color(0x5522D3EE), Color(0x4434D399), Color.Transparent)
                    ),
                    topLeft = Offset(0f, size.height * 0.08f),
                    size = Size(size.width, size.height * 0.24f)
                )
            }
            else -> {
                val sunX = size.width * 0.78f
                drawCircle(Color(0x2EFFFFFF), radius = 84f, center = Offset(sunX, celestialY))
                drawCircle(Color(0xFFFFF3B0), radius = 46f, center = Offset(sunX, celestialY))
            }
        }

        // Multi-layer infinite clouds (wrap smoothly in X and Y so high flights pass through clouds!)
        val cloudColor = if (world.index == 4 || world.index == 5) {
            Color.White.copy(alpha = 0.16f)
        } else {
            Color.White.copy(alpha = 0.72f)
        }
        val wrapW = size.width + 320f
        for (i in 0..8) {
            val layer = if (i % 2 == 0) 0.10f else 0.20f
            val cx = posMod(i * 255f - camX * layer - time * (8f + layer * 20f), wrapW) - 160f
            val baseCy = posMod(i * 115f - camY * (layer * 0.85f), size.height + 160f) - 80f
            val cw = 96f + (i % 3) * 28f
            drawRoundRect(cloudColor, Offset(cx, baseCy), Size(cw, 26f), CornerRadius(16f))
            drawCircle(cloudColor, 20f + (i % 2) * 5f, Offset(cx + cw * 0.30f, baseCy))
            drawCircle(cloudColor, 16f, Offset(cx + cw * 0.60f, baseCy + 2f))
        }

        // Horizon mountains/hills sink smoothly downward as the player climbs high into the sky
        val horizonShift = (-camY * 0.26f).coerceAtLeast(-220f)
        val farBaseY = size.height * 0.78f + horizonShift
        if (farBaseY < size.height + 240f) {
            val farPath = Path()
            val stepFar = 220f
            val offsetFar = posMod(camX * 0.20f, stepFar)
            var x = -stepFar - offsetFar
            var idx = floor((camX * 0.20f) / stepFar).toInt()
            while (x < size.width + stepFar) {
                val m = abs(idx)
                val peakH = when (world.index) {
                    1 -> 130f + (m % 2) * 38f
                    4 -> 170f + (m % 3) * 32f
                    5 -> 95f + (m % 2) * 24f
                    else -> 118f + (m % 3) * 44f
                }
                if (world.index == 1) {
                    farPath.moveTo(x, farBaseY)
                    farPath.lineTo(x + stepFar * 0.5f, farBaseY - peakH)
                    farPath.lineTo(x + stepFar, farBaseY)
                    farPath.close()
                } else {
                    farPath.moveTo(x, size.height + 40f)
                    farPath.lineTo(x, farBaseY)
                    farPath.lineTo(x + stepFar * 0.5f, farBaseY - peakH)
                    farPath.lineTo(x + stepFar, farBaseY)
                    farPath.lineTo(x + stepFar, size.height + 40f)
                    farPath.close()
                }
                x += stepFar
                idx++
            }
            drawPath(farPath, Color(world.mountainFar).copy(alpha = 0.74f))

            // Near rolling hills (safe modulo for negative camX!)
            val nearBaseY = size.height * 0.87f + horizonShift * 1.15f
            val stepNear = 180f
            val offNear = posMod(camX * 0.38f, stepNear)
            var nx = -stepNear - offNear
            var nIdx = floor((camX * 0.38f) / stepNear).toInt()
            while (nx < size.width + stepNear) {
                val h = 62f + (abs(nIdx) % 3) * 28f
                drawOval(
                    color = Color(world.mountainNear).copy(alpha = 0.86f),
                    topLeft = Offset(nx - 40f, nearBaseY - h),
                    size = Size(stepNear + 80f, h * 2.2f)
                )
                nx += stepNear
                nIdx++
            }
        }
    }

    private fun DrawScope.drawWorldSpace(
        engine: GameEngine,
        currentBiome: WorldDef,
        camX: Float,
        camY: Float,
        scale: Float
    ) {
        val level = engine.level
        fun sx(wx: Float): Float = (wx - camX) * scale
        fun sy(wy: Float): Float = (wy - camY) * scale

        // Endless deep ground fill below terrain so diving camera never exposes void
        val floorTopScreen = sy(level.groundY + 180f)
        if (floorTopScreen < size.height) {
            drawRect(
                color = Color(currentBiome.groundBody).copy(alpha = 0.92f),
                topLeft = Offset(0f, floorTopScreen.coerceAtLeast(0f)),
                size = Size(size.width, size.height)
            )
        }

        // Streamed Buildings & Landmarks (behind players, landable roofs!)
        for (b in level.buildings.toList()) {
            val left = sx(b.x)
            val width = b.w * scale
            if (left + width < -60f || left > size.width + 60f) continue
            val top = sy(b.y)
            val height = b.h * scale
            if (top > size.height + 60f || top + height < -80f) continue
            drawBuilding(b, left, top, width, height, scale)
        }

        // Decorative Biome Props along endless negative and positive X!
        drawBiomeProps(engine.world.index, level.groundY, camX, camY, scale, engine.worldTime)

        // Streamed Platforms (using each platform's own biome palette for seamless transitions!)
        for (p in level.platforms.toList()) {
            val left = sx(p.x)
            val width = p.w * scale
            if (left + width < -40f || left > size.width + 40f) continue
            val top = sy(p.y)
            val height = p.h * scale
            if (top > size.height + 40f || top + height < -40f) continue
            val platBiome = GameCatalog.worlds.getOrElse(p.biomeIndex) { currentBiome }

            when (p.type) {
                PlatformType.GROUND -> {
                    drawRoundRect(Color(platBiome.groundBody), Offset(left, top), Size(width, height + 120f * scale), CornerRadius(8f * scale))
                    drawRoundRect(Color(platBiome.groundTop), Offset(left, top), Size(width, 22f * scale), CornerRadius(8f * scale))
                    var gx = left + 18f * scale
                    while (gx < left + width - 22f * scale) {
                        drawCircle(Color.White.copy(alpha = 0.22f), 4f * scale, Offset(gx, top + 9f * scale))
                        gx += 46f * scale
                    }
                }
                PlatformType.BUILDING_ROOF -> {
                    drawRoundRect(Color(0xFF334155), Offset(left, top), Size(width, height), CornerRadius(6f * scale))
                    drawRoundRect(Color(platBiome.groundTop), Offset(left, top), Size(width, 7f * scale), CornerRadius(4f * scale))
                }
                PlatformType.COVER_BARRIER -> {
                    // Reinforced tactical barricade enemies hide behind!
                    drawRoundRect(
                        brush = Brush.verticalGradient(listOf(Color(0xFF64748B), Color(0xFF1E293B))),
                        topLeft = Offset(left, top),
                        size = Size(width, height),
                        cornerRadius = CornerRadius(7f * scale)
                    )
                    drawRoundRect(Color(0xFFFFB703), Offset(left + 6f * scale, top + 6f * scale), Size(width - 12f * scale, 6f * scale), CornerRadius(3f * scale))
                    drawLine(Color(0xFF38BDF8), Offset(left + 8f * scale, top + height * 0.52f), Offset(left + width - 8f * scale, top + height * 0.52f), 3f * scale)
                }
                PlatformType.BOUNCE_PAD -> {
                    drawRoundRect(Color(0xFFFFB703), Offset(left, top), Size(width, height), CornerRadius(10f * scale))
                    drawRoundRect(Color(0xFFFF4D6D), Offset(left + 6f * scale, top - 4f * scale), Size(width - 12f * scale, 9f * scale), CornerRadius(6f * scale))
                }
                PlatformType.SECRET_LEDGE -> {
                    drawRoundRect(Color(0xFF8B5CF6).copy(alpha = 0.92f), Offset(left, top), Size(width, height), CornerRadius(9f * scale))
                    drawRoundRect(Color(0xFF22D3EE), Offset(left, top), Size(width, 7f * scale), CornerRadius(6f * scale))
                }
                else -> {
                    drawRoundRect(Color(platBiome.groundBody), Offset(left, top + 4f * scale), Size(width, height - 4f * scale), CornerRadius(10f * scale))
                    drawRoundRect(Color(platBiome.groundTop), Offset(left, top), Size(width, 10f * scale), CornerRadius(8f * scale))
                }
            }
        }

        // Hazards
        for (h in level.hazards.toList()) {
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
            drawPath(path, Color(currentBiome.hazardColor))
        }

        // Sky Boost Rings
        for (r in level.skyRings.toList()) {
            if (r.passed) continue
            val rx = sx(r.x)
            if (rx < -80f || rx > size.width + 80f) continue
            val ry = sy(r.y)
            if (ry < -80f || ry > size.height + 80f) continue
            drawCircle(Color(0xFF22D3EE), r.radius * scale, Offset(rx, ry), style = Stroke(width = 7f * scale))
            drawCircle(Color(0xFFFFD166), (r.radius - 7f) * scale, Offset(rx, ry), style = Stroke(width = 2.5f * scale))
        }

        // Coins
        for (c in level.coins.toList()) {
            if (c.collected) continue
            val cx = sx(c.x)
            if (cx < -30f || cx > size.width + 30f) continue
            val cy = sy(c.y + sin(engine.worldTime * 4.5f + c.bobOffset) * 5f)
            if (cy < -30f || cy > size.height + 30f) continue
            drawCircle(Color(0xFFFFB703), 12f * scale, Offset(cx, cy))
            drawCircle(Color(0xFFFFF3B0), 7.5f * scale, Offset(cx, cy))
        }

        // World Health Pickups (Medkits with glowing green cross!)
        for (hp in level.healthPickups.toList()) {
            if (hp.collected) continue
            val hx = sx(hp.x)
            if (hx < -45f || hx > size.width + 45f) continue
            val hy = sy(hp.y + sin(engine.worldTime * 4.2f + hp.bobOffset) * 5.5f)
            if (hy < -45f || hy > size.height + 45f) continue
            val pulse = 0.55f + 0.45f * abs(sin(engine.worldTime * 5f + hp.id))
            drawCircle(Color(0xFF22C55E).copy(alpha = 0.30f * pulse), 22f * scale, Offset(hx, hy))
            drawRoundRect(
                color = Color(0xFFF8FAFC),
                topLeft = Offset(hx - 14f * scale, hy - 12f * scale),
                size = Size(28f * scale, 24f * scale),
                cornerRadius = CornerRadius(6f * scale)
            )
            drawRoundRect(
                color = Color(0xFF22C55E),
                topLeft = Offset(hx - 14f * scale, hy - 12f * scale),
                size = Size(28f * scale, 24f * scale),
                cornerRadius = CornerRadius(6f * scale),
                style = Stroke(width = 2.2f * scale)
            )
            // Bright emerald medical cross
            drawRoundRect(Color(0xFF16A34A), Offset(hx - 3.5f * scale, hy - 8f * scale), Size(7f * scale, 16f * scale), CornerRadius(2f * scale))
            drawRoundRect(Color(0xFF16A34A), Offset(hx - 8f * scale, hy - 3.5f * scale), Size(16f * scale, 7f * scale), CornerRadius(2f * scale))
        }

        // Treasure Chests
        val showFoxHint = engine.companionDef?.type == CompanionType.FOX
        for (ch in level.chests.toList()) {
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

        // Smart Enemies & Escalating World Bosses (including collapse/death animation!)
        for (e in level.enemies.toList()) {
            if (!e.x.isFinite() || !e.y.isFinite()) continue
            val ex = sx(e.x)
            if (ex + e.w * scale < -90f || ex > size.width + 90f) continue
            val ey = sy(e.y)
            if (ey > size.height + 90f || ey + e.h * scale < -90f) continue
            val eb = GameCatalog.worlds.getOrElse(e.biomeIndex) { currentBiome }
            drawEnemy(e, ex, ey, scale, Color(eb.enemyPrimary), Color(eb.bossColor), engine.worldTime)
        }

        // Bots
        for (b in engine.bots.toList()) {
            if (!b.x.isFinite() || !b.y.isFinite()) continue
            drawHeroActor(b, sx(b.x), sy(b.y), scale, engine.worldTime, null)
        }

        // Remote Multiplayer Players (smoothly interpolated with distinct badges, crowns & emotes!)
        val remoteActors = if (engine.remoteSmoothed.isNotEmpty()) {
            engine.remoteSmoothed.values.toList()
        } else {
            engine.remotePlayers.values.map { rp ->
                PlayerActor(
                    id = rp.playerId, nickname = rp.nickname,
                    hero = GameCatalog.heroById(rp.heroId),
                    skin = GameCatalog.skinById(rp.skinId),
                    x = rp.x, y = rp.y, vx = rp.vx, vy = rp.vy,
                    hp = rp.hp, maxHp = rp.maxHp.coerceAtLeast(1),
                    energy = 100f, maxEnergy = 100f, fuel = 100f, maxFuel = 100f,
                    lives = rp.lives, facing = rp.facing, isFlying = rp.isFlying, team = rp.team,
                    badgeSymbol = rp.badgeSymbol, badgeColorHex = rp.badgeColorHex,
                    isHost = rp.isHost, remoteEmoteText = rp.emoteText?.ifBlank { null }
                )
            }
        }
        for (ra in remoteActors) {
            if (!ra.x.isFinite() || !ra.y.isFinite()) continue
            val rx = sx(ra.x)
            val ry = sy(ra.y)
            drawPlayerGroundRing(rx + ra.w * scale * 0.5f, ry + ra.h * scale, Color(ra.badgeColorHex), scale, false, engine.worldTime)
            drawHeroActor(ra, rx, ry, scale, engine.worldTime, Color(ra.badgeColorHex))
            drawPlayerBadgePill(
                actor = ra,
                centerX = rx + ra.w * scale * 0.5f,
                topY = ry - 20f * scale,
                scale = scale,
                isLocal = false
            )
            // Mini HP bar for remote friend
            val hpRatio = (ra.hp.toFloat() / ra.maxHp.coerceAtLeast(1)).coerceIn(0f, 1f)
            val barW = 40f * scale
            val barX = rx + ra.w * scale * 0.5f - barW * 0.5f
            val barY = ry - 11f * scale
            drawRoundRect(Color(0xAA0F172A), Offset(barX, barY), Size(barW, 5f * scale), CornerRadius(3f * scale))
            drawRoundRect(if (hpRatio > 0.45f) Color(0xFF22C55E) else Color(0xFFFF4D6D), Offset(barX, barY), Size(barW * hpRatio, 5f * scale), CornerRadius(3f * scale))
            // Live Emote Bubble directly over friend
            ra.remoteEmoteText?.let { em ->
                if (em.isNotBlank()) {
                    drawEmoteBubble(em, rx + ra.w * scale * 0.5f, ry - 48f * scale, Color(ra.badgeColorHex), scale)
                }
            }
        }

        // Lifelike Animal Companion
        engine.companionDef?.let { comp ->
            if (engine.companionX.isFinite() && engine.companionY.isFinite()) {
                val cx = sx(engine.companionX)
                val cy = sy(engine.companionY)
                with(CharacterArt) {
                    drawAnimalCompanion(comp.type, cx, cy, 42f * scale, engine.worldTime)
                }
            }
        }

        // Local Hero Player (shows smooth collapse/death animation while isDying!)
        if (!engine.player.isDeadOut && engine.player.x.isFinite() && engine.player.y.isFinite()) {
            if (engine.player.grappleActive) {
                drawLine(
                    color = Color(0xFF22D3EE),
                    start = Offset(sx(engine.player.x + engine.player.w * 0.5f), sy(engine.player.y + 18f)),
                    end = Offset(sx(engine.player.grappleTargetX), sy(engine.player.grappleTargetY)),
                    strokeWidth = 4f * scale
                )
            }
            // Local Player glowing ground ring so kids instantly spot THEIR character in multiplayer!
            if ((engine.isMultiplayerSession || engine.remotePlayers.isNotEmpty()) && !engine.player.isDying) {
                drawPlayerGroundRing(
                    sx(engine.player.x + engine.player.w * 0.5f),
                    sy(engine.player.y + engine.player.h),
                    Color(engine.player.badgeColorHex),
                    scale,
                    true,
                    engine.worldTime
                )
            }
            val blinkSkip = !engine.player.isDying && engine.player.invulnTimer > 0f && ((engine.worldTime * 16f).toInt() % 2 == 0)
            if (!blinkSkip) {
                drawHeroActor(
                    engine.player,
                    sx(engine.player.x),
                    sy(engine.player.y),
                    scale,
                    engine.worldTime,
                    Color(engine.activeWeapon.color)
                )
            }
            if (engine.player.shieldTimer > 0f && !engine.player.isDying) {
                drawCircle(
                    color = Color(0x4422D3EE),
                    radius = 40f * scale,
                    center = Offset(sx(engine.player.x + engine.player.w * 0.5f), sy(engine.player.y + engine.player.h * 0.5f))
                )
                drawCircle(
                    color = Color(0xFF22D3EE),
                    radius = 40f * scale,
                    center = Offset(sx(engine.player.x + engine.player.w * 0.5f), sy(engine.player.y + engine.player.h * 0.5f)),
                    style = Stroke(width = 3f * scale)
                )
            }
            // Overhead distinctive Name + Symbol + Color badge pill (shows "أنت / YOU" in multiplayer!)
            if (!engine.player.isDying) {
                drawPlayerBadgePill(
                    actor = engine.player,
                    centerX = sx(engine.player.x + engine.player.w * 0.5f),
                    topY = sy(engine.player.y - 22f),
                    scale = scale,
                    isLocal = true,
                    showYouTag = engine.isMultiplayerSession || engine.remotePlayers.isNotEmpty()
                )
            }
            engine.activeEmote?.let { msg ->
                drawEmoteBubble(
                    msg,
                    sx(engine.player.x + engine.player.w * 0.5f),
                    sy(engine.player.y - 54f),
                    Color(engine.player.badgeColorHex),
                    scale
                )
            }
        }

        // Projectiles
        for (pr in engine.projectiles.toList()) {
            if (!pr.x.isFinite() || !pr.y.isFinite()) continue
            val px = sx(pr.x)
            val py = sy(pr.y)
            drawCircle(Color(pr.color).copy(alpha = 0.35f), (pr.radius + 5f) * scale, Offset(px, py))
            drawCircle(Color(pr.color), pr.radius * scale, Offset(px, py))
            drawCircle(Color.White.copy(alpha = 0.78f), (pr.radius * 0.42f) * scale, Offset(px - 2f, py - 2f))
        }

        // Particles
        for (pt in engine.particles.toList()) {
            if (!pt.x.isFinite() || !pt.y.isFinite() || pt.maxLife <= 0f) continue
            val alpha = (pt.life / pt.maxLife).coerceIn(0f, 1f)
            drawCircle(Color(pt.color).copy(alpha = alpha), pt.size * scale, Offset(sx(pt.x), sy(pt.y)))
        }

        // Floating Texts
        for (ft in engine.floatingTexts.toList()) {
            if (!ft.x.isFinite() || !ft.y.isFinite()) continue
            drawCanvasText(ft.text, sx(ft.x), sy(ft.y), Color(ft.color), 13.5f * scale)
        }
    }

    private fun DrawScope.drawBuilding(
        b: BuildingProp, left: Float, top: Float, width: Float, height: Float, scale: Float
    ) {
        val biome = GameCatalog.worlds.getOrElse(b.biomeIndex) { GameCatalog.worlds.first() }
        val wallColor = lerp(Color(biome.mountainFar), Color(0xFF1E293B), 0.32f).copy(alpha = 0.88f)
        val wallShade = lerp(wallColor, Color.Black, 0.25f)
        drawRoundRect(
            brush = Brush.horizontalGradient(listOf(wallColor, wallShade)),
            topLeft = Offset(left, top),
            size = Size(width, height + 10f * scale),
            cornerRadius = CornerRadius(8f * scale)
        )
        // Architectural roof cornice
        drawRoundRect(Color(biome.groundTop).copy(alpha = 0.85f), Offset(left - 4f * scale, top), Size(width + 8f * scale, 12f * scale), CornerRadius(4f * scale))
        // Glowing windows grid
        val cols = (width / (32f * scale)).toInt().coerceIn(2, 4)
        val rows = (height / (38f * scale)).toInt().coerceIn(2, 5)
        val winW = 12f * scale
        val winH = 14f * scale
        val winColor = if (b.biomeIndex == 5 || b.biomeIndex == 4) Color(0xFF38BDF8).copy(alpha = 0.6f) else Color(0xFFFEF08A).copy(alpha = 0.55f)
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val wx = left + (c + 0.5f) * (width / cols) - winW * 0.5f
                val wy = top + 24f * scale + r * (34f * scale)
                if (wy + winH < top + height - 10f * scale) {
                    drawRoundRect(winColor, Offset(wx, wy), Size(winW, winH), CornerRadius(2.5f * scale))
                }
            }
        }
    }

    private fun DrawScope.drawBiomeProps(
        baseWorldIndex: Int, groundY: Float, camX: Float, camY: Float, scale: Float, time: Float
    ) {
        val spacing = 260f
        val startIdx = floor((camX - 160f) / spacing).toInt()
        val endIdx = startIdx + ((size.width / scale) / spacing).toInt() + 3
        val gy = (groundY - camY) * scale
        if (gy < -120f || gy > size.height + 160f) return

        for (i in startIdx..endIdx) {
            val wx = i * spacing + (abs(i) % 3) * 42f
            val sx = (wx - camX) * scale
            val chunkIdx = WorldGenerator.chunkIndexForX(wx)
            val bIdx = WorldGenerator.biomeIndexForChunk(chunkIdx, baseWorldIndex)
            when (bIdx) {
                0, 3 -> {
                    val th = (58f + (abs(i) % 3) * 14f) * scale
                    drawRoundRect(Color(0xFF78350F), Offset(sx - 6f * scale, gy - th * 0.65f), Size(12f * scale, th * 0.65f), CornerRadius(4f * scale))
                    drawCircle(Color(0xFF15803D), 24f * scale, Offset(sx, gy - th * 0.72f))
                    drawCircle(Color(0xFF22C55E), 18f * scale, Offset(sx - 10f * scale, gy - th * 0.60f))
                    drawCircle(Color(0xFF4ADE80), 14f * scale, Offset(sx + 10f * scale, gy - th * 0.62f))
                }
                1 -> {
                    val th = 68f * scale
                    drawRoundRect(Color(0xFF92400E), Offset(sx - 5f * scale, gy - th), Size(10f * scale, th), CornerRadius(4f * scale))
                    drawOval(Color(0xFF16A34A), Offset(sx - 28f * scale, gy - th - 6f * scale), Size(32f * scale, 11f * scale))
                    drawOval(Color(0xFF22C55E), Offset(sx - 2f * scale, gy - th - 8f * scale), Size(32f * scale, 11f * scale))
                }
                2 -> {
                    val th = 72f * scale
                    drawRoundRect(Color(0xFF475569), Offset(sx - 4f * scale, gy - 18f * scale), Size(8f * scale, 18f * scale), CornerRadius(2f * scale))
                    val p = Path().apply {
                        moveTo(sx, gy - th)
                        lineTo(sx - 24f * scale, gy - 16f * scale)
                        lineTo(sx + 24f * scale, gy - 16f * scale)
                        close()
                    }
                    drawPath(p, Color(0xFF0F766E))
                    val cap = Path().apply {
                        moveTo(sx, gy - th)
                        lineTo(sx - 11f * scale, gy - th * 0.68f)
                        lineTo(sx + 11f * scale, gy - th * 0.68f)
                        close()
                    }
                    drawPath(cap, Color(0xFFF8FAFC))
                }
                4 -> {
                    val glow = 0.5f + 0.4f * abs(sin(time * 3f + i))
                    val p = Path().apply {
                        moveTo(sx, gy - 44f * scale)
                        lineTo(sx - 12f * scale, gy)
                        lineTo(sx + 12f * scale, gy)
                        close()
                    }
                    drawPath(p, Color(0xFFFF6B2B).copy(alpha = glow))
                }
                5 -> {
                    drawRoundRect(Color(0xFF334155), Offset(sx - 6f * scale, gy - 54f * scale), Size(12f * scale, 54f * scale), CornerRadius(4f * scale))
                    drawCircle(Color(0xFF38BDF8), 7f * scale, Offset(sx, gy - 56f * scale))
                }
                else -> {
                    drawRoundRect(Color(0xFF94A3B8), Offset(sx - 2f * scale, gy - 32f * scale), Size(4f * scale, 32f * scale), CornerRadius(2f * scale))
                    drawCircle(Color(0xFFFFB703), 9f * scale, Offset(sx, gy - 36f * scale))
                }
            }
        }
    }

    private fun DrawScope.drawHeroActor(
        actor: PlayerActor,
        x: Float,
        y: Float,
        scale: Float,
        time: Float,
        weaponColor: Color?
    ) {
        val w = actor.w * scale
        val h = actor.h * scale

        if (actor.isGliding && !actor.isDying) {
            drawArc(
                color = Color(0xFFFFB703),
                startAngle = 180f, sweepAngle = 180f, useCenter = true,
                topLeft = Offset(x - 18f * scale, y - 42f * scale),
                size = Size(w + 36f * scale, 42f * scale)
            )
            drawLine(Color.White, Offset(x - 2f * scale, y - 20f * scale), Offset(x + 8f * scale, y + 12f * scale), 2f * scale)
            drawLine(Color.White, Offset(x + w + 2f * scale, y - 20f * scale), Offset(x + w - 8f * scale, y + 12f * scale), 2f * scale)
        }

        with(CharacterArt) {
            drawIllustratedHuman(
                hero = actor.hero,
                skin = actor.skin,
                x = x - 4f * scale,
                y = y - 6f * scale,
                width = w + 8f * scale,
                height = h + 6f * scale,
                facing = actor.facing,
                time = time,
                isRunning = actor.animState == HeroAnimState.WALK || actor.animState == HeroAnimState.RUN,
                isFlying = actor.isFlying,
                isHurt = actor.damageFlash > 0f,
                showWeapon = weaponColor != null,
                weaponColor = weaponColor ?: Color(actor.hero.visorColor),
                leanAngle = actor.leanAngle,
                headLookY = actor.headLookY,
                landSquash = actor.landSquash,
                shootBlend = actor.shootBlend,
                reloadTimer = actor.reloadTimer,
                dodgeProgress = (actor.dodgeTimer / 0.24f).coerceIn(0f, 1f),
                deathProgress = actor.deathProgress,
                capeWavePhase = actor.capeWavePhase,
                isJumping = actor.animState == HeroAnimState.JUMP
            )
        }

        if (actor.carryingFlag) {
            drawFlag(x + w * 0.5f, y - 8f * scale, Color(0xFFFF4D6D), scale * 0.7f)
        }

        if (actor.isBot) {
            drawCanvasText(actor.nickname, x + w * 0.5f, y - 14f * scale, Color.White.copy(alpha = 0.9f), 11f * scale)
        }
    }

    private fun DrawScope.drawEnemy(
        e: EnemyEntity, x: Float, y: Float, scale: Float,
        enemyColor: Color, bossColor: Color, time: Float
    ) {
        val w = e.w * scale
        val h = e.h * scale
        val isBoss = e.kind == EnemyKind.WORLD_BOSS
        val deathRatio = if (!e.alive) (e.deathTimer / 0.55f).coerceIn(0f, 1f) else 0f
        val alphaFade = (1f - deathRatio * 0.9f).coerceIn(0.08f, 1f)
        val cx = x + w * 0.5f
        val baseColor = when {
            e.hitFlash > 0f -> Color.White
            e.snareTimer > 0f -> Color(0xFF4ADE80)
            e.slowTimer > 0f -> Color(0xFF67E8F9)
            isBoss -> bossColor
            e.kind == EnemyKind.ARMORED_GUARD -> Color(0xFF475569)
            e.kind == EnemyKind.TREASURE_GUARDIAN -> Color(0xFFFFB703)
            else -> enemyColor
        }
        val shadeColor = lerp(baseColor, Color.Black, 0.35f)
        val stride = if (abs(e.vx) > 25f) sin(e.animTime * 12f) else 0f
        val tiltDeg = (e.leanAngle * 42f) + (deathRatio * 85f * e.facing)

        // Attack Telegraph Warning Ring!
        if (e.alive && e.attackTelegraph > 0.05f) {
            drawCircle(
                color = Color(0xFFFF4D6D).copy(alpha = 0.25f + e.attackTelegraph * 0.45f),
                radius = (w * 0.65f) * (1f + e.attackTelegraph * 0.22f),
                center = Offset(cx, y + h * 0.45f),
                style = Stroke(width = 3.5f * scale)
            )
        }

        // Ground shadow
        if (e.kind != EnemyKind.FLYING_SCOUT && deathRatio < 0.7f) {
            drawOval(Color(0x44000000).copy(alpha = 0.28f * alphaFade), Offset(x + 4f * scale, y + h - 4f * scale), Size(w - 8f * scale, 7f * scale))
        }

        withTransform({
            rotate(degrees = tiltDeg, pivot = Offset(cx, y + h * 0.85f))
        }) {
            val bob = if (e.alive) sin(time * 6f + e.id) * 2.5f * scale else 0f

            // Articulated Legs for ground enemies
            if (e.kind != EnemyKind.FLYING_SCOUT && !isBoss) {
                drawRoundRect(shadeColor, Offset(cx - w * 0.32f + stride * 7f * scale, y + h * 0.76f), Size(w * 0.22f, h * 0.26f), CornerRadius(4f * scale), alpha = alphaFade)
                drawRoundRect(baseColor, Offset(cx + w * 0.08f - stride * 7f * scale, y + h * 0.76f), Size(w * 0.22f, h * 0.26f), CornerRadius(4f * scale), alpha = alphaFade)
            }

            // Flying Scout Articulated Feathered Wings
            if (e.kind == EnemyKind.FLYING_SCOUT) {
                val flap = sin(time * 22f + e.id) * 11f * scale
                drawOval(Color(0xFFE2E8F0), Offset(x - 16f * scale, y + bob + 4f * scale + flap), Size(20f * scale, 11f * scale), alpha = alphaFade)
                drawOval(Color(0xFFE2E8F0), Offset(x + w - 4f * scale, y + bob + 4f * scale - flap), Size(20f * scale, 11f * scale), alpha = alphaFade)
            }

            // Horns for Boss & Dasher
            if (isBoss || e.kind == EnemyKind.FAST_DASHER) {
                val hornL = Path().apply {
                    moveTo(x + w * 0.22f, y + bob + 4f * scale)
                    lineTo(x + w * 0.08f, y + bob - 14f * scale)
                    lineTo(x + w * 0.36f, y + bob + 2f * scale)
                    close()
                }
                val hornR = Path().apply {
                    moveTo(x + w * 0.64f, y + bob + 2f * scale)
                    lineTo(x + w * 0.92f, y + bob - 14f * scale)
                    lineTo(x + w * 0.78f, y + bob + 4f * scale)
                    close()
                }
                drawPath(hornL, Color(0xFFFFD166).copy(alpha = alphaFade))
                drawPath(hornR, Color(0xFFFFD166).copy(alpha = alphaFade))
            }

            // Sculpted cel-shaded enemy torso
            val bodyH = if (e.kind != EnemyKind.FLYING_SCOUT && !isBoss) h * 0.84f else h
            drawRoundRect(
                brush = Brush.linearGradient(listOf(baseColor, shadeColor)),
                topLeft = Offset(x, y + bob),
                size = Size(w, bodyH),
                cornerRadius = CornerRadius((if (isBoss) 24f else 14f) * scale),
                alpha = alphaFade
            )
            // Rim light highlight
            drawOval(Color.White.copy(alpha = 0.22f * alphaFade), Offset(x + w * 0.14f, y + bob + 4f * scale), Size(w * 0.72f, bodyH * 0.28f))

            // Expressive eyes & brow
            val eyeY = y + bob + bodyH * 0.38f
            val eyeR = (if (isBoss) 11f else 5.8f) * scale
            drawCircle(Color.White, eyeR, Offset(x + w * 0.32f, eyeY), alpha = alphaFade)
            drawCircle(Color.White, eyeR, Offset(x + w * 0.68f, eyeY), alpha = alphaFade)
            drawCircle(Color(0xFF0F172A), eyeR * 0.48f, Offset(x + w * 0.32f + e.facing * 2f * scale, eyeY), alpha = alphaFade)
            drawCircle(Color(0xFF0F172A), eyeR * 0.48f, Offset(x + w * 0.68f + e.facing * 2f * scale, eyeY), alpha = alphaFade)
            drawLine(Color(0xFF0F172A), Offset(x + w * 0.18f, eyeY - eyeR * 1.1f), Offset(x + w * 0.46f, eyeY - eyeR * 0.6f), 2.2f * scale)
            drawLine(Color(0xFF0F172A), Offset(x + w * 0.82f, eyeY - eyeR * 1.1f), Offset(x + w * 0.54f, eyeY - eyeR * 0.6f), 2.2f * scale)

            // Frontal Shield for Armored Guard
            if (e.kind == EnemyKind.ARMORED_GUARD) {
                val shieldX = if (e.facing > 0f) x + w - 4f * scale else x - 6f * scale
                drawRoundRect(Color(0xFF38BDF8), Offset(shieldX, y + bob + bodyH * 0.18f), Size(10f * scale, bodyH * 0.70f), CornerRadius(4f * scale), alpha = alphaFade)
            }

            // Blaster Arm for Ranged Bot
            if (e.kind == EnemyKind.RANGED_BOT) {
                val armX = if (e.facing > 0f) x + w - 2f * scale else x - 14f * scale
                drawRoundRect(Color(0xFF0F172A), Offset(armX, y + bob + bodyH * 0.52f), Size(16f * scale, 7f * scale), CornerRadius(3f * scale), alpha = alphaFade)
                drawCircle(Color(0xFFFF4D6D), 3.2f * scale, Offset(if (e.facing > 0f) armX + 16f * scale else armX, y + bob + bodyH * 0.52f + 3.5f * scale), alpha = alphaFade)
            }

            // Boss Golden Crown & Phase 2 Aura
            if (isBoss) {
                val crown = Path().apply {
                    moveTo(x + w * 0.28f, y + bob + 2f * scale)
                    lineTo(x + w * 0.22f, y + bob - 18f * scale)
                    lineTo(x + w * 0.42f, y + bob - 7f * scale)
                    lineTo(x + w * 0.50f, y + bob - 22f * scale)
                    lineTo(x + w * 0.58f, y + bob - 7f * scale)
                    lineTo(x + w * 0.78f, y + bob - 18f * scale)
                    lineTo(x + w * 0.72f, y + bob + 2f * scale)
                    close()
                }
                drawPath(crown, Color(0xFFFFD166).copy(alpha = alphaFade))
                if (e.phase == 2 && e.alive) {
                    drawCircle(Color(0xFFFF4D6D).copy(alpha = 0.35f), w * 0.64f, Offset(cx, y + bob + h * 0.5f), style = Stroke(width = 4f * scale))
                }
            }
        }

        // Cover Shield Indicator when enemy is tactically taking cover!
        if (e.alive && e.isTakingCover) {
            drawCanvasText("COVER", cx, y - 16f * scale, Color(0xFF38BDF8), 10f * scale)
        }

        // Mini HP bar above damaged enemy
        if (e.alive && e.hp < e.maxHp && !isBoss) {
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

    private fun DrawScope.drawPlayerGroundRing(
        centerX: Float,
        feetY: Float,
        badgeColor: Color,
        scale: Float,
        isLocal: Boolean,
        time: Float
    ) {
        val pulse = if (isLocal) 0.90f + 0.14f * abs(sin(time * 4.5f)) else 1.0f
        val rw = (if (isLocal) 54f else 42f) * scale * pulse
        val rh = (if (isLocal) 15f else 11f) * scale * pulse
        drawOval(
            color = badgeColor.copy(alpha = if (isLocal) 0.30f else 0.20f),
            topLeft = Offset(centerX - rw * 0.5f, feetY - rh * 0.5f),
            size = Size(rw, rh)
        )
        drawOval(
            color = badgeColor.copy(alpha = if (isLocal) 0.95f else 0.75f),
            topLeft = Offset(centerX - rw * 0.5f, feetY - rh * 0.5f),
            size = Size(rw, rh),
            style = Stroke(width = (if (isLocal) 3f else 2f) * scale)
        )
    }

    private fun DrawScope.drawPlayerBadgePill(
        actor: PlayerActor,
        centerX: Float,
        topY: Float,
        scale: Float,
        isLocal: Boolean,
        showYouTag: Boolean = false
    ) {
        val badgeColor = Color(actor.badgeColorHex)
        val crown = if (actor.isHost) "👑 " else ""
        val youSuffix = if (isLocal && showYouTag) " • أنت" else ""
        val label = "$crown${actor.badgeSymbol} ${actor.nickname}$youSuffix"
        val textSizePx = (11.5f * scale).coerceIn(16f, 28f)
        val paint = android.graphics.Paint().apply {
            isAntiAlias = true
            textAlign = android.graphics.Paint.Align.CENTER
            textSize = textSizePx
            isFakeBoldText = true
            color = android.graphics.Color.WHITE
        }
        val textW = paint.measureText(label)
        val pillW = textW + 18f * scale
        val pillH = textSizePx + 10f * scale
        val left = centerX - pillW * 0.5f
        val top = topY - pillH * 0.5f

        drawRoundRect(
            color = Color(0xD90E1C36),
            topLeft = Offset(left, top),
            size = Size(pillW, pillH),
            cornerRadius = CornerRadius(pillH * 0.5f)
        )
        drawRoundRect(
            color = badgeColor,
            topLeft = Offset(left, top),
            size = Size(pillW, pillH),
            cornerRadius = CornerRadius(pillH * 0.5f),
            style = Stroke(width = (if (isLocal) 2.6f else 2.0f) * scale)
        )
        val textY = topY + textSizePx * 0.34f
        drawContext.canvas.nativeCanvas.drawText(label, centerX, textY, paint)
    }

    private fun DrawScope.drawEmoteBubble(
        text: String,
        centerX: Float,
        topY: Float,
        accentColor: Color,
        scale: Float
    ) {
        val textSizePx = (11f * scale).coerceIn(15f, 24f)
        val paint = android.graphics.Paint().apply {
            isAntiAlias = true
            textAlign = android.graphics.Paint.Align.CENTER
            textSize = textSizePx
            isFakeBoldText = true
            color = android.graphics.Color.rgb(15, 23, 42)
        }
        val textW = paint.measureText(text)
        val bw = textW + 18f * scale
        val bh = textSizePx + 10f * scale
        val left = centerX - bw * 0.5f
        val top = topY - bh * 0.5f
        drawRoundRect(
            color = Color(0xFFF8FAFC),
            topLeft = Offset(left, top),
            size = Size(bw, bh),
            cornerRadius = CornerRadius(12f * scale)
        )
        drawRoundRect(
            color = accentColor,
            topLeft = Offset(left, top),
            size = Size(bw, bh),
            cornerRadius = CornerRadius(12f * scale),
            style = Stroke(width = 2f * scale)
        )
        drawContext.canvas.nativeCanvas.drawText(text, centerX, topY + textSizePx * 0.34f, paint)
    }
}
