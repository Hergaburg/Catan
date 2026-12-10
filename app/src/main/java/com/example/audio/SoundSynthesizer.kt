package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.tanh
import kotlin.random.Random

/**
 * Thermal-friendly muted tabletop SFX-only audio engine for Catan.
 *
 * Features:
 * 1. **Zero Idle CPU & Immediate Audio Sleep**: Event-driven `AudioTrack.MODE_STREAM` mixer that
 *    blocks at 0% CPU when silent (`pendingVoices.take()`) and pauses/flushes the audio hardware
 *    after a Bluetooth-safe silent drain tail.
 * 2. **Dark Tabletop Foley**: Pre-bakes muted hardwood, stone, iron, cardstock, felt-dice, and
 *    expansion foley on a background thread so playback triggers with zero DSP stutter.
 * 3. **Calm Pacing Controls**: Per-cue cooldown gates prevent rapid chatter/stacking, and
 *    per-voice gain scaling lets routine AI moves play at a hushed background volume (0.40x)
 *    while human moves and key table events remain crisp and clear.
 */
object SoundSynthesizer {

    internal const val SAMPLE_RATE = AcousticDsp.SAMPLE_RATE

    /** ~11.6 ms mix slice (512 samples) balancing crisp responsiveness with low JNI overhead. */
    private const val MIX_FRAME_SAMPLES = 512
    private const val MAX_ACTIVE_VOICES = 12
    /** ~23 ms of leading silence when waking AudioTrack so Bluetooth A2DP/DAC opens click-free. */
    private const val WAKE_SILENCE_FRAMES = 2
    /**
     * ~2.0 s silent idle hold after the last voice completes before pausing AudioTrack.
     * Prevents premature stop()+flush() truncation and repeated Bluetooth A2DP suspend/resume
     * crackles between tabletop SFX while still sleeping at 0% CPU during quiet turns.
     */
    private const val IDLE_HOLD_FRAMES = 172
    /** Short ~46 ms silent drain after an intentional mute/background fade-out. */
    private const val STOP_FADE_DRAIN_FRAMES = 4
    private const val LIMITER_KNEE = 22000.0
    internal const val HUSHED_AI_GAIN = 0.40f

    @Volatile
    private var _soundEnabled: Boolean = true

    @Volatile
    private var _masterVolume: Float = 1.0f

    @Volatile
    private var appBackgrounded: Boolean = false

    @Volatile
    private var audioHardwareUnavailable: Boolean = false

    private val stopRequested = AtomicBoolean(false)

    var soundEnabled: Boolean
        get() = _soundEnabled
        set(value) {
            _soundEnabled = value
            if (!value) {
                stopRequested.set(true)
                pendingVoices.clear()
            } else {
                stopRequested.set(false)
            }
        }

    var masterVolume: Float
        get() = _masterVolume
        set(value) {
            _masterVolume = value.coerceIn(0f, 1f)
        }

    internal fun effectiveMasterGain(): Float {
        if (!_soundEnabled) return 0f
        val v = _masterVolume.coerceIn(0f, 1f)
        if (v <= 0.001f) return 0f
        return v.pow(1.5f).coerceIn(0f, 1f)
    }

    fun onAppBackgrounded() {
        appBackgrounded = true
        stopRequested.set(true)
        pendingVoices.clear()
    }

    fun onAppForegrounded() {
        appBackgrounded = false
        if (_soundEnabled) {
            stopRequested.set(false)
        }
    }

    private class ActiveVoice(
        val buffer: ShortArray,
        val gain: Float = 1.0f,
        var cursor: Int = 0
    )

    private val pendingVoices = LinkedBlockingQueue<ActiveVoice>(MAX_ACTIVE_VOICES * 2)
    private val mixerStarted = AtomicBoolean(false)
    private val variantCounter = AtomicInteger(0)
    private val lastTriggerMs = ConcurrentHashMap<String, Long>()

    // =========================================================================
    // LAZY PRE-BAKED SOUND POOLS (WARMED ON BACKGROUND THREAD AT STARTUP)
    // =========================================================================

    private val poolStoneClick: Array<ShortArray> by lazy(LazyThreadSafetyMode.PUBLICATION) {
        Array(4) { idx -> synthesizeStoneButtonClick(Random(101 + idx * 37)) }
    }
    private val poolBronzeLatch: Array<ShortArray> by lazy(LazyThreadSafetyMode.PUBLICATION) {
        Array(3) { idx -> synthesizeBronzeLatch(Random(211 + idx * 41)) }
    }
    private val poolStoneLayerSlide: Array<ShortArray> by lazy(LazyThreadSafetyMode.PUBLICATION) {
        Array(3) { idx -> synthesizeStoneLayerSlide(Random(307 + idx * 53)) }
    }
    private val poolBoardStoneGrind: Array<ShortArray> by lazy(LazyThreadSafetyMode.PUBLICATION) {
        Array(3) { idx -> synthesizeBoardStoneGrind(Random(409 + idx * 61)) }
    }
    private val bufModalOpen: ShortArray by lazy(LazyThreadSafetyMode.PUBLICATION) {
        synthesizeModalSlide(opening = true, rng = Random(503))
    }
    private val bufModalClose: ShortArray by lazy(LazyThreadSafetyMode.PUBLICATION) {
        synthesizeModalSlide(opening = false, rng = Random(509))
    }
    private val bufBuildRoad: ShortArray by lazy(LazyThreadSafetyMode.PUBLICATION) {
        synthesizeBuildRoad(Random(601))
    }
    private val bufBuildSettlement: ShortArray by lazy(LazyThreadSafetyMode.PUBLICATION) {
        synthesizeBuildSettlement(Random(613))
    }
    private val bufBuildCity: ShortArray by lazy(LazyThreadSafetyMode.PUBLICATION) {
        synthesizeBuildCity(Random(619))
    }
    private val bufUndo: ShortArray by lazy(LazyThreadSafetyMode.PUBLICATION) {
        synthesizeUndo(Random(631))
    }
    private val poolDiceBoneTick: Array<ShortArray> by lazy(LazyThreadSafetyMode.PUBLICATION) {
        Array(6) { idx -> synthesizeDiceBoneTick(Random(701 + idx * 29)) }
    }
    private val bufDiceSettle: ShortArray by lazy(LazyThreadSafetyMode.PUBLICATION) {
        synthesizeDiceSettle(Random(739))
    }
    private val poolCollect: Array<ShortArray> by lazy(LazyThreadSafetyMode.PUBLICATION) {
        Array(3) { idx -> synthesizeBronzeCoins(coinCount = 2, rng = Random(809 + idx * 19)) }
    }
    private val bufTradeComplete: ShortArray by lazy(LazyThreadSafetyMode.PUBLICATION) {
        synthesizeBronzeCoins(coinCount = 3, rng = Random(821))
    }
    private val bufTradeRejected: ShortArray by lazy(LazyThreadSafetyMode.PUBLICATION) {
        synthesizeTradeRejected(Random(839))
    }
    private val bufDevCardScroll: ShortArray by lazy(LazyThreadSafetyMode.PUBLICATION) {
        synthesizeDevCardScroll(Random(853))
    }
    private val bufTurnEnd: ShortArray by lazy(LazyThreadSafetyMode.PUBLICATION) {
        synthesizeTurnEnd(Random(863))
    }
    private val bufYourTurnCue: ShortArray by lazy(LazyThreadSafetyMode.PUBLICATION) {
        synthesizeYourTurnCue(Random(871))
    }
    private val bufStartMatch: ShortArray by lazy(LazyThreadSafetyMode.PUBLICATION) {
        synthesizeStartMatch(Random(877))
    }
    private val bufRobberSlam: ShortArray by lazy(LazyThreadSafetyMode.PUBLICATION) {
        synthesizeRobberSlam(Random(887))
    }
    private val bufStolenBad: ShortArray by lazy(LazyThreadSafetyMode.PUBLICATION) {
        synthesizeStolenBad(Random(907))
    }
    private val bufAwardClaim: ShortArray by lazy(LazyThreadSafetyMode.PUBLICATION) {
        synthesizeAwardClaim(Random(919))
    }
    private val bufVictory: ShortArray by lazy(LazyThreadSafetyMode.PUBLICATION) {
        synthesizeVictory(Random(929))
    }
    private val bufBuildShip: ShortArray by lazy(LazyThreadSafetyMode.PUBLICATION) {
        synthesizeBuildShip(Random(941))
    }
    private val bufMoveShip: ShortArray by lazy(LazyThreadSafetyMode.PUBLICATION) {
        synthesizeMoveShip(Random(947))
    }
    private val bufKnightAction: ShortArray by lazy(LazyThreadSafetyMode.PUBLICATION) {
        synthesizeKnightAction(Random(953))
    }
    private val bufKnightFlip: ShortArray by lazy(LazyThreadSafetyMode.PUBLICATION) {
        synthesizeKnightFlip(Random(961))
    }
    private val bufCityImprovement: ShortArray by lazy(LazyThreadSafetyMode.PUBLICATION) {
        synthesizeCityImprovementFlip(Random(965))
    }
    private val bufGoldCoins: ShortArray by lazy(LazyThreadSafetyMode.PUBLICATION) {
        synthesizeGoldCoins(Random(971))
    }
    private val bufDiscardFan: ShortArray by lazy(LazyThreadSafetyMode.PUBLICATION) {
        synthesizeDiscardFan(Random(977))
    }
    private val bufIncomingTradeKnock: ShortArray by lazy(LazyThreadSafetyMode.PUBLICATION) {
        synthesizeIncomingTradeKnock(Random(983))
    }
    private val bufBarbarianAdvance: ShortArray by lazy(LazyThreadSafetyMode.PUBLICATION) {
        synthesizeBarbarianAdvance(Random(991))
    }
    private val bufBarbarianHorn: ShortArray by lazy(LazyThreadSafetyMode.PUBLICATION) {
        synthesizeBarbarianHorn(Random(997))
    }

    init {
        ensureMixerStarted()
        warmUpSoundBankAsync()
    }

    private fun warmUpSoundBankAsync() {
        Thread({
            try {
                poolStoneClick
                poolBronzeLatch
                poolStoneLayerSlide
                poolBoardStoneGrind
                bufModalOpen
                bufModalClose
                bufStartMatch
                poolDiceBoneTick
                bufDiceSettle
                poolCollect
                bufBuildRoad
                bufBuildSettlement
                bufBuildCity
                bufTradeComplete
                bufTradeRejected
                bufIncomingTradeKnock
                bufDevCardScroll
                bufDiscardFan
                bufTurnEnd
                bufYourTurnCue
                bufUndo
                bufRobberSlam
                bufStolenBad
                bufAwardClaim
                bufVictory
                bufBuildShip
                bufMoveShip
                bufGoldCoins
                bufKnightAction
                bufKnightFlip
                bufCityImprovement
                bufBarbarianAdvance
                bufBarbarianHorn
            } catch (_: Throwable) {
                // Non-fatal background warm-up guard
            }
        }, "CatanAudioPrebake").apply {
            isDaemon = true
            priority = Thread.NORM_PRIORITY - 1
            start()
        }
    }

    // =========================================================================
    // COOLDOWN & EVENT-DRIVEN LOW-LATENCY STREAMING MIXER (0% IDLE CPU)
    // =========================================================================

    internal fun shouldAllowTrigger(
        cueId: String,
        cooldownMs: Long,
        nowMs: Long = System.currentTimeMillis()
    ): Boolean {
        if (cooldownMs <= 0L) return true
        val prev = lastTriggerMs[cueId]
        if (prev != null && nowMs - prev < cooldownMs) return false
        lastTriggerMs[cueId] = nowMs
        return true
    }

    internal fun resetCooldownsForTest() {
        lastTriggerMs.clear()
    }

    private fun enqueuePrebaked(
        buffer: ShortArray,
        cueId: String,
        cooldownMs: Long = 55L,
        hushed: Boolean = false
    ) {
        if (!_soundEnabled || _masterVolume <= 0.001f || appBackgrounded || audioHardwareUnavailable || buffer.isEmpty()) return
        if (!shouldAllowTrigger(cueId, cooldownMs)) return
        stopRequested.set(false)
        ensureMixerStarted()
        while (pendingVoices.size >= MAX_ACTIVE_VOICES) {
            pendingVoices.poll()
        }
        val gain = if (hushed) HUSHED_AI_GAIN else 1.0f
        pendingVoices.offer(ActiveVoice(buffer = buffer, gain = gain))
    }

    private fun ensureMixerStarted() {
        if (audioHardwareUnavailable) return
        if (!mixerStarted.compareAndSet(false, true)) return
        val thread = Thread({ runOnDemandMixerLoop() }, "CatanAcousticMixer").apply {
            isDaemon = true
            priority = Thread.NORM_PRIORITY + 1
        }
        thread.start()
    }

    /**
     * Continuous (C1-smooth) soft-knee limiter: linear up to [LIMITER_KNEE], then asymptotically
     * compressed via shifted `tanh` with matching value and unit slope at the knee so louder or
     * stacked sounds never suffer step discontinuities or hard-clipping crackle.
     */
    internal fun softLimitSample(sample: Float): Short {
        val absVal = abs(sample.toDouble())
        val limited = if (absVal <= LIMITER_KNEE) {
            sample.toDouble()
        } else {
            val headroom = Short.MAX_VALUE.toDouble() - LIMITER_KNEE
            val sign = if (sample >= 0f) 1.0 else -1.0
            sign * (LIMITER_KNEE + headroom * tanh((absVal - LIMITER_KNEE) / headroom))
        }
        return limited.roundToInt()
            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            .toShort()
    }

    private fun runOnDemandMixerLoop() {
        var track: AudioTrack? = null
        try {
            val built = try {
                val minBufBytes = AudioTrack.getMinBufferSize(
                    SAMPLE_RATE,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                )
                if (minBufBytes <= 0) {
                    audioHardwareUnavailable = true
                    return
                }

                // Generous ~93 ms+ ring buffer prevents Bluetooth A2DP jitter underruns.
                val targetBufBytes = maxOf(minBufBytes * 2, MIX_FRAME_SAMPLES * 2 * 8)
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(targetBufBytes)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            } catch (_: UnsatisfiedLinkError) {
                audioHardwareUnavailable = true
                return
            } catch (_: RuntimeException) {
                audioHardwareUnavailable = true
                return
            }
            track = built

            val activeVoices = ArrayList<ActiveVoice>(MAX_ACTIVE_VOICES)
            val mixFrame = ShortArray(MIX_FRAME_SAMPLES)
            val silentFrame = ShortArray(MIX_FRAME_SAMPLES)

            outerLoop@ while (!Thread.currentThread().isInterrupted) {
                // True blocking wait at 0% CPU until an SFX is triggered
                val firstVoice = pendingVoices.take()

                if (!_soundEnabled || appBackgrounded || stopRequested.get()) {
                    pendingVoices.clear()
                    continue
                }

                activeVoices.clear()
                if (firstVoice.buffer.isNotEmpty()) {
                    activeVoices.add(firstVoice)
                } else {
                    continue
                }

                built.play()

                // Write brief leading silence so Bluetooth A2DP / DAC wakes cleanly on zero
                for (w in 0 until WAKE_SILENCE_FRAMES) {
                    val wakeWritten = built.write(silentFrame, 0, MIX_FRAME_SAMPLES, AudioTrack.WRITE_BLOCKING)
                    if (wakeWritten < 0) break@outerLoop
                }

                var currentPolyScale = 1.0f
                var currentMasterGain = effectiveMasterGain()
                var silentTailLeft = IDLE_HOLD_FRAMES

                while (!Thread.currentThread().isInterrupted) {
                    if (!_soundEnabled || appBackgrounded || stopRequested.get()) {
                        // De-click mute/background mid-stream with a smooth 1-frame fade-out ramp to 0
                        if (activeVoices.isNotEmpty()) {
                            for (i in 0 until MIX_FRAME_SAMPLES) {
                                var sfxSum = 0f
                                var vIdx = activeVoices.size - 1
                                while (vIdx >= 0) {
                                    val v = activeVoices[vIdx]
                                    val c = v.cursor
                                    if (c < v.buffer.size) {
                                        sfxSum += v.buffer[c].toFloat() * v.gain
                                        v.cursor = c + 1
                                    } else {
                                        activeVoices.removeAt(vIdx)
                                    }
                                    vIdx--
                                }
                                val fade = 1.0f - (i.toFloat() / MIX_FRAME_SAMPLES)
                                mixFrame[i] = softLimitSample(sfxSum * currentPolyScale * currentMasterGain * fade)
                            }
                            built.write(mixFrame, 0, MIX_FRAME_SAMPLES, AudioTrack.WRITE_BLOCKING)
                            for (d in 0 until STOP_FADE_DRAIN_FRAMES) {
                                built.write(silentFrame, 0, MIX_FRAME_SAMPLES, AudioTrack.WRITE_BLOCKING)
                            }
                        }
                        activeVoices.clear()
                        pendingVoices.clear()
                        break
                    }

                    while (activeVoices.size < MAX_ACTIVE_VOICES) {
                        val next = pendingVoices.poll() ?: break
                        if (next.buffer.isNotEmpty()) {
                            activeVoices.add(next)
                        }
                    }

                    if (activeVoices.isEmpty()) {
                        if (silentTailLeft <= 0) break
                        val tailWritten = built.write(silentFrame, 0, MIX_FRAME_SAMPLES, AudioTrack.WRITE_BLOCKING)
                        if (tailWritten < 0) break@outerLoop
                        silentTailLeft--
                        continue
                    }

                    silentTailLeft = IDLE_HOLD_FRAMES

                    val targetPolyScale = when {
                        activeVoices.size <= 2 -> 1.0f
                        activeVoices.size <= 4 -> 0.84f
                        else -> 0.72f
                    }
                    val targetMasterGain = effectiveMasterGain()

                    for (i in 0 until MIX_FRAME_SAMPLES) {
                        currentPolyScale += (targetPolyScale - currentPolyScale) * 0.008f
                        currentMasterGain += (targetMasterGain - currentMasterGain) * 0.01f

                        var sfxSum = 0f
                        var vIdx = activeVoices.size - 1
                        while (vIdx >= 0) {
                            val v = activeVoices[vIdx]
                            val c = v.cursor
                            if (c < v.buffer.size) {
                                sfxSum += v.buffer[c].toFloat() * v.gain
                                v.cursor = c + 1
                            } else {
                                activeVoices.removeAt(vIdx)
                            }
                            vIdx--
                        }

                        mixFrame[i] = softLimitSample(sfxSum * currentPolyScale * currentMasterGain)
                    }

                    val written = built.write(mixFrame, 0, MIX_FRAME_SAMPLES, AudioTrack.WRITE_BLOCKING)
                    if (written < 0) break@outerLoop
                }

                // Pause & flush only AFTER the full silent drain (or mute fade-out) so the
                // hardware ring buffer and Bluetooth A2DP pipeline are completely silent first.
                try {
                    built.pause()
                    built.flush()
                } catch (_: Throwable) {
                }
            }
        } catch (_: UnsatisfiedLinkError) {
            audioHardwareUnavailable = true
        } catch (_: RuntimeException) {
            audioHardwareUnavailable = true
        } catch (_: Throwable) {
            // Safe no-op in headless JVM / Robolectric unit test environments
        } finally {
            try {
                track?.pause()
                track?.flush()
                track?.release()
            } catch (_: Throwable) {
            }
            mixerStarted.set(false)
        }
    }

    // =========================================================================
    // INTERNAL SYNTHESIS ENTRY POINTS (TESTABLE ON JVM)
    // =========================================================================

    internal fun synthesizeStoneButtonClick(rng: Random = Random.Default): ShortArray =
        CatanSoundBank.synthesizeStoneButtonClick(rng)

    internal fun synthesizeBronzeLatch(rng: Random = Random.Default): ShortArray =
        CatanSoundBank.synthesizeBronzeLatch(rng)

    internal fun synthesizeStoneLayerSlide(rng: Random = Random.Default): ShortArray =
        CatanSoundBank.synthesizeStoneLayerSlide(rng)

    internal fun synthesizeBoardStoneGrind(rng: Random = Random.Default): ShortArray =
        CatanSoundBank.synthesizeBoardStoneGrind(rng)

    internal fun synthesizeModalSlide(opening: Boolean, rng: Random = Random.Default): ShortArray =
        CatanSoundBank.synthesizeModalSlide(opening, rng)

    internal fun synthesizeBuildRoad(rng: Random = Random.Default): ShortArray =
        CatanSoundBank.synthesizeBuildRoad(rng)

    internal fun synthesizeBuildSettlement(rng: Random = Random.Default): ShortArray =
        CatanSoundBank.synthesizeBuildSettlement(rng)

    internal fun synthesizeBuildCity(rng: Random = Random.Default): ShortArray =
        CatanSoundBank.synthesizeBuildCity(rng)

    internal fun synthesizeUndo(rng: Random = Random.Default): ShortArray =
        CatanSoundBank.synthesizeUndo(rng)

    internal fun synthesizeDiceBoneTick(rng: Random = Random.Default): ShortArray =
        CatanSoundBank.synthesizeDiceBoneTick(rng)

    internal fun synthesizeDiceSettle(rng: Random = Random.Default): ShortArray =
        CatanSoundBank.synthesizeDiceSettle(rng)

    internal fun synthesizeBronzeCoins(coinCount: Int = 2, rng: Random = Random.Default): ShortArray =
        CatanSoundBank.synthesizeBronzeCoins(coinCount, rng)

    internal fun synthesizeTradeRejected(rng: Random = Random.Default): ShortArray =
        CatanSoundBank.synthesizeTradeRejected(rng)

    internal fun synthesizeDevCardScroll(rng: Random = Random.Default): ShortArray =
        CatanSoundBank.synthesizeDevCardScroll(rng)

    internal fun synthesizeTurnEnd(rng: Random = Random.Default): ShortArray =
        CatanSoundBank.synthesizeTurnEnd(rng)

    internal fun synthesizeYourTurnCue(rng: Random = Random.Default): ShortArray =
        CatanSoundBank.synthesizeYourTurnCue(rng)

    internal fun synthesizeStartMatch(rng: Random = Random.Default): ShortArray =
        CatanSoundBank.synthesizeStartMatch(rng)

    internal fun synthesizeRobberSlam(rng: Random = Random.Default): ShortArray =
        CatanSoundBank.synthesizeRobberSlam(rng)

    internal fun synthesizeStolenBad(rng: Random = Random.Default): ShortArray =
        CatanSoundBank.synthesizeStolenBad(rng)

    internal fun synthesizeAwardClaim(rng: Random = Random.Default): ShortArray =
        CatanSoundBank.synthesizeAwardClaim(rng)

    internal fun synthesizeVictory(rng: Random = Random.Default): ShortArray =
        CatanSoundBank.synthesizeVictory(rng)

    internal fun synthesizeBuildShip(rng: Random = Random.Default): ShortArray =
        CatanSoundBank.synthesizeBuildShip(rng)

    internal fun synthesizeMoveShip(rng: Random = Random.Default): ShortArray =
        CatanSoundBank.synthesizeMoveShip(rng)

    internal fun synthesizeGoldCoins(rng: Random = Random.Default): ShortArray =
        CatanSoundBank.synthesizeGoldCoins(rng)

    internal fun synthesizeKnightAction(rng: Random = Random.Default): ShortArray =
        CatanSoundBank.synthesizeKnightAction(rng)

    internal fun synthesizeKnightFlip(rng: Random = Random.Default): ShortArray =
        CatanSoundBank.synthesizeKnightFlip(rng)

    internal fun synthesizeCityImprovementFlip(rng: Random = Random.Default): ShortArray =
        CatanSoundBank.synthesizeCityImprovementFlip(rng)

    internal fun synthesizeDiscardFan(rng: Random = Random.Default): ShortArray =
        CatanSoundBank.synthesizeDiscardFan(rng)

    internal fun synthesizeIncomingTradeKnock(rng: Random = Random.Default): ShortArray =
        CatanSoundBank.synthesizeIncomingTradeKnock(rng)

    internal fun synthesizeBarbarianAdvance(rng: Random = Random.Default): ShortArray =
        CatanSoundBank.synthesizeBarbarianAdvance(rng)

    internal fun synthesizeBarbarianHorn(rng: Random = Random.Default): ShortArray =
        CatanSoundBank.synthesizeBarbarianHorn(rng)

    // =========================================================================
    // PUBLIC SOUND TRIGGERS (INSTANT DISPATCH FROM PRE-BAKED POOL)
    // =========================================================================

    private fun nextIndex(size: Int): Int =
        (variantCounter.getAndIncrement() and 0x7FFFFFFF) % size

    fun sfxStoneButtonClick() =
        enqueuePrebaked(poolStoneClick[nextIndex(poolStoneClick.size)], cueId = "ui_click", cooldownMs = 45L)

    fun sfxBronzeLatch() =
        enqueuePrebaked(poolBronzeLatch[nextIndex(poolBronzeLatch.size)], cueId = "ui_latch", cooldownMs = 55L)

    fun sfxStoneLayerSlide() =
        enqueuePrebaked(poolStoneLayerSlide[nextIndex(poolStoneLayerSlide.size)], cueId = "layer_slide", cooldownMs = 65L)

    fun sfxBoardStoneGrind() =
        enqueuePrebaked(poolBoardStoneGrind[nextIndex(poolBoardStoneGrind.size)], cueId = "board_grind", cooldownMs = 120L)

    fun sfxModalOpen() =
        enqueuePrebaked(bufModalOpen, cueId = "modal_open", cooldownMs = 80L)

    fun sfxModalClose() =
        enqueuePrebaked(bufModalClose, cueId = "modal_close", cooldownMs = 80L)

    fun sfxStartMatch() =
        enqueuePrebaked(bufStartMatch, cueId = "start_match", cooldownMs = 200L)

    fun sfxBuildRoad(hushed: Boolean = false) =
        enqueuePrebaked(bufBuildRoad, cueId = "build_road", cooldownMs = 95L, hushed = hushed)

    fun sfxBuildSettlement(hushed: Boolean = false) =
        enqueuePrebaked(bufBuildSettlement, cueId = "build_settlement", cooldownMs = 110L, hushed = hushed)

    fun sfxBuildCity(hushed: Boolean = false) =
        enqueuePrebaked(bufBuildCity, cueId = "build_city", cooldownMs = 120L, hushed = hushed)

    fun sfxBuild(hushed: Boolean = false) = sfxBuildSettlement(hushed = hushed)

    fun sfxUndo() =
        enqueuePrebaked(bufUndo, cueId = "undo", cooldownMs = 70L)

    fun sfxDiceTick(hushed: Boolean = false) =
        enqueuePrebaked(poolDiceBoneTick[nextIndex(poolDiceBoneTick.size)], cueId = "dice_tick", cooldownMs = 85L, hushed = hushed)

    fun sfxDiceSettle(hushed: Boolean = false) =
        enqueuePrebaked(bufDiceSettle, cueId = "dice_settle", cooldownMs = 110L, hushed = hushed)

    fun sfxCollect(hushed: Boolean = false) =
        enqueuePrebaked(poolCollect[nextIndex(poolCollect.size)], cueId = "collect", cooldownMs = 110L, hushed = hushed)

    fun sfxTradeComplete(hushed: Boolean = false) =
        enqueuePrebaked(bufTradeComplete, cueId = "trade_complete", cooldownMs = 120L, hushed = hushed)

    fun sfxTradeRejected() =
        enqueuePrebaked(bufTradeRejected, cueId = "trade_rejected", cooldownMs = 95L)

    fun sfxIncomingTradeKnock() =
        enqueuePrebaked(bufIncomingTradeKnock, cueId = "trade_knock", cooldownMs = 180L)

    fun sfxDevCard(hushed: Boolean = false) =
        enqueuePrebaked(bufDevCardScroll, cueId = "dev_card", cooldownMs = 110L, hushed = hushed)

    fun sfxDiscardFan() =
        enqueuePrebaked(bufDiscardFan, cueId = "discard_fan", cooldownMs = 140L)

    fun sfxTurnEnd(hushed: Boolean = false) =
        enqueuePrebaked(bufTurnEnd, cueId = "turn_end", cooldownMs = 90L, hushed = hushed)

    fun sfxYourTurnCue() =
        enqueuePrebaked(bufYourTurnCue, cueId = "your_turn", cooldownMs = 180L)

    fun sfxRobberSlam(hushed: Boolean = false) =
        enqueuePrebaked(bufRobberSlam, cueId = "robber_slam", cooldownMs = 130L, hushed = hushed)

    fun sfxStolenBad() =
        enqueuePrebaked(bufStolenBad, cueId = "stolen_bad", cooldownMs = 120L)

    fun sfxAwardClaim() =
        enqueuePrebaked(bufAwardClaim, cueId = "award_claim", cooldownMs = 180L)

    fun sfxVictory() =
        enqueuePrebaked(bufVictory, cueId = "victory", cooldownMs = 250L)

    fun sfxBuildShip(hushed: Boolean = false) =
        enqueuePrebaked(bufBuildShip, cueId = "build_ship", cooldownMs = 110L, hushed = hushed)

    fun sfxMoveShip(hushed: Boolean = false) =
        enqueuePrebaked(bufMoveShip, cueId = "move_ship", cooldownMs = 110L, hushed = hushed)

    fun sfxGoldCoins(hushed: Boolean = false) =
        enqueuePrebaked(bufGoldCoins, cueId = "gold_coins", cooldownMs = 120L, hushed = hushed)

    fun sfxKnightAction(hushed: Boolean = false) =
        enqueuePrebaked(bufKnightAction, cueId = "knight_action", cooldownMs = 100L, hushed = hushed)

    fun sfxKnightFlip(hushed: Boolean = false) =
        enqueuePrebaked(bufKnightFlip, cueId = "knight_flip", cooldownMs = 100L, hushed = hushed)

    fun sfxCityImprovement(hushed: Boolean = false) =
        enqueuePrebaked(bufCityImprovement, cueId = "city_improvement", cooldownMs = 120L, hushed = hushed)

    fun sfxBarbarianAdvance() =
        enqueuePrebaked(bufBarbarianAdvance, cueId = "barbarian_advance", cooldownMs = 130L)

    fun sfxBarbarianHorn() =
        enqueuePrebaked(bufBarbarianHorn, cueId = "barbarian_horn", cooldownMs = 200L)
}
