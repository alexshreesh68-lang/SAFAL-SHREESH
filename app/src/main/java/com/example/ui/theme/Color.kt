package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Core Obsidian Studio Surfaces
val ObsidianVoid = Color(0xFF05070D)
val ObsidianBase = Color(0xFF080C15)
val ObsidianSurface = Color(0xFF0E1422)
val ObsidianElevated = Color(0xFF151D30)
val ObsidianCard = Color(0xFF111828)
val ObsidianBorder = Color(0xFF23304A)
val ObsidianBorderSoft = Color(0x3340C4FF)

// Futuristic Signature Accents
val ElectricCyan = Color(0xFF00E5FF)
val CyanBright = Color(0xFF7CF3FF)
val CyanDim = Color(0xFF006D7A)
val AnalogAmber = Color(0xFFFFB020)
val AmberBright = Color(0xFFFFD67A)
val AmberDim = Color(0xFF6B4700)
val UltraViolet = Color(0xFFA855F7)
val VioletSoft = Color(0xFFD8B4FE)
val CrimsonPulse = Color(0xFFFF3B5C)
val EmeraldSignal = Color(0xFF00E676)
val SkySignal = Color(0xFF38BDF8)
val CoralSignal = Color(0xFFFF6B6B)

// High-Contrast Tinted Typography
val IceWhite = Color(0xFFF0F6FF)
val SilverMist = Color(0xFFB4C3DC)
val SlateMuted = Color(0xFF7B8CA8)

// Hardware Console Finishes
val ConsoleWell = Color(0xFF04060B)
val ConsoleTrack = Color(0xFF1B2438)
val ConsoleRail = Color(0xFF2A3650)
val FaderCapTop = Color(0xFFE2E8F0)
val FaderCapMid = Color(0xFF64748B)
val FaderCapBottom = Color(0xFF1E293B)

@Immutable
data class StudioPalette(
    val voidBg: Color = ObsidianVoid,
    val baseBg: Color = ObsidianBase,
    val glassSurface: Color = Color(0xCC0E1422),
    val glassElevated: Color = Color(0xE6151D30),
    val hairline: Color = ObsidianBorder,
    val hairlineGlow: Color = ObsidianBorderSoft,
    val cyan: Color = ElectricCyan,
    val cyanBright: Color = CyanBright,
    val amber: Color = AnalogAmber,
    val amberBright: Color = AmberBright,
    val violet: Color = UltraViolet,
    val violetSoft: Color = VioletSoft,
    val crimson: Color = CrimsonPulse,
    val emerald: Color = EmeraldSignal,
    val sky: Color = SkySignal,
    val coral: Color = CoralSignal,
    val textPrimary: Color = IceWhite,
    val textSecondary: Color = SilverMist,
    val textMuted: Color = SlateMuted,
    val consoleWell: Color = ConsoleWell,
    val consoleTrack: Color = ConsoleTrack,
    val consoleRail: Color = ConsoleRail,
    val faderCapTop: Color = FaderCapTop,
    val faderCapMid: Color = FaderCapMid,
    val faderCapBottom: Color = FaderCapBottom,
    val heroGradient: List<Color> = listOf(ElectricCyan, IceWhite, AnalogAmber),
    val titleGradient: List<Color> = listOf(CyanBright, IceWhite, VioletSoft),
    val warmGradient: List<Color> = listOf(AmberBright, AnalogAmber, CoralSignal),
    val ctaGradient: List<Color> = listOf(ElectricCyan, SkySignal, UltraViolet),
    val channelColors: List<Color> = listOf(
        CrimsonPulse,
        AnalogAmber,
        UltraViolet,
        ElectricCyan,
        EmeraldSignal,
        CoralSignal
    ),
    val whatsappGreen: Color = Color(0xFF25D366),
    val youtubeRed: Color = Color(0xFFFF3333),
    val instagramPink: Color = Color(0xFFE1306C),
    val tiktokCyan: Color = Color(0xFF25F4EE),
    val facebookBlue: Color = Color(0xFF3B82F6),
    val spotifyGreen: Color = Color(0xFF1DB954),
    val soundcloudOrange: Color = Color(0xFFFF5500),
    val scrimTop: Color = Color(0x9905070D),
    val scrimBottom: Color = Color(0xF505070D),
    val spotlightGlow: Color = Color(0x337CF3FF),
    val cyanRim: Color = Color(0x4400E5FF),
    val amberRim: Color = Color(0x3DFFB020)
)

val LocalStudioPalette = staticCompositionLocalOf { StudioPalette() }
