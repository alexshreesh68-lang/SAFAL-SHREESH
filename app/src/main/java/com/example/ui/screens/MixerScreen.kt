package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.EqPreset
import com.example.model.MasterBusState
import com.example.model.MixerMeterSnapshot
import com.example.model.MixerMode
import com.example.model.StudioCatalog
import com.example.model.StudioGroove
import com.example.ui.components.LedVuMeter
import com.example.ui.components.LiveSpectrumOscilloscope
import com.example.ui.components.MixerChannelStrip
import com.example.ui.components.ProRotaryKnob
import com.example.ui.components.ProVerticalFader
import com.example.ui.components.StudioGlassCard
import com.example.ui.components.StudioPillBadge
import com.example.ui.components.StudioPrimaryButton
import com.example.ui.components.StudioSecondaryButton
import com.example.ui.components.StudioSectionHeader
import com.example.ui.components.formatDbShort
import com.example.ui.components.formatDurationMs
import com.example.ui.components.formatPanShort
import com.example.ui.theme.StudioTheme
import com.example.viewmodel.StudioUiState
import kotlin.math.roundToInt

@Composable
fun MixerScreen(
    uiState: StudioUiState,
    meters: MixerMeterSnapshot,
    isExpanded: Boolean,
    contentPadding: PaddingValues,
    onSelectMode: (MixerMode) -> Unit,
    onSelectDeck: (Int) -> Unit,
    onTogglePlayPause: () -> Unit,
    onStop: () -> Unit,
    onSelectGroove: (StudioGroove) -> Unit,
    onBpmChange: (Int) -> Unit,
    onChannelFader: (Int, Float) -> Unit,
    onChannelPan: (Int, Float) -> Unit,
    onChannelEq: (Int, Float?, Float?, Float?) -> Unit,
    onToggleMute: (Int) -> Unit,
    onToggleSolo: (Int) -> Unit,
    onMasterFader: (Float) -> Unit,
    onMasterPan: (Float) -> Unit,
    onMasterEqBand: (Int, Float) -> Unit,
    onApplyEqPreset: (EqPreset) -> Unit,
    onReverbChange: (Float) -> Unit,
    onDelayChange: (Float) -> Unit,
    onWarmthChange: (Float) -> Unit,
    onBassBoostChange: (Float) -> Unit,
    onToggleLimiter: () -> Unit,
    onResetConsole: () -> Unit,
    onSaveMix: () -> Unit,
    onPickLocalTrack: (Uri) -> Unit,
    onSeekLocalTrack: (Int) -> Unit,
    onBookWithVibe: () -> Unit
) {
    val palette = StudioTheme.palette
    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onPickLocalTrack(uri)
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
            // Header
            StudioSectionHeader(
                kicker = stringResource(R.string.mixer_kicker),
                title = stringResource(R.string.mixer_title),
                kickerColor = palette.cyan,
                titleColors = palette.heroGradient,
                trailing = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onResetConsole,
                            modifier = Modifier.testTag("mixer_reset_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = stringResource(R.string.mixer_reset),
                                tint = palette.textSecondary
                            )
                        }
                        IconButton(
                            onClick = onSaveMix,
                            modifier = Modifier.testTag("mixer_save_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Save,
                                contentDescription = stringResource(R.string.mixer_save),
                                tint = palette.amber
                            )
                        }
                    }
                }
            )

            Spacer(Modifier.height(12.dp))

            // Mode switcher: Live Stems vs My Audio
            ModeSegmentedBar(
                selected = uiState.mixerMode,
                onSelect = onSelectMode
            )

            Spacer(Modifier.height(12.dp))

            // Real-time oscilloscope & spectrum meter
            val statusText = if (uiState.mixerMode == MixerMode.STEM_SYNTH) {
                "${uiState.groove.keyLabel} · ${uiState.bpm} BPM"
            } else {
                if (uiState.localTrack.hardwareFxSupported) stringResource(R.string.mixer_fx_active)
                else stringResource(R.string.mixer_fx_fallback)
            }
            LiveSpectrumOscilloscope(
                snapshot = meters,
                isPlaying = uiState.isAnyAudioPlaying,
                modeTag = if (uiState.mixerMode == MixerMode.STEM_SYNTH) "DSP 44.1kHz" else "LOCAL DECK",
                keyOrStatus = statusText
            )

            Spacer(Modifier.height(12.dp))

            // Transport & Groove / Local Track Deck
            if (uiState.mixerMode == MixerMode.STEM_SYNTH) {
                StemTransportCard(
                    uiState = uiState,
                    onTogglePlayPause = onTogglePlayPause,
                    onStop = onStop,
                    onSelectGroove = onSelectGroove,
                    onBpmChange = onBpmChange
                )
            } else {
                LocalTrackDeckCard(
                    uiState = uiState,
                    onPickTrack = { audioPicker.launch(arrayOf("audio/*")) },
                    onTogglePlayPause = onTogglePlayPause,
                    onStop = onStop,
                    onSeek = onSeekLocalTrack
                )
            }

            Spacer(Modifier.height(14.dp))

            // Mixing Deck
            if (uiState.mixerMode == MixerMode.STEM_SYNTH) {
                if (isExpanded) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        ChannelsDeckSection(
                            uiState = uiState,
                            meters = meters,
                            onChannelFader = onChannelFader,
                            onChannelPan = onChannelPan,
                            onChannelEq = onChannelEq,
                            onToggleMute = onToggleMute,
                            onToggleSolo = onToggleSolo,
                            onMasterFader = onMasterFader,
                            onMasterPan = onMasterPan,
                            modifier = Modifier.weight(1.25f)
                        )
                        MasterEqFxSection(
                            master = uiState.master,
                            isLocalMode = false,
                            onMasterEqBand = onMasterEqBand,
                            onApplyEqPreset = onApplyEqPreset,
                            onReverbChange = onReverbChange,
                            onDelayChange = onDelayChange,
                            onWarmthChange = onWarmthChange,
                            onBassBoostChange = onBassBoostChange,
                            onToggleLimiter = onToggleLimiter,
                            onMasterFader = onMasterFader,
                            onMasterPan = onMasterPan,
                            showMasterStrip = false,
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    DeckSubTabs(
                        selected = uiState.selectedMixerDeck,
                        onSelect = onSelectDeck
                    )
                    Spacer(Modifier.height(10.dp))
                    if (uiState.selectedMixerDeck == 0) {
                        ChannelsDeckSection(
                            uiState = uiState,
                            meters = meters,
                            onChannelFader = onChannelFader,
                            onChannelPan = onChannelPan,
                            onChannelEq = onChannelEq,
                            onToggleMute = onToggleMute,
                            onToggleSolo = onToggleSolo,
                            onMasterFader = onMasterFader,
                            onMasterPan = onMasterPan
                        )
                    } else {
                        MasterEqFxSection(
                            master = uiState.master,
                            isLocalMode = false,
                            onMasterEqBand = onMasterEqBand,
                            onApplyEqPreset = onApplyEqPreset,
                            onReverbChange = onReverbChange,
                            onDelayChange = onDelayChange,
                            onWarmthChange = onWarmthChange,
                            onBassBoostChange = onBassBoostChange,
                            onToggleLimiter = onToggleLimiter,
                            onMasterFader = onMasterFader,
                            onMasterPan = onMasterPan,
                            showMasterStrip = false
                        )
                    }
                }
            } else {
                // In local track mode, show full 5-band EQ + Bass Boost + Reverb + Master Volume/Pan directly
                MasterEqFxSection(
                    master = uiState.master,
                    isLocalMode = true,
                    onMasterEqBand = onMasterEqBand,
                    onApplyEqPreset = onApplyEqPreset,
                    onReverbChange = onReverbChange,
                    onDelayChange = onDelayChange,
                    onWarmthChange = onWarmthChange,
                    onBassBoostChange = onBassBoostChange,
                    onToggleLimiter = onToggleLimiter,
                    onMasterFader = onMasterFader,
                    onMasterPan = onMasterPan,
                    showMasterStrip = true
                )
            }

            Spacer(Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.mixer_double_tap_hint),
                style = MaterialTheme.typography.labelSmall,
                color = palette.textMuted,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )

            Spacer(Modifier.height(16.dp))

            // Bridge directly to booking a mixing/mastering session with Alex
            StudioGlassCard(
                accentColor = palette.amber,
                contentPadding = PaddingValues(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${uiState.groove.title} · ${uiState.bpm} BPM",
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.amberBright
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.brand_studio_aka),
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    StudioSecondaryButton(
                        text = stringResource(R.string.mixer_book_cta),
                        icon = Icons.Rounded.CalendarMonth,
                        accentColor = palette.amber,
                        onClick = onBookWithVibe,
                        tag = "mixer_book_vibe_button"
                    )
                }
            }

            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun ModeSegmentedBar(
    selected: MixerMode,
    onSelect: (MixerMode) -> Unit
) {
    val palette = StudioTheme.palette
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(palette.consoleWell)
            .border(1.dp, palette.hairline, shape)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        val items = listOf(
            MixerMode.STEM_SYNTH to Pair(stringResource(R.string.mixer_mode_stems), Icons.Rounded.Equalizer),
            MixerMode.LOCAL_TRACK to Pair(stringResource(R.string.mixer_mode_local), Icons.Rounded.AudioFile)
        )
        items.forEach { (mode, meta) ->
            val isSelected = selected == mode
            val bg = if (isSelected) {
                Brush.horizontalGradient(listOf(palette.cyan.copy(alpha = 0.28f), palette.violet.copy(alpha = 0.24f)))
            } else {
                Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(bg)
                    .border(
                        1.dp,
                        if (isSelected) palette.cyan.copy(alpha = 0.65f) else Color.Transparent,
                        RoundedCornerShape(10.dp)
                    )
                    .testTag("mixer_mode_${mode.name.lowercase()}")
                    .clickable { onSelect(mode) },
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = meta.second,
                        contentDescription = null,
                        tint = if (isSelected) palette.cyanBright else palette.textMuted,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = meta.first,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isSelected) palette.textPrimary else palette.textMuted
                    )
                }
            }
        }
    }
}

@Composable
private fun StemTransportCard(
    uiState: StudioUiState,
    onTogglePlayPause: () -> Unit,
    onStop: () -> Unit,
    onSelectGroove: (StudioGroove) -> Unit,
    onBpmChange: (Int) -> Unit
) {
    val palette = StudioTheme.palette
    StudioGlassCard(contentPadding = PaddingValues(14.dp)) {
        // Groove selector chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StudioGroove.entries.forEach { groove ->
                val active = uiState.groove == groove
                FilterChip(
                    selected = active,
                    onClick = { onSelectGroove(groove) },
                    label = {
                        Text(
                            text = groove.title,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = palette.consoleWell,
                        labelColor = palette.textSecondary,
                        selectedContainerColor = palette.cyan.copy(alpha = 0.22f),
                        selectedLabelColor = palette.cyanBright
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = active,
                        borderColor = palette.hairline,
                        selectedBorderColor = palette.cyan
                    ),
                    modifier = Modifier.testTag("groove_${groove.id}")
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        // Play / Stop + BPM control
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            if (uiState.isStemPlaying) listOf(palette.amber, palette.coral)
                            else listOf(palette.cyan, palette.emerald)
                        )
                    )
                    .testTag("mixer_play_pause_button")
                    .clickable(onClick = onTogglePlayPause),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (uiState.isStemPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = stringResource(
                        if (uiState.isStemPlaying) R.string.mixer_pause_cd else R.string.mixer_play_cd
                    ),
                    tint = palette.voidBg,
                    modifier = Modifier.size(28.dp)
                )
            }

            IconButton(
                onClick = onStop,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(palette.consoleWell)
                    .border(1.dp, palette.hairline, CircleShape)
                    .testTag("mixer_stop_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Stop,
                    contentDescription = stringResource(R.string.mixer_stop_cd),
                    tint = palette.textPrimary
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.mixer_bpm_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textMuted
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { onBpmChange(uiState.bpm - 1) },
                            modifier = Modifier.testTag("mixer_bpm_minus")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Remove,
                                contentDescription = "Decrease BPM",
                                tint = palette.textSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text(
                            text = "${uiState.bpm} BPM",
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.amberBright
                        )
                        IconButton(
                            onClick = { onBpmChange(uiState.bpm + 1) },
                            modifier = Modifier.testTag("mixer_bpm_plus")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Increase BPM",
                                tint = palette.textSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
                Slider(
                    value = uiState.bpm.toFloat(),
                    onValueChange = { onBpmChange(it.roundToInt()) },
                    valueRange = 70f..150f,
                    colors = SliderDefaults.colors(
                        thumbColor = palette.amber,
                        activeTrackColor = palette.amber,
                        inactiveTrackColor = palette.consoleTrack
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(28.dp)
                        .testTag("mixer_bpm_slider")
                )
            }
        }
    }
}

@Composable
private fun LocalTrackDeckCard(
    uiState: StudioUiState,
    onPickTrack: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onStop: () -> Unit,
    onSeek: (Int) -> Unit
) {
    val palette = StudioTheme.palette
    val track = uiState.localTrack
    StudioGlassCard(accentColor = palette.violet, contentPadding = PaddingValues(16.dp)) {
        if (track.uriString == null) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(palette.violet.copy(alpha = 0.18f))
                        .border(1.dp, palette.violet.copy(alpha = 0.5f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AudioFile,
                        contentDescription = null,
                        tint = palette.violetSoft,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.mixer_no_track_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.mixer_no_track_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
                Spacer(Modifier.height(14.dp))
                StudioPrimaryButton(
                    text = stringResource(R.string.mixer_import_track),
                    icon = Icons.Rounded.AudioFile,
                    onClick = onPickTrack,
                    tag = "mixer_import_track_button"
                )
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(palette.cyan, palette.violet)))
                        .testTag("local_play_pause_button")
                        .clickable(onClick = onTogglePlayPause),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (track.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = stringResource(
                            if (track.isPlaying) R.string.mixer_pause_cd else R.string.mixer_play_cd
                        ),
                        tint = palette.voidBg,
                        modifier = Modifier.size(28.dp)
                    )
                }
                IconButton(
                    onClick = onStop,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(palette.consoleWell)
                        .border(1.dp, palette.hairline, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Stop,
                        contentDescription = stringResource(R.string.mixer_stop_cd),
                        tint = palette.textPrimary
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.displayName ?: "Loading...",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${formatDurationMs(track.positionMs)} / ${formatDurationMs(track.durationMs)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.cyanBright
                    )
                }
                StudioSecondaryButton(
                    text = stringResource(R.string.mixer_change_track),
                    accentColor = palette.violetSoft,
                    onClick = onPickTrack,
                    tag = "mixer_change_track_button"
                )
            }
            Spacer(Modifier.height(8.dp))
            Slider(
                value = track.positionMs.toFloat().coerceIn(0f, track.durationMs.coerceAtLeast(1).toFloat()),
                onValueChange = { onSeek(it.roundToInt()) },
                valueRange = 0f..track.durationMs.coerceAtLeast(1).toFloat(),
                colors = SliderDefaults.colors(
                    thumbColor = palette.cyan,
                    activeTrackColor = palette.cyan,
                    inactiveTrackColor = palette.consoleTrack
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun DeckSubTabs(
    selected: Int,
    onSelect: (Int) -> Unit
) {
    val palette = StudioTheme.palette
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        val tabs = listOf(
            0 to Pair(stringResource(R.string.mixer_tab_channels), Icons.Rounded.Tune),
            1 to Pair(stringResource(R.string.mixer_tab_master_fx), Icons.Rounded.Equalizer)
        )
        tabs.forEach { (idx, meta) ->
            val active = selected == idx
            val color = if (idx == 0) palette.cyan else palette.amber
            Box(
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (active) color.copy(alpha = 0.16f) else palette.glassSurface)
                    .border(
                        1.dp,
                        if (active) color.copy(alpha = 0.7f) else palette.hairline,
                        RoundedCornerShape(12.dp)
                    )
                    .testTag("mixer_deck_tab_$idx")
                    .clickable { onSelect(idx) },
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = meta.second,
                        contentDescription = null,
                        tint = if (active) color else palette.textMuted,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = meta.first,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (active) color else palette.textSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun ChannelsDeckSection(
    uiState: StudioUiState,
    meters: MixerMeterSnapshot,
    onChannelFader: (Int, Float) -> Unit,
    onChannelPan: (Int, Float) -> Unit,
    onChannelEq: (Int, Float?, Float?, Float?) -> Unit,
    onToggleMute: (Int) -> Unit,
    onToggleSolo: (Int) -> Unit,
    onMasterFader: (Float) -> Unit,
    onMasterPan: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = StudioTheme.palette
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        uiState.channels.forEachIndexed { idx, ch ->
            MixerChannelStrip(
                channel = ch,
                level = meters.channelLevels.getOrElse(idx) { 0f },
                peak = meters.channelPeaks.getOrElse(idx) { 0f },
                accentColor = palette.channelColors.getOrElse(idx) { palette.cyan },
                onFaderChange = { onChannelFader(ch.index, it) },
                onPanChange = { onChannelPan(ch.index, it) },
                onEqLowChange = { onChannelEq(ch.index, it, null, null) },
                onEqMidChange = { onChannelEq(ch.index, null, it, null) },
                onEqHighChange = { onChannelEq(ch.index, null, null, it) },
                onToggleMute = { onToggleMute(ch.index) },
                onToggleSolo = { onToggleSolo(ch.index) }
            )
        }

        // Dedicated Stereo Master Bus Strip
        MasterChannelStrip(
            master = uiState.master,
            leftLevel = meters.masterLeft,
            rightLevel = meters.masterRight,
            leftPeak = meters.masterPeakLeft,
            rightPeak = meters.masterPeakRight,
            isClipping = meters.isClipping,
            onFaderChange = onMasterFader,
            onPanChange = onMasterPan
        )
    }
}

@Composable
private fun MasterChannelStrip(
    master: MasterBusState,
    leftLevel: Float,
    rightLevel: Float,
    leftPeak: Float,
    rightPeak: Float,
    isClipping: Boolean,
    onFaderChange: (Float) -> Unit,
    onPanChange: (Float) -> Unit
) {
    val palette = StudioTheme.palette
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier = Modifier
            .width(98.dp)
            .clip(shape)
            .background(palette.glassElevated)
            .border(
                1.2.dp,
                Brush.verticalGradient(listOf(palette.cyan, palette.amber)),
                shape
            )
            .padding(vertical = 8.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp)
                .height(4.dp)
                .clip(CircleShape)
                .background(Brush.horizontalGradient(listOf(palette.cyan, palette.amber)))
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.mixer_master_label),
            style = MaterialTheme.typography.titleSmall.copy(fontSize = 11.sp),
            color = palette.amberBright
        )
        Text(
            text = "MAIN L/R",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
            color = palette.cyanBright
        )
        Spacer(Modifier.height(10.dp))
        StudioPillBadge(
            text = if (isClipping) "CLIP" else "SAFE",
            color = if (isClipping) palette.crimson else palette.emerald
        )
        Spacer(Modifier.height(10.dp))
        ProRotaryKnob(
            value = (master.pan + 1f) * 0.5f,
            onValueChange = { onPanChange(it * 2f - 1f) },
            label = "BAL",
            readout = formatPanShort(master.pan),
            accentColor = palette.amber,
            knobSize = 36.dp,
            bipolar = true,
            defaultValue = 0.5f,
            tag = "master_pan_knob"
        )
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.height(232.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            LedVuMeter(
                level = leftLevel,
                peak = leftPeak,
                segments = 18,
                modifier = Modifier
                    .width(8.dp)
                    .fillMaxHeight()
                    .padding(vertical = 10.dp)
            )
            ProVerticalFader(
                value = master.fader,
                onValueChange = onFaderChange,
                accentColor = palette.amber,
                height = 232.dp,
                width = 48.dp,
                defaultValue = 0.80f,
                tag = "master_fader"
            )
            LedVuMeter(
                level = rightLevel,
                peak = rightPeak,
                segments = 18,
                modifier = Modifier
                    .width(8.dp)
                    .fillMaxHeight()
                    .padding(vertical = 10.dp)
            )
        }
        Spacer(Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(5.dp))
                .background(palette.consoleWell)
                .padding(vertical = 3.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "${master.dbLabel} dB",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 9.5.sp),
                color = palette.amberBright
            )
        }
    }
}

@Composable
private fun MasterEqFxSection(
    master: MasterBusState,
    isLocalMode: Boolean,
    onMasterEqBand: (Int, Float) -> Unit,
    onApplyEqPreset: (EqPreset) -> Unit,
    onReverbChange: (Float) -> Unit,
    onDelayChange: (Float) -> Unit,
    onWarmthChange: (Float) -> Unit,
    onBassBoostChange: (Float) -> Unit,
    onToggleLimiter: () -> Unit,
    onMasterFader: (Float) -> Unit,
    onMasterPan: (Float) -> Unit,
    showMasterStrip: Boolean,
    modifier: Modifier = Modifier
) {
    val palette = StudioTheme.palette
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 5-Band Graphic EQ
        StudioGlassCard(accentColor = palette.cyan, contentPadding = PaddingValues(14.dp)) {
            Text(
                text = stringResource(R.string.mixer_eq_title),
                style = MaterialTheme.typography.titleSmall,
                color = palette.cyanBright
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                EqPreset.entries.forEach { preset ->
                    val active = master.activePreset == preset
                    FilterChip(
                        selected = active,
                        onClick = { onApplyEqPreset(preset) },
                        label = { Text(preset.label, style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = palette.consoleWell,
                            labelColor = palette.textSecondary,
                            selectedContainerColor = palette.amber.copy(alpha = 0.22f),
                            selectedLabelColor = palette.amberBright
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = active,
                            borderColor = palette.hairline,
                            selectedBorderColor = palette.amber
                        ),
                        modifier = Modifier.testTag("eq_preset_${preset.id}")
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                StudioCatalog.eqBandLabels.forEachIndexed { idx, freqLabel ->
                    val db = master.eqBandsDb.getOrElse(idx) { 0f }
                    val bandColor = when (idx) {
                        0 -> palette.violet
                        1 -> palette.sky
                        2 -> palette.cyan
                        3 -> palette.amber
                        else -> palette.coral
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = formatDbShort(db),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                            color = bandColor
                        )
                        ProVerticalFader(
                            value = (db + 12f) / 24f,
                            onValueChange = { onMasterEqBand(idx, it * 24f - 12f) },
                            accentColor = bandColor,
                            height = 132.dp,
                            width = 48.dp,
                            defaultValue = 0.5f,
                            bipolar = true,
                            tag = "master_eq_band_$idx"
                        )
                        Text(
                            text = freqLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                            color = palette.textSecondary
                        )
                    }
                }
            }
        }

        // Master FX & Dynamics Rack
        StudioGlassCard(accentColor = palette.violet, contentPadding = PaddingValues(14.dp)) {
            Text(
                text = stringResource(R.string.mixer_fx_title),
                style = MaterialTheme.typography.titleSmall,
                color = palette.violetSoft
            )
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                ProRotaryKnob(
                    value = master.reverb,
                    onValueChange = onReverbChange,
                    label = stringResource(R.string.mixer_reverb),
                    readout = "${(master.reverb * 100).roundToInt()}%",
                    accentColor = palette.cyan,
                    knobSize = 54.dp,
                    defaultValue = 0.28f,
                    tag = "fx_reverb_knob"
                )
                if (isLocalMode) {
                    ProRotaryKnob(
                        value = master.bassBoost,
                        onValueChange = onBassBoostChange,
                        label = stringResource(R.string.mixer_bass_boost),
                        readout = "${(master.bassBoost * 100).roundToInt()}%",
                        accentColor = palette.violet,
                        knobSize = 54.dp,
                        defaultValue = 0.20f,
                        tag = "fx_bass_knob"
                    )
                    ProRotaryKnob(
                        value = (master.pan + 1f) * 0.5f,
                        onValueChange = { onMasterPan(it * 2f - 1f) },
                        label = stringResource(R.string.mixer_pan_short),
                        readout = formatPanShort(master.pan),
                        accentColor = palette.amber,
                        knobSize = 54.dp,
                        bipolar = true,
                        defaultValue = 0.5f,
                        tag = "fx_pan_knob"
                    )
                } else {
                    ProRotaryKnob(
                        value = master.delay,
                        onValueChange = onDelayChange,
                        label = stringResource(R.string.mixer_delay),
                        readout = "${(master.delay * 100).roundToInt()}%",
                        accentColor = palette.violet,
                        knobSize = 54.dp,
                        defaultValue = 0.20f,
                        tag = "fx_delay_knob"
                    )
                    ProRotaryKnob(
                        value = master.warmth,
                        onValueChange = onWarmthChange,
                        label = stringResource(R.string.mixer_warmth),
                        readout = "${(master.warmth * 100).roundToInt()}%",
                        accentColor = palette.amber,
                        knobSize = 54.dp,
                        defaultValue = 0.14f,
                        tag = "fx_warmth_knob"
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            if (showMasterStrip) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.mixer_master_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.amberBright
                    )
                    Spacer(Modifier.width(12.dp))
                    Slider(
                        value = master.fader,
                        onValueChange = onMasterFader,
                        colors = SliderDefaults.colors(
                            thumbColor = palette.amber,
                            activeTrackColor = palette.amber,
                            inactiveTrackColor = palette.consoleTrack
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "${master.dbLabel} dB",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textPrimary
                    )
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.consoleWell)
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.mixer_limiter),
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.emerald
                        )
                        Text(
                            text = "Prevents master output clipping",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textMuted
                        )
                    }
                    Switch(
                        checked = master.limiterEnabled,
                        onCheckedChange = { onToggleLimiter() },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = palette.voidBg,
                            checkedTrackColor = palette.emerald,
                            uncheckedThumbColor = palette.textMuted,
                            uncheckedTrackColor = palette.consoleTrack
                        ),
                        modifier = Modifier.testTag("master_limiter_switch")
                    )
                }
            }
        }
    }
}
