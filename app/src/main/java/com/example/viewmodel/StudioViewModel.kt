package com.example.viewmodel

import android.app.Application
import android.net.Uri
import android.os.SystemClock
import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.audio.HardwareMidiBridge
import com.example.audio.LocalTrackPlayer
import com.example.audio.MidiSynthEngine
import com.example.audio.StudioDspEngine
import com.example.data.StudioPreferencesRepository
import com.example.model.EqPreset
import com.example.model.GuitarChord
import com.example.model.GuitarTone
import com.example.model.LocalTrackState
import com.example.model.MasterBusState
import com.example.model.MidiInstrumentType
import com.example.model.MidiRecordedEvent
import com.example.model.MidiViewMode
import com.example.model.MixerChannelState
import com.example.model.MixerMeterSnapshot
import com.example.model.MixerMode
import com.example.model.PhotoCategory
import com.example.model.PianoTone
import com.example.model.SocialPlatform
import com.example.model.StudioCatalog
import com.example.model.StudioContactInfo
import com.example.model.StudioGroove
import com.example.model.YouTubeSong
import com.example.model.midiNoteName
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

@Immutable
data class BookingDraft(
    val name: String = "",
    val senderContact: String = "",
    val selectedServiceTitle: String = StudioCatalog.services.first().title,
    val message: String = "",
    val includeMixerVibe: Boolean = false,
    val nameError: Boolean = false,
    val messageError: Boolean = false
)

@Immutable
data class MidiStudioState(
    val viewMode: MidiViewMode = MidiViewMode.DUAL,
    val pianoTone: PianoTone = PianoTone.GRAND,
    val guitarTone: GuitarTone = GuitarTone.ACOUSTIC,
    val baseOctave: Int = 3, // C3..C5
    val fretOffset: Int = 0, // 0, 3, 5, 7
    val sustain: Boolean = false,
    val chordAssist: Boolean = false,
    val selectedChord: GuitarChord = StudioCatalog.guitarChords.first { it.name == "Em" },
    val activePianoNotes: Set<Int> = emptySet(),
    val stringPulseTicks: List<Long> = List(6) { 0L },
    val volume: Float = 0.85f,
    val reverb: Float = 0.30f,
    val lastNoteLabel: String = "READY",
    val connectedDeviceName: String? = null,
    val isRecording: Boolean = false,
    val isPlayingLoop: Boolean = false,
    val recordedNoteCount: Int = 0,
    val metronomeEnabled: Boolean = false
)

@Immutable
data class StudioUiState(
    val selectedZoneIndex: Int = 0,
    val selectedCategory: PhotoCategory = PhotoCategory.ALL,
    val unifiedStudioStage: Boolean = true,
    val lightboxPhotoId: String? = null,
    val youtubeSongs: List<YouTubeSong> = StudioCatalog.defaultYouTubeSongs,
    val activeYouTubeSlot: Int? = null,
    val isDesktopLandscapeForced: Boolean = false,
    val mixerMode: MixerMode = MixerMode.STEM_SYNTH,
    val selectedMixerDeck: Int = 0,
    val groove: StudioGroove = StudioGroove.KATHMANDU_MIDNIGHT,
    val bpm: Int = StudioGroove.KATHMANDU_MIDNIGHT.defaultBpm,
    val isStemPlaying: Boolean = false,
    val channels: List<MixerChannelState> = StudioCatalog.defaultChannels,
    val master: MasterBusState = MasterBusState(),
    val localTrack: LocalTrackState = LocalTrackState(),
    val midi: MidiStudioState = MidiStudioState(),
    val socialLinks: Map<SocialPlatform, String> = SocialPlatform.entries.associateWith {
        if (it == SocialPlatform.WHATSAPP) StudioContactInfo.PHONE_E164 else ""
    },
    val booking: BookingDraft = BookingDraft()
) {
    val isAnyAudioPlaying: Boolean
        get() = if (mixerMode == MixerMode.STEM_SYNTH) isStemPlaying else localTrack.isPlaying

    val nowPlayingTitle: String
        get() = if (mixerMode == MixerMode.STEM_SYNTH) {
            "${groove.title} · $bpm BPM"
        } else {
            localTrack.displayName ?: "My Audio"
        }
}

sealed interface StudioUiEvent {
    data class ShowMessage(@param:StringRes val messageRes: Int) : StudioUiEvent
}

class StudioViewModel(application: Application) : AndroidViewModel(application) {

    private val preferences = StudioPreferencesRepository(application)
    private val dspEngine = StudioDspEngine()
    private val localPlayer = LocalTrackPlayer(application)
    private val midiEngine = MidiSynthEngine()
    private val hardwareMidi = HardwareMidiBridge(
        context = application,
        onNoteOn = { note, vel -> playPianoNote(note, vel, fromHardware = true) },
        onNoteOff = { note -> releasePianoNote(note, fromHardware = true) },
        onSustain = { down -> setMidiSustain(down) },
        onDeviceNameChanged = { name ->
            _uiState.update { it.copy(midi = it.midi.copy(connectedDeviceName = name)) }
        }
    )

    private val recordedEvents = mutableListOf<MidiRecordedEvent>()
    private var recordStartMs: Long = 0L
    private var loopJob: Job? = null
    private var metronomeJob: Job? = null
    private var strumJob: Job? = null
    private var pulseCounter: Long = 0L

    private val _uiState = MutableStateFlow(StudioUiState())
    val uiState: StateFlow<StudioUiState> = _uiState.asStateFlow()

    val meters: StateFlow<MixerMeterSnapshot> = dspEngine.meters

    private val _events = MutableSharedFlow<StudioUiEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<StudioUiEvent> = _events.asSharedFlow()

    init {
        hardwareMidi.start()
        midiEngine.updateSettings(_uiState.value.midi.volume, _uiState.value.midi.reverb)

        viewModelScope.launch {
            val saved = preferences.preferencesFlow.first()
            val preset = EqPreset.entries.firstOrNull { it.id == saved.eqPresetId }
            val loadedMaster = MasterBusState(
                fader = saved.masterFader,
                eqBandsDb = saved.eqBandsDb,
                activePreset = preset,
                reverb = saved.reverb,
                delay = saved.delay,
                warmth = saved.warmth,
                bassBoost = saved.bassBoost,
                limiterEnabled = saved.limiterEnabled
            )
            _uiState.update { state ->
                state.copy(
                    socialLinks = saved.socialLinks,
                    groove = saved.groove,
                    bpm = saved.bpm,
                    master = loadedMaster,
                    unifiedStudioStage = saved.unifiedStageDefault,
                    youtubeSongs = saved.youtubeSongs
                )
            }
            pushDspParams()
        }

        viewModelScope.launch {
            while (isActive) {
                val state = _uiState.value
                if (state.mixerMode == MixerMode.LOCAL_TRACK && state.localTrack.isPlaying) {
                    val pos = localPlayer.currentPositionMs()
                    val playing = localPlayer.isPlaying()
                    _uiState.update {
                        it.copy(
                            localTrack = it.localTrack.copy(
                                positionMs = pos,
                                isPlaying = playing
                            )
                        )
                    }
                }
                delay(200)
            }
        }
    }

    // Desktop orientation state
    fun setDesktopLandscapeForced(enabled: Boolean) {
        _uiState.update { it.copy(isDesktopLandscapeForced = enabled) }
    }

    // YouTube 3-song showcase
    fun playYouTubeInline(slot: Int) {
        pauseAllAudio()
        _uiState.update { it.copy(activeYouTubeSlot = slot) }
    }

    fun closeYouTubeInline() {
        _uiState.update { it.copy(activeYouTubeSlot = null) }
    }

    fun saveYouTubeSongs(entries: List<Pair<String, String>>) {
        val updated = StudioCatalog.defaultYouTubeSongs.mapIndexed { idx, def ->
            val pair = entries.getOrNull(idx)
            val newTitle = pair?.first?.trim().orEmpty().ifBlank { def.title }
            val newUrl = pair?.second?.trim().orEmpty()
            def.copy(title = newTitle, rawUrl = newUrl)
        }
        _uiState.update { it.copy(youtubeSongs = updated) }
        viewModelScope.launch {
            preferences.saveYouTubeSongs(entries)
            _events.tryEmit(StudioUiEvent.ShowMessage(R.string.yt_songs_saved))
        }
    }

    // MIDI Studio controls
    fun setMidiViewMode(mode: MidiViewMode) {
        _uiState.update { it.copy(midi = it.midi.copy(viewMode = mode)) }
    }

    fun setPianoTone(tone: PianoTone) {
        _uiState.update { it.copy(midi = it.midi.copy(pianoTone = tone)) }
    }

    fun setGuitarTone(tone: GuitarTone) {
        _uiState.update { it.copy(midi = it.midi.copy(guitarTone = tone)) }
    }

    fun shiftOctave(delta: Int) {
        midiEngine.allNotesOff()
        _uiState.update {
            it.copy(
                midi = it.midi.copy(
                    baseOctave = (it.midi.baseOctave + delta).coerceIn(1, 5),
                    activePianoNotes = emptySet()
                )
            )
        }
    }

    fun setFretOffset(offset: Int) {
        _uiState.update { it.copy(midi = it.midi.copy(fretOffset = offset.coerceIn(0, 9))) }
    }

    fun setMidiSustain(enabled: Boolean) {
        midiEngine.setSustain(enabled)
        _uiState.update { it.copy(midi = it.midi.copy(sustain = enabled)) }
    }

    fun toggleChordAssist() {
        _uiState.update { it.copy(midi = it.midi.copy(chordAssist = !it.midi.chordAssist)) }
    }

    fun updateMidiVolume(value: Float) {
        val v = value.coerceIn(0f, 1f)
        _uiState.update { it.copy(midi = it.midi.copy(volume = v)) }
        midiEngine.updateSettings(v, _uiState.value.midi.reverb)
    }

    fun updateMidiReverb(value: Float) {
        val r = value.coerceIn(0f, 1f)
        _uiState.update { it.copy(midi = it.midi.copy(reverb = r)) }
        midiEngine.updateSettings(_uiState.value.midi.volume, r)
    }

    fun playPianoNote(note: Int, velocity: Float = 0.85f, fromHardware: Boolean = false) {
        val state = _uiState.value.midi
        val notes = if (state.chordAssist && !fromHardware) {
            listOf(note, note + 4, note + 7)
        } else {
            listOf(note)
        }
        val now = SystemClock.elapsedRealtime()
        notes.forEach { n ->
            midiEngine.noteOnPiano(n, velocity, state.pianoTone)
            if (state.isRecording) {
                recordedEvents.add(MidiRecordedEvent(now - recordStartMs, n, true, MidiInstrumentType.PIANO))
            }
        }
        _uiState.update {
            it.copy(
                midi = it.midi.copy(
                    activePianoNotes = it.midi.activePianoNotes + notes,
                    lastNoteLabel = if (notes.size > 1) "${midiNoteName(note)} MAJ" else midiNoteName(note),
                    recordedNoteCount = recordedEvents.count { e -> e.isNoteOn }
                )
            )
        }
    }

    fun releasePianoNote(note: Int, fromHardware: Boolean = false) {
        val state = _uiState.value.midi
        val notes = if (state.chordAssist && !fromHardware) {
            listOf(note, note + 4, note + 7)
        } else {
            listOf(note)
        }
        val now = SystemClock.elapsedRealtime()
        notes.forEach { n ->
            midiEngine.noteOffPiano(n)
            if (state.isRecording) {
                recordedEvents.add(MidiRecordedEvent(now - recordStartMs, n, false, MidiInstrumentType.PIANO))
            }
        }
        _uiState.update {
            it.copy(midi = it.midi.copy(activePianoNotes = it.midi.activePianoNotes - notes.toSet()))
        }
    }

    fun pluckGuitarString(stringIndex: Int, fretInChordOrAbsolute: Int, velocity: Float = 0.90f) {
        val idx = stringIndex.coerceIn(0, 5)
        if (fretInChordOrAbsolute < 0) return
        val midiNote = StudioCatalog.guitarOpenMidi[idx] + fretInChordOrAbsolute
        val state = _uiState.value.midi
        midiEngine.pluckGuitar(idx, midiNote, velocity, state.guitarTone)
        if (state.isRecording) {
            val now = SystemClock.elapsedRealtime()
            recordedEvents.add(
                MidiRecordedEvent(now - recordStartMs, midiNote, true, MidiInstrumentType.GUITAR, idx)
            )
        }
        pulseCounter++
        _uiState.update {
            val ticks = it.midi.stringPulseTicks.toMutableList()
            ticks[idx] = pulseCounter
            it.copy(
                midi = it.midi.copy(
                    stringPulseTicks = ticks,
                    lastNoteLabel = "${midiNoteName(midiNote)} · STR ${6 - idx}",
                    recordedNoteCount = recordedEvents.count { e -> e.isNoteOn }
                )
            )
        }
    }

    fun selectGuitarChord(chord: GuitarChord, strumNow: Boolean = true) {
        _uiState.update {
            it.copy(
                midi = it.midi.copy(
                    selectedChord = chord,
                    lastNoteLabel = "${chord.name} CHORD"
                )
            )
        }
        if (strumNow) strumSelectedChord(downstroke = true)
    }

    fun strumSelectedChord(downstroke: Boolean = true) {
        strumJob?.cancel()
        val chord = _uiState.value.midi.selectedChord
        val order = if (downstroke) (0..5) else (5 downTo 0)
        strumJob = viewModelScope.launch {
            for (s in order) {
                val fret = chord.frets.getOrElse(s) { -1 }
                if (fret >= 0) {
                    val vel = if (downstroke) 0.92f - s * 0.04f else 0.80f + (5 - s) * 0.03f
                    pluckGuitarString(s, fret, vel.coerceIn(0.6f, 0.98f))
                    delay(26)
                }
            }
        }
    }

    fun toggleMidiRecording() {
        val current = _uiState.value.midi
        if (current.isRecording) {
            _uiState.update { it.copy(midi = it.midi.copy(isRecording = false)) }
        } else {
            stopMidiLoop()
            recordedEvents.clear()
            recordStartMs = SystemClock.elapsedRealtime()
            _uiState.update {
                it.copy(midi = it.midi.copy(isRecording = true, recordedNoteCount = 0))
            }
        }
    }

    fun toggleMidiLoopPlayback() {
        if (_uiState.value.midi.isPlayingLoop) {
            stopMidiLoop()
            return
        }
        if (recordedEvents.isEmpty()) return
        val snapshot = recordedEvents.toList()
        val totalLen = (snapshot.lastOrNull()?.timeMs ?: 0L) + 450L
        _uiState.update { it.copy(midi = it.midi.copy(isRecording = false, isPlayingLoop = true)) }
        loopJob = viewModelScope.launch {
            while (isActive) {
                var prev = 0L
                for (ev in snapshot) {
                    val wait = (ev.timeMs - prev).coerceAtLeast(0L)
                    if (wait > 0L) delay(wait)
                    prev = ev.timeMs
                    val tonePiano = _uiState.value.midi.pianoTone
                    val toneGuitar = _uiState.value.midi.guitarTone
                    if (ev.instrument == MidiInstrumentType.PIANO) {
                        if (ev.isNoteOn) {
                            midiEngine.noteOnPiano(ev.midiNote, 0.82f, tonePiano)
                            _uiState.update { it.copy(midi = it.midi.copy(activePianoNotes = it.midi.activePianoNotes + ev.midiNote)) }
                        } else {
                            midiEngine.noteOffPiano(ev.midiNote)
                            _uiState.update { it.copy(midi = it.midi.copy(activePianoNotes = it.midi.activePianoNotes - ev.midiNote)) }
                        }
                    } else if (ev.isNoteOn) {
                        midiEngine.pluckGuitar(ev.stringIndex, ev.midiNote, 0.86f, toneGuitar)
                        pulseCounter++
                        _uiState.update {
                            val ticks = it.midi.stringPulseTicks.toMutableList()
                            ticks[ev.stringIndex.coerceIn(0, 5)] = pulseCounter
                            it.copy(midi = it.midi.copy(stringPulseTicks = ticks))
                        }
                    }
                }
                val tail = (totalLen - prev).coerceAtLeast(250L)
                delay(tail)
            }
        }
    }

    fun stopMidiLoop() {
        loopJob?.cancel()
        loopJob = null
        midiEngine.allNotesOff()
        _uiState.update {
            it.copy(midi = it.midi.copy(isPlayingLoop = false, activePianoNotes = emptySet()))
        }
    }

    fun clearMidiRecording() {
        stopMidiLoop()
        recordedEvents.clear()
        _uiState.update {
            it.copy(midi = it.midi.copy(isRecording = false, recordedNoteCount = 0))
        }
    }

    fun toggleMetronome() {
        val next = !_uiState.value.midi.metronomeEnabled
        metronomeJob?.cancel()
        _uiState.update { it.copy(midi = it.midi.copy(metronomeEnabled = next)) }
        if (next) {
            metronomeJob = viewModelScope.launch {
                var beat = 0
                while (isActive) {
                    midiEngine.triggerMetronomeClick(accent = beat % 4 == 0)
                    beat++
                    val intervalMs = (60_000L / _uiState.value.bpm.coerceIn(70, 150))
                    delay(intervalMs)
                }
            }
        }
    }

    // Studio & Gallery
    fun selectZone(index: Int) {
        _uiState.update { it.copy(selectedZoneIndex = index.coerceIn(StudioCatalog.studioZones.indices)) }
    }

    fun selectPhotoCategory(category: PhotoCategory) {
        _uiState.update { it.copy(selectedCategory = category) }
    }

    fun setUnifiedStudioStage(enabled: Boolean) {
        _uiState.update { it.copy(unifiedStudioStage = enabled) }
        viewModelScope.launch { preferences.saveUnifiedStage(enabled) }
    }

    fun openLightbox(photoId: String) {
        _uiState.update { it.copy(lightboxPhotoId = photoId) }
    }

    fun closeLightbox() {
        _uiState.update { it.copy(lightboxPhotoId = null) }
    }

    // Mixer mode & transport
    fun selectMixerMode(mode: MixerMode) {
        if (_uiState.value.mixerMode == mode) return
        if (mode == MixerMode.LOCAL_TRACK) {
            dspEngine.pause()
            _uiState.update { it.copy(mixerMode = mode, isStemPlaying = false) }
        } else {
            localPlayer.pause()
            _uiState.update {
                it.copy(
                    mixerMode = mode,
                    localTrack = it.localTrack.copy(isPlaying = false)
                )
            }
        }
    }

    fun selectMixerDeck(deckIndex: Int) {
        _uiState.update { it.copy(selectedMixerDeck = deckIndex.coerceIn(0, 1)) }
    }

    fun togglePlayPause() {
        val state = _uiState.value
        if (state.mixerMode == MixerMode.STEM_SYNTH) {
            if (state.isStemPlaying) {
                dspEngine.pause()
                _uiState.update { it.copy(isStemPlaying = false) }
            } else {
                localPlayer.pause()
                pushDspParams()
                dspEngine.play()
                _uiState.update {
                    it.copy(
                        isStemPlaying = true,
                        localTrack = it.localTrack.copy(isPlaying = false)
                    )
                }
            }
        } else {
            if (state.localTrack.uriString == null) return
            if (state.localTrack.isPlaying) {
                localPlayer.pause()
                _uiState.update { it.copy(localTrack = it.localTrack.copy(isPlaying = false)) }
            } else {
                dspEngine.pause()
                localPlayer.applyMaster(state.master)
                localPlayer.play()
                _uiState.update {
                    it.copy(
                        isStemPlaying = false,
                        localTrack = it.localTrack.copy(isPlaying = true)
                    )
                }
            }
        }
    }

    fun stopPlayback() {
        val state = _uiState.value
        if (state.mixerMode == MixerMode.STEM_SYNTH) {
            dspEngine.stop()
            _uiState.update { it.copy(isStemPlaying = false) }
        } else {
            localPlayer.stopAndResetPosition()
            _uiState.update {
                it.copy(localTrack = it.localTrack.copy(isPlaying = false, positionMs = 0))
            }
        }
    }

    fun pauseAllAudio() {
        if (_uiState.value.isStemPlaying) {
            dspEngine.pause()
            _uiState.update { it.copy(isStemPlaying = false) }
        }
        if (_uiState.value.localTrack.isPlaying) {
            localPlayer.pause()
            _uiState.update { it.copy(localTrack = it.localTrack.copy(isPlaying = false)) }
        }
        stopMidiLoop()
        metronomeJob?.cancel()
        if (_uiState.value.midi.metronomeEnabled) {
            _uiState.update { it.copy(midi = it.midi.copy(metronomeEnabled = false)) }
        }
        midiEngine.allNotesOff()
    }

    fun selectGroove(groove: StudioGroove) {
        _uiState.update { it.copy(groove = groove, bpm = groove.defaultBpm) }
        pushDspParams()
    }

    fun setBpm(bpm: Int) {
        _uiState.update { it.copy(bpm = bpm.coerceIn(70, 150)) }
        pushDspParams()
    }

    // Channel strip controls
    fun updateChannelFader(index: Int, value: Float) =
        updateChannel(index) { it.copy(fader = value.coerceIn(0f, 1f)) }

    fun updateChannelPan(index: Int, value: Float) =
        updateChannel(index) { it.copy(pan = value.coerceIn(-1f, 1f)) }

    fun updateChannelEq(index: Int, low: Float? = null, mid: Float? = null, high: Float? = null) =
        updateChannel(index) {
            it.copy(
                eqLow = (low ?: it.eqLow).coerceIn(-12f, 12f),
                eqMid = (mid ?: it.eqMid).coerceIn(-12f, 12f),
                eqHigh = (high ?: it.eqHigh).coerceIn(-12f, 12f)
            )
        }

    fun toggleMute(index: Int) = updateChannel(index) { it.copy(isMuted = !it.isMuted) }
    fun toggleSolo(index: Int) = updateChannel(index) { it.copy(isSolo = !it.isSolo) }

    private inline fun updateChannel(index: Int, transform: (MixerChannelState) -> MixerChannelState) {
        _uiState.update { state ->
            state.copy(channels = state.channels.map { ch -> if (ch.index == index) transform(ch) else ch })
        }
        pushDspParams()
    }

    // Master bus & FX
    fun updateMasterFader(value: Float) = updateMaster { it.copy(fader = value.coerceIn(0f, 1f)) }
    fun updateMasterPan(value: Float) = updateMaster { it.copy(pan = value.coerceIn(-1f, 1f)) }
    fun updateReverb(value: Float) = updateMaster { it.copy(reverb = value.coerceIn(0f, 1f)) }
    fun updateDelay(value: Float) = updateMaster { it.copy(delay = value.coerceIn(0f, 1f)) }
    fun updateWarmth(value: Float) = updateMaster { it.copy(warmth = value.coerceIn(0f, 1f)) }
    fun updateBassBoost(value: Float) = updateMaster { it.copy(bassBoost = value.coerceIn(0f, 1f)) }
    fun toggleLimiter() = updateMaster { it.copy(limiterEnabled = !it.limiterEnabled) }

    fun updateMasterEqBand(bandIndex: Int, db: Float) {
        updateMaster { master ->
            val next = master.eqBandsDb.toMutableList()
            if (bandIndex in next.indices) next[bandIndex] = db.coerceIn(-12f, 12f)
            master.copy(eqBandsDb = next, activePreset = null)
        }
    }

    fun applyEqPreset(preset: EqPreset) =
        updateMaster { it.copy(eqBandsDb = preset.bandsDb, activePreset = preset) }

    private inline fun updateMaster(transform: (MasterBusState) -> MasterBusState) {
        _uiState.update { it.copy(master = transform(it.master)) }
        pushDspParams()
        localPlayer.applyMaster(_uiState.value.master)
    }

    fun resetConsole() {
        val groove = _uiState.value.groove
        _uiState.update {
            it.copy(
                bpm = groove.defaultBpm,
                channels = StudioCatalog.defaultChannels,
                master = MasterBusState()
            )
        }
        pushDspParams()
        localPlayer.applyMaster(_uiState.value.master)
        _events.tryEmit(StudioUiEvent.ShowMessage(R.string.mixer_reset_msg))
    }

    fun saveMixPreset() {
        val state = _uiState.value
        viewModelScope.launch {
            preferences.saveMixerState(state.groove, state.bpm, state.master)
            _events.tryEmit(StudioUiEvent.ShowMessage(R.string.mixer_saved_msg))
        }
    }

    // Local track import & control
    fun loadLocalTrack(uri: Uri) {
        dspEngine.pause()
        _uiState.update {
            it.copy(
                mixerMode = MixerMode.LOCAL_TRACK,
                isStemPlaying = false,
                localTrack = LocalTrackState(uriString = uri.toString())
            )
        }
        localPlayer.load(
            uri = uri,
            master = _uiState.value.master,
            onPrepared = { name, duration, fxSupported ->
                localPlayer.play()
                _uiState.update {
                    it.copy(
                        localTrack = LocalTrackState(
                            uriString = uri.toString(),
                            displayName = name,
                            durationMs = duration,
                            positionMs = 0,
                            isPlaying = true,
                            hardwareFxSupported = fxSupported
                        )
                    )
                }
            },
            onCompletion = {
                _uiState.update {
                    it.copy(localTrack = it.localTrack.copy(isPlaying = false, positionMs = 0))
                }
                localPlayer.seekTo(0)
            },
            onError = {
                _uiState.update { it.copy(localTrack = LocalTrackState()) }
                _events.tryEmit(StudioUiEvent.ShowMessage(R.string.mixer_track_error))
            }
        )
    }

    fun seekLocalTrack(positionMs: Int) {
        localPlayer.seekTo(positionMs)
        _uiState.update { it.copy(localTrack = it.localTrack.copy(positionMs = positionMs)) }
    }

    // Social links & Booking
    fun saveSocialLinks(links: Map<SocialPlatform, String>) {
        val normalized = SocialPlatform.entries.associateWith { platform ->
            val raw = links[platform].orEmpty().trim()
            if (platform == SocialPlatform.WHATSAPP && raw.isBlank()) StudioContactInfo.PHONE_E164 else raw
        }
        _uiState.update { it.copy(socialLinks = normalized) }
        viewModelScope.launch {
            preferences.saveSocialLinks(links)
            _events.tryEmit(StudioUiEvent.ShowMessage(R.string.contact_social_saved))
        }
    }

    fun prefillBookingForService(serviceTitle: String, attachVibe: Boolean = false) {
        _uiState.update {
            it.copy(
                booking = it.booking.copy(
                    selectedServiceTitle = serviceTitle,
                    includeMixerVibe = attachVibe || it.booking.includeMixerVibe
                )
            )
        }
    }

    fun updateBooking(transform: (BookingDraft) -> BookingDraft) {
        _uiState.update { it.copy(booking = transform(it.booking)) }
    }

    fun validateBooking(): Boolean {
        val draft = _uiState.value.booking
        val nameErr = draft.name.trim().isEmpty()
        val msgErr = draft.message.trim().isEmpty()
        _uiState.update { it.copy(booking = draft.copy(nameError = nameErr, messageError = msgErr)) }
        return !nameErr && !msgErr
    }

    fun buildBookingMessageText(): String {
        val state = _uiState.value
        val draft = state.booking
        return buildString {
            appendLine("Hello Alex Music Studio,")
            appendLine()
            appendLine("Name: ${draft.name.trim()}")
            if (draft.senderContact.isNotBlank()) appendLine("Contact: ${draft.senderContact.trim()}")
            appendLine("Service: ${draft.selectedServiceTitle}")
            if (draft.includeMixerVibe) {
                val presetName = state.master.activePreset?.label ?: "Custom EQ"
                appendLine("Reference Vibe: ${state.groove.title} (${state.bpm} BPM, ${state.groove.keyLabel}, $presetName)")
            }
            appendLine()
            appendLine("Details:")
            append(draft.message.trim())
        }
    }

    fun emitMessage(@StringRes messageRes: Int) {
        _events.tryEmit(StudioUiEvent.ShowMessage(messageRes))
    }

    private fun pushDspParams() {
        val s = _uiState.value
        dspEngine.updateParameters(s.channels, s.master, s.groove, s.bpm)
    }

    override fun onCleared() {
        super.onCleared()
        loopJob?.cancel()
        metronomeJob?.cancel()
        strumJob?.cancel()
        hardwareMidi.close()
        midiEngine.release()
        dspEngine.release()
        localPlayer.release()
    }
}
