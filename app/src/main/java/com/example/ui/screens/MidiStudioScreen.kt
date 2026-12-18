package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FiberManualRecord
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Piano
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.GuitarChord
import com.example.model.GuitarTone
import com.example.model.MidiViewMode
import com.example.model.PianoTone
import com.example.ui.components.GuitarChordPadsRow
import com.example.ui.components.InteractiveGuitarFretboard
import com.example.ui.components.InteractivePianoKeyboard
import com.example.ui.components.StudioGlassCard
import com.example.ui.components.StudioPillBadge
import com.example.ui.components.StudioSectionHeader
import com.example.ui.theme.StudioTheme
import com.example.viewmodel.StudioUiState

@Composable
fun MidiStudioScreen(
    uiState: StudioUiState,
    isWide: Boolean,
    contentPadding: PaddingValues,
    onSelectViewMode: (MidiViewMode) -> Unit,
    onSelectPianoTone: (PianoTone) -> Unit,
    onSelectGuitarTone: (GuitarTone) -> Unit,
    onShiftOctave: (Int) -> Unit,
    onSelectFretOffset: (Int) -> Unit,
    onToggleSustain: () -> Unit,
    onToggleChordAssist: () -> Unit,
    onPianoNoteOn: (Int) -> Unit,
    onPianoNoteOff: (Int) -> Unit,
    onPluckGuitar: (Int, Int) -> Unit,
    onSelectGuitarChord: (GuitarChord) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onReverbChange: (Float) -> Unit,
    onToggleRecord: () -> Unit,
    onToggleLoopPlay: () -> Unit,
    onClearRecording: () -> Unit,
    onToggleMetronome: () -> Unit,
    onToggleBackingBeat: () -> Unit
) {
    val palette = StudioTheme.palette
    val midi = uiState.midi
    val pianoKeyCount = when {
        isWide && midi.viewMode == MidiViewMode.DUAL -> 12
        isWide -> 15
        else -> 10
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(contentPadding),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 1280.dp)
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            StudioSectionHeader(
                kicker = stringResource(R.string.midi_kicker),
                title = stringResource(R.string.midi_title),
                subtitle = if (!isWide) stringResource(R.string.midi_subtitle) else null,
                kickerColor = palette.amber,
                titleColors = palette.heroGradient,
                trailing = {
                    StudioPillBadge(
                        text = midi.connectedDeviceName ?: stringResource(R.string.midi_touch_ready),
                        color = if (midi.connectedDeviceName != null) palette.emerald else palette.cyanBright,
                        icon = Icons.Rounded.Usb
                    )
                }
            )

            Spacer(Modifier.height(12.dp))

            // Top Command Deck: Mode switcher + Live Note Readout + Recorder/Backing Beat
            StudioGlassCard(accentColor = palette.cyan, contentPadding = PaddingValues(12.dp)) {
                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MidiModeSwitcher(
                            selected = midi.viewMode,
                            onSelect = onSelectViewMode,
                            modifier = Modifier.width(260.dp)
                        )
                        NoteDisplayBadge(label = midi.lastNoteLabel)
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterEnd
                        ) {
                            RecorderControlsRow(
                                isRecording = midi.isRecording,
                                isPlayingLoop = midi.isPlayingLoop,
                                recordedCount = midi.recordedNoteCount,
                                metronomeOn = midi.metronomeEnabled,
                                backingPlaying = uiState.isAnyAudioPlaying,
                                onToggleRecord = onToggleRecord,
                                onToggleLoopPlay = onToggleLoopPlay,
                                onClearRecording = onClearRecording,
                                onToggleMetronome = onToggleMetronome,
                                onToggleBackingBeat = onToggleBackingBeat,
                                modifier = Modifier.horizontalScroll(rememberScrollState())
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MidiModeSwitcher(
                            selected = midi.viewMode,
                            onSelect = onSelectViewMode,
                            modifier = Modifier.weight(1f)
                        )
                        NoteDisplayBadge(label = midi.lastNoteLabel)
                    }
                    Spacer(Modifier.height(10.dp))
                    RecorderControlsRow(
                        isRecording = midi.isRecording,
                        isPlayingLoop = midi.isPlayingLoop,
                        recordedCount = midi.recordedNoteCount,
                        metronomeOn = midi.metronomeEnabled,
                        backingPlaying = uiState.isAnyAudioPlaying,
                        onToggleRecord = onToggleRecord,
                        onToggleLoopPlay = onToggleLoopPlay,
                        onClearRecording = onClearRecording,
                        onToggleMetronome = onToggleMetronome,
                        onToggleBackingBeat = onToggleBackingBeat,
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                    )
                }

                Spacer(Modifier.height(8.dp))

                // Master MIDI Level & Reverb Space sliders
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CompactMidiSlider(
                        label = stringResource(R.string.midi_volume),
                        value = midi.volume,
                        onValueChange = onVolumeChange,
                        color = palette.cyan,
                        modifier = Modifier.weight(1f)
                    )
                    CompactMidiSlider(
                        label = stringResource(R.string.midi_reverb),
                        value = midi.reverb,
                        onValueChange = onReverbChange,
                        color = palette.violet,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // Instruments Stage (side-by-side in Dual + Wide Desktop, or full-width individually!)
            if (isWide && midi.viewMode == MidiViewMode.DUAL) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    PianoDeckCard(
                        uiState = uiState,
                        whiteKeyCount = pianoKeyCount,
                        keyboardHeight = 200.dp,
                        onSelectTone = onSelectPianoTone,
                        onShiftOctave = onShiftOctave,
                        onToggleSustain = onToggleSustain,
                        onToggleChordAssist = onToggleChordAssist,
                        onNoteOn = onPianoNoteOn,
                        onNoteOff = onPianoNoteOff,
                        modifier = Modifier.weight(1f)
                    )
                    GuitarDeckCard(
                        uiState = uiState,
                        fretboardHeight = 200.dp,
                        onSelectTone = onSelectGuitarTone,
                        onSelectFretOffset = onSelectFretOffset,
                        onPluck = onPluckGuitar,
                        onSelectChord = onSelectGuitarChord,
                        modifier = Modifier.weight(1f)
                    )
                }
            } else {
                if (midi.viewMode == MidiViewMode.PIANO || midi.viewMode == MidiViewMode.DUAL) {
                    PianoDeckCard(
                        uiState = uiState,
                        whiteKeyCount = pianoKeyCount,
                        keyboardHeight = if (isWide) 220.dp else 172.dp,
                        onSelectTone = onSelectPianoTone,
                        onShiftOctave = onShiftOctave,
                        onToggleSustain = onToggleSustain,
                        onToggleChordAssist = onToggleChordAssist,
                        onNoteOn = onPianoNoteOn,
                        onNoteOff = onPianoNoteOff
                    )
                    Spacer(Modifier.height(14.dp))
                }
                if (midi.viewMode == MidiViewMode.GUITAR || midi.viewMode == MidiViewMode.DUAL) {
                    GuitarDeckCard(
                        uiState = uiState,
                        fretboardHeight = if (isWide) 228.dp else 198.dp,
                        onSelectTone = onSelectGuitarTone,
                        onSelectFretOffset = onSelectFretOffset,
                        onPluck = onPluckGuitar,
                        onSelectChord = onSelectGuitarChord
                    )
                }
            }

            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun PianoDeckCard(
    uiState: StudioUiState,
    whiteKeyCount: Int,
    keyboardHeight: androidx.compose.ui.unit.Dp,
    onSelectTone: (PianoTone) -> Unit,
    onShiftOctave: (Int) -> Unit,
    onToggleSustain: () -> Unit,
    onToggleChordAssist: () -> Unit,
    onNoteOn: (Int) -> Unit,
    onNoteOff: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = StudioTheme.palette
    val midi = uiState.midi
    StudioGlassCard(
        modifier = modifier.fillMaxWidth(),
        accentColor = palette.cyan,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Piano,
                    contentDescription = null,
                    tint = palette.cyanBright,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "PIANO MIDI",
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.cyanBright
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { onShiftOctave(-1) },
                    modifier = Modifier.testTag("piano_oct_minus")
                ) {
                    Icon(Icons.Rounded.Remove, contentDescription = "Octave down", tint = palette.textSecondary, modifier = Modifier.size(18.dp))
                }
                Text(
                    text = "${stringResource(R.string.midi_octave)} C${midi.baseOctave}",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.textPrimary
                )
                IconButton(
                    onClick = { onShiftOctave(1) },
                    modifier = Modifier.testTag("piano_oct_plus")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Octave up", tint = palette.textSecondary, modifier = Modifier.size(18.dp))
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PianoTone.entries.forEach { tone ->
                val active = midi.pianoTone == tone
                FilterChip(
                    selected = active,
                    onClick = { onSelectTone(tone) },
                    label = { Text(tone.label, style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = palette.consoleWell,
                        labelColor = palette.textSecondary,
                        selectedContainerColor = palette.cyan.copy(alpha = 0.22f),
                        selectedLabelColor = palette.cyanBright
                    ),
                    border = FilterChipDefaults.filterChipBorder(true, active, palette.hairline, palette.cyan)
                )
            }
            Spacer(Modifier.width(4.dp))
            FilterChip(
                selected = midi.sustain,
                onClick = onToggleSustain,
                label = { Text(stringResource(R.string.midi_sustain), style = MaterialTheme.typography.labelSmall) },
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = palette.consoleWell,
                    labelColor = palette.textSecondary,
                    selectedContainerColor = palette.emerald.copy(alpha = 0.22f),
                    selectedLabelColor = palette.emerald
                ),
                border = FilterChipDefaults.filterChipBorder(true, midi.sustain, palette.hairline, palette.emerald),
                modifier = Modifier.testTag("piano_sustain_chip")
            )
            FilterChip(
                selected = midi.chordAssist,
                onClick = onToggleChordAssist,
                label = { Text(stringResource(R.string.midi_chord_assist), style = MaterialTheme.typography.labelSmall) },
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = palette.consoleWell,
                    labelColor = palette.textSecondary,
                    selectedContainerColor = palette.violet.copy(alpha = 0.24f),
                    selectedLabelColor = palette.violetSoft
                ),
                border = FilterChipDefaults.filterChipBorder(true, midi.chordAssist, palette.hairline, palette.violet),
                modifier = Modifier.testTag("piano_chord_assist_chip")
            )
        }

        Spacer(Modifier.height(10.dp))

        InteractivePianoKeyboard(
            baseOctave = midi.baseOctave,
            whiteKeyCount = whiteKeyCount,
            activeNotes = midi.activePianoNotes,
            onNoteOn = onNoteOn,
            onNoteOff = onNoteOff,
            height = keyboardHeight
        )
    }
}

@Composable
private fun GuitarDeckCard(
    uiState: StudioUiState,
    fretboardHeight: androidx.compose.ui.unit.Dp,
    onSelectTone: (GuitarTone) -> Unit,
    onSelectFretOffset: (Int) -> Unit,
    onPluck: (Int, Int) -> Unit,
    onSelectChord: (GuitarChord) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = StudioTheme.palette
    val midi = uiState.midi
    StudioGlassCard(
        modifier = modifier.fillMaxWidth(),
        accentColor = palette.amber,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.MusicNote,
                    contentDescription = null,
                    tint = palette.amberBright,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "GUITAR MIDI · 6-STR",
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.amberBright
                )
            }
            Text(
                text = "${midi.selectedChord.name} · ${stringResource(R.string.midi_fret)} +${midi.fretOffset}",
                style = MaterialTheme.typography.labelMedium,
                color = palette.cyanBright
            )
        }

        Spacer(Modifier.height(6.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GuitarTone.entries.forEach { tone ->
                val active = midi.guitarTone == tone
                FilterChip(
                    selected = active,
                    onClick = { onSelectTone(tone) },
                    label = { Text(tone.label, style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = palette.consoleWell,
                        labelColor = palette.textSecondary,
                        selectedContainerColor = palette.amber.copy(alpha = 0.24f),
                        selectedLabelColor = palette.amberBright
                    ),
                    border = FilterChipDefaults.filterChipBorder(true, active, palette.hairline, palette.amber)
                )
            }
            Spacer(Modifier.width(4.dp))
            listOf(0, 3, 5, 7).forEach { offset ->
                val active = midi.fretOffset == offset
                FilterChip(
                    selected = active,
                    onClick = { onSelectFretOffset(offset) },
                    label = { Text(if (offset == 0) "Open" else "F$offset", style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = palette.consoleWell,
                        labelColor = palette.textSecondary,
                        selectedContainerColor = palette.cyan.copy(alpha = 0.20f),
                        selectedLabelColor = palette.cyanBright
                    ),
                    border = FilterChipDefaults.filterChipBorder(true, active, palette.hairline, palette.cyan)
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        GuitarChordPadsRow(
            selectedChord = midi.selectedChord,
            onSelectChord = onSelectChord
        )

        Spacer(Modifier.height(10.dp))

        InteractiveGuitarFretboard(
            selectedChord = midi.selectedChord,
            fretOffset = midi.fretOffset,
            stringPulseTicks = midi.stringPulseTicks,
            onPluckString = onPluck,
            height = fretboardHeight
        )
    }
}

@Composable
private fun MidiModeSwitcher(
    selected: MidiViewMode,
    onSelect: (MidiViewMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = StudioTheme.palette
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier = modifier
            .clip(shape)
            .background(palette.consoleWell)
            .border(1.dp, palette.hairline, shape)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        val items = listOf(
            MidiViewMode.DUAL to R.string.midi_mode_dual,
            MidiViewMode.PIANO to R.string.midi_mode_piano,
            MidiViewMode.GUITAR to R.string.midi_mode_guitar
        )
        items.forEach { (mode, labelRes) ->
            val active = selected == mode
            Box(
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(
                        if (active) Brush.horizontalGradient(listOf(palette.cyan.copy(alpha = 0.25f), palette.amber.copy(alpha = 0.22f)))
                        else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                    )
                    .border(1.dp, if (active) palette.cyan.copy(alpha = 0.6f) else Color.Transparent, RoundedCornerShape(9.dp))
                    .testTag("midi_mode_${mode.name.lowercase()}")
                    .clickable { onSelect(mode) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(labelRes),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (active) palette.textPrimary else palette.textMuted,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun NoteDisplayBadge(label: String) {
    val palette = StudioTheme.palette
    Box(
        modifier = Modifier
            .defaultMinSize(minWidth = 92.dp, minHeight = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(palette.consoleWell)
            .border(1.dp, palette.amber.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = palette.amberBright,
            maxLines = 1
        )
    }
}

@Composable
private fun RecorderControlsRow(
    isRecording: Boolean,
    isPlayingLoop: Boolean,
    recordedCount: Int,
    metronomeOn: Boolean,
    backingPlaying: Boolean,
    onToggleRecord: () -> Unit,
    onToggleLoopPlay: () -> Unit,
    onClearRecording: () -> Unit,
    onToggleMetronome: () -> Unit,
    onToggleBackingBeat: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = StudioTheme.palette
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CompactTransportPill(
            text = if (isRecording) stringResource(R.string.midi_stop_rec) else stringResource(R.string.midi_record),
            icon = if (isRecording) Icons.Rounded.Stop else Icons.Rounded.FiberManualRecord,
            active = isRecording,
            activeColor = palette.crimson,
            onClick = onToggleRecord,
            tag = "midi_rec_button"
        )
        CompactTransportPill(
            text = if (recordedCount > 0) "${stringResource(R.string.midi_play_loop)} ($recordedCount)" else stringResource(R.string.midi_play_loop),
            icon = if (isPlayingLoop) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
            active = isPlayingLoop,
            activeColor = palette.emerald,
            onClick = onToggleLoopPlay,
            tag = "midi_play_loop_button"
        )
        if (recordedCount > 0) {
            IconButton(
                onClick = onClearRecording,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(palette.consoleWell)
                    .border(1.dp, palette.hairline, CircleShape)
                    .testTag("midi_clear_button")
            ) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = stringResource(R.string.midi_clear_loop), tint = palette.textSecondary, modifier = Modifier.size(18.dp))
            }
        }
        CompactTransportPill(
            text = stringResource(R.string.midi_metronome),
            icon = Icons.Rounded.GraphicEq,
            active = metronomeOn,
            activeColor = palette.amber,
            onClick = onToggleMetronome,
            tag = "midi_click_button"
        )
        CompactTransportPill(
            text = stringResource(R.string.midi_backing_beat),
            icon = if (backingPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
            active = backingPlaying,
            activeColor = palette.cyan,
            onClick = onToggleBackingBeat,
            tag = "midi_backing_button"
        )
    }
}

@Composable
private fun CompactTransportPill(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    active: Boolean,
    activeColor: Color,
    onClick: () -> Unit,
    tag: String
) {
    val palette = StudioTheme.palette
    val shape = RoundedCornerShape(10.dp)
    Row(
        modifier = Modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(shape)
            .background(if (active) activeColor.copy(alpha = 0.22f) else palette.consoleWell)
            .border(1.dp, if (active) activeColor else palette.hairline, shape)
            .testTag(tag)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = if (active) activeColor else palette.textSecondary, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(5.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
            color = if (active) activeColor else palette.textSecondary,
            maxLines = 1
        )
    }
}

@Composable
private fun CompactMidiSlider(
    label: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    color: Color,
    modifier: Modifier = Modifier
) {
    val palette = StudioTheme.palette
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = color)
        Spacer(Modifier.width(8.dp))
        Slider(
            value = value,
            onValueChange = onValueChange,
            colors = SliderDefaults.colors(
                thumbColor = color,
                activeTrackColor = color,
                inactiveTrackColor = palette.consoleTrack
            ),
            modifier = Modifier.weight(1f)
        )
    }
}
