package com.vantra.music.ui.screens.settings

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.vantra.music.ui.screens.recap.ListeningStats
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val PAGES = 11
private val Dim = Color(0xFFB4B4BA)
private val Days = listOf("Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu", "Minggu")

@Composable
private fun T(text: String, size: Int, color: Color = Color.White, weight: FontWeight = FontWeight.ExtraBold, modifier: Modifier = Modifier) =
    Text(text, modifier, color, fontSize = size.sp, lineHeight = (size * 1.08f).sp, fontWeight = weight, textAlign = TextAlign.Center, maxLines = 3, overflow = TextOverflow.Ellipsis)

@Composable
private fun Cover(url: String?, modifier: Modifier, round: Dp = 16.dp) = AsyncImage(
    url, null, modifier.clip(RoundedCornerShape(round)).background(Color(0xFF232327)), contentScale = ContentScale.Crop,
)

/** Slides and springs its content into place after [delay] ms. */
@Composable
private fun Rise(delay: Int, content: @Composable () -> Unit) {
    val a = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(delay.toLong())
        a.animateTo(1f, spring(dampingRatio = 0.65f, stiffness = 160f))
    }
    Box(Modifier.graphicsLayer { alpha = a.value.coerceIn(0f, 1f); translationY = (1f - a.value) * 120.dp.toPx() }) { content() }
}

@Composable
private fun loop(ms: Int): State<Float> =
    rememberInfiniteTransition(label = "loop").animateFloat(0f, 1f, infiniteRepeatable(tween(ms, easing = LinearEasing)), label = "loop")

/** Tilted columns of covers that drift in opposite directions. */
@Composable
private fun Wall(covers: List<String>, dim: Float) {
    val t by loop(24_000)
    Row(
        Modifier.fillMaxSize().graphicsLayer { rotationZ = -10f; scaleX = 1.35f; scaleY = 1.35f },
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
    ) {
        for (column in 0..3) Column(
            Modifier.width(104.dp).wrapContentHeight(Alignment.Top, unbounded = true)
                .graphicsLayer { translationY = -(if (column % 2 == 0) t else 1f - t) * 800.dp.toPx() },
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            for (i in 0..9) Cover(covers.getOrNull((column * 5 + i % 5) % covers.size.coerceAtLeast(1)), Modifier.size(104.dp, 150.dp))
        }
    }
    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = dim)))
}

/** Covers on a tilted ring around a light. [spin] is the ring's angle in radians. */
@Composable
private fun BoxScope.Ring(covers: List<String?>, spin: () -> Float) {
    Box(Modifier.align(Alignment.Center).size(260.dp).background(Brush.radialGradient(listOf(Color(0x99FFFFFF), Color.Transparent))))
    covers.forEachIndexed { i, url ->
        Cover(
            url,
            Modifier.align(Alignment.Center).size(108.dp, 132.dp).graphicsLayer {
                val a = spin() + i * 2f * PI.toFloat() / covers.size + PI.toFloat() / 2f
                val near = (sin(a) + 1f) / 2f
                translationX = cos(a) * 140.dp.toPx()
                translationY = sin(a) * 190.dp.toPx()
                scaleX = 0.45f + 0.75f * near
                scaleY = scaleX
                alpha = 0.35f + 0.65f * near
                rotationY = -cos(a) * 45f
                rotationZ = cos(a) * 9f
                cameraDistance = 10f * density
            },
        )
    }
}

/** Covers fly in from all sides and keep floating around a huge title. */
@Composable
private fun BoxScope.Collage(covers: List<String>, title: String) {
    val arrive = remember { Animatable(0f) }
    LaunchedEffect(Unit) { arrive.animateTo(1f, spring(dampingRatio = 0.7f, stiffness = 45f)) }
    val t by loop(6_000)
    val spots = listOf(-120 to -250, -20 to -275, 95 to -245, -140 to -150, -40 to -165, 130 to -135, -150 to 30, 148 to 15, -105 to 150, 5 to 170, 112 to 145, -135 to 265, -15 to 280, 110 to 262)
    Box(Modifier.align(Alignment.Center)) {
        spots.forEachIndexed { i, (x, y) ->
            Cover(
                covers.getOrNull(i % covers.size.coerceAtLeast(1)),
                Modifier.align(Alignment.Center).size((76 + i % 3 * 16).dp).graphicsLayer {
                    val far = 1f + (1f - arrive.value) * 2.5f
                    translationX = x.dp.toPx() * far
                    translationY = y.dp.toPx() * far + sin(t * 2f * PI.toFloat() + i) * 8.dp.toPx()
                    rotationZ = (1f - arrive.value) * (if (i % 2 == 0) 90f else -90f)
                },
                round = 8.dp,
            )
        }
    }
    T(title, 58, modifier = Modifier.align(Alignment.Center).graphicsLayer { scaleX = arrive.value; scaleY = arrive.value })
}

@Composable
private fun BoxScope.Middle(content: @Composable ColumnScope.() -> Unit) = Column(
    Modifier.align(Alignment.Center).padding(28.dp), Arrangement.spacedBy(12.dp), Alignment.CenterHorizontally, content,
)

@Composable
private fun CountUp(target: Long, size: Int) {
    val a = remember { Animatable(0f) }
    LaunchedEffect(target) { a.animateTo(target.toFloat(), tween(1600, easing = FastOutSlowInEasing)) }
    T("${a.value.toInt()}", size)
}

@Composable
internal fun BoxScope.RecapShow(
    stats: ListeningStats,
    name: String,
    allTimeMs: Long,
    covers: List<String>,
    onDismiss: () -> Unit,
) {
    var page by remember { mutableIntStateOf(0) }
    val progress = remember { Animatable(0f) }
    LaunchedEffect(page) {
        progress.snapTo(0f)
        progress.animateTo(1f, tween(if (page == 4) 6500 else 5000, easing = LinearEasing))
        if (page < PAGES - 1) page++
    }
    val songs = stats.topSongs
    val artists = stats.topArtists
    AnimatedContent(
        page,
        transitionSpec = {
            (fadeIn(tween(600)) + scaleIn(spring(dampingRatio = 0.8f, stiffness = 120f), 0.8f)) togetherWith
                (fadeOut(tween(350)) + scaleOut(tween(350), 1.2f))
        },
        modifier = Modifier.fillMaxSize().pointerInput(Unit) {
            detectTapGestures { at -> if (at.x < size.width / 3) { if (page > 0) page-- } else if (page < PAGES - 1) page++ }
        },
        label = "recap",
    ) { current ->
        Box(Modifier.fillMaxSize()) {
            when (current) {
                0 -> {
                    Wall(covers, 0.55f)
                    Middle { Rise(200) { T("VANTRA", 64) }; Rise(450) { T("Hai, $name. Ini musikmu.", 18, weight = FontWeight.SemiBold) } }
                }
                1 -> {
                    Wall(covers, 0.8f)
                    Middle { T("Perjalananmu", 20, Dim); CountUp(allTimeMs / 60_000, 76); T("menit ditemani musik", 22) }
                }
                2 -> Collage(covers, "REKAP\n${stats.range.label.uppercase()}")
                3 -> Middle {
                    val top = stats.weekdayMs.indices.maxByOrNull { stats.weekdayMs[it] } ?: 0
                    val max = (stats.weekdayMs.maxOrNull() ?: 0L).coerceAtLeast(1L)
                    T("Hari favoritmu", 20, Dim)
                    Rise(150) { T(Days[top % 7], 62) }
                    Row(Modifier.height(200.dp), Arrangement.spacedBy(10.dp), Alignment.Bottom) {
                        stats.weekdayMs.forEachIndexed { i, ms ->
                            val h = remember { Animatable(0.03f) }
                            LaunchedEffect(Unit) { h.animateTo((ms.toFloat() / max).coerceAtLeast(0.03f), spring(0.55f, 60f + i * 15f)) }
                            Box(Modifier.width(30.dp).fillMaxHeight(h.value.coerceIn(0.01f, 1f)).clip(CircleShape).background(if (i == top) Color.White else Color(0xFF3A3A40)))
                        }
                    }
                }
                4 -> {
                    val spin = remember { Animatable(-6f * PI.toFloat()) }
                    LaunchedEffect(Unit) { spin.animateTo(0f, tween(5200, easing = CubicBezierEasing(0.1f, 0.7f, 0.1f, 1f))) }
                    Ring(artists.take(10).map { it.thumbnailUrl }) { spin.value }
                    T("Siapa artis nomor satumu?", 26, modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(48.dp))
                }
                5 -> artists.firstOrNull()?.let { artist ->
                    Wall(listOfNotNull(artist.thumbnailUrl) + covers.take(5), 0.82f)
                    Middle {
                        T("Artis nomor 1", 18, Dim)
                        Rise(150) { Cover(artist.thumbnailUrl, Modifier.size(230.dp), round = 115.dp) }
                        Rise(350) { T(artist.name, 40) }
                        T("${artist.playTimeMs / 60_000} menit · ${artist.plays} kali diputar", 15, Dim)
                    }
                }
                6 -> Middle {
                    T("Lagu teratasmu", 30)
                    songs.take(5).forEachIndexed { i, song ->
                        Rise(150 + i * 140) {
                            Row(
                                Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Color(0xFF17171A)).padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                T("${i + 1}", 24, modifier = Modifier.width(36.dp))
                                Cover(song.thumbnailUrl, Modifier.size(58.dp), round = 12.dp)
                                Column(Modifier.padding(start = 12.dp).weight(1f)) {
                                    Text(song.title, color = Color.White, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(song.artistName, color = Dim, fontSize = 12.sp, maxLines = 1)
                                }
                            }
                        }
                    }
                }
                7 -> {
                    val t by loop(1600)
                    Middle {
                        Row(Modifier.height(130.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                            for (i in 0..11) Box(Modifier.width(10.dp).height((30 + 90 * kotlin.math.abs(sin(t * 2f * PI.toFloat() + i * 0.7f))).dp).clip(CircleShape).background(Color.White))
                        }
                        T("Dengar melodinya..", 36)
                    }
                }
                8 -> songs.firstOrNull()?.let { song ->
                    val spin by loop(9_000)
                    Middle {
                        T("Lagu nomor 1", 18, Dim)
                        Cover(song.thumbnailUrl, Modifier.size(280.dp).graphicsLayer { rotationZ = spin * 360f }, round = 140.dp)
                        Rise(250) { T(song.title, 30) }
                        T("${song.artistName} · ${song.plays} kali", 15, Dim)
                    }
                }
                9 -> Middle {
                    val drop = remember { Animatable(-1.4f) }
                    LaunchedEffect(Unit) { drop.animateTo(0f, spring(dampingRatio = 0.6f, stiffness = 40f)) }
                    Column(
                        Modifier.fillMaxWidth().graphicsLayer { translationY = drop.value * size.height; rotationZ = drop.value * 8f - 2f }
                            .background(Color(0xFFF4F1EA)).padding(22.dp),
                        Arrangement.spacedBy(7.dp),
                    ) {
                        T("STRUK VANTRA", 22, Color.Black, modifier = Modifier.fillMaxWidth())
                        songs.take(5).forEach { Line(it.title, "${it.plays}x") }
                        T("- - - - - - - - - - - - - - -", 14, Color.Black, modifier = Modifier.fillMaxWidth())
                        Line("Total menit", "${stats.totalMs / 60_000}")
                        Line("Lagu", "${stats.songCount}")
                        Line("Artis", "${stats.artistCount}")
                    }
                }
                else -> {
                    Collage(covers, "REKAP\nSELESAI")
                    Text(
                        "Kembali ke Profile", color = Color.Black, fontWeight = FontWeight.Bold,
                        modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(24.dp)
                            .clip(CircleShape).background(Color.White).clickable(onClick = onDismiss).padding(horizontal = 28.dp, vertical = 15.dp),
                    )
                }
            }
        }
    }
    Row(Modifier.statusBarsPadding().padding(12.dp).fillMaxWidth(), Arrangement.spacedBy(4.dp)) {
        for (i in 0 until PAGES) Box(Modifier.weight(1f).height(3.dp).clip(CircleShape).background(Color(0x44FFFFFF))) {
            Box(Modifier.fillMaxWidth(if (i < page) 1f else if (i == page) progress.value else 0f).fillMaxHeight().background(Color.White))
        }
    }
}

@Composable
private fun Line(left: String, right: String) = Row(Modifier.fillMaxWidth()) {
    Text(left, Modifier.weight(1f), Color.Black, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    Text(right, color = Color.Black, fontSize = 13.sp, fontWeight = FontWeight.Bold)
}
