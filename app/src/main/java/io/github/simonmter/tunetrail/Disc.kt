package io.github.simonmter.tunetrail

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.atan2

private const val SAMPLE_MILLIS = 100L

/**
 * The record. It turns while music plays. Tap it to play or pause. Turned by a finger, the music
 * follows: slow motion, fast forward, a standstill when held, or rewind when turned backwards.
 */
@Composable
fun Disc(
    playing: Boolean,
    speed: Float,
    onTap: () -> Unit,
    onSpinStart: () -> Unit,
    onSpin: (speed: Float, seconds: Float) -> Unit,
    onSpinEnd: () -> Unit,
    accent: Color,
    ink: Color,
    modifier: Modifier = Modifier,
    settings: Settings = Settings(),
) {
    val vinyl = lerp(ink, Color.Black, 0.5f)
    val groove = lerp(ink, Color.White, 0.08f)
    val idle = settings.rpm * 6f // degrees per second
    val options by rememberUpdatedState(settings)
    val haptic = LocalHapticFeedback.current
    var angle by remember { mutableFloatStateOf(0f) }
    var held by remember { mutableStateOf(false) }
    var spinning by remember { mutableStateOf(false) }
    var travelled by remember { mutableFloatStateOf(0f) } // by the finger, since the last sample

    val tap by rememberUpdatedState(onTap)
    val start by rememberUpdatedState(onSpinStart)
    val spin by rememberUpdatedState(onSpin)
    val end by rememberUpdatedState(onSpinEnd)

    // Turn on its own. Capped, because a disc at 20x would only flicker.
    if (playing && !held) {
        LaunchedEffect(speed, idle) {
            var last = withFrameNanos { it }
            while (true) {
                val now = withFrameNanos { it }
                angle = (angle + (now - last) / 1e9f * idle * minOf(speed, 4f)) % 360f
                last = now
            }
        }
    }
    // Sample the finger on a timer, so that holding still also drops back to 1x.
    if (spinning) {
        LaunchedEffect(Unit) {
            var last = withFrameNanos { it }
            var previous = 0f
            travelled = 0f
            while (true) {
                delay(SAMPLE_MILLIS)
                val now = withFrameNanos { it }
                val seconds = (now - last) / 1e9f
                val raw = travelled / seconds
                // Average two samples against jitter, but stop at once when the finger rests.
                val velocity = if (raw == 0f) 0f else if (previous == 0f) raw else (raw + previous) / 2
                val o = options
                val target = spinSpeed(velocity, o.maxSpeed, o.turnsForMax * 360f, o.rewind, o.rpm * 6f)
                spin(target, seconds)
                if (o.haptics && target != 1f && target != 0f) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                previous = raw
                travelled = 0f
                last = now
            }
        }
    }

    Box(
        modifier
            .semantics {
                role = Role.Button
                contentDescription = if (playing) "Pause" else "Play"
                onClick { tap(); true }
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    val centre = Offset(size.width / 2f, size.height / 2f)
                    fun angleOf(p: Offset) = Math.toDegrees(atan2(p.y - centre.y, p.x - centre.x).toDouble()).toFloat()
                    if ((down.position - centre).getDistance() > size.width / 2f) return@awaitEachGesture
                    down.consume()
                    held = true
                    var previous = angleOf(down.position)
                    var moved = false
                    try {
                        while (true) {
                            val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                if (!moved) tap()
                                break
                            }
                            if (!moved && (change.position - down.position).getDistance() > viewConfiguration.touchSlop) {
                                moved = true
                                spinning = true
                                start()
                            }
                            if (moved && change.positionChange() != Offset.Zero) {
                                val next = angleOf(change.position)
                                val delta = turn(previous, next)
                                angle = (angle + delta) % 360f
                                travelled += delta
                                previous = next
                            }
                            change.consume()
                        }
                    } finally {
                        held = false
                        if (spinning) {
                            spinning = false
                            end()
                        }
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.matchParentSize().graphicsLayer { rotationZ = angle }) {
            val r = size.minDimension / 2
            drawCircle(vinyl, r)
            drawCircle(accent, r * 0.99f, style = Stroke(r * 0.02f))
            when (settings.discStyle) {
                DiscStyle.GROOVES -> for (i in 0..5) drawCircle(groove, r * (0.5f + i * 0.08f), style = Stroke(r * 0.012f))
                DiscStyle.RAYS -> for (i in 0 until 24) rotate(i * 15f) {
                    drawLine(groove, center + Offset(0f, -r * 0.45f), center + Offset(0f, -r * 0.93f), r * 0.03f)
                }
                DiscStyle.PLAIN -> Unit
            }
            drawCircle(accent, r * 0.38f)
            // A trail of growing dots (as in the app icon) makes the turning visible.
            for (i in 0 until settings.dots) {
                val step = if (settings.dots > 1) i / (settings.dots - 1f) else 1f
                rotate(i * 24f) { drawCircle(accent, r * (0.03f + 0.03f * step), center + Offset(0f, -r * (0.55f + 0.26f * step))) }
            }
        }
        if (settings.discLabel) {
            Text(if (playing) "Pause" else "Play", color = ink, fontSize = 30.sp, fontWeight = FontWeight.Bold)
        }
    }
}
