package com.example

import com.example.audio.SoundSynthesizer
import com.example.model.CommodityType
import com.example.model.ResourceType
import com.example.model.TerrainType
import com.example.ui.components.classicCommodityCardBrush
import com.example.ui.components.classicGoldBannerBrush
import com.example.ui.components.classicLakeBannerBrush
import com.example.ui.components.classicResourceCardBrush
import com.example.ui.components.classicTerrainGradientColors
import com.example.ui.components.gothicTerrainAccent
import com.example.ui.theme.BronzeHairlineBright
import com.example.ui.theme.ObsidianMatteDeep
import com.example.ui.theme.ObsidianMattePanel
import com.example.ui.theme.ObsidianMatteSelected
import com.example.ui.theme.Rose600
import com.example.ui.theme.Slate100
import com.example.ui.theme.TableOakTrim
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
    fun viewModel_volumeSliderScalesMasterGainAndSyncsMuteState() {
        val vm = GameViewModel()
        vm.setSoundVolume(0.6f)
        assertEquals(0.6f, vm.state.value.soundVolume, 0.0001f)
        assertEquals(0.6f, SoundSynthesizer.masterVolume, 0.0001f)
        assertTrue(vm.state.value.soundEnabled)
        assertTrue(SoundSynthesizer.effectiveMasterGain() in 0.40f..0.55f)

        // Sliding to 0 mutes audio cleanly
        vm.setSoundVolume(0f)
        assertFalse(vm.state.value.soundEnabled)
        assertFalse(SoundSynthesizer.soundEnabled)
        assertEquals(0f, SoundSynthesizer.effectiveMasterGain(), 0.0001f)

        // Tapping unmute restores previous non-zero volume (0.6f)
        vm.toggleSound()
        assertTrue(vm.state.value.soundEnabled)
        assertEquals(0.6f, vm.state.value.soundVolume, 0.0001f)
        assertEquals(0.6f, SoundSynthesizer.masterVolume, 0.0001f)

        // Reset to full volume so subsequent tests start cleanly
        vm.setSoundVolume(1.0f)
        assertEquals(1.0f, SoundSynthesizer.effectiveMasterGain(), 0.0001f)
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

        // Candlelit Tavern Catan bronze chrome & warm smoked-walnut selection surfaces (no blood-crimson modal frames)
        assertTrue(
            "BronzeHairlineBright should be warm antique bronze (green > blue * 1.4)",
            BronzeHairlineBright.red > BronzeHairlineBright.green && BronzeHairlineBright.green > BronzeHairlineBright.blue * 1.4f
        )
        assertTrue(
            "TableOakTrim should be aged tavern bronze (green > blue * 1.5)",
            TableOakTrim.red > TableOakTrim.green && TableOakTrim.green > TableOakTrim.blue * 1.5f
        )
        assertTrue(
            "ObsidianMatteSelected should stay dark smoked walnut (green >= blue)",
            ObsidianMatteSelected.green >= ObsidianMatteSelected.blue
        )
    }

    @Test
    fun classicCatanArtworkMappings_coverAllResourcesCommoditiesAndExpansionTerrains() {
        fun luma(c: androidx.compose.ui.graphics.Color): Float =
            0.2126f * c.red + 0.7152f * c.green + 0.0722f * c.blue

        val gradients = TerrainType.entries.map { terrain ->
            val colors = classicTerrainGradientColors(terrain)
            assertEquals("$terrain must provide 3 classic gradient stops", 3, colors.size)
            assertTrue("$terrain gradient stops must be opaque", colors.all { it.alpha == 1f })
            val midLuma = luma(colors[1])
            assertTrue(
                "$terrain midtone ($midLuma) must stay in low-glare Candlelit Tavern twilight range (< 0.36)",
                midLuma < 0.36f
            )
            colors
        }
        assertEquals(
            "All 9 classic + expansion terrains must have distinct color palettes",
            TerrainType.entries.size,
            gradients.toSet().size
        )

        // Ensure Dusk Moss-Olive Pasture stays clearly brighter & warmer than Deep Pine Forest
        val forestMid = classicTerrainGradientColors(TerrainType.FOREST)[1]
        val pastureMid = classicTerrainGradientColors(TerrainType.PASTURE)[1]
        val forestLuma = luma(forestMid)
        val pastureLuma = luma(pastureMid)
        assertTrue(
            "Pasture ($pastureLuma) must remain visibly brighter than Forest ($forestLuma) for instant readability",
            pastureLuma > forestLuma + 0.08f
        )
        assertTrue(
            "Pasture should carry warmer olive-meadow tones than cool pine Forest",
            pastureMid.red > forestMid.red + 0.08f
        )

        ResourceType.entries.forEach { res ->
            assertNotNull("$res must provide a classic card brush", classicResourceCardBrush(res))
        }
        CommodityType.entries.forEach { comm ->
            assertNotNull("$comm must provide a classic card brush", classicCommodityCardBrush(comm))
        }
        assertNotNull(classicGoldBannerBrush())
        assertNotNull(classicLakeBannerBrush())

        assertTrue("Classic Catan hero banner resource must exist", R.drawable.img_menu_hero_banner != 0)
        assertTrue("Classic Catan app icon resource must exist", R.drawable.img_catan_app_icon != 0)
        assertTrue("Painted Forest hex drawable must exist", R.drawable.img_hex_forest != 0)
        assertTrue("Painted Hills hex drawable must exist", R.drawable.img_hex_hills != 0)
        assertTrue("Painted Pasture hex drawable must exist", R.drawable.img_hex_pasture != 0)
        assertTrue("Painted Fields hex drawable must exist", R.drawable.img_hex_fields != 0)
        assertTrue("Painted Mountains hex drawable must exist", R.drawable.img_hex_mountains != 0)

        TerrainType.entries.forEach { terrain ->
            assertTrue("Every terrain must have an opaque accent color", gothicTerrainAccent(terrain).alpha == 1f)
        }
    }
}
