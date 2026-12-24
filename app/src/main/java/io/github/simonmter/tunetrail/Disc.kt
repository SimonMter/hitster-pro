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

private const val IDLE_DEGREES_PER_SECOND = 200f // 33 rpm
private const val SAMPLE_MILLIS = 100L

private val Vinyl = Color(0xFF071719)
private val Groove = Color(0xFF1C3A40)

/**
 * The record. It turns while music plays. Tap it to play or pause; turn it clockwise with a
 * finger to fast forward or counterclockwise to rewind, quicker turns meaning a higher speed.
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
) {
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
        LaunchedEffect(speed) {
            var last = withFrameNanos { it }
            while (true) {
                val now = withFrameNanos { it }
                angle = (angle + (now - last) / 1e9f * IDLE_DEGREES_PER_SECOND * minOf(speed, 4f)) % 360f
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
                spin(spinSpeed(velocity), seconds)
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
            drawCircle(Vinyl, r)
            drawCircle(accent, r * 0.99f, style = Stroke(r * 0.02f))
            for (i in 0..5) drawCircle(Groove, r * (0.5f + i * 0.08f), style = Stroke(r * 0.012f))
            drawCircle(accent, r * 0.38f)
            // A trail of growing dots (as in the app icon) makes the turning visible.
            listOf(0.55f to 0.03f, 0.68f to 0.045f, 0.81f to 0.06f).forEachIndexed { i, (distance, dot) ->
                rotate(i * 24f) { drawCircle(accent, r * dot, center + Offset(0f, -r * distance)) }
            }
        }
        Text(if (playing) "Pause" else "Play", color = ink, fontSize = 30.sp, fontWeight = FontWeight.Bold)
    }
}
