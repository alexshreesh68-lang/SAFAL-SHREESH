package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.MixerChannelState
import com.example.model.MixerMeterSnapshot
import com.example.ui.theme.StudioTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Real-time oscilloscope + 16-band spectrum analyzer rendered directly from [MixerMeterSnapshot].
 */
@Composable
fun LiveSpectrumOscilloscope(
    snapshot: MixerMeterSnapshot,
    isPlaying: Boolean,
    modeTag: String,
    keyOrStatus: String,
    modifier: Modifier = Modifier
) {
    val palette = StudioTheme.palette
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(104.dp)
            .clip(shape)
            .background(palette.consoleWell)
            .border(
                width = 1.dp,
                brush = Brush.horizontalGradient(
                    listOf(
                        palette.cyan.copy(alpha = if (isPlaying) 0.55f else 0.25f),
                        palette.hairline,
                        palette.amber.copy(alpha = if (isPlaying) 0.55f else 0.22f)
                    )
                ),
                shape = shape
            )
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            // Horizontal calibration lines
            val gridColor = palette.textMuted.copy(alpha = 0.12f)
            drawLine(gridColor, Offset(0f, h * 0.25f), Offset(w, h * 0.25f), 1f)
            drawLine(gridColor, Offset(0f, h * 0.50f), Offset(w, h * 0.50f), 1f)
            drawLine(gridColor, Offset(0f, h * 0.75f), Offset(w, h * 0.75f), 1f)

            // 16 segmented spectrum bars
            val bands = snapshot.spectrumBands
            val count = bands.size.coerceAtLeast(1)
            val gap = 4.dp.toPx()
            val barW = ((w - gap * (count - 1)) / count).coerceAtLeast(2f)
            val segments = 10
            val segGap = 2.dp.toPx()
            val maxBarH = h - 18.dp.toPx()
            val segH = ((maxBarH - segGap * (segments - 1)) / segments).coerceAtLeast(1.5f)

            for (i in 0 until count) {
                val level = if (isPlaying) bands[i].coerceIn(0.04f, 1f) else 0.03f
                val litCount = (level * segments).roundToInt().coerceIn(0, segments)
                val x = i * (barW + gap)
                for (s in 0 until segments) {
                    val y = h - (s + 1) * segH - s * segGap
                    val ratio = (s + 1f) / segments
                    val segColor = when {
                        s >= litCount -> palette.consoleTrack.copy(alpha = 0.55f)
                        ratio > 0.85f -> palette.crimson
                        ratio > 0.65f -> palette.amber
                        ratio > 0.35f -> palette.cyan
                        else -> palette.emerald
                    }
                    drawRoundRect(
                        color = segColor.copy(alpha = if (s < litCount) 0.85f else 0.35f),
                        topLeft = Offset(x, y),
                        size = Size(barW, segH),
                        cornerRadius = CornerRadius(2f, 2f)
                    )
                }
            }

            // Live oscilloscope waveform overlay
            val wave = snapshot.waveform
            if (wave.size >= 2) {
                val path = Path()
                val midY = h * 0.54f
                val amp = h * 0.34f
                for (i in wave.indices) {
                    val px = (i.toFloat() / (wave.size - 1)) * w
                    val py = midY - (if (isPlaying) wave[i] else 0f) * amp
                    if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                }
                drawPath(
                    path = path,
                    brush = Brush.horizontalGradient(listOf(palette.cyanBright, palette.textPrimary, palette.amberBright)),
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
                    alpha = if (isPlaying) 0.92f else 0.32f
                )
            }
        }

        // Top HUD bar inside analyzer
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(if (isPlaying) palette.emerald else palette.textMuted)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = modeTag,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.cyanBright
                )
            }
            Text(
                text = keyOrStatus,
                style = MaterialTheme.typography.labelSmall,
                color = palette.amberBright
            )
            Text(
                text = if (snapshot.isClipping) stringResource(R.string.mixer_clip)
                else "BAR ${snapshot.bar}.${snapshot.beat}",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = if (snapshot.isClipping) palette.crimson else palette.textSecondary
            )
        }
    }
}

/**
 * Tactile hardware-style vertical fader with glowing fill, recessed slot, brushed metallic cap,
 * dB calibration ticks, vertical drag, and double-tap reset.
 */
@Composable
fun ProVerticalFader(
    value: Float,
    onValueChange: (Float) -> Unit,
    accentColor: Color,
    modifier: Modifier = Modifier,
    height: Dp = 156.dp,
    width: Dp = 44.dp,
    defaultValue: Float = 0.78f,
    bipolar: Boolean = false,
    tag: String = ""
) {
    val palette = StudioTheme.palette
    val latestValue by rememberUpdatedState(value)
    val latestOnChange by rememberUpdatedState(onValueChange)

    Box(
        modifier = modifier
            .width(width.coerceAtLeast(44.dp))
            .height(height)
            .then(if (tag.isNotEmpty()) Modifier.testTag(tag) else Modifier)
            .pointerInput(defaultValue) {
                detectTapGestures(onDoubleTap = { latestOnChange(defaultValue) })
            }
            .pointerInput(Unit) {
                detectVerticalDragGestures { change, dragAmount ->
                    change.consume()
                    val usable = (size.height - 28.dp.toPx()).coerceAtLeast(40f)
                    val delta = -dragAmount / usable
                    latestOnChange((latestValue + delta).coerceIn(0f, 1f))
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val capH = 22.dp.toPx()
            val capW = (w * 0.76f).coerceAtMost(32.dp.toPx())
            val padY = capH * 0.5f + 2.dp.toPx()
            val trackH = (h - padY * 2f).coerceAtLeast(16f)
            val centerX = w * 0.5f
            val trackW = 6.dp.toPx()

            // Calibration tick marks on both sides
            val ticks = listOf(0f, 0.22f, 0.5f, 0.75f, 1f)
            ticks.forEach { t ->
                val ty = padY + trackH * t
                val isUnity = if (bipolar) t == 0.5f else t == 0.22f
                val tickLen = if (isUnity) 8.dp.toPx() else 4.dp.toPx()
                val tickColor = if (isUnity) accentColor.copy(alpha = 0.75f) else palette.textMuted.copy(alpha = 0.35f)
                drawLine(tickColor, Offset(centerX - capW * 0.55f - tickLen, ty), Offset(centerX - capW * 0.55f, ty), 1.2f)
                drawLine(tickColor, Offset(centerX + capW * 0.55f, ty), Offset(centerX + capW * 0.55f + tickLen, ty), 1.2f)
            }

            // Recessed slot
            drawRoundRect(
                color = palette.consoleWell,
                topLeft = Offset(centerX - trackW * 0.5f, padY),
                size = Size(trackW, trackH),
                cornerRadius = CornerRadius(trackW * 0.5f, trackW * 0.5f)
            )
            drawRoundRect(
                color = palette.consoleRail.copy(alpha = 0.65f),
                topLeft = Offset(centerX - trackW * 0.5f, padY),
                size = Size(trackW, trackH),
                cornerRadius = CornerRadius(trackW * 0.5f, trackW * 0.5f),
                style = Stroke(width = 1f)
            )

            // Active glowing fill
            val clamped = value.coerceIn(0f, 1f)
            val thumbY = padY + trackH * (1f - clamped)
            val fillTop = if (bipolar) minOf(padY + trackH * 0.5f, thumbY) else thumbY
            val fillBottom = if (bipolar) maxOf(padY + trackH * 0.5f, thumbY) else padY + trackH
            if (fillBottom - fillTop > 1f) {
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        listOf(accentColor, accentColor.copy(alpha = 0.45f))
                    ),
                    topLeft = Offset(centerX - trackW * 0.5f, fillTop),
                    size = Size(trackW, fillBottom - fillTop),
                    cornerRadius = CornerRadius(trackW * 0.5f, trackW * 0.5f)
                )
            }

            // Metallic 3D fader cap
            val capLeft = centerX - capW * 0.5f
            val capTop = thumbY - capH * 0.5f
            drawRoundRect(
                brush = Brush.verticalGradient(
                    listOf(palette.faderCapTop, palette.faderCapMid, palette.faderCapBottom),
                    startY = capTop,
                    endY = capTop + capH
                ),
                topLeft = Offset(capLeft, capTop),
                size = Size(capW, capH),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
            )
            drawRoundRect(
                color = palette.textPrimary.copy(alpha = 0.28f),
                topLeft = Offset(capLeft, capTop),
                size = Size(capW, capH),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                style = Stroke(width = 1f)
            )
            // Center glowing indicator line on cap
            drawLine(
                color = accentColor,
                start = Offset(capLeft + 3.dp.toPx(), thumbY),
                end = Offset(capLeft + capW - 3.dp.toPx(), thumbY),
                strokeWidth = 2.2.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
}

/**
 * Rotary studio potentiometer knob with vertical drag control and double-tap reset.
 * Accepts [value] in [0f..1f]. When [bipolar] is true, center is 0.5f.
 */
@Composable
fun ProRotaryKnob(
    value: Float,
    onValueChange: (Float) -> Unit,
    label: String,
    readout: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
    knobSize: Dp = 36.dp,
    bipolar: Boolean = false,
    defaultValue: Float = if (bipolar) 0.5f else 0f,
    tag: String = ""
) {
    val palette = StudioTheme.palette
    val latestValue by rememberUpdatedState(value)
    val latestOnChange by rememberUpdatedState(onValueChange)

    Column(
        modifier = modifier
            .then(if (tag.isNotEmpty()) Modifier.testTag(tag) else Modifier)
            .pointerInput(defaultValue) {
                detectTapGestures(onDoubleTap = { latestOnChange(defaultValue) })
            }
            .pointerInput(Unit) {
                detectVerticalDragGestures { change, dragAmount ->
                    change.consume()
                    val delta = -dragAmount / 130.dp.toPx()
                    latestOnChange((latestValue + delta).coerceIn(0f, 1f))
                }
            },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
            color = palette.textMuted,
            maxLines = 1
        )
        Spacer(Modifier.height(2.dp))
        Canvas(modifier = Modifier.size(knobSize)) {
            val stroke = 3.dp.toPx()
            val inset = stroke
            val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
            val startAngle = 135f
            val totalSweep = 270f
            val clamped = value.coerceIn(0f, 1f)

            // Outer recessed arc
            drawArc(
                color = palette.consoleTrack,
                startAngle = startAngle,
                sweepAngle = totalSweep,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )

            // Active sweep arc
            if (bipolar) {
                val centerAngle = startAngle + totalSweep * 0.5f
                val sweep = (clamped - 0.5f) * totalSweep
                if (kotlin.math.abs(sweep) > 1f) {
                    drawArc(
                        color = accentColor,
                        startAngle = centerAngle,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                }
            } else if (clamped > 0.01f) {
                drawArc(
                    color = accentColor,
                    startAngle = startAngle,
                    sweepAngle = clamped * totalSweep,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
            }

            // Inner anodized knob body
            val center = Offset(size.width * 0.5f, size.height * 0.5f)
            val bodyR = size.minDimension * 0.34f
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(palette.faderCapMid.copy(alpha = 0.7f), palette.consoleWell),
                    center = Offset(center.x - bodyR * 0.25f, center.y - bodyR * 0.25f),
                    radius = bodyR * 1.4f
                ),
                radius = bodyR,
                center = center
            )
            drawCircle(
                color = palette.consoleRail,
                radius = bodyR,
                center = center,
                style = Stroke(width = 1f)
            )

            // Pointer needle
            val angleDeg = startAngle + clamped * totalSweep
            val angleRad = angleDeg * (PI / 180.0)
            val inner = Offset(
                center.x + (cos(angleRad) * bodyR * 0.22f).toFloat(),
                center.y + (sin(angleRad) * bodyR * 0.22f).toFloat()
            )
            val outer = Offset(
                center.x + (cos(angleRad) * bodyR * 0.88f).toFloat(),
                center.y + (sin(angleRad) * bodyR * 0.88f).toFloat()
            )
            drawLine(
                color = accentColor,
                start = inner,
                end = outer,
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
        Text(
            text = readout,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
            color = palette.textSecondary,
            maxLines = 1,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun LedVuMeter(
    level: Float,
    peak: Float,
    modifier: Modifier = Modifier,
    segments: Int = 14
) {
    val palette = StudioTheme.palette
    Canvas(modifier = modifier) {
        val gap = 2.dp.toPx()
        val segH = ((size.height - gap * (segments - 1)) / segments).coerceAtLeast(1.5f)
        val lit = (level.coerceIn(0f, 1f) * segments).roundToInt().coerceIn(0, segments)
        val peakIdx = (peak.coerceIn(0f, 1f) * segments).roundToInt().coerceIn(0, segments) - 1
        for (s in 0 until segments) {
            val y = size.height - (s + 1) * segH - s * gap
            val ratio = (s + 1f) / segments
            val activeColor = when {
                ratio > 0.85f -> palette.crimson
                ratio > 0.65f -> palette.amber
                else -> palette.emerald
            }
            val color = when {
                s < lit -> activeColor
                s == peakIdx && peak > 0.06f -> activeColor.copy(alpha = 0.9f)
                else -> palette.consoleTrack.copy(alpha = 0.45f)
            }
            drawRoundRect(
                color = color,
                topLeft = Offset(0f, y),
                size = Size(size.width, segH),
                cornerRadius = CornerRadius(2f, 2f)
            )
        }
    }
}

@Composable
fun HardwareToggleButton(
    label: String,
    active: Boolean,
    activeColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tag: String = ""
) {
    val palette = StudioTheme.palette
    val shape = RoundedCornerShape(7.dp)
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(width = 30.dp, height = 26.dp)
            .clip(shape)
            .background(if (active) activeColor.copy(alpha = 0.25f) else palette.consoleWell)
            .border(
                width = 1.dp,
                color = if (active) activeColor else palette.consoleRail,
                shape = shape
            )
            .then(if (tag.isNotEmpty()) Modifier.testTag(tag) else Modifier)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp
            ),
            color = if (active) activeColor else palette.textMuted
        )
    }
}

@Composable
fun MixerChannelStrip(
    channel: MixerChannelState,
    level: Float,
    peak: Float,
    accentColor: Color,
    onFaderChange: (Float) -> Unit,
    onPanChange: (Float) -> Unit,
    onEqLowChange: (Float) -> Unit,
    onEqMidChange: (Float) -> Unit,
    onEqHighChange: (Float) -> Unit,
    onToggleMute: () -> Unit,
    onToggleSolo: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = StudioTheme.palette
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier = modifier
            .width(108.dp)
            .clip(shape)
            .background(palette.glassSurface)
            .border(
                1.dp,
                if (channel.isSolo) palette.amber.copy(alpha = 0.65f)
                else if (channel.isMuted) palette.crimson.copy(alpha = 0.45f)
                else palette.hairline,
                shape
            )
            .padding(vertical = 8.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Colored channel strip crown bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp)
                .height(4.dp)
                .clip(CircleShape)
                .background(if (channel.isMuted) palette.textMuted.copy(alpha = 0.3f) else accentColor)
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = channel.shortName,
            style = MaterialTheme.typography.titleSmall.copy(fontSize = 11.sp),
            color = accentColor,
            maxLines = 1
        )
        Text(
            text = channel.name,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
            color = palette.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(Modifier.height(6.dp))

        // Compact 3-band EQ knobs (HI / MID / LO)
        ProRotaryKnob(
            value = (channel.eqHigh + 12f) / 24f,
            onValueChange = { onEqHighChange(it * 24f - 12f) },
            label = stringResource(R.string.mixer_high_short),
            readout = formatDbShort(channel.eqHigh),
            accentColor = palette.cyanBright,
            knobSize = 28.dp,
            bipolar = true,
            defaultValue = 0.5f,
            tag = "ch_${channel.index}_eq_hi"
        )
        Spacer(Modifier.height(2.dp))
        ProRotaryKnob(
            value = (channel.eqMid + 12f) / 24f,
            onValueChange = { onEqMidChange(it * 24f - 12f) },
            label = stringResource(R.string.mixer_mid_short),
            readout = formatDbShort(channel.eqMid),
            accentColor = palette.amberBright,
            knobSize = 28.dp,
            bipolar = true,
            defaultValue = 0.5f,
            tag = "ch_${channel.index}_eq_mid"
        )
        Spacer(Modifier.height(2.dp))
        ProRotaryKnob(
            value = (channel.eqLow + 12f) / 24f,
            onValueChange = { onEqLowChange(it * 24f - 12f) },
            label = stringResource(R.string.mixer_low_short),
            readout = formatDbShort(channel.eqLow),
            accentColor = palette.violetSoft,
            knobSize = 28.dp,
            bipolar = true,
            defaultValue = 0.5f,
            tag = "ch_${channel.index}_eq_lo"
        )

        Spacer(Modifier.height(4.dp))

        // Pan knob
        ProRotaryKnob(
            value = (channel.pan + 1f) * 0.5f,
            onValueChange = { onPanChange(it * 2f - 1f) },
            label = stringResource(R.string.mixer_pan_short),
            readout = formatPanShort(channel.pan),
            accentColor = accentColor,
            knobSize = 30.dp,
            bipolar = true,
            defaultValue = 0.5f,
            tag = "ch_${channel.index}_pan"
        )

        // Mute & Solo row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            HardwareToggleButton(
                label = stringResource(R.string.mixer_mute_short),
                active = channel.isMuted,
                activeColor = palette.crimson,
                onClick = onToggleMute,
                tag = "ch_${channel.index}_mute"
            )
            HardwareToggleButton(
                label = stringResource(R.string.mixer_solo_short),
                active = channel.isSolo,
                activeColor = palette.amber,
                onClick = onToggleSolo,
                tag = "ch_${channel.index}_solo"
            )
        }

        // Fader + VU meter side-by-side
        Row(
            modifier = Modifier.height(148.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            ProVerticalFader(
                value = channel.fader,
                onValueChange = onFaderChange,
                accentColor = if (channel.isMuted) palette.textMuted else accentColor,
                height = 148.dp,
                width = 48.dp,
                defaultValue = 0.78f,
                tag = "ch_${channel.index}_fader"
            )
            Spacer(Modifier.width(2.dp))
            LedVuMeter(
                level = if (channel.isMuted) 0f else level,
                peak = if (channel.isMuted) 0f else peak,
                modifier = Modifier
                    .width(9.dp)
                    .fillMaxHeight()
                    .padding(vertical = 10.dp)
            )
        }

        // dB readout badge
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(palette.consoleWell)
                .padding(vertical = 3.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "${channel.dbLabel} dB",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = if (channel.isMuted) palette.crimson else palette.textPrimary,
                maxLines = 1
            )
        }
    }
}

fun formatDbShort(db: Float): String {
    val r = db.roundToInt()
    return when {
        r > 0 -> "+$r"
        r < 0 -> "$r"
        else -> "0dB"
    }
}

fun formatPanShort(pan: Float): String {
    val pct = (pan * 100f).roundToInt()
    return when {
        pct < -3 -> "L${-pct}"
        pct > 3 -> "R$pct"
        else -> "C"
    }
}
