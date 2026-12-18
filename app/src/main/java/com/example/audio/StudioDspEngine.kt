package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Process
import com.example.model.MasterBusState
import com.example.model.MixerChannelState
import com.example.model.MixerMeterSnapshot
import com.example.model.StudioCatalog
import com.example.model.StudioGroove
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tanh

/**
 * Real-time 44.1 kHz stereo PCM audio engine powered by [AudioTrack].
 * Synthesizes 6 independent studio stems with per-channel gain, constant-power pan,
 * 3-band EQ, mute/solo, plus master 5-band EQ, Schroeder comb reverb, tempo-synced
 * stereo ping-pong delay, analog soft-saturation drive, and a soft limiter.
 */
class StudioDspEngine {

    companion object {
        private const val SAMPLE_RATE = 44100
        private const val CHANNEL_COUNT = 6
        private const val BUFFER_FRAMES = 512
        private const val TWO_PI = (2.0 * PI)
    }

    private data class DspParams(
        val channels: List<MixerChannelState> = StudioCatalog.defaultChannels,
        val master: MasterBusState = MasterBusState(),
        val groove: StudioGroove = StudioGroove.KATHMANDU_MIDNIGHT,
        val bpm: Int = StudioGroove.KATHMANDU_MIDNIGHT.defaultBpm
    )

    private data class GroovePattern(
        val kick: IntArray,
        val snare: IntArray,
        val hat: IntArray,
        val chords: Array<DoubleArray>, // 4 bars, each 4 Hz notes
        val bassRoots: DoubleArray,     // 4 bars Hz
        val arpSteps: IntArray,         // 16 steps: -1 = rest, 0..3 chord idx, 4 = octave
        val leadMidi: IntArray          // 64 steps (4 bars * 16): -1 = rest
    )

    private val paramsRef = AtomicReference(DspParams())
    private val isRunning = AtomicBoolean(false)
    private val isPlayingRef = AtomicBoolean(false)
    private val resetTransportRef = AtomicBoolean(false)
    private var audioThread: Thread? = null

    private val _meters = MutableStateFlow(MixerMeterSnapshot())
    val meters: StateFlow<MixerMeterSnapshot> = _meters.asStateFlow()

    // Mutable voice state (accessed strictly on the audio thread)
    private var sampleCursor: Long = 0L
    private var currentStep: Int = -1
    private var samplesUntilNextStep: Double = 0.0
    private var rngState: Long = 0x5DEECE66DL

    // Kick
    private var kickPhase = 0.0
    private var kickEnv = 0f
    private var kickPitchEnv = 0f

    // Snare & Hi-hat
    private var snareEnv = 0f
    private var snareTonePhase = 0.0
    private var snareLp = 0f
    private var hatEnv = 0f
    private var hatDecay = 0.9965f
    private var hatHpPrev = 0f
    private var hatHpOut = 0f

    // Sub Bass
    private var bassPhase = 0.0
    private var bassSubPhase = 0.0
    private var bassFreq = 43.65
    private var bassTargetFreq = 43.65
    private var bassEnv = 0f
    private var bassLp = 0f

    // Synth Pad (4 voices x 2 detuned oscillators)
    private val padPhasesA = DoubleArray(4)
    private val padPhasesB = DoubleArray(4)
    private val padFreqs = DoubleArray(4) { 220.0 }
    private var padEnv = 0f
    private var padLpL = 0f
    private var padLpR = 0f

    // Arp pluck
    private var arpPhase = 0.0
    private var arpFreq = 440.0
    private var arpEnv = 0f
    private var arpLp = 0f

    // Expressive Lead
    private var leadPhaseA = 0.0
    private var leadPhaseB = 0.0
    private var leadVibPhase = 0.0
    private var leadFreq = 523.25
    private var leadTargetFreq = 523.25
    private var leadEnv = 0f
    private var leadLp = 0f

    // Per-channel smoothed gain & 3-band EQ states
    private val smoothChGain = FloatArray(CHANNEL_COUNT) { 0.7f }
    private val chLowStateL = FloatArray(CHANNEL_COUNT)
    private val chHighStateL = FloatArray(CHANNEL_COUNT)
    private val chLowStateR = FloatArray(CHANNEL_COUNT)
    private val chHighStateR = FloatArray(CHANNEL_COUNT)

    // Master smoothed gain
    private var smoothMasterGain = 0.8f

    // Master 5-band crossover one-pole states (L/R)
    private val eqCutoffs = floatArrayOf(0.017f, 0.062f, 0.21f, 0.56f)
    private val eqLpL = FloatArray(4)
    private val eqLpR = FloatArray(4)

    // Master Schroeder Comb Reverb (4 prime delay lines per channel)
    private val combLengthsL = intArrayOf(1559, 1789, 2027, 2281)
    private val combLengthsR = intArrayOf(1583, 1811, 2053, 2309)
    private val combBufL = Array(4) { FloatArray(combLengthsL[it]) }
    private val combBufR = Array(4) { FloatArray(combLengthsR[it]) }
    private val combIdxL = IntArray(4)
    private val combIdxR = IntArray(4)
    private val combDampL = FloatArray(4)
    private val combDampR = FloatArray(4)

    // Tempo-synced stereo ping-pong delay (max 1.5s)
    private val maxDelaySamples = (SAMPLE_RATE * 1.5f).toInt()
    private val delayBufL = FloatArray(maxDelaySamples)
    private val delayBufR = FloatArray(maxDelaySamples)
    private var delayWriteIdx = 0

    // Peak hold state
    private val chPeaks = FloatArray(CHANNEL_COUNT)
    private var masterPeakL = 0f
    private var masterPeakR = 0f
    private var clipHoldFrames = 0

    // Simple 16-band spectrum smoothing
    private val specSmooth = FloatArray(16)
    private val specFilterState = FloatArray(4)

    private val grooves: Map<StudioGroove, GroovePattern> = mapOf(
        StudioGroove.KATHMANDU_MIDNIGHT to GroovePattern(
            kick = intArrayOf(1, 0, 0, 0, 0, 0, 1, 0, 0, 1, 0, 0, 0, 0, 0, 0),
            snare = intArrayOf(0, 0, 0, 0, 1, 0, 0, 0, 0, 0, 0, 0, 1, 0, 0, 1),
            hat = intArrayOf(1, 0, 1, 0, 1, 0, 1, 2, 1, 0, 1, 0, 1, 1, 1, 0),
            chords = arrayOf(
                midiChord(53, 56, 60, 63), // Fm7
                midiChord(49, 53, 56, 60), // Dbmaj7
                midiChord(56, 60, 63, 67), // Abmaj7
                midiChord(51, 55, 58, 63)  // Eb6/9 feel
            ),
            bassRoots = doubleArrayOf(midiToHz(41), midiToHz(37), midiToHz(44), midiToHz(39)),
            arpSteps = intArrayOf(0, -1, 2, -1, 3, 2, -1, 1, 0, -1, 2, 3, 4, -1, 2, -1),
            leadMidi = intArrayOf(
                72, -1, -1, 75, -1, -1, 77, -1, 75, -1, 72, -1, -1, -1, 70, -1,
                68, -1, -1, -1, 72, -1, 75, -1, -1, -1, 72, -1, 68, -1, -1, -1,
                75, -1, -1, 77, -1, 80, 79, -1, 75, -1, -1, -1, 72, -1, 70, -1,
                70, -1, 72, -1, 75, -1, -1, 72, 70, -1, -1, -1, 67, -1, -1, -1
            )
        ),
        StudioGroove.FUTURE_PULSE to GroovePattern(
            kick = intArrayOf(1, 0, 0, 0, 1, 0, 0, 0, 1, 0, 0, 0, 1, 0, 1, 0),
            snare = intArrayOf(0, 0, 0, 0, 1, 0, 0, 0, 0, 0, 0, 0, 1, 0, 0, 0),
            hat = intArrayOf(0, 0, 2, 0, 0, 0, 2, 0, 0, 0, 2, 1, 0, 1, 2, 1),
            chords = arrayOf(
                midiChord(48, 51, 55, 58), // Cm7
                midiChord(56, 60, 63, 67), // Abmaj7
                midiChord(51, 55, 58, 62), // Ebmaj7
                midiChord(55, 58, 62, 65)  // Gm7
            ),
            bassRoots = doubleArrayOf(midiToHz(36), midiToHz(44), midiToHz(39), midiToHz(43)),
            arpSteps = intArrayOf(0, 2, 3, 2, 4, 3, 2, 1, 0, 2, 3, 4, 3, 2, 3, 1),
            leadMidi = intArrayOf(
                75, -1, 74, -1, 72, -1, -1, 67, 72, -1, -1, 74, 75, -1, 79, -1,
                77, -1, -1, 75, 72, -1, -1, -1, 72, -1, 75, -1, 77, -1, 75, -1,
                79, -1, -1, 77, 75, -1, 74, -1, 75, -1, -1, -1, 72, -1, 70, -1,
                74, -1, 72, -1, 70, -1, 67, -1, 70, -1, 72, -1, 74, -1, -1, -1
            )
        ),
        StudioGroove.HIMALAYAN_GLOW to GroovePattern(
            kick = intArrayOf(1, 0, 0, 0, 0, 0, 0, 1, 1, 0, 0, 0, 0, 0, 0, 0),
            snare = intArrayOf(0, 0, 0, 0, 1, 0, 0, 0, 0, 0, 0, 0, 1, 0, 0, 0),
            hat = intArrayOf(1, 0, 1, 0, 1, 0, 1, 0, 1, 0, 2, 0, 1, 0, 1, 1),
            chords = arrayOf(
                midiChord(57, 60, 64, 67), // Am7
                midiChord(53, 57, 60, 64), // Fmaj7
                midiChord(48, 52, 55, 59), // Cmaj7
                midiChord(55, 59, 62, 64)  // G6
            ),
            bassRoots = doubleArrayOf(midiToHz(45), midiToHz(41), midiToHz(36), midiToHz(43)),
            arpSteps = intArrayOf(0, -1, -1, 2, -1, -1, 3, -1, 4, -1, 2, -1, 1, -1, -1, -1),
            leadMidi = intArrayOf(
                76, -1, -1, -1, 74, -1, 72, -1, -1, -1, 71, -1, 72, -1, -1, -1,
                72, -1, -1, 74, 76, -1, -1, -1, -1, -1, 79, -1, 76, -1, -1, -1,
                79, -1, -1, 81, 79, -1, 76, -1, 74, -1, -1, -1, 72, -1, -1, -1,
                74, -1, -1, 76, 74, -1, 71, -1, -1, -1, 69, -1, -1, -1, -1, -1
            )
        )
    )

    fun updateParameters(
        channels: List<MixerChannelState>,
        master: MasterBusState,
        groove: StudioGroove,
        bpm: Int
    ) {
        paramsRef.set(
            DspParams(
                channels = channels,
                master = master,
                groove = groove,
                bpm = bpm.coerceIn(70, 150)
            )
        )
    }

    fun play() {
        isPlayingRef.set(true)
        ensureThreadStarted()
    }

    fun pause() {
        isPlayingRef.set(false)
        emitSilentMeters()
    }

    fun stop() {
        isPlayingRef.set(false)
        resetTransportRef.set(true)
        emitSilentMeters()
    }

    fun release() {
        isPlayingRef.set(false)
        isRunning.set(false)
        audioThread?.interrupt()
        audioThread = null
        emitSilentMeters()
    }

    private fun emitSilentMeters() {
        chPeaks.fill(0f)
        masterPeakL = 0f
        masterPeakR = 0f
        clipHoldFrames = 0
        specSmooth.fill(0f)
        val step = max(0, currentStep)
        val bar = ((step / 16) % 4) + 1
        val beat = ((step % 16) / 4) + 1
        _meters.value = MixerMeterSnapshot(
            bar = if (resetTransportRef.get()) 1 else bar,
            beat = if (resetTransportRef.get()) 1 else beat
        )
    }

    private fun ensureThreadStarted() {
        if (isRunning.compareAndSet(false, true)) {
            val thread = Thread({ runAudioLoop() }, "AlexStudioDspThread")
            audioThread = thread
            thread.start()
        }
    }

    private fun runAudioLoop() {
        try {
            Process.setThreadPriority(Process.THREAD_PRIORITY_AUDIO)
        } catch (_: Throwable) {
        }

        val minBufBytes = AudioTrack.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_OUT_STEREO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(BUFFER_FRAMES * 8)

        val audioTrack = try {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                        .build()
                )
                .setBufferSizeInBytes(minBufBytes)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
        } catch (_: Throwable) {
            isRunning.set(false)
            isPlayingRef.set(false)
            return
        }

        val pcmBuffer = ShortArray(BUFFER_FRAMES * 2)
        val chEnergySq = FloatArray(CHANNEL_COUNT)
        val waveOut = FloatArray(48)
        val chL = FloatArray(CHANNEL_COUNT)
        val chR = FloatArray(CHANNEL_COUNT)
        var meterTickCounter = 0

        try {
            audioTrack.play()
            while (isRunning.get() && !Thread.currentThread().isInterrupted) {
                if (resetTransportRef.compareAndSet(true, false)) {
                    clearVoiceAndFxBuffers()
                }

                if (!isPlayingRef.get()) {
                    try {
                        Thread.sleep(24)
                    } catch (_: InterruptedException) {
                        break
                    }
                    continue
                }

                val params = paramsRef.get()
                val pattern = grooves[params.groove] ?: grooves.getValue(StudioGroove.KATHMANDU_MIDNIGHT)
                val samplesPerStep = SAMPLE_RATE * 60.0 / params.bpm / 4.0
                val delaySamples = ((SAMPLE_RATE * 60.0 / params.bpm) * 0.75).toInt()
                    .coerceIn(1024, maxDelaySamples - 2)

                val anySolo = params.channels.any { it.isSolo }
                val eqGains = FloatArray(5) { idx ->
                    dbToLinear(params.master.eqBandsDb.getOrElse(idx) { 0f })
                }
                val chEqLow = FloatArray(CHANNEL_COUNT) { dbToLinear(params.channels[it].eqLow) - 1f }
                val chEqMid = FloatArray(CHANNEL_COUNT) { dbToLinear(params.channels[it].eqMid) - 1f }
                val chEqHigh = FloatArray(CHANNEL_COUNT) { dbToLinear(params.channels[it].eqHigh) - 1f }
                val targetChGain = FloatArray(CHANNEL_COUNT) { idx ->
                    val ch = params.channels[idx]
                    val active = if (anySolo) ch.isSolo else !ch.isMuted
                    if (active) ch.linearGain else 0f
                }
                val panL = FloatArray(CHANNEL_COUNT) { idx ->
                    val angle = (params.channels[idx].pan.coerceIn(-1f, 1f) + 1f) * (PI / 4.0)
                    cos(angle).toFloat()
                }
                val panR = FloatArray(CHANNEL_COUNT) { idx ->
                    val angle = (params.channels[idx].pan.coerceIn(-1f, 1f) + 1f) * (PI / 4.0)
                    sin(angle).toFloat()
                }

                val targetMasterGain = params.master.linearGain
                val masterPanAngle = (params.master.pan.coerceIn(-1f, 1f) + 1f) * (PI / 4.0)
                val masterPanL = cos(masterPanAngle).toFloat()
                val masterPanR = sin(masterPanAngle).toFloat()
                val reverbAmt = params.master.reverb * 0.52f
                val delayAmt = params.master.delay * 0.48f
                val driveAmt = 1f + params.master.warmth * 3.0f
                val limiterOn = params.master.limiterEnabled

                chEnergySq.fill(0f)
                var masterSqL = 0f
                var masterSqR = 0f
                var blockPeak = 0f

                for (i in 0 until BUFFER_FRAMES) {
                    if (samplesUntilNextStep <= 0.0) {
                        currentStep = (currentStep + 1) % 64
                        triggerStep(currentStep, pattern)
                        samplesUntilNextStep += samplesPerStep
                    }
                    samplesUntilNextStep -= 1.0

                    // Synthesize raw 6 channels
                    val kickSample = renderKick()
                    val drumSample = renderDrums()
                    val bassSample = renderBass()
                    val padPairL = renderPadLeft()
                    val padPairR = renderPadRight()
                    val arpSample = renderArp()
                    val leadSample = renderLead()

                    chL[0] = kickSample; chR[0] = kickSample
                    chL[1] = drumSample; chR[1] = drumSample
                    chL[2] = bassSample; chR[2] = bassSample
                    chL[3] = padPairL; chR[3] = padPairR
                    chL[4] = arpSample; chR[4] = arpSample
                    chL[5] = leadSample; chR[5] = leadSample

                    var mixL = 0f
                    var mixR = 0f
                    var revSendL = 0f
                    var revSendR = 0f
                    var dlySend = 0f

                    for (c in 0 until CHANNEL_COUNT) {
                        smoothChGain[c] += (targetChGain[c] - smoothChGain[c]) * 0.004f
                        val g = smoothChGain[c]

                        // Lightweight 3-band EQ (one-pole split at ~200 Hz & ~3.2 kHz)
                        val inL = chL[c]
                        val inR = chR[c]
                        chLowStateL[c] += 0.028f * (inL - chLowStateL[c])
                        chHighStateL[c] += 0.36f * (inL - chHighStateL[c])
                        val lowL = chLowStateL[c]
                        val highL = inL - chHighStateL[c]
                        val midL = inL - lowL - highL
                        val eqL = inL + lowL * chEqLow[c] + midL * chEqMid[c] + highL * chEqHigh[c]

                        chLowStateR[c] += 0.028f * (inR - chLowStateR[c])
                        chHighStateR[c] += 0.36f * (inR - chHighStateR[c])
                        val lowR = chLowStateR[c]
                        val highR = inR - chHighStateR[c]
                        val midR = inR - lowR - highR
                        val eqR = inR + lowR * chEqLow[c] + midR * chEqMid[c] + highR * chEqHigh[c]

                        val outL = eqL * g * panL[c]
                        val outR = eqR * g * panR[c]
                        mixL += outL
                        mixR += outR

                        // Send melodic stems more heavily to spatial FX for clean punchy low end
                        val revWeight = when (c) {
                            1 -> 0.28f
                            3 -> 0.90f
                            4 -> 0.68f
                            5 -> 0.85f
                            else -> 0.04f
                        }
                        revSendL += outL * revWeight
                        revSendR += outR * revWeight
                        if (c == 4 || c == 5) {
                            dlySend += (outL + outR) * 0.5f * if (c == 4) 0.55f else 0.72f
                        }

                        val mono = (outL + outR) * 0.5f
                        chEnergySq[c] += mono * mono
                    }

                    // Stereo ping-pong delay
                    val readIdx = (delayWriteIdx - delaySamples + maxDelaySamples) % maxDelaySamples
                    val dTapL = delayBufL[readIdx]
                    val dTapR = delayBufR[readIdx]
                    delayBufL[delayWriteIdx] = (dlySend + dTapR * 0.42f).coerceIn(-1.5f, 1.5f)
                    delayBufR[delayWriteIdx] = (dTapL * 0.42f).coerceIn(-1.5f, 1.5f)
                    delayWriteIdx = (delayWriteIdx + 1) % maxDelaySamples
                    mixL += dTapL * delayAmt
                    mixR += dTapR * delayAmt

                    // Schroeder 4-comb damped stereo reverb
                    var rvL = 0f
                    var rvR = 0f
                    val fb = 0.76f
                    val damp = 0.26f
                    for (k in 0 until 4) {
                        val iL = combIdxL[k]
                        val outCL = combBufL[k][iL]
                        combDampL[k] = outCL * (1f - damp) + combDampL[k] * damp
                        combBufL[k][iL] = (revSendL * 0.35f + combDampL[k] * fb).coerceIn(-1.5f, 1.5f)
                        combIdxL[k] = (iL + 1) % combLengthsL[k]
                        rvL += outCL

                        val iR = combIdxR[k]
                        val outCR = combBufR[k][iR]
                        combDampR[k] = outCR * (1f - damp) + combDampR[k] * damp
                        combBufR[k][iR] = (revSendR * 0.35f + combDampR[k] * fb).coerceIn(-1.5f, 1.5f)
                        combIdxR[k] = (iR + 1) % combLengthsR[k]
                        rvR += outCR
                    }
                    mixL += rvL * 0.25f * reverbAmt
                    mixR += rvR * 0.25f * reverbAmt

                    // Master 5-band crossover EQ
                    mixL = applyMaster5Band(mixL, eqLpL, eqGains)
                    mixR = applyMaster5Band(mixR, eqLpR, eqGains)

                    // Analog warmth / soft drive
                    if (driveAmt > 1.02f) {
                        mixL = (tanh((mixL * driveAmt).toDouble()) / tanh(driveAmt.toDouble()) * 1.15).toFloat()
                        mixR = (tanh((mixR * driveAmt).toDouble()) / tanh(driveAmt.toDouble()) * 1.15).toFloat()
                    }

                    // Master fader & pan
                    smoothMasterGain += (targetMasterGain - smoothMasterGain) * 0.004f
                    mixL *= smoothMasterGain * masterPanL * 0.68f
                    mixR *= smoothMasterGain * masterPanR * 0.68f

                    val rawPeak = max(abs(mixL), abs(mixR))
                    if (rawPeak > blockPeak) blockPeak = rawPeak

                    // Soft limiter or hard clip
                    val finalL: Float
                    val finalR: Float
                    if (limiterOn) {
                        finalL = softLimit(mixL)
                        finalR = softLimit(mixR)
                    } else {
                        finalL = mixL.coerceIn(-1f, 1f)
                        finalR = mixR.coerceIn(-1f, 1f)
                    }

                    pcmBuffer[i * 2] = (finalL * 32767f).toInt().coerceIn(-32768, 32767).toShort()
                    pcmBuffer[i * 2 + 1] = (finalR * 32767f).toInt().coerceIn(-32768, 32767).toShort()

                    masterSqL += finalL * finalL
                    masterSqR += finalR * finalR

                    // Track 4 coarse band filters for real-time spectrum visualizer
                    val monoOut = (finalL + finalR) * 0.5f
                    specFilterState[0] += 0.02f * (monoOut - specFilterState[0])
                    specFilterState[1] += 0.08f * (monoOut - specFilterState[1])
                    specFilterState[2] += 0.25f * (monoOut - specFilterState[2])
                    specFilterState[3] += 0.55f * (monoOut - specFilterState[3])

                    val wIdx = (i * 48) / BUFFER_FRAMES
                    if (wIdx in 0..47) {
                        waveOut[wIdx] = monoOut
                    }

                    sampleCursor++
                }

                audioTrack.write(pcmBuffer, 0, pcmBuffer.size)

                meterTickCounter++
                if (meterTickCounter >= 3) {
                    meterTickCounter = 0
                    publishMeters(chEnergySq, masterSqL, masterSqR, blockPeak, waveOut)
                }
            }
        } catch (_: Throwable) {
            // Safely exit on interruption or audio device release
        } finally {
            try {
                audioTrack.pause()
                audioTrack.flush()
                audioTrack.release()
            } catch (_: Throwable) {
            }
            isRunning.set(false)
        }
    }

    private fun clearVoiceAndFxBuffers() {
        currentStep = -1
        samplesUntilNextStep = 0.0
        kickEnv = 0f; snareEnv = 0f; hatEnv = 0f
        bassEnv = 0f; padEnv = 0f; arpEnv = 0f; leadEnv = 0f
        combBufL.forEach { it.fill(0f) }
        combBufR.forEach { it.fill(0f) }
        delayBufL.fill(0f)
        delayBufR.fill(0f)
        eqLpL.fill(0f)
        eqLpR.fill(0f)
    }

    private fun triggerStep(step: Int, pattern: GroovePattern) {
        val barIdx = (step / 16) % 4
        val stepInBar = step % 16

        if (pattern.kick[stepInBar] > 0) {
            kickEnv = 1f
            kickPitchEnv = 1f
            kickPhase = 0.0
        }
        if (pattern.snare[stepInBar] > 0) {
            snareEnv = if (stepInBar == 15) 0.45f else 1f
            snareTonePhase = 0.0
        }
        when (pattern.hat[stepInBar]) {
            1 -> {
                hatEnv = 0.65f
                hatDecay = 0.9960f
            }
            2 -> {
                hatEnv = 0.85f
                hatDecay = 0.9990f
            }
        }

        val chord = pattern.chords[barIdx]
        if (stepInBar == 0) {
            for (v in 0 until 4) padFreqs[v] = chord[v]
            padEnv = 1f
        } else {
            padEnv = max(padEnv, 0.72f)
        }

        // Bass follows kick & groove root
        if (stepInBar == 0 || stepInBar == 6 || stepInBar == 10 || (stepInBar == 14 && barIdx == 3)) {
            bassTargetFreq = if (stepInBar == 14) pattern.bassRoots[barIdx] * 1.122 else pattern.bassRoots[barIdx]
            if (bassEnv < 0.05f) bassFreq = bassTargetFreq
            bassEnv = if (stepInBar == 0) 1f else 0.78f
        }

        // Arp
        val arpChoice = pattern.arpSteps[stepInBar]
        if (arpChoice >= 0) {
            arpFreq = if (arpChoice == 4) chord[0] * 4.0 else chord[arpChoice.coerceIn(0, 3)] * 2.0
            arpEnv = 1f
        }

        // Lead melody
        val leadNote = pattern.leadMidi[step]
        if (leadNote > 0) {
            leadTargetFreq = midiToHz(leadNote)
            if (leadEnv < 0.08f) leadFreq = leadTargetFreq
            leadEnv = 1f
        }
    }

    private fun renderKick(): Float {
        if (kickEnv < 0.0005f) return 0f
        val freq = 46.0 + 135.0 * kickPitchEnv.toDouble()
        kickPhase += TWO_PI * freq / SAMPLE_RATE
        if (kickPhase > TWO_PI) kickPhase -= TWO_PI
        val body = sin(kickPhase).toFloat()
        val click = if (kickPitchEnv > 0.82f) (nextNoise() * 0.25f) else 0f
        val out = (body + click) * kickEnv * 0.88f
        kickEnv *= 0.99942f
        kickPitchEnv *= 0.9980f
        return out
    }

    private fun renderDrums(): Float {
        var out = 0f
        if (snareEnv > 0.0005f) {
            snareTonePhase += TWO_PI * 185.0 / SAMPLE_RATE
            val tone = sin(snareTonePhase).toFloat() * 0.35f
            val n = nextNoise()
            snareLp += 0.32f * (n - snareLp)
            out += ((n - snareLp * 0.4f) * 0.65f + tone) * snareEnv * 0.58f
            snareEnv *= 0.99905f
        }
        if (hatEnv > 0.0005f) {
            val n = nextNoise()
            val hp = 0.86f * (hatHpOut + n - hatHpPrev)
            hatHpPrev = n
            hatHpOut = hp
            out += hp * hatEnv * 0.30f
            hatEnv *= hatDecay
        }
        return out
    }

    private fun renderBass(): Float {
        if (bassEnv < 0.0005f) return 0f
        bassFreq += (bassTargetFreq - bassFreq) * 0.01f
        bassPhase += TWO_PI * bassFreq / SAMPLE_RATE
        bassSubPhase += TWO_PI * (bassFreq * 0.5) / SAMPLE_RATE
        if (bassPhase > TWO_PI) bassPhase -= TWO_PI
        if (bassSubPhase > TWO_PI) bassSubPhase -= TWO_PI
        val saw = ((bassPhase / PI) - 1.0).toFloat()
        val sub = sin(bassPhase).toFloat() * 0.72f + sin(bassSubPhase).toFloat() * 0.18f
        bassLp += 0.055f * (saw - bassLp)
        val out = (sub + bassLp * 0.45f) * bassEnv * 0.70f
        bassEnv *= 0.99982f
        return out
    }

    private fun renderPadLeft(): Float {
        var sum = 0f
        for (v in 0 until 4) {
            padPhasesA[v] += TWO_PI * (padFreqs[v] * 0.997) / SAMPLE_RATE
            if (padPhasesA[v] > TWO_PI) padPhasesA[v] -= TWO_PI
            val s = ((padPhasesA[v] / PI) - 1.0).toFloat() * 0.5f + sin(padPhasesA[v]).toFloat() * 0.5f
            sum += s
        }
        padLpL += 0.045f * (sum * 0.25f - padLpL)
        return padLpL * padEnv * 0.42f
    }

    private fun renderPadRight(): Float {
        var sum = 0f
        for (v in 0 until 4) {
            padPhasesB[v] += TWO_PI * (padFreqs[v] * 1.003) / SAMPLE_RATE
            if (padPhasesB[v] > TWO_PI) padPhasesB[v] -= TWO_PI
            val s = ((padPhasesB[v] / PI) - 1.0).toFloat() * 0.5f + sin(padPhasesB[v]).toFloat() * 0.5f
            sum += s
        }
        padLpR += 0.045f * (sum * 0.25f - padLpR)
        padEnv *= 0.99997f
        return padLpR * padEnv * 0.42f
    }

    private fun renderArp(): Float {
        if (arpEnv < 0.0005f) return 0f
        arpPhase += TWO_PI * arpFreq / SAMPLE_RATE
        if (arpPhase > TWO_PI) arpPhase -= TWO_PI
        val tri = (2.0 * abs((arpPhase / PI) - 1.0) - 1.0).toFloat()
        val raw = tri * 0.7f + sin(arpPhase * 2.0).toFloat() * 0.3f
        val cutoff = (0.04f + arpEnv * 0.30f).coerceIn(0.03f, 0.45f)
        arpLp += cutoff * (raw - arpLp)
        val out = arpLp * arpEnv * 0.36f
        arpEnv *= 0.99925f
        return out
    }

    private fun renderLead(): Float {
        if (leadEnv < 0.0005f) return 0f
        leadFreq += (leadTargetFreq - leadFreq) * 0.008f
        leadVibPhase += TWO_PI * 5.2 / SAMPLE_RATE
        val vib = 1.0 + sin(leadVibPhase) * 0.004
        leadPhaseA += TWO_PI * leadFreq * vib / SAMPLE_RATE
        leadPhaseB += TWO_PI * (leadFreq * 1.004) * vib / SAMPLE_RATE
        if (leadPhaseA > TWO_PI) leadPhaseA -= TWO_PI
        if (leadPhaseB > TWO_PI) leadPhaseB -= TWO_PI
        val osc = sin(leadPhaseA).toFloat() * 0.65f + ((leadPhaseB / PI) - 1.0).toFloat() * 0.35f
        val cutoff = (0.06f + leadEnv * 0.22f).coerceIn(0.05f, 0.35f)
        leadLp += cutoff * (osc - leadLp)
        val out = leadLp * leadEnv * 0.38f
        leadEnv *= 0.99972f
        return out
    }

    private fun applyMaster5Band(input: Float, lp: FloatArray, gains: FloatArray): Float {
        lp[0] += eqCutoffs[0] * (input - lp[0])
        lp[1] += eqCutoffs[1] * (input - lp[1])
        lp[2] += eqCutoffs[2] * (input - lp[2])
        lp[3] += eqCutoffs[3] * (input - lp[3])
        val b0 = lp[0]
        val b1 = lp[1] - lp[0]
        val b2 = lp[2] - lp[1]
        val b3 = lp[3] - lp[2]
        val b4 = input - lp[3]
        return b0 * gains[0] + b1 * gains[1] + b2 * gains[2] + b3 * gains[3] + b4 * gains[4]
    }

    private fun softLimit(x: Float): Float {
        val threshold = 0.86f
        val ax = abs(x)
        if (ax <= threshold) return x
        val excess = ax - threshold
        val limited = threshold + (1f - exp((-excess * 6f).toDouble()).toFloat()) * (1f - threshold)
        return if (x >= 0f) limited else -limited
    }

    private fun publishMeters(
        chEnergySq: FloatArray,
        masterSqL: Float,
        masterSqR: Float,
        blockPeak: Float,
        waveOut: FloatArray
    ) {
        val levels = List(CHANNEL_COUNT) { idx ->
            val rms = sqrt(chEnergySq[idx] / BUFFER_FRAMES)
            val norm = (rms * 2.4f).coerceIn(0f, 1f)
            chPeaks[idx] = max(norm, chPeaks[idx] - 0.035f)
            norm
        }
        val mL = (sqrt(masterSqL / BUFFER_FRAMES) * 2.6f).coerceIn(0f, 1f)
        val mR = (sqrt(masterSqR / BUFFER_FRAMES) * 2.6f).coerceIn(0f, 1f)
        masterPeakL = max(mL, masterPeakL - 0.03f)
        masterPeakR = max(mR, masterPeakR - 0.03f)

        if (blockPeak >= 0.96f) clipHoldFrames = 14 else if (clipHoldFrames > 0) clipHoldFrames--

        // Build 16 responsive spectrum bars from the live stem RMS + master filter energies
        val rawBands = FloatArray(16)
        val kick = levels[0]
        val drums = levels[1]
        val bass = levels[2]
        val pad = levels[3]
        val arp = levels[4]
        val lead = levels[5]
        val masterScale = max(0.15f, (mL + mR) * 0.5f + 0.1f)
        rawBands[0] = (kick * 0.9f + bass * 0.4f)
        rawBands[1] = (kick * 0.85f + bass * 0.85f)
        rawBands[2] = (bass * 0.95f + kick * 0.45f)
        rawBands[3] = (bass * 0.65f + pad * 0.45f)
        rawBands[4] = (pad * 0.72f + bass * 0.35f + drums * 0.25f)
        rawBands[5] = (pad * 0.82f + drums * 0.4f)
        rawBands[6] = (pad * 0.75f + lead * 0.5f + drums * 0.35f)
        rawBands[7] = (lead * 0.78f + pad * 0.65f)
        rawBands[8] = (lead * 0.92f + arp * 0.45f)
        rawBands[9] = (lead * 0.82f + arp * 0.65f)
        rawBands[10] = (arp * 0.88f + lead * 0.55f + drums * 0.3f)
        rawBands[11] = (arp * 0.95f + drums * 0.45f)
        rawBands[12] = (drums * 0.75f + arp * 0.65f)
        rawBands[13] = (drums * 0.88f + arp * 0.35f)
        rawBands[14] = (drums * 0.72f + abs(specFilterState[3]) * 1.4f)
        rawBands[15] = (drums * 0.55f + abs(specFilterState[2]) * 1.1f)

        val eqBands = paramsRef.get().master.eqBandsDb
        for (b in 0 until 16) {
            val eqIdx = (b * 5) / 16
            val eqBoost = dbToLinear(eqBands.getOrElse(eqIdx) { 0f }).coerceIn(0.4f, 1.8f)
            val target = (rawBands[b] * eqBoost * min(1.25f, masterScale * 1.6f)).coerceIn(0f, 1f)
            specSmooth[b] = if (target > specSmooth[b]) {
                specSmooth[b] * 0.35f + target * 0.65f
            } else {
                specSmooth[b] * 0.78f + target * 0.22f
            }
        }

        val step = max(0, currentStep)
        _meters.value = MixerMeterSnapshot(
            channelLevels = levels,
            channelPeaks = chPeaks.toList(),
            masterLeft = mL,
            masterRight = mR,
            masterPeakLeft = masterPeakL,
            masterPeakRight = masterPeakR,
            isClipping = clipHoldFrames > 0,
            spectrumBands = specSmooth.toList(),
            waveform = waveOut.toList(),
            bar = ((step / 16) % 4) + 1,
            beat = ((step % 16) / 4) + 1
        )
    }

    private fun nextNoise(): Float {
        rngState = rngState * 6364136223846793005L + 1442695040888963407L
        val bits = ((rngState ushr 33) and 0x7FFFFFFFL).toInt()
        return (bits.toFloat() / 0x3FFFFFFFL.toFloat()) - 1f
    }

    private fun dbToLinear(db: Float): Float = 10.0.pow(db.coerceIn(-12f, 12f) / 20.0).toFloat()

    private fun midiToHz(midi: Int): Double = 440.0 * 2.0.pow((midi - 69) / 12.0)

    private fun midiChord(a: Int, b: Int, c: Int, d: Int): DoubleArray =
        doubleArrayOf(midiToHz(a), midiToHz(b), midiToHz(c), midiToHz(d))
}
