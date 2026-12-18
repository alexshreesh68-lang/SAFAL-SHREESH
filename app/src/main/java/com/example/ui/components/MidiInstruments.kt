package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.GuitarChord
import com.example.model.StudioCatalog
import com.example.model.midiNoteName
import com.example.ui.theme.StudioTheme
import kotlin.math.PI
import kotlin.math.sin

private val whiteOffsetsInOctave = intArrayOf(0, 2, 4, 5, 7, 9, 11)
private val blackAfterWhiteIndex = mapOf(
    0 to 1, // C#
    1 to 3, // D#
    3 to 6, // F#
    4 to 8, // G#
    5 to 10 // A#
)

/**
 * Multi-touch polyphonic MIDI piano keyboard supporting simultaneous chords and glissando slides.
 */
@Composable
fun InteractivePianoKeyboard(
    baseOctave: Int,
    whiteKeyCount: Int,
    activeNotes: Set<Int>,
    onNoteOn: (Int) -> Unit,
    onNoteOff: (Int) -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 176.dp
) {
    val palette = StudioTheme.palette
    val latestOn by rememberUpdatedState(onNoteOn)
    val latestOff by rememberUpdatedState(onNoteOff)
    val latestOctave by rememberUpdatedState(baseOctave)
    val latestCount by rememberUpdatedState(whiteKeyCount)

    val whiteNotes = remember(baseOctave, whiteKeyCount) {
        List(whiteKeyCount) { idx ->
            val oct = baseOctave + (idx / 7)
            val semi = whiteOffsetsInOctave[idx % 7]
            (oct + 1) * 12 + semi
        }
    }

    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(shape)
            .background(palette.consoleWell)
            .border(1.dp, palette.cyan.copy(alpha = 0.45f), shape)
            .testTag("midi_piano_keyboard")
            .pointerInput(Unit) {
                val pointerNotes = mutableMapOf<PointerId, Int>()
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        val w = size.width.toFloat().coerceAtLeast(1f)
                        val h = size.height.toFloat().coerceAtLeast(1f)
                        val count = latestCount
                        val whiteW = w / count
                        val blackW = whiteW * 0.62f
                        val blackH = h * 0.60f

                        fun hitTest(pos: Offset): Int? {
                            if (pos.x < 0f || pos.x > w || pos.y < 0f || pos.y > h) return null
                            // Check raised black keys first
                            if (pos.y <= blackH) {
                                for (i in 0 until count - 1) {
                                    val degree = i % 7
                                    val blackSemi = blackAfterWhiteIndex[degree] ?: continue
                                    val cx = (i + 1) * whiteW
                                    if (pos.x >= cx - blackW * 0.5f && pos.x <= cx + blackW * 0.5f) {
                                        val oct = latestOctave + (i / 7)
                                        return (oct + 1) * 12 + blackSemi
                                    }
                                }
                            }
                            val wIdx = (pos.x / whiteW).toInt().coerceIn(0, count - 1)
                            val oct = latestOctave + (wIdx / 7)
                            return (oct + 1) * 12 + whiteOffsetsInOctave[wIdx % 7]
                        }

                        for (change in event.changes) {
                            change.consume()
                            val prev = pointerNotes[change.id]
                            if (change.pressed) {
                                val next = hitTest(change.position)
                                if (next != prev) {
                                    if (prev != null) latestOff(prev)
                                    if (next != null) {
                                        pointerNotes[change.id] = next
                                        latestOn(next)
                                    } else {
                                        pointerNotes.remove(change.id)
                                    }
                                }
                            } else {
                                if (prev != null) {
                                    latestOff(prev)
                                    pointerNotes.remove(change.id)
                                }
                            }
                        }
                    }
                }
            }
    ) {
        // Draw ivory white keys + raised obsidian black keys
        Canvas(modifier = Modifier.fillMaxSize()) {
            val whiteW = size.width / whiteKeyCount
            val blackW = whiteW * 0.62f
            val blackH = size.height * 0.60f
            val gap = 1.5.dp.toPx()

            // White keys
            for (i in 0 until whiteKeyCount) {
                val midi = whiteNotes[i]
                val pressed = midi in activeNotes
                val x = i * whiteW + gap * 0.5f
                val kw = (whiteW - gap).coerceAtLeast(2f)
                val keyBrush = if (pressed) {
                    Brush.verticalGradient(listOf(palette.cyan, palette.cyanBright, palette.textPrimary))
                } else {
                    Brush.verticalGradient(
                        listOf(
                            palette.textSecondary.copy(alpha = 0.88f),
                            palette.textPrimary,
                            palette.faderCapTop
                        )
                    )
                }
                drawRoundRect(
                    brush = keyBrush,
                    topLeft = Offset(x, 0f),
                    size = Size(kw, size.height - 2.dp.toPx()),
                    cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
                )
                if (pressed) {
                    drawRoundRect(
                        color = palette.cyan,
                        topLeft = Offset(x, 0f),
                        size = Size(kw, size.height - 2.dp.toPx()),
                        cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx()),
                        style = Stroke(width = 2.dp.toPx())
                    )
                }
            }

            // Raised black keys
            for (i in 0 until whiteKeyCount - 1) {
                val degree = i % 7
                val blackSemi = blackAfterWhiteIndex[degree] ?: continue
                val oct = baseOctave + (i / 7)
                val midi = (oct + 1) * 12 + blackSemi
                val pressed = midi in activeNotes
                val cx = (i + 1) * whiteW
                val bx = cx - blackW * 0.5f
                val keyBrush = if (pressed) {
                    Brush.verticalGradient(listOf(palette.amberBright, palette.amber, palette.coral))
                } else {
                    Brush.verticalGradient(listOf(palette.faderCapBottom, palette.voidBg, palette.consoleWell))
                }
                drawRoundRect(
                    brush = keyBrush,
                    topLeft = Offset(bx, 0f),
                    size = Size(blackW, blackH),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                )
                drawRoundRect(
                    color = if (pressed) palette.amberBright else palette.consoleRail.copy(alpha = 0.8f),
                    topLeft = Offset(bx, 0f),
                    size = Size(blackW, blackH),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                    style = Stroke(width = 1.dp.toPx())
                )
            }
        }

        // Bottom note labels (C3, D, E, F...)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(bottom = 8.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            whiteNotes.forEach { midi ->
                val isC = midi % 12 == 0
                val pressed = midi in activeNotes
                Text(
                    text = if (isC || whiteKeyCount <= 12) midiNoteName(midi) else "",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = if (isC) 9.5.sp else 8.sp,
                        fontWeight = if (isC) FontWeight.Bold else FontWeight.Normal
                    ),
                    color = if (pressed || isC) palette.voidBg else palette.faderCapMid,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

/**
 * Interactive 6-string guitar fretboard with vibrating animated strings, active chord fingerings,
 * tap/slide fret plucking, and a dedicated vertical strum pad.
 * Display row 0 (top) = high e (string index 5), row 5 (bottom) = low E (string index 0).
 */
@Composable
fun InteractiveGuitarFretboard(
    selectedChord: GuitarChord,
    fretOffset: Int,
    stringPulseTicks: List<Long>,
    onPluckString: (stringIndex: Int, fret: Int) -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 206.dp
) {
    val palette = StudioTheme.palette
    val visibleFrets = 5
    val latestOnPluck by rememberUpdatedState(onPluckString)
    val latestOffset by rememberUpdatedState(fretOffset)
    val latestChord by rememberUpdatedState(selectedChord)

    // Smooth per-string vibration amplitude (0..1)
    val vibrations = remember { List(6) { Animatable(0f) } }
    for (s in 0 until 6) {
        val tick = stringPulseTicks.getOrElse(s) { 0L }
        LaunchedEffect(tick) {
            if (tick > 0L) {
                vibrations[s].snapTo(1f)
                vibrations[s].animateTo(0f, animationSpec = tween(420, easing = FastOutSlowInEasing))
            }
        }
    }

    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(shape)
            .background(palette.consoleWell)
            .border(1.dp, palette.amber.copy(alpha = 0.45f), shape)
    ) {
        // String tuning labels (top = high e, bottom = low E)
        Column(
            modifier = Modifier
                .width(34.dp)
                .fillMaxHeight()
                .background(palette.baseBg),
            verticalArrangement = Arrangement.SpaceEvenly,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            for (row in 0 until 6) {
                val stringIdx = 5 - row
                val chordFret = selectedChord.frets.getOrElse(stringIdx) { 0 }
                val label = StudioCatalog.guitarStringLabels[stringIdx]
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (chordFret < 0) palette.textMuted.copy(alpha = 0.45f) else palette.amberBright
                    )
                    if (chordFret < 0) {
                        Text(
                            text = "×",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                            color = palette.crimson
                        )
                    } else if (chordFret == 0) {
                        Text(
                            text = "○",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                            color = palette.cyanBright
                        )
                    }
                }
            }
        }

        // Fretboard canvas with tap & drag plucking
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .testTag("midi_guitar_fretboard")
                .pointerInput(Unit) {
                    val lastCell = mutableMapOf<PointerId, Pair<Int, Int>>()
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            val w = size.width.toFloat().coerceAtLeast(1f)
                            val h = size.height.toFloat().coerceAtLeast(1f)
                            val fretW = w / (visibleFrets + 1) // col 0 = open/nut
                            val rowH = h / 6f

                            for (change in event.changes) {
                                change.consume()
                                if (change.pressed) {
                                    val col = (change.position.x / fretW).toInt().coerceIn(0, visibleFrets)
                                    val row = (change.position.y / rowH).toInt().coerceIn(0, 5)
                                    val cell = row to col
                                    if (lastCell[change.id] != cell) {
                                        lastCell[change.id] = cell
                                        val stringIdx = 5 - row
                                        val fret = if (col == 0) latestOffset else latestOffset + col
                                        latestOnPluck(stringIdx, fret)
                                    }
                                } else {
                                    lastCell.remove(change.id)
                                }
                            }
                        }
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val fretW = w / (visibleFrets + 1)
                val rowH = h / 6f

                // Subtle dark rosewood/ebony gradient
                drawRect(
                    brush = Brush.verticalGradient(
                        listOf(palette.baseBg, palette.consoleWell, palette.baseBg)
                    )
                )

                // Open/nut column accent
                drawRect(
                    color = palette.glassElevated.copy(alpha = 0.35f),
                    size = Size(fretW, h)
                )

                // Nut bar
                drawLine(
                    color = palette.faderCapTop.copy(alpha = 0.85f),
                    start = Offset(fretW, 0f),
                    end = Offset(fretW, h),
                    strokeWidth = 3.5.dp.toPx()
                )

                // Metallic fret wires
                for (f in 2..visibleFrets) {
                    val fx = f * fretW
                    drawLine(
                        color = palette.consoleRail,
                        start = Offset(fx, 0f),
                        end = Offset(fx, h),
                        strokeWidth = 1.6.dp.toPx()
                    )
                }

                // Inlay dots on classic frets (3, 5, 7, 9, 12)
                for (col in 1..visibleFrets) {
                    val absFret = fretOffset + col
                    val cx = (col + 0.5f) * fretW
                    if (absFret == 3 || absFret == 5 || absFret == 7 || absFret == 9) {
                        drawCircle(
                            color = palette.cyan.copy(alpha = 0.16f),
                            radius = 6.dp.toPx(),
                            center = Offset(cx, h * 0.5f)
                        )
                    } else if (absFret == 12) {
                        drawCircle(
                            color = palette.amber.copy(alpha = 0.22f),
                            radius = 5.5.dp.toPx(),
                            center = Offset(cx, h * 0.30f)
                        )
                        drawCircle(
                            color = palette.amber.copy(alpha = 0.22f),
                            radius = 5.5.dp.toPx(),
                            center = Offset(cx, h * 0.70f)
                        )
                    }
                }

                // 6 graduated strings with animated wave vibration when plucked
                for (row in 0 until 6) {
                    val stringIdx = 5 - row
                    val cy = (row + 0.5f) * rowH
                    val vib = vibrations[stringIdx].value
                    val baseThickness = (1.2f + (5 - stringIdx) * 0.48f).dp.toPx()
                    val stringColor = if (vib > 0.08f) {
                        if (stringIdx < 3) palette.amberBright else palette.cyanBright
                    } else {
                        if (stringIdx < 3) palette.amber.copy(alpha = 0.62f) else palette.textSecondary.copy(alpha = 0.72f)
                    }

                    if (vib > 0.02f) {
                        val path = Path()
                        val amp = vib * 5.5.dp.toPx()
                        val steps = 20
                        for (k in 0..steps) {
                            val t = k.toFloat() / steps
                            val px = t * w
                            val env = sin(t * PI).toFloat()
                            val osc = sin(vib * 28f * PI + t * 2f * PI).toFloat()
                            val py = cy + env * osc * amp
                            if (k == 0) path.moveTo(px, py) else path.lineTo(px, py)
                        }
                        drawPath(
                            path = path,
                            color = stringColor,
                            style = Stroke(width = baseThickness + vib * 1.4.dp.toPx(), cap = StrokeCap.Round)
                        )
                    } else {
                        drawLine(
                            color = stringColor,
                            start = Offset(0f, cy),
                            end = Offset(w, cy),
                            strokeWidth = baseThickness
                        )
                    }

                    // Active chord fingering marker dot
                    val chordFret = selectedChord.frets.getOrElse(stringIdx) { -1 }
                    if (chordFret > 0) {
                        val relCol = chordFret - fretOffset
                        if (relCol in 1..visibleFrets) {
                            val dx = (relCol + 0.5f) * fretW
                            drawCircle(
                                color = palette.cyan.copy(alpha = 0.30f),
                                radius = 12.dp.toPx(),
                                center = Offset(dx, cy)
                            )
                            drawCircle(
                                color = palette.cyan,
                                radius = 7.5.dp.toPx(),
                                center = Offset(dx, cy)
                            )
                            drawCircle(
                                color = palette.voidBg,
                                radius = 2.5.dp.toPx(),
                                center = Offset(dx, cy)
                            )
                        }
                    }
                }
            }
        }

        // Dedicated Strum Strip on right edge (swipe up/down to strum active chord!)
        Box(
            modifier = Modifier
                .width(56.dp)
                .fillMaxHeight()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            palette.cyan.copy(alpha = 0.16f),
                            palette.amber.copy(alpha = 0.16f)
                        )
                    )
                )
                .border(1.dp, palette.amber.copy(alpha = 0.35f))
                .testTag("midi_guitar_strum_pad")
                .pointerInput(Unit) {
                    val lastRow = mutableMapOf<PointerId, Int>()
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            val rowH = size.height.toFloat().coerceAtLeast(1f) / 6f
                            for (change in event.changes) {
                                change.consume()
                                if (change.pressed) {
                                    val row = (change.position.y / rowH).toInt().coerceIn(0, 5)
                                    val prev = lastRow[change.id]
                                    if (prev == null) {
                                        lastRow[change.id] = row
                                        val sIdx = 5 - row
                                        val fret = latestChord.frets.getOrElse(sIdx) { 0 }
                                        if (fret >= 0) latestOnPluck(sIdx, fret)
                                    } else if (prev != row) {
                                        val step = if (row > prev) 1 else -1
                                        var r = prev + step
                                        while (true) {
                                            val sIdx = 5 - r
                                            val fret = latestChord.frets.getOrElse(sIdx) { 0 }
                                            if (fret >= 0) latestOnPluck(sIdx, fret)
                                            if (r == row) break
                                            r += step
                                        }
                                        lastRow[change.id] = row
                                    }
                                } else {
                                    lastRow.remove(change.id)
                                }
                            }
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = stringResource(R.string.midi_strum_hint),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp
                    ),
                    color = palette.amberBright
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "↕",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.cyanBright
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = selectedChord.name,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    color = palette.textPrimary
                )
            }
        }
    }
}

@Composable
fun GuitarChordPadsRow(
    selectedChord: GuitarChord,
    onSelectChord: (GuitarChord) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = StudioTheme.palette
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        StudioCatalog.guitarChords.forEach { chord ->
            val active = chord.name == selectedChord.name
            val shape = RoundedCornerShape(10.dp)
            Box(
                modifier = Modifier
                    .defaultMinSize(minWidth = 52.dp, minHeight = 48.dp)
                    .clip(shape)
                    .background(if (active) palette.amber.copy(alpha = 0.24f) else palette.consoleWell)
                    .border(
                        1.dp,
                        if (active) palette.amber else palette.hairline,
                        shape
                    )
                    .testTag("guitar_chord_${chord.name}")
                    .clickable { onSelectChord(chord) }
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = chord.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (active) palette.amberBright else palette.textSecondary
                )
            }
        }
    }
}
