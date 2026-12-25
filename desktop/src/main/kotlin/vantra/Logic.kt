package vantra

import java.io.File

enum class Repeat { Off, All, One }

/** JavaFX Media cannot decode FLAC or OGG, so they are not listed. */
private val AUDIO = setOf("mp3", "m4a", "aac", "wav", "aif", "aiff")

data class Track(val file: File) {
    val title = file.nameWithoutExtension.substringAfter(" - ")
    val artist = file.nameWithoutExtension.substringBefore(" - ", "Artis tidak dikenal")
}

fun scan(dir: File): List<Track> = dir.walkTopDown()
    .filter { it.isFile && it.extension.lowercase() in AUDIO }
    .map(::Track).sortedBy { it.title.lowercase() }.toList()

/** Index to play after [current], or null to stop. [auto] means the song ended by itself. */
fun nextIndex(current: Int, size: Int, shuffle: Boolean, repeat: Repeat, auto: Boolean): Int? = when {
    size == 0 -> null
    auto && repeat == Repeat.One -> current
    shuffle && size > 1 -> (current + 1 + kotlin.random.Random.nextInt(size - 1)) % size
    current + 1 < size -> current + 1
    auto && repeat == Repeat.Off -> null
    else -> 0
}
