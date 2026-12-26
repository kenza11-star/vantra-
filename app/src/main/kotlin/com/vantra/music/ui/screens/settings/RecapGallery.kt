package com.vantra.music.ui.screens.settings

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.cos
import kotlin.math.sin

internal data class GalleryItem(val url: String?, val title: String, val subtitle: String, val minutes: Long, val plays: Int)

@Composable
private fun Chip(text: String, solid: Boolean, onClick: () -> Unit) = Text(
    text, color = if (solid) Color.Black else Color.White, fontWeight = FontWeight.Bold,
    modifier = Modifier.clip(CircleShape).background(if (solid) Color.White else Color(0x33FFFFFF))
        .clickable(onClick = onClick).padding(horizontal = 22.dp, vertical = 14.dp),
)

private val Frames = listOf(Color(0xFFE0353F), Color(0xFF1FA463), Color(0xFFF2D32C), Color(0xFF5B3FE0), Color(0xFF14B8B0), Color(0xFFF0529C), Color(0xFFFF7A1A))

/** A card bent like a banner wrapped round the tunnel. */
private object Curved : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val bow = size.height * 0.09f
        val path = Path().apply {
            moveTo(0f, 0f)
            quadraticTo(size.width / 2f, bow * 2f, size.width, 0f)
            lineTo(size.width, size.height - bow)
            quadraticTo(size.width / 2f, size.height + bow, 0f, size.height - bow)
            close()
        }
        return Outline.Generic(path)
    }
}

private class Spot(val x: Float, val y: Float, val scale: Float, val turn: Float)

/** Where a card sits on the spiral. [depth] 0 is nearest; larger runs into the tunnel. Units are dp. */
private fun spot(depth: Float): Spot {
    val s = 1f / (1f + depth * 0.36f).coerceAtLeast(0.55f)
    val turn = -2.1f + depth * 0.95f
    return Spot(cos(turn) * 150f * s, sin(turn) * 270f * s, s, turn)
}

/**
 * Covers on a spiral tunnel. Holding travels through it and letting go stops, a tap on empty space
 * keeps it going, dragging scrubs, and tapping a cover opens it.
 */
@Composable
internal fun Gallery(heading: String, items: List<GalleryItem>, onOpen: (Int?) -> Unit = {}, onNext: () -> Unit) {
    if (items.isEmpty()) return
    val n = items.size
    var pos by remember { mutableFloatStateOf(-3f) }
    var held by remember { mutableStateOf(false) }
    var running by remember { mutableStateOf(true) }
    var intro by remember { mutableStateOf(true) }
    var selected by remember { mutableStateOf<Int?>(null) }
    var from by remember { mutableStateOf(Spot(0f, 0f, 1f, 0f)) }
    LaunchedEffect(selected) { onOpen(selected) }
    val base by remember(n) { derivedStateOf { floor(pos).toInt() } }
    val front by remember(n) { derivedStateOf { (pos + 0.5f).let { floor(it).toInt() }.mod(n) } }
    LaunchedEffect(Unit) {
        animate(-3f, 0f, animationSpec = tween(2600, easing = CubicBezierEasing(0.15f, 0.6f, 0.2f, 1f))) { v, _ -> pos = v }
        intro = false
        var last = withFrameNanos { it }
        while (true) withFrameNanos { now ->
            if ((held || running) && selected == null) pos += (now - last) / 1e9f * 0.42f
            last = now
        }
    }
    fun depthOf(i: Int) = (i - pos).mod(n.toFloat()).let { if (it > n - 1f) it - n else it }
    Box(
        Modifier.fillMaxSize().background(Color(0xFF060607)).pointerInput(items) {
            awaitEachGesture {
                val down = awaitFirstDown()
                down.consume()
                if (intro) return@awaitEachGesture
                val wasRunning = running
                running = false
                held = true
                var moved = 0f
                var upTime = down.uptimeMillis
                while (true) {
                    val change = awaitPointerEvent().changes.first()
                    val delta = change.positionChange()
                    moved += abs(delta.x) + abs(delta.y)
                    pos -= (delta.x + delta.y) / 300f
                    upTime = change.uptimeMillis
                    change.consume()
                    if (!change.pressed) break
                }
                held = false
                if (moved < 14.dp.toPx() && upTime - down.uptimeMillis < 250) {
                    val x = (down.position.x - size.width / 2f) / 1.dp.toPx()
                    val y = (down.position.y - size.height / 2f) / 1.dp.toPx()
                    val hit = items.indices.filter {
                        val p = spot(depthOf(it))
                        abs(x - p.x) < 95f * p.scale && abs(y - p.y) < 72f * p.scale
                    }.minByOrNull { depthOf(it) }
                    if (hit != null) {
                        from = spot(depthOf(hit))
                        selected = hit
                    } else {
                        running = !wasRunning
                    }
                }
            }
        },
    ) {
        // far cards first, so nearer ones cover them
        for (k in n - 1 downTo 0) {
            val i = (base + k).mod(n)
            key(i) {
                AsyncImage(
                    items[i].url, items[i].title, contentScale = ContentScale.Crop,
                    modifier = Modifier.align(Alignment.Center).size(190.dp, 144.dp).graphicsLayer {
                        val depth = depthOf(i)
                        val p = spot(depth)
                        translationX = p.x.dp.toPx()
                        translationY = p.y.dp.toPx()
                        scaleX = p.scale
                        scaleY = p.scale
                        rotationY = -cos(p.turn) * 38f
                        rotationX = sin(p.turn) * 24f
                        rotationZ = cos(p.turn) * 10f
                        cameraDistance = 7f * density
                        alpha = when {
                            selected == i -> 0f
                            depth < 0f -> (1f + depth * 1.6f).coerceIn(0f, 1f)
                            else -> (1f - depth / (n * 0.95f)).coerceIn(0.12f, 1f)
                        } * if (selected == null) 1f else 0.2f
                        shape = Curved
                        clip = true
                    }.background(Frames[i % Frames.size]).padding(7.dp).clip(Curved),
                )
            }
        }
        Column(Modifier.statusBarsPadding().padding(start = 22.dp, top = 30.dp)) {
            Text("Vantra", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
            Text(heading, color = Color(0xFF8A8A90), fontSize = 12.sp)
        }
        Column(Modifier.align(Alignment.BottomStart).fillMaxWidth().background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xF2060607)))).navigationBarsPadding().padding(22.dp)) {
            Text("%02d / %02d".format(front + 1, n), color = Color(0xFF8A8A90), fontSize = 12.sp)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(12.dp).background(Frames[front % Frames.size], CircleShape))
                Text(items[front].title, color = Color.White, fontSize = 38.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 10.dp))
            }
            Text(items[front].subtitle + " · " + items[front].plays + " kali diputar", color = Color(0xFFB4B4BA), fontSize = 13.sp, maxLines = 1)
            Box(Modifier.padding(top = 14.dp)) { Chip("Lanjut →", true, onNext) }
        }
        selected?.let { Detail(items, it, from) { next -> selected = next } }
    }
}

@Composable
private fun Detail(items: List<GalleryItem>, index: Int, from: Spot, select: (Int?) -> Unit) {
    // the first cover flies in from its place on the spiral
    val open = remember { Animatable(0f) }
    val swap = remember(index) { Animatable(0f) }
    LaunchedEffect(Unit) { open.animateTo(1f, spring(dampingRatio = 0.78f, stiffness = 60f)) }
    LaunchedEffect(index) { swap.animateTo(1f, spring(dampingRatio = 0.75f, stiffness = 90f)) }
    val item = items[index]
    Column(
        Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.85f * open.value.coerceIn(0f, 1f)))
            .clickable(onClick = {}).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterVertically),
    ) {
        AsyncImage(
            item.url, item.title, contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxWidth().aspectRatio(1f).graphicsLayer {
                val rest = 1f - open.value
                translationX = from.x.dp.toPx() * rest
                translationY = from.y.dp.toPx() * rest
                scaleX = 1f - rest * (1f - from.scale * 0.55f)
                scaleY = scaleX
                rotationY = -cos(from.turn) * 38f * rest + (1f - swap.value) * 70f
                rotationZ = cos(from.turn) * 10f * rest - 2f
                cameraDistance = 14f * density
                shape = RoundedCornerShape(26.dp)
                clip = true
            }.background(Frames[index % Frames.size]).padding(12.dp).clip(RoundedCornerShape(16.dp)),
        )
        Column(Modifier.graphicsLayer { alpha = open.value.coerceIn(0f, 1f); translationY = (1f - swap.value) * 70.dp.toPx() }, Arrangement.spacedBy(10.dp)) {
            Text(item.title, color = Color.White, fontSize = 32.sp, lineHeight = 34.sp, fontWeight = FontWeight.Black, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(item.subtitle, color = Color(0xFFB4B4BA))
            Row(horizontalArrangement = Arrangement.spacedBy(36.dp)) {
                listOf("${item.plays}x" to "diputar", "${item.minutes}" to "menit").forEach { (value, label) ->
                    Column {
                        Text(value, color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold)
                        Text(label, color = Color(0xFFB4B4BA), fontSize = 12.sp)
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Chip("Tutup", true) { select(null) }
                Chip("‹", false) { select((index - 1 + items.size) % items.size) }
                Chip("›", false) { select((index + 1) % items.size) }
            }
        }
    }
}
