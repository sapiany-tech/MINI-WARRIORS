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
    IDLE, WALK, RUN, JUMP, FLY, FALL, LAND, SHOOT, DAMAGE, KNOCKOUT, RESPAWN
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
    var checkpointX: Float = 140f,
    var checkpointY: Float = WorldGenerator.GROUND_Y - 64f,
    val team: Int = 0, // 0 = Blue, 1 = Red
    val isBot: Boolean = false,
    var score: Int = 0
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
    val score: Int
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
    val xpEarned: Int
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
    private val grappleMaxRange = (equipped.firstOrNull { it.slot == EquipmentSlot.GRAPPLE }?.grappleRange ?: 220f)

    private val heroLevel = profile.heroLevels[heroDef.id] ?: 1
    private val heroScale = 1f + (heroLevel - 1) * 0.08f
    private val maxHpCalc = ((heroDef.maxHp + totalHpBonus) * heroScale).toInt()
    private val maxEnergyCalc = (heroDef.maxEnergy * heroScale)
    private val maxFuelCalc = 100f + totalFuelBonus

    val startingLives = (livesOverride ?: profile.defaultLives).coerceIn(1, 9)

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
        lives = startingLives,
        checkpointX = level.spawnX,
        checkpointY = level.spawnY,
        team = 0
    )

    // AI teammates/rivals for lively solo FFA / Team Battle / CTF
    val bots: MutableList<PlayerActor> = mutableListOf()
    val remotePlayers: MutableMap<String, RemotePlayerSnapshot> = mutableMapOf()

    var companionX = player.x - 42f
    var companionY = player.y - 26f
    private var companionActionTimer = 2.0f

    val projectiles = mutableListOf<ProjectileEntity>()
    val particles = mutableListOf<Particle>()
    val floatingTexts = mutableListOf<FloatingText>()

    var activeWeaponSlotIndex: Int = profile.activeWeaponIndex.coerceIn(0, maxOf(0, profile.selectedWeaponIds.size - 1))
    val activeWeapon: WeaponDef
        get() = GameCatalog.weaponById(profile.selectedWeaponIds.getOrElse(activeWeaponSlotIndex) { "energy_blaster" })

    var cameraX = 0f
    var cameraY = 0f
    var shakeTimer = 0f
    var worldTime = 0f
    var isPaused by mutableStateOf(false)
    var isFinished by mutableStateOf(false)
    var matchResult by mutableStateOf<MatchResultSummary?>(null)

    // Mode metrics
    var coinsCollected = 0
    var chestsOpened = 0
    var enemiesDefeated = 0
    var bossesDefeated = 0
    var flyDistanceAccum = 0f
    var livesLost = 0
    var wave = 1
    var waveTimer = 0f
    var timeRemaining = when (mode) {
        GameMode.TREASURE_HUNT -> 90f
        GameMode.SKY_RACE -> 75f
        GameMode.FREE_FOR_ALL, GameMode.TEAM_BATTLE -> 100f
        GameMode.CAPTURE_THE_FLAG -> 120f
        else -> 0f
    }
    var ringsPassed = 0
    var blueScore = 0
    var redScore = 0
    var flagsCaptured = 0
    var activeEmote: String? = null
    var activeEmoteTimer = 0f

    private var nextProjectileId = 1
    private var nextEnemyId = 1000
    private var jetpackSoundCooldown = 0f
    private var maxParticles = 90

    init {
        maxParticles = when (profile.graphicsQuality) {
            GraphicsQuality.LOW -> 35
            GraphicsQuality.MEDIUM -> 70
            GraphicsQuality.HIGH -> 140
            GraphicsQuality.AUTO -> if (Runtime.getRuntime().availableProcessors() >= 6) 110 else 65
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
            val startX = if (team == 1) level.levelWidth - 340f - idx * 80f else 360f + idx * 110f
            bots.add(
                PlayerActor(
                    id = "bot_$idx",
                    nickname = h.name,
                    hero = h,
                    skin = GameCatalog.skins.first(),
                    x = startX,
                    y = level.groundY - 64f,
                    hp = 85,
                    maxHp = 85,
                    energy = 100f,
                    maxEnergy = 100f,
                    fuel = 100f,
                    maxFuel = 100f,
                    lives = 3,
                    team = team,
                    isBot = true
                )
            )
        }
    }

    fun switchWeapon() {
        if (profile.selectedWeaponIds.size <= 1) return
        activeWeaponSlotIndex = (activeWeaponSlotIndex + 1) % profile.selectedWeaponIds.size
        sound.playUiClick()
        spawnText(player.x + player.w * 0.5f, player.y - 16f, activeWeapon.nameEn, activeWeapon.color)
    }

    fun useConsumable(type: ConsumableType): Boolean {
        if (isFinished || player.isDeadOut) return false
        when (type) {
            ConsumableType.HEALTH_PACK -> {
                player.hp = (player.hp + 55).coerceAtMost(player.maxHp)
                spawnText(player.x + 18f, player.y - 14f, "+55 HP", 0xFF22C55E)
                spawnBurst(player.x + 19f, player.y + 24f, 0xFF22C55E, 10)
            }
            ConsumableType.ENERGY_CELL -> {
                player.energy = player.maxEnergy
                player.fuel = player.maxFuel
                spawnText(player.x + 18f, player.y - 14f, "+ENERGY", 0xFF38BDF8)
                spawnBurst(player.x + 19f, player.y + 24f, 0xFF38BDF8, 10)
            }
            ConsumableType.TEMP_SHIELD -> {
                player.shieldTimer = 6.5f
                spawnText(player.x + 18f, player.y - 14f, "SHIELD!", 0xFFFFB703)
                spawnBurst(player.x + 19f, player.y + 24f, 0xFFFFB703, 12)
            }
        }
        sound.playChest()
        return true
    }

    fun triggerSafeEmote(text: String) {
        activeEmote = text
        activeEmoteTimer = 3.0f
        sound.playUiClick()
    }

    fun updateRemotePlayers(list: List<RemotePlayerSnapshot>) {
        remotePlayers.clear()
        list.forEach { remotePlayers[it.playerId] = it }
    }

    fun step(rawDt: Float, input: GameInput, viewWidth: Float, viewHeight: Float) {
        if (isPaused || isFinished) return
        val dt = rawDt.coerceIn(0.001f, 0.045f)
        worldTime += dt

        if (shakeTimer > 0f) shakeTimer = (shakeTimer - dt).coerceAtLeast(0f)
        if (activeEmoteTimer > 0f) {
            activeEmoteTimer -= dt
            if (activeEmoteTimer <= 0f) activeEmote = null
        }

        // Countdown timer for timed modes
        if (timeRemaining > 0f && !isFriendsHub) {
            timeRemaining -= dt
            if (timeRemaining <= 0f) {
                timeRemaining = 0f
                val won = when (mode) {
                    GameMode.TREASURE_HUNT -> chestsOpened >= 2 || coinsCollected >= 50
                    GameMode.TEAM_BATTLE, GameMode.CAPTURE_THE_FLAG -> blueScore >= redScore
                    GameMode.FREE_FOR_ALL -> player.score >= (bots.maxOfOrNull { it.score } ?: 0)
                    GameMode.SKY_RACE -> ringsPassed >= 5
                    else -> true
                }
                finishMatch(won)
                return
            }
        }

        updatePlayer(dt, input)
        updateCompanion(dt)
        updateBots(dt)
        updateEnemies(dt)
        updateProjectiles(dt)
        updatePickupsAndObjectives(dt, input)
        updateParticles(dt)

        if (mode == GameMode.SURVIVAL && !isFriendsHub) {
            updateSurvivalWaves(dt)
        }

        // Smooth camera with look-ahead
        val targetCamX = (player.x + player.facing * 90f - viewWidth * 0.44f)
            .coerceIn(0f, maxOf(0f, level.levelWidth - viewWidth))
        val targetCamY = (player.y - viewHeight * 0.56f).coerceIn(-120f, 110f)
        cameraX += (targetCamX - cameraX) * (dt * 6.5f).coerceAtMost(1f)
        cameraY += (targetCamY - cameraY) * (dt * 5.0f).coerceAtMost(1f)
    }

    private fun updatePlayer(dt: Float, input: GameInput) {
        val p = player
        p.animTime += dt
        if (p.invulnTimer > 0f) p.invulnTimer = (p.invulnTimer - dt).coerceAtLeast(0f)
        if (p.shieldTimer > 0f) p.shieldTimer = (p.shieldTimer - dt).coerceAtLeast(0f)
        if (p.damageFlash > 0f) p.damageFlash = (p.damageFlash - dt).coerceAtLeast(0f)
        if (p.shootCooldown > 0f) p.shootCooldown = (p.shootCooldown - dt).coerceAtLeast(0f)
        if (p.landTimer > 0f) p.landTimer = (p.landTimer - dt).coerceAtLeast(0f)
        if (jetpackSoundCooldown > 0f) jetpackSoundCooldown -= dt

        // Respawn countdown
        if (p.respawnTimer > 0f) {
            p.respawnTimer -= dt
            p.animState = HeroAnimState.KNOCKOUT
            if (p.respawnTimer <= 0f) {
                if (p.lives > 0) {
                    p.x = p.checkpointX
                    p.y = p.checkpointY
                    p.vx = 0f
                    p.vy = 0f
                    p.hp = p.maxHp
                    p.energy = p.maxEnergy
                    p.fuel = p.maxFuel
                    p.invulnTimer = 2.2f
                    p.animState = HeroAnimState.RESPAWN
                    spawnBurst(p.x + p.w * 0.5f, p.y + p.h * 0.5f, 0xFF22D3EE, 16)
                } else {
                    p.isDeadOut = true
                    if (!isFriendsHub && !isMultiplayerSession) {
                        finishMatch(false)
                    }
                }
            }
            return
        }
        if (p.isDeadOut) return

        // Regenerate energy & jetpack fuel
        val flyMag = hypot(input.flyX, input.flyY)
        val flyActive = flyMag > 0.15f || input.flyPressed
        p.energy = (p.energy + dt * 19f).coerceAtMost(p.maxEnergy)
        if (!flyActive || p.onGround) {
            val recharge = if (p.onGround) 44f else 11f
            p.fuel = (p.fuel + dt * recharge).coerceAtMost(p.maxFuel)
        }

        // Grappling Hook trigger
        if (input.grappleJustPressed && !p.grappleActive) {
            val target = findGrappleAnchor(p)
            if (target != null) {
                p.grappleActive = true
                p.grappleTargetX = target.first
                p.grappleTargetY = target.second
                p.grappleTimer = 0.55f
                sound.playJump()
                spawnText(p.x + 16f, p.y - 16f, "HOOK!", 0xFF22D3EE)
            }
        }

        val speedMultiplier = (p.hero.speed + totalSpeedBonus + (if (companionDef?.type == CompanionType.ROBO_BIRD) 0.08f else 0f))
        val moveSpeed = 305f * speedMultiplier

        if (p.grappleActive) {
            p.grappleTimer -= dt
            val dx = p.grappleTargetX - (p.x + p.w * 0.5f)
            val dy = p.grappleTargetY - (p.y + p.h * 0.5f)
            val dist = hypot(dx, dy).coerceAtLeast(1f)
            p.vx = (dx / dist) * 640f
            p.vy = (dy / dist) * 640f
            if (dist < 42f || p.grappleTimer <= 0f) {
                p.grappleActive = false
                p.vy = minOf(p.vy, -240f)
            }
        } else {
            // Horizontal acceleration
            val targetVx = input.moveX * moveSpeed
            val accel = if (p.onGround) 16f else 10f
            p.vx += (targetVx - p.vx) * (dt * accel).coerceAtMost(1f)
            if (abs(input.moveX) > 0.12f) {
                p.facing = if (input.moveX > 0f) 1f else -1f
            }

            // Coyote time for forgiving jumps
            if (p.onGround) {
                p.coyoteTimer = 0.12f
                p.jumpsLeft = 2
            } else {
                p.coyoteTimer = (p.coyoteTimer - dt).coerceAtLeast(0f)
            }

            // Jump & Double Jump
            val jumpImpulse = -540f * (p.hero.jumpPower + totalJumpBonus)
            if (input.jumpJustPressed && (p.coyoteTimer > 0f || p.jumpsLeft > 0)) {
                p.vy = jumpImpulse
                p.onGround = false
                p.coyoteTimer = 0f
                p.jumpsLeft = (p.jumpsLeft - 1).coerceAtLeast(0)
                sound.playJump()
                spawnBurst(p.x + p.w * 0.5f, p.y + p.h, 0xFFF8FAFC, 6)
            }

            // 2D Jetpack Flight Joystick + smooth ground steering
            val gravity = 1220f * world.gravityScale
            p.isFlying = flyActive && p.fuel > 1.5f
            if (p.isFlying) {
                val jetPower = (p.hero.jetpackPower + totalThrustBonus).coerceAtLeast(0.8f)
                // Vertical target: pushing UP climbs fast; tilting sideways hovers/climbs gently; pushing DOWN dives softly
                val desiredVy = when {
                    flyMag <= 0.15f && input.flyPressed -> -310f * jetPower
                    input.flyY > 0.25f -> 260f * input.flyY
                    else -> (-215f - (-input.flyY).coerceAtLeast(0f) * 210f) * jetPower
                }
                p.vy += (desiredVy - p.vy) * (dt * 8.0f).coerceAtMost(1f)
                // Horizontal jetpack steering from LEFT flight stick
                if (abs(input.flyX) > 0.12f) {
                    val flyTargetVx = input.flyX * moveSpeed * 1.18f * jetPower
                    p.vx += (flyTargetVx - p.vx) * (dt * 11f).coerceAtMost(1f)
                    if (abs(input.moveX) < 0.12f) {
                        p.facing = if (input.flyX > 0f) 1f else -1f
                    }
                }
                val burnRate = 20f + 9f * flyMag.coerceIn(0f, 1f)
                p.fuel = (p.fuel - dt * burnRate).coerceAtLeast(0f)
                flyDistanceAccum += abs(p.vx * dt) + abs(p.vy * dt) * 0.5f
                if (jetpackSoundCooldown <= 0f) {
                    sound.playJetpackTick()
                    jetpackSoundCooldown = 0.12f
                }
                if (particles.size < maxParticles) {
                    particles.add(
                        Particle(
                            x = p.x + (if (p.facing > 0) 6f else p.w - 6f),
                            y = p.y + p.h - 14f,
                            vx = -p.facing * (40f + Random.nextFloat() * 50f) - input.flyX * 85f,
                            vy = 90f + Random.nextFloat() * 90f,
                            size = 5f + Random.nextFloat() * 4f,
                            color = if (Random.nextBoolean()) p.skin.trailColor.takeIf { it != 0L } ?: 0xFF22D3EE else 0xFFFFB703,
                            life = 0.28f,
                            maxLife = 0.28f,
                            gravity = 20f
                        )
                    )
                }
            } else {
                // Parachute glide when holding Jump while falling
                p.isGliding = !p.onGround && p.vy > 90f && input.jumpPressed
                val effGravity = if (p.isGliding) gravity * bestGlideFactor else gravity
                p.vy += effGravity * dt
                val maxFall = if (p.isGliding) 170f else 720f
                p.vy = p.vy.coerceAtMost(maxFall)
            }
        }

        // Integrate and resolve collisions
        val wasOnGround = p.onGround
        p.x = (p.x + p.vx * dt).coerceIn(0f, level.levelWidth - p.w)
        val prevBottom = p.y + p.h
        p.y = (p.y + p.vy * dt).coerceAtLeast(-220f)
        p.onGround = false

        for (plat in level.platforms) {
            val overlapX = p.x + p.w > plat.x + 4f && p.x < plat.x + plat.w - 4f
            if (!overlapX) continue
            if (p.vy >= 0f && prevBottom <= plat.y + 18f && p.y + p.h >= plat.y) {
                p.y = plat.y - p.h
                if (plat.type == PlatformType.BOUNCE_PAD) {
                    p.vy = -760f
                    p.jumpsLeft = 2
                    sound.playJump()
                    spawnBurst(p.x + p.w * 0.5f, p.y + p.h, 0xFFFFB703, 10)
                } else {
                    p.vy = 0f
                    p.onGround = true
                    if (!wasOnGround) p.landTimer = 0.14f
                }
            }
        }

        // Fall below world pit -> lose heart / respawn at checkpoint
        if (p.y > level.groundY + 260f) {
            if (isFriendsHub) {
                p.x = p.checkpointX
                p.y = p.checkpointY
                p.vy = 0f
            } else {
                damagePlayer(p.maxHp, ignoreShield = true)
            }
        }

        // Update checkpoints
        for (cp in level.checkpoints) {
            if (p.x > cp.first && cp.first > p.checkpointX) {
                p.checkpointX = cp.first
                p.checkpointY = cp.second
                spawnText(cp.first, cp.second - 20f, "CHECKPOINT!", 0xFF22C55E)
            }
        }

        // Shooting
        if (input.firePressed && p.shootCooldown <= 0f) {
            fireWeapon(p, activeWeapon)
        }

        // Resolve animation state
        p.animState = when {
            p.damageFlash > 0f -> HeroAnimState.DAMAGE
            input.firePressed && p.shootCooldown > 0.08f -> HeroAnimState.SHOOT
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
            if (plat.type == PlatformType.GROUND) continue
            val ax = (plat.x + plat.w * 0.5f)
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

        val sx = actor.x + (if (actor.facing > 0f) actor.w + 4f else -6f)
        val sy = actor.y + actor.h * 0.44f
        val vx = actor.facing * weapon.projectileSpeed
        val maxLife = weapon.range / weapon.projectileSpeed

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
        val targetX = player.x - player.facing * 48f
        val targetY = player.y - 26f + sin(worldTime * 4f) * 8f
        companionX += (targetX - companionX) * (dt * 4.5f).coerceAtMost(1f)
        companionY += (targetY - companionY) * (dt * 4.5f).coerceAtMost(1f)

        companionActionTimer -= dt
        when (comp.type) {
            CompanionType.ROBOT -> {
                // Magnetizes nearby MW Coins
                val magnetR = 135f + lvl * 28f
                for (c in level.coins) {
                    if (!c.collected && hypot(c.x - player.x, c.y - player.y) < magnetR) {
                        c.x += (player.x + 18f - c.x) * (dt * 6.5f).coerceAtMost(1f)
                        c.y += (player.y + 24f - c.y) * (dt * 6.5f).coerceAtMost(1f)
                    }
                }
            }
            CompanionType.BABY_DRAGON -> {
                if (companionActionTimer <= 0f) {
                    val target = level.enemies.firstOrNull {
                        it.alive && hypot(it.x - companionX, it.y - companionY) < 340f
                    }
                    if (target != null) {
                        val dx = target.x + target.w * 0.5f - companionX
                        val dy = target.y + target.h * 0.5f - companionY
                        val d = hypot(dx, dy).coerceAtLeast(1f)
                        projectiles.add(
                            ProjectileEntity(
                                id = nextProjectileId++, ownerId = "companion", fromEnemy = false,
                                behavior = WeaponBehavior.ENERGY_BOLT,
                                x = companionX, y = companionY,
                                vx = (dx / d) * 440f, vy = (dy / d) * 440f,
                                radius = 7f, damage = 8 + lvl * 3, color = 0xFFFF6B2B, life = 1.0f
                            )
                        )
                        companionActionTimer = (3.4f - lvl * 0.3f).coerceAtLeast(1.8f)
                    }
                }
            }
            CompanionType.TURTLE -> {
                if (companionActionTimer <= 0f && player.shieldTimer <= 0f) {
                    player.shieldTimer = 2.6f + lvl * 0.5f
                    spawnText(player.x + 18f, player.y - 16f, "TURTLE SHIELD!", 0xFF22C55E)
                    companionActionTimer = (16f - lvl * 1.5f).coerceAtLeast(9f)
                }
            }
            CompanionType.FOX, CompanionType.ROBO_BIRD -> {
                // Visual sparkles on chests handled by renderer; slight coin/speed assist
            }
        }
    }

    private fun updateBots(dt: Float) {
        for (b in bots) {
            b.animTime += dt
            if (b.shootCooldown > 0f) b.shootCooldown -= dt
            val targetEnemy = level.enemies.firstOrNull { it.alive && abs(it.x - b.x) < 340f }
            val desiredX = when {
                mode == GameMode.CAPTURE_THE_FLAG && b.team == 1 -> level.blueFlagX
                mode == GameMode.CAPTURE_THE_FLAG && b.team == 0 -> level.redFlagX
                targetEnemy != null -> targetEnemy.x - 120f
                else -> player.x + (if (b.team == 0) -140f else 180f)
            }
            val dir = (desiredX - b.x).coerceIn(-1f, 1f)
            b.vx = dir * 165f
            b.facing = if (dir >= 0f) 1f else -1f
            b.x = (b.x + b.vx * dt).coerceIn(20f, level.levelWidth - b.w - 20f)
            b.y = level.groundY - b.h + sin(worldTime * 3f + b.x * 0.01f) * 2f
            b.animState = if (abs(b.vx) > 20f) HeroAnimState.RUN else HeroAnimState.IDLE
            if (targetEnemy != null && b.shootCooldown <= 0f) {
                b.shootCooldown = 1.4f
                val d = if (targetEnemy.x >= b.x) 1f else -1f
                projectiles.add(
                    ProjectileEntity(
                        id = nextProjectileId++, ownerId = b.id, fromEnemy = false,
                        behavior = WeaponBehavior.ENERGY_BOLT,
                        x = b.x + b.w * 0.5f, y = b.y + 20f,
                        vx = d * 480f, vy = 0f, radius = 6f, damage = 9, color = b.hero.primaryColor, life = 0.85f
                    )
                )
                if (mode == GameMode.TEAM_BATTLE && b.team == 1 && Random.nextFloat() < 0.05f) {
                    redScore += 1
                }
            }
        }
    }

    private fun updateEnemies(dt: Float) {
        for (e in level.enemies) {
            if (!e.alive) continue
            if (e.hitFlash > 0f) e.hitFlash = (e.hitFlash - dt).coerceAtLeast(0f)
            if (e.slowTimer > 0f) e.slowTimer = (e.slowTimer - dt).coerceAtLeast(0f)
            if (e.snareTimer > 0f) e.snareTimer = (e.snareTimer - dt).coerceAtLeast(0f)
            e.shootCooldown -= dt

            val speedFactor = when {
                e.snareTimer > 0f -> 0.08f
                e.slowTimer > 0f -> 0.45f
                else -> 1f
            }

            val baseSpeed = when (e.kind) {
                EnemyKind.FAST_DASHER -> 165f
                EnemyKind.ARMORED_GUARD -> 62f
                EnemyKind.FLYING_SCOUT -> 110f
                EnemyKind.WORLD_BOSS -> 95f + (if (e.hp < e.maxHp / 2) 55f else 0f)
                else -> 88f
            }

            // Boss multi-phase AI
            if (e.kind == EnemyKind.WORLD_BOSS) {
                e.phase = if (e.hp < e.maxHp * 0.45f) 2 else 1
                e.x += e.facing * baseSpeed * speedFactor * dt
                if (e.x < e.spawnX - e.patrolRange || e.x > e.spawnX + e.patrolRange) {
                    e.facing *= -1f
                }
                e.y = e.spawnY + sin(worldTime * (if (e.phase == 2) 3.5f else 1.8f)) * (if (e.phase == 2) 48f else 16f)

                if (e.shootCooldown <= 0f && abs(player.x - e.x) < 760f) {
                    val dir = if (player.x < e.x) -1f else 1f
                    val shots = if (e.phase == 2) 3 else 1
                    for (i in 0 until shots) {
                        val spread = (i - (shots - 1) / 2f) * 85f
                        projectiles.add(
                            ProjectileEntity(
                                id = nextProjectileId++, ownerId = "boss", fromEnemy = true,
                                behavior = WeaponBehavior.PLASMA_ORB,
                                x = e.x + e.w * 0.5f, y = e.y + e.h * 0.4f,
                                vx = dir * 320f, vy = spread, radius = 11f,
                                damage = 14 + world.index * 2, color = world.hazardColor, life = 2.6f
                            )
                        )
                    }
                    e.shootCooldown = if (e.phase == 2) 1.3f else 1.95f
                    sound.playBossRoar()
                }
            } else if (e.kind == EnemyKind.FLYING_SCOUT) {
                e.x += e.facing * baseSpeed * speedFactor * dt
                e.y = e.spawnY + sin(worldTime * 3.0f + e.id) * 28f
                if (abs(e.x - e.spawnX) > e.patrolRange) e.facing *= -1f
            } else {
                e.x += e.facing * baseSpeed * speedFactor * dt
                if (abs(e.x - e.spawnX) > e.patrolRange) e.facing *= -1f
                if (e.kind == EnemyKind.RANGED_BOT && e.shootCooldown <= 0f && abs(player.x - e.x) < 420f) {
                    val dir = if (player.x < e.x) -1f else 1f
                    projectiles.add(
                        ProjectileEntity(
                            id = nextProjectileId++, ownerId = "enemy_${e.id}", fromEnemy = true,
                            behavior = WeaponBehavior.ENERGY_BOLT,
                            x = e.x + e.w * 0.5f, y = e.y + e.h * 0.45f,
                            vx = dir * 280f, vy = 0f, radius = 7f,
                            damage = 10 + world.index, color = world.hazardColor, life = 2.0f
                        )
                    )
                    e.shootCooldown = 2.1f
                }
            }

            // Player contact damage
            if (!player.isDeadOut && player.respawnTimer <= 0f && rectsOverlap(
                    player.x + 4f, player.y + 4f, player.w - 8f, player.h - 8f,
                    e.x, e.y, e.w, e.h
                )
            ) {
                damagePlayer(if (e.kind == EnemyKind.WORLD_BOSS) 18 else 12)
            }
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
            if (pr.fromEnemy) {
                if (!player.isDeadOut && player.respawnTimer <= 0f &&
                    circleHitsRect(pr.x, pr.y, pr.radius, player.x, player.y, player.w, player.h)
                ) {
                    damagePlayer(pr.damage)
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
            if (remove) iter.remove()
        }
    }

    private fun applyWeaponHit(pr: ProjectileEntity, e: EnemyEntity) {
        val dmg = if (e.kind == EnemyKind.ARMORED_GUARD && pr.behavior != WeaponBehavior.LASER_BEAM) {
            (pr.damage * 0.78f).toInt().coerceAtLeast(1)
        } else pr.damage

        damageEnemy(e, dmg, pr.color)

        when (pr.behavior) {
            WeaponBehavior.FREEZE_CRYSTAL -> e.slowTimer = 2.8f
            WeaponBehavior.NET_SNARE -> e.snareTimer = 2.0f
            WeaponBehavior.SHOCK_ARC -> {
                level.enemies.firstOrNull { it.alive && it.id != e.id && hypot(it.x - e.x, it.y - e.y) < 180f }?.let { near ->
                    damageEnemy(near, (dmg * 0.55f).toInt(), 0xFFFACC15)
                }
            }
            WeaponBehavior.PLASMA_ORB, WeaponBehavior.PAINT_SPLAT -> {
                spawnBurst(pr.x, pr.y, pr.color, 12)
                level.enemies.filter { it.alive && it.id != e.id && hypot(it.x - pr.x, it.y - pr.y) < 95f }.forEach { splash ->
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
            sound.playEnemyKo()
            // Cartoon non-violent confetti pop!
            spawnBurst(e.x + e.w * 0.5f, e.y + e.h * 0.5f, 0xFFFFB703, 18)
            spawnBurst(e.x + e.w * 0.5f, e.y + e.h * 0.5f, 0xFF22D3EE, 12)
            player.score += e.scoreValue
            blueScore += e.scoreValue / 10
            coinsCollected += e.coinReward
            enemiesDefeated++
            if (e.kind == EnemyKind.WORLD_BOSS) {
                bossesDefeated++
                spawnText(e.x + 20f, e.y - 30f, "BOSS KO! +${e.coinReward}", 0xFFFFB703)
                if (mode == GameMode.BOSS_BATTLE || mode == GameMode.ADVENTURE_COOP) {
                    finishMatch(true)
                }
            }
            if (isFriendsHub) {
                // Respawn friendly training bot softly
                e.hp = e.maxHp
                e.alive = true
                e.x = e.spawnX
            }
        }
    }

    private fun damagePlayer(rawAmount: Int, ignoreShield: Boolean = false) {
        val p = player
        if (p.invulnTimer > 0f || p.respawnTimer > 0f || p.isDeadOut) return
        if (isFriendsHub) return
        if (!ignoreShield && p.shieldTimer > 0f) {
            spawnText(p.x + 18f, p.y - 10f, "BLOCKED", 0xFF22D3EE)
            p.invulnTimer = 0.5f
            return
        }
        val reduced = (rawAmount * (1f - totalArmorReduction)).toInt().coerceAtLeast(1)
        p.hp = (p.hp - reduced).coerceAtLeast(0)
        p.damageFlash = 0.22f
        p.invulnTimer = 0.9f
        shakeTimer = 0.16f
        sound.playHit()
        spawnText(p.x + 16f, p.y - 12f, "-$reduced", 0xFFFF4D6D)

        if (p.hp <= 0) {
            p.lives = (p.lives - 1).coerceAtLeast(0)
            livesLost++
            p.respawnTimer = 1.15f
            spawnBurst(p.x + p.w * 0.5f, p.y + p.h * 0.5f, 0xFFFFB703, 18)
        }
    }

    private fun updatePickupsAndObjectives(dt: Float, input: GameInput) {
        val px = player.x + player.w * 0.5f
        val py = player.y + player.h * 0.5f

        // Coins
        for (c in level.coins) {
            if (!c.collected && hypot(c.x - px, c.y - py) < 36f) {
                c.collected = true
                coinsCollected += c.value
                player.score += c.value * 2
                sound.playCoin()
                spawnText(c.x, c.y - 10f, "+${c.value}", 0xFFFFD166)
                spawnBurst(c.x, c.y, 0xFFFFB703, 5)
            }
        }

        // Chests (open on touch OR interact button)
        for (ch in level.chests) {
            if (!ch.opened && hypot((ch.x + 18f) - px, (ch.y + 16f) - py) < (if (input.interactJustPressed) 92f else 48f)) {
                ch.opened = true
                chestsOpened++
                coinsCollected += ch.rewardCoins
                player.score += 100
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

        // Sky Race Rings
        for (r in level.skyRings) {
            if (!r.passed && hypot(r.x - px, r.y - py) < r.radius + 16f) {
                r.passed = true
                ringsPassed++
                coinsCollected += 15
                player.score += 80
                player.fuel = (player.fuel + 35f).coerceAtMost(player.maxFuel)
                sound.playCoin()
                spawnText(r.x, r.y - 24f, "RING!", 0xFF22D3EE)
                spawnBurst(r.x, r.y, 0xFF22D3EE, 12)
            }
        }

        // Capture The Flag
        if (mode == GameMode.CAPTURE_THE_FLAG && !isFriendsHub) {
            if (!player.carryingFlag && abs(px - level.redFlagX) < 55f) {
                player.carryingFlag = true
                spawnText(px, py - 24f, "GOT FLAG!", 0xFFFF4D6D)
                sound.playChest()
            } else if (player.carryingFlag && abs(px - level.blueFlagX) < 60f) {
                player.carryingFlag = false
                flagsCaptured++
                blueScore += 1
                coinsCollected += 65
                player.score += 200
                spawnText(px, py - 26f, "SCORED!", 0xFF22C55E)
                sound.playVictory()
                if (blueScore >= 3) finishMatch(true)
            }
        }

        // Adventure / Sky Race finish gate
        if ((mode == GameMode.ADVENTURE_COOP || mode == GameMode.SKY_RACE) && !isFriendsHub) {
            val bossAlive = level.enemies.any { it.alive && it.kind == EnemyKind.WORLD_BOSS }
            if (abs(px - level.goalX) < 65f && (!bossAlive || mode == GameMode.SKY_RACE)) {
                finishMatch(true)
            }
        }
    }

    private fun updateSurvivalWaves(dt: Float) {
        val aliveCount = level.enemies.count { it.alive }
        if (aliveCount == 0) {
            waveTimer += dt
            if (waveTimer > 1.4f) {
                waveTimer = 0f
                wave++
                coinsCollected += 25 * wave
                spawnText(player.x, player.y - 42f, "WAVE $wave!", 0xFFFFB703)
                val count = (2 + wave).coerceAtMost(9)
                for (i in 0 until count) {
                    val sx = (260f + Random.nextFloat() * (level.levelWidth - 460f)).coerceIn(220f, level.levelWidth - 220f)
                    val kind = when (i % 4) {
                        1 -> EnemyKind.FLYING_SCOUT
                        2 -> EnemyKind.FAST_DASHER
                        3 -> EnemyKind.RANGED_BOT
                        else -> EnemyKind.GROUND_PATROL
                    }
                    val sy = if (kind == EnemyKind.FLYING_SCOUT) level.groundY - 170f else level.groundY - 48f
                    level.enemies.add(WorldGenerator.createEnemy(nextEnemyId++, kind, sx, sy, world.index + wave / 2))
                }
                if (wave >= 5) {
                    finishMatch(true)
                }
            }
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

    private fun spawnText(x: Float, y: Float, text: String, color: Long) {
        floatingTexts.add(FloatingText(x, y, text = text, color = color))
    }

    fun finishMatch(victory: Boolean) {
        if (isFinished) return
        isFinished = true
        val bonus = if (victory) 80 + world.index * 25 else 20
        val totalCoins = coinsCollected + bonus
        val xp = (player.score / 4) + (if (victory) 120 else 40)
        if (victory) sound.playVictory() else sound.playDefeat()
        matchResult = MatchResultSummary(
            victory = victory,
            mode = mode,
            world = world,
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
            xpEarned = xp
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
