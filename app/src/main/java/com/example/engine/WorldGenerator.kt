package com.example.engine

import com.example.data.model.GameCatalog
import com.example.data.model.GameMode
import com.example.data.model.WorldDef
import kotlin.math.abs
import kotlin.math.floor
import kotlin.random.Random

enum class PlatformType { GROUND, FLOATING, BRIDGE, SECRET_LEDGE, BOUNCE_PAD, BUILDING_ROOF, COVER_BARRIER }

enum class EnemyKind {
    GROUND_PATROL,
    FLYING_SCOUT,
    FAST_DASHER,
    ARMORED_GUARD,
    RANGED_BOT,
    TREASURE_GUARDIAN,
    WORLD_BOSS
}

enum class EnemyAiState {
    PATROL,
    CHASE,
    FLANK,
    SEEK_COVER,
    RETREAT,
    WINDUP_ATTACK,
    DASH
}

data class WorldPlatform(
    val id: Int,
    val x: Float,
    val y: Float,
    val w: Float,
    val h: Float,
    val type: PlatformType,
    val isSecret: Boolean = false,
    val chunkIndex: Int = 0,
    val biomeIndex: Int = 0
)

data class BuildingProp(
    val id: Int,
    val x: Float,
    val y: Float,
    val w: Float,
    val h: Float,
    val biomeIndex: Int,
    val chunkIndex: Int,
    val style: Int = 0 // 0=tower, 1=house/ruin, 2=arch/outpost
)

data class CoinPickup(
    val id: Int,
    var x: Float,
    var y: Float,
    val value: Int = 5,
    var collected: Boolean = false,
    val bobOffset: Float = 0f,
    val chunkIndex: Int = 0
)

data class HealthPickup(
    val id: Int,
    var x: Float,
    var y: Float,
    val healAmount: Int = 35,
    var collected: Boolean = false,
    val bobOffset: Float = 0f,
    val chunkIndex: Int = 0
)

data class ChestPickup(
    val id: Int,
    val x: Float,
    val y: Float,
    val rewardCoins: Int,
    val isSecret: Boolean = false,
    var opened: Boolean = false,
    val chunkIndex: Int = 0
)

data class HazardZone(
    val id: Int,
    val x: Float,
    val y: Float,
    val w: Float,
    val h: Float,
    val chunkIndex: Int = 0
)

data class SkyRing(
    val id: Int,
    val x: Float,
    val y: Float,
    val radius: Float = 44f,
    var passed: Boolean = false,
    val chunkIndex: Int = 0
)

data class EnemyEntity(
    val id: Int,
    val kind: EnemyKind,
    var x: Float,
    var y: Float,
    val w: Float,
    val h: Float,
    val spawnX: Float,
    val spawnY: Float,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var hp: Int,
    val maxHp: Int,
    val patrolRange: Float,
    var facing: Float = -1f,
    var shootCooldown: Float = 1.6f,
    var slowTimer: Float = 0f,
    var snareTimer: Float = 0f,
    var hitFlash: Float = 0f,
    var phase: Int = 1,
    var alive: Boolean = true,
    val scoreValue: Int = 50,
    val coinReward: Int = 12,
    val chunkIndex: Int = 0,
    var damageScale: Float = 1f,
    var aiState: EnemyAiState = EnemyAiState.PATROL,
    var stateTimer: Float = 0f,
    var dodgeCooldown: Float = 0f,
    var attackTelegraph: Float = 0f,
    var coverTargetX: Float = 0f,
    var animTime: Float = 0f,
    var leanAngle: Float = 0f,
    var deathTimer: Float = 0f,
    var isTakingCover: Boolean = false,
    var onGround: Boolean = true,
    var biomeIndex: Int = 0
)

data class GeneratedLevel(
    val seed: Long,
    val worldId: String,
    val mode: GameMode,
    val levelWidth: Float,
    val groundY: Float,
    val spawnX: Float,
    val spawnY: Float,
    val goalX: Float,
    val goalY: Float,
    val blueFlagX: Float,
    val redFlagX: Float,
    val platforms: MutableList<WorldPlatform>,
    val buildings: MutableList<BuildingProp>,
    val hazards: MutableList<HazardZone>,
    val coins: MutableList<CoinPickup>,
    val healthPickups: MutableList<HealthPickup>,
    val chests: MutableList<ChestPickup>,
    val skyRings: MutableList<SkyRing>,
    val enemies: MutableList<EnemyEntity>,
    val checkpoints: MutableList<Pair<Float, Float>>
)

object WorldGenerator {
    const val GROUND_Y = 470f
    const val CHUNK_WIDTH = 920f
    const val LOAD_RADIUS_LEFT = 2
    const val LOAD_RADIUS_RIGHT = 3
    const val UNLOAD_RADIUS = 5
    const val MAX_REACHABLE_GAP = 240f
    const val MAX_STEP_HEIGHT = 170f

    fun chunkIndexForX(x: Float): Int = floor(x / CHUNK_WIDTH).toInt()

    /**
     * Smoothly cycles through all 7 biomes as the player travels infinitely left or right.
     */
    fun biomeIndexForChunk(chunkIndex: Int, baseWorldIndex: Int): Int {
        val zoneOffset = floor(chunkIndex / 3.0).toInt()
        return ((baseWorldIndex + zoneOffset) % GameCatalog.worlds.size + GameCatalog.worlds.size) % GameCatalog.worlds.size
    }

    fun chunkSeed(worldSeed: Long, chunkIndex: Int): Long {
        var h = worldSeed xor (chunkIndex.toLong() * 0x9E3779B97F4A7C15UL.toLong())
        h = (h xor (h ushr 30)) * 0xBF58476D1CE4E5B9UL.toLong()
        h = (h xor (h ushr 27)) * 0x94D049BB133111EBUL.toLong()
        return h xor (h ushr 31)
    }

    /**
     * Initializes an endless open world level centered on chunk 0.
     */
    fun generate(
        world: WorldDef,
        mode: GameMode,
        seed: Long,
        isFriendsHub: Boolean = false
    ): GeneratedLevel {
        val level = GeneratedLevel(
            seed = seed,
            worldId = world.id,
            mode = mode,
            levelWidth = Float.MAX_VALUE / 4f, // Effectively infinite
            groundY = GROUND_Y,
            spawnX = 180f,
            spawnY = GROUND_Y - 72f,
            goalX = Float.POSITIVE_INFINITY,
            goalY = GROUND_Y - 90f,
            blueFlagX = 180f,
            redFlagX = 980f,
            platforms = mutableListOf(),
            buildings = mutableListOf(),
            hazards = mutableListOf(),
            coins = mutableListOf(),
            healthPickups = mutableListOf(),
            chests = mutableListOf(),
            skyRings = mutableListOf(),
            enemies = mutableListOf(),
            checkpoints = mutableListOf(180f to GROUND_Y - 72f)
        )

        var idCounter = 1
        for (c in -LOAD_RADIUS_LEFT..LOAD_RADIUS_RIGHT) {
            idCounter = populateChunk(
                level = level,
                chunkIndex = c,
                baseWorldIndex = world.index,
                nextIdStart = idCounter,
                difficultyTier = 0,
                isFriendsHub = isFriendsHub
            )
        }
        return level
    }

    /**
     * Deterministically generates one infinite open-world chunk (ground, sky islands,
     * buildings, tactical cover barriers, coins, chests, medkits, sky rings, hazards, and foes).
     */
    fun populateChunk(
        level: GeneratedLevel,
        chunkIndex: Int,
        baseWorldIndex: Int,
        nextIdStart: Int,
        difficultyTier: Int,
        isFriendsHub: Boolean = false
    ): Int {
        var nextId = nextIdStart
        val startX = chunkIndex * CHUNK_WIDTH
        val rng = Random(chunkSeed(level.seed, chunkIndex))
        val biomeIdx = biomeIndexForChunk(chunkIndex, baseWorldIndex)
        val isSpawnChunk = chunkIndex == 0

        // Continuous safe terrain split with optional jumpable/flyable gaps (never at spawn chunk)
        val hasGap = !isSpawnChunk && !isFriendsHub && rng.nextFloat() < 0.32f
        if (hasGap) {
            val gapW = rng.nextInt(110, 195).toFloat()
            val firstW = rng.nextInt(330, 500).toFloat()
            val secondX = startX + firstW + gapW
            val secondW = CHUNK_WIDTH - firstW - gapW
            level.platforms.add(WorldPlatform(nextId++, startX, GROUND_Y, firstW, 240f, PlatformType.GROUND, chunkIndex = chunkIndex, biomeIndex = biomeIdx))
            if (secondW >= 90f) {
                level.platforms.add(WorldPlatform(nextId++, secondX, GROUND_Y, secondW, 240f, PlatformType.GROUND, chunkIndex = chunkIndex, biomeIndex = biomeIdx))
            }
            // Guiding coin arc over the gap
            for (g in 0 until 3) {
                val t = (g + 1) / 4f
                level.coins.add(CoinPickup(nextId++, startX + firstW + gapW * t, GROUND_Y - 92f - (if (g == 1) 42f else 0f), 8 + biomeIdx, bobOffset = rng.nextFloat() * 6f, chunkIndex = chunkIndex))
            }
        } else {
            level.platforms.add(WorldPlatform(nextId++, startX, GROUND_Y, CHUNK_WIDTH, 240f, PlatformType.GROUND, chunkIndex = chunkIndex, biomeIndex = biomeIdx))
        }

        // Background/midground buildings & structures for rich exploration and visual landmarks
        val buildingCount = if (isFriendsHub) 2 else rng.nextInt(1, 3)
        for (b in 0 until buildingCount) {
            val bw = rng.nextInt(110, 175).toFloat()
            val bh = rng.nextInt(110, 210).toFloat()
            val bx = startX + 80f + b * 390f + rng.nextFloat() * 80f
            val style = rng.nextInt(3)
            level.buildings.add(
                BuildingProp(
                    id = nextId++,
                    x = bx,
                    y = GROUND_Y - bh,
                    w = bw,
                    h = bh,
                    biomeIndex = biomeIdx,
                    chunkIndex = chunkIndex,
                    style = style
                )
            )
            // Make building roof landable for vertical exploration & rooftop battles!
            if (bx + bw < startX + CHUNK_WIDTH - 20f) {
                level.platforms.add(
                    WorldPlatform(
                        nextId++, bx - 6f, GROUND_Y - bh, bw + 12f, 20f,
                        PlatformType.BUILDING_ROOF, chunkIndex = chunkIndex, biomeIndex = biomeIdx
                    )
                )
            }
        }

        // Tactical low cover barriers that enemies can hide behind when shot at!
        if (!isSpawnChunk && !isFriendsHub && rng.nextFloat() < 0.72f) {
            val covX = startX + rng.nextInt(180, 680).toFloat()
            level.platforms.add(
                WorldPlatform(nextId++, covX, GROUND_Y - 56f, 64f, 56f, PlatformType.COVER_BARRIER, chunkIndex = chunkIndex, biomeIndex = biomeIdx)
            )
        }

        // Multi-tier aerial sky islands (for high-altitude flight exploration with zero ceiling!)
        val islandTiers = if (isFriendsHub) 2 else rng.nextInt(3, 6)
        for (j in 0 until islandTiers) {
            val pw = rng.nextInt(150, 260).toFloat()
            val px = startX + rng.nextInt(40, (CHUNK_WIDTH - pw - 40f).toInt().coerceAtLeast(50)).toFloat()
            val altitudeBand = when {
                j == 0 -> rng.nextInt(100, 175)
                j == 1 -> rng.nextInt(190, 310)
                j == 2 -> rng.nextInt(340, 520)
                else -> rng.nextInt(540, 860) // High sky islands for free flying!
            }
            val py = GROUND_Y - altitudeBand.toFloat()
            val type = when {
                j >= 3 -> PlatformType.SECRET_LEDGE
                j == 1 && rng.nextFloat() < 0.4f -> PlatformType.BRIDGE
                else -> PlatformType.FLOATING
            }
            level.platforms.add(WorldPlatform(nextId++, px, py, pw, 22f, type, isSecret = j >= 3, chunkIndex = chunkIndex, biomeIndex = biomeIdx))

            // Populate platform with coins / treasure / medkit
            val lootRoll = rng.nextFloat()
            when {
                lootRoll < 0.25f -> level.chests.add(ChestPickup(nextId++, px + pw * 0.5f - 18f, py - 32f, rewardCoins = 32 + biomeIdx * 12 + difficultyTier * 8, isSecret = j >= 2, chunkIndex = chunkIndex))
                lootRoll < 0.45f -> level.healthPickups.add(HealthPickup(nextId++, px + pw * 0.5f, py - 24f, healAmount = 35, bobOffset = rng.nextFloat() * 6f, chunkIndex = chunkIndex))
                else -> {
                    for (k in 0 until 3) {
                        level.coins.add(CoinPickup(nextId++, px + 32f + k * ((pw - 64f) / 2f), py - 30f, 6 + biomeIdx, bobOffset = k * 0.6f, chunkIndex = chunkIndex))
                    }
                }
            }
        }

        // Bounce pad for thrilling jumps
        if (rng.nextFloat() < 0.55f) {
            val bx = startX + rng.nextInt(160, 740).toFloat()
            level.platforms.add(WorldPlatform(nextId++, bx, GROUND_Y - 18f, 74f, 18f, PlatformType.BOUNCE_PAD, chunkIndex = chunkIndex, biomeIndex = biomeIdx))
        }

        // Sky Race / Flight boost rings at varied heights
        if (rng.nextFloat() < 0.7f || level.mode == GameMode.SKY_RACE) {
            val rx = startX + rng.nextInt(180, 740).toFloat()
            val ry = GROUND_Y - rng.nextInt(180, 620).toFloat()
            level.skyRings.add(SkyRing(nextId++, rx, ry, chunkIndex = chunkIndex))
        }

        // Ground coins & occasional ground Health Pack
        for (i in 0 until 4) {
            val cx = startX + 120f + i * 195f
            level.coins.add(CoinPickup(nextId++, cx, GROUND_Y - 46f - (i % 2) * 28f, 5 + biomeIdx, bobOffset = rng.nextFloat() * 6f, chunkIndex = chunkIndex))
        }
        if (!isSpawnChunk && rng.nextFloat() < 0.52f) {
            level.healthPickups.add(
                HealthPickup(nextId++, startX + rng.nextInt(150, 780).toFloat(), GROUND_Y - 26f, healAmount = 35, bobOffset = rng.nextFloat() * 6f, chunkIndex = chunkIndex)
            )
        }

        // Safe cartoon ground hazard away from spawn
        if (!isSpawnChunk && !isFriendsHub && !hasGap && rng.nextFloat() < 0.35f) {
            val hx = startX + rng.nextInt(260, 680).toFloat()
            level.hazards.add(HazardZone(nextId++, hx, GROUND_Y - 18f, 78f, 18f, chunkIndex = chunkIndex))
        }

        // Enemies scaled by biome + survival difficulty tier
        if (!isSpawnChunk && !isFriendsHub) {
            val count = (rng.nextInt(1, 3) + (difficultyTier / 3)).coerceAtMost(4)
            repeat(count) { idx ->
                val ex = startX + 160f + idx * 210f + rng.nextFloat() * 60f
                val kind = pickEnemyKind(rng, biomeIdx + difficultyTier, idx)
                val ey = if (kind == EnemyKind.FLYING_SCOUT) {
                    GROUND_Y - 150f - rng.nextFloat() * 240f
                } else {
                    GROUND_Y - 60f
                }
                val spawned = createEnemy(nextId++, kind, ex, ey, biomeIdx + difficultyTier, chunkIndex)
                if (kind != EnemyKind.FLYING_SCOUT) {
                    spawned.y = GROUND_Y - spawned.h
                }
                level.enemies.add(spawned)
            }
        }

        return nextId
    }

    /**
     * Unloads all chunk geometry, props, pickups, and distant enemies beyond UNLOAD_RADIUS
     * to guarantee stable memory and frame rate during endless exploration.
     */
    fun pruneDistantChunks(level: GeneratedLevel, loadedChunks: MutableSet<Int>, centerChunk: Int) {
        val toRemove = loadedChunks.filter { abs(it - centerChunk) > UNLOAD_RADIUS }
        if (toRemove.isEmpty()) return
        val removeSet = toRemove.toSet()
        level.platforms.removeAll { it.chunkIndex in removeSet }
        level.buildings.removeAll { it.chunkIndex in removeSet }
        level.hazards.removeAll { it.chunkIndex in removeSet }
        level.coins.removeAll { it.chunkIndex in removeSet }
        level.healthPickups.removeAll { it.chunkIndex in removeSet }
        level.chests.removeAll { it.chunkIndex in removeSet }
        level.skyRings.removeAll { it.chunkIndex in removeSet }
        // Remove enemies from unloaded chunks (except active boss chasing nearby)
        level.enemies.removeAll { it.chunkIndex in removeSet && it.kind != EnemyKind.WORLD_BOSS }
        loadedChunks.removeAll(removeSet)
    }

    fun pickEnemyKind(rng: Random, tier: Int, slot: Int): EnemyKind {
        val roll = rng.nextFloat()
        return when {
            slot == 1 && roll < 0.36f -> EnemyKind.FLYING_SCOUT
            tier >= 1 && roll < 0.50f -> EnemyKind.RANGED_BOT
            tier >= 2 && roll < 0.64f -> EnemyKind.ARMORED_GUARD
            roll < 0.78f -> EnemyKind.FAST_DASHER
            roll < 0.90f -> EnemyKind.TREASURE_GUARDIAN
            else -> EnemyKind.GROUND_PATROL
        }
    }

    fun createEnemy(id: Int, kind: EnemyKind, x: Float, y: Float, tier: Int, chunkIndex: Int = 0): EnemyEntity {
        val clampedTier = tier.coerceAtLeast(0)
        val scale = 1f + clampedTier * 0.14f
        val dmgScale = 1f + clampedTier * 0.08f
        val bIdx = clampedTier % GameCatalog.worlds.size
        return when (kind) {
            EnemyKind.GROUND_PATROL -> EnemyEntity(id, kind, x, y, 42f, 48f, x, y, hp = (42 * scale).toInt(), maxHp = (42 * scale).toInt(), patrolRange = 160f, scoreValue = 40, coinReward = 10, chunkIndex = chunkIndex, damageScale = dmgScale, biomeIndex = bIdx)
            EnemyKind.FLYING_SCOUT -> EnemyEntity(id, kind, x, y, 44f, 38f, x, y, hp = (36 * scale).toInt(), maxHp = (36 * scale).toInt(), patrolRange = 200f, scoreValue = 55, coinReward = 14, chunkIndex = chunkIndex, damageScale = dmgScale, biomeIndex = bIdx)
            EnemyKind.FAST_DASHER -> EnemyEntity(id, kind, x, y, 40f, 42f, x, y, hp = (38 * scale).toInt(), maxHp = (38 * scale).toInt(), patrolRange = 220f, scoreValue = 65, coinReward = 15, chunkIndex = chunkIndex, damageScale = dmgScale, biomeIndex = bIdx)
            EnemyKind.ARMORED_GUARD -> EnemyEntity(id, kind, x, y, 50f, 56f, x, y, hp = (84 * scale).toInt(), maxHp = (84 * scale).toInt(), patrolRange = 130f, scoreValue = 90, coinReward = 22, chunkIndex = chunkIndex, damageScale = dmgScale, biomeIndex = bIdx)
            EnemyKind.RANGED_BOT -> EnemyEntity(id, kind, x, y, 44f, 52f, x, y, hp = (54 * scale).toInt(), maxHp = (54 * scale).toInt(), patrolRange = 140f, scoreValue = 80, coinReward = 18, chunkIndex = chunkIndex, damageScale = dmgScale, biomeIndex = bIdx)
            EnemyKind.TREASURE_GUARDIAN -> EnemyEntity(id, kind, x, y, 54f, 58f, x, y, hp = (98 * scale).toInt(), maxHp = (98 * scale).toInt(), patrolRange = 150f, scoreValue = 115, coinReward = 30, chunkIndex = chunkIndex, damageScale = dmgScale, biomeIndex = bIdx)
            EnemyKind.WORLD_BOSS -> EnemyEntity(id, kind, x, y, 108f, 126f, x, y, hp = (300 + clampedTier * 95), maxHp = (300 + clampedTier * 95), patrolRange = 280f, scoreValue = 500 + clampedTier * 100, coinReward = 120 + clampedTier * 25, chunkIndex = chunkIndex, damageScale = dmgScale, biomeIndex = bIdx)
        }
    }

    fun isPointReachableGap(gap: Float): Boolean = abs(gap) <= MAX_REACHABLE_GAP
}
