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
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

enum class Screen { HOME, SCAN, PLAYER }

/** [guessed] marks a song that did not come from a song list and may be wrong. */
data class Answer(val artist: String, val title: String, val year: String, val guessed: Boolean = false)

class GameViewModel(app: Application) : AndroidViewModel(app) {
    private val lists = SongLists(File(app.filesDir, "lists").apply { mkdirs() })
    private val fallback = Fallback(File(app.filesDir, "lists"))
    val player = TurboPlayer(app)

    var screen by mutableStateOf(Screen.HOME)
        private set
    var loading by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var playing by mutableStateOf(false)
        private set
    var speed by mutableStateOf(1f)
        private set
    var answer by mutableStateOf<Answer?>(null)
        private set
    var revealed by mutableStateOf(false)

    var sets by mutableStateOf(listOf(SongSet("hitster-de.csv", "Hitster Deutschland")))
        private set
    var set by mutableStateOf(sets.first())

    private var job: Job? = null
    private var beforeSpin: Pair<Float, Boolean>? = null // speed and whether it was playing
    private var last: (() -> Unit)? = null

    init {
        player.exo.addListener(object : Player.Listener {
            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) = update()
            override fun onPlaybackStateChanged(playbackState: Int) = update()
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

    fun onScanned(scan: Scan) = load {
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
        load {
            val song = lists.songs(file).randomOrNull() ?: error("This song list is empty")
            song.url to Answer(song.artist, song.title, song.year)
        }
    }

    fun retry() {
        last?.invoke()
    }

    private fun load(pick: () -> Pair<String, Answer?>) {
        stop()
        screen = Screen.PLAYER
        loading = true
        last = { load(pick) }
        job = viewModelScope.launch {
            try {
                val (audio, known) = withContext(Dispatchers.IO) {
                    val (url, known) = pick()
                    AudioResolver.resolve(url) to known
                }
                answer = known ?: Answer("", audio.videoTitle, "")
                player.exo.setMediaItem(MediaItem.fromUri(audio.url))
                player.exo.prepare()
                player.exo.play()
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
        player.exo.stop()
        player.exo.clearMediaItems()
        beforeSpin = null
        changeSpeed(1f)
        loading = false
        error = null
        answer = null
        revealed = false
    }

    private fun changeSpeed(value: Float) {
        speed = value
        player.speed = value
    }

    fun nextSpeed() = changeSpeed(SPEEDS[(SPEEDS.indexOf(speed) + 1) % SPEEDS.size])

    fun spinStart() {
        beforeSpin = speed to player.exo.playWhenReady
        player.exo.play()
    }

    fun spin(value: Float) {
        if (beforeSpin != null && value != speed) changeSpeed(value)
    }

    fun spinEnd() {
        val (oldSpeed, wasPlaying) = beforeSpin ?: return
        beforeSpin = null
        changeSpeed(oldSpeed)
        player.exo.playWhenReady = wasPlaying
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

    fun restart() {
        player.exo.seekTo(0)
        player.exo.play()
    }

    fun skip() = player.exo.seekTo(player.exo.currentPosition + 10_000)

    fun pause() = player.exo.pause()

    override fun onCleared() = player.exo.release()
}
