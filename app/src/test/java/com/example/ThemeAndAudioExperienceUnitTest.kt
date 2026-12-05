package com.example

import com.example.audio.SoundSynthesizer
import com.example.model.CommodityType
import com.example.model.ResourceType
import com.example.model.TerrainType
import com.example.ui.components.gothicCommodityArtDrawable
import com.example.ui.components.gothicFogArtDrawable
import com.example.ui.components.gothicResourceArtDrawable
import com.example.ui.components.gothicTerrainAccent
import com.example.ui.components.gothicTerrainArtDrawable
import com.example.ui.theme.ObsidianMatteDeep
import com.example.ui.theme.ObsidianMattePanel
import com.example.ui.theme.Rose600
import com.example.ui.theme.Slate100
import com.example.viewmodel.GameViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.random.Random

class ThemeAndAudioExperienceUnitTest {

    @Test
    fun viewModel_oneTapToggleSoundSyncsWithSfxOnlySynthesizer() {
        val vm = GameViewModel()

        // Default SFX-only state is enabled with no audio mixer modal open
        assertTrue(vm.state.value.soundEnabled)
        assertNull(vm.state.value.activeModal)

        // One-tap mute turns off SFX immediately without opening any modal
        vm.toggleSound()
        assertFalse(vm.state.value.soundEnabled)
        assertFalse(SoundSynthesizer.soundEnabled)
        assertNull(vm.state.value.activeModal)

        // Second tap re-enables SFX immediately
        vm.toggleSound()
        assertTrue(vm.state.value.soundEnabled)
        assertTrue(SoundSynthesizer.soundEnabled)
        assertNull(vm.state.value.activeModal)
    }

    @Test
    fun gothicDarkenedSfxCues_stayBoundedAndClickFree() {
        val cues = listOf(
            "tradeComplete" to SoundSynthesizer.synthesizeBronzeCoins(coinCount = 3, rng = Random(821)),
            "startMatch" to SoundSynthesizer.synthesizeStartMatch(rng = Random(877)),
            "awardClaim" to SoundSynthesizer.synthesizeAwardClaim(rng = Random(919)),
            "victory" to SoundSynthesizer.synthesizeVictory(rng = Random(929))
        )

        for ((name, pcm) in cues) {
            assertTrue("$name buffer should be non-empty", pcm.size > 4000)
            assertEquals("$name must start at zero", 0.toShort(), pcm.first())
            assertEquals("$name must end at zero", 0.toShort(), pcm.last())

            var peak = 0
            for (s in pcm) {
                val mag = abs(s.toInt())
                if (mag > peak) peak = mag
            }
            assertTrue("$name peak ($peak) should be clearly audible and unclipped", peak in 2500..32699)

            var tailMax = 0
            for (i in (pcm.size - 8).coerceAtLeast(0) until pcm.size) {
                val mag = abs(pcm[i].toInt())
                if (mag > tailMax) tailMax = mag
            }
            assertTrue("$name tail ($tailMax) should settle cleanly near zero", tailMax <= 150)
        }
    }

    @Test
    fun gothicDarkFantasyPalette_maintainsDarkObsidianSurfacesAndHighContrastInk() {
        val deepLuma = 0.2126f * ObsidianMatteDeep.red + 0.7152f * ObsidianMatteDeep.green + 0.0722f * ObsidianMatteDeep.blue
        val panelLuma = 0.2126f * ObsidianMattePanel.red + 0.7152f * ObsidianMattePanel.green + 0.0722f * ObsidianMattePanel.blue
        val inkLuma = 0.2126f * Slate100.red + 0.7152f * Slate100.green + 0.0722f * Slate100.blue

        assertTrue("ObsidianMatteDeep should be very dark (luma=$deepLuma)", deepLuma < 0.08f)
        assertTrue("ObsidianMattePanel should be dark obsidian (luma=$panelLuma)", panelLuma < 0.14f)
        assertTrue("Bone-ivory Slate100 ink should have strong contrast on obsidian (luma=$inkLuma)", inkLuma > 0.78f)
        assertTrue("Blood-crimson Rose600 should be red-dominant", Rose600.red > Rose600.green * 2.5f && Rose600.red > Rose600.blue * 2.0f)
    }

    @Test
    fun gothicArtworkMappings_coverAllResourcesCommoditiesAndExpansionTerrains() {
        val resourceDrawables = ResourceType.entries.map { gothicResourceArtDrawable(it) }
        assertEquals("All 5 resources should map to distinct gothic oil paintings", 5, resourceDrawables.toSet().size)
        assertTrue("All resource drawable IDs must be non-zero", resourceDrawables.all { it != 0 })

        val commodityDrawables = CommodityType.entries.map { gothicCommodityArtDrawable(it) }
        assertEquals("All 3 commodities should map to distinct gothic oil paintings", 3, commodityDrawables.toSet().size)
        assertTrue("All commodity drawable IDs must be non-zero", commodityDrawables.all { it != 0 })
        assertTrue("Commodity paintings should be distinct from resource paintings", commodityDrawables.none { it in resourceDrawables })

        val paintedTerrains = listOf(
            TerrainType.FOREST,
            TerrainType.HILLS,
            TerrainType.PASTURE,
            TerrainType.FIELDS,
            TerrainType.MOUNTAINS,
            TerrainType.DESERT,
            TerrainType.GOLD,
            TerrainType.LAKE
        )
        val terrainDrawables = paintedTerrains.map { terrain ->
            val resId = gothicTerrainArtDrawable(terrain)
            assertNotNull("$terrain must map to a gothic oil painting", resId)
            resId!!
        }
        assertEquals("All 8 classic + expansion terrains should map to distinct gothic oil paintings", 8, terrainDrawables.toSet().size)
        assertEquals(gothicResourceArtDrawable(ResourceType.LUMBER), gothicTerrainArtDrawable(TerrainType.FOREST))
        assertEquals(gothicResourceArtDrawable(ResourceType.BRICK), gothicTerrainArtDrawable(TerrainType.HILLS))
        assertEquals(gothicResourceArtDrawable(ResourceType.WOOL), gothicTerrainArtDrawable(TerrainType.PASTURE))
        assertEquals(gothicResourceArtDrawable(ResourceType.GRAIN), gothicTerrainArtDrawable(TerrainType.FIELDS))
        assertEquals(gothicResourceArtDrawable(ResourceType.ORE), gothicTerrainArtDrawable(TerrainType.MOUNTAINS))

        val fogDrawable = gothicFogArtDrawable()
        assertTrue("Fog painting must be non-zero and distinct", fogDrawable != 0 && fogDrawable !in terrainDrawables)
        assertNull(gothicTerrainArtDrawable(TerrainType.SEA))

        TerrainType.entries.forEach { terrain ->
            assertTrue("Every terrain must have an opaque gothic accent color", gothicTerrainAccent(terrain).alpha == 1f)
        }
    }
}
