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
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Ink = Color(0xFF0E2A2E)
private val Panel = Color(0xFF17414A)
private val Sand = Color(0xFFF4F1E8)
private val Amber = Color(0xFFFFB454)

class MainActivity : ComponentActivity() {
    private val game by viewModels<GameViewModel>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(SystemBarStyle.dark(TRANSPARENT), SystemBarStyle.dark(TRANSPARENT))
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setContent {
            MaterialTheme(
                darkColorScheme(
                    primary = Amber, onPrimary = Ink, background = Ink, onBackground = Sand,
                    surface = Ink, onSurface = Sand, surfaceContainer = Panel,
                ),
            ) {
                Surface(Modifier.fillMaxSize()) {
                    Box(Modifier.safeDrawingPadding().padding(24.dp)) { App(game) }
                }
            }
        }
    }

    override fun onStop() {
        super.onStop()
        game.pause()
    }
}

@Composable
private fun App(game: GameViewModel) {
    BackHandler(game.screen != Screen.HOME) { game.home() }
    when (game.screen) {
        Screen.HOME -> Home(game)
        Screen.SCAN -> Scan(game)
        Screen.PLAYER -> Player(game)
    }
}

@Composable
private fun Centered(content: @Composable ColumnScope.() -> Unit) = Column(
    Modifier.fillMaxSize(),
    verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
    horizontalAlignment = Alignment.CenterHorizontally,
    content = content,
)

@Composable
private fun BigButton(text: String, onClick: () -> Unit) =
    Button(onClick, Modifier.fillMaxWidth().height(64.dp)) { Text(text, fontSize = 20.sp) }

@Composable
private fun Home(game: GameViewModel) = Centered {
    Text("Tunetrail", fontSize = 48.sp, fontWeight = FontWeight.Black, color = Amber)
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
private fun Scan(game: GameViewModel) = Centered {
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
    TextButton(game::home) { Text("Cancel") }
}

@Composable
private fun Player(game: GameViewModel) = Centered {
    val error = game.error
    when {
        game.loading -> {
            CircularProgressIndicator()
            Text("Finding the song…")
        }
        error != null -> {
            Text(error, textAlign = TextAlign.Center)
            BigButton("Try again", game::retry)
        }
        else -> {
            // Shown before the reveal too, so nobody trusts a guessed song by mistake.
            if (game.answer?.guessed == true) {
                Text(
                    "⚠ Not from the song list. Found by searching, so the song or year might be wrong. The year printed on your card counts.",
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center,
                )
            }
            // The answer stays hidden until asked for.
            Column(
                Modifier.fillMaxWidth().height(160.dp).clip(RoundedCornerShape(24.dp)).background(Panel).padding(16.dp),
                Arrangement.Center,
                Alignment.CenterHorizontally,
            ) {
                val answer = game.answer
                if (game.revealed && answer != null) {
                    if (answer.year.isNotEmpty()) Text(answer.year, fontSize = 44.sp, fontWeight = FontWeight.Black, color = Amber)
                    Text(answer.title, fontSize = 20.sp, textAlign = TextAlign.Center, maxLines = 3)
                    if (answer.artist.isNotEmpty()) Text(answer.artist, textAlign = TextAlign.Center)
                } else {
                    Text("?", fontSize = 72.sp, fontWeight = FontWeight.Black, color = Amber)
                    TextButton({ game.revealed = true }) { Text("Reveal") }
                }
            }
            // Takes whatever height is left, so small screens get a smaller disc.
            Disc(
                game.playing, game.speed, game::toggle, game::spinStart, game::spin, game::spinEnd,
                accent = Amber, ink = Ink,
                modifier = Modifier.weight(1f, fill = false).aspectRatio(1f),
            )
            Text("Spin the disc to fast forward", fontSize = 12.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(game::restart) { Text("Restart") }
                OutlinedButton({ game.skip() }) { Text("+10 s") }
            }
            val speedLabel = "Speed ${game.speed.toInt()}×"
            if (game.speed > 1f) BigButton(speedLabel, game::nextSpeed)
            else OutlinedButton(game::nextSpeed, Modifier.fillMaxWidth().height(64.dp)) { Text(speedLabel, fontSize = 20.sp) }
        }
    }
    Spacer(Modifier.height(8.dp))
    TextButton(game::scan) { Text("Scan next card") }
    TextButton(game::home) { Text("Home") }
}
