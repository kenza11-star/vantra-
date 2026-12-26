package com.vantra.music.ui.screens.settings

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import com.vantra.music.ui.screens.recap.ListeningStats
import java.time.LocalDate
import java.util.Locale
import kotlin.math.PI
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val Ink = Color(0xFF0A0A0B)

private fun DrawScope_bars(scope: androidx.compose.ui.graphics.drawscope.DrawScope) = with(scope) {
    var x = 0f
    var i = 0
    val widths = intArrayOf(3, 1, 1, 4, 1, 2, 2, 1)
    while (x < size.width) {
        val w = widths[i++ % widths.size].dp.toPx()
        drawRect(Ink, Offset(x, 0f), Size(w.coerceAtMost(size.width - x), size.height))
        x += w + (if (i % 3 == 0) 3 else 2).dp.toPx()
    }
}

/** Paper with torn zig-zag ends. */
private object PaperShape : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val tooth = with(density) { 10.dp.toPx() }
        val count = (size.width / tooth).toInt().coerceAtLeast(1)
        val w = size.width / count
        val path = Path()
        path.moveTo(0f, tooth / 2)
        for (i in 0 until count) {
            path.lineTo(i * w + w / 2, 0f)
            path.lineTo((i + 1) * w, tooth / 2)
        }
        path.lineTo(size.width, size.height - tooth / 2)
        for (i in count downTo 1) {
            path.lineTo(i * w - w / 2, size.height)
            path.lineTo((i - 1) * w, size.height - tooth / 2)
        }
        path.close()
        return Outline.Generic(path)
    }
}

/** Creases: a jittered mesh whose triangles catch a little light or shadow. */
private fun Modifier.crumpled(): Modifier = drawWithCache {
    val random = kotlin.random.Random(11)
    val cols = 6
    val rows = 11
    val points = List(rows + 1) { r ->
        List(cols + 1) { c ->
            Offset(
                size.width * c / cols + (random.nextFloat() - 0.5f) * size.width / cols * 0.8f,
                size.height * r / rows + (random.nextFloat() - 0.5f) * size.height / rows * 0.8f,
            )
        }
    }
    val faces = buildList {
        for (r in 0 until rows) for (c in 0 until cols) {
            val a = points[r][c]
            val b = points[r][c + 1]
            val e = points[r + 1][c]
            val f = points[r + 1][c + 1]
            listOf(listOf(a, b, e), listOf(b, f, e)).forEach { p ->
                val path = Path().apply { moveTo(p[0].x, p[0].y); lineTo(p[1].x, p[1].y); lineTo(p[2].x, p[2].y); close() }
                val shade = random.nextFloat()
                add(path to if (shade < 0.5f) Color.Black.copy(alpha = shade * 0.14f) else Color.White.copy(alpha = (shade - 0.5f) * 0.8f))
            }
        }
    }
    onDrawBehind {
        drawRect(Color(0xFFEDEBE6))
        faces.forEach { drawPath(it.first, it.second) }
    }
}

@Composable
private fun Mono(left: String, right: String = "", size: Int = 12, bold: Boolean = false) = Row(Modifier.fillMaxWidth()) {
    val weight = if (bold) FontWeight.Bold else FontWeight.Normal
    Text(left, Modifier.weight(1f), Ink, fontSize = size.sp, fontFamily = FontFamily.Monospace, fontWeight = weight, maxLines = 2, overflow = TextOverflow.Ellipsis)
    if (right.isNotEmpty()) Text(right, color = Ink, fontSize = size.sp, fontFamily = FontFamily.Monospace, fontWeight = weight, modifier = Modifier.padding(start = 8.dp))
}

@Composable
private fun Rule() = Text("-".repeat(60), color = Ink, fontFamily = FontFamily.Monospace, maxLines = 1, softWrap = false)

private fun clock(ms: Long) = "%d:%02d".format(ms / 60_000, ms / 1000 % 60)

/** A crumpled receipt that prints from a slot and can be tilted with a finger. */
@Composable
internal fun BoxScope.RecapReceipt(stats: ListeningStats, name: String) {
    val feed = remember { Animatable(0f) }
    val tiltX = remember { Animatable(0f) }
    val tiltY = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val t by rememberInfiniteTransition(label = "sway").animateFloat(0f, 1f, infiniteRepeatable(tween(6000, easing = LinearEasing)), label = "sway")
    LaunchedEffect(Unit) {
        delay(1100)
        feed.animateTo(1f, tween(3600, easing = CubicBezierEasing(0.25f, 0.1f, 0.25f, 1f)))
    }
    val top = stats.topSongs.take(5)
    Column(
        Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 44.dp, start = 34.dp, end = 34.dp)
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragEnd = {
                        scope.launch { tiltX.animateTo(0f, spring(0.4f, 80f)) }
                        scope.launch { tiltY.animateTo(0f, spring(0.4f, 80f)) }
                    },
                ) { change, drag ->
                    change.consume()
                    scope.launch {
                        tiltY.snapTo((tiltY.value + drag.x / 8f).coerceIn(-35f, 35f))
                        tiltX.snapTo((tiltX.value - drag.y / 10f).coerceIn(-25f, 25f))
                    }
                }
            },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.fillMaxWidth().height(18.dp).background(Brush.verticalGradient(listOf(Color(0xFF6A6A72), Color(0xFF151518))), androidx.compose.foundation.shape.CircleShape))
        Box(Modifier.padding(horizontal = 12.dp).clipToBounds()) {
            Column(
                Modifier.fillMaxWidth()
                    .graphicsLayer {
                        val a = t * 2f * PI.toFloat()
                        translationY = -(1f - feed.value) * size.height
                        rotationY = (tiltY.value + sin(a) * 7f) * feed.value
                        rotationX = (tiltX.value + sin(a * 2f) * 3f) * feed.value
                        cameraDistance = 14f * density
                        shape = PaperShape
                        clip = true
                    }
                    .crumpled()
                    .padding(horizontal = 18.dp, vertical = 22.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Text("VANTRA", Modifier.fillMaxWidth(), Ink, fontSize = 30.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center)
                Mono("PESANAN #0001 UNTUK ${name.uppercase()}")
                Mono(LocalDate.now().format(java.time.format.DateTimeFormatter.ofPattern("EEEE, d MMM yyyy", Locale("id"))).uppercase())
                Rule()
                Mono("NO   LAGU", "DIPUTAR", bold = true)
                Rule()
                top.forEachIndexed { i, it -> Mono("0${i + 1}   ${it.title} - ${it.artistName}".uppercase(), "${it.plays}x") }
                Rule()
                Mono("JUMLAH ITEM:", "${top.size}")
                Mono("TOTAL DIPUTAR:", "${top.sumOf { it.plays }}x", bold = true)
                Rule()
                Mono("KARTU #: **** **** ${LocalDate.now().year}")
                Mono("PEMEGANG: ${name.uppercase()}")
                Rule()
                Text("TERIMA KASIH SUDAH STREAMING!", Modifier.fillMaxWidth(), Ink, fontSize = 12.sp, fontFamily = FontFamily.Monospace, textAlign = TextAlign.Center)
                Canvas(Modifier.padding(top = 4.dp).fillMaxWidth().height(40.dp)) { DrawScope_bars(this) }
            }
        }
    }
}
