package io.github.simonmter.tunetrail

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

private val BRIGHT = listOf(0xFFFFB454, 0xFFFF7A6B, 0xFFEF476F, 0xFFFF4FD8, 0xFFB79CFF, 0xFF6C7BFF, 0xFF6FC3FF, 0xFF38E8FF, 0xFF5EE6B0, 0xFFD4F25A, 0xFFFFE45C, 0xFFF4F1E8)
private val BACKS = listOf(0xFF0E2A2E, 0xFF10162B, 0xFF000000, 0xFF24102A, 0xFF2B0F12, 0xFF10261B, 0xFF1C1C22, 0xFF2A1E12, 0xFFF3EEE2, 0xFFFFF1F6, 0xFFEAF4FF, 0xFFFFFFFF)

/** The look editor: a live preview on top, the choices below. */
@Composable
fun CustomizePage(settings: Settings, store: SettingsStore, update: (Settings) -> Unit) {
    val look = settings.look
    fun change(value: Look) = update(settings.copy(look = value))
    val advanced = settings.advancedEditor
    var saved by remember { mutableStateOf((1..3).map { store.savedLook(it) }) }
    Column(Modifier.fillMaxSize()) {
        Preview(look)
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 4.dp, vertical = 12.dp),
            Arrangement.spacedBy(16.dp),
        ) {
            Toggle("Advanced mode", advanced) { update(settings.copy(advancedEditor = it)) }
            Section("Themes") {
                Chips("Start from", Look.THEMES, Look.THEMES.firstOrNull { it.second == look }, { it?.first.orEmpty() }) { it?.let { t -> change(t.second) } }
                Chip("Surprise me", false, Modifier.fillMaxWidth()) { change(Look.random()) }
            }
            if (advanced) Section("My looks") {
                for (slot in 1..3) {
                    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                        Text("Slot $slot", Modifier.weight(1f), fontSize = 16.sp)
                        Chip("Save", false) { store.saveLook(slot, look); saved = (1..3).map { store.savedLook(it) } }
                        val kept = saved[slot - 1]
                        if (kept != null) Chip("Use", kept == look) { change(kept) }
                    }
                }
            }
            Section("Colours") {
                ColourPicker("Main colour", look.accent, BRIGHT) { change(look.copy(accent = it)) }
                if (advanced) ColourPicker("Second colour", look.second, BRIGHT) { change(look.copy(second = it)) }
                ColourPicker("Background", look.background, BACKS) { change(look.copy(background = it)) }
            }
            Section("Wallpaper") {
                Chips("Pattern", Pattern.entries, look.pattern, { it.label }) { change(look.copy(pattern = it)) }
                if (advanced) Slide("Pattern strength", look.patternStrength, 0.1f..1f, 0.05f, ::percent) { change(look.copy(patternStrength = it)) }
                Toggle("Moving wallpaper", look.moving) { change(look.copy(moving = it)) }
                if (advanced && look.moving) Slide("Movement speed", look.motion, 0.25f..3f, 0.25f, ::percent) { change(look.copy(motion = it)) }
            }
            Section("Record") {
                Chips("Design", DiscStyle.entries, look.disc, { it.label }) { change(look.copy(disc = it)) }
                if (advanced) {
                    Chips("Material", Material.entries, look.material, { it.label }) { change(look.copy(material = it)) }
                    if (look.disc == DiscStyle.GROOVES) {
                        Slide("Number of grooves", look.grooves.toFloat(), 1f..24f, 1f, { "${it.roundToInt()}" }) { change(look.copy(grooves = it.roundToInt())) }
                    } else {
                        Slide("Amount of detail", look.detail, 0.4f..2f, 0.1f, ::percent) { change(look.copy(detail = it)) }
                    }
                    Slide("Size", look.discSize, 0.6f..1f, 0.05f, ::percent) { change(look.copy(discSize = it)) }
                    Slide("Glow", look.glow, 0f..1f, 0.1f, ::percent) { change(look.copy(glow = it)) }
                }
            }
            if (advanced) {
                Section("Middle") {
                    Chips("Shape", Shape.entries, look.centre, { it.label }) { change(look.copy(centre = it)) }
                    Slide("Shape size", look.centreSize, 0.2f..0.55f, 0.01f, ::percent) { change(look.copy(centreSize = it)) }
                    Chips("On top", Centre.entries, look.centreText, { it.label }) { change(look.copy(centreText = it)) }
                }
                Section("Markers") {
                    Chips("Kind", Marker.entries, look.marker, { it.label }) { change(look.copy(marker = it)) }
                    Slide("How many", look.markers.toFloat(), 0f..12f, 1f, { "${it.roundToInt()}" }) { change(look.copy(markers = it.roundToInt())) }
                    Slide("Marker size", look.markerSize, 0.5f..2f, 0.1f, ::percent) { change(look.copy(markerSize = it)) }
                }
                Section("Edge") {
                    Chips("Style", Rim.entries, look.rim, { it.label }) { change(look.copy(rim = it)) }
                    Slide("Width", look.rimWidth, 0.5f..3f, 0.25f, ::percent) { change(look.copy(rimWidth = it)) }
                }
                Section("Answer card") {
                    Chips("Shape", CardShape.entries, look.card, { it.label }) { change(look.copy(card = it)) }
                    Chips("Hidden song symbol", Look.SECRETS, look.secret, Look::asText) { change(look.copy(secret = it)) }
                }
            }
            Section("App icon") {
                Toggle("Match the theme", settings.matchIcon) { update(settings.copy(matchIcon = it)) }
                Hint("The closest of ${AppIcon.VARIANTS.size} built-in colourings. It changes when you leave the app.")
            }
            Chip("Back to the original look", false, Modifier.fillMaxWidth()) { change(Look()) }
        }
    }
}

private fun percent(v: Float) = "${(v * 100).roundToInt()}%"

@Composable
private fun Preview(look: Look) {
    Box(Modifier.fillMaxWidth().height(184.dp).clip(look.cardShape())) {
        Backdrop(look, Modifier.matchParentSize())
        Row(Modifier.fillMaxSize().padding(16.dp), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) {
            Box(
                Modifier.weight(1f).height(110.dp).clip(look.cardShape()).background(MaterialTheme.colorScheme.surfaceContainer),
                Alignment.Center,
            ) {
                Text(Look.asText(look.secret), fontSize = 52.sp, fontWeight = FontWeight.Black, color = Color(look.accent))
            }
            Disc(
                playing = true, speed = 1f, onTap = {}, onSpinStart = {}, onSpin = { _, _ -> }, onSpinEnd = {},
                modifier = Modifier.size(144.dp * look.discSize), settings = Settings(look = look, haptics = false), small = true,
                // There is no music here, so the equaliser gets a made-up wave.
                levels = {
                    val t = System.nanoTime() / 1e9
                    FloatArray(BANDS) { (0.5 + 0.45 * kotlin.math.sin(t * 5 + it * 0.9)).toFloat() }
                },
            )
        }
    }
}

@Composable
private fun ColourPicker(label: String, value: Long, presets: List<Long>, change: (Long) -> Unit) {
    val hsv = FloatArray(3).also { android.graphics.Color.colorToHSV(value.toInt(), it) }
    // Kept here, as a colour with no saturation or brightness forgets its hue.
    var hue by remember { mutableFloatStateOf(hsv[0]) }
    if (hsv[1] > 0.02f && hsv[2] > 0.02f && kotlin.math.abs(hsv[0] - hue) > 2f) hue = hsv[0]
    var open by remember { mutableStateOf(false) }
    fun pick(h: Float, s: Float, v: Float) = change(Color.hsv(h.coerceIn(0f, 359.9f), s, v).toArgb().toLong() and 0xFFFFFFFFL)

    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), fontSize = 16.sp)
        Box(Modifier.size(28.dp).clip(CircleShape).background(Color(value)).border(2.dp, MaterialTheme.colorScheme.onSurface, CircleShape))
        Spacer(Modifier.width(10.dp))
        Chip(if (open) "Done" else "Mix", open) { open = !open }
    }
    @OptIn(ExperimentalLayoutApi::class)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        presets.forEach { preset ->
            Box(
                Modifier
                    .size(36.dp)
                    .border(2.dp, if (preset == value) MaterialTheme.colorScheme.onSurface else Color.Gray.copy(alpha = 0.4f), CircleShape)
                    .padding(4.dp)
                    .clip(CircleShape)
                    .background(Color(preset))
                    .selectable(preset == value) { change(preset) }
                    .semantics { contentDescription = "$label ${presets.indexOf(preset) + 1}" },
            )
        }
    }
    if (open) {
        Gradient("$label hue", (0..6).map { Color.hsv(it * 60f % 360f, 1f, 1f) }, hue / 360f) { hue = it * 360f; pick(it * 360f, hsv[1].coerceAtLeast(0.5f), hsv[2].coerceAtLeast(0.2f)) }
        Gradient("$label strength", listOf(Color.hsv(hue, 0f, 1f), Color.hsv(hue, 1f, 1f)), hsv[1]) { pick(hue, it, hsv[2]) }
        Gradient("$label brightness", listOf(Color.Black, Color.hsv(hue, hsv[1], 1f)), hsv[2]) { pick(hue, hsv[1], it) }
    }
}

@Composable
private fun Gradient(label: String, colours: List<Color>, at: Float, change: (Float) -> Unit) {
    val latest by rememberUpdatedState(change)
    Canvas(
        Modifier.fillMaxWidth().height(32.dp)
            .semantics { contentDescription = label }
            .pointerInput(Unit) { detectTapGestures { latest((it.x / size.width).coerceIn(0f, 1f)) } }
            .pointerInput(Unit) { detectHorizontalDragGestures { e, _ -> latest((e.position.x / size.width).coerceIn(0f, 1f)) } },
    ) {
        val h = 14.dp.toPx()
        drawRoundRect(Brush.horizontalGradient(colours), Offset(0f, center.y - h / 2), size.copy(height = h), androidx.compose.ui.geometry.CornerRadius(h / 2))
        val x = (at * size.width).coerceIn(h, size.width - h)
        drawCircle(Color.White, 11.dp.toPx(), Offset(x, center.y))
        drawCircle(Color.Black, 6.dp.toPx(), Offset(x, center.y))
    }
}
