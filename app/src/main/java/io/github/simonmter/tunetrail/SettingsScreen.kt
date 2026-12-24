package io.github.simonmter.tunetrail

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun SettingsPage(s: Settings, change: (Settings) -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 4.dp),
        Arrangement.spacedBy(16.dp),
    ) {
        Text("Settings", fontSize = 32.sp, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary)

        Section("Release years") {
            Chips("Check years online", YearCheck.entries, s.yearCheck, { it.label }) { change(s.copy(yearCheck = it)) }
            Hint("Compares with MusicBrainz and iTunes to catch reissue dates. It can still be wrong: the year on your card counts.")
        }
        Section("Game") {
            Toggle("Start playing right away", s.autoPlay) { change(s.copy(autoPlay = it)) }
            Chips("Stop after", listOf(0, 10, 20, 30), s.clipSeconds, { if (it == 0) "Never" else "$it s" }) { change(s.copy(clipSeconds = it)) }
            Toggle("Start at a random spot", s.randomStart) { change(s.copy(randomStart = it)) }
        }
        Section("Disc") {
            Slide("Top speed", s.maxSpeed, 2f..20f, 1f, { "${it.roundToInt()}×" }) { change(s.copy(maxSpeed = it)) }
            Slide("Turns per second for top speed", s.turnsForMax, 0.5f..4f, 0.25f, { String.format(Locale.US, "%.2f", it) }) { change(s.copy(turnsForMax = it)) }
            Toggle("Rewind by turning backwards", s.rewind) { change(s.copy(rewind = it)) }
            Slide("Record speed", s.rpm.toFloat(), 10f..78f, 1f, { "${it.roundToInt()} rpm" }) { change(s.copy(rpm = it.roundToInt())) }
            Hint("Turn the disc at this speed for normal playback, slower for slow motion, faster to skip ahead.")
            Toggle("Vibrate while spinning", s.haptics) { change(s.copy(haptics = it)) }
        }
        Section("Sound") {
            Toggle("Scratch sound", s.scratch) { change(s.copy(scratch = it)) }
            val percent = { v: Float -> "${(v * 100).roundToInt()}%" }
            Slide("Scratch volume", s.scratchVolume, 0.1f..2f, 0.1f, percent) { change(s.copy(scratchVolume = it)) }
            Slide("Scratch tone", s.scratchTone, 0.5f..2f, 0.1f, percent) { change(s.copy(scratchTone = it)) }
            Slide("Music while scratching", s.musicWhileScratching, 0f..1f, 0.1f, percent) { change(s.copy(musicWhileScratching = it)) }
        }
        Section("Look") {
            Label("Colour")
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Accent.entries.forEach { accent ->
                    Box(
                        Modifier
                            .size(40.dp)
                            .border(2.dp, if (accent == s.accent) MaterialTheme.colorScheme.onSurface else Color.Transparent, CircleShape)
                            .padding(5.dp)
                            .clip(CircleShape)
                            .background(Color(accent.argb))
                            .selectable(accent == s.accent) { change(s.copy(accent = accent)) }
                            .semantics { contentDescription = accent.label },
                    )
                }
            }
            Chips("Background", Backdrop.entries, s.backdrop, { it.label }) { change(s.copy(backdrop = it)) }
            Chips("Disc design", DiscStyle.entries, s.discStyle, { it.label }) { change(s.copy(discStyle = it)) }
            Slide("Dots on the disc", s.dots.toFloat(), 0f..8f, 1f, { "${it.roundToInt()}" }) { change(s.copy(dots = it.roundToInt())) }
            Toggle("Play / Pause text on the disc", s.discLabel) { change(s.copy(discLabel = it)) }
            Toggle("Keep the screen on", s.keepScreenOn) { change(s.copy(keepScreenOn = it)) }
        }
        Chip("Reset everything", false, Modifier.fillMaxWidth()) { change(Settings()) }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun Section(title: String, content: @Composable ColumnScope.() -> Unit) = Column(
    Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(MaterialTheme.colorScheme.surfaceContainer).padding(16.dp),
    Arrangement.spacedBy(12.dp),
) {
    Text(title.uppercase(), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, letterSpacing = 2.sp)
    content()
}

@Composable
private fun Label(text: String) = Text(text, fontSize = 16.sp)

@Composable
private fun Hint(text: String) = Text(text, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f))

@Composable
private fun Toggle(label: String, on: Boolean, change: (Boolean) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val knob by animateDpAsState(if (on) 24.dp else 4.dp, label = "knob")
    val track by animateColorAsState(if (on) colors.primary else colors.background, label = "track")
    Row(
        Modifier.fillMaxWidth().toggleable(on, role = Role.Switch, onValueChange = change),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, Modifier.weight(1f).padding(end = 12.dp), fontSize = 16.sp)
        Box(Modifier.size(52.dp, 32.dp).clip(CircleShape).background(track), Alignment.CenterStart) {
            Box(Modifier.offset(x = knob).size(24.dp).clip(CircleShape).background(if (on) colors.background else colors.onSurface))
        }
    }
}

@Composable
private fun Chip(text: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier.clip(CircleShape).background(if (selected) colors.primary else colors.background)
            .clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 9.dp),
        Alignment.Center,
    ) {
        Text(text, fontSize = 14.sp, color = if (selected) colors.background else colors.onSurface)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> Chips(label: String, options: List<T>, chosen: T, name: (T) -> String, choose: (T) -> Unit) {
    Label(label)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { Chip(name(it), it == chosen) { choose(it) } }
    }
}

@Composable
private fun Slide(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    step: Float,
    show: (Float) -> String,
    change: (Float) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val latest by rememberUpdatedState(change)
    val share = ((value - range.start) / (range.endInclusive - range.start)).coerceIn(0f, 1f)
    fun at(x: Float, width: Int) {
        val inset = width * 0.04f
        val raw = range.start + ((x - inset) / (width - 2 * inset)).coerceIn(0f, 1f) * (range.endInclusive - range.start)
        latest((range.start + ((raw - range.start) / step).roundToInt() * step).coerceIn(range))
    }
    Row {
        Text(label, Modifier.weight(1f), fontSize = 16.sp)
        Text(show(value), color = colors.primary, fontWeight = FontWeight.Bold)
    }
    Canvas(
        Modifier.fillMaxWidth().height(32.dp)
            .semantics { contentDescription = label }
            .pointerInput(range, step) { detectTapGestures { at(it.x, size.width) } }
            .pointerInput(range, step) { detectHorizontalDragGestures { event, _ -> at(event.position.x, size.width) } },
    ) {
        val inset = size.width * 0.04f
        val start = Offset(inset, center.y)
        val knob = Offset(inset + share * (size.width - 2 * inset), center.y)
        drawLine(colors.background, start, Offset(size.width - inset, center.y), 8.dp.toPx(), StrokeCap.Round)
        drawLine(colors.primary, start, knob, 8.dp.toPx(), StrokeCap.Round)
        drawCircle(colors.primary, 12.dp.toPx(), knob)
        drawCircle(colors.background, 5.dp.toPx(), knob)
    }
}
