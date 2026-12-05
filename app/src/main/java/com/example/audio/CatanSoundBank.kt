package com.example.audio

import com.example.audio.AcousticDsp.NOTE_A3
import com.example.audio.AcousticDsp.NOTE_A4
import com.example.audio.AcousticDsp.NOTE_D3
import com.example.audio.AcousticDsp.NOTE_D4
import com.example.audio.AcousticDsp.NOTE_F3
import com.example.audio.AcousticDsp.NOTE_F4
import com.example.audio.AcousticDsp.SAMPLE_RATE
import com.example.audio.AcousticDsp.addCardstockBrush
import com.example.audio.AcousticDsp.addDullTokenClink
import com.example.audio.AcousticDsp.addMutedHornPulse
import com.example.audio.AcousticDsp.addMutedRosewoodNote
import com.example.audio.AcousticDsp.addMutedWoodTap
import com.example.audio.AcousticDsp.addWoodBlockThud
import com.example.audio.AcousticDsp.addWoodSlide
import com.example.audio.AcousticDsp.finalizeAcousticPcm
import kotlin.random.Random

/**
 * Ultra-subtle muted wooden board-game sound bank for Settlers of Catan
 * (Base Game + Seafarers + Cities & Knights).
 *
 * Every cue is a short, unmistakable physical tabletop gesture—zero piercing metallic chimes,
 * zero busy harp/marimba arpeggios, and gentle volume tailored for relaxed multi-turn play.
 */
internal object CatanSoundBank {

    // =========================================================================
    // TIER 1: SUBTLE TACTILE UI CUES
    // =========================================================================

    /**
     * Ultra-subtle muted wooden button tick (~58 ms buffer, ~30 ms core tap).
     */
    fun synthesizeStoneButtonClick(rng: Random = Random.Default): ShortArray {
        val len = (SAMPLE_RATE * 0.058).toInt()
        val buf = DoubleArray(len)
        val jitter = 0.96 + rng.nextDouble() * 0.08
        buf.addMutedWoodTap(
            startSample = 0,
            bodyHz = 365.0 * jitter,
            decayRate = 128.0,
            contactHz = 1280.0,
            contactMix = 0.24,
            gain = 0.44,
            rng = rng
        )
        return finalizeAcousticPcm(buf, masterGain = 0.42, roomWet = 0.03, highShelfDb = -5.2, warmLowPassAlpha = 0.36)
    }

    /**
     * Gentle two-step muted wooden latch for arming a build/placement mode or confirming a toggle.
     */
    fun synthesizeBronzeLatch(rng: Random = Random.Default): ShortArray {
        val len = (SAMPLE_RATE * 0.092).toInt()
        val buf = DoubleArray(len)
        val jitter = 0.97 + rng.nextDouble() * 0.06
        buf.addMutedWoodTap(
            startSample = 0,
            bodyHz = 310.0 * jitter,
            decayRate = 110.0,
            contactHz = 1150.0,
            contactMix = 0.26,
            gain = 0.48,
            rng = rng
        )
        buf.addMutedWoodTap(
            startSample = (SAMPLE_RATE * 0.032).toInt(),
            bodyHz = 435.0 * jitter,
            decayRate = 100.0,
            contactHz = 1420.0,
            contactMix = 0.22,
            gain = 0.42,
            rng = rng
        )
        return finalizeAcousticPcm(buf, masterGain = 0.46, roomWet = 0.04, highShelfDb = -4.8, warmLowPassAlpha = 0.38)
    }

    /**
     * Soft wooden tile slide for toggling map layers.
     */
    fun synthesizeStoneLayerSlide(rng: Random = Random.Default): ShortArray {
        val len = (SAMPLE_RATE * 0.115).toInt()
        val buf = DoubleArray(len)
        buf.addWoodSlide(startSample = 0, durationSec = 0.072, centerHz = 760.0, gain = 0.38, rng = rng)
        buf.addMutedWoodTap(
            startSample = (SAMPLE_RATE * 0.056).toInt(),
            bodyHz = 290.0,
            decayRate = 92.0,
            contactHz = 1100.0,
            contactMix = 0.28,
            gain = 0.50,
            rng = rng
        )
        return finalizeAcousticPcm(buf, masterGain = 0.48, roomWet = 0.05, highShelfDb = -4.6, warmLowPassAlpha = 0.38)
    }

    /**
     * Cozy cascade of cardboard/wood hex tiles settling into place on board reshuffle.
     */
    fun synthesizeBoardStoneGrind(rng: Random = Random.Default): ShortArray {
        val len = (SAMPLE_RATE * 0.185).toInt()
        val buf = DoubleArray(len)
        buf.addCardstockBrush(startSample = 0, durationSec = 0.095, rising = true, gain = 0.34, rng = rng)
        val offsets = doubleArrayOf(0.025, 0.068, 0.112)
        val pitches = doubleArrayOf(245.0, 295.0, 260.0)
        for (k in offsets.indices) {
            buf.addMutedWoodTap(
                startSample = (SAMPLE_RATE * offsets[k]).toInt(),
                bodyHz = pitches[k],
                decayRate = 78.0,
                contactHz = 1180.0,
                contactMix = 0.28,
                gain = 0.48 + k * 0.06,
                rng = rng
            )
        }
        return finalizeAcousticPcm(buf, masterGain = 0.50, roomWet = 0.06, highShelfDb = -4.5, warmLowPassAlpha = 0.40)
    }

    /**
     * Whisper-soft parchment brush for opening / closing modals.
     */
    fun synthesizeModalSlide(opening: Boolean, rng: Random = Random.Default): ShortArray {
        val len = (SAMPLE_RATE * 0.110).toInt()
        val buf = DoubleArray(len)
        buf.addCardstockBrush(
            startSample = 0,
            durationSec = 0.088,
            rising = opening,
            gain = 0.36,
            withSoftSettle = false,
            rng = rng
        )
        buf.addMutedWoodTap(
            startSample = (SAMPLE_RATE * if (opening) 0.048 else 0.022).toInt(),
            bodyHz = if (opening) 355.0 else 260.0,
            decayRate = 110.0,
            contactHz = 1120.0,
            contactMix = 0.20,
            gain = 0.32,
            rng = rng
        )
        return finalizeAcousticPcm(buf, masterGain = 0.42, roomWet = 0.04, highShelfDb = -5.0, warmLowPassAlpha = 0.36)
    }

    /**
     * Gentle reverse brush + light piece lift for Undo.
     */
    fun synthesizeUndo(rng: Random = Random.Default): ShortArray {
        val len = (SAMPLE_RATE * 0.125).toInt()
        val buf = DoubleArray(len)
        buf.addCardstockBrush(startSample = 0, durationSec = 0.075, rising = false, gain = 0.38, rng = rng)
        buf.addMutedWoodTap(
            startSample = (SAMPLE_RATE * 0.044).toInt(),
            bodyHz = 285.0,
            decayRate = 95.0,
            contactHz = 1150.0,
            contactMix = 0.25,
            gain = 0.48,
            rng = rng
        )
        return finalizeAcousticPcm(buf, masterGain = 0.48, roomWet = 0.04, highShelfDb = -4.6, warmLowPassAlpha = 0.38)
    }

    /**
     * Single gentle falling wooden pass-token tap for End Turn.
     */
    fun synthesizeTurnEnd(rng: Random = Random.Default): ShortArray {
        val len = (SAMPLE_RATE * 0.115).toInt()
        val buf = DoubleArray(len)
        buf.addMutedWoodTap(
            startSample = 0,
            bodyHz = 330.0,
            decayRate = 85.0,
            contactHz = 1220.0,
            contactMix = 0.28,
            gain = 0.56,
            rng = rng
        )
        buf.addWoodBlockThud(
            startSample = (SAMPLE_RATE * 0.036).toInt(),
            startHz = 210.0,
            endHz = 155.0,
            decayRate = 58.0,
            knockHz = 860.0,
            knockMix = 0.20,
            gain = 0.44,
            rng = rng
        )
        return finalizeAcousticPcm(buf, masterGain = 0.48, roomWet = 0.05, highShelfDb = -4.6, warmLowPassAlpha = 0.40)
    }

    /**
     * Ultra-gentle single rising wooden tap after AI turns finish ("your turn to roll").
     */
    fun synthesizeYourTurnCue(rng: Random = Random.Default): ShortArray {
        val len = (SAMPLE_RATE * 0.140).toInt()
        val buf = DoubleArray(len)
        buf.addMutedWoodTap(
            startSample = 0,
            bodyHz = 295.0,
            decayRate = 82.0,
            contactHz = 1180.0,
            contactMix = 0.24,
            gain = 0.48,
            rng = rng
        )
        buf.addMutedWoodTap(
            startSample = (SAMPLE_RATE * 0.048).toInt(),
            bodyHz = 445.0,
            decayRate = 72.0,
            contactHz = 1480.0,
            contactMix = 0.24,
            gain = 0.52,
            rng = rng
        )
        return finalizeAcousticPcm(buf, masterGain = 0.50, roomWet = 0.06, highShelfDb = -4.4, warmLowPassAlpha = 0.42)
    }

    // =========================================================================
    // TIER 2: CORE TABLETOP GAMEPLAY FOLEY
    // =========================================================================

    /**
     * Dry hollow wooden die rattle inside a felt-lined leather cup.
     */
    fun synthesizeDiceBoneTick(rng: Random = Random.Default): ShortArray {
        val len = (SAMPLE_RATE * 0.068).toInt()
        val buf = DoubleArray(len)
        val jitter = 0.88 + rng.nextDouble() * 0.26
        // Subtle leather cup brush right before wooden die knock
        buf.addWoodSlide(
            startSample = 0,
            durationSec = 0.026,
            centerHz = 620.0 * jitter,
            gain = 0.24,
            rng = rng
        )
        buf.addMutedWoodTap(
            startSample = (SAMPLE_RATE * 0.004).toInt(),
            bodyHz = 465.0 * jitter,
            decayRate = 114.0,
            contactHz = 1560.0 * jitter,
            contactMix = 0.44,
            gain = 0.56,
            rng = rng
        )
        buf.addMutedWoodTap(
            startSample = (SAMPLE_RATE * 0.021).toInt(),
            bodyHz = 380.0 * jitter,
            decayRate = 126.0,
            contactHz = 1320.0,
            contactMix = 0.34,
            gain = 0.38,
            rng = rng
        )
        return finalizeAcousticPcm(buf, masterGain = 0.50, roomWet = 0.05, highShelfDb = -4.2, warmLowPassAlpha = 0.43)
    }

    /**
     * Grounded two-die wooden bounce settling onto felt.
     */
    fun synthesizeDiceSettle(rng: Random = Random.Default): ShortArray {
        val len = (SAMPLE_RATE * 0.195).toInt()
        val buf = DoubleArray(len)
        // First die lands
        buf.addWoodBlockThud(
            startSample = 0,
            startHz = 360.0,
            endHz = 240.0,
            decayRate = 62.0,
            knockHz = 1380.0,
            knockMix = 0.36,
            gain = 0.62,
            rng = rng
        )
        // Second die lands & bounces once
        buf.addMutedWoodTap(
            startSample = (SAMPLE_RATE * 0.048).toInt(),
            bodyHz = 415.0,
            decayRate = 82.0,
            contactHz = 1540.0,
            contactMix = 0.38,
            gain = 0.58,
            rng = rng
        )
        buf.addMutedWoodTap(
            startSample = (SAMPLE_RATE * 0.104).toInt(),
            bodyHz = 345.0,
            decayRate = 105.0,
            contactHz = 1320.0,
            contactMix = 0.26,
            gain = 0.34,
            rng = rng
        )
        return finalizeAcousticPcm(buf, masterGain = 0.54, roomWet = 0.06, highShelfDb = -4.2, warmLowPassAlpha = 0.44)
    }

    /**
     * Cardstock deal for Resource Harvest (coinCount <= 2) OR two warm muted token swaps for Trade (coinCount >= 3).
     */
    fun synthesizeBronzeCoins(coinCount: Int = 2, rng: Random = Random.Default): ShortArray {
        return if (coinCount <= 2) {
            // Brief dry cardstock deal off the resource deck
            val len = (SAMPLE_RATE * 0.155).toInt()
            val buf = DoubleArray(len)
            buf.addCardstockBrush(
                startSample = 0,
                durationSec = 0.068,
                rising = true,
                gain = 0.48,
                withSoftSettle = true,
                rng = rng
            )
            buf.addCardstockBrush(
                startSample = (SAMPLE_RATE * 0.058).toInt(),
                durationSec = 0.072,
                rising = true,
                gain = 0.44,
                withSoftSettle = true,
                rng = rng
            )
            finalizeAcousticPcm(buf, masterGain = 0.50, roomWet = 0.05, highShelfDb = -4.6, warmLowPassAlpha = 0.40)
        } else {
            // Trade Completed: crisp dark cardstock exchange + heavy dull iron token clinks on oak
            val len = (SAMPLE_RATE * 0.230).toInt()
            val buf = DoubleArray(len)
            buf.addCardstockBrush(startSample = 0, durationSec = 0.056, rising = true, gain = 0.36, rng = rng)
            buf.addDullTokenClink(startSample = (SAMPLE_RATE * 0.022).toInt(), baseFreqHz = 440.0, decayRate = 24.0, gain = 0.58, rng = rng)
            buf.addMutedWoodTap(startSample = (SAMPLE_RATE * 0.024).toInt(), bodyHz = 275.0, decayRate = 85.0, contactHz = 1080.0, contactMix = 0.24, gain = 0.40, rng = rng)
            buf.addDullTokenClink(startSample = (SAMPLE_RATE * 0.098).toInt(), baseFreqHz = 555.0, decayRate = 22.0, gain = 0.62, rng = rng)
            buf.addWoodBlockThud(startSample = (SAMPLE_RATE * 0.100).toInt(), startHz = 230.0, endHz = 165.0, decayRate = 48.0, knockHz = 860.0, knockMix = 0.22, gain = 0.36, rng = rng)
            finalizeAcousticPcm(buf, masterGain = 0.56, roomWet = 0.07, highShelfDb = -4.6, warmLowPassAlpha = 0.40)
        }
    }

    /**
     * Polite two-tap wooden table knock ("tok-tok") when an AI offers a trade across the table.
     */
    fun synthesizeIncomingTradeKnock(rng: Random = Random.Default): ShortArray {
        val len = (SAMPLE_RATE * 0.205).toInt()
        val buf = DoubleArray(len)
        buf.addWoodBlockThud(
            startSample = 0,
            startHz = 285.0,
            endHz = 215.0,
            decayRate = 58.0,
            knockHz = 1120.0,
            knockMix = 0.32,
            gain = 0.62,
            rng = rng
        )
        buf.addWoodBlockThud(
            startSample = (SAMPLE_RATE * 0.095).toInt(),
            startHz = 305.0,
            endHz = 230.0,
            decayRate = 55.0,
            knockHz = 1180.0,
            knockMix = 0.32,
            gain = 0.66,
            rng = rng
        )
        return finalizeAcousticPcm(buf, masterGain = 0.54, roomWet = 0.06, highShelfDb = -4.4, warmLowPassAlpha = 0.42)
    }

    /**
     * Low, short descending wooden double-knock for Trade Declined / Blocked.
     */
    fun synthesizeTradeRejected(rng: Random = Random.Default): ShortArray {
        val len = (SAMPLE_RATE * 0.170).toInt()
        val buf = DoubleArray(len)
        buf.addWoodBlockThud(
            startSample = 0,
            startHz = 245.0,
            endHz = 185.0,
            decayRate = 52.0,
            knockHz = 880.0,
            knockMix = 0.26,
            gain = 0.58,
            rng = rng
        )
        buf.addWoodBlockThud(
            startSample = (SAMPLE_RATE * 0.072).toInt(),
            startHz = 195.0,
            endHz = 142.0,
            decayRate = 48.0,
            knockHz = 740.0,
            knockMix = 0.24,
            gain = 0.56,
            rng = rng
        )
        return finalizeAcousticPcm(buf, masterGain = 0.52, roomWet = 0.05, highShelfDb = -4.8, warmLowPassAlpha = 0.38)
    }

    /**
     * Dry cardstock peel off the deck and soft set-down on felt (Dev & Progress Cards).
     */
    fun synthesizeDevCardScroll(rng: Random = Random.Default): ShortArray {
        val len = (SAMPLE_RATE * 0.175).toInt()
        val buf = DoubleArray(len)
        buf.addCardstockBrush(
            startSample = 0,
            durationSec = 0.115,
            rising = true,
            gain = 0.58,
            withSoftSettle = true,
            rng = rng
        )
        buf.addMutedWoodTap(
            startSample = (SAMPLE_RATE * 0.098).toInt(),
            bodyHz = 385.0,
            decayRate = 95.0,
            contactHz = 1480.0,
            contactMix = 0.30,
            gain = 0.46,
            rng = rng
        )
        return finalizeAcousticPcm(buf, masterGain = 0.54, roomWet = 0.05, highShelfDb = -4.2, warmLowPassAlpha = 0.44)
    }

    /**
     * Brief hushed fan of 3–4 cardstock slips sliding back to the bank (Rolled 7 Discard).
     */
    fun synthesizeDiscardFan(rng: Random = Random.Default): ShortArray {
        val len = (SAMPLE_RATE * 0.220).toInt()
        val buf = DoubleArray(len)
        val starts = doubleArrayOf(0.0, 0.042, 0.088, 0.132)
        for (k in starts.indices) {
            buf.addCardstockBrush(
                startSample = (SAMPLE_RATE * starts[k]).toInt(),
                durationSec = 0.062,
                rising = false,
                gain = 0.44 - k * 0.04,
                withSoftSettle = k == starts.lastIndex,
                rng = rng
            )
        }
        return finalizeAcousticPcm(buf, masterGain = 0.50, roomWet = 0.05, highShelfDb = -4.6, warmLowPassAlpha = 0.40)
    }

    /**
     * Heavy muted wooden pawn thud on the board (Robber / Pirate placement & Roll 7).
     */
    fun synthesizeRobberSlam(rng: Random = Random.Default): ShortArray {
        val len = (SAMPLE_RATE * 0.245).toInt()
        val buf = DoubleArray(len)
        buf.addWoodBlockThud(
            startSample = 0,
            startHz = 175.0,
            endHz = 82.0,
            decayRate = 19.0,
            knockHz = 760.0,
            knockMix = 0.34,
            gain = 0.86,
            rng = rng
        )
        // Secondary subtle wooden base settle
        buf.addMutedWoodTap(
            startSample = (SAMPLE_RATE * 0.042).toInt(),
            bodyHz = 195.0,
            decayRate = 55.0,
            contactHz = 820.0,
            contactMix = 0.22,
            gain = 0.42,
            rng = rng
        )
        return finalizeAcousticPcm(buf, masterGain = 0.60, roomWet = 0.07, highShelfDb = -5.0, warmLowPassAlpha = 0.38)
    }

    /**
     * Quick downward dry card brush into a dull low wood tap (Resource Stolen from you).
     */
    fun synthesizeStolenBad(rng: Random = Random.Default): ShortArray {
        val len = (SAMPLE_RATE * 0.185).toInt()
        val buf = DoubleArray(len)
        buf.addCardstockBrush(startSample = 0, durationSec = 0.092, rising = false, gain = 0.56, rng = rng)
        buf.addWoodBlockThud(
            startSample = (SAMPLE_RATE * 0.068).toInt(),
            startHz = 190.0,
            endHz = 122.0,
            decayRate = 38.0,
            knockHz = 760.0,
            knockMix = 0.24,
            gain = 0.58,
            rng = rng
        )
        return finalizeAcousticPcm(buf, masterGain = 0.54, roomWet = 0.05, highShelfDb = -4.8, warmLowPassAlpha = 0.38)
    }

    // =========================================================================
    // TIER 3: WEIGHT-MATCHED PIECE PLACEMENT & EXPANSION FOLEY
    // =========================================================================

    /**
     * Single brisk wooden dowel tap on the hex border (Build Road).
     */
    fun synthesizeBuildRoad(rng: Random = Random.Default): ShortArray {
        val len = (SAMPLE_RATE * 0.110).toInt()
        val buf = DoubleArray(len)
        buf.addMutedWoodTap(
            startSample = 0,
            bodyHz = 415.0,
            decayRate = 84.0,
            contactHz = 1550.0,
            contactMix = 0.40,
            gain = 0.72,
            rng = rng
        )
        return finalizeAcousticPcm(buf, masterGain = 0.54, roomWet = 0.05, highShelfDb = -4.2, warmLowPassAlpha = 0.42)
    }

    /**
     * Warm two-beat wooden house placement ("tap-thump" — Build Settlement).
     */
    fun synthesizeBuildSettlement(rng: Random = Random.Default): ShortArray {
        val len = (SAMPLE_RATE * 0.175).toInt()
        val buf = DoubleArray(len)
        buf.addMutedWoodTap(
            startSample = 0,
            bodyHz = 345.0,
            decayRate = 76.0,
            contactHz = 1340.0,
            contactMix = 0.34,
            gain = 0.58,
            rng = rng
        )
        buf.addWoodBlockThud(
            startSample = (SAMPLE_RATE * 0.048).toInt(),
            startHz = 255.0,
            endHz = 185.0,
            decayRate = 42.0,
            knockHz = 1040.0,
            knockMix = 0.30,
            gain = 0.74,
            rng = rng
        )
        return finalizeAcousticPcm(buf, masterGain = 0.56, roomWet = 0.06, highShelfDb = -4.2, warmLowPassAlpha = 0.42)
    }

    /**
     * Weighty stacked-wood & stone double-thud (Build City / City Wall).
     */
    fun synthesizeBuildCity(rng: Random = Random.Default): ShortArray {
        val len = (SAMPLE_RATE * 0.235).toInt()
        val buf = DoubleArray(len)
        // Heavy stone/wood base set down
        buf.addWoodBlockThud(
            startSample = 0,
            startHz = 195.0,
            endHz = 115.0,
            decayRate = 28.0,
            knockHz = 880.0,
            knockMix = 0.30,
            gain = 0.78,
            rng = rng
        )
        // Upper carved wooden turret clack
        buf.addWoodBlockThud(
            startSample = (SAMPLE_RATE * 0.072).toInt(),
            startHz = 280.0,
            endHz = 198.0,
            decayRate = 38.0,
            knockHz = 1180.0,
            knockMix = 0.34,
            gain = 0.68,
            rng = rng
        )
        return finalizeAcousticPcm(buf, masterGain = 0.58, roomWet = 0.07, highShelfDb = -4.4, warmLowPassAlpha = 0.42)
    }

    /**
     * Hollow miniature wooden boat hull knock + whisper-soft water/canvas brush (Seafarers Build Ship).
     */
    fun synthesizeBuildShip(rng: Random = Random.Default): ShortArray {
        val len = (SAMPLE_RATE * 0.210).toInt()
        val buf = DoubleArray(len)
        // Hollow wooden hull knock
        buf.addWoodBlockThud(
            startSample = 0,
            startHz = 310.0,
            endHz = 215.0,
            decayRate = 44.0,
            knockHz = 1020.0,
            knockMix = 0.28,
            gain = 0.68,
            rng = rng
        )
        // Hushed water/sail brush right after hull touches board
        buf.addWoodSlide(
            startSample = (SAMPLE_RATE * 0.036).toInt(),
            durationSec = 0.135,
            centerHz = 640.0,
            gain = 0.44,
            rng = rng
        )
        return finalizeAcousticPcm(buf, masterGain = 0.54, roomWet = 0.07, highShelfDb = -4.6, warmLowPassAlpha = 0.40)
    }

    /**
     * Smooth wooden ship glide across the sea lane into a soft settle tap (Seafarers Move Ship).
     */
    fun synthesizeMoveShip(rng: Random = Random.Default): ShortArray {
        val len = (SAMPLE_RATE * 0.185).toInt()
        val buf = DoubleArray(len)
        buf.addWoodSlide(
            startSample = 0,
            durationSec = 0.115,
            centerHz = 680.0,
            gain = 0.48,
            rng = rng
        )
        buf.addMutedWoodTap(
            startSample = (SAMPLE_RATE * 0.102).toInt(),
            bodyHz = 305.0,
            decayRate = 82.0,
            contactHz = 1120.0,
            contactMix = 0.28,
            gain = 0.54,
            rng = rng
        )
        return finalizeAcousticPcm(buf, masterGain = 0.52, roomWet = 0.06, highShelfDb = -4.6, warmLowPassAlpha = 0.40)
    }

    /**
     * Soft pair of dull brass/wooden coins dropping onto felt (Seafarers Gold Field Payout).
     */
    fun synthesizeGoldCoins(rng: Random = Random.Default): ShortArray {
        val len = (SAMPLE_RATE * 0.200).toInt()
        val buf = DoubleArray(len)
        buf.addDullTokenClink(startSample = 0, baseFreqHz = 560.0, decayRate = 24.0, gain = 0.60, rng = rng)
        buf.addMutedWoodTap(startSample = 0, bodyHz = 290.0, decayRate = 95.0, contactHz = 1100.0, contactMix = 0.22, gain = 0.34, rng = rng)
        buf.addDullTokenClink(startSample = (SAMPLE_RATE * 0.078).toInt(), baseFreqHz = 680.0, decayRate = 20.0, gain = 0.64, rng = rng)
        return finalizeAcousticPcm(buf, masterGain = 0.54, roomWet = 0.06, highShelfDb = -4.4, warmLowPassAlpha = 0.42)
    }

    /**
     * Matte wooden pawn click with faint dull iron ring (Recruit / Move / Promote Knight).
     */
    fun synthesizeKnightAction(rng: Random = Random.Default): ShortArray {
        val len = (SAMPLE_RATE * 0.160).toInt()
        val buf = DoubleArray(len)
        buf.addWoodBlockThud(
            startSample = 0,
            startHz = 270.0,
            endHz = 188.0,
            decayRate = 48.0,
            knockHz = 1150.0,
            knockMix = 0.34,
            gain = 0.66,
            rng = rng
        )
        buf.addDullTokenClink(
            startSample = (SAMPLE_RATE * 0.012).toInt(),
            baseFreqHz = 590.0,
            decayRate = 28.0,
            gain = 0.36,
            rng = rng
        )
        return finalizeAcousticPcm(buf, masterGain = 0.54, roomWet = 0.05, highShelfDb = -4.4, warmLowPassAlpha = 0.42)
    }

    /**
     * Crisp wooden disk flip ("flip-tok") for activating a Cities & Knights knight token.
     */
    fun synthesizeKnightFlip(rng: Random = Random.Default): ShortArray {
        val len = (SAMPLE_RATE * 0.135).toInt()
        val buf = DoubleArray(len)
        buf.addMutedWoodTap(
            startSample = 0,
            bodyHz = 470.0,
            decayRate = 110.0,
            contactHz = 1650.0,
            contactMix = 0.38,
            gain = 0.50,
            rng = rng
        )
        buf.addMutedWoodTap(
            startSample = (SAMPLE_RATE * 0.044).toInt(),
            bodyHz = 365.0,
            decayRate = 82.0,
            contactHz = 1380.0,
            contactMix = 0.32,
            gain = 0.64,
            rng = rng
        )
        return finalizeAcousticPcm(buf, masterGain = 0.54, roomWet = 0.05, highShelfDb = -4.2, warmLowPassAlpha = 0.44)
    }

    /**
     * Stiff cardboard flip-book page turn ("ffft-tap") for Cities & Knights City Improvement upgrades.
     */
    fun synthesizeCityImprovementFlip(rng: Random = Random.Default): ShortArray {
        val len = (SAMPLE_RATE * 0.175).toInt()
        val buf = DoubleArray(len)
        buf.addCardstockBrush(
            startSample = 0,
            durationSec = 0.095,
            rising = true,
            gain = 0.62,
            withSoftSettle = false,
            rng = rng
        )
        buf.addWoodBlockThud(
            startSample = (SAMPLE_RATE * 0.078).toInt(),
            startHz = 290.0,
            endHz = 215.0,
            decayRate = 55.0,
            knockHz = 1280.0,
            knockMix = 0.32,
            gain = 0.60,
            rng = rng
        )
        return finalizeAcousticPcm(buf, masterGain = 0.54, roomWet = 0.06, highShelfDb = -4.2, warmLowPassAlpha = 0.44)
    }

    /**
     * Quiet wooden galley step creak as the Barbarian Fleet advances one notch on the raid track.
     */
    fun synthesizeBarbarianAdvance(rng: Random = Random.Default): ShortArray {
        val len = (SAMPLE_RATE * 0.160).toInt()
        val buf = DoubleArray(len)
        buf.addWoodSlide(startSample = 0, durationSec = 0.085, centerHz = 540.0, gain = 0.46, rng = rng)
        buf.addWoodBlockThud(
            startSample = (SAMPLE_RATE * 0.064).toInt(),
            startHz = 195.0,
            endHz = 140.0,
            decayRate = 48.0,
            knockHz = 780.0,
            knockMix = 0.24,
            gain = 0.54,
            rng = rng
        )
        return finalizeAcousticPcm(buf, masterGain = 0.52, roomWet = 0.06, highShelfDb = -4.8, warmLowPassAlpha = 0.38)
    }

    /**
     * Low, muffled two-pulse frame-drum thump + distant hollow wooden horn (Barbarian Raid).
     */
    fun synthesizeBarbarianHorn(rng: Random = Random.Default): ShortArray {
        val len = (SAMPLE_RATE * 0.420).toInt()
        val buf = DoubleArray(len)
        buf.addWoodBlockThud(
            startSample = 0,
            startHz = 148.0,
            endHz = 78.0,
            decayRate = 18.0,
            knockHz = 640.0,
            knockMix = 0.28,
            gain = 0.78,
            rng = rng
        )
        buf.addWoodBlockThud(
            startSample = (SAMPLE_RATE * 0.145).toInt(),
            startHz = 136.0,
            endHz = 72.0,
            decayRate = 16.0,
            knockHz = 600.0,
            knockMix = 0.26,
            gain = 0.82,
            rng = rng
        )
        buf.addMutedHornPulse(
            startSample = (SAMPLE_RATE * 0.040).toInt(),
            freqHz = NOTE_D3,
            durationSec = 0.34,
            gain = 0.56
        )
        return finalizeAcousticPcm(buf, masterGain = 0.58, roomWet = 0.08, highShelfDb = -5.0, warmLowPassAlpha = 0.36)
    }

    // =========================================================================
    // TIER 4: DARK TABLETOP MILESTONE & VICTORY CUES (DEEP WOOD, HORN & IRON)
    // =========================================================================

    /**
     * Dark gothic match opening: heavy cardstock deal settling onto oak with a solemn low fifth.
     */
    fun synthesizeStartMatch(rng: Random = Random.Default): ShortArray {
        val len = (SAMPLE_RATE * 0.430).toInt()
        val buf = DoubleArray(len)
        buf.addCardstockBrush(startSample = 0, durationSec = 0.095, rising = true, gain = 0.40, rng = rng)
        buf.addWoodBlockThud(
            startSample = (SAMPLE_RATE * 0.068).toInt(),
            startHz = 195.0,
            endHz = 125.0,
            decayRate = 32.0,
            knockHz = 840.0,
            knockMix = 0.28,
            gain = 0.68,
            rng = rng
        )
        buf.addMutedHornPulse(startSample = (SAMPLE_RATE * 0.090).toInt(), freqHz = NOTE_D3, durationSec = 0.31, gain = 0.54)
        buf.addMutedRosewoodNote(startSample = (SAMPLE_RATE * 0.100).toInt(), freqHz = NOTE_D4, decayRate = 11.5, gain = 0.46, rng = rng)
        buf.addMutedRosewoodNote(startSample = (SAMPLE_RATE * 0.210).toInt(), freqHz = NOTE_A3, decayRate = 9.5, gain = 0.52, rng = rng)
        buf.addDullTokenClink(startSample = (SAMPLE_RATE * 0.212).toInt(), baseFreqHz = 440.0, decayRate = 19.0, gain = 0.32, rng = rng)
        return finalizeAcousticPcm(buf, masterGain = 0.58, roomWet = 0.09, highShelfDb = -4.8, warmLowPassAlpha = 0.40)
    }

    /**
     * Heavy obsidian-and-oak plaque set-down with a brooding D-minor rosewood/horn cadence (Major Awards).
     */
    fun synthesizeAwardClaim(rng: Random = Random.Default): ShortArray {
        val len = (SAMPLE_RATE * 0.480).toInt()
        val buf = DoubleArray(len)
        buf.addWoodBlockThud(
            startSample = 0,
            startHz = 185.0,
            endHz = 108.0,
            decayRate = 24.0,
            knockHz = 780.0,
            knockMix = 0.30,
            gain = 0.78,
            rng = rng
        )
        buf.addDullTokenClink(startSample = (SAMPLE_RATE * 0.036).toInt(), baseFreqHz = 440.0, decayRate = 20.0, gain = 0.44, rng = rng)
        buf.addMutedHornPulse(startSample = (SAMPLE_RATE * 0.050).toInt(), freqHz = NOTE_D3, durationSec = 0.39, gain = 0.52)
        buf.addMutedRosewoodNote(startSample = (SAMPLE_RATE * 0.055).toInt(), freqHz = NOTE_D4, decayRate = 10.5, gain = 0.52, rng = rng)
        buf.addMutedRosewoodNote(startSample = (SAMPLE_RATE * 0.145).toInt(), freqHz = NOTE_F4, decayRate = 9.5, gain = 0.54, rng = rng)
        buf.addMutedRosewoodNote(startSample = (SAMPLE_RATE * 0.235).toInt(), freqHz = NOTE_A4, decayRate = 8.0, gain = 0.58, rng = rng)
        return finalizeAcousticPcm(buf, masterGain = 0.58, roomWet = 0.10, highShelfDb = -4.8, warmLowPassAlpha = 0.40)
    }

    /**
     * Solemn gothic low horn, heavy oak drum thud, and minor-to-fifth rosewood cadence for Victory.
     */
    fun synthesizeVictory(rng: Random = Random.Default): ShortArray {
        val len = (SAMPLE_RATE * 0.940).toInt()
        val buf = DoubleArray(len)
        buf.addWoodBlockThud(
            startSample = 0,
            startHz = 170.0,
            endHz = 95.0,
            decayRate = 20.0,
            knockHz = 720.0,
            knockMix = 0.28,
            gain = 0.76,
            rng = rng
        )
        buf.addWoodBlockThud(
            startSample = (SAMPLE_RATE * 0.280).toInt(),
            startHz = 160.0,
            endHz = 92.0,
            decayRate = 20.0,
            knockHz = 700.0,
            knockMix = 0.24,
            gain = 0.62,
            rng = rng
        )
        buf.addMutedHornPulse(startSample = (SAMPLE_RATE * 0.025).toInt(), freqHz = NOTE_D3, durationSec = 0.86, gain = 0.62)
        buf.addMutedHornPulse(startSample = (SAMPLE_RATE * 0.340).toInt(), freqHz = NOTE_A3, durationSec = 0.56, gain = 0.48)
        buf.addMutedRosewoodNote(startSample = (SAMPLE_RATE * 0.045).toInt(), freqHz = NOTE_D4, decayRate = 8.5, gain = 0.52, rng = rng)
        buf.addMutedRosewoodNote(startSample = (SAMPLE_RATE * 0.175).toInt(), freqHz = NOTE_F4, decayRate = 7.8, gain = 0.52, rng = rng)
        buf.addMutedRosewoodNote(startSample = (SAMPLE_RATE * 0.305).toInt(), freqHz = NOTE_A4, decayRate = 6.5, gain = 0.56, rng = rng)
        buf.addMutedRosewoodNote(startSample = (SAMPLE_RATE * 0.440).toInt(), freqHz = NOTE_D4, decayRate = 5.2, gain = 0.58, rng = rng)
        buf.addMutedRosewoodNote(startSample = (SAMPLE_RATE * 0.440).toInt(), freqHz = NOTE_F3, decayRate = 5.5, gain = 0.34, rng = rng)
        buf.addDullTokenClink(startSample = (SAMPLE_RATE * 0.445).toInt(), baseFreqHz = 520.0, decayRate = 13.0, gain = 0.36, rng = rng)
        return finalizeAcousticPcm(buf, masterGain = 0.58, roomWet = 0.11, highShelfDb = -4.6, warmLowPassAlpha = 0.40)
    }
}
