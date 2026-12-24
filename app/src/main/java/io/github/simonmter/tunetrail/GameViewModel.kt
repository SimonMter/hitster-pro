package io.github.simonmter.tunetrail

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

enum class Screen { HOME, SCAN, PLAYER, SETTINGS }

/**
 * [guessed] marks a song that did not come from a song list and may be wrong.
 * [yearNote] explains a year that was corrected online.
 */
data class Answer(
    val artist: String,
    val title: String,
    val year: String,
    val guessed: Boolean = false,
    val yearNote: String? = null,
    val checkingYear: Boolean = false,
)

class GameViewModel(app: Application) : AndroidViewModel(app) {
    private val lists = SongLists(File(app.filesDir, "lists").apply { mkdirs() })
    private val fallback = Fallback(File(app.filesDir, "lists"))
    val player = TurboPlayer(app)
    private val scratch = ScratchSound()
    val store = SettingsStore(app)
    var settings by mutableStateOf(store.load())
        private set
    private var yearJob: Job? = null
    private var clipJob: Job? = null
    private var pickStart = false

    var screen by mutableStateOf(Screen.HOME)
        private set
    var loading by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var playing by mutableStateOf(false)
        private set
    /** Negative while rewinding, 0 while a finger holds the disc still. */
    var speed by mutableStateOf(1f)
        private set
    var answer by mutableStateOf<Answer?>(null)
        private set
    var revealed by mutableStateOf(false)
    var infoOpen by mutableStateOf(false)
    /** Which tab of the settings screen is showing. */
    var customizing by mutableStateOf(false)

    var sets by mutableStateOf(listOf(SongSet("hitster-de.csv", "Hitster Deutschland")))
        private set
    var set by mutableStateOf(sets.first())

    /** What the "i" button has to say, if anything. */
    val message: String?
        get() = when {
            loading -> null
            error != null -> error
            else -> answer?.let { a ->
                // Available before the reveal too, so nobody trusts a guessed song by mistake.
                listOfNotNull(
                    ("This song is not from the song list. It was found by searching, so the song or year " +
                        "might be wrong. The year printed on your card counts.").takeIf { a.guessed },
                    // The years themselves would give the answer away.
                    if (revealed) a.yearNote else a.yearNote?.let { "The year was corrected. Reveal the song to see how." },
                ).joinToString("\n\n").ifEmpty { null }
            }
        }

    private var job: Job? = null
    private var wasPlaying: Boolean? = null // set while the disc is being spun
    private var rewindTo: Long? = null
    /** Whether the current song came from a card, not from "random song". */
    var scanned by mutableStateOf(false)
        private set
    private var last: (() -> Unit)? = null

    init {
        player.exo.addListener(object : Player.Listener {
            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) = update()
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY && pickStart) {
                    pickStart = false
                    val length = player.exo.duration
                    if (settings.randomStart && length > 0) player.exo.seekTo((length * 0.6 * Math.random()).toLong())
                    startClip()
                }
                update()
            }
            override fun onPlayerError(e: PlaybackException) {
                error = "Playback failed: ${e.errorCodeName}"
            }
        })
        viewModelScope.launch {
            runCatching { withContext(Dispatchers.IO) { lists.sets() } }
                .onSuccess { if (it.isNotEmpty()) sets = it }
        }
    }

    private fun update() {
        playing = player.exo.playWhenReady && player.exo.playbackState != Player.STATE_ENDED
    }

    fun scan() {
        stop()
        screen = Screen.SCAN
    }

    fun home() {
        stop()
        screen = Screen.HOME
    }

    fun openSettings() {
        screen = Screen.SETTINGS
    }

    fun change(value: Settings) {
        settings = value
        store.save(value)
    }

    /** Pauses once, after the chosen number of seconds of listening. Play then carries on. */
    private fun startClip() {
        val millis = settings.clipSeconds * 1000L
        if (millis == 0L) return
        clipJob?.cancel()
        val from = player.exo.currentPosition
        clipJob = viewModelScope.launch {
            while (player.exo.currentPosition < from + millis) delay(100)
            if (wasPlaying == null) player.exo.pause()
        }
    }

    private fun checkYear(known: Answer) {
        val wanted = when (settings.yearCheck) {
            YearCheck.OFF -> false
            YearCheck.GUESSED -> known.guessed
            YearCheck.ALL -> true
        }
        if (!wanted || known.artist.isEmpty()) return
        answer = known.copy(checkingYear = true)
        yearJob = viewModelScope.launch {
            val old = known.year.toIntOrNull()
            val verdict = withContext(Dispatchers.IO) { runCatching { Years.check(known.artist, known.title, old) }.getOrNull() }
            answer = if (verdict == null) known else known.copy(
                year = verdict.year.toString(),
                yearNote = "Year changed from ${known.year.ifEmpty { "unknown" }} to ${verdict.year}, " +
                    "going by ${verdict.sources.joinToString(" and ")}.",
            )
        }
    }

    /** Back from the player leads to where the song came from. */
    fun back() {
        if (screen == Screen.PLAYER && scanned) scan() else home()
    }

    fun onScanned(scan: Scan) = load(fromScan = true) {
        when (scan) {
            is Scan.Video -> scan.url to null
            is Scan.Card -> fromList(scan) ?: guess(scan)
        }
    }

    private fun fromList(card: Scan.Card): Pair<String, Answer>? {
        val songs = try {
            lists.songs("hitster-${card.set}.csv")
        } catch (e: IOException) {
            return null
        }
        val song = songs.firstOrNull { it.number == card.number } ?: return null
        return song.url to Answer(song.artist, song.title, song.year)
    }

    private fun guess(card: Scan.Card): Pair<String, Answer> = try {
        val (track, url) = fallback.find(card)
        url to Answer(track.artist, track.title, track.year, guessed = true)
    } catch (e: Exception) {
        // Name the set in every failure, so a missing one can be identified.
        throw IOException("${e.message}\n\nCard set \u201C${card.set}\u201D, card ${card.number}", e)
    }

    /** Plays a random song of the chosen set, for playing without printed cards. */
    fun random() {
        val file = set.file
        load(fromScan = false) {
            val song = lists.songs(file).randomOrNull() ?: error("This song list is empty")
            song.url to Answer(song.artist, song.title, song.year)
        }
    }

    fun retry() {
        last?.invoke()
    }

    private fun load(fromScan: Boolean, pick: () -> Pair<String, Answer?>) {
        stop()
        scanned = fromScan
        screen = Screen.PLAYER
        loading = true
        last = { load(fromScan, pick) }
        job = viewModelScope.launch {
            try {
                val (audio, known) = withContext(Dispatchers.IO) {
                    val (url, known) = pick()
                    AudioResolver.resolve(url) to known
                }
                answer = known ?: Answer("", audio.videoTitle, "")
                player.exo.setMediaItem(MediaItem.fromUri(audio.url))
                pickStart = true
                player.exo.prepare()
                player.exo.playWhenReady = settings.autoPlay
                answer?.let(::checkYear)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error = e.message ?: e.javaClass.simpleName
            }
            loading = false
        }
    }

    private fun stop() {
        job?.cancel()
        yearJob?.cancel()
        clipJob?.cancel()
        pickStart = false
        player.exo.stop()
        player.exo.clearMediaItems()
        wasPlaying = null
        rewindTo = null
        endScratch()
        changeSpeed(1f)
        loading = false
        error = null
        answer = null
        revealed = false
        infoOpen = false
    }

    fun toggle() {
        val exo = player.exo
        if (exo.playbackState == Player.STATE_ENDED) {
            exo.seekTo(0)
            exo.play()
        } else {
            exo.playWhenReady = !exo.playWhenReady
        }
    }

    fun spinStart() {
        wasPlaying = player.exo.playWhenReady
        if (settings.scratch) {
            scratch.start(settings.scratchVolume, settings.scratchTone)
        }
        player.exo.play()
    }

    /** Called repeatedly while the disc is spun; [seconds] is the time since the last call. */
    fun spin(value: Float, seconds: Float) {
        if (wasPlaying == null) return
        speed = value
        // Slow motion and a resting finger are just the music; skipping ahead or back scratches.
        val scratching = settings.scratch && (value < 0 || value > 1)
        scratch.move(if (scratching) value / settings.maxSpeed else 0f)
        player.exo.volume = if (scratching) settings.musicWhileScratching else 1f
        if (value >= 0) {
            rewindTo = null
            if (value > 0) setPlayerSpeed(value)
            player.exo.playWhenReady = value > 0
        } else {
            // Audio cannot run backwards, so jump back and let short snippets play.
            setPlayerSpeed(1f)
            player.exo.play()
            val from = rewindTo ?: player.exo.currentPosition
            val target = (from + value * seconds * 1000).toLong().coerceAtLeast(0)
            rewindTo = target
            player.exo.seekTo(target)
        }
    }

    fun spinEnd() {
        val resume = wasPlaying ?: return
        wasPlaying = null
        rewindTo = null
        endScratch()
        changeSpeed(1f)
        player.exo.playWhenReady = resume
    }

    private fun endScratch() {
        scratch.stop()
        player.exo.volume = 1f
    }

    private fun changeSpeed(value: Float) {
        speed = value
        setPlayerSpeed(value)
    }

    /** Skips changes too small to hear, as each one reconfigures the audio output. */
    private fun setPlayerSpeed(value: Float) {
        val current = player.speed
        if (value != current && (value == 1f || kotlin.math.abs(value - current) > current * 0.02f)) player.speed = value
    }

    fun pause() = player.exo.pause()

    override fun onCleared() {
        scratch.stop()
        player.exo.release()
    }
}
