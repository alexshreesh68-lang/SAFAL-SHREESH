package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Process
import com.example.model.GuitarTone
import com.example.model.PianoTone
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.tanh

/**
 * Low-latency 16-voice polyphonic stereo PCM synthesizer for Piano and Guitar MIDI.
 * - Piano voices: multi-harmonic additive Grand Piano, FM-bell Electric Rhodes with tremolo,
 *   and detuned Future Synth with velocity-sensitive brightness & sustain pedal.
 * - Guitar voices: real Karplus-Strong physical-modeling plucked string waveguide with
 *   Acoustic Nylon, Steel Studio, and Electric Clean damping/brightness profiles.
 */
class MidiSynthEngine {

    companion object {
        private const val SAMPLE_RATE = 44100
        private const val BUFFER_FRAMES = 256
        private const val MAX_VOICES = 16
        private const val MAX_KS_LEN = 2048
        private const val TWO_PI = 2.0 * PI
    }

    private sealed interface MidiCmd {
        data class PianoOn(val note: Int, val velocity: Float, val tone: PianoTone) : MidiCmd
        data class PianoOff(val note: Int) : MidiCmd
        data class GuitarPluck(val stringIdx: Int, val note: Int, val velocity: Float, val tone: GuitarTone) : MidiCmd
        data class Sustain(val down: Boolean) : MidiCmd
        data class Click(val accent: Boolean) : MidiCmd
        data object Panic : MidiCmd
    }

    private data class GlobalSettings(
        val volume: Float = 0.85f,
        val reverb: Float = 0.28f
    )

    private class Voice {
        var active = false
        var isGuitar = false
        var midiNote = -1
        var stringIdx = -1
        var age = 0L
        var velocity = 0.8f
        var panL = 0.707f
        var panR = 0.707f

        // Piano state
        var pianoTone = PianoTone.GRAND
        var phase1 = 0.0
        var phase2 = 0.0
        var phase3 = 0.0
        var phase4 = 0.0
        var freq = 440.0
        var env = 0f
        var brightness = 1f
        var hammerEnv = 0f
        var released = false
        var sustained = false
        var tremPhase = 0.0
        var lpState = 0f

        // Karplus-Strong guitar waveguide state
        var guitarTone = GuitarTone.ACOUSTIC
        val ksBuf = FloatArray(MAX_KS_LEN)
        var ksLen = 200
        var ksIdx = 0
        var ksPrev = 0f
        var ksDamp = 0.9965f
        var ksBright = 0.5f
        var ksAgeSamples = 0
    }

    private val commands = ConcurrentLinkedQueue<MidiCmd>()
    private val settingsRef = AtomicReference(GlobalSettings())
    private val isRunning = AtomicBoolean(false)
    private var thread: Thread? = null

    private val voices = Array(MAX_VOICES) { Voice() }
    private var voiceCounter = 0L
    private var sustainDown = false
    private var rng = 0x123456789ABCDEF1L

    // Metronome click
    private var clickEnv = 0f
    private var clickPhase = 0.0
    private var clickFreq = 1200.0

    // Shared 4-comb stereo reverb
    private val combLenL = intArrayOf(1481, 1699, 1933, 2179)
    private val combLenR = intArrayOf(1511, 1723, 1973, 2207)
    private val combL = Array(4) { FloatArray(combLenL[it]) }
    private val combR = Array(4) { FloatArray(combLenR[it]) }
    private val combIdxL = IntArray(4)
    private val combIdxR = IntArray(4)
    private val combDampL = FloatArray(4)
    private val combDampR = FloatArray(4)

    fun updateSettings(volume: Float, reverb: Float) {
        settingsRef.set(GlobalSettings(volume.coerceIn(0f, 1f), reverb.coerceIn(0f, 1f)))
    }

    fun noteOnPiano(note: Int, velocity: Float = 0.85f, tone: PianoTone = PianoTone.GRAND) {
        ensureStarted()
        commands.offer(MidiCmd.PianoOn(note.coerceIn(21, 108), velocity.coerceIn(0.05f, 1f), tone))
    }

    fun noteOffPiano(note: Int) {
        if (!isRunning.get()) return
        commands.offer(MidiCmd.PianoOff(note.coerceIn(21, 108)))
    }

    fun pluckGuitar(stringIdx: Int, note: Int, velocity: Float = 0.88f, tone: GuitarTone = GuitarTone.ACOUSTIC) {
        ensureStarted()
        commands.offer(
            MidiCmd.GuitarPluck(
                stringIdx = stringIdx.coerceIn(0, 5),
                note = note.coerceIn(36, 96),
                velocity = velocity.coerceIn(0.05f, 1f),
                tone = tone
            )
        )
    }

    fun setSustain(down: Boolean) {
        if (!isRunning.get()) return
        commands.offer(MidiCmd.Sustain(down))
    }

    fun triggerMetronomeClick(accent: Boolean) {
        ensureStarted()
        commands.offer(MidiCmd.Click(accent))
    }

    fun allNotesOff() {
        if (!isRunning.get()) return
        commands.offer(MidiCmd.Panic)
    }

    fun release() {
        isRunning.set(false)
        thread?.interrupt()
        thread = null
        commands.clear()
    }

    private fun ensureStarted() {
        if (isRunning.compareAndSet(false, true)) {
            val t = Thread({ audioLoop() }, "AlexStudioMidiSynth")
            thread = t
            t.start()
        }
    }

    private fun audioLoop() {
        try {
            Process.setThreadPriority(Process.THREAD_PRIORITY_AUDIO)
        } catch (_: Throwable) {
        }

        val minBytes = AudioTrack.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_OUT_STEREO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(BUFFER_FRAMES * 8)

        val track = try {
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
                .setBufferSizeInBytes(minBytes)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
        } catch (_: Throwable) {
            isRunning.set(false)
            return
        }

        val pcm = ShortArray(BUFFER_FRAMES * 2)
        var silentBlocks = 0

        try {
            track.play()
            while (isRunning.get() && !Thread.currentThread().isInterrupted) {
                drainCommands()

                val settings = settingsRef.get()
                val masterVol = settings.volume * 0.65f
                val revAmt = settings.reverb * 0.42f

                var anySound = clickEnv > 0.0005f
                for (v in voices) {
                    if (v.active) {
                        anySound = true
                        break
                    }
                }

                if (!anySound && silentBlocks > 450) {
                    // Gently idle when completely silent for ~2.5s
                    try {
                        Thread.sleep(10)
                    } catch (_: InterruptedException) {
                        break
                    }
                    continue
                }
                if (anySound) silentBlocks = 0 else silentBlocks++

                for (i in 0 until BUFFER_FRAMES) {
                    var sumL = 0f
                    var sumR = 0f

                    for (v in voices) {
                        if (!v.active) continue
                        val sample = if (v.isGuitar) renderGuitar(v) else renderPiano(v)
                        sumL += sample * v.panL
                        sumR += sample * v.panR
                    }

                    // Metronome click
                    if (clickEnv > 0.0005f) {
                        clickPhase += TWO_PI * clickFreq / SAMPLE_RATE
                        val c = sin(clickPhase).toFloat() * clickEnv * 0.35f
                        sumL += c
                        sumR += c
                        clickEnv *= 0.9962f
                    }

                    // Stereo comb reverb
                    var rvL = 0f
                    var rvR = 0f
                    val fb = 0.72f
                    for (k in 0 until 4) {
                        val iL = combIdxL[k]
                        val oL = combL[k][iL]
                        combDampL[k] = oL * 0.74f + combDampL[k] * 0.26f
                        combL[k][iL] = (sumL * 0.35f + combDampL[k] * fb).coerceIn(-1.5f, 1.5f)
                        combIdxL[k] = (iL + 1) % combLenL[k]
                        rvL += oL

                        val iR = combIdxR[k]
                        val oR = combR[k][iR]
                        combDampR[k] = oR * 0.74f + combDampR[k] * 0.26f
                        combR[k][iR] = (sumR * 0.35f + combDampR[k] * fb).coerceIn(-1.5f, 1.5f)
                        combIdxR[k] = (iR + 1) % combLenR[k]
                        rvR += oR
                    }

                    val outL = softLimit((sumL + rvL * 0.25f * revAmt) * masterVol)
                    val outR = softLimit((sumR + rvR * 0.25f * revAmt) * masterVol)

                    pcm[i * 2] = (outL * 32767f).toInt().coerceIn(-32768, 32767).toShort()
                    pcm[i * 2 + 1] = (outR * 32767f).toInt().coerceIn(-32768, 32767).toShort()
                }

                track.write(pcm, 0, pcm.size)
            }
        } catch (_: Throwable) {
        } finally {
            try {
                track.pause()
                track.flush()
                track.release()
            } catch (_: Throwable) {
            }
            isRunning.set(false)
        }
    }

    private fun drainCommands() {
        while (true) {
            val cmd = commands.poll() ?: break
            when (cmd) {
                is MidiCmd.PianoOn -> startPianoVoice(cmd.note, cmd.velocity, cmd.tone)
                is MidiCmd.PianoOff -> releasePianoNote(cmd.note)
                is MidiCmd.GuitarPluck -> startGuitarVoice(cmd.stringIdx, cmd.note, cmd.velocity, cmd.tone)
                is MidiCmd.Sustain -> {
                    sustainDown = cmd.down
                    if (!sustainDown) {
                        for (v in voices) {
                            if (v.active && !v.isGuitar && v.sustained) {
                                v.sustained = false
                                v.released = true
                            }
                        }
                    }
                }
                is MidiCmd.Click -> {
                    clickEnv = if (cmd.accent) 1.0f else 0.55f
                    clickFreq = if (cmd.accent) 1480.0 else 980.0
                    clickPhase = 0.0
                }
                is MidiCmd.Panic -> {
                    sustainDown = false
                    for (v in voices) v.active = false
                }
            }
        }
    }

    private fun allocateVoice(matchString: Int = -1, matchPianoNote: Int = -1): Voice {
        if (matchString >= 0) {
            // Monophonic per guitar string for authentic realism
            voices.firstOrNull { it.active && it.isGuitar && it.stringIdx == matchString }?.let { return it }
        }
        if (matchPianoNote >= 0) {
            voices.firstOrNull { it.active && !it.isGuitar && it.midiNote == matchPianoNote }?.let { return it }
        }
        voices.firstOrNull { !it.active }?.let { return it }
        return voices.minBy { it.age }
    }

    private fun startPianoVoice(note: Int, velocity: Float, tone: PianoTone) {
        val v = allocateVoice(matchPianoNote = note)
        v.active = true
        v.isGuitar = false
        v.midiNote = note
        v.stringIdx = -1
        v.age = ++voiceCounter
        v.velocity = velocity
        v.pianoTone = tone
        v.freq = 440.0 * 2.0.pow((note - 69) / 12.0)
        v.phase1 = 0.0
        v.phase2 = 0.0
        v.phase3 = 0.0
        v.phase4 = 0.0
        v.env = 1.0f
        v.brightness = 1.0f
        v.hammerEnv = 1.0f
        v.released = false
        v.sustained = false
        v.tremPhase = 0.0
        v.lpState = 0f

        // Natural piano stereo spread (bass slightly left, treble slightly right)
        val pan = ((note - 60) / 36f).coerceIn(-0.45f, 0.45f)
        val angle = (pan + 1f) * (PI / 4.0)
        v.panL = cos(angle).toFloat()
        v.panR = sin(angle).toFloat()
    }

    private fun releasePianoNote(note: Int) {
        for (v in voices) {
            if (v.active && !v.isGuitar && v.midiNote == note) {
                if (sustainDown) {
                    v.sustained = true
                } else {
                    v.released = true
                }
            }
        }
    }

    private fun startGuitarVoice(stringIdx: Int, note: Int, velocity: Float, tone: GuitarTone) {
        val v = allocateVoice(matchString = stringIdx)
        val freq = 440.0 * 2.0.pow((note - 69) / 12.0)
        val period = (SAMPLE_RATE / freq).toInt().coerceIn(32, MAX_KS_LEN - 1)

        v.active = true
        v.isGuitar = true
        v.midiNote = note
        v.stringIdx = stringIdx
        v.age = ++voiceCounter
        v.velocity = velocity
        v.guitarTone = tone
        v.ksLen = period
        v.ksIdx = 0
        v.ksPrev = 0f
        v.ksAgeSamples = 0

        // Seed delay line with shaped pick/finger excitation noise (smooth for nylon, crisp for steel/electric)
        val smoothCoeff = when (tone) {
            GuitarTone.ACOUSTIC -> 0.28f
            GuitarTone.STEEL -> 0.72f
            GuitarTone.ELECTRIC -> 0.85f
        }
        v.ksDamp = when (tone) {
            GuitarTone.ACOUSTIC -> 0.9958f
            GuitarTone.STEEL -> 0.9972f
            GuitarTone.ELECTRIC -> 0.9978f
        }
        v.ksBright = when (tone) {
            GuitarTone.ACOUSTIC -> 0.44f
            GuitarTone.STEEL -> 0.56f
            GuitarTone.ELECTRIC -> 0.64f
        }

        var lp = 0f
        for (i in 0 until period) {
            val n = nextNoise()
            lp += smoothCoeff * (n - lp)
            val pluckShape = sin(PI * i.toDouble() / period).toFloat() * 0.45f + 0.55f
            v.ksBuf[i] = lp * velocity * pluckShape * 0.95f
        }

        // Remove DC offset from excitation burst
        var mean = 0f
        for (i in 0 until period) mean += v.ksBuf[i]
        mean /= period
        for (i in 0 until period) v.ksBuf[i] -= mean

        // Subtle stereo spread across the 6 strings (low E slightly left, high e slightly right)
        val pan = ((stringIdx - 2.5f) / 2.5f) * 0.36f
        val angle = (pan + 1f) * (PI / 4.0)
        v.panL = cos(angle).toFloat()
        v.panR = sin(angle).toFloat()
    }

    private fun renderPiano(v: Voice): Float {
        val inc = TWO_PI * v.freq / SAMPLE_RATE
        v.phase1 += inc
        if (v.phase1 > TWO_PI) v.phase1 -= TWO_PI

        val raw = when (v.pianoTone) {
            PianoTone.GRAND -> {
                v.phase2 += inc * 2.0006
                v.phase3 += inc * 3.0018
                v.phase4 += inc * 4.0035
                if (v.phase2 > TWO_PI) v.phase2 -= TWO_PI
                if (v.phase3 > TWO_PI) v.phase3 -= TWO_PI
                if (v.phase4 > TWO_PI) v.phase4 -= TWO_PI
                val b = v.brightness
                val h1 = sin(v.phase1).toFloat()
                val h2 = sin(v.phase2).toFloat() * 0.42f * b
                val h3 = sin(v.phase3).toFloat() * 0.22f * b * b
                val h4 = sin(v.phase4).toFloat() * 0.11f * b * b
                val hammer = nextNoise() * v.hammerEnv * 0.08f
                v.hammerEnv *= 0.988f
                v.brightness *= 0.99993f
                (h1 + h2 + h3 + h4 + hammer) * 0.56f
            }
            PianoTone.ELECTRIC -> {
                v.phase2 += inc * 2.0
                v.phase3 += inc * 7.0
                v.tremPhase += TWO_PI * 4.6 / SAMPLE_RATE
                if (v.phase2 > TWO_PI) v.phase2 -= TWO_PI
                if (v.phase3 > TWO_PI) v.phase3 -= TWO_PI
                val tine = sin(v.phase3).toFloat() * v.hammerEnv * 0.28f
                val body = sin(v.phase1 + tine.toDouble()).toFloat() * 0.78f +
                    sin(v.phase2).toFloat() * 0.22f * v.brightness
                val trem = 0.88f + 0.12f * sin(v.tremPhase).toFloat()
                v.hammerEnv *= 0.9985f
                v.brightness *= 0.99995f
                body * trem * 0.62f
            }
            PianoTone.FUTURE_SYNTH -> {
                v.phase2 += inc * 1.005
                v.phase3 += inc * 0.995
                if (v.phase2 > TWO_PI) v.phase2 -= TWO_PI
                if (v.phase3 > TWO_PI) v.phase3 -= TWO_PI
                val s1 = ((v.phase1 / PI) - 1.0).toFloat()
                val s2 = ((v.phase2 / PI) - 1.0).toFloat()
                val s3 = sin(v.phase3).toFloat()
                val mix = (s1 + s2) * 0.35f + s3 * 0.45f
                val cutoff = (0.06f + v.brightness * 0.38f).coerceIn(0.05f, 0.5f)
                v.lpState += cutoff * (mix - v.lpState)
                v.brightness *= 0.99991f
                v.lpState * 0.60f
            }
        }

        val out = raw * v.env * v.velocity
        val decay = if (v.released) 0.99905f else {
            // Higher notes decay slightly faster like a real acoustic piano
            val pitchFactor = ((v.midiNote - 48) / 48f).coerceIn(0f, 1f)
            0.999955f - pitchFactor * 0.000045f
        }
        v.env *= decay
        if (v.env < 0.0006f) v.active = false
        return out
    }

    private fun renderGuitar(v: Voice): Float {
        val idx = v.ksIdx
        val current = v.ksBuf[idx]
        val filtered = (current * v.ksBright + v.ksPrev * (1f - v.ksBright)) * v.ksDamp
        v.ksPrev = current
        v.ksBuf[idx] = filtered
        v.ksIdx = if (idx + 1 >= v.ksLen) 0 else idx + 1
        v.ksAgeSamples++

        if (v.ksAgeSamples > SAMPLE_RATE * 3.5f || (v.ksAgeSamples > SAMPLE_RATE / 3 && abs(current) < 0.0004f)) {
            v.active = false
        }
        return if (v.guitarTone == GuitarTone.ELECTRIC) {
            tanh((current * 1.35).toDouble()).toFloat() * 0.72f
        } else {
            current * 0.85f
        }
    }

    private fun softLimit(x: Float): Float {
        val ax = abs(x)
        if (ax <= 0.88f) return x
        val limited = 0.88f + (1f - exp((-(ax - 0.88f) * 6f).toDouble()).toFloat()) * 0.12f
        return if (x >= 0f) limited else -limited
    }

    private fun nextNoise(): Float {
        rng = rng * 6364136223846793005L + 1442695040888963407L
        val bits = ((rng ushr 33) and 0x7FFFFFFFL).toInt()
        return (bits.toFloat() / 0x3FFFFFFFL.toFloat()) - 1f
    }
}
