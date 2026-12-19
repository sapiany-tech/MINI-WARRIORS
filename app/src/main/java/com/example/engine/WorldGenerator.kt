package com.example.engine

import com.example.data.model.GameMode
import com.example.data.model.WorldDef
import kotlin.math.abs
import kotlin.random.Random

enum class PlatformType { GROUND, FLOATING, BRIDGE, SECRET_LEDGE, BOUNCE_PAD }

enum class EnemyKind {
    GROUND_PATROL,
    FLYING_SCOUT,
    FAST_DASHER,
    ARMORED_GUARD,
    RANGED_BOT,
    TREASURE_GUARDIAN,
    WORLD_BOSS
}

data class WorldPlatform(
    val id: Int,
    val x: Float,
    val y: Float,
    val w: Float,
    val h: Float,
    val type: PlatformType,
    val isSecret: Boolean = false
)

data class CoinPickup(
    val id: Int,
    var x: Float,
    var y: Float,
    val value: Int = 5,
    var collected: Boolean = false,
    val bobOffset: Float = 0f
)

data class ChestPickup(
    val id: Int,
    val x: Float,
    val y: Float,
    val rewardCoins: Int,
    val isSecret: Boolean = false,
    var opened: Boolean = false
)

data class HazardZone(
    val id: Int,
    val x: Float,
    val y: Float,
    val w: Float,
    val h: Float
)

data class SkyRing(
    val id: Int,
    val x: Float,
    val y: Float,
    val radius: Float = 44f,
    var passed: Boolean = false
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
    val coinReward: Int = 12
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
    val platforms: List<WorldPlatform>,
    val hazards: List<HazardZone>,
    val coins: MutableList<CoinPickup>,
    val chests: MutableList<ChestPickup>,
    val skyRings: MutableList<SkyRing>,
    val enemies: MutableList<EnemyEntity>,
    val checkpoints: List<Pair<Float, Float>>
)

object WorldGenerator {
    const val GROUND_Y = 470f
    const val MAX_REACHABLE_GAP = 250f
    const val MAX_STEP_HEIGHT = 175f

    fun generate(
        world: WorldDef,
        mode: GameMode,
        seed: Long,
        isFriendsHub: Boolean = false
    ): GeneratedLevel {
        val rng = Random(seed)
        val platforms = mutableListOf<WorldPlatform>()
        val hazards = mutableListOf<HazardZone>()
        val coins = mutableListOf<CoinPickup>()
        val chests = mutableListOf<ChestPickup>()
        val rings = mutableListOf<SkyRing>()
        val enemies = mutableListOf<EnemyEntity>()
        val checkpoints = mutableListOf<Pair<Float, Float>>()

        var pId = 1
        var cId = 1
        var chId = 1
        var eId = 1
        var hId = 1
        var rId = 1

        if (isFriendsHub) {
            // Light, cheerful open training plaza for Friends Hub
            val width = 1800f
            platforms.add(WorldPlatform(pId++, 0f, GROUND_Y, width, 160f, PlatformType.GROUND))
            platforms.add(WorldPlatform(pId++, 280f, GROUND_Y - 120f, 220f, 24f, PlatformType.FLOATING))
            platforms.add(WorldPlatform(pId++, 640f, GROUND_Y - 200f, 260f, 24f, PlatformType.BRIDGE))
            platforms.add(WorldPlatform(pId++, 1050f, GROUND_Y - 125f, 230f, 24f, PlatformType.FLOATING))
            platforms.add(WorldPlatform(pId++, 1420f, GROUND_Y - 40f, 110f, 26f, PlatformType.BOUNCE_PAD))
            // Friendly training target bots
            for (i in 0 until 4) {
                val tx = 500f + i * 280f
                enemies.add(
                    EnemyEntity(
                        id = eId++, kind = EnemyKind.GROUND_PATROL,
                        x = tx, y = GROUND_Y - 46f, w = 40f, h = 46f,
                        spawnX = tx, spawnY = GROUND_Y - 46f,
                        hp = 60, maxHp = 60, patrolRange = 70f, scoreValue = 25, coinReward = 3
                    )
                )
            }
            for (i in 0 until 6) {
                rings.add(SkyRing(rId++, 460f + i * 200f, GROUND_Y - 240f - (i % 2) * 55f))
            }
            for (i in 0 until 14) {
                coins.add(CoinPickup(cId++, 260f + i * 95f, GROUND_Y - 70f - (i % 3) * 65f, 2, bobOffset = i * 0.6f))
            }
            return GeneratedLevel(
                seed = seed, worldId = world.id, mode = mode,
                levelWidth = width, groundY = GROUND_Y,
                spawnX = 160f, spawnY = GROUND_Y - 64f,
                goalX = width - 160f, goalY = GROUND_Y - 80f,
                blueFlagX = 240f, redFlagX = width - 240f,
                platforms = platforms, hazards = hazards,
                coins = coins, chests = chests, skyRings = rings,
                enemies = enemies, checkpoints = listOf(160f to GROUND_Y - 64f)
            )
        }

        val isArena = mode == GameMode.BOSS_BATTLE || mode == GameMode.SURVIVAL ||
            mode == GameMode.FREE_FOR_ALL || mode == GameMode.TEAM_BATTLE
        val levelWidth = when {
            mode == GameMode.BOSS_BATTLE -> 1650f
            mode == GameMode.SURVIVAL -> 1750f
            mode == GameMode.CAPTURE_THE_FLAG -> 2400f
            mode == GameMode.SKY_RACE -> 3800f
            isArena -> 1950f
            else -> 3600f
        }

        checkpoints.add(140f to GROUND_Y - 64f)

        // Build contiguous safe ground segments with validated jumpable gaps
        var cursorX = 0f
        while (cursorX < levelWidth) {
            val isStartZone = cursorX < 420f
            val isEndZone = cursorX > levelWidth - 780f
            val segW = if (isArena || isStartZone || isEndZone) {
                minOf(levelWidth - cursorX, 760f)
            } else {
                rng.nextInt(420, 740).toFloat()
            }

            platforms.add(
                WorldPlatform(pId++, cursorX, GROUND_Y, segW, 180f, PlatformType.GROUND)
            )

            // Safe ground coins arc
            if (segW >= 120f) {
                val coinCount = (segW / 180f).toInt().coerceIn(2, 5)
                for (i in 0 until coinCount) {
                    val cx = cursorX + 40f + i * ((segW - 80f) / maxOf(1, coinCount - 1))
                    coins.add(CoinPickup(cId++, cx, GROUND_Y - 46f - (i % 2) * 32f, 5 + world.index, bobOffset = rng.nextFloat() * 6f))
                }
            }

            // Optional floating platforms above this segment
            val platCount = if (segW < 180f) 0 else if (isArena) 2 else rng.nextInt(1, 3)
            var prevY = GROUND_Y
            for (j in 0 until platCount) {
                val pw = rng.nextInt(150, 250).toFloat()
                val maxPx = maxOf(0f, levelWidth - pw - 80f)
                val px = (cursorX + 60f + j * (segW / platCount)).coerceIn(0f, maxPx)
                val stepUp = rng.nextInt(95, MAX_STEP_HEIGHT.toInt()).toFloat()
                val py = (prevY - stepUp).coerceIn(170f, GROUND_Y - 95f)
                val type = if (j == 1 && rng.nextFloat() < 0.35f) PlatformType.BRIDGE else PlatformType.FLOATING
                platforms.add(WorldPlatform(pId++, px, py, pw, 24f, type))
                prevY = py

                // Reward coin line or secret chest on high ledge
                if (!isArena && rng.nextFloat() < 0.40f) {
                    chests.add(
                        ChestPickup(
                            chId++,
                            px + pw * 0.5f - 18f,
                            py - 32f,
                            rewardCoins = 30 + world.index * 12,
                            isSecret = py < 260f
                        )
                    )
                } else {
                    for (k in 0 until 3) {
                        coins.add(CoinPickup(cId++, px + 36f + k * 46f, py - 34f, 6 + world.index, bobOffset = k * 0.5f))
                    }
                }
            }

            // Bounce pad to help reach high sky secrets effortlessly
            if (!isArena && rng.nextFloat() < 0.45f && segW > 380f) {
                val bx = cursorX + segW * 0.5f - 36f
                platforms.add(WorldPlatform(pId++, bx, GROUND_Y - 18f, 72f, 18f, PlatformType.BOUNCE_PAD))
            }

            // Secret high treasure ledge
            if (!isArena && rng.nextFloat() < 0.35f && !isStartZone && !isEndZone && segW >= 220f) {
                val sx = cursorX + segW * 0.3f
                val sy = 145f + rng.nextFloat() * 45f
                platforms.add(WorldPlatform(pId++, sx, sy, 140f, 22f, PlatformType.SECRET_LEDGE, isSecret = true))
                chests.add(
                    ChestPickup(chId++, sx + 52f, sy - 32f, rewardCoins = 55 + world.index * 20, isSecret = true)
                )
            }

            // Safe obstacle hazard only away from spawn/end
            if (!isArena && !isStartZone && !isEndZone && segW > 500f && rng.nextFloat() < 0.45f) {
                val hx = cursorX + segW * 0.62f
                hazards.add(HazardZone(hId++, hx, GROUND_Y - 18f, 78f, 18f))
            }

            // Checkpoint midway
            if (!isArena && cursorX > 900f && checkpoints.size < 3 && segW >= 180f) {
                checkpoints.add((cursorX + 120f) to (GROUND_Y - 64f))
            }

            // Enemies strictly spawned above valid ground/platform (never inside walls!)
            if (!isStartZone && mode != GameMode.SKY_RACE && segW >= 200f) {
                val spawnCount = when (mode) {
                    GameMode.BOSS_BATTLE -> 0
                    GameMode.SURVIVAL -> 2
                    else -> rng.nextInt(1, 3)
                }
                val minEx = cursorX + 60f
                val maxEx = maxOf(minEx, cursorX + segW - 90f)
                repeat(spawnCount) { idx ->
                    val ex = (cursorX + 140f + idx * 170f).coerceIn(minEx, maxEx)
                    val kind = pickEnemyKind(rng, world.index, idx)
                    val ey = if (kind == EnemyKind.FLYING_SCOUT) {
                        GROUND_Y - 155f - rng.nextFloat() * 90f
                    } else {
                        GROUND_Y - 48f
                    }
                    enemies.add(createEnemy(eId++, kind, ex, ey, world.index))
                }
            }

            cursorX += segW

            // Add strictly reachable gap with optional bridge/coins
            if (!isArena && cursorX < levelWidth - 780f && rng.nextFloat() < 0.55f) {
                val gap = rng.nextInt(110, MAX_REACHABLE_GAP.toInt()).toFloat()
                // Coins curve guiding player jump/flight across the gap
                for (g in 0 until 3) {
                    val t = (g + 1) / 4f
                    coins.add(CoinPickup(cId++, cursorX + gap * t, GROUND_Y - 88f - (if (g == 1) 42f else 0f), 8))
                }
                cursorX += gap
            }
        }

        // Sky Race rings across the course
        if (mode == GameMode.SKY_RACE) {
            var rx = 420f
            while (rx < levelWidth - 260f) {
                val ry = (150f + rng.nextFloat() * 210f).coerceIn(130f, GROUND_Y - 95f)
                rings.add(SkyRing(rId++, rx, ry))
                rx += 290f
            }
        }

        // Treasure Hunt adds extra hidden chests
        if (mode == GameMode.TREASURE_HUNT) {
            repeat(6) { idx ->
                val cx = 420f + idx * ((levelWidth - 650f) / 5f)
                val cy = GROUND_Y - 150f - rng.nextFloat() * 160f
                platforms.add(WorldPlatform(pId++, cx - 55f, cy + 32f, 110f, 20f, PlatformType.SECRET_LEDGE, isSecret = true))
                chests.add(ChestPickup(chId++, cx - 18f, cy, rewardCoins = 50 + world.index * 15, isSecret = true))
            }
        }

        // World Boss spawn in Adventure Co-op end arena or Boss Battle mode
        if (mode == GameMode.BOSS_BATTLE || mode == GameMode.ADVENTURE_COOP) {
            val bossX = if (mode == GameMode.BOSS_BATTLE) levelWidth - 360f else levelWidth - 340f
            val bossHp = 320 + world.index * 115
            enemies.add(
                EnemyEntity(
                    id = eId++,
                    kind = EnemyKind.WORLD_BOSS,
                    x = bossX,
                    y = GROUND_Y - 126f,
                    w = 104f,
                    h = 122f,
                    spawnX = bossX,
                    spawnY = GROUND_Y - 126f,
                    hp = bossHp,
                    maxHp = bossHp,
                    patrolRange = 240f,
                    scoreValue = 500 + world.index * 120,
                    coinReward = 120 + world.index * 35
                )
            )
        }

        // Reachability safety verification: ensure no enemy overlaps a solid platform body
        val validEnemies = enemies.map { e ->
            var safeY = e.y
            if (e.kind != EnemyKind.FLYING_SCOUT && e.kind != EnemyKind.WORLD_BOSS) {
                if (safeY + e.h > GROUND_Y) safeY = GROUND_Y - e.h
            }
            e.copy(y = safeY, spawnY = safeY)
        }.toMutableList()

        return GeneratedLevel(
            seed = seed,
            worldId = world.id,
            mode = mode,
            levelWidth = levelWidth,
            groundY = GROUND_Y,
            spawnX = 140f,
            spawnY = GROUND_Y - 64f,
            goalX = levelWidth - 150f,
            goalY = GROUND_Y - 90f,
            blueFlagX = 180f,
            redFlagX = levelWidth - 220f,
            platforms = platforms,
            hazards = hazards,
            coins = coins,
            chests = chests,
            skyRings = rings,
            enemies = validEnemies,
            checkpoints = checkpoints
        )
    }

    private fun pickEnemyKind(rng: Random, worldIndex: Int, slot: Int): EnemyKind {
        val roll = rng.nextFloat()
        return when {
            slot == 1 && roll < 0.35f -> EnemyKind.FLYING_SCOUT
            worldIndex >= 2 && roll < 0.52f -> EnemyKind.ARMORED_GUARD
            roll < 0.68f -> EnemyKind.FAST_DASHER
            roll < 0.84f -> EnemyKind.RANGED_BOT
            roll < 0.92f -> EnemyKind.TREASURE_GUARDIAN
            else -> EnemyKind.GROUND_PATROL
        }
    }

    fun createEnemy(id: Int, kind: EnemyKind, x: Float, y: Float, worldIndex: Int): EnemyEntity {
        val scale = 1f + worldIndex * 0.16f
        return when (kind) {
            EnemyKind.GROUND_PATROL -> EnemyEntity(id, kind, x, y, 42f, 44f, x, y, hp = (42 * scale).toInt(), maxHp = (42 * scale).toInt(), patrolRange = 120f, scoreValue = 40, coinReward = 10)
            EnemyKind.FLYING_SCOUT -> EnemyEntity(id, kind, x, y, 44f, 36f, x, y, hp = (36 * scale).toInt(), maxHp = (36 * scale).toInt(), patrolRange = 150f, scoreValue = 55, coinReward = 14)
            EnemyKind.FAST_DASHER -> EnemyEntity(id, kind, x, y, 40f, 38f, x, y, hp = (38 * scale).toInt(), maxHp = (38 * scale).toInt(), patrolRange = 180f, scoreValue = 60, coinReward = 15)
            EnemyKind.ARMORED_GUARD -> EnemyEntity(id, kind, x, y, 48f, 52f, x, y, hp = (82 * scale).toInt(), maxHp = (82 * scale).toInt(), patrolRange = 95f, scoreValue = 85, coinReward = 22)
            EnemyKind.RANGED_BOT -> EnemyEntity(id, kind, x, y, 42f, 50f, x, y, hp = (52 * scale).toInt(), maxHp = (52 * scale).toInt(), patrolRange = 80f, scoreValue = 75, coinReward = 18)
            EnemyKind.TREASURE_GUARDIAN -> EnemyEntity(id, kind, x, y, 52f, 56f, x, y, hp = (95 * scale).toInt(), maxHp = (95 * scale).toInt(), patrolRange = 110f, scoreValue = 110, coinReward = 30)
            EnemyKind.WORLD_BOSS -> EnemyEntity(id, kind, x, y, 104f, 122f, x, y, hp = (320 + worldIndex * 115), maxHp = (320 + worldIndex * 115), patrolRange = 220f, scoreValue = 500, coinReward = 120)
        }
    }

    fun isPointReachableGap(gap: Float): Boolean = abs(gap) <= MAX_REACHABLE_GAP
}
