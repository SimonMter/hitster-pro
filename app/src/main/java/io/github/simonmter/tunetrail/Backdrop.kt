package io.github.simonmter.tunetrail

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier

/** The wallpaper, in motion if the look asks for it. */
@Composable
fun Backdrop(look: Look, modifier: Modifier = Modifier) {
    var time by remember { mutableFloatStateOf(0f) }
    val motion by rememberUpdatedState(look.motion)
    val moving = look.moving && look.pattern != Pattern.NONE
    if (moving) {
        LaunchedEffect(Unit) {
            var last = withFrameNanos { it }
            while (true) {
                val now = withFrameNanos { it }
                time += (now - last) / 1e9f * motion
                last = now
            }
        }
    }
    Canvas(modifier) { drawBackdrop(look, if (moving) time else 0f) }
}
