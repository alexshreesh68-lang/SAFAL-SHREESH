package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.EqPreset
import com.example.model.MasterBusState
import com.example.model.SocialPlatform
import com.example.model.StudioCatalog
import com.example.model.StudioContactInfo
import com.example.model.StudioGroove
import com.example.model.YouTubeSong
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.studioDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "alex_music_studio_prefs"
)

data class SavedStudioPreferences(
    val socialLinks: Map<SocialPlatform, String>,
    val groove: StudioGroove,
    val bpm: Int,
    val masterFader: Float,
    val reverb: Float,
    val delay: Float,
    val warmth: Float,
    val bassBoost: Float,
    val limiterEnabled: Boolean,
    val eqBandsDb: List<Float>,
    val eqPresetId: String,
    val unifiedStageDefault: Boolean,
    val youtubeSongs: List<YouTubeSong>
)

class StudioPreferencesRepository(private val context: Context) {

    private object Keys {
        val GROOVE = stringPreferencesKey("mixer_groove")
        val BPM = intPreferencesKey("mixer_bpm")
        val MASTER_FADER = floatPreferencesKey("mixer_master_fader")
        val REVERB = floatPreferencesKey("mixer_reverb")
        val DELAY = floatPreferencesKey("mixer_delay")
        val WARMTH = floatPreferencesKey("mixer_warmth")
        val BASS_BOOST = floatPreferencesKey("mixer_bass_boost")
        val LIMITER = booleanPreferencesKey("mixer_limiter")
        val EQ_PRESET = stringPreferencesKey("mixer_eq_preset")
        val EQ_BANDS = stringPreferencesKey("mixer_eq_bands")
        val UNIFIED_STAGE = booleanPreferencesKey("gallery_unified_stage")

        fun social(platform: SocialPlatform) = stringPreferencesKey("social_${platform.key}")
        fun ytTitle(slot: Int) = stringPreferencesKey("yt_title_$slot")
        fun ytUrl(slot: Int) = stringPreferencesKey("yt_url_$slot")
    }

    val preferencesFlow: Flow<SavedStudioPreferences> = context.studioDataStore.data
        .catch { exception ->
            if (exception is IOException) emit(androidx.datastore.preferences.core.emptyPreferences())
            else throw exception
        }
        .map { prefs ->
            val links = SocialPlatform.entries.associateWith { platform ->
                val saved = prefs[Keys.social(platform)].orEmpty()
                if (platform == SocialPlatform.WHATSAPP && saved.isBlank()) {
                    StudioContactInfo.PHONE_E164
                } else {
                    saved
                }
            }
            val groove = StudioGroove.entries.firstOrNull { it.id == prefs[Keys.GROOVE] }
                ?: StudioGroove.KATHMANDU_MIDNIGHT
            val parsedBands = prefs[Keys.EQ_BANDS]
                ?.split(",")
                ?.mapNotNull { it.toFloatOrNull()?.coerceIn(-12f, 12f) }
                ?.takeIf { it.size == 5 }
                ?: EqPreset.FLAT.bandsDb

            val ytSongs = StudioCatalog.defaultYouTubeSongs.map { def ->
                val savedTitle = prefs[Keys.ytTitle(def.slot)].orEmpty().trim()
                val savedUrl = prefs[Keys.ytUrl(def.slot)].orEmpty().trim()
                def.copy(
                    title = savedTitle.ifBlank { def.title },
                    rawUrl = savedUrl
                )
            }

            SavedStudioPreferences(
                socialLinks = links,
                groove = groove,
                bpm = (prefs[Keys.BPM] ?: groove.defaultBpm).coerceIn(70, 150),
                masterFader = (prefs[Keys.MASTER_FADER] ?: 0.80f).coerceIn(0f, 1f),
                reverb = (prefs[Keys.REVERB] ?: 0.28f).coerceIn(0f, 1f),
                delay = (prefs[Keys.DELAY] ?: 0.20f).coerceIn(0f, 1f),
                warmth = (prefs[Keys.WARMTH] ?: 0.14f).coerceIn(0f, 1f),
                bassBoost = (prefs[Keys.BASS_BOOST] ?: 0.20f).coerceIn(0f, 1f),
                limiterEnabled = prefs[Keys.LIMITER] ?: true,
                eqBandsDb = parsedBands,
                eqPresetId = prefs[Keys.EQ_PRESET] ?: EqPreset.FLAT.id,
                unifiedStageDefault = prefs[Keys.UNIFIED_STAGE] ?: true,
                youtubeSongs = ytSongs
            )
        }

    suspend fun saveSocialLinks(links: Map<SocialPlatform, String>) {
        context.studioDataStore.edit { prefs ->
            links.forEach { (platform, value) ->
                val trimmed = value.trim()
                if (trimmed.isEmpty()) {
                    prefs.remove(Keys.social(platform))
                } else {
                    prefs[Keys.social(platform)] = trimmed
                }
            }
        }
    }

    suspend fun saveMixerState(groove: StudioGroove, bpm: Int, master: MasterBusState) {
        context.studioDataStore.edit { prefs ->
            prefs[Keys.GROOVE] = groove.id
            prefs[Keys.BPM] = bpm.coerceIn(70, 150)
            prefs[Keys.MASTER_FADER] = master.fader.coerceIn(0f, 1f)
            prefs[Keys.REVERB] = master.reverb.coerceIn(0f, 1f)
            prefs[Keys.DELAY] = master.delay.coerceIn(0f, 1f)
            prefs[Keys.WARMTH] = master.warmth.coerceIn(0f, 1f)
            prefs[Keys.BASS_BOOST] = master.bassBoost.coerceIn(0f, 1f)
            prefs[Keys.LIMITER] = master.limiterEnabled
            prefs[Keys.EQ_PRESET] = master.activePreset?.id ?: "custom"
            prefs[Keys.EQ_BANDS] = master.eqBandsDb.joinToString(",")
        }
    }

    suspend fun saveUnifiedStage(enabled: Boolean) {
        context.studioDataStore.edit { prefs ->
            prefs[Keys.UNIFIED_STAGE] = enabled
        }
    }

    suspend fun saveYouTubeSongs(songs: List<Pair<String, String>>) {
        context.studioDataStore.edit { prefs ->
            songs.take(3).forEachIndexed { idx, (title, url) ->
                val cleanTitle = title.trim()
                val cleanUrl = url.trim()
                if (cleanTitle.isEmpty()) prefs.remove(Keys.ytTitle(idx)) else prefs[Keys.ytTitle(idx)] = cleanTitle
                if (cleanUrl.isEmpty()) prefs.remove(Keys.ytUrl(idx)) else prefs[Keys.ytUrl(idx)] = cleanUrl
            }
        }
    }
}
