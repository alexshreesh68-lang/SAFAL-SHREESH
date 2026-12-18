package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.PresetReverb
import android.net.Uri
import android.provider.OpenableColumns
import com.example.model.MasterBusState
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Plays any user-selected local audio file (via zero-permission OpenDocument URI)
 * and attaches real Android hardware [Equalizer], [BassBoost], and [PresetReverb]
 * when supported by the device audio pipeline.
 */
class LocalTrackPlayer(private val context: Context) {

    private var mediaPlayer: MediaPlayer? = null
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var presetReverb: PresetReverb? = null

    var hardwareFxSupported: Boolean = false
        private set

    fun load(
        uri: Uri,
        master: MasterBusState,
        onPrepared: (displayName: String, durationMs: Int, fxSupported: Boolean) -> Unit,
        onCompletion: () -> Unit,
        onError: () -> Unit
    ) {
        release()
        val displayName = resolveDisplayName(uri)
        try {
            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                setDataSource(context, uri)
                setOnPreparedListener { mp ->
                    attachEffects(mp.audioSessionId)
                    applyMaster(master)
                    onPrepared(displayName, mp.duration.coerceAtLeast(0), hardwareFxSupported)
                }
                setOnCompletionListener { onCompletion() }
                setOnErrorListener { _, _, _ ->
                    onError()
                    true
                }
                prepareAsync()
            }
            mediaPlayer = player
        } catch (_: Throwable) {
            release()
            onError()
        }
    }

    private fun attachEffects(sessionId: Int) {
        var anyOk = false
        try {
            equalizer = Equalizer(0, sessionId).apply { enabled = true }
            anyOk = true
        } catch (_: Throwable) {
            equalizer = null
        }
        try {
            bassBoost = BassBoost(0, sessionId).apply { enabled = true }
            anyOk = true
        } catch (_: Throwable) {
            bassBoost = null
        }
        try {
            presetReverb = PresetReverb(0, sessionId).apply { enabled = true }
            anyOk = true
        } catch (_: Throwable) {
            presetReverb = null
        }
        hardwareFxSupported = anyOk
    }

    fun applyMaster(master: MasterBusState) {
        val player = mediaPlayer ?: return
        try {
            val vol = master.linearGain.coerceIn(0f, 1f)
            val angle = (master.pan.coerceIn(-1f, 1f) + 1f) * (PI / 4.0)
            val left = (vol * cos(angle)).toFloat().coerceIn(0f, 1f)
            val right = (vol * sin(angle)).toFloat().coerceIn(0f, 1f)
            player.setVolume(left, right)
        } catch (_: Throwable) {
        }

        try {
            equalizer?.let { eq ->
                val count = eq.numberOfBands.toInt()
                val range = eq.bandLevelRange
                val minLevel = range[0].toInt()
                val maxLevel = range[1].toInt()
                for (band in 0 until count) {
                    val mappedIdx = ((band * 5) / count.coerceAtLeast(1)).coerceIn(0, 4)
                    val db = master.eqBandsDb.getOrElse(mappedIdx) { 0f }
                    val millibels = (db * 100f).toInt().coerceIn(minLevel, maxLevel).toShort()
                    eq.setBandLevel(band.toShort(), millibels)
                }
            }
        } catch (_: Throwable) {
        }

        try {
            bassBoost?.let { bb ->
                if (bb.strengthSupported) {
                    val strength = (master.bassBoost.coerceIn(0f, 1f) * 1000f).toInt().toShort()
                    bb.setStrength(strength)
                }
            }
        } catch (_: Throwable) {
        }

        try {
            presetReverb?.let { rv ->
                rv.preset = when {
                    master.reverb < 0.10f -> PresetReverb.PRESET_NONE
                    master.reverb < 0.30f -> PresetReverb.PRESET_SMALLROOM
                    master.reverb < 0.55f -> PresetReverb.PRESET_MEDIUMROOM
                    master.reverb < 0.78f -> PresetReverb.PRESET_LARGEHALL
                    else -> PresetReverb.PRESET_PLATE
                }
            }
        } catch (_: Throwable) {
        }
    }

    fun play() {
        try {
            mediaPlayer?.let { if (!it.isPlaying) it.start() }
        } catch (_: Throwable) {
        }
    }

    fun pause() {
        try {
            mediaPlayer?.let { if (it.isPlaying) it.pause() }
        } catch (_: Throwable) {
        }
    }

    fun stopAndResetPosition() {
        try {
            mediaPlayer?.let {
                if (it.isPlaying) it.pause()
                it.seekTo(0)
            }
        } catch (_: Throwable) {
        }
    }

    fun seekTo(ms: Int) {
        try {
            mediaPlayer?.seekTo(ms.coerceAtLeast(0))
        } catch (_: Throwable) {
        }
    }

    fun currentPositionMs(): Int = try {
        mediaPlayer?.currentPosition ?: 0
    } catch (_: Throwable) {
        0
    }

    fun isPlaying(): Boolean = try {
        mediaPlayer?.isPlaying == true
    } catch (_: Throwable) {
        false
    }

    fun release() {
        try { presetReverb?.release() } catch (_: Throwable) {}
        try { bassBoost?.release() } catch (_: Throwable) {}
        try { equalizer?.release() } catch (_: Throwable) {}
        try { mediaPlayer?.release() } catch (_: Throwable) {}
        presetReverb = null
        bassBoost = null
        equalizer = null
        mediaPlayer = null
        hardwareFxSupported = false
    }

    private fun resolveDisplayName(uri: Uri): String {
        try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) {
                            val name = cursor.getString(idx)
                            if (!name.isNullOrBlank()) return name
                        }
                    }
                }
        } catch (_: Throwable) {
        }
        return uri.lastPathSegment?.substringAfterLast('/')?.ifBlank { "Studio Track" } ?: "Studio Track"
    }
}
