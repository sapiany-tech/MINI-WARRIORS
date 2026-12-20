package com.example

import com.example.data.local.SaveRepository
import com.example.data.model.GameCatalog
import com.example.data.model.GameMode
import com.example.engine.WorldGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MiniWarriorsUnitTest {

    @Test
    fun catalogMatchesAllRequestedCounts() {
        assertEquals(8, GameCatalog.heroes.size)
        assertEquals(7, GameCatalog.worlds.size)
        assertEquals(8, GameCatalog.weapons.size)
        assertEquals(8, GameMode.entries.size)
        assertEquals(5, GameCatalog.companions.size)
        assertTrue(GameCatalog.equipment.size >= 15)
        assertTrue(GameCatalog.safePhrases.isNotEmpty())
    }

    @Test
    fun developerCodePreservesLeadingZeroAsString() {
        assertEquals("010203", SaveRepository.DEVELOPER_CODE_STRING)
        assertEquals(6, SaveRepository.DEVELOPER_CODE_STRING.length)
        assertNotEquals("10203", SaveRepository.DEVELOPER_CODE_STRING)
    }

    @Test
    fun seededWorldGeneratorIsDeterministicAndReachable() {
        val greenValley = GameCatalog.worldById("green_valley")
        val lvlA = WorldGenerator.generate(greenValley, GameMode.ADVENTURE_COOP, seed = 4242L)
        val lvlB = WorldGenerator.generate(greenValley, GameMode.ADVENTURE_COOP, seed = 4242L)

        assertEquals(lvlA.platforms.size, lvlB.platforms.size)
        assertEquals(lvlA.chests.size, lvlB.chests.size)
        assertEquals(lvlA.enemies.size, lvlB.enemies.size)
        assertEquals(lvlA.coins.size, lvlB.coins.size)

        // Verify all ground gaps are strictly within reachable jump/jetpack range
        val groundSegs = lvlA.platforms
            .filter { it.type == com.example.engine.PlatformType.GROUND }
            .sortedBy { it.x }
        for (i in 0 until groundSegs.lastIndex) {
            val gap = groundSegs[i + 1].x - (groundSegs[i].x + groundSegs[i].w)
            assertTrue("Gap too wide: $gap", WorldGenerator.isPointReachableGap(gap))
        }

        // Verify no ground enemy spawns inside/below ground plane
        for (e in lvlA.enemies) {
            if (e.kind != com.example.engine.EnemyKind.FLYING_SCOUT) {
                assertTrue(e.y + e.h <= lvlA.groundY + 1f)
            }
        }
    }

    @Test
    fun allSevenWorldsAndModesGenerateWithoutErrors() {
        for (world in GameCatalog.worlds) {
            for (mode in GameMode.entries) {
                val lvl = WorldGenerator.generate(world, mode, seed = 100L + world.index)
                assertTrue(lvl.platforms.isNotEmpty())
                assertTrue(lvl.levelWidth >= 1500f)
            }
        }
    }

    @Test
    fun defaultLayoutMatchesRightMoveLeftFlightAndFire() {
        val layout = com.example.data.model.defaultTouchLayout()
        val moveJoy = layout[com.example.data.model.ControlButtonId.JOYSTICK]!!
        val flyJoy = layout[com.example.data.model.ControlButtonId.FLY]!!
        val fireBtn = layout[com.example.data.model.ControlButtonId.FIRE]!!
        val jumpBtn = layout[com.example.data.model.ControlButtonId.JUMP]!!

        // Movement joystick on RIGHT, Flight joystick & Fire button on LEFT
        assertTrue("Movement joystick should be on right (>0.6)", moveJoy.xFraction > 0.6f)
        assertTrue("Jump button should be on right (>0.55)", jumpBtn.xFraction > 0.55f)
        assertTrue("Flight joystick should be on left (<0.4)", flyJoy.xFraction < 0.4f)
        assertTrue("Fire button should be on left (<0.4)", fireBtn.xFraction < 0.4f)

        // Starter profile v2 unlocks Fox animal companion
        val profile = com.example.data.model.PlayerProfile()
        assertEquals(2, profile.schemaVersion)
        assertTrue("fox" in profile.unlockedCompanionIds)
    }

    @Test
    fun infiniteWorldStreamsChunksFarLeftAndRightAndPrunesMemory() {
        val sound = com.example.audio.SoundEngine().apply { configure(false, false, 0f, 0f) }
        val engine = com.example.engine.GameEngine(
            profile = com.example.data.model.PlayerProfile(),
            world = GameCatalog.worldById("green_valley"),
            mode = GameMode.ADVENTURE_COOP,
            seed = 777L,
            sound = sound
        )
        // Travel far right (+12000f)
        for (i in 1..14) {
            engine.player.x = i * 900f
            engine.step(0.03f, com.example.engine.GameInput(), 1280f, 720f)
        }
        assertTrue("Expected player far right", engine.player.x > 11000f)
        assertTrue("Loaded chunks should remain bounded", engine.loadedChunks.size <= 14)
        assertTrue("Distant negative chunks must be pruned", engine.loadedChunks.none { it < 0 })

        // Travel far left (-12000f)
        for (i in 1..26) {
            engine.player.x -= 920f
            engine.step(0.03f, com.example.engine.GameInput(), 1280f, 720f)
        }
        assertTrue("Expected player far left", engine.player.x < -10000f)
        assertTrue("Loaded chunks should remain bounded on negative X", engine.loadedChunks.size <= 14)
        assertTrue("Ground must exist near negative player position", engine.level.platforms.any {
            it.type == com.example.engine.PlatformType.GROUND && engine.player.x >= it.x - 100f && engine.player.x <= it.x + it.w + 100f
        })
    }

    @Test
    fun infiniteSurvivalNeverAutoEndsOnTimerWaveOrBossDefeat() {
        val sound = com.example.audio.SoundEngine().apply { configure(false, false, 0f, 0f) }
        val engine = com.example.engine.GameEngine(
            profile = com.example.data.model.PlayerProfile(),
            world = GameCatalog.worldById("green_valley"),
            mode = GameMode.BOSS_BATTLE,
            seed = 888L,
            sound = sound
        )
        // Spawn a boss and simulate defeating it immediately
        val boss = WorldGenerator.createEnemy(
            id = 999999,
            kind = com.example.engine.EnemyKind.WORLD_BOSS,
            x = engine.player.x + 120f,
            y = engine.player.y,
            tier = 1
        )
        boss.hp = 1
        engine.level.enemies.add(boss)

        // Keep player shielded & invulnerable so we verify survival runs indefinitely without dying
        engine.player.shieldTimer = 999f
        engine.player.invulnTimer = 999f

        // Advance simulation well past old timer/wave-5 limits (~150 seconds)
        val steps = 3750 // 3750 * 0.04s = 150s
        repeat(steps) {
            engine.step(0.04f, com.example.engine.GameInput(), 1280f, 720f)
            engine.player.invulnTimer = 999f
        }

        assertTrue("Endless survival must NOT finish automatically after 150s", !engine.isFinished)
        assertTrue("Wave should escalate past old cap of 5", engine.wave >= 6)
        assertTrue("Enemies must continuously respawn", engine.level.enemies.any { it.alive })
    }

    @Test
    fun omnidirectionalFlightHasNoLowHeightCeiling() {
        val sound = com.example.audio.SoundEngine().apply { configure(false, false, 0f, 0f) }
        val engine = com.example.engine.GameEngine(
            profile = com.example.data.model.PlayerProfile(),
            world = GameCatalog.worldById("sky_islands"),
            mode = GameMode.SKY_RACE,
            seed = 999L,
            sound = sound
        )
        val flyUp = com.example.engine.GameInput(flyX = 0.25f, flyY = -1f)
        repeat(150) {
            engine.step(0.04f, flyUp, 1280f, 720f)
        }
        assertTrue("Player must fly freely above old -220 ceiling (actual y=${engine.player.y})", engine.player.y < -900f)
        assertTrue("Survival distance metric must accumulate", engine.distanceTraveledMeters > 20f)
    }

    @Test
    fun healthPickupHealsAndZeroHpTriggersDeathStatsSummary() {
        val sound = com.example.audio.SoundEngine().apply { configure(false, false, 0f, 0f) }
        val engine = com.example.engine.GameEngine(
            profile = com.example.data.model.PlayerProfile(),
            world = GameCatalog.worldById("green_valley"),
            mode = GameMode.SURVIVAL,
            seed = 1234L,
            sound = sound
        )
        // Test medkit healing
        engine.player.hp = 40
        engine.level.healthPickups.add(
            com.example.engine.HealthPickup(
                id = 888888,
                x = engine.player.x + 12f,
                y = engine.player.y + 12f,
                healAmount = 35
            )
        )
        engine.step(0.02f, com.example.engine.GameInput(), 1280f, 720f)
        assertTrue("Medkit should heal player HP (actual hp=${engine.player.hp})", engine.player.hp >= 75)

        // Move into hazard & drop HP to 0 via enemy contact
        engine.enemiesDefeated = 7
        engine.player.hp = 1
        engine.player.invulnTimer = 0f
        engine.player.shieldTimer = 0f
        engine.level.enemies.add(
            WorldGenerator.createEnemy(777777, com.example.engine.EnemyKind.GROUND_PATROL, engine.player.x, engine.player.y, tier = 0)
        )
        // Let death animation finish (~1.0s)
        repeat(60) {
            engine.step(0.03f, com.example.engine.GameInput(), 1280f, 720f)
        }
        assertTrue("Run must end strictly when HP reaches 0 and death animation finishes", engine.isFinished)
        val summary = engine.matchResult!!
        assertEquals(7, summary.enemiesDefeated)
        assertTrue("Survival time must be recorded", summary.survivalTimeSec > 0f)
    }

    @Test
    fun playerIdentityAndBadgesPropagateToEngineAndRemoteSmoothing() {
        val sound = com.example.audio.SoundEngine().apply { configure(false, false, 0f, 0f) }
        val profile = com.example.data.model.PlayerProfile(
            nickname = "أحمد",
            hasEnteredName = true,
            playerBadgeSymbol = "🦅",
            playerBadgeColorHex = 0xFFFF4D6D
        )
        assertTrue(com.example.data.model.playerBadgeSymbols.size >= 8)
        assertTrue(com.example.data.model.playerBadgeColors.size >= 6)

        val engine = com.example.engine.GameEngine(
            profile = profile,
            world = GameCatalog.worldById("green_valley"),
            mode = GameMode.ADVENTURE_COOP,
            seed = 555L,
            isMultiplayerSession = true,
            sound = sound
        )
        assertEquals("أحمد", engine.player.nickname)
        assertEquals("🦅", engine.player.badgeSymbol)
        assertEquals(0xFFFF4D6D, engine.player.badgeColorHex)

        // Feed a remote friend snapshot, step once to initialize, then move friend and verify smooth interpolation
        val snap1 = com.example.engine.RemotePlayerSnapshot(
            playerId = "friend_1",
            nickname = "سالم",
            heroId = "nova",
            skinId = "default_skin",
            x = 200f,
            y = 400f,
            facing = 1f,
            isFlying = false,
            hp = 90,
            maxHp = 100,
            lives = 1,
            team = 0,
            score = 50,
            badgeSymbol = "🚀",
            badgeColorHex = 0xFF22C55E,
            isHost = true,
            vx = 240f,
            emoteText = "هيا بنا!"
        )
        engine.updateRemotePlayers(listOf(snap1))
        engine.step(0.02f, com.example.engine.GameInput(), 1280f, 720f)
        val initial = engine.remoteSmoothed["friend_1"]!!
        assertEquals("🚀", initial.badgeSymbol)
        assertEquals(0xFF22C55E, initial.badgeColorHex)
        assertTrue(initial.isHost)
        assertEquals("هيا بنا!", initial.remoteEmoteText)

        // Remote moves +100f right; smoothed actor should lerp partway (not jump rigidly to 300f)
        engine.updateRemotePlayers(listOf(snap1.copy(x = 300f)))
        engine.step(0.02f, com.example.engine.GameInput(), 1280f, 720f)
        val moved = engine.remoteSmoothed["friend_1"]!!
        assertTrue("Expected smooth interpolation between 200 and 300, got ${moved.x}", moved.x > 200f && moved.x < 300f)

        // Verify DiscoveredRoom & LanState zero-IP defaults
        val room = com.example.net.DiscoveredRoom(
            hostIp = "192.168.43.1",
            port = com.example.net.LanMultiplayerManager.DEFAULT_TCP_PORT,
            hostName = "سالم",
            hostBadgeSymbol = "🚀",
            hostBadgeColorHex = 0xFF22C55E
        )
        assertEquals("192.168.43.1", room.hostIp)
        assertEquals(24860, room.port)
        assertEquals(8, room.maxPlayers)
    }
}
