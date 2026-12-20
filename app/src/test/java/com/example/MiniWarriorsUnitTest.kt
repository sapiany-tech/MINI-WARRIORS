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
}
