package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Piano
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.StudioCatalog
import com.example.model.StudioPhoto
import com.example.model.StudioService
import com.example.model.StudioZone
import com.example.ui.components.GradientText
import com.example.ui.components.StudioAccentDivider
import com.example.ui.components.StudioGlassCard
import com.example.ui.components.StudioPillBadge
import com.example.ui.components.StudioPrimaryButton
import com.example.ui.components.StudioSecondaryButton
import com.example.ui.components.StudioSectionHeader
import com.example.ui.components.UnifiedStudioPhoto
import com.example.ui.components.YouTubeSongsSection
import com.example.ui.components.zoneAccentColor
import com.example.ui.theme.StudioTheme
import com.example.viewmodel.StudioUiState
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun HomeScreen(
    uiState: StudioUiState,
    isWide: Boolean,
    contentPadding: PaddingValues,
    onToggleDesktopLayout: () -> Unit,
    onOpenMidi: () -> Unit,
    onOpenMixer: () -> Unit,
    onOpenGallery: () -> Unit,
    onOpenPhoto: (String) -> Unit,
    onOpenContact: () -> Unit,
    onSelectZone: (Int) -> Unit,
    onInquireService: (StudioService) -> Unit,
    onPlayYouTubeInline: (Int) -> Unit,
    onCloseYouTubeInline: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onSaveYouTubeSongs: (List<Pair<String, String>>) -> Unit,
    onCallStudio: () -> Unit,
    onEmailStudio: () -> Unit,
    onOpenMaps: () -> Unit
) {
    val palette = StudioTheme.palette
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(
                top = if (isWide) contentPadding.calculateTopPadding() else 0.dp,
                bottom = contentPadding.calculateBottomPadding() + 24.dp
            ),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 1. Desktop-Grade Full-Bleed Website Hero Banner
        if (isWide) {
            DesktopHeroBanner(
                isPlaying = uiState.isAnyAudioPlaying,
                onOpenMidi = onOpenMidi,
                onOpenMixer = onOpenMixer,
                onOpenContact = onOpenContact
            )
        } else {
            MobileHeroBanner(
                isPlaying = uiState.isAnyAudioPlaying,
                onToggleDesktopLayout = onToggleDesktopLayout,
                onOpenMidi = onOpenMidi,
                onOpenMixer = onOpenMixer,
                onOpenContact = onOpenContact,
                onOpenMaps = onOpenMaps
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 1280.dp)
                .padding(horizontal = if (isWide) 32.dp else 16.dp)
        ) {
            Spacer(Modifier.height(if (isWide) 20.dp else 14.dp))

            // 2. Quick Studio Spec Strip
            StudioHighlightStrip(isWide = isWide)

            Spacer(Modifier.height(34.dp))

            // 3. 3 Featured YouTube Songs Showcase (with live embedded player + editor)
            YouTubeSongsSection(
                songs = uiState.youtubeSongs,
                activeSlot = uiState.activeYouTubeSlot,
                isWide = isWide,
                onPlayInline = onPlayYouTubeInline,
                onCloseInline = onCloseYouTubeInline,
                onOpenExternal = onOpenUrl,
                onSaveSongs = onSaveYouTubeSongs
            )

            Spacer(Modifier.height(34.dp))

            // 4. Interactive MIDI & Mixer Dual Feature Banner
            InteractiveToolsBanner(
                isWide = isWide,
                onOpenMidi = onOpenMidi,
                onOpenMixer = onOpenMixer
            )

            Spacer(Modifier.height(34.dp))

            // 5. About & Short Description
            AboutArtistSection(
                isWide = isWide,
                unifiedStage = uiState.unifiedStudioStage,
                onOpenGuitarPhoto = { onOpenPhoto("guitar_spotlight") }
            )

            Spacer(Modifier.height(34.dp))

            // 6. Real Studio Music Setup Showcase
            StudioSetupSection(
                isWide = isWide,
                selectedZoneIndex = uiState.selectedZoneIndex,
                onSelectZone = onSelectZone
            )

            Spacer(Modifier.height(34.dp))

            // 7. Unified-Stage Visual Lookbook
            LookbookPreviewSection(
                isWide = isWide,
                unifiedStage = uiState.unifiedStudioStage,
                onOpenGallery = onOpenGallery,
                onOpenPhoto = onOpenPhoto
            )

            Spacer(Modifier.height(34.dp))

            // 8. Studio Services
            ServicesSection(
                isWide = isWide,
                onInquireService = onInquireService
            )

            Spacer(Modifier.height(36.dp))
            StudioAccentDivider()
            Spacer(Modifier.height(26.dp))

            // 9. Website-style Studio Footer
            StudioFooterSection(
                isWide = isWide,
                onCallStudio = onCallStudio,
                onEmailStudio = onEmailStudio,
                onOpenMaps = onOpenMaps,
                onOpenContact = onOpenContact,
                onOpenMidi = onOpenMidi,
                onOpenMixer = onOpenMixer,
                onOpenGallery = onOpenGallery
            )

            Spacer(Modifier.height(14.dp))
        }
    }
}

@Composable
private fun DesktopHeroBanner(
    isPlaying: Boolean,
    onOpenMidi: () -> Unit,
    onOpenMixer: () -> Unit,
    onOpenContact: () -> Unit
) {
    val palette = StudioTheme.palette
    val phase = rememberHeroWavePhase(isPlaying)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(420.dp)
            .background(palette.voidBg)
    ) {
        HeroBackdropLayers(phase = phase, isPlaying = isPlaying)

        Row(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 1280.dp)
                .align(Alignment.Center)
                .padding(horizontal = 36.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            // Left editorial website column
            Column(
                modifier = Modifier.weight(1.15f),
                verticalArrangement = Arrangement.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StudioPillBadge(
                        text = stringResource(R.string.brand_studio_aka),
                        color = palette.amber,
                        icon = Icons.Rounded.GraphicEq
                    )
                    StudioPillBadge(
                        text = stringResource(R.string.brand_location_short),
                        color = palette.cyanBright,
                        icon = Icons.Rounded.LocationOn
                    )
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.brand_kicker),
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.cyanBright,
                    letterSpacing = 2.6.sp
                )
                Spacer(Modifier.height(4.dp))
                GradientText(
                    text = stringResource(R.string.brand_artist_name),
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = 48.sp,
                        lineHeight = 54.sp
                    ),
                    colors = palette.heroGradient,
                    maxLines = 1
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.brand_tagline),
                    style = MaterialTheme.typography.bodyLarge,
                    color = palette.textSecondary,
                    maxLines = 2
                )
                Spacer(Modifier.height(22.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StudioPrimaryButton(
                        text = "Guitar & Piano MIDI",
                        icon = Icons.Rounded.Piano,
                        onClick = onOpenMidi,
                        tag = "hero_open_midi_button"
                    )
                    StudioSecondaryButton(
                        text = stringResource(R.string.hero_cta_mixer),
                        icon = Icons.Rounded.Equalizer,
                        accentColor = palette.cyan,
                        onClick = onOpenMixer,
                        tag = "hero_launch_mixer_button"
                    )
                    StudioSecondaryButton(
                        text = stringResource(R.string.hero_cta_book),
                        icon = Icons.Rounded.Mic,
                        accentColor = palette.amber,
                        onClick = onOpenContact,
                        tag = "hero_book_studio_button"
                    )
                }
            }

            // Right dramatic Alex mic cutout
            Box(
                modifier = Modifier
                    .weight(0.85f)
                    .fillMaxHeight(),
                contentAlignment = Alignment.TopCenter
            ) {
                Image(
                    painter = painterResource(id = R.drawable.photo_alex_mic),
                    contentDescription = stringResource(R.string.brand_artist_name),
                    contentScale = ContentScale.Fit,
                    alignment = Alignment.TopCenter,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                        .drawWithContent {
                            drawContent()
                            drawRect(
                                brush = Brush.verticalGradient(
                                    0.0f to Color.Black,
                                    0.78f to Color.Black,
                                    1.0f to Color.Transparent
                                ),
                                blendMode = BlendMode.DstIn
                            )
                        }
                )
            }
        }
    }
}

@Composable
private fun MobileHeroBanner(
    isPlaying: Boolean,
    onToggleDesktopLayout: () -> Unit,
    onOpenMidi: () -> Unit,
    onOpenMixer: () -> Unit,
    onOpenContact: () -> Unit,
    onOpenMaps: () -> Unit
) {
    val palette = StudioTheme.palette
    val phase = rememberHeroWavePhase(isPlaying)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(540.dp)
            .background(palette.voidBg)
    ) {
        HeroBackdropLayers(phase = phase, isPlaying = isPlaying)

        Image(
            painter = painterResource(id = R.drawable.photo_alex_mic),
            contentDescription = stringResource(R.string.brand_artist_name),
            contentScale = ContentScale.Fit,
            alignment = Alignment.TopCenter,
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(top = 4.dp, bottom = 148.dp)
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .drawWithContent {
                    drawContent()
                    drawRect(
                        brush = Brush.verticalGradient(
                            0.0f to Color.Black,
                            0.74f to Color.Black,
                            1.0f to Color.Transparent
                        ),
                        blendMode = BlendMode.DstIn
                    )
                }
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to palette.voidBg.copy(alpha = 0.45f),
                        0.32f to Color.Transparent,
                        0.58f to palette.voidBg.copy(alpha = 0.72f),
                        0.82f to palette.voidBg.copy(alpha = 0.94f),
                        1.0f to palette.voidBg
                    )
                )
        )

        // Top mini bar with Desktop landscape view toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(palette.voidBg.copy(alpha = 0.72f))
                    .border(1.dp, palette.cyan.copy(alpha = 0.45f), CircleShape)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(if (isPlaying) palette.emerald else palette.cyan)
                )
                Spacer(Modifier.width(7.dp))
                Text(
                    text = "AMS · STUDIO",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.cyanBright
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                StudioPillBadge(
                    text = stringResource(R.string.brand_location_short),
                    color = palette.amberBright,
                    icon = Icons.Rounded.LocationOn,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable(onClick = onOpenMaps)
                )
                IconButton(
                    onClick = onToggleDesktopLayout,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(palette.voidBg.copy(alpha = 0.72f))
                        .border(1.dp, palette.cyan.copy(alpha = 0.55f), CircleShape)
                        .testTag("toggle_desktop_mode_mobile")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DesktopWindows,
                        contentDescription = stringResource(R.string.layout_toggle_cd),
                        tint = palette.cyanBright,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(horizontal = 18.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(R.string.brand_kicker),
                style = MaterialTheme.typography.labelMedium,
                color = palette.cyanBright,
                letterSpacing = 2.2.sp
            )
            Spacer(Modifier.height(4.dp))
            GradientText(
                text = stringResource(R.string.brand_artist_name),
                style = MaterialTheme.typography.displayLarge.copy(fontSize = 33.sp, lineHeight = 38.sp),
                colors = palette.heroGradient,
                maxLines = 1
            )
            Spacer(Modifier.height(6.dp))
            StudioPillBadge(
                text = stringResource(R.string.brand_studio_aka),
                color = palette.amber,
                icon = Icons.Rounded.GraphicEq
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.brand_tagline),
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary,
                maxLines = 2
            )
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StudioPrimaryButton(
                    text = "MIDI Lab",
                    icon = Icons.Rounded.Piano,
                    onClick = onOpenMidi,
                    tag = "hero_open_midi_button",
                    modifier = Modifier.weight(1f)
                )
                StudioSecondaryButton(
                    text = "Mixer",
                    icon = Icons.Rounded.Equalizer,
                    accentColor = palette.cyan,
                    onClick = onOpenMixer,
                    tag = "hero_launch_mixer_button",
                    modifier = Modifier.weight(1f)
                )
                StudioSecondaryButton(
                    text = "Book",
                    icon = Icons.Rounded.Mic,
                    accentColor = palette.amber,
                    onClick = onOpenContact,
                    tag = "hero_book_studio_button",
                    modifier = Modifier.weight(0.9f)
                )
            }
        }
    }
}

@Composable
private fun rememberHeroWavePhase(isPlaying: Boolean): Float {
    val infinite = rememberInfiniteTransition(label = "hero_wave")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isPlaying) 1400 else 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )
    return phase
}

@Composable
private fun HeroBackdropLayers(phase: Float, isPlaying: Boolean) {
    val palette = StudioTheme.palette
    Image(
        painter = painterResource(id = R.drawable.img_studio_console_setup_1797606593263),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = 0.34f }
    )
    Image(
        painter = painterResource(id = R.drawable.img_studio_stage_bg_1797606591033),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = 0.56f }
    )
    Canvas(modifier = Modifier.fillMaxSize()) {
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(palette.cyan.copy(alpha = 0.24f), Color.Transparent),
                center = Offset(size.width * 0.22f, size.height * 0.35f),
                radius = size.width * 0.55f
            )
        )
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(palette.amber.copy(alpha = 0.22f), Color.Transparent),
                center = Offset(size.width * 0.80f, size.height * 0.38f),
                radius = size.width * 0.52f
            )
        )
        val barCount = 34
        val gap = 6.dp.toPx()
        val barW = ((size.width - gap * (barCount + 1)) / barCount).coerceAtLeast(3f)
        val baseY = size.height * 0.72f
        for (i in 0 until barCount) {
            val wave = (sin(phase + i * 0.38f) * 0.5f + 0.5f) *
                (sin(phase * 0.6f - i * 0.21f) * 0.35f + 0.65f)
            val barH = 12.dp.toPx() + wave * (if (isPlaying) 64.dp.toPx() else 32.dp.toPx())
            val x = gap + i * (barW + gap)
            val color = if (i < barCount / 2) palette.cyan else palette.amber
            drawRoundRect(
                color = color.copy(alpha = if (isPlaying) 0.22f else 0.10f),
                topLeft = Offset(x, baseY - barH),
                size = Size(barW, barH),
                cornerRadius = CornerRadius(3f, 3f)
            )
        }
        drawRect(
            brush = Brush.verticalGradient(
                0.0f to Color.Transparent,
                0.76f to Color.Transparent,
                1.0f to palette.voidBg
            )
        )
    }
}

@Composable
private fun StudioHighlightStrip(isWide: Boolean) {
    val palette = StudioTheme.palette
    val stats = buildList {
        add(Triple(stringResource(R.string.stat_engine_value), stringResource(R.string.stat_engine_label), palette.cyan))
        add(Triple("16-VOICE", "GUITAR & PIANO MIDI", palette.emerald))
        add(Triple(stringResource(R.string.stat_console_value), stringResource(R.string.stat_console_label), palette.amber))
        if (isWide) add(Triple(stringResource(R.string.stat_city_value), stringResource(R.string.stat_city_label), palette.violetSoft))
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        stats.forEach { (value, label, color) ->
            StudioGlassCard(
                modifier = Modifier.weight(1f),
                accentColor = color,
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp)
            ) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleSmall,
                    color = color,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                    color = palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun InteractiveToolsBanner(
    isWide: Boolean,
    onOpenMidi: () -> Unit,
    onOpenMixer: () -> Unit
) {
    val palette = StudioTheme.palette
    val midiCard: @Composable (Modifier) -> Unit = { mod ->
        StudioGlassCard(
            modifier = mod.testTag("home_midi_banner"),
            accentColor = palette.cyan,
            onClick = onOpenMidi,
            contentPadding = PaddingValues(18.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(palette.cyan.copy(alpha = 0.16f))
                            .border(1.dp, palette.cyan.copy(alpha = 0.55f), RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Piano, contentDescription = null, tint = palette.cyanBright, modifier = Modifier.size(26.dp))
                    }
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text("PLAY LIVE INSTRUMENTS", style = MaterialTheme.typography.labelSmall, color = palette.cyanBright)
                        Text("Guitar & Piano MIDI", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
                        Text("6-string strum fretboard, multi-touch keys, USB MIDI & loop recorder.", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                    }
                }
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = palette.cyanBright)
            }
        }
    }

    val mixerCard: @Composable (Modifier) -> Unit = { mod ->
        StudioGlassCard(
            modifier = mod.testTag("home_mixer_banner"),
            accentColor = palette.amber,
            onClick = onOpenMixer,
            contentPadding = PaddingValues(18.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(palette.amber.copy(alpha = 0.16f))
                            .border(1.dp, palette.amber.copy(alpha = 0.55f), RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Equalizer, contentDescription = null, tint = palette.amberBright, modifier = Modifier.size(26.dp))
                    }
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text("REAL DSP CONSOLE", style = MaterialTheme.typography.labelSmall, color = palette.amberBright)
                        Text("Pro Audio Mixing Desk", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
                        Text("6-channel faders, 5-band EQ, reverb, delay, limiter & local audio import.", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                    }
                }
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = palette.amberBright)
            }
        }
    }

    if (isWide) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            midiCard(Modifier.weight(1f))
            mixerCard(Modifier.weight(1f))
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            midiCard(Modifier.fillMaxWidth())
            mixerCard(Modifier.fillMaxWidth())
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AboutArtistSection(
    isWide: Boolean,
    unifiedStage: Boolean,
    onOpenGuitarPhoto: () -> Unit
) {
    val palette = StudioTheme.palette
    val guitarPhoto = StudioCatalog.photos.first { it.id == "guitar_spotlight" }

    StudioSectionHeader(
        kicker = stringResource(R.string.about_kicker),
        title = stringResource(R.string.about_title),
        kickerColor = palette.amber,
        titleColors = palette.warmGradient
    )
    Spacer(Modifier.height(14.dp))

    StudioGlassCard(accentColor = palette.cyan, contentPadding = PaddingValues(16.dp)) {
        if (isWide) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                UnifiedStudioPhoto(
                    photo = guitarPhoto,
                    unifiedStage = unifiedStage,
                    modifier = Modifier
                        .width(230.dp)
                        .aspectRatio(0.78f)
                        .clip(RoundedCornerShape(16.dp))
                        .border(1.dp, palette.amber.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                        .clickable(onClick = onOpenGuitarPhoto)
                )
                Column(modifier = Modifier.weight(1f)) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StudioPillBadge(stringResource(R.string.about_pill_vocals), palette.cyan)
                        StudioPillBadge(stringResource(R.string.about_pill_producer), palette.amber)
                        StudioPillBadge(stringResource(R.string.about_pill_engineer), palette.violetSoft)
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = stringResource(R.string.about_body),
                        style = MaterialTheme.typography.bodyLarge,
                        color = palette.textSecondary
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = stringResource(R.string.brand_location_full),
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.cyanBright
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.Top
            ) {
                UnifiedStudioPhoto(
                    photo = guitarPhoto,
                    unifiedStage = unifiedStage,
                    modifier = Modifier
                        .width(126.dp)
                        .aspectRatio(0.74f)
                        .clip(RoundedCornerShape(14.dp))
                        .border(1.dp, palette.amber.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                        .clickable(onClick = onOpenGuitarPhoto)
                )
                Column(modifier = Modifier.weight(1f)) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        StudioPillBadge(stringResource(R.string.about_pill_vocals), palette.cyan)
                        StudioPillBadge(stringResource(R.string.about_pill_producer), palette.amber)
                        StudioPillBadge(stringResource(R.string.about_pill_engineer), palette.violetSoft)
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = stringResource(R.string.brand_location_full),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.cyanBright
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "ALEX SHREESH",
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.textPrimary
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.about_body),
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary
            )
        }
    }
}

@Composable
private fun StudioSetupSection(
    isWide: Boolean,
    selectedZoneIndex: Int,
    onSelectZone: (Int) -> Unit
) {
    val palette = StudioTheme.palette
    val zones = StudioCatalog.studioZones
    val activeZone = zones.getOrElse(selectedZoneIndex) { zones.first() }
    val accent = zoneAccentColor(activeZone.accentIndex)

    StudioSectionHeader(
        kicker = stringResource(R.string.setup_kicker),
        title = stringResource(R.string.setup_title),
        subtitle = stringResource(R.string.setup_subtitle),
        kickerColor = palette.cyan,
        titleColors = palette.titleGradient
    )
    Spacer(Modifier.height(12.dp))

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        zones.forEachIndexed { idx, zone ->
            val selected = idx == selectedZoneIndex
            val chipColor = zoneAccentColor(zone.accentIndex)
            FilterChip(
                selected = selected,
                onClick = { onSelectZone(idx) },
                label = { Text(zone.tabLabel, style = MaterialTheme.typography.labelMedium) },
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = palette.glassSurface,
                    labelColor = palette.textSecondary,
                    selectedContainerColor = chipColor.copy(alpha = 0.22f),
                    selectedLabelColor = chipColor
                ),
                border = FilterChipDefaults.filterChipBorder(true, selected, palette.hairline, chipColor),
                modifier = Modifier.testTag("studio_zone_tab_${zone.id}")
            )
        }
    }

    Spacer(Modifier.height(10.dp))

    AnimatedContent(
        targetState = activeZone,
        transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(180)) },
        label = "studio_zone_card"
    ) { zone ->
        StudioZoneShowcaseCard(zone = zone, accent = accent, isWide = isWide)
    }
}

@Composable
private fun StudioZoneShowcaseCard(zone: StudioZone, accent: Color, isWide: Boolean) {
    val palette = StudioTheme.palette
    StudioGlassCard(accentColor = accent, contentPadding = PaddingValues(0.dp)) {
        if (isWide) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .weight(1.1f)
                        .aspectRatio(16f / 10f)
                ) {
                    Image(
                        painter = painterResource(id = zone.imageRes),
                        contentDescription = zone.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    StudioPillBadge(
                        text = zone.tabLabel.uppercase(),
                        color = accent,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(14.dp)
                    )
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(22.dp)
                ) {
                    Text(zone.title, style = MaterialTheme.typography.headlineMedium, color = palette.textPrimary)
                    Spacer(Modifier.height(8.dp))
                    Text(zone.description, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                    Spacer(Modifier.height(16.dp))
                    ZoneSpecsGrid(zone = zone, accent = accent)
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9.5f)
            ) {
                Image(
                    painter = painterResource(id = zone.imageRes),
                    contentDescription = zone.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.0f to Color.Transparent,
                                0.55f to Color.Transparent,
                                1.0f to palette.voidBg.copy(alpha = 0.92f)
                            )
                        )
                )
                StudioPillBadge(
                    text = zone.tabLabel.uppercase(),
                    color = accent,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp)
                )
                Text(
                    text = zone.title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = palette.textPrimary,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                )
            }
            Column(modifier = Modifier.padding(16.dp)) {
                Text(zone.description, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                Spacer(Modifier.height(14.dp))
                ZoneSpecsGrid(zone = zone, accent = accent)
            }
        }
    }
}

@Composable
private fun ZoneSpecsGrid(zone: StudioZone, accent: Color) {
    val palette = StudioTheme.palette
    zone.specs.chunked(2).forEach { pairRow ->
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            pairRow.forEach { (k, v) ->
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.consoleWell.copy(alpha = 0.85f))
                        .border(1.dp, palette.hairline.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Text(k, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = accent)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = v,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun LookbookPreviewSection(
    isWide: Boolean,
    unifiedStage: Boolean,
    onOpenGallery: () -> Unit,
    onOpenPhoto: (String) -> Unit
) {
    val palette = StudioTheme.palette
    StudioSectionHeader(
        kicker = stringResource(R.string.lookbook_kicker),
        title = stringResource(R.string.lookbook_title),
        kickerColor = palette.violetSoft,
        titleColors = palette.heroGradient,
        trailing = {
            TextButton(onClick = onOpenGallery, modifier = Modifier.testTag("home_view_all_gallery")) {
                Text(stringResource(R.string.lookbook_view_all), style = MaterialTheme.typography.labelLarge, color = palette.cyanBright)
                Spacer(Modifier.width(4.dp))
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = palette.cyanBright, modifier = Modifier.size(16.dp))
            }
        }
    )
    Spacer(Modifier.height(12.dp))

    if (isWide) {
        // Desktop 4-column showcase of all 8 unified photos
        StudioCatalog.photos.chunked(4).forEach { rowPhotos ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                rowPhotos.forEach { photo ->
                    LookbookPhotoCard(
                        photo = photo,
                        unifiedStage = unifiedStage,
                        onClick = { onOpenPhoto(photo.id) },
                        modifier = Modifier.weight(1f)
                    )
                }
                repeat(4 - rowPhotos.size) { Spacer(Modifier.weight(1f)) }
            }
            Spacer(Modifier.height(12.dp))
        }
    } else {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(StudioCatalog.photos, key = { it.id }) { photo ->
                LookbookPhotoCard(
                    photo = photo,
                    unifiedStage = unifiedStage,
                    onClick = { onOpenPhoto(photo.id) },
                    modifier = Modifier.width(168.dp)
                )
            }
        }
    }
}

@Composable
private fun LookbookPhotoCard(
    photo: StudioPhoto,
    unifiedStage: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = StudioTheme.palette
    val shape = RoundedCornerShape(18.dp)
    Box(
        modifier = modifier
            .aspectRatio(0.74f)
            .clip(shape)
            .border(
                1.dp,
                Brush.linearGradient(listOf(palette.cyan.copy(alpha = 0.5f), palette.amber.copy(alpha = 0.35f))),
                shape
            )
            .testTag("lookbook_photo_${photo.id}")
            .clickable(onClick = onClick)
    ) {
        UnifiedStudioPhoto(photo = photo, unifiedStage = unifiedStage, modifier = Modifier.fillMaxSize())
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Transparent,
                        0.60f to Color.Transparent,
                        1.0f to palette.voidBg.copy(alpha = 0.92f)
                    )
                )
        )
        Column(modifier = Modifier.align(Alignment.BottomStart).padding(12.dp)) {
            Text(photo.category.name, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = palette.cyanBright)
            Text(
                text = photo.title,
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ServicesSection(isWide: Boolean, onInquireService: (StudioService) -> Unit) {
    val palette = StudioTheme.palette
    StudioSectionHeader(
        kicker = stringResource(R.string.services_kicker),
        title = stringResource(R.string.services_title),
        subtitle = stringResource(R.string.services_tap_hint),
        kickerColor = palette.amber,
        titleColors = palette.warmGradient
    )
    Spacer(Modifier.height(14.dp))

    val columns = if (isWide) 2 else 1
    StudioCatalog.services.chunked(columns).forEach { rowItems ->
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            rowItems.forEach { service ->
                ServiceCard(service = service, onClick = { onInquireService(service) }, modifier = Modifier.weight(1f))
            }
        }
        Spacer(Modifier.height(10.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ServiceCard(service: StudioService, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val palette = StudioTheme.palette
    val accent = zoneAccentColor(service.accentIndex)
    val icon = when (service.accentIndex) {
        0 -> Icons.Rounded.Mic
        1 -> Icons.Rounded.Tune
        2 -> Icons.Rounded.Headphones
        else -> Icons.Rounded.MusicNote
    }
    StudioGlassCard(
        modifier = modifier.testTag("service_card_${service.id}"),
        accentColor = accent,
        onClick = onClick,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(accent.copy(alpha = 0.16f))
                        .border(1.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(11.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(service.tag, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = accent)
                    Text(service.title, style = MaterialTheme.typography.titleLarge.copy(fontSize = 16.sp), color = palette.textPrimary)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.services_inquire), style = MaterialTheme.typography.labelMedium, color = accent)
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(service.description, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
        Spacer(Modifier.height(10.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            service.deliverables.forEach { item -> StudioPillBadge(text = item, color = accent) }
        }
    }
}

@Composable
private fun StudioFooterSection(
    isWide: Boolean,
    onCallStudio: () -> Unit,
    onEmailStudio: () -> Unit,
    onOpenMaps: () -> Unit,
    onOpenContact: () -> Unit,
    onOpenMidi: () -> Unit,
    onOpenMixer: () -> Unit,
    onOpenGallery: () -> Unit
) {
    val palette = StudioTheme.palette
    if (isWide) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1.4f)) {
                GradientText(
                    text = stringResource(R.string.brand_artist_name),
                    style = MaterialTheme.typography.displaySmall,
                    colors = palette.heroGradient
                )
                Spacer(Modifier.height(4.dp))
                Text(stringResource(R.string.brand_studio_aka), style = MaterialTheme.typography.labelMedium, color = palette.amberBright)
                Spacer(Modifier.height(8.dp))
                Text(stringResource(R.string.brand_tagline), style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                Spacer(Modifier.height(10.dp))
                Text(stringResource(R.string.brand_footer_note), style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
            }
            Column(modifier = Modifier.weight(0.8f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("NAVIGATION", style = MaterialTheme.typography.labelSmall, color = palette.cyanBright)
                TextButton(onClick = onOpenMidi) { Text("MIDI Studio", color = palette.textSecondary) }
                TextButton(onClick = onOpenMixer) { Text("Pro Mixer", color = palette.textSecondary) }
                TextButton(onClick = onOpenGallery) { Text("Gallery", color = palette.textSecondary) }
                TextButton(onClick = onOpenContact) { Text("Contact", color = palette.textSecondary) }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("DIRECT STUDIO", style = MaterialTheme.typography.labelSmall, color = palette.amberBright)
                StudioPillBadge(
                    text = stringResource(R.string.brand_phone_intl),
                    color = palette.cyan,
                    icon = Icons.Rounded.Call,
                    modifier = Modifier.minimumInteractiveComponentSize().clickable(onClick = onCallStudio)
                )
                StudioPillBadge(
                    text = stringResource(R.string.brand_email),
                    color = palette.violetSoft,
                    icon = Icons.Rounded.Email,
                    modifier = Modifier.minimumInteractiveComponentSize().clickable(onClick = onEmailStudio)
                )
                StudioPillBadge(
                    text = stringResource(R.string.brand_location_full),
                    color = palette.amber,
                    icon = Icons.Rounded.LocationOn,
                    modifier = Modifier.minimumInteractiveComponentSize().clickable(onClick = onOpenMaps)
                )
            }
        }
    } else {
        Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            GradientText(
                text = stringResource(R.string.brand_artist_name),
                style = MaterialTheme.typography.displaySmall,
                colors = palette.heroGradient
            )
            Spacer(Modifier.height(4.dp))
            Text(stringResource(R.string.brand_studio_aka), style = MaterialTheme.typography.labelMedium, color = palette.amberBright)
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                StudioPillBadge(
                    text = stringResource(R.string.brand_phone_display),
                    color = palette.cyan,
                    icon = Icons.Rounded.Call,
                    modifier = Modifier.minimumInteractiveComponentSize().clickable(onClick = onCallStudio)
                )
                StudioPillBadge(
                    text = stringResource(R.string.brand_location_short),
                    color = palette.amber,
                    icon = Icons.Rounded.LocationOn,
                    modifier = Modifier.minimumInteractiveComponentSize().clickable(onClick = onOpenMaps)
                )
            }
            Spacer(Modifier.height(4.dp))
            StudioPillBadge(
                text = stringResource(R.string.brand_email),
                color = palette.violetSoft,
                icon = Icons.Rounded.Email,
                modifier = Modifier.minimumInteractiveComponentSize().clickable(onClick = onEmailStudio)
            )
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StudioSecondaryButton(text = "MIDI", icon = Icons.Rounded.Piano, accentColor = palette.cyan, onClick = onOpenMidi)
                StudioSecondaryButton(text = "Mixer", icon = Icons.Rounded.PlayArrow, accentColor = palette.amber, onClick = onOpenMixer)
            }
            Spacer(Modifier.height(16.dp))
            Text(stringResource(R.string.brand_footer_note), style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
        }
    }
}
