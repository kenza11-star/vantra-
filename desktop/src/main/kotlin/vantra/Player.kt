package vantra

import androidx.compose.runtime.*
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import javafx.application.Platform
import javafx.embed.swing.SwingFXUtils
import javafx.scene.image.Image
import javafx.scene.media.Media
import javafx.scene.media.MediaPlayer
import javafx.util.Duration

class Player(private val onStart: (Track) -> Unit) {
    private var queue = listOf<Track>()
    private var index = 0
    private var mp: MediaPlayer? = null
    var current by mutableStateOf<Track?>(null); private set
    var playing by mutableStateOf(false); private set
    var position by mutableStateOf(0.0); private set
    var duration by mutableStateOf(0.0); private set
    var art by mutableStateOf<ImageBitmap?>(null); private set
    var error by mutableStateOf<String?>(null); private set
    var volume by mutableStateOf(0.8f); private set
    var shuffle by mutableStateOf(false)
    var repeat by mutableStateOf(Repeat.Off)

    init {
        Platform.startup {}
        Platform.setImplicitExit(false)
    }

    fun play(list: List<Track>, i: Int) {
        queue = list
        load(i)
    }

    private fun load(i: Int) = Platform.runLater {
        index = i
        val track = queue[i]
        mp?.dispose()
        mp = null
        current = track; art = null; error = null; position = 0.0; duration = 0.0; playing = false
        try {
            val media = Media(track.file.toURI().toString())
            val p = MediaPlayer(media)
            p.volume = volume.toDouble()
            p.currentTimeProperty().addListener { _, _, t -> position = t.toSeconds() }
            p.setOnReady {
                duration = media.duration.toSeconds()
                art = (media.metadata["image"] as? Image)?.let { SwingFXUtils.fromFXImage(it, null).toComposeImageBitmap() }
            }
            p.setOnPlaying { playing = true }
            p.setOnPaused { playing = false }
            p.setOnEndOfMedia { skip(auto = true) }
            p.setOnError { error = "File ini tidak bisa diputar."; playing = false }
            mp = p
            p.play()
            onStart(track)
        } catch (e: Exception) {
            error = "File ini tidak bisa diputar."
        }
    }

    fun toggle() = Platform.runLater { mp?.let { if (playing) it.pause() else it.play() } }
    fun seek(seconds: Double) = Platform.runLater { mp?.seek(Duration.seconds(seconds)); position = seconds }
    fun changeVolume(v: Float) { volume = v; Platform.runLater { mp?.volume = v.toDouble() } }
    fun skip(auto: Boolean = false) {
        val next = nextIndex(index, queue.size, shuffle, repeat, auto)
        if (next != null) load(next) else Platform.runLater { mp?.pause(); seek(0.0) }
    }
    fun previous() {
        if (position > 3 || index == 0) seek(0.0) else load(index - 1)
    }
}
