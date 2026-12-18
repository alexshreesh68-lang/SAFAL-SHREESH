package com.example

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.ActivityInfo
import android.net.Uri
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContactPhone
import androidx.compose.material.icons.outlined.Equalizer
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Piano
import androidx.compose.material.icons.rounded.ContactPhone
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Piano
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.model.StudioContactInfo
import com.example.model.StudioRoutes
import com.example.ui.components.AmbientStudioBackground
import com.example.ui.components.GradientText
import com.example.ui.screens.ContactScreen
import com.example.ui.screens.GalleryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MidiStudioScreen
import com.example.ui.screens.MixerScreen
import com.example.ui.screens.PhotoLightboxDialog
import com.example.ui.theme.StudioTheme
import com.example.viewmodel.StudioUiEvent
import com.example.viewmodel.StudioViewModel

private data class NavDestination(
    val route: String,
    @param:StringRes val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val studioDestinations = listOf(
    NavDestination(StudioRoutes.STUDIO, R.string.nav_studio, Icons.Rounded.Home, Icons.Outlined.Home),
    NavDestination(StudioRoutes.MIDI, R.string.nav_midi, Icons.Rounded.Piano, Icons.Outlined.Piano),
    NavDestination(StudioRoutes.MIXER, R.string.nav_mixer, Icons.Rounded.Equalizer, Icons.Outlined.Equalizer),
    NavDestination(StudioRoutes.GALLERY, R.string.nav_gallery, Icons.Rounded.PhotoLibrary, Icons.Outlined.PhotoLibrary),
    NavDestination(StudioRoutes.CONTACT, R.string.nav_contact, Icons.Rounded.ContactPhone, Icons.Outlined.ContactPhone)
)

@Composable
fun AlexStudioApp(
    viewModel: StudioViewModel = viewModel()
) {
    val palette = StudioTheme.palette
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val lifecycleOwner = LocalLifecycleOwner.current
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val meters by viewModel.meters.collectAsStateWithLifecycle()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: StudioRoutes.STUDIO

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                viewModel.pauseAllAudio()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is StudioUiEvent.ShowMessage -> {
                    snackbarHostState.showSnackbar(context.getString(event.messageRes))
                }
            }
        }
    }

    fun navigateTo(route: String) {
        if (currentRoute == route) return
        if (route != StudioRoutes.STUDIO) {
            viewModel.closeYouTubeInline()
        }
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun toggleDesktopOrientation(currentlyWide: Boolean) {
        val targetLandscape = !currentlyWide
        viewModel.setDesktopLandscapeForced(targetLandscape)
        activity?.requestedOrientation = if (targetLandscape) {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        } else {
            ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    fun launchSafe(intent: Intent, fallbackUrl: String? = null) {
        try {
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            if (fallbackUrl != null) {
                try {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(fallbackUrl)))
                    return
                } catch (_: Throwable) {
                }
            }
            viewModel.emitMessage(R.string.contact_no_app_error)
        } catch (_: Throwable) {
            viewModel.emitMessage(R.string.contact_no_app_error)
        }
    }

    fun dialStudio() = launchSafe(
        Intent(Intent.ACTION_DIAL, Uri.parse("tel:${StudioContactInfo.PHONE_E164}"))
    )

    fun emailStudio(subject: String = "Studio Inquiry - Alex Music Studio", body: String = "") {
        val mailUri = Uri.parse(
            "mailto:${StudioContactInfo.EMAIL}?subject=${Uri.encode(subject)}&body=${Uri.encode(body)}"
        )
        launchSafe(Intent(Intent.ACTION_SENDTO, mailUri))
    }

    fun openWhatsApp(message: String = "") {
        val encoded = if (message.isNotBlank()) "?text=${Uri.encode(message)}" else ""
        launchSafe(
            Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/${StudioContactInfo.PHONE_WHATSAPP}$encoded"))
        )
    }

    fun openMaps() {
        val query = Uri.encode(StudioContactInfo.LOCATION)
        val geo = Uri.parse("geo:${StudioContactInfo.LAT},${StudioContactInfo.LNG}?q=$query")
        val webFallback = "https://www.google.com/maps/search/?api=1&query=$query"
        launchSafe(Intent(Intent.ACTION_VIEW, geo), fallbackUrl = webFallback)
    }

    fun openUrl(url: String) {
        val trimmed = url.trim()
        if (trimmed.isEmpty()) return
        launchSafe(Intent(Intent.ACTION_VIEW, Uri.parse(trimmed)))
    }

    fun copyToClipboard(text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText(StudioContactInfo.STUDIO_NAME, text))
        viewModel.emitMessage(R.string.contact_copied)
    }

    val showMiniPlayer = uiState.isAnyAudioPlaying && currentRoute != StudioRoutes.MIXER

    AmbientStudioBackground {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWide = maxWidth >= 600.dp
            val isExpanded = maxWidth >= 840.dp

            Scaffold(
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (isWide) Modifier.windowInsetsPadding(WindowInsets.displayCutout) else Modifier),
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                snackbarHost = {
                    SnackbarHost(hostState = snackbarHostState) { data ->
                        Snackbar(
                            snackbarData = data,
                            containerColor = palette.glassElevated,
                            contentColor = palette.textPrimary,
                            actionColor = palette.cyanBright,
                            shape = RoundedCornerShape(12.dp)
                        )
                    }
                },
                topBar = {
                    if (isWide) {
                        DesktopWebsiteNavbar(
                            currentRoute = currentRoute,
                            isPlaying = uiState.isAnyAudioPlaying,
                            nowPlayingTitle = uiState.nowPlayingTitle,
                            isForcedLandscape = uiState.isDesktopLandscapeForced,
                            onNavigate = ::navigateTo,
                            onTogglePlay = viewModel::togglePlayPause,
                            onToggleLayout = { toggleDesktopOrientation(currentlyWide = true) }
                        )
                    }
                },
                bottomBar = {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        AnimatedVisibility(
                            visible = showMiniPlayer && !isWide,
                            enter = slideInVertically { it } + fadeIn(),
                            exit = slideOutVertically { it } + fadeOut()
                        ) {
                            FloatingConsoleMiniBar(
                                title = uiState.nowPlayingTitle,
                                isPlaying = uiState.isAnyAudioPlaying,
                                onTogglePlay = viewModel::togglePlayPause,
                                onOpenMixer = { navigateTo(StudioRoutes.MIXER) },
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                        if (!isWide) {
                            HorizontalDivider(color = palette.hairline.copy(alpha = 0.75f))
                            NavigationBar(
                                containerColor = palette.baseBg.copy(alpha = 0.96f),
                                contentColor = palette.textPrimary,
                                tonalElevation = 0.dp,
                                windowInsets = WindowInsets.navigationBars
                            ) {
                                studioDestinations.forEach { dest ->
                                    val selected = currentRoute == dest.route
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { navigateTo(dest.route) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = stringResource(dest.labelRes)
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = stringResource(dest.labelRes),
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                                    fontSize = 9.5.sp
                                                ),
                                                maxLines = 1
                                            )
                                        },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = palette.cyanBright,
                                            selectedTextColor = palette.cyanBright,
                                            indicatorColor = palette.cyan.copy(alpha = 0.16f),
                                            unselectedIconColor = palette.textMuted,
                                            unselectedTextColor = palette.textMuted
                                        ),
                                        modifier = Modifier.testTag("nav_${dest.route}")
                                    )
                                }
                            }
                        }
                    }
                }
            ) { innerPadding ->
                val contentBottom = innerPadding.calculateBottomPadding() + if (isWide) 8.dp else 0.dp
                val nonHeroTop = if (isWide) innerPadding.calculateTopPadding() else 0.dp

                NavHost(
                    navController = navController,
                    startDestination = StudioRoutes.STUDIO,
                    modifier = Modifier.fillMaxSize()
                ) {
                    composable(StudioRoutes.STUDIO) {
                        HomeScreen(
                            uiState = uiState,
                            isWide = isWide,
                            contentPadding = innerPadding,
                            onToggleDesktopLayout = { toggleDesktopOrientation(currentlyWide = isWide) },
                            onOpenMidi = { navigateTo(StudioRoutes.MIDI) },
                            onOpenMixer = { navigateTo(StudioRoutes.MIXER) },
                            onOpenGallery = { navigateTo(StudioRoutes.GALLERY) },
                            onOpenPhoto = viewModel::openLightbox,
                            onOpenContact = { navigateTo(StudioRoutes.CONTACT) },
                            onSelectZone = viewModel::selectZone,
                            onInquireService = { service ->
                                viewModel.prefillBookingForService(service.title)
                                navigateTo(StudioRoutes.CONTACT)
                            },
                            onPlayYouTubeInline = viewModel::playYouTubeInline,
                            onCloseYouTubeInline = viewModel::closeYouTubeInline,
                            onOpenUrl = ::openUrl,
                            onSaveYouTubeSongs = viewModel::saveYouTubeSongs,
                            onCallStudio = ::dialStudio,
                            onEmailStudio = { emailStudio() },
                            onOpenMaps = ::openMaps
                        )
                    }
                    composable(StudioRoutes.MIDI) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .then(if (!isWide) Modifier.statusBarsPadding() else Modifier)
                        ) {
                            MidiStudioScreen(
                                uiState = uiState,
                                isWide = isWide,
                                contentPadding = PaddingValues(top = nonHeroTop, bottom = contentBottom),
                                onSelectViewMode = viewModel::setMidiViewMode,
                                onSelectPianoTone = viewModel::setPianoTone,
                                onSelectGuitarTone = viewModel::setGuitarTone,
                                onShiftOctave = viewModel::shiftOctave,
                                onSelectFretOffset = viewModel::setFretOffset,
                                onToggleSustain = { viewModel.setMidiSustain(!uiState.midi.sustain) },
                                onToggleChordAssist = viewModel::toggleChordAssist,
                                onPianoNoteOn = { note -> viewModel.playPianoNote(note) },
                                onPianoNoteOff = { note -> viewModel.releasePianoNote(note) },
                                onPluckGuitar = { s, fret -> viewModel.pluckGuitarString(s, fret) },
                                onSelectGuitarChord = { chord -> viewModel.selectGuitarChord(chord, strumNow = true) },
                                onVolumeChange = viewModel::updateMidiVolume,
                                onReverbChange = viewModel::updateMidiReverb,
                                onToggleRecord = viewModel::toggleMidiRecording,
                                onToggleLoopPlay = viewModel::toggleMidiLoopPlayback,
                                onClearRecording = viewModel::clearMidiRecording,
                                onToggleMetronome = viewModel::toggleMetronome,
                                onToggleBackingBeat = viewModel::togglePlayPause
                            )
                        }
                    }
                    composable(StudioRoutes.MIXER) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .then(if (!isWide) Modifier.statusBarsPadding() else Modifier)
                        ) {
                            MixerScreen(
                                uiState = uiState,
                                meters = meters,
                                isExpanded = isWide,
                                contentPadding = PaddingValues(top = nonHeroTop, bottom = contentBottom),
                                onSelectMode = viewModel::selectMixerMode,
                                onSelectDeck = viewModel::selectMixerDeck,
                                onTogglePlayPause = viewModel::togglePlayPause,
                                onStop = viewModel::stopPlayback,
                                onSelectGroove = viewModel::selectGroove,
                                onBpmChange = viewModel::setBpm,
                                onChannelFader = viewModel::updateChannelFader,
                                onChannelPan = viewModel::updateChannelPan,
                                onChannelEq = viewModel::updateChannelEq,
                                onToggleMute = viewModel::toggleMute,
                                onToggleSolo = viewModel::toggleSolo,
                                onMasterFader = viewModel::updateMasterFader,
                                onMasterPan = viewModel::updateMasterPan,
                                onMasterEqBand = viewModel::updateMasterEqBand,
                                onApplyEqPreset = viewModel::applyEqPreset,
                                onReverbChange = viewModel::updateReverb,
                                onDelayChange = viewModel::updateDelay,
                                onWarmthChange = viewModel::updateWarmth,
                                onBassBoostChange = viewModel::updateBassBoost,
                                onToggleLimiter = viewModel::toggleLimiter,
                                onResetConsole = viewModel::resetConsole,
                                onSaveMix = viewModel::saveMixPreset,
                                onPickLocalTrack = viewModel::loadLocalTrack,
                                onSeekLocalTrack = viewModel::seekLocalTrack,
                                onBookWithVibe = {
                                    viewModel.prefillBookingForService("Pro Mixing", attachVibe = true)
                                    navigateTo(StudioRoutes.CONTACT)
                                }
                            )
                        }
                    }
                    composable(StudioRoutes.GALLERY) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .then(if (!isWide) Modifier.statusBarsPadding() else Modifier)
                        ) {
                            GalleryScreen(
                                uiState = uiState,
                                isExpanded = isExpanded,
                                isWide = isWide,
                                contentPadding = PaddingValues(top = nonHeroTop, bottom = contentBottom),
                                onSelectCategory = viewModel::selectPhotoCategory,
                                onToggleUnifiedStage = viewModel::setUnifiedStudioStage,
                                onOpenLightbox = viewModel::openLightbox
                            )
                        }
                    }
                    composable(StudioRoutes.CONTACT) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .then(if (!isWide) Modifier.statusBarsPadding() else Modifier)
                        ) {
                            ContactScreen(
                                uiState = uiState,
                                isExpanded = isWide,
                                contentPadding = PaddingValues(top = nonHeroTop, bottom = contentBottom),
                                onCallStudio = ::dialStudio,
                                onEmailStudio = { emailStudio() },
                                onOpenWhatsApp = { openWhatsApp() },
                                onOpenMaps = ::openMaps,
                                onCopyText = ::copyToClipboard,
                                onOpenUrl = ::openUrl,
                                onSaveSocialLinks = viewModel::saveSocialLinks,
                                onUpdateBooking = viewModel::updateBooking,
                                onSubmitEmailBooking = {
                                    if (viewModel.validateBooking()) {
                                        emailStudio(
                                            subject = "Booking: ${uiState.booking.selectedServiceTitle} - ${uiState.booking.name.trim()}",
                                            body = viewModel.buildBookingMessageText()
                                        )
                                    }
                                },
                                onSubmitWhatsAppBooking = {
                                    if (viewModel.validateBooking()) {
                                        openWhatsApp(viewModel.buildBookingMessageText())
                                    }
                                },
                                onOpenMixer = { navigateTo(StudioRoutes.MIXER) }
                            )
                        }
                    }
                }
            }

            val activeLightboxId = uiState.lightboxPhotoId
            if (activeLightboxId != null) {
                PhotoLightboxDialog(
                    initialPhotoId = activeLightboxId,
                    unifiedStage = uiState.unifiedStudioStage,
                    onToggleUnifiedStage = viewModel::setUnifiedStudioStage,
                    onDismiss = viewModel::closeLightbox
                )
            }
        }
    }
}

@Composable
private fun DesktopWebsiteNavbar(
    currentRoute: String,
    isPlaying: Boolean,
    nowPlayingTitle: String,
    isForcedLandscape: Boolean,
    onNavigate: (String) -> Unit,
    onTogglePlay: () -> Unit,
    onToggleLayout: () -> Unit
) {
    val palette = StudioTheme.palette
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.baseBg.copy(alpha = 0.96f))
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
                .padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Brand wordmark
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onNavigate(StudioRoutes.STUDIO) }
                    .padding(horizontal = 4.dp, vertical = 4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(Brush.linearGradient(listOf(palette.cyan, palette.amber))),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = stringResource(R.string.app_name),
                        tint = palette.voidBg,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column {
                    GradientText(
                        text = stringResource(R.string.brand_artist_name),
                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold),
                        colors = palette.heroGradient,
                        maxLines = 1
                    )
                    Text(
                        text = "ALEX MUSIC STUDIO",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                        color = palette.amberBright,
                        maxLines = 1
                    )
                }
            }

            // Center horizontal website navigation links
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 16.dp)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                studioDestinations.forEach { dest ->
                    val selected = currentRoute == dest.route
                    Column(
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .testTag("nav_${dest.route}")
                            .clickable { onNavigate(dest.route) }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                contentDescription = null,
                                tint = if (selected) palette.cyanBright else palette.textMuted,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = stringResource(dest.labelRes),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontSize = 13.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (selected) palette.cyanBright else palette.textSecondary,
                                maxLines = 1
                            )
                        }
                        Spacer(Modifier.height(3.dp))
                        Box(
                            modifier = Modifier
                                .width(if (selected) 24.dp else 0.dp)
                                .height(2.dp)
                                .clip(CircleShape)
                                .background(palette.cyan)
                        )
                    }
                }
            }

            // Right utility actions: mini-player + mobile/desktop toggle + Book CTA
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (isPlaying && currentRoute != StudioRoutes.MIXER) {
                    Row(
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(CircleShape)
                            .background(palette.emerald.copy(alpha = 0.16f))
                            .border(1.dp, palette.emerald.copy(alpha = 0.55f), CircleShape)
                            .clickable(onClick = onTogglePlay)
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Pause, contentDescription = stringResource(R.string.mixer_pause_cd), tint = palette.emerald, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = nowPlayingTitle.substringBefore(" ·"),
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.emerald,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                IconButton(
                    onClick = onToggleLayout,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(palette.consoleWell)
                        .border(1.dp, palette.hairline, CircleShape)
                        .testTag("toggle_desktop_mode_wide")
                ) {
                    Icon(
                        imageVector = if (isForcedLandscape) Icons.Rounded.Smartphone else Icons.Rounded.DesktopWindows,
                        contentDescription = stringResource(R.string.layout_toggle_cd),
                        tint = palette.cyanBright,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Brush.horizontalGradient(listOf(palette.amber, palette.coral)))
                        .testTag("navbar_book_button")
                        .clickable { onNavigate(StudioRoutes.CONTACT) }
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.hero_cta_book),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.voidBg,
                        maxLines = 1
                    )
                }
            }
        }
        HorizontalDivider(
            color = palette.cyan.copy(alpha = 0.25f),
            thickness = 1.dp
        )
    }
}

@Composable
private fun FloatingConsoleMiniBar(
    title: String,
    isPlaying: Boolean,
    onTogglePlay: () -> Unit,
    onOpenMixer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = StudioTheme.palette
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(palette.glassElevated)
            .border(
                1.dp,
                Brush.horizontalGradient(listOf(palette.cyan.copy(alpha = 0.65f), palette.amber.copy(alpha = 0.55f))),
                shape
            )
            .testTag("floating_mini_player")
            .clickable(onClick = onOpenMixer)
            .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(palette.cyan.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = null,
                    tint = palette.cyanBright,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
            Column {
                Text(
                    text = stringResource(R.string.mixer_mini_now_playing),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                    color = palette.emerald
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        IconButton(
            onClick = onTogglePlay,
            modifier = Modifier.testTag("mini_player_toggle")
        ) {
            Icon(
                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = stringResource(
                    if (isPlaying) R.string.mixer_pause_cd else R.string.mixer_play_cd
                ),
                tint = palette.amberBright
            )
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
