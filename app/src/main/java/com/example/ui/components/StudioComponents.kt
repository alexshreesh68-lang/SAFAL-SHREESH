package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.model.GradeProfile
import com.example.model.StudioPhoto
import com.example.ui.theme.StudioTheme
import kotlin.math.max

/**
 * Deep obsidian ambient background with atmospheric cyan/amber/violet studio light blooms
 * and a delicate futuristic architectural grid.
 */
@Composable
fun AmbientStudioBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = StudioTheme.palette
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.voidBg)
            .drawBehind {
                // Top-left electric cyan bloom
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(palette.cyan.copy(alpha = 0.14f), Color.Transparent),
                        center = Offset(size.width * 0.1f, size.height * 0.08f),
                        radius = size.width * 0.85f
                    ),
                    radius = size.width * 0.85f,
                    center = Offset(size.width * 0.1f, size.height * 0.08f)
                )
                // Mid-right analog amber bloom
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(palette.amber.copy(alpha = 0.10f), Color.Transparent),
                        center = Offset(size.width * 0.92f, size.height * 0.42f),
                        radius = size.width * 0.78f
                    ),
                    radius = size.width * 0.78f,
                    center = Offset(size.width * 0.92f, size.height * 0.42f)
                )
                // Bottom-left ultraviolet glow
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(palette.violet.copy(alpha = 0.10f), Color.Transparent),
                        center = Offset(size.width * 0.2f, size.height * 0.92f),
                        radius = size.width * 0.75f
                    ),
                    radius = size.width * 0.75f,
                    center = Offset(size.width * 0.2f, size.height * 0.92f)
                )
                // Faint studio blueprint grid
                val stepPx = 44.dp.toPx()
                val lineColor = palette.textMuted.copy(alpha = 0.045f)
                var x = 0f
                while (x <= size.width) {
                    drawLine(lineColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                    x += stepPx
                }
                var y = 0f
                while (y <= size.height) {
                    drawLine(lineColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                    y += stepPx
                }
            },
        content = content
    )
}

/**
 * Renders any [StudioPhoto] inside the exact same unified dark acoustic studio backdrop
 * ([R.drawable.img_studio_stage_bg_1797606591033]) with matching cyan/amber rim lighting.
 * Transparent cutouts sit directly on the stage; full-scene photos dissolve smoothly into
 * the stage via an offscreen elliptical alpha mask and harmonized color grading when
 * [unifiedStage] is true.
 */
@Composable
fun UnifiedStudioPhoto(
    photo: StudioPhoto,
    modifier: Modifier = Modifier,
    unifiedStage: Boolean = true,
    showRimGlow: Boolean = true,
    fitOriginalInLightbox: Boolean = false,
    @DrawableRes customBackdropRes: Int = R.drawable.img_studio_stage_bg_1797606591033
) {
    val palette = StudioTheme.palette
    val context = LocalContext.current
    val request = remember(photo.drawableRes) {
        ImageRequest.Builder(context)
            .data(photo.drawableRes)
            .crossfade(220)
            .build()
    }
    val colorFilter = remember(photo.gradeProfile, unifiedStage) {
        if (!unifiedStage && !photo.isCutout) null else buildStudioColorFilter(photo.gradeProfile)
    }

    Box(
        modifier = modifier.background(palette.baseBg),
        contentAlignment = Alignment.BottomCenter
    ) {
        // Shared studio stage backdrop (always visible for cutouts & unified stage mode)
        if (unifiedStage || photo.isCutout) {
            Image(
                painter = painterResource(id = customBackdropRes),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            // Soft overhead & split cyan/amber rim bloom behind subject
            if (showRimGlow) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(palette.spotlightGlow, Color.Transparent),
                            center = Offset(size.width * 0.5f, size.height * 0.16f),
                            radius = max(size.width, size.height) * 0.68f
                        )
                    )
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                palette.cyanRim.copy(alpha = 0.28f),
                                Color.Transparent,
                                Color.Transparent,
                                palette.amberRim.copy(alpha = 0.26f)
                            )
                        )
                    )
                }
            }
        }

        // Subject layer
        if (photo.isCutout) {
            val alignment = if (photo.id == "mic_session") Alignment.TopCenter else Alignment.BottomCenter
            AsyncImage(
                model = request,
                contentDescription = photo.title,
                contentScale = ContentScale.Fit,
                alignment = alignment,
                colorFilter = colorFilter,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        compositingStrategy = CompositingStrategy.Offscreen
                        if (photo.id == "white_minimal") {
                            scaleX = 1.04f
                            scaleY = 1.04f
                        }
                    }
                    .drawWithContent {
                        drawContent()
                        // Subtle bottom fade so cutout anchors smoothly into the dark stage floor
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
        } else if (unifiedStage && !fitOriginalInLightbox) {
            val maskRadiusX = when (photo.gradeProfile) {
                GradeProfile.OUTDOOR_COOL -> 0.54f
                GradeProfile.DREAM_DUSK -> 0.86f
                else -> 0.76f
            }
            AsyncImage(
                model = request,
                contentDescription = photo.title,
                contentScale = ContentScale.Crop,
                alignment = BiasAlignment(photo.biasX, photo.biasY),
                colorFilter = colorFilter,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        compositingStrategy = CompositingStrategy.Offscreen
                        scaleX = photo.studioScale
                        scaleY = photo.studioScale
                    }
                    .drawWithContent {
                        drawContent()
                        // Smooth radial dissolve so edges melt straight into the shared studio stage
                        val cx = size.width * (0.5f + photo.biasX * 0.15f)
                        val cy = size.height * 0.44f
                        val r = max(size.width * maskRadiusX, size.height * 0.56f)
                        drawRect(
                            brush = Brush.radialGradient(
                                0.0f to Color.Black,
                                0.52f to Color.Black.copy(alpha = 0.96f),
                                0.78f to Color.Black.copy(alpha = 0.48f),
                                1.0f to Color.Transparent,
                                center = Offset(cx, cy),
                                radius = r
                            ),
                            blendMode = BlendMode.DstIn
                        )
                        // Extra bottom edge melt
                        drawRect(
                            brush = Brush.verticalGradient(
                                0.0f to Color.Black.copy(alpha = 0.86f),
                                0.18f to Color.Black,
                                0.76f to Color.Black,
                                1.0f to Color.Transparent
                            ),
                            blendMode = BlendMode.DstIn
                        )
                    }
            )
        } else {
            AsyncImage(
                model = request,
                contentDescription = photo.title,
                contentScale = if (fitOriginalInLightbox) ContentScale.Fit else ContentScale.Crop,
                alignment = BiasAlignment(photo.biasX, photo.biasY),
                colorFilter = if (unifiedStage) colorFilter else null,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Foreground atmospheric tint tying every frame into the exact same cyan/amber studio key
        if ((unifiedStage || photo.isCutout) && showRimGlow && !fitOriginalInLightbox) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            palette.cyan.copy(alpha = 0.10f),
                            Color.Transparent,
                            Color.Transparent,
                            palette.amber.copy(alpha = 0.10f)
                        )
                    )
                )
                drawRect(
                    brush = Brush.verticalGradient(
                        0.0f to palette.voidBg.copy(alpha = 0.18f),
                        0.55f to Color.Transparent,
                        1.0f to palette.voidBg.copy(alpha = 0.55f)
                    )
                )
            }
        }
    }
}

private fun buildStudioColorFilter(profile: GradeProfile): ColorFilter {
    val matrix = when (profile) {
        GradeProfile.CUTOUT_CLEAN -> ColorMatrix(
            floatArrayOf(
                0.96f, 0f, 0f, 0f, -4f,
                0f, 0.98f, 0f, 0f, -2f,
                0f, 0f, 1.04f, 0f, 4f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        GradeProfile.SPOTLIGHT_DARK -> ColorMatrix(
            floatArrayOf(
                1.02f, 0f, 0f, 0f, -4f,
                0f, 1.02f, 0f, 0f, -2f,
                0f, 0f, 1.06f, 0f, 4f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        GradeProfile.CINEMA_DARK -> ColorMatrix(
            floatArrayOf(
                0.94f, 0.02f, 0f, 0f, -10f,
                0f, 0.96f, 0.04f, 0f, -8f,
                0f, 0.02f, 1.06f, 0f, -2f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        GradeProfile.CRIMSON_POP -> ColorMatrix(
            floatArrayOf(
                1.06f, 0f, 0f, 0f, -8f,
                0f, 0.90f, 0.04f, 0f, -10f,
                0f, 0.02f, 1.02f, 0f, -4f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        GradeProfile.OUTDOOR_COOL -> {
            // Pull back outdoor green brightness while keeping dark silhouette & warm highlights
            val desat = ColorMatrix().apply { setToSaturation(0.58f) }
            val grade = ColorMatrix(
                floatArrayOf(
                    0.96f, 0f, 0f, 0f, -18f,
                    0f, 0.84f, 0.08f, 0f, -20f,
                    0f, 0.06f, 1.06f, 0f, -6f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            grade.timesAssign(desat)
            grade
        }
        GradeProfile.DREAM_DUSK -> ColorMatrix(
            floatArrayOf(
                0.86f, 0f, 0.12f, 0f, -24f,
                0f, 0.84f, 0.08f, 0f, -22f,
                0.06f, 0.06f, 1.04f, 0f, -6f,
                0f, 0f, 0f, 1f, 0f
            )
        )
    }
    return ColorFilter.colorMatrix(matrix)
}

@Composable
fun GradientText(
    text: String,
    style: TextStyle,
    colors: List<Color>,
    modifier: Modifier = Modifier,
    textAlign: TextAlign = TextAlign.Start,
    maxLines: Int = Int.MAX_VALUE
) {
    val brush = remember(colors) { Brush.horizontalGradient(colors) }
    Text(
        text = text,
        style = style.copy(brush = brush),
        textAlign = textAlign,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
    )
}

@Composable
fun StudioGlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(18.dp),
    accentColor: Color? = null,
    backgroundColor: Color = StudioTheme.palette.glassSurface,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    val palette = StudioTheme.palette
    val borderBrush = remember(accentColor, palette.hairline, palette.cyan, palette.amber) {
        if (accentColor != null) {
            Brush.linearGradient(
                listOf(
                    accentColor.copy(alpha = 0.55f),
                    palette.hairline.copy(alpha = 0.45f),
                    accentColor.copy(alpha = 0.22f)
                )
            )
        } else {
            Brush.linearGradient(
                listOf(
                    palette.cyan.copy(alpha = 0.26f),
                    palette.hairline.copy(alpha = 0.65f),
                    palette.amber.copy(alpha = 0.20f)
                )
            )
        }
    }
    Surface(
        modifier = modifier
            .clip(shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = shape,
        color = backgroundColor,
        border = BorderStroke(1.dp, borderBrush)
    ) {
        Column(modifier = Modifier.padding(contentPadding), content = content)
    }
}

@Composable
fun StudioSectionHeader(
    kicker: String,
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    kickerColor: Color = StudioTheme.palette.cyan,
    titleColors: List<Color> = StudioTheme.palette.titleGradient,
    trailing: (@Composable () -> Unit)? = null
) {
    val palette = StudioTheme.palette
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .width(18.dp)
                            .height(2.5.dp)
                            .clip(CircleShape)
                            .background(kickerColor)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = kicker,
                        style = MaterialTheme.typography.labelMedium,
                        color = kickerColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(6.dp))
                GradientText(
                    text = title,
                    style = MaterialTheme.typography.headlineLarge,
                    colors = titleColors,
                    maxLines = 2
                )
            }
            if (trailing != null) {
                Spacer(Modifier.width(12.dp))
                trailing()
            }
        }
        if (!subtitle.isNullOrBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary
            )
        }
    }
}

@Composable
fun StudioPillBadge(
    text: String,
    color: Color,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null
) {
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(color.copy(alpha = 0.14f))
            .border(1.dp, color.copy(alpha = 0.45f), CircleShape)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(13.dp)
            )
            Spacer(Modifier.width(5.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun StudioPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    tag: String = "",
    gradientColors: List<Color> = StudioTheme.palette.ctaGradient,
    enabled: Boolean = true
) {
    val palette = StudioTheme.palette
    val shape = RoundedCornerShape(14.dp)
    val brush = remember(gradientColors) { Brush.horizontalGradient(gradientColors) }
    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(shape)
            .background(if (enabled) brush else Brush.horizontalGradient(listOf(palette.hairline, palette.hairline)))
            .then(if (tag.isNotEmpty()) Modifier.testTag(tag) else Modifier)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = palette.voidBg,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = palette.voidBg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun StudioSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    accentColor: Color = StudioTheme.palette.amber,
    tag: String = ""
) {
    val palette = StudioTheme.palette
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(shape)
            .background(palette.glassElevated.copy(alpha = 0.85f))
            .border(1.dp, accentColor.copy(alpha = 0.55f), shape)
            .then(if (tag.isNotEmpty()) Modifier.testTag(tag) else Modifier)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun StudioAccentDivider(modifier: Modifier = Modifier) {
    val palette = StudioTheme.palette
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(1.dp)
    ) {
        drawRect(
            brush = Brush.horizontalGradient(
                listOf(
                    Color.Transparent,
                    palette.cyan.copy(alpha = 0.45f),
                    palette.amber.copy(alpha = 0.35f),
                    Color.Transparent
                )
            ),
            size = Size(size.width, size.height)
        )
    }
}

@Composable
fun zoneAccentColor(index: Int): Color {
    val palette = StudioTheme.palette
    return when (index % 4) {
        0 -> palette.cyan
        1 -> palette.amber
        2 -> palette.violet
        else -> palette.emerald
    }
}

fun formatDurationMs(ms: Int): String {
    val totalSec = (ms / 1000).coerceAtLeast(0)
    val min = totalSec / 60
    val sec = totalSec % 60
    return "$min:${sec.toString().padStart(2, '0')}"
}
