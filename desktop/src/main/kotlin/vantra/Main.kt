package vantra

import androidx.compose.animation.*
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.*
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.prefs.Preferences
import javax.swing.JFileChooser

private val Orange = Color(0xFFFF7A1A)
private val prefs = Preferences.userRoot().node("com/vantra/desktop")
private val glass = Brush.verticalGradient(listOf(Color(0x1FFFFFFF), Color(0x0AFFFFFF)))
private fun time(s: Double) = "%d:%02d".format(s.toInt() / 60, s.toInt() % 60)

fun main() = application {
    var typing by remember { mutableStateOf(false) }
    val recent = remember { mutableStateListOf<Track>() }
    val player = remember { Player { recent.remove(it); recent.add(0, it) } }
    Window(
        onCloseRequest = ::exitApplication,
        title = "Vantra",
        state = rememberWindowState(width = 1180.dp, height = 760.dp),
        onKeyEvent = {
            if (it.type != KeyEventType.KeyDown || typing) false
            else when {
                it.key == Key.Spacebar -> { player.toggle(); true }
                it.isCtrlPressed && it.key == Key.DirectionRight -> { player.skip(); true }
                it.isCtrlPressed && it.key == Key.DirectionLeft -> { player.previous(); true }
                else -> false
            }
        },
    ) {
        MaterialTheme(darkColorScheme(primary = Orange, background = Color(0xFF0C0C0E), surface = Color(0xFF151518))) {
            Surface(color = MaterialTheme.colorScheme.background) { App(player, recent) { typing = it } }
        }
    }
}

@Composable
private fun App(player: Player, recent: List<Track>, onTyping: (Boolean) -> Unit) {
    var folder by remember { mutableStateOf(prefs.get("folder", null)) }
    var tracks by remember { mutableStateOf(listOf<Track>()) }
    var loading by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var tab by remember { mutableStateOf(0) }
    var liked by remember { mutableStateOf(prefs.get("liked", "").split("\n").toSet()) }

    LaunchedEffect(folder) {
        val dir = folder ?: return@LaunchedEffect
        loading = true
        tracks = withContext(Dispatchers.IO) { scan(File(dir)) }
        loading = false
    }
    fun pick() {
        val chooser = JFileChooser(folder).apply { fileSelectionMode = JFileChooser.DIRECTORIES_ONLY }
        if (chooser.showOpenDialog(null) == JFileChooser.APPROVE_OPTION) {
            folder = chooser.selectedFile.path
            prefs.put("folder", chooser.selectedFile.path)
        }
    }
    val base = when (tab) { 1 -> tracks.filter { it.file.path in liked }; 2 -> recent.toList(); else -> tracks }
    val shown = base.filter { it.title.contains(query, true) || it.artist.contains(query, true) }

    BoxWithConstraints {
        val wide = maxWidth > 800.dp
        val panel = maxWidth > 1050.dp
        val side by animateDpAsState(if (wide) 210.dp else 68.dp)
        Column {
            Row(Modifier.weight(1f)) {
                Column(Modifier.width(side).fillMaxHeight().background(glass).padding(8.dp)) {
                    if (wide) Text("Vantra", color = Orange, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(12.dp))
                    Nav(Icons.Rounded.LibraryMusic, "Semua lagu", wide, tab == 0) { tab = 0 }
                    Nav(Icons.Rounded.Favorite, "Favorit", wide, tab == 1) { tab = 1 }
                    Nav(Icons.Rounded.History, "Baru diputar", wide, tab == 2) { tab = 2 }
                    Nav(Icons.Rounded.FolderOpen, "Pilih folder", wide, false) { pick() }
                }
                Column(Modifier.weight(1f).padding(16.dp)) {
                    OutlinedTextField(
                        query, { query = it }, singleLine = true, shape = RoundedCornerShape(24.dp),
                        placeholder = { Text("Cari judul atau artis") },
                        modifier = Modifier.fillMaxWidth().onFocusChanged { onTyping(it.isFocused) },
                    )
                    Spacer(Modifier.height(12.dp))
                    if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())
                    else if (shown.isEmpty()) Column(Modifier.padding(24.dp)) {
                        Text(if (folder == null) "Pilih folder musik untuk mulai." else "Belum ada lagu di sini.")
                        Button(::pick, Modifier.padding(top = 12.dp)) { Text("Pilih folder") }
                    }
                    LazyColumn {
                        itemsIndexed(shown, key = { _, t -> t.file.path }) { i, t ->
                            val source = remember { MutableInteractionSource() }
                            val hover by source.collectIsHoveredAsState()
                            val bg by androidx.compose.animation.animateColorAsState(if (hover) Color(0x18FFFFFF) else Color.Transparent)
                            Row(
                                Modifier.animateItem().fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(bg)
                                    .hoverable(source).clickable { player.play(shown, i) }.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(t.title, maxLines = 1, overflow = TextOverflow.Ellipsis, color = if (player.current == t) Orange else Color.White)
                                    Text(t.artist, maxLines = 1, color = Color.Gray, style = MaterialTheme.typography.bodySmall)
                                }
                                val on = t.file.path in liked
                                Btn(if (on) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, "Favorit", on) {
                                    liked = if (on) liked - t.file.path else liked + t.file.path
                                    // Preferences caps one value at 8 KB
                                    runCatching { prefs.put("liked", liked.joinToString("\n")) }
                                }
                            }
                        }
                    }
                }
                AnimatedVisibility(panel && player.current != null) {
                    Column(Modifier.width(280.dp).fillMaxHeight().background(glass).padding(20.dp)) {
                        Crossfade(player.art) { art ->
                            Box(Modifier.size(240.dp).clip(RoundedCornerShape(18.dp)).background(Color(0xFF222226)), Alignment.Center) {
                                if (art != null) Image(art, "Sampul album", Modifier.fillMaxSize())
                                else Icon(Icons.Rounded.MusicNote, null, Modifier.size(64.dp), Color.Gray)
                            }
                        }
                        Text(player.current?.title.orEmpty(), style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 16.dp))
                        Text(player.current?.artist.orEmpty(), color = Color.Gray)
                    }
                }
            }
            PlayerBar(player)
        }
    }
}

@Composable
private fun PlayerBar(p: Player) = Column(Modifier.fillMaxWidth().background(glass).padding(horizontal = 16.dp, vertical = 6.dp)) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(time(p.position))
        Slider(p.position.toFloat(), { p.seek(it.toDouble()) }, Modifier.weight(1f).padding(horizontal = 12.dp), p.current != null, 0f..p.duration.toFloat().coerceAtLeast(1f))
        Text(time(p.duration))
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(p.error ?: p.current?.title ?: "Belum ada lagu", Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        Btn(Icons.Rounded.Shuffle, "Acak", p.shuffle) { p.shuffle = !p.shuffle }
        Btn(Icons.Rounded.SkipPrevious, "Sebelumnya") { p.previous() }
        Btn(if (p.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, "Putar atau jeda", true) { p.toggle() }
        Btn(Icons.Rounded.SkipNext, "Berikutnya") { p.skip() }
        Btn(if (p.repeat == Repeat.One) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat, "Ulangi", p.repeat != Repeat.Off) {
            p.repeat = Repeat.entries[(p.repeat.ordinal + 1) % 3]
        }
        Spacer(Modifier.weight(0.5f))
        Slider(p.volume, p::changeVolume, Modifier.width(110.dp))
    }
}

@Composable
private fun Btn(icon: ImageVector, label: String, active: Boolean = false, onClick: () -> Unit) =
    IconButton(onClick) { Icon(icon, label, tint = if (active) Orange else Color.White) }

@Composable
private fun Nav(icon: ImageVector, label: String, wide: Boolean, selected: Boolean, onClick: () -> Unit) {
    val bg by androidx.compose.animation.animateColorAsState(if (selected) Orange.copy(alpha = 0.18f) else Color.Transparent)
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(bg).clickable(onClick = onClick).padding(14.dp)) {
        Icon(icon, label, tint = if (selected) Orange else Color.White)
        if (wide) Text(label, Modifier.padding(start = 12.dp), maxLines = 1)
    }
}
