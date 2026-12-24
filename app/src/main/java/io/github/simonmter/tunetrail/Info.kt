package io.github.simonmter.tunetrail

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** A small circled "i" that shows [message] in full when tapped. */
@Composable
fun InfoButton(message: String, colour: Color, modifier: Modifier = Modifier) {
    var open by remember(message) { mutableStateOf(false) }
    Box(
        modifier
            .size(48.dp)
            .clip(CircleShape)
            .border(2.dp, colour, CircleShape)
            .clickable { open = true }
            .semantics { contentDescription = "Information" },
        contentAlignment = Alignment.Center,
    ) {
        Text("i", color = colour, fontSize = 26.sp, fontWeight = FontWeight.Bold)
    }
    if (open) {
        AlertDialog(
            onDismissRequest = { open = false },
            confirmButton = { TextButton({ open = false }) { Text("OK") } },
            text = { Text(message, Modifier.verticalScroll(rememberScrollState())) },
        )
    }
}
