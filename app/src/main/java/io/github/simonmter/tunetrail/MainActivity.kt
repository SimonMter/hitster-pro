package io.github.simonmter.tunetrail

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color.TRANSPARENT
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale

class MainActivity : ComponentActivity() {
    private val game by viewModels<GameViewModel>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(SystemBarStyle.dark(TRANSPARENT), SystemBarStyle.dark(TRANSPARENT))
        setContent {
            val look = game.settings
            LaunchedEffect(look.keepScreenOn) {
                if (look.keepScreenOn) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                else window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
            val style = look.look
            val accent = Color(style.accent)
            val ink = Color(style.background)
            val text = readableOn(ink)
            // Status bar icons have to stand out from light backgrounds too.
            LaunchedEffect(text) {
                val bars = if (text.luminance() > 0.5f) SystemBarStyle.dark(TRANSPARENT) else SystemBarStyle.light(TRANSPARENT, TRANSPARENT)
                enableEdgeToEdge(bars, bars)
            }
            val panel = lerp(ink, text, 0.1f)
            MaterialTheme(
                darkColorScheme(
                    primary = accent, onPrimary = readableOn(accent), background = ink, onBackground = text,
                    surface = ink, onSurface = text, onSurfaceVariant = text, surfaceContainer = panel,
                    secondaryContainer = panel, onSecondaryContainer = text, outline = text.copy(alpha = 0.4f),
                ),
            ) {
                Surface(Modifier.fillMaxSize()) {
                    Backdrop(game.settings.look, Modifier.fillMaxSize())
                    Box(Modifier.safeDrawingPadding().padding(horizontal = 12.dp, vertical = 8.dp)) { App(game) }
                    // Outside the padding, so that the dimming covers the whole screen.
                    InfoCard(
                        game.infoOpen,
                        title = if (game.error != null) "Something went wrong" else "Might be wrong",
                        message = game.message.orEmpty(),
                        onClose = { game.infoOpen = false },
                    )
                }
            }
        }
    }

    override fun onStop() {
        super.onStop()
        game.pause()
        // Changed on leaving, as some launchers react badly while the app is on screen.
        val settings = game.settings
        AppIcon.apply(this, if (settings.matchIcon) AppIcon.nearest(settings.look) else AppIcon.VARIANTS.first())
    }
}

@Composable
private fun App(game: GameViewModel) {
    BackHandler(game.screen != Screen.HOME) { game.back() }
    BackHandler(game.infoOpen) { game.infoOpen = false } // the later handler wins
    when (game.screen) {
        Screen.HOME -> Home(game)
        Screen.SCAN -> Scan(game)
        Screen.PLAYER -> Player(game)
        Screen.SETTINGS -> WithBack(game) {
            Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), Arrangement.spacedBy(8.dp)) {
                Chip("Settings", !game.customizing, Modifier.weight(1f)) { game.customizing = false }
                Chip("Customize", game.customizing, Modifier.weight(1f)) { game.customizing = true }
            }
            if (game.customizing) {
                CustomizePage(game.settings, game.store, game::change)
            } else {
                SettingsPage(game.settings, game::change)
            }
        }
    }
}

@Composable
private fun Centered(modifier: Modifier = Modifier.fillMaxSize(), content: @Composable ColumnScope.() -> Unit) = Column(
    modifier,
    verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
    horizontalAlignment = Alignment.CenterHorizontally,
    content = content,
)

@Composable
private fun BigButton(text: String, onClick: () -> Unit) =
    Button(onClick, Modifier.fillMaxWidth().height(64.dp)) { Text(text, fontSize = 20.sp) }

@Composable
private fun Home(game: GameViewModel) = Column(Modifier.fillMaxSize()) {
    Box(Modifier.fillMaxWidth(), Alignment.CenterEnd) { SettingsButton(game::openSettings) }
    Centered(Modifier.weight(1f).fillMaxWidth()) { HomeContent(game) }
}

@Composable
private fun ColumnScope.HomeContent(game: GameViewModel) {
    Text("Tunetrail", fontSize = 48.sp, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary)
    Text("Hear it. Place it on your timeline.", textAlign = TextAlign.Center)
    Spacer(Modifier.height(24.dp))
    BigButton("Scan a card", game::scan)

    Spacer(Modifier.height(24.dp))
    Text("No card at hand?")
    var open by remember { mutableStateOf(false) }
    Box {
        TextButton({ open = true }) { Text("${game.set.name}  ▾") }
        DropdownMenu(open, { open = false }) {
            game.sets.forEach { set ->
                DropdownMenuItem({ Text(set.name) }, { game.set = set; open = false })
            }
        }
    }
    OutlinedButton(game::random, Modifier.fillMaxWidth().height(56.dp)) { Text("Play a random song") }
}

@Composable
private fun WithBack(
    game: GameViewModel,
    bottom: @Composable () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) = Column(Modifier.fillMaxSize()) {
    TextButton(game::back) {
        BackArrow()
        Spacer(Modifier.width(10.dp))
        Text("Back", fontSize = 20.sp)
    }
    Centered(Modifier.weight(1f).fillMaxWidth(), content)
    bottom()
}

@Composable
private fun Scan(game: GameViewModel) = WithBack(game) {
    val context = LocalContext.current
    var granted by remember {
        mutableStateOf(context.checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted = it }
    LaunchedEffect(Unit) { if (!granted) ask.launch(Manifest.permission.CAMERA) }

    Text("Point at the code on the card", fontSize = 20.sp)
    if (granted) {
        Scanner(game::onScanned, Modifier.fillMaxWidth().aspectRatio(3f / 4f).clip(RoundedCornerShape(24.dp)))
    } else {
        Text("Tunetrail needs the camera to read cards. If nothing happens, allow it in the app settings.", textAlign = TextAlign.Center)
        BigButton("Allow camera") { ask.launch(Manifest.permission.CAMERA) }
    }
}

@Composable
private fun Player(game: GameViewModel) = WithBack(game, bottom = { BottomRow(game) }) {
    val error = game.error
    when {
        game.loading -> {
            CircularProgressIndicator()
            Text("Finding the song…")
        }
        error != null -> {
            Text("That didn't work.", textAlign = TextAlign.Center)
            BigButton("Try again", game::retry)
        }
        else -> {
            // The answer stays hidden until asked for.
            Column(
                Modifier.fillMaxWidth().height(160.dp).clip(game.settings.look.cardShape()).background(MaterialTheme.colorScheme.surfaceContainer).padding(16.dp),
                Arrangement.Center,
                Alignment.CenterHorizontally,
            ) {
                val answer = game.answer
                if (game.revealed && answer != null) {
                    if (answer.checkingYear) Text("checking year…", fontSize = 12.sp)
                    if (answer.year.isNotEmpty()) Text(answer.year, fontSize = 44.sp, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary)
                    Text(answer.title, fontSize = 20.sp, textAlign = TextAlign.Center, maxLines = 3)
                    if (answer.artist.isNotEmpty()) Text(answer.artist, textAlign = TextAlign.Center)
                } else {
                    Text(Look.asText(game.settings.look.secret), fontSize = 72.sp, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary)
                    TextButton({ game.revealed = true }) { Text("Reveal") }
                }
            }
            // The disc gets all the remaining room.
            Box(Modifier.weight(1f).fillMaxWidth(), Alignment.Center) {
                Disc(
                    game.playing, game.speed, game::toggle, game::spinStart, game::spin, game::spinEnd,
                    settings = game.settings,
                    levels = { game.player.meter.now() },
                    modifier = Modifier.fillMaxSize(game.settings.look.discSize).aspectRatio(1f),
                )
            }
            val speed = game.speed
            Text(
                if (speed == 1f) "Spin to fast forward or rewind"
                else String.format(Locale.US, "%.2f×", speed).replace('-', '−'),
                fontSize = if (speed == 1f) 14.sp else 32.sp,
                modifier = Modifier.height(48.dp),
            )
        }
    }
}

/** Three sliders, drawn so that it matches the app's line style. */
@Composable
private fun SettingsButton(onClick: () -> Unit) {
    val colour = MaterialTheme.colorScheme.primary
    Box(
        Modifier.size(48.dp).clip(CircleShape).clickable(onClick = onClick).semantics { contentDescription = "Settings" },
        Alignment.Center,
    ) {
        Canvas(Modifier.size(26.dp)) {
            val line = 3.dp.toPx()
            listOf(0.18f to 0.65f, 0.5f to 0.3f, 0.82f to 0.75f).forEach { (y, knob) ->
                drawLine(colour, Offset(0f, size.height * y), Offset(size.width, size.height * y), line, StrokeCap.Round)
                drawCircle(colour, line * 1.5f, Offset(size.width * knob, size.height * y))
            }
        }
    }
}

/** Drawn, because the font's arrow glyph is much smaller than the lettering next to it. */
@Composable
private fun BackArrow() {
    val colour = MaterialTheme.colorScheme.primary
    Canvas(Modifier.size(22.dp, 18.dp)) {
    val line = 3.dp.toPx()
    val mid = size.height / 2
    val head = Path().apply {
        moveTo(mid, line / 2)
        lineTo(line / 2, mid)
        lineTo(mid, size.height - line / 2)
    }
    drawPath(head, colour, style = Stroke(line, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawLine(colour, Offset(line / 2, mid), Offset(size.width - line / 2, mid), line, StrokeCap.Round)
    }
}

/** Bottom corners: details on the left, on to the next song on the right. */
@Composable
private fun BottomRow(game: GameViewModel) = Box(Modifier.fillMaxWidth().height(56.dp)) {
    if (game.message != null) InfoButton({ game.infoOpen = true }, Modifier.align(Alignment.CenterStart))
    Button(
        if (game.scanned) game::scan else game::random,
        Modifier.align(Alignment.CenterEnd).height(48.dp),
    ) { Text(if (game.scanned) "Scan next card" else "Next song", fontSize = 18.sp) }
}
