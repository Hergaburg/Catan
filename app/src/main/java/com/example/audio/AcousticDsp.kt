package com.example.audio

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tanh
import kotlin.random.Random

/**
 * Muted wooden tabletop DSP primitives (44.1 kHz) crafted for a warm, calm physical board-game feel.
 *
 * Design principles:
 * - Warm low-mid wood, felt, cardstock, and matte token resonance (120 Hz – 2.4 kHz core energy).
 * - Gentle high-frequency roll-off in mastering so phone speakers never sound harsh, tinny, or shrill.
 * - Dry, cozy tabletop early reflections instead of long bright reverbs.
 */
internal object AcousticDsp {

    const val SAMPLE_RATE = 44100

    // Deep rosewood & hollow wood-horn pitches (used sparingly for milestones & victory)
    const val NOTE_D3 = 146.83
    const val NOTE_F3 = 174.61
    const val NOTE_G3 = 196.00
    const val NOTE_A3 = 220.00
    const val NOTE_D4 = 293.66
    const val NOTE_E4 = 329.63
    const val NOTE_F4 = 349.23
    const val NOTE_FS4 = 369.99
    const val NOTE_G4 = 392.00
    const val NOTE_A4 = 440.00
    const val NOTE_D5 = 587.33

    class BiquadBandPass(centerHz: Double, q: Double) {
        private val b0: Double
        private val b2: Double
        private val a1: Double
        private val a2: Double
        private var x1 = 0.0
        private var x2 = 0.0
        private var y1 = 0.0
        private var y2 = 0.0

        init {
            val w0 = 2.0 * PI * centerHz.coerceIn(30.0, SAMPLE_RATE * 0.44) / SAMPLE_RATE
            val alpha = sin(w0) / (2.0 * q.coerceAtLeast(0.25))
            val cosW0 = cos(w0)
            val a0 = 1.0 + alpha
            b0 = alpha / a0
            b2 = -alpha / a0
            a1 = (-2.0 * cosW0) / a0
            a2 = (1.0 - alpha) / a0
        }

        fun process(input: Double): Double {
            val out = b0 * input + b2 * x2 - a1 * y1 - a2 * y2
            x2 = x1
            x1 = input
            y2 = y1
            y1 = out
            return out
        }
    }

    class BiquadHighShelf(freqHz: Double, gainDb: Double, slope: Double = 0.85) {
        private val b0: Double
        private val b1: Double
        private val b2: Double
        private val a1: Double
        private val a2: Double
        private var x1 = 0.0
        private var x2 = 0.0
        private var y1 = 0.0
        private var y2 = 0.0

        init {
            val a = 10.0.pow(gainDb / 40.0)
            val w0 = 2.0 * PI * freqHz.coerceIn(200.0, SAMPLE_RATE * 0.42) / SAMPLE_RATE
            val cosW0 = cos(w0)
            val sinW0 = sin(w0)
            val alpha = sinW0 / 2.0 * sqrt((a + 1.0 / a) * (1.0 / slope - 1.0) + 2.0)
            val twoSqrtAAlpha = 2.0 * sqrt(a) * alpha

            val a0 = (a + 1.0) - (a - 1.0) * cosW0 + twoSqrtAAlpha
            b0 = (a * ((a + 1.0) + (a - 1.0) * cosW0 + twoSqrtAAlpha)) / a0
            b1 = (-2.0 * a * ((a - 1.0) + (a + 1.0) * cosW0)) / a0
            b2 = (a * ((a + 1.0) + (a - 1.0) * cosW0 - twoSqrtAAlpha)) / a0
            a1 = (2.0 * ((a - 1.0) - (a + 1.0) * cosW0)) / a0
            a2 = ((a + 1.0) - (a - 1.0) * cosW0 - twoSqrtAAlpha) / a0
        }

        fun process(input: Double): Double {
            val out = b0 * input + b1 * x1 + b2 * x2 - a1 * y1 - a2 * y2
            x2 = x1
            x1 = input
            y2 = y1
            y1 = out
            return out
        }
    }

    /**
     * Warm, muted hardwood tabletop piece tap (hollow walnut/maple body + cushioned contact knock).
     * Intentionally rolls off upper harshness so repeated taps stay pleasant and tactile.
     */
    fun DoubleArray.addMutedWoodTap(
        startSample: Int,
        bodyHz: Double,
        decayRate: Double = 78.0,
        contactHz: Double = 1450.0,
        contactMix: Double = 0.34,
        gain: Double,
        rng: Random
    ) {
        if (startSample >= size) return
        val contactFilter = BiquadBandPass(contactHz.coerceIn(400.0, 2600.0), 1.45)
        val maxLen = size - startSample
        val attackSamples = (0.0012 * SAMPLE_RATE).coerceAtLeast(1.0)
        var phase1 = 0.0
        var phase2 = 0.0

        for (i in 0 until maxLen) {
            val t = i.toDouble() / SAMPLE_RATE
            val bodyEnv = exp(-t * decayRate)
            if (bodyEnv < 0.0005) break

            val pitchSlide = 1.0 + 0.11 * exp(-t * 240.0)
            val f1 = bodyHz * pitchSlide
            phase1 += 2.0 * PI * f1 / SAMPLE_RATE
            phase2 += 2.0 * PI * (f1 * 2.18) / SAMPLE_RATE

            val mode1 = sin(phase1) * bodyEnv
            val mode2 = sin(phase2) * exp(-t * decayRate * 2.05) * 0.24
            val noise = rng.nextDouble() * 2.0 - 1.0
            val contact = contactFilter.process(noise) * exp(-t * (decayRate * 3.4)) * contactMix
            val attack = (i / attackSamples).coerceAtMost(1.0)

            this[startSample + i] += (mode1 * 0.80 + mode2 + contact) * attack * gain
        }
    }

    /**
     * Weighted wooden block / stone-base thud (for Settlements, Cities, Robber, and Plaques).
     */
    fun DoubleArray.addWoodBlockThud(
        startSample: Int,
        startHz: Double,
        endHz: Double,
        decayRate: Double = 32.0,
        knockHz: Double = 980.0,
        knockMix: Double = 0.30,
        gain: Double,
        rng: Random
    ) {
        if (startSample >= size) return
        val knockFilter = BiquadBandPass(knockHz.coerceIn(300.0, 2200.0), 1.5)
        val maxLen = size - startSample
        val attackSamples = (0.0014 * SAMPLE_RATE).coerceAtLeast(1.0)
        var phase = 0.0
        var phase2 = 0.0

        for (i in 0 until maxLen) {
            val t = i.toDouble() / SAMPLE_RATE
            val env = exp(-t * decayRate)
            if (env < 0.0005) break

            val f = endHz + (startHz - endHz) * exp(-t * 55.0)
            phase += 2.0 * PI * f / SAMPLE_RATE
            phase2 += 2.0 * PI * (f * 1.62) / SAMPLE_RATE

            val body = sin(phase) * env + 0.22 * sin(phase2) * exp(-t * decayRate * 2.1)
            val knock = knockFilter.process(rng.nextDouble() * 2.0 - 1.0) * exp(-t * 210.0) * knockMix
            val attack = (i / attackSamples).coerceAtMost(1.0)

            this[startSample + i] += (body * 0.86 + knock) * attack * gain
        }
    }

    /**
     * Dry cardstock / parchment brush over a felt tabletop (for resource deals, cards, modals, and discards).
     */
    fun DoubleArray.addCardstockBrush(
        startSample: Int,
        durationSec: Double,
        rising: Boolean,
        gain: Double,
        withSoftSettle: Boolean = false,
        rng: Random
    ) {
        if (startSample >= size) return
        val samples = (durationSec * SAMPLE_RATE).toInt().coerceAtMost(size - startSample)
        if (samples <= 0) return

        val lowFiber = BiquadBandPass(if (rising) 980.0 else 780.0, 1.25)
        val midFiber = BiquadBandPass(if (rising) 1950.0 else 1550.0, 1.55)

        for (i in 0 until samples) {
            val u = i.toDouble() / samples
            val env = sin(PI * u).pow(1.25)
            val n = rng.nextDouble() * 2.0 - 1.0
            val tilt = if (rising) (0.30 + 0.70 * u) else (1.0 - 0.65 * u)
            val paper = lowFiber.process(n) * (1.0 - tilt * 0.35) + midFiber.process(n) * tilt * 0.72
            this[startSample + i] += paper * env * gain
        }

        if (withSoftSettle) {
            val tapAt = startSample + (samples * 0.66).toInt()
            addMutedWoodTap(
                startSample = tapAt,
                bodyHz = 340.0,
                decayRate = 115.0,
                contactHz = 1350.0,
                contactMix = 0.42,
                gain = gain * 0.65,
                rng = rng
            )
        }
    }

    /**
     * Smooth wooden piece sliding across cardboard hexes (for moving Ships, Knights, and board tiles).
     */
    fun DoubleArray.addWoodSlide(
        startSample: Int,
        durationSec: Double,
        centerHz: Double = 820.0,
        gain: Double,
        rng: Random
    ) {
        if (startSample >= size) return
        val samples = (durationSec * SAMPLE_RATE).toInt().coerceAtMost(size - startSample)
        if (samples <= 0) return

        val frictionLow = BiquadBandPass(centerHz * 0.65, 1.35)
        val frictionMid = BiquadBandPass(centerHz * 1.45, 1.75)

        for (i in 0 until samples) {
            val u = i.toDouble() / samples
            val env = sin(PI * u).pow(1.1)
            val n = rng.nextDouble() * 2.0 - 1.0
            val rub = frictionLow.process(n) * 0.75 + frictionMid.process(n) * 0.45
            this[startSample + i] += rub * env * gain
        }
    }

    /**
     * Warm, dull matte brass / wooden token clink (no shrill 5 kHz metallic ping).
     * Used for trades, gold field drops, and subtle iron-ring knight accents.
     */
    fun DoubleArray.addDullTokenClink(
        startSample: Int,
        baseFreqHz: Double,
        decayRate: Double = 22.0,
        gain: Double,
        rng: Random
    ) {
        if (startSample >= size) return
        val ratios = doubleArrayOf(1.0, 2.02, 2.86)
        val amps = doubleArrayOf(0.72, 0.28, 0.12)
        val tapFilter = BiquadBandPass((baseFreqHz * 2.4).coerceIn(1100.0, 2400.0), 1.9)
        val maxLen = size - startSample
        val attackSamples = (0.0010 * SAMPLE_RATE).coerceAtLeast(1.0)

        for (i in 0 until maxLen) {
            val t = i.toDouble() / SAMPLE_RATE
            val mainEnv = exp(-t * decayRate)
            if (mainEnv < 0.0005) break

            var sum = 0.0
            for (m in ratios.indices) {
                val f = baseFreqHz * ratios[m]
                if (f >= 2900.0) continue
                val mEnv = exp(-t * decayRate * (1.0 + 0.65 * m))
                sum += amps[m] * mEnv * sin(2.0 * PI * f * t)
            }
            val contact = tapFilter.process(rng.nextDouble() * 2.0 - 1.0) * exp(-t * 280.0) * 0.24
            val attack = (i / attackSamples).coerceAtMost(1.0)

            this[startSample + i] += (sum + contact) * attack * gain
        }
    }

    /**
     * Soft, warm damped rosewood bar note (mellow fundamental + gentle 4th partial, soft felt mallet).
     * Reserved strictly for rare milestones (Trophies / Victory) so routine play stays pure foley.
     */
    fun DoubleArray.addMutedRosewoodNote(
        startSample: Int,
        freqHz: Double,
        decayRate: Double = 9.5,
        gain: Double,
        rng: Random
    ) {
        if (startSample >= size) return
        val malletFilter = BiquadBandPass((freqHz * 3.2).coerceIn(900.0, 2100.0), 1.6)
        val maxLen = size - startSample
        val attackSamples = (0.0022 * SAMPLE_RATE).coerceAtLeast(1.0)

        for (i in 0 until maxLen) {
            val t = i.toDouble() / SAMPLE_RATE
            val env1 = exp(-t * decayRate)
            if (env1 < 0.0005) break

            val w = 2.0 * PI * freqHz * t
            val fund = sin(w) * env1
            val warm2 = sin(2.0 * w) * exp(-t * decayRate * 2.5) * 0.12
            val bar4 = sin(4.0 * w) * exp(-t * decayRate * 4.2) * 0.14
            val mallet = malletFilter.process(rng.nextDouble() * 2.0 - 1.0) * exp(-t * 210.0) * 0.18
            val attack = (i / attackSamples).coerceAtMost(1.0)

            this[startSample + i] += (fund * 0.88 + warm2 + bar4 + mallet) * attack * gain
        }
    }

    /**
     * Low mellow hollow wooden horn pulse (for Cities & Knights Barbarian Raid — warm, never harsh).
     */
    fun DoubleArray.addMutedHornPulse(
        startSample: Int,
        freqHz: Double,
        durationSec: Double,
        gain: Double
    ) {
        if (startSample >= size) return
        val samples = (durationSec * SAMPLE_RATE).toInt().coerceAtMost(size - startSample)
        if (samples <= 0) return

        val attackSec = (durationSec * 0.22).coerceIn(0.024, 0.075)
        val releaseSec = (durationSec * 0.42).coerceIn(0.065, 0.22)
        var phase = 0.0

        for (i in 0 until samples) {
            val t = i.toDouble() / SAMPLE_RATE
            val rem = (samples - i).toDouble() / SAMPLE_RATE
            val attackEnv = (t / attackSec).coerceIn(0.0, 1.0)
            val releaseEnv = (rem / releaseSec).coerceIn(0.0, 1.0)
            val env = attackEnv * releaseEnv * releaseEnv * exp(-t * 1.6)

            phase += 2.0 * PI * freqHz / SAMPLE_RATE
            // Soft hollow wooden horn timbre (only first 4 warm harmonics)
            val h1 = sin(phase)
            val h2 = sin(phase * 2.0) * 0.36
            val h3 = sin(phase * 3.0) * 0.16
            val h4 = sin(phase * 4.0) * 0.06
            this[startSample + i] += (h1 + h2 + h3 + h4) * 0.52 * env * gain
        }
    }

    /**
     * Very short, dry wooden tabletop early reflections (cozy table feel without echoey wash).
     */
    fun applyTabletopRoomReverb(buffer: DoubleArray, wetMix: Double) {
        if (wetMix <= 0.001 || buffer.size < 500) return
        val tapMs = doubleArrayOf(7.4, 13.8, 22.1, 33.6)
        val tapGains = doubleArrayOf(0.38, -0.26, 0.17, -0.10)
        val tapOffsets = IntArray(tapMs.size) { ((tapMs[it] / 1000.0) * SAMPLE_RATE).toInt() }

        val wet = DoubleArray(buffer.size)
        for (tIdx in tapOffsets.indices) {
            val offset = tapOffsets[tIdx]
            val g = tapGains[tIdx]
            if (offset >= buffer.size) continue
            for (i in offset until buffer.size) {
                wet[i] += buffer[i - offset] * g
            }
        }

        // Warm wood absorption on wet tail (~2.4 kHz 1-pole low-pass)
        var lp = 0.0
        val alpha = 0.28
        for (i in buffer.indices) {
            lp += alpha * (wet[i] - lp)
            buffer[i] += lp * wetMix
        }
    }

    /**
     * DC-blocks, applies warm wooden high-frequency roll-off & gentle 1-pole smoothing,
     * soft-limits cleanly via tanh, and adds click-free fade edges.
     */
    fun finalizeAcousticPcm(
        buffer: DoubleArray,
        masterGain: Double = 0.56,
        roomWet: Double = 0.07,
        highShelfDb: Double = -4.2,
        warmLowPassAlpha: Double = 0.42
    ): ShortArray {
        applyTabletopRoomReverb(buffer, wetMix = roomWet)

        var mean = 0.0
        for (s in buffer) mean += s
        mean /= buffer.size.coerceAtLeast(1)

        val shelf = if (highShelfDb != 0.0) BiquadHighShelf(2100.0, highShelfDb) else null
        val out = ShortArray(buffer.size)
        val fadeIn = (0.0015 * SAMPLE_RATE).toInt().coerceIn(1, (buffer.size / 8).coerceAtLeast(1))
        val fadeOut = (0.018 * SAMPLE_RATE).toInt().coerceIn(1, (buffer.size / 3).coerceAtLeast(1))
        var lpState = 0.0

        for (i in buffer.indices) {
            var sample = buffer[i] - mean
            if (shelf != null) {
                sample = shelf.process(sample)
            }
            if (warmLowPassAlpha < 0.99) {
                lpState += warmLowPassAlpha * (sample - lpState)
                sample = lpState
            }
            var env = 1.0
            if (i < fadeIn) {
                val u = i.toDouble() / fadeIn
                env *= 0.5 * (1.0 - cos(PI * u))
            }
            val rem = buffer.size - 1 - i
            if (rem < fadeOut) {
                val u = rem.toDouble() / fadeOut
                env *= 0.5 * (1.0 - cos(PI * u))
            }

            val shaped = tanh(sample * masterGain) * env
            out[i] = (shaped * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
        if (out.isNotEmpty()) {
            out[0] = 0
            out[out.lastIndex] = 0
        }
        return out
    }
}
