package com.example.engine

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.audio.SoundEngine
import com.example.data.model.CompanionDef
import com.example.data.model.CompanionType
import com.example.data.model.ConsumableType
import com.example.data.model.EquipmentSlot
import com.example.data.model.GameCatalog
import com.example.data.model.GameMode
import com.example.data.model.GraphicsQuality
import com.example.data.model.HeroDef
import com.example.data.model.PlayerProfile
import com.example.data.model.SkinDef
import com.example.data.model.WeaponBehavior
import com.example.data.model.WeaponDef
import com.example.data.model.WorldDef
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

enum class HeroAnimState {
    IDLE, WALK, RUN, JUMP, FLY, FALL, LAND, SHOOT, DODGE, DAMAGE, KNOCKOUT, RESPAWN
}

data class GameInput(
    val moveX: Float = 0f,
    val flyX: Float = 0f,
    val flyY: Float = 0f,
    val jumpPressed: Boolean = false,
    val jumpJustPressed: Boolean = false,
    val flyPressed: Boolean = false,
    val firePressed: Boolean = false,
    val interactJustPressed: Boolean = false,
    val grappleJustPressed: Boolean = false
)

data class PlayerActor(
    val id: String,
    val nickname: String,
    val hero: HeroDef,
    val skin: SkinDef,
    var x: Float,
    var y: Float,
    val w: Float = 38f,
    val h: Float = 54f,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var facing: Float = 1f,
    var hp: Int,
    var maxHp: Int,
    var energy: Float,
    var maxEnergy: Float,
    var fuel: Float,
    var maxFuel: Float,
    var lives: Int,
    var onGround: Boolean = false,
    var jumpsLeft: Int = 2,
    var coyoteTimer: Float = 0f,
    var shootCooldown: Float = 0f,
    var invulnTimer: Float = 0f,
    var shieldTimer: Float = 0f,
    var landTimer: Float = 0f,
    var damageFlash: Float = 0f,
    var isFlying: Boolean = false,
    var isGliding: Boolean = false,
    var isDeadOut: Boolean = false,
    var respawnTimer: Float = 0f,
    var animState: HeroAnimState = HeroAnimState.IDLE,
    var animTime: Float = 0f,
    var grappleActive: Boolean = false,
    var grappleTargetX: Float = 0f,
    var grappleTargetY: Float = 0f,
    var grappleTimer: Float = 0f,
    var carryingFlag: Boolean = false,
    var checkpointX: Float = 180f,
    var checkpointY: Float = WorldGenerator.GROUND_Y - 72f,
    val team: Int = 0, // 0 = Blue, 1 = Red
    val isBot: Boolean = false,
    var score: Int = 0,
    // Articulated animation & kinematics blending fields
    var leanAngle: Float = 0f,
    var headLookY: Float = 0f,
    var landSquash: Float = 0f,
    var shootBlend: Float = 0f,
    var reloadTimer: Float = 0f,
    var dodgeTimer: Float = 0f,
    var dodgeCooldown: Float = 0f,
    var deathProgress: Float = 0f,
    var isDying: Boolean = false,
    var capeWavePhase: Float = 0f,
    var badgeSymbol: String = "⭐",
    var badgeColorHex: Long = 0xFF38BDF8,
    var isHost: Boolean = false,
    var remoteEmoteText: String? = null
)

data class ProjectileEntity(
    val id: Int,
    val ownerId: String,
    val fromEnemy: Boolean,
    val behavior: WeaponBehavior,
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val radius: Float,
    val damage: Int,
    val color: Long,
    var life: Float,
    val piercing: Boolean = false,
    var bouncesLeft: Int = 0,
    val hitIds: MutableSet<Int> = mutableSetOf()
)

data class Particle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var size: Float,
    var color: Long,
    var life: Float,
    val maxLife: Float,
    val gravity: Float = 260f
)

data class FloatingText(
    var x: Float,
    var y: Float,
    var vy: Float = -55f,
    val text: String,
    val color: Long,
    var life: Float = 0.85f
)

data class RemotePlayerSnapshot(
    val playerId: String,
    val nickname: String,
    val heroId: String,
    val skinId: String,
    val x: Float,
    val y: Float,
    val facing: Float,
    val isFlying: Boolean,
    val hp: Int,
    val maxHp: Int,
    val lives: Int,
    val team: Int,
    val score: Int,
    val badgeSymbol: String = "⭐",
    val badgeColorHex: Long = 0xFFFFB703,
    val isHost: Boolean = false,
    val vx: Float = 0f,
    val vy: Float = 0f,
    val isShooting: Boolean = false,
    val isHurt: Boolean = false,
    val emoteText: String? = null
)

data class MatchResultSummary(
    val victory: Boolean,
    val mode: GameMode,
    val world: WorldDef,
    val score: Int,
    val coinsEarned: Int,
    val chestsOpened: Int,
    val enemiesDefeated: Int,
    val bossesDefeated: Int,
    val flyMeters: Int,
    val livesLost: Int,
    val waveReached: Int,
    val ringsPassed: Int,
    val flagsCaptured: Int,
    val xpEarned: Int,
    val survivalTimeSec: Float = 0f,
    val distanceMeters: Int = 0,
    val maxDistanceMeters: Int = 0
)

class GameEngine(
    private val profile: PlayerProfile,
    val world: WorldDef,
    val mode: GameMode,
    val seed: Long,
    val isFriendsHub: Boolean = false,
    val isMultiplayerSession: Boolean = false,
    val livesOverride: Int? = null,
    private val sound: SoundEngine
) {
    val level: GeneratedLevel = WorldGenerator.generate(world, mode, seed, isFriendsHub)
    val heroDef: HeroDef = GameCatalog.heroById(profile.selectedHeroId)
    val skinDef: SkinDef = GameCatalog.skinById(profile.selectedSkinId)
    val companionDef: CompanionDef? = GameCatalog.companionById(profile.selectedCompanionId)

    private val equipped = profile.equippedBySlot.values.map { GameCatalog.equipmentById(it) }
    private val totalHpBonus = equipped.sumOf { it.hpBonus }
    private val totalSpeedBonus = equipped.sumOf { it.speedBonus.toDouble() }.toFloat()
    private val totalJumpBonus = equipped.sumOf { it.jumpBonus.toDouble() }.toFloat()
    private val totalFuelBonus = equipped.sumOf { it.jetpackFuelBonus.toDouble() }.toFloat()
    private val totalThrustBonus = equipped.sumOf { it.jetpackThrustBonus.toDouble() }.toFloat()
    private val totalArmorReduction = equipped.sumOf { it.armorReduction.toDouble() }.toFloat().coerceAtMost(0.55f)
    private val bestGlideFactor = (equipped.firstOrNull { it.slot == EquipmentSlot.PARACHUTE }?.glideFactor ?: 0.55f)
    private val grappleMaxRange = (equipped.firstOrNull { it.slot == EquipmentSlot.GRAPPLE }?.grappleRange ?: 260f)

    private val heroLevel = profile.heroLevels[heroDef.id] ?: 1
    private val heroScale = 1f + (heroLevel - 1) * 0.08f
    private val maxHpCalc = ((heroDef.maxHp + totalHpBonus) * heroScale).toInt()
    private val maxEnergyCalc = (heroDef.maxEnergy * heroScale)
    private val maxFuelCalc = 140f + totalFuelBonus

    val startingLives = (livesOverride ?: 1).coerceIn(1, 9)

    val player = PlayerActor(
        id = "local_player",
        nickname = profile.nickname,
        hero = heroDef,
        skin = skinDef,
        x = level.spawnX,
        y = level.spawnY,
        hp = maxHpCalc,
        maxHp = maxHpCalc,
        energy = maxEnergyCalc,
        maxEnergy = maxEnergyCalc,
        fuel = maxFuelCalc,
        maxFuel = maxFuelCalc,
        lives = 1,
        checkpointX = level.spawnX,
        checkpointY = level.spawnY,
        team = 0,
        badgeSymbol = profile.playerBadgeSymbol,
        badgeColorHex = profile.playerBadgeColorHex
    )

    // AI companions / rivals roaming endlessly alongside the player
    val bots: MutableList<PlayerActor> = mutableListOf()
    val remotePlayers: MutableMap<String, RemotePlayerSnapshot> = mutableMapOf()
    val remoteSmoothed: MutableMap<String, PlayerActor> = mutableMapOf()

    var companionX = player.x - 46f
    var companionY = player.y - 26f
    private var companionActionTimer = 2.0f

    val projectiles = mutableListOf<ProjectileEntity>()
    val particles = mutableListOf<Particle>()
    val floatingTexts = mutableListOf<FloatingText>()

    var activeWeaponSlotIndex: Int = profile.activeWeaponIndex.coerceIn(0, maxOf(0, profile.selectedWeaponIds.size - 1))
    val activeWeapon: WeaponDef
        get() = GameCatalog.weaponById(profile.selectedWeaponIds.getOrElse(activeWeaponSlotIndex) { "energy_blaster" })

    var cameraX = player.x - 420f
    var cameraY = player.y - 320f
    var shakeTimer = 0f
    var worldTime = 0f
    var isPaused by mutableStateOf(false)
    var isFinished by mutableStateOf(false)
    var matchResult by mutableStateOf<MatchResultSummary?>(null)

    // Infinite Open World Streaming state
    val loadedChunks: MutableSet<Int> = (-WorldGenerator.LOAD_RADIUS_LEFT..WorldGenerator.LOAD_RADIUS_RIGHT).toMutableSet()
    var lastCenterChunk: Int = WorldGenerator.chunkIndexForX(player.x)
    var currentBiomeIndex: Int = world.index
    val currentBiome: WorldDef
        get() = GameCatalog.worlds.getOrElse(currentBiomeIndex) { world }
    private var nextWorldIdCounter = 100_000

    // Continuous Endless Survival metrics
    var survivalTimeSec = 0f
    var distanceTraveledMeters = 0f
    var maxDistanceFromOriginMeters = 0f
    var coinsCollected = 0
    var chestsOpened = 0
    var enemiesDefeated = 0
    var bossesDefeated = 0
    var flyDistanceAccum = 0f
    var livesLost = 0
    var wave = 1
    var waveTimer = 0f
    var timeRemaining = 0f // Kept at 0f — endless survival has NO timer ending
    var ringsPassed = 0
    var blueScore = 0
    var redScore = 0
    var flagsCaptured = 0
    var activeEmote: String? = null
    var activeEmoteTimer = 0f

    val difficultyTier: Int
        get() = (survivalTimeSec / 35f).toInt() + (wave - 1) / 2

    private var nextProjectileId = 1
    private var nextEnemyId = 500_000
    private var jetpackSoundCooldown = 0f
    private var footstepDustTimer = 0f
    private var enemyRespawnTimer = 2.0f
    private var bossSpawnTimer = 58f
    private var lastWaveMilestoneTime = 0f
    private var maxParticles = 96

    private val originX = player.x
    private val originY = player.y

    init {
        maxParticles = when (profile.graphicsQuality) {
            GraphicsQuality.LOW -> 40
            GraphicsQuality.MEDIUM -> 76
            GraphicsQuality.HIGH -> 140
            GraphicsQuality.AUTO -> if (Runtime.getRuntime().availableProcessors() >= 6) 110 else 72
        }
        if (!isFriendsHub && !isMultiplayerSession &&
            (mode == GameMode.FREE_FOR_ALL || mode == GameMode.TEAM_BATTLE || mode == GameMode.CAPTURE_THE_FLAG)
        ) {
            spawnSoloBots()
        }
    }

    private fun spawnSoloBots() {
        val botHeroes = GameCatalog.heroes.filter { it.id != heroDef.id }.take(3)
        botHeroes.forEachIndexed { idx, h ->
            val team = if (mode == GameMode.TEAM_BATTLE || mode == GameMode.CAPTURE_THE_FLAG) {
                if (idx == 0) 0 else 1
            } else idx + 1
            val startX = player.x + (idx - 1) * 180f + 220f
            bots.add(
                PlayerActor(
                    id = "bot_$idx",
                    nickname = h.name,
                    hero = h,
                    skin = GameCatalog.skins.first(),
                    x = startX,
                    y = level.groundY - 64f,
                    hp = 90,
                    maxHp = 90,
                    energy = 100f,
                    maxEnergy = 100f,
                    fuel = 120f,
                    maxFuel = 120f,
                    lives = 1,
                    team = team,
                    isBot = true
                )
            )
        }
    }

    fun switchWeapon() {
        if (profile.selectedWeaponIds.size <= 1) return
        activeWeaponSlotIndex = (activeWeaponSlotIndex + 1) % profile.selectedWeaponIds.size
        player.reloadTimer = 0.24f
        sound.playUiClick()
        spawnText(player.x + player.w * 0.5f, player.y - 16f, activeWeapon.nameEn, activeWeapon.color)
    }

    fun useConsumable(type: ConsumableType): Boolean {
        if (isFinished || player.isDying || player.isDeadOut) return false
        when (type) {
            ConsumableType.HEALTH_PACK -> {
                val heal = 60
                player.hp = (player.hp + heal).coerceAtMost(player.maxHp)
                spawnText(player.x + 18f, player.y - 14f, "+$heal HP", 0xFF22C55E)
                spawnBurst(player.x + 19f, player.y + 24f, 0xFF22C55E, 12)
            }
            ConsumableType.ENERGY_CELL -> {
                player.energy = player.maxEnergy
                player.fuel = player.maxFuel
                spawnText(player.x + 18f, player.y - 14f, "+ENERGY", 0xFF38BDF8)
                spawnBurst(player.x + 19f, player.y + 24f, 0xFF38BDF8, 12)
            }
            ConsumableType.TEMP_SHIELD -> {
                player.shieldTimer = 7.0f
                spawnText(player.x + 18f, player.y - 14f, "SHIELD!", 0xFFFFB703)
                spawnBurst(player.x + 19f, player.y + 24f, 0xFFFFB703, 14)
            }
        }
        if (type == ConsumableType.HEALTH_PACK) {
            sound.playHeal()
        } else {
            sound.playChest()
        }
        return true
    }

    fun triggerSafeEmote(text: String) {
        activeEmote = text
        activeEmoteTimer = 3.0f
        sound.playEmotePop()
    }

    fun updateRemotePlayers(list: List<RemotePlayerSnapshot>) {
        remotePlayers.clear()
        val activeIds = mutableSetOf<String>()
        list.forEach { snap ->
            remotePlayers[snap.playerId] = snap
            activeIds.add(snap.playerId)
        }
        remoteSmoothed.keys.retainAll(activeIds)
    }

    fun step(rawDt: Float, input: GameInput, viewWidth: Float, viewHeight: Float) {
        if (isPaused || isFinished) return
        val dt = rawDt.coerceIn(0.001f, 0.045f)
        worldTime += dt

        if (!player.isDying && !player.isDeadOut) {
            survivalTimeSec += dt
        }

        if (shakeTimer > 0f) shakeTimer = (shakeTimer - dt).coerceAtLeast(0f)
        if (activeEmoteTimer > 0f) {
            activeEmoteTimer -= dt
            if (activeEmoteTimer <= 0f) activeEmote = null
        }

        val prevX = player.x
        val prevY = player.y

        updatePlayer(dt, input)

        // Track continuous exploration distance across infinite world
        if (!player.isDying && !player.isDeadOut) {
            val stepDist = hypot(player.x - prevX, player.y - prevY)
            if (stepDist.isFinite() && stepDist < 400f) {
                distanceTraveledMeters += stepDist / 28f
            }
            val originDistMeters = hypot(player.x - originX, player.y - originY) / 28f
            if (originDistMeters > maxDistanceFromOriginMeters) {
                maxDistanceFromOriginMeters = originDistMeters
            }
        }

        // Dynamic Infinite Chunk Streaming (both left & right indefinitely!)
        updateWorldStreaming()

        updateCompanion(dt)
        updateBots(dt)
        updateRemoteActors(dt)
        updateEnemies(dt)
        updateProjectiles(dt)
        updatePickupsAndObjectives(dt, input)
        updateParticles(dt)

        if (!isFriendsHub && !player.isDying && !player.isDeadOut) {
            updateEndlessEnemyDirector(dt)
        }

        // Smooth UNCLAMPED camera following player infinitely in ALL directions (X & Y)
        val lookAheadX = player.facing * 92f + (player.vx * 0.14f).coerceIn(-90f, 90f)
        val targetCamX = player.x + lookAheadX - viewWidth * 0.45f
        val targetCamY = player.y - viewHeight * 0.56f + (player.vy * 0.06f).coerceIn(-48f, 48f)
        cameraX += (targetCamX - cameraX) * (dt * 6.8f).coerceAtMost(1f)
        cameraY += (targetCamY - cameraY) * (dt * 5.8f).coerceAtMost(1f)
    }

    private fun updateWorldStreaming() {
        val centerChunk = WorldGenerator.chunkIndexForX(player.x)
        if (centerChunk == lastCenterChunk) return
        lastCenterChunk = centerChunk

        val newBiome = WorldGenerator.biomeIndexForChunk(centerChunk, world.index)
        if (newBiome != currentBiomeIndex) {
            currentBiomeIndex = newBiome
            val bDef = currentBiome
            spawnText(player.x + player.w * 0.5f, player.y - 38f, bDef.nameEn, 0xFFFFD166)
        }

        for (c in (centerChunk - WorldGenerator.LOAD_RADIUS_LEFT)..(centerChunk + WorldGenerator.LOAD_RADIUS_RIGHT)) {
            if (!loadedChunks.contains(c)) {
                nextWorldIdCounter = WorldGenerator.populateChunk(
                    level = level,
                    chunkIndex = c,
                    baseWorldIndex = world.index,
                    nextIdStart = nextWorldIdCounter,
                    difficultyTier = difficultyTier,
                    isFriendsHub = isFriendsHub
                )
                loadedChunks.add(c)
            }
        }
        WorldGenerator.pruneDistantChunks(level, loadedChunks, centerChunk)
    }

    private fun updatePlayer(dt: Float, input: GameInput) {
        val p = player
        p.animTime += dt
        if (p.invulnTimer > 0f) p.invulnTimer = (p.invulnTimer - dt).coerceAtLeast(0f)
        if (p.shieldTimer > 0f) p.shieldTimer = (p.shieldTimer - dt).coerceAtLeast(0f)
        if (p.damageFlash > 0f) p.damageFlash = (p.damageFlash - dt).coerceAtLeast(0f)
        if (p.shootCooldown > 0f) p.shootCooldown = (p.shootCooldown - dt).coerceAtLeast(0f)
        if (p.landTimer > 0f) p.landTimer = (p.landTimer - dt).coerceAtLeast(0f)
        if (p.reloadTimer > 0f) p.reloadTimer = (p.reloadTimer - dt).coerceAtLeast(0f)
        if (p.dodgeTimer > 0f) p.dodgeTimer = (p.dodgeTimer - dt).coerceAtLeast(0f)
        if (p.dodgeCooldown > 0f) p.dodgeCooldown = (p.dodgeCooldown - dt).coerceAtLeast(0f)
        if (p.shootBlend > 0f) p.shootBlend = (p.shootBlend - dt * 4.5f).coerceAtLeast(0f)
        if (p.landSquash > 0f) p.landSquash = (p.landSquash - dt * 5.2f).coerceAtLeast(0f)
        if (jetpackSoundCooldown > 0f) jetpackSoundCooldown -= dt
        if (footstepDustTimer > 0f) footstepDustTimer -= dt

        val speedFactor = abs(p.vx) / 320f
        p.capeWavePhase += dt * (4.2f + speedFactor * 6.5f + if (p.isFlying) 4.0f else 0f)

        // Collapse / Death animation — ONLY way a run ends automatically
        if (p.isDying) {
            p.vx *= (1f - dt * 5f).coerceAtLeast(0f)
            p.vy = (p.vy + 780f * dt).coerceAtMost(500f)
            p.x += p.vx * dt
            p.y += p.vy * dt
            // Gently rest on ground while collapsing
            for (plat in level.platforms) {
                if (p.x + p.w > plat.x && p.x < plat.x + plat.w && p.vy >= 0f && p.y + p.h >= plat.y && p.y + p.h <= plat.y + 32f) {
                    p.y = plat.y - p.h
                    p.vy = 0f
                }
            }
            p.deathProgress = (p.deathProgress + dt * 1.15f).coerceAtMost(1f)
            p.animState = HeroAnimState.KNOCKOUT
            if (p.deathProgress >= 1f) {
                p.isDeadOut = true
                finishMatch(false)
            }
            return
        }
        if (p.isDeadOut) return

        // Generous energy & jetpack fuel recharge (effortless continuous flight)
        val flyMag = hypot(input.flyX, input.flyY)
        val flyActive = flyMag > 0.12f || input.flyPressed
        p.energy = (p.energy + dt * 24f).coerceAtMost(p.maxEnergy)
        if (!flyActive || p.onGround) {
            val recharge = if (p.onGround) 56f else 28f
            p.fuel = (p.fuel + dt * recharge).coerceAtMost(p.maxFuel)
        } else {
            // Soft cruise assist so flying far across the open world feels fluid and liberating
            p.fuel = (p.fuel + dt * 12f).coerceAtMost(p.maxFuel)
        }

        // Grappling Hook OR Evasive Dodge Dash when no anchor is overhead
        if (input.grappleJustPressed && !p.grappleActive) {
            val target = findGrappleAnchor(p)
            if (target != null) {
                p.grappleActive = true
                p.grappleTargetX = target.first
                p.grappleTargetY = target.second
                p.grappleTimer = 0.55f
                sound.playJump()
                spawnText(p.x + 16f, p.y - 16f, "HOOK!", 0xFF22D3EE)
            } else if (p.dodgeCooldown <= 0f) {
                p.dodgeTimer = 0.24f
                p.dodgeCooldown = 0.85f
                p.invulnTimer = maxOf(p.invulnTimer, 0.30f)
                val dashDir = when {
                    abs(input.moveX) > 0.15f -> if (input.moveX > 0f) 1f else -1f
                    abs(input.flyX) > 0.15f -> if (input.flyX > 0f) 1f else -1f
                    else -> p.facing
                }
                p.facing = dashDir
                p.vx = dashDir * 680f
                p.vy = -80f
                sound.playDash()
                spawnBurst(p.x + p.w * 0.5f, p.y + p.h * 0.5f, 0xFF22D3EE, 9)
                spawnText(p.x + 16f, p.y - 16f, "DASH!", 0xFF38BDF8)
            }
        }

        val speedMultiplier = (p.hero.speed + totalSpeedBonus + (if (companionDef?.type == CompanionType.ROBO_BIRD) 0.10f else 0f))
        val moveSpeed = 340f * speedMultiplier

        if (p.grappleActive) {
            p.grappleTimer -= dt
            val dx = p.grappleTargetX - (p.x + p.w * 0.5f)
            val dy = p.grappleTargetY - (p.y + p.h * 0.5f)
            val dist = hypot(dx, dy).coerceAtLeast(1f)
            p.vx = (dx / dist) * 690f
            p.vy = (dy / dist) * 690f
            if (dist < 42f || p.grappleTimer <= 0f) {
                p.grappleActive = false
                p.vy = minOf(p.vy, -260f)
            }
        } else if (p.dodgeTimer > 0f) {
            // Smooth high-speed evasive dash momentum
            p.vx *= (1f - dt * 2.5f).coerceAtLeast(0.5f)
            if (particles.size < maxParticles) {
                particles.add(
                    Particle(
                        x = p.x + p.w * 0.5f, y = p.y + p.h * 0.55f,
                        vx = -p.facing * 90f, vy = (Random.nextFloat() - 0.5f) * 35f,
                        size = 5f, color = 0xFF38BDF8, life = 0.22f, maxLife = 0.22f, gravity = 0f
                    )
                )
            }
        } else {
            // Horizontal acceleration
            val targetVx = input.moveX * moveSpeed
            val accel = if (p.onGround) 16.5f else 11f
            p.vx += (targetVx - p.vx) * (dt * accel).coerceAtMost(1f)
            if (abs(input.moveX) > 0.12f) {
                p.facing = if (input.moveX > 0f) 1f else -1f
            }

            // Coyote time for responsive jumps
            if (p.onGround) {
                p.coyoteTimer = 0.13f
                p.jumpsLeft = 2
            } else {
                p.coyoteTimer = (p.coyoteTimer - dt).coerceAtLeast(0f)
            }

            // Jump & Double Jump
            val jumpImpulse = -565f * (p.hero.jumpPower + totalJumpBonus)
            if (input.jumpJustPressed && (p.coyoteTimer > 0f || p.jumpsLeft > 0)) {
                p.vy = jumpImpulse
                p.onGround = false
                p.coyoteTimer = 0f
                p.jumpsLeft = (p.jumpsLeft - 1).coerceAtLeast(0)
                p.landSquash = -0.18f // Stretch upward on takeoff
                sound.playJump()
                spawnBurst(p.x + p.w * 0.5f, p.y + p.h, 0xFFF8FAFC, 7)
            }

            // Omnidirectional Free 2D Jetpack Flight — NO height ceiling!
            val gravity = 1180f * currentBiome.gravityScale
            p.isFlying = flyActive && p.fuel > 1.0f
            if (p.isFlying) {
                val jetPower = (p.hero.jetpackPower + totalThrustBonus).coerceAtLeast(0.9f)
                val maxJetSpeedY = 390f * jetPower
                val maxJetSpeedX = moveSpeed * 1.38f * jetPower
                val desiredVy = when {
                    flyMag <= 0.12f && input.flyPressed -> -340f * jetPower
                    else -> input.flyY * maxJetSpeedY
                }
                // Hover slightly upward if player pushes purely horizontally in flight
                val adjustedDesiredVy = if (abs(input.flyY) < 0.14f && abs(input.flyX) > 0.2f) {
                    -38f
                } else desiredVy

                p.vy += (adjustedDesiredVy - p.vy) * (dt * 8.5f).coerceAtMost(1f)
                if (abs(input.flyX) > 0.10f) {
                    val flyTargetVx = input.flyX * maxJetSpeedX
                    p.vx += (flyTargetVx - p.vx) * (dt * 10.5f).coerceAtMost(1f)
                    if (abs(input.moveX) < 0.12f) {
                        p.facing = if (input.flyX > 0f) 1f else -1f
                    }
                }
                val burnRate = 11f + 6f * flyMag.coerceIn(0f, 1f)
                p.fuel = (p.fuel - dt * burnRate).coerceAtLeast(0f)
                flyDistanceAccum += abs(p.vx * dt) + abs(p.vy * dt) * 0.7f
                if (jetpackSoundCooldown <= 0f) {
                    sound.playJetpackTick()
                    jetpackSoundCooldown = 0.13f
                }
                if (particles.size < maxParticles) {
                    particles.add(
                        Particle(
                            x = p.x + (if (p.facing > 0) 6f else p.w - 6f),
                            y = p.y + p.h - 14f,
                            vx = -p.facing * (45f + Random.nextFloat() * 55f) - input.flyX * 95f,
                            vy = 95f + Random.nextFloat() * 90f - input.flyY * 45f,
                            size = 5f + Random.nextFloat() * 4.5f,
                            color = if (Random.nextBoolean()) p.skin.trailColor.takeIf { it != 0L } ?: 0xFF22D3EE else 0xFFFFB703,
                            life = 0.28f,
                            maxLife = 0.28f,
                            gravity = 20f
                        )
                    )
                }
            } else {
                p.isGliding = !p.onGround && p.vy > 90f && input.jumpPressed
                val effGravity = if (p.isGliding) gravity * bestGlideFactor else gravity
                p.vy += effGravity * dt
                val maxFall = if (p.isGliding) 170f else 740f
                p.vy = p.vy.coerceAtMost(maxFall)
            }
        }

        // Integrate WITHOUT horizontal or vertical world borders!
        val wasOnGround = p.onGround
        p.x += p.vx * dt
        val prevBottom = p.y + p.h
        p.y += p.vy * dt
        p.onGround = false

        for (plat in level.platforms) {
            val overlapX = p.x + p.w > plat.x + 4f && p.x < plat.x + plat.w - 4f
            if (!overlapX) continue
            if (p.vy >= 0f && prevBottom <= plat.y + 20f && p.y + p.h >= plat.y) {
                p.y = plat.y - p.h
                if (plat.type == PlatformType.BOUNCE_PAD) {
                    p.vy = -790f
                    p.jumpsLeft = 2
                    p.landSquash = -0.22f
                    sound.playJump()
                    spawnBurst(p.x + p.w * 0.5f, p.y + p.h, 0xFFFFB703, 12)
                } else {
                    if (!wasOnGround && p.vy > 180f) {
                        val impactVy = p.vy
                        p.landTimer = 0.14f
                        p.landSquash = (impactVy / 850f).coerceIn(0.08f, 0.24f)
                        sound.playLand((impactVy / 680f).coerceIn(0.3f, 1f))
                        spawnDustPuff(p.x + p.w * 0.5f, p.y + p.h, 6)
                    }
                    p.vy = 0f
                    p.onGround = true
                }
            }
        }

        // Running footstep dust specks for tactile grounded motion
        if (p.onGround && abs(p.vx) > 210f && footstepDustTimer <= 0f) {
            footstepDustTimer = 0.16f
            spawnDustPuff(p.x + p.w * 0.5f - p.facing * 6f, p.y + p.h - 2f, 2)
        }

        // Soft pit rescue so player never gets trapped below the terrain or falls into a void
        if (p.y > level.groundY + 420f) {
            if (!isFriendsHub) {
                damagePlayer(10, ignoreShield = false)
            }
            p.vy = -680f
            p.fuel = p.maxFuel
            p.isFlying = true
            spawnBurst(p.x + p.w * 0.5f, p.y + p.h, 0xFF38BDF8, 14)
            spawnText(p.x + p.w * 0.5f, p.y - 12f, "BOOST!", 0xFF22D3EE)
        }

        // Smooth velocity lean & head tracking
        val targetLean = (p.vx / 420f).coerceIn(-0.28f, 0.28f) * (if (p.isFlying) 1.35f else 0.72f)
        p.leanAngle += (targetLean - p.leanAngle) * (dt * 11f).coerceAtMost(1f)
        val targetHeadLook = (p.vy / 600f).coerceIn(-0.35f, 0.35f)
        p.headLookY += (targetHeadLook - p.headLookY) * (dt * 10f).coerceAtMost(1f)

        // Shooting (fully functional while running, jumping, or flying high!)
        if (input.firePressed && p.shootCooldown <= 0f) {
            fireWeapon(p, activeWeapon)
            p.shootBlend = 1.0f
        }

        // Resolve animation state
        p.animState = when {
            p.damageFlash > 0f -> HeroAnimState.DAMAGE
            p.dodgeTimer > 0f -> HeroAnimState.DODGE
            p.shootBlend > 0.35f -> HeroAnimState.SHOOT
            p.isFlying -> HeroAnimState.FLY
            !p.onGround && p.vy < -40f -> HeroAnimState.JUMP
            !p.onGround -> HeroAnimState.FALL
            p.landTimer > 0f -> HeroAnimState.LAND
            abs(p.vx) > 220f -> HeroAnimState.RUN
            abs(p.vx) > 20f -> HeroAnimState.WALK
            else -> HeroAnimState.IDLE
        }
    }

    private fun findGrappleAnchor(p: PlayerActor): Pair<Float, Float>? {
        val px = p.x + p.w * 0.5f
        val py = p.y + p.h * 0.5f
        var best: Pair<Float, Float>? = null
        var bestDist = grappleMaxRange
        for (plat in level.platforms) {
            if (plat.type == PlatformType.GROUND || plat.type == PlatformType.COVER_BARRIER) continue
            val ax = plat.x + plat.w * 0.5f
            val ay = plat.y + plat.h * 0.5f
            if (ay > py - 10f) continue
            val d = hypot(ax - px, ay - py)
            if (d < bestDist) {
                bestDist = d
                best = ax to ay
            }
        }
        return best
    }

    private fun fireWeapon(actor: PlayerActor, weapon: WeaponDef) {
        if (actor.energy < weapon.energyCost) return
        actor.energy = (actor.energy - weapon.energyCost).coerceAtLeast(0f)
        val lvl = profile.weaponLevels[weapon.id] ?: 1
        val dmg = (weapon.damage * (1f + (lvl - 1) * 0.16f)).toInt()
        actor.shootCooldown = 1f / weapon.fireRate

        val sx = actor.x + (if (actor.facing > 0f) actor.w + 6f else -8f)
        val sy = actor.y + actor.h * 0.44f
        val vx = actor.facing * weapon.projectileSpeed
        val maxLife = weapon.range / weapon.projectileSpeed

        if (projectiles.size >= 90) {
            projectiles.removeAt(0)
        }
        projectiles.add(
            ProjectileEntity(
                id = nextProjectileId++,
                ownerId = actor.id,
                fromEnemy = false,
                behavior = weapon.behavior,
                x = sx,
                y = sy,
                vx = vx,
                vy = if (weapon.behavior == WeaponBehavior.BUBBLE) -45f else 0f,
                radius = when (weapon.behavior) {
                    WeaponBehavior.PLASMA_ORB -> 16f
                    WeaponBehavior.PAINT_SPLAT -> 12f
                    WeaponBehavior.BUBBLE -> 11f
                    WeaponBehavior.NET_SNARE -> 13f
                    else -> 8f
                },
                damage = dmg,
                color = weapon.color,
                life = maxLife,
                piercing = weapon.behavior == WeaponBehavior.LASER_BEAM,
                bouncesLeft = if (weapon.behavior == WeaponBehavior.BUBBLE) 3 else 0
            )
        )
        sound.playShoot(weapon.behavior)
    }

    private fun updateCompanion(dt: Float) {
        val comp = companionDef ?: return
        val lvl = profile.companionLevels[comp.id] ?: 1
        val targetX = player.x - player.facing * 50f
        val targetY = player.y - 26f + sin(worldTime * 4f) * 8f
        companionX += (targetX - companionX) * (dt * 4.8f).coerceAtMost(1f)
        companionY += (targetY - companionY) * (dt * 4.8f).coerceAtMost(1f)

        companionActionTimer -= dt
        when (comp.type) {
            CompanionType.ROBOT -> {
                val magnetR = 145f + lvl * 28f
                for (c in level.coins) {
                    if (!c.collected && hypot(c.x - player.x, c.y - player.y) < magnetR) {
                        c.x += (player.x + 18f - c.x) * (dt * 7f).coerceAtMost(1f)
                        c.y += (player.y + 24f - c.y) * (dt * 7f).coerceAtMost(1f)
                    }
                }
            }
            CompanionType.BABY_DRAGON -> {
                if (companionActionTimer <= 0f) {
                    val target = level.enemies.firstOrNull {
                        it.alive && hypot(it.x - companionX, it.y - companionY) < 380f
                    }
                    if (target != null) {
                        val dx = target.x + target.w * 0.5f - companionX
                        val dy = target.y + target.h * 0.5f - companionY
                        val d = hypot(dx, dy).coerceAtLeast(1f)
                        if (projectiles.size < 90) {
                            projectiles.add(
                                ProjectileEntity(
                                    id = nextProjectileId++, ownerId = "companion", fromEnemy = false,
                                    behavior = WeaponBehavior.ENERGY_BOLT,
                                    x = companionX, y = companionY,
                                    vx = (dx / d) * 460f, vy = (dy / d) * 460f,
                                    radius = 7f, damage = 10 + lvl * 3, color = 0xFFFF6B2B, life = 1.0f
                                )
                            )
                        }
                        companionActionTimer = (3.1f - lvl * 0.28f).coerceAtLeast(1.6f)
                    }
                }
            }
            CompanionType.TURTLE -> {
                if (companionActionTimer <= 0f && player.shieldTimer <= 0f) {
                    player.shieldTimer = 2.8f + lvl * 0.5f
                    spawnText(player.x + 18f, player.y - 16f, "TURTLE SHIELD!", 0xFF22C55E)
                    companionActionTimer = (15f - lvl * 1.4f).coerceAtLeast(8f)
                }
            }
            CompanionType.FOX, CompanionType.ROBO_BIRD -> Unit
        }
    }

    private fun updateBots(dt: Float) {
        for (b in bots) {
            b.animTime += dt
            if (b.shootCooldown > 0f) b.shootCooldown -= dt
            val targetEnemy = level.enemies.firstOrNull { it.alive && hypot(it.x - b.x, it.y - b.y) < 420f }
            val desiredX = when {
                targetEnemy != null -> targetEnemy.x - 140f
                else -> player.x + (if (b.team == 0) -140f else 170f)
            }
            val dir = (desiredX - b.x).coerceIn(-1f, 1f)
            b.vx = dir * 210f
            b.facing = if (dir >= 0f) 1f else -1f
            b.x += b.vx * dt
            val desiredY = player.y.coerceAtMost(level.groundY - b.h)
            b.y += (desiredY - b.y) * (dt * 3.5f).coerceAtMost(1f)
            b.isFlying = b.y < level.groundY - b.h - 24f
            b.leanAngle = (b.vx / 420f).coerceIn(-0.22f, 0.22f)
            b.capeWavePhase += dt * (4f + abs(b.vx) * 0.02f)
            b.animState = if (b.isFlying) HeroAnimState.FLY else if (abs(b.vx) > 20f) HeroAnimState.RUN else HeroAnimState.IDLE
            if (targetEnemy != null && b.shootCooldown <= 0f && projectiles.size < 90) {
                b.shootCooldown = 1.35f
                val dx = targetEnemy.x + targetEnemy.w * 0.5f - (b.x + b.w * 0.5f)
                val dy = targetEnemy.y + targetEnemy.h * 0.5f - (b.y + 20f)
                val d = hypot(dx, dy).coerceAtLeast(1f)
                projectiles.add(
                    ProjectileEntity(
                        id = nextProjectileId++, ownerId = b.id, fromEnemy = false,
                        behavior = WeaponBehavior.ENERGY_BOLT,
                        x = b.x + b.w * 0.5f, y = b.y + 20f,
                        vx = (dx / d) * 490f, vy = (dy / d) * 490f,
                        radius = 6f, damage = 9, color = b.hero.primaryColor, life = 0.85f
                    )
                )
            }
        }
    }

    private fun updateEnemies(dt: Float) {
        val px = player.x + player.w * 0.5f
        val py = player.y + player.h * 0.5f
        val iter = level.enemies.iterator()

        while (iter.hasNext()) {
            val e = iter.next()
            // Collapse/fade animation after defeat
            if (!e.alive) {
                e.deathTimer += dt
                e.vy += 650f * dt
                e.y += e.vy * dt
                if (e.deathTimer >= 0.55f) {
                    iter.remove()
                }
                continue
            }

            // Cull very distant non-boss enemies so memory & CPU stay ultra-lean forever
            if (e.kind != EnemyKind.WORLD_BOSS && abs(e.x - player.x) > 1950f) {
                iter.remove()
                continue
            }

            e.animTime += dt
            if (e.hitFlash > 0f) e.hitFlash = (e.hitFlash - dt).coerceAtLeast(0f)
            if (e.slowTimer > 0f) e.slowTimer = (e.slowTimer - dt).coerceAtLeast(0f)
            if (e.snareTimer > 0f) e.snareTimer = (e.snareTimer - dt).coerceAtLeast(0f)
            if (e.dodgeCooldown > 0f) e.dodgeCooldown = (e.dodgeCooldown - dt).coerceAtLeast(0f)
            if (e.stateTimer > 0f) e.stateTimer = (e.stateTimer - dt).coerceAtLeast(0f)
            if (e.attackTelegraph > 0f) e.attackTelegraph = (e.attackTelegraph - dt).coerceAtLeast(0f)
            e.shootCooldown -= dt

            val speedFactor = when {
                e.snareTimer > 0f -> 0.08f
                e.slowTimer > 0f -> 0.45f
                else -> 1f
            }

            val ex = e.x + e.w * 0.5f
            val ey = e.y + e.h * 0.5f
            val dx = px - ex
            val dy = py - ey
            val distToPlayer = hypot(dx, dy).coerceAtLeast(1f)
            val dirToPlayer = if (dx >= 0f) 1f else -1f
            e.isTakingCover = false

            when (e.kind) {
                EnemyKind.WORLD_BOSS -> updateBossAi(e, dt, px, py, dx, dy, distToPlayer, dirToPlayer, speedFactor)
                EnemyKind.FLYING_SCOUT -> updateFlyingScoutAi(e, dt, px, py, dx, dy, distToPlayer, dirToPlayer, speedFactor)
                EnemyKind.RANGED_BOT -> updateRangedBotAi(e, dt, px, py, dx, distToPlayer, dirToPlayer, speedFactor)
                EnemyKind.FAST_DASHER -> updateDasherAi(e, dt, dx, distToPlayer, dirToPlayer, speedFactor)
                EnemyKind.ARMORED_GUARD -> updateArmoredGuardAi(e, dt, dx, distToPlayer, dirToPlayer, speedFactor)
                EnemyKind.GROUND_PATROL, EnemyKind.TREASURE_GUARDIAN -> updateGroundFighterAi(e, dt, dx, distToPlayer, dirToPlayer, speedFactor)
            }

            // Smooth velocity lean for grounded/flying realism
            val targetLean = (e.vx / 260f).coerceIn(-0.26f, 0.26f)
            e.leanAngle += (targetLean - e.leanAngle) * (dt * 9f).coerceAtMost(1f)

            // Player contact damage
            if (!player.isDying && !player.isDeadOut && rectsOverlap(
                    player.x + 5f, player.y + 5f, player.w - 10f, player.h - 10f,
                    e.x + 3f, e.y + 3f, e.w - 6f, e.h - 6f
                )
            ) {
                val baseContact = if (e.kind == EnemyKind.WORLD_BOSS) 18 else 11
                damagePlayer((baseContact * e.damageScale).toInt())
            }
        }
    }

    private fun updateBossAi(
        e: EnemyEntity, dt: Float, px: Float, py: Float,
        dx: Float, dy: Float, dist: Float, dirToPlayer: Float, speedFactor: Float
    ) {
        e.phase = if (e.hp < e.maxHp * 0.45f) 2 else 1
        e.facing = dirToPlayer
        val hoverSpeed = (if (e.phase == 2) 175f else 118f) * speedFactor
        val targetX = px - dirToPlayer * 240f
        val targetY = (py - 90f + sin(worldTime * (if (e.phase == 2) 3.4f else 1.8f)) * 68f)
            .coerceAtMost(level.groundY - e.h - 10f)
        e.vx = ((targetX - e.x) * 2.2f).coerceIn(-hoverSpeed, hoverSpeed)
        e.vy = ((targetY - e.y) * 2.4f).coerceIn(-160f, 160f)
        e.x += e.vx * dt
        e.y += e.vy * dt

        if (e.shootCooldown <= 0.35f && e.shootCooldown > 0f && dist < 860f) {
            e.attackTelegraph = (0.35f - e.shootCooldown) / 0.35f
        }
        if (e.shootCooldown <= 0f && dist < 860f) {
            val shots = if (e.phase == 2) 4 else 2
            val baseAngle = kotlin.math.atan2(dy, dx)
            for (i in 0 until shots) {
                val spread = (i - (shots - 1) / 2f) * 0.20f
                val ang = baseAngle + spread
                if (projectiles.size < 90) {
                    projectiles.add(
                        ProjectileEntity(
                            id = nextProjectileId++, ownerId = "boss", fromEnemy = true,
                            behavior = WeaponBehavior.PLASMA_ORB,
                            x = e.x + e.w * 0.5f, y = e.y + e.h * 0.42f,
                            vx = cos(ang) * 340f, vy = sin(ang) * 340f,
                            radius = 12f,
                            damage = (14 * e.damageScale).toInt(),
                            color = currentBiome.hazardColor, life = 2.6f
                        )
                    )
                }
            }
            e.shootCooldown = if (e.phase == 2) 1.35f else 2.0f
            e.attackTelegraph = 0f
            sound.playBossRoar()
        }
    }

    private fun updateFlyingScoutAi(
        e: EnemyEntity, dt: Float, px: Float, py: Float,
        dx: Float, dy: Float, dist: Float, dirToPlayer: Float, speedFactor: Float
    ) {
        e.facing = dirToPlayer
        // Tracks player altitude dynamically — fights even at high sky heights!
        val orbitOffset = sin(worldTime * 2.2f + e.id) * 160f
        val targetX = px + orbitOffset
        val targetY = py - 105f + cos(worldTime * 2.8f + e.id) * 55f
        val maxSpd = 185f * speedFactor
        e.vx += (((targetX - e.x) * 2.1f).coerceIn(-maxSpd, maxSpd) - e.vx) * (dt * 5f).coerceAtMost(1f)
        e.vy += (((targetY - e.y) * 2.2f).coerceIn(-165f, 165f) - e.vy) * (dt * 5f).coerceAtMost(1f)
        e.x += e.vx * dt
        e.y += e.vy * dt
        e.onGround = false

        if (e.shootCooldown <= 0.3f && e.shootCooldown > 0f && dist < 560f) {
            e.attackTelegraph = 1f
        }
        if (e.shootCooldown <= 0f && dist < 560f && projectiles.size < 90) {
            val nd = dist.coerceAtLeast(1f)
            projectiles.add(
                ProjectileEntity(
                    id = nextProjectileId++, ownerId = "enemy_${e.id}", fromEnemy = true,
                    behavior = WeaponBehavior.ENERGY_BOLT,
                    x = e.x + e.w * 0.5f, y = e.y + e.h * 0.55f,
                    vx = (dx / nd) * 290f, vy = (dy / nd) * 290f,
                    radius = 7f, damage = (9 * e.damageScale).toInt(),
                    color = currentBiome.hazardColor, life = 2.2f
                )
            )
            e.shootCooldown = 2.5f
            e.attackTelegraph = 0f
        }
    }

    private fun updateRangedBotAi(
        e: EnemyEntity, dt: Float, px: Float, py: Float,
        dx: Float, dist: Float, dirToPlayer: Float, speedFactor: Float
    ) {
        e.facing = dirToPlayer
        // Smart tactical AI: seek nearest COVER_BARRIER when hurt or recently shot at!
        val lowHp = e.hp < e.maxHp * 0.58f
        if ((lowHp || e.hitFlash > 0f) && e.aiState != EnemyAiState.SEEK_COVER) {
            val cover = level.platforms.firstOrNull {
                it.type == PlatformType.COVER_BARRIER && abs(it.x - e.x) < 420f
            }
            if (cover != null) {
                // Stand on the side opposite to the player behind the barrier
                e.coverTargetX = if (px < cover.x) cover.x + cover.w + 8f else cover.x - e.w - 8f
                e.aiState = EnemyAiState.SEEK_COVER
                e.stateTimer = 2.6f
            }
        }

        val speed = 115f * speedFactor
        when {
            e.aiState == EnemyAiState.SEEK_COVER && e.stateTimer > 0f -> {
                val moveDir = (e.coverTargetX - e.x).coerceIn(-1f, 1f)
                e.vx = if (abs(e.coverTargetX - e.x) > 10f) moveDir * speed * 1.25f else 0f
                e.isTakingCover = abs(e.coverTargetX - e.x) <= 20f
                if (e.stateTimer <= 0.1f) e.aiState = EnemyAiState.CHASE
            }
            dist < 200f -> {
                e.aiState = EnemyAiState.RETREAT
                e.vx = -dirToPlayer * speed
            }
            dist > 390f -> {
                e.aiState = EnemyAiState.CHASE
                e.vx = dirToPlayer * speed
            }
            else -> {
                e.aiState = EnemyAiState.FLANK
                e.vx = sin(worldTime * 2.0f + e.id) * speed * 0.55f
            }
        }

        applyGroundPhysics(e, dt)

        // Telegraph & shoot aimed bolt
        if (e.shootCooldown <= 0.35f && e.shootCooldown > 0f && dist < 560f) {
            e.attackTelegraph = (0.35f - e.shootCooldown) / 0.35f
        }
        if (e.shootCooldown <= 0f && dist < 560f && projectiles.size < 90) {
            val nd = hypot(px - (e.x + e.w * 0.5f), py - (e.y + e.h * 0.45f)).coerceAtLeast(1f)
            val aimVx = ((px - (e.x + e.w * 0.5f)) / nd) * 305f
            val aimVy = ((py - (e.y + e.h * 0.45f)) / nd) * 305f
            projectiles.add(
                ProjectileEntity(
                    id = nextProjectileId++, ownerId = "enemy_${e.id}", fromEnemy = true,
                    behavior = WeaponBehavior.ENERGY_BOLT,
                    x = e.x + e.w * 0.5f, y = e.y + e.h * 0.45f,
                    vx = aimVx, vy = aimVy, radius = 7.5f,
                    damage = (10 * e.damageScale).toInt(),
                    color = currentBiome.hazardColor, life = 2.2f
                )
            )
            e.shootCooldown = (2.15f - difficultyTier * 0.08f).coerceAtLeast(1.2f)
            e.attackTelegraph = 0f
        }
    }

    private fun updateDasherAi(
        e: EnemyEntity, dt: Float, dx: Float, dist: Float, dirToPlayer: Float, speedFactor: Float
    ) {
        when (e.aiState) {
            EnemyAiState.WINDUP_ATTACK -> {
                e.vx = -dirToPlayer * 35f * speedFactor
                e.facing = dirToPlayer
                e.attackTelegraph = 1f - (e.stateTimer / 0.45f).coerceIn(0f, 1f)
                if (e.stateTimer <= 0f) {
                    e.aiState = EnemyAiState.DASH
                    e.stateTimer = 0.38f
                    e.vx = dirToPlayer * 410f * speedFactor
                    e.vy = -120f
                    e.attackTelegraph = 0f
                }
            }
            EnemyAiState.DASH -> {
                if (e.stateTimer <= 0f) {
                    e.aiState = EnemyAiState.CHASE
                    e.dodgeCooldown = 2.0f
                }
            }
            else -> {
                e.facing = dirToPlayer
                val flankSpeed = 165f * speedFactor
                e.vx = dirToPlayer * flankSpeed
                if (dist < 260f && e.dodgeCooldown <= 0f) {
                    e.aiState = EnemyAiState.WINDUP_ATTACK
                    e.stateTimer = 0.45f
                }
            }
        }
        applyGroundPhysics(e, dt)
    }

    private fun updateArmoredGuardAi(
        e: EnemyEntity, dt: Float, dx: Float, dist: Float, dirToPlayer: Float, speedFactor: Float
    ) {
        e.facing = dirToPlayer
        val speed = 78f * speedFactor
        e.vx = if (dist < 650f) dirToPlayer * speed else sin(worldTime + e.id) * speed * 0.5f
        applyGroundPhysics(e, dt)
    }

    private fun updateGroundFighterAi(
        e: EnemyEntity, dt: Float, dx: Float, dist: Float, dirToPlayer: Float, speedFactor: Float
    ) {
        if (dist < 600f) {
            e.aiState = EnemyAiState.CHASE
            e.facing = dirToPlayer
            val speed = (if (e.kind == EnemyKind.TREASURE_GUARDIAN) 105f else 128f) * speedFactor
            e.vx = dirToPlayer * speed
            // Hop up if player is elevated on a ledge nearby
            if (e.onGround && player.y + 45f < e.y && abs(dx) < 220f && e.dodgeCooldown <= 0f) {
                e.vy = -480f
                e.onGround = false
                e.dodgeCooldown = 1.6f
            }
        } else {
            e.aiState = EnemyAiState.PATROL
            if (abs(e.x - e.spawnX) > e.patrolRange) e.facing *= -1f
            e.vx = e.facing * 78f * speedFactor
        }
        applyGroundPhysics(e, dt)
    }

    private fun applyGroundPhysics(e: EnemyEntity, dt: Float) {
        e.x += e.vx * dt
        val prevBottom = e.y + e.h
        e.vy = (e.vy + 1150f * dt).coerceAtMost(650f)
        e.y += e.vy * dt
        e.onGround = false

        for (plat in level.platforms) {
            if (plat.type == PlatformType.COVER_BARRIER) continue
            if (e.x + e.w > plat.x + 2f && e.x < plat.x + plat.w - 2f &&
                e.vy >= 0f && prevBottom <= plat.y + 22f && e.y + e.h >= plat.y
            ) {
                e.y = plat.y - e.h
                e.vy = 0f
                e.onGround = true
            }
        }
        // Fallback ground floor safety so ground enemies never disappear into pits
        if (e.y > level.groundY - e.h) {
            e.y = level.groundY - e.h
            e.vy = 0f
            e.onGround = true
        }
    }

    private fun updateProjectiles(dt: Float) {
        val iter = projectiles.iterator()
        while (iter.hasNext()) {
            val pr = iter.next()
            pr.life -= dt
            pr.x += pr.vx * dt
            pr.y += pr.vy * dt

            if (pr.behavior == WeaponBehavior.BUBBLE) {
                pr.vy += sin(worldTime * 8f + pr.id) * 14f * dt
                if (pr.y + pr.radius > level.groundY && pr.bouncesLeft > 0) {
                    pr.y = level.groundY - pr.radius
                    pr.vy = -abs(pr.vy) - 120f
                    pr.bouncesLeft--
                }
            }

            var remove = pr.life <= 0f

            // Cover barriers block projectiles!
            if (!remove && pr.behavior != WeaponBehavior.LASER_BEAM) {
                for (plat in level.platforms) {
                    if (plat.type == PlatformType.COVER_BARRIER &&
                        circleHitsRect(pr.x, pr.y, pr.radius, plat.x, plat.y, plat.w, plat.h)
                    ) {
                        spawnBurst(pr.x, pr.y, pr.color, 4)
                        remove = true
                        break
                    }
                }
            }

            if (!remove) {
                if (pr.fromEnemy) {
                    if (!player.isDying && !player.isDeadOut &&
                        circleHitsRect(pr.x, pr.y, pr.radius, player.x + 2f, player.y + 2f, player.w - 4f, player.h - 4f)
                    ) {
                        damagePlayer(pr.damage, knockFromX = pr.x)
                        remove = true
                    }
                } else {
                    for (e in level.enemies) {
                        if (!e.alive || pr.hitIds.contains(e.id)) continue
                        if (circleHitsRect(pr.x, pr.y, pr.radius, e.x, e.y, e.w, e.h)) {
                            applyWeaponHit(pr, e)
                            pr.hitIds.add(e.id)
                            if (!pr.piercing) {
                                remove = true
                                break
                            }
                        }
                    }
                }
            }
            if (remove) iter.remove()
        }
    }

    private fun applyWeaponHit(pr: ProjectileEntity, e: EnemyEntity) {
        val hitFromFront = (pr.vx > 0f && e.facing < 0f) || (pr.vx < 0f && e.facing > 0f)
        val dmg = when {
            e.isTakingCover && pr.behavior != WeaponBehavior.LASER_BEAM -> (pr.damage * 0.55f).toInt().coerceAtLeast(1)
            e.kind == EnemyKind.ARMORED_GUARD && hitFromFront && pr.behavior != WeaponBehavior.LASER_BEAM -> (pr.damage * 0.72f).toInt().coerceAtLeast(1)
            else -> pr.damage
        }

        damageEnemy(e, dmg, pr.color)

        when (pr.behavior) {
            WeaponBehavior.FREEZE_CRYSTAL -> e.slowTimer = 2.8f
            WeaponBehavior.NET_SNARE -> e.snareTimer = 2.0f
            WeaponBehavior.SHOCK_ARC -> {
                level.enemies.firstOrNull { it.alive && it.id != e.id && hypot(it.x - e.x, it.y - e.y) < 190f }?.let { near ->
                    damageEnemy(near, (dmg * 0.55f).toInt(), 0xFFFACC15)
                }
            }
            WeaponBehavior.PLASMA_ORB, WeaponBehavior.PAINT_SPLAT -> {
                spawnBurst(pr.x, pr.y, pr.color, 12)
                level.enemies.filter { it.alive && it.id != e.id && hypot(it.x - pr.x, it.y - pr.y) < 100f }.forEach { splash ->
                    damageEnemy(splash, (dmg * 0.45f).toInt(), pr.color)
                }
            }
            else -> Unit
        }
    }

    private fun damageEnemy(e: EnemyEntity, amount: Int, color: Long) {
        e.hp -= amount
        e.hitFlash = 0.14f
        spawnText(e.x + e.w * 0.5f, e.y - 8f, "-$amount", color)
        spawnBurst(e.x + e.w * 0.5f, e.y + e.h * 0.5f, color, 6)
        if (e.hp <= 0) {
            e.alive = false
            e.deathTimer = 0f
            e.vy = -180f
            sound.playEnemyKo()
            spawnBurst(e.x + e.w * 0.5f, e.y + e.h * 0.5f, 0xFFFFB703, 18)
            spawnBurst(e.x + e.w * 0.5f, e.y + e.h * 0.5f, 0xFF22D3EE, 12)
            player.score += e.scoreValue
            blueScore += e.scoreValue / 10
            coinsCollected += e.coinReward
            enemiesDefeated++

            // Drop a Health Pickup on bosses or ~32% of regular enemies!
            if (e.kind == EnemyKind.WORLD_BOSS) {
                bossesDefeated++
                spawnText(e.x + 20f, e.y - 30f, "BOSS KO! +${e.coinReward}", 0xFFFFB703)
                level.healthPickups.add(
                    HealthPickup(nextWorldIdCounter++, e.x + e.w * 0.5f, e.y + e.h * 0.4f, healAmount = 55, chunkIndex = WorldGenerator.chunkIndexForX(e.x))
                )
                // Endless survival: NEVER end the match on boss defeat!
            } else if (Random.nextFloat() < 0.32f && level.healthPickups.size < 28) {
                level.healthPickups.add(
                    HealthPickup(nextWorldIdCounter++, e.x + e.w * 0.5f, e.y + e.h * 0.4f, healAmount = 32, chunkIndex = WorldGenerator.chunkIndexForX(e.x))
                )
            }

            if (isFriendsHub) {
                e.hp = e.maxHp
                e.alive = true
                e.x = e.spawnX
                e.deathTimer = 0f
            }
        }
    }

    private fun damagePlayer(rawAmount: Int, ignoreShield: Boolean = false, knockFromX: Float? = null) {
        val p = player
        if (p.invulnTimer > 0f || p.isDying || p.isDeadOut) return
        if (isFriendsHub) return
        if (!ignoreShield && p.shieldTimer > 0f) {
            spawnText(p.x + 18f, p.y - 10f, "BLOCKED", 0xFF22D3EE)
            p.invulnTimer = 0.45f
            return
        }
        val reduced = (rawAmount * (1f - totalArmorReduction)).toInt().coerceAtLeast(1)
        p.hp = (p.hp - reduced).coerceAtLeast(0)
        p.damageFlash = 0.24f
        p.invulnTimer = 0.72f
        shakeTimer = 0.16f
        if (knockFromX != null) {
            val dir = if (p.x + p.w * 0.5f >= knockFromX) 1f else -1f
            p.vx = dir * 210f
            p.vy = minOf(p.vy, -120f)
        }
        sound.playHit()
        spawnText(p.x + 16f, p.y - 12f, "-$reduced", 0xFFFF4D6D)

        if (p.hp <= 0) {
            // Smooth collapse / death animation before displaying Death Statistics overlay
            p.isDying = true
            p.deathProgress = 0f
            p.lives = 0
            livesLost++
            sound.playDefeat()
            spawnBurst(p.x + p.w * 0.5f, p.y + p.h * 0.5f, 0xFFFF4D6D, 20)
            spawnBurst(p.x + p.w * 0.5f, p.y + p.h * 0.5f, 0xFFFFB703, 14)
        }
    }

    private fun updatePickupsAndObjectives(dt: Float, input: GameInput) {
        val px = player.x + player.w * 0.5f
        val py = player.y + player.h * 0.5f

        // Coins
        for (c in level.coins) {
            if (!c.collected && hypot(c.x - px, c.y - py) < 40f) {
                c.collected = true
                coinsCollected += c.value
                player.score += c.value * 2
                sound.playCoin()
                spawnText(c.x, c.y - 10f, "+${c.value}", 0xFFFFD166)
                spawnBurst(c.x, c.y, 0xFFFFB703, 5)
            }
        }

        // World Health Pickups (medkits) — restore player HP!
        for (hpItem in level.healthPickups) {
            if (!hpItem.collected && hypot(hpItem.x - px, hpItem.y - py) < 44f) {
                if (player.hp < player.maxHp || player.hp <= 0) {
                    hpItem.collected = true
                    val prev = player.hp
                    player.hp = (player.hp + hpItem.healAmount).coerceAtMost(player.maxHp)
                    val gained = player.hp - prev
                    sound.playHeal()
                    spawnText(hpItem.x, hpItem.y - 14f, "+$gained HP", 0xFF22C55E)
                    spawnBurst(hpItem.x, hpItem.y, 0xFF22C55E, 10)
                } else {
                    // Already full HP: convert gently into bonus fuel + energy + score
                    hpItem.collected = true
                    player.fuel = player.maxFuel
                    player.energy = player.maxEnergy
                    player.score += 35
                    sound.playCoin()
                    spawnText(hpItem.x, hpItem.y - 14f, "+BOOST", 0xFF38BDF8)
                    spawnBurst(hpItem.x, hpItem.y, 0xFF38BDF8, 8)
                }
            }
        }

        // Chests
        for (ch in level.chests) {
            if (!ch.opened && hypot((ch.x + 18f) - px, (ch.y + 16f) - py) < (if (input.interactJustPressed) 96f else 52f)) {
                ch.opened = true
                chestsOpened++
                coinsCollected += ch.rewardCoins
                player.score += 100
                // Every chest also heals slightly to reward exploration!
                if (player.hp < player.maxHp) {
                    player.hp = (player.hp + 15).coerceAtMost(player.maxHp)
                }
                sound.playChest()
                spawnText(ch.x, ch.y - 16f, "+${ch.rewardCoins} MW!", 0xFFFFB703)
                spawnBurst(ch.x + 18f, ch.y + 16f, 0xFFFFB703, 16)
            }
        }

        // Hazards
        for (hz in level.hazards) {
            if (rectsOverlap(player.x + 4f, player.y + 4f, player.w - 8f, player.h - 8f, hz.x, hz.y, hz.w, hz.h)) {
                damagePlayer(14)
                player.vy = -340f
            }
        }

        // Sky Race / Flight boost rings — endless rewards & fuel refill!
        for (r in level.skyRings) {
            if (!r.passed && hypot(r.x - px, r.y - py) < r.radius + 18f) {
                r.passed = true
                ringsPassed++
                coinsCollected += 18
                player.score += 90
                player.fuel = player.maxFuel
                sound.playCoin()
                spawnText(r.x, r.y - 24f, "RING! +FUEL", 0xFF22D3EE)
                spawnBurst(r.x, r.y, 0xFF22D3EE, 12)
            }
        }
    }

    /**
     * Endless Survival Director:
     * - Escalates waves infinitely over time (NO wave cap, NO win screen).
     * - Spawns diverse enemy squads ahead, behind, and high in the sky around the player.
     * - Spawns escalating World Bosses periodically (~every 60s).
     */
    private fun updateEndlessEnemyDirector(dt: Float) {
        val living = level.enemies.count { it.alive }
        enemyRespawnTimer -= dt
        bossSpawnTimer -= dt

        // Advance wave every ~26 seconds of survival OR when player clears a squad
        if (survivalTimeSec - lastWaveMilestoneTime >= 26f || (living == 0 && waveTimer > 1.5f)) {
            lastWaveMilestoneTime = survivalTimeSec
            waveTimer = 0f
            wave++
            val waveBonus = 20 + wave * 6
            coinsCollected += waveBonus
            spawnText(player.x + player.w * 0.5f, player.y - 46f, "WAVE $wave! +$waveBonus", 0xFFFFB703)
            sound.playPowerWave()
        } else if (living == 0) {
            waveTimer += dt
        }

        // Continuous enemy squad spawning capped safely at 14 living enemies
        if (living < 14 && enemyRespawnTimer <= 0f) {
            val need = (14 - living).coerceAtMost(3)
            val spawnCount = if (living < 3) need else 1
            repeat(spawnCount) { i ->
                val side = if (Random.nextBoolean()) 1f else -1f
                val dist = 540f + Random.nextFloat() * 340f
                val sx = player.x + side * dist
                val kind = WorldGenerator.pickEnemyKind(Random, currentBiomeIndex + difficultyTier, i)
                val sy = if (kind == EnemyKind.FLYING_SCOUT) {
                    (player.y - 90f - Random.nextFloat() * 140f).coerceAtMost(level.groundY - 120f)
                } else {
                    level.groundY - 60f
                }
                val spawned = WorldGenerator.createEnemy(
                    id = nextEnemyId++,
                    kind = kind,
                    x = sx,
                    y = sy,
                    tier = currentBiomeIndex + difficultyTier,
                    chunkIndex = WorldGenerator.chunkIndexForX(sx)
                )
                if (kind != EnemyKind.FLYING_SCOUT) {
                    spawned.y = level.groundY - spawned.h
                }
                level.enemies.add(spawned)
            }
            enemyRespawnTimer = (3.8f - difficultyTier * 0.16f).coerceIn(1.5f, 3.8f)
        }

        // Escalating World Boss encounter every ~58s when no boss is active
        val bossAlive = level.enemies.any { it.alive && it.kind == EnemyKind.WORLD_BOSS }
        if (bossSpawnTimer <= 0f && !bossAlive) {
            val side = if (player.facing >= 0f) 1f else -1f
            val bx = player.x + side * 620f
            val by = (player.y - 110f).coerceAtMost(level.groundY - 160f)
            level.enemies.add(
                WorldGenerator.createEnemy(
                    id = nextEnemyId++,
                    kind = EnemyKind.WORLD_BOSS,
                    x = bx,
                    y = by,
                    tier = currentBiomeIndex + difficultyTier + bossesDefeated,
                    chunkIndex = WorldGenerator.chunkIndexForX(bx)
                )
            )
            bossSpawnTimer = 60f
            sound.playBossRoar()
            spawnText(player.x + player.w * 0.5f, player.y - 60f, "BOSS INCOMING!", 0xFFFF4D6D)
        }
    }

    private fun updateParticles(dt: Float) {
        val pIter = particles.iterator()
        while (pIter.hasNext()) {
            val pt = pIter.next()
            pt.life -= dt
            pt.vy += pt.gravity * dt
            pt.x += pt.vx * dt
            pt.y += pt.vy * dt
            if (pt.life <= 0f) pIter.remove()
        }
        val tIter = floatingTexts.iterator()
        while (tIter.hasNext()) {
            val ft = tIter.next()
            ft.life -= dt
            ft.y += ft.vy * dt
            if (ft.life <= 0f) tIter.remove()
        }
    }

    private fun spawnBurst(x: Float, y: Float, color: Long, count: Int) {
        val safeCount = count.coerceAtMost((maxParticles - particles.size).coerceAtLeast(0))
        repeat(safeCount) { i ->
            val angle = (i.toFloat() / maxOf(1, safeCount)) * 6.28f + Random.nextFloat() * 0.4f
            val speed = 60f + Random.nextFloat() * 190f
            particles.add(
                Particle(
                    x = x, y = y,
                    vx = cos(angle) * speed,
                    vy = sin(angle) * speed - 60f,
                    size = 4f + Random.nextFloat() * 5f,
                    color = color,
                    life = 0.42f + Random.nextFloat() * 0.25f,
                    maxLife = 0.65f
                )
            )
        }
    }

    private fun updateRemoteActors(dt: Float) {
        val lerpK = (dt * 14f).coerceAtMost(1f)
        for ((id, snap) in remotePlayers) {
            val existing = remoteSmoothed[id]
            val h = GameCatalog.heroById(snap.heroId)
            val s = GameCatalog.skinById(snap.skinId)
            if (existing == null) {
                remoteSmoothed[id] = PlayerActor(
                    id = snap.playerId,
                    nickname = snap.nickname,
                    hero = h,
                    skin = s,
                    x = snap.x,
                    y = snap.y,
                    vx = snap.vx,
                    vy = snap.vy,
                    facing = snap.facing,
                    hp = snap.hp,
                    maxHp = snap.maxHp.coerceAtLeast(1),
                    energy = 100f,
                    maxEnergy = 100f,
                    fuel = 100f,
                    maxFuel = 100f,
                    lives = snap.lives,
                    isFlying = snap.isFlying,
                    team = snap.team,
                    score = snap.score,
                    badgeSymbol = snap.badgeSymbol,
                    badgeColorHex = snap.badgeColorHex,
                    isHost = snap.isHost,
                    remoteEmoteText = snap.emoteText?.ifBlank { null }
                )
            } else {
                val dist = hypot(snap.x - existing.x, snap.y - existing.y)
                if (dist > 480f) {
                    existing.x = snap.x
                    existing.y = snap.y
                } else {
                    existing.x += (snap.x - existing.x) * lerpK
                    existing.y += (snap.y - existing.y) * lerpK
                }
                existing.vx = snap.vx
                existing.vy = snap.vy
                existing.facing = if (snap.facing >= 0f) 1f else -1f
                existing.isFlying = snap.isFlying
                existing.hp = snap.hp
                existing.maxHp = snap.maxHp.coerceAtLeast(1)
                existing.lives = snap.lives
                existing.score = snap.score
                existing.badgeSymbol = snap.badgeSymbol
                existing.badgeColorHex = snap.badgeColorHex
                existing.isHost = snap.isHost
                existing.remoteEmoteText = snap.emoteText?.ifBlank { null }
                existing.damageFlash = if (snap.isHurt) 0.22f else (existing.damageFlash - dt).coerceAtLeast(0f)
                existing.shootBlend = if (snap.isShooting) 0.9f else (existing.shootBlend - dt * 4f).coerceAtLeast(0f)
                existing.animTime += dt
                val speedF = abs(snap.vx) / 320f
                existing.capeWavePhase += dt * (4.2f + speedF * 6.5f + if (snap.isFlying) 4.0f else 0f)
                val targetLean = (snap.vx / 420f).coerceIn(-0.28f, 0.28f) * (if (snap.isFlying) 1.35f else 0.72f)
                existing.leanAngle += (targetLean - existing.leanAngle) * (dt * 10f).coerceAtMost(1f)
                existing.animState = when {
                    existing.damageFlash > 0f -> HeroAnimState.DAMAGE
                    existing.shootBlend > 0.35f -> HeroAnimState.SHOOT
                    existing.isFlying -> HeroAnimState.FLY
                    abs(snap.vy) > 90f -> if (snap.vy < 0f) HeroAnimState.JUMP else HeroAnimState.FALL
                    abs(snap.vx) > 200f -> HeroAnimState.RUN
                    abs(snap.vx) > 20f -> HeroAnimState.WALK
                    else -> HeroAnimState.IDLE
                }
            }
        }
    }

    private fun spawnDustPuff(x: Float, y: Float, count: Int) {
        val safeCount = count.coerceAtMost((maxParticles - particles.size).coerceAtLeast(0))
        repeat(safeCount) {
            particles.add(
                Particle(
                    x = x + (Random.nextFloat() - 0.5f) * 18f,
                    y = y - Random.nextFloat() * 4f,
                    vx = (Random.nextFloat() - 0.5f) * 85f,
                    vy = -(22f + Random.nextFloat() * 48f),
                    size = 3.5f + Random.nextFloat() * 3.5f,
                    color = 0xFFE2E8F0,
                    life = 0.24f + Random.nextFloat() * 0.16f,
                    maxLife = 0.40f,
                    gravity = 40f
                )
            )
        }
    }

    private fun spawnText(x: Float, y: Float, text: String, color: Long) {
        if (floatingTexts.size >= 45) floatingTexts.removeAt(0)
        floatingTexts.add(FloatingText(x, y, text = text, color = color))
    }

    fun finishMatch(victory: Boolean) {
        if (isFinished) return
        isFinished = true
        val bonus = (wave * 15) + (distanceTraveledMeters.toInt() / 20)
        val totalCoins = coinsCollected + bonus
        val xp = (player.score / 4) + (survivalTimeSec.toInt() * 2) + 30
        if (victory) sound.playVictory()
        matchResult = MatchResultSummary(
            victory = victory,
            mode = mode,
            world = currentBiome,
            score = player.score,
            coinsEarned = totalCoins,
            chestsOpened = chestsOpened,
            enemiesDefeated = enemiesDefeated,
            bossesDefeated = bossesDefeated,
            flyMeters = (flyDistanceAccum / 24f).toInt(),
            livesLost = livesLost,
            waveReached = wave,
            ringsPassed = ringsPassed,
            flagsCaptured = flagsCaptured,
            xpEarned = xp,
            survivalTimeSec = survivalTimeSec,
            distanceMeters = distanceTraveledMeters.toInt(),
            maxDistanceMeters = maxDistanceFromOriginMeters.toInt()
        )
    }

    private fun rectsOverlap(
        ax: Float, ay: Float, aw: Float, ah: Float,
        bx: Float, by: Float, bw: Float, bh: Float
    ): Boolean = ax < bx + bw && ax + aw > bx && ay < by + bh && ay + ah > by

    private fun circleHitsRect(
        cx: Float, cy: Float, r: Float,
        rx: Float, ry: Float, rw: Float, rh: Float
    ): Boolean {
        val nearX = cx.coerceIn(rx, rx + rw)
        val nearY = cy.coerceIn(ry, ry + rh)
        val dx = cx - nearX
        val dy = cy - nearY
        return dx * dx + dy * dy <= r * r
    }
}
