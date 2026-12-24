package io.github.simonmter.tunetrail

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** A small circled "i". */
@Composable
fun InfoButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(48.dp)
            .clip(CircleShape)
            .border(2.dp, MaterialTheme.colorScheme.primary, CircleShape)
            .clickable(onClick = onClick)
            .semantics { contentDescription = "Information" },
        contentAlignment = Alignment.Center,
    ) {
        Text("i", color = MaterialTheme.colorScheme.primary, fontSize = 26.sp, fontWeight = FontWeight.Bold)
    }
}

/**
 * The full message, as a card that grows out of the "i" in the bottom left over a dimmed screen.
 * Closes on "Got it" or a tap outside the card.
 */
@Composable
fun InfoCard(visible: Boolean, title: String, message: String, onClose: () -> Unit) {
    // Keep the last text while the card animates away, when the caller has nothing to say any more.
    var shown by remember { mutableStateOf(title to message) }
    if (visible) shown = title to message

    AnimatedVisibility(visible, enter = fadeIn(), exit = fadeOut()) {
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.6f)).pointerInput(Unit) { detectTapGestures { onClose() } })
    }
    Box(Modifier.fillMaxSize().safeDrawingPadding().padding(16.dp), Alignment.BottomCenter) {
        val corner = TransformOrigin(0.08f, 1f)
        AnimatedVisibility(
            visible,
            enter = scaleIn(spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMediumLow), 0.2f, corner) +
                slideInVertically { it / 4 } + fadeIn(),
            exit = scaleOut(targetScale = 0.2f, transformOrigin = corner) + slideOutVertically { it / 4 } + fadeOut(),
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(32.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(32.dp))
                    .pointerInput(Unit) { detectTapGestures { } } // taps on the card do not close it
                    .padding(24.dp),
                Arrangement.spacedBy(16.dp),
                Alignment.CenterHorizontally,
            ) {
                Text(shown.first, color = MaterialTheme.colorScheme.primary, fontSize = 24.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center)
                Text(
                    shown.second,
                    Modifier.heightIn(max = 240.dp).verticalScroll(rememberScrollState()),
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 17.sp,
                    textAlign = TextAlign.Center,
                )
                Button(onClose, Modifier.fillMaxWidth().height(52.dp)) { Text("Got it", fontSize = 18.sp) }
            }
        }
    }
}
