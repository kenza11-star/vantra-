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
import kotlin.math.cos
import kotlin.math.sin

internal data class GalleryItem(val url: String?, val title: String, val subtitle: String, val minutes: Long, val plays: Int)

@Composable
private fun Chip(text: String, solid: Boolean, onClick: () -> Unit) = Text(
    text, color = if (solid) Color.Black else Color.White, fontWeight = FontWeight.Bold,
    modifier = Modifier.clip(CircleShape).background(if (solid) Color.White else Color(0x33FFFFFF))
        .clickable(onClick = onClick).padding(horizontal = 22.dp, vertical = 14.dp),
)

/**
 * Covers orbiting a light in 3D. Holding turns the ring and letting go stops it, a quick tap on
 * empty space keeps it turning, dragging spins it, and tapping a cover opens it.
 */
@Composable
internal fun Gallery(heading: String, items: List<GalleryItem>, onNext: () -> Unit) {
    if (items.isEmpty()) return
    var angle by remember { mutableFloatStateOf(0f) }
    var held by remember { mutableStateOf(false) }
    var running by remember { mutableStateOf(true) }
    var selected by remember { mutableStateOf<Int?>(null) }
    val intro = remember { Animatable(0f) }
    val step = 2f * PI.toFloat() / items.size
    fun angleOf(i: Int) = angle + i * step + PI.toFloat() / 2f
    val front by remember(items) { derivedStateOf { items.indices.maxByOrNull { sin(angleOf(it)) } ?: 0 } }
    LaunchedEffect(Unit) { intro.animateTo(1f, spring(dampingRatio = 0.75f, stiffness = 25f)) }
    LaunchedEffect(Unit) {
        var last = withFrameNanos { it }
        while (true) withFrameNanos { now ->
            if ((held || running) && selected == null) angle += (now - last) / 1e9f * 0.32f
            last = now
        }
    }
    Box(
        Modifier.fillMaxSize().pointerInput(items) {
            awaitEachGesture {
                val down = awaitFirstDown()
                down.consume()
                val wasRunning = running
                running = false
                held = true
                var moved = 0f
                var upTime = down.uptimeMillis
                while (true) {
                    val change = awaitPointerEvent().changes.first()
                    val dx = change.positionChange().x
                    moved += abs(dx)
                    angle -= dx / 420f
                    upTime = change.uptimeMillis
                    change.consume()
                    if (!change.pressed) break
                }
                held = false
                if (moved < 14.dp.toPx() && upTime - down.uptimeMillis < 250) {
                    val x = down.position.x - size.width / 2f
                    val y = down.position.y - size.height / 2f
                    val hit = items.indices.filter {
                        abs(x - cos(angleOf(it)) * 140.dp.toPx()) < 62.dp.toPx() && abs(y - sin(angleOf(it)) * 190.dp.toPx()) < 76.dp.toPx()
                    }.maxByOrNull { sin(angleOf(it)) }
                    if (hit != null) selected = hit else running = !wasRunning
                }
            }
        },
    ) {
        Box(Modifier.align(Alignment.Center).size(320.dp).background(Brush.radialGradient(listOf(Color(0xAAFFFFFF), Color(0x22FFFFFF), Color.Transparent))))
        items.forEachIndexed { i, item ->
            AsyncImage(
                item.url, item.title, contentScale = ContentScale.Crop,
                modifier = Modifier.align(Alignment.Center).size(112.dp, 140.dp).graphicsLayer {
                    val a = angleOf(i)
                    val near = (sin(a) + 1f) / 2f
                    val far = 1f + (1f - intro.value) * 2.6f
                    translationX = cos(a) * 140.dp.toPx() * far
                    translationY = sin(a) * 190.dp.toPx() * far
                    scaleX = 0.42f + 0.8f * near
                    scaleY = scaleX
                    alpha = (0.3f + 0.7f * near) * if (selected == null) 1f else 0.15f
                    rotationY = -cos(a) * 55f
                    rotationZ = cos(a) * 11f
                    cameraDistance = 9f * density
                    shape = RoundedCornerShape(16.dp)
                    clip = true
                }.background(Color(0xFF232327)),
            )
        }
        Text(heading, color = Color(0xFFB4B4BA), modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 36.dp))
        Column(Modifier.align(Alignment.BottomStart).navigationBarsPadding().padding(22.dp)) {
            Text(items[front].title, color = Color.White, fontSize = 34.sp, lineHeight = 36.sp, fontWeight = FontWeight.ExtraBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text("Tahan atau geser untuk memutar · tap cover", color = Color(0xFFB4B4BA), fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp, bottom = 14.dp))
            Chip("Lanjut →", true, onNext)
        }
        selected?.let { Detail(items, it, { next -> selected = next }) }
    }
}

@Composable
private fun Detail(items: List<GalleryItem>, index: Int, select: (Int?) -> Unit) {
    val open = remember(index) { Animatable(0f) }
    LaunchedEffect(index) { open.animateTo(1f, spring(dampingRatio = 0.72f, stiffness = 70f)) }
    val item = items[index]
    Column(
        Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.92f * open.value.coerceIn(0f, 1f)))
            .clickable(onClick = {}).padding(26.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
    ) {
        AsyncImage(
            item.url, item.title, contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxWidth().aspectRatio(1f).graphicsLayer {
                rotationY = (1f - open.value) * -100f
                scaleX = 0.35f + 0.65f * open.value
                scaleY = scaleX
                cameraDistance = 14f * density
                shape = RoundedCornerShape(34.dp)
                clip = true
            },
        )
        Column(Modifier.graphicsLayer { alpha = open.value.coerceIn(0f, 1f); translationY = (1f - open.value) * 160.dp.toPx() }, Arrangement.spacedBy(10.dp)) {
            Text(item.title, color = Color.White, fontSize = 30.sp, lineHeight = 32.sp, fontWeight = FontWeight.ExtraBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(item.subtitle, color = Color(0xFFB4B4BA))
            Row(horizontalArrangement = Arrangement.spacedBy(36.dp)) {
                listOf("${(item.minutes * open.value).toInt()}" to "menit", "${(item.plays * open.value).toInt()}" to "kali diputar").forEach { (value, label) ->
                    Column {
                        Text(value, color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold)
                        Text(label, color = Color(0xFFB4B4BA), fontSize = 12.sp)
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Chip("‹", false) { select((index - 1 + items.size) % items.size) }
                Chip("›", false) { select((index + 1) % items.size) }
                Chip("Tutup", true) { select(null) }
            }
        }
    }
}
