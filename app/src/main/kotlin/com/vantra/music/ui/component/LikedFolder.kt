package com.vantra.music.ui.component

import android.os.Build
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.vantra.music.LocalDatabase
import com.vantra.music.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val SWAP_MS = 3 * 60_000L

/** The front pocket: a low tab on the left that steps down to the right. */
private val Pocket = GenericShape { s, _ ->
    val w = s.width
    val top = s.height * 0.44f
    val step = s.height * 0.57f
    val r = w * 0.09f
    val h = s.height
    moveTo(0f, top + r)
    quadraticTo(0f, top, r, top)
    lineTo(w * 0.50f, top)
    cubicTo(w * 0.60f, top, w * 0.60f, step, w * 0.70f, step)
    lineTo(w - r, step)
    quadraticTo(w, step, w, step + r)
    lineTo(w, h - r)
    quadraticTo(w, h, w - r, h)
    lineTo(r, h)
    quadraticTo(0f, h, 0f, h - r)
    close()
}

/** Liked songs as a glass folder. The covers change every three minutes. */
@Composable
fun LikedFolder(size: Dp) {
    val database = LocalDatabase.current
    val songs by remember(database) { database.likedSongsByCreateDateAsc() }.collectAsState(initial = emptyList())
    var turn by remember { mutableLongStateOf(System.currentTimeMillis() / SWAP_MS) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(SWAP_MS - System.currentTimeMillis() % SWAP_MS)
            turn = System.currentTimeMillis() / SWAP_MS
        }
    }
    val urls = remember(songs, turn) {
        val all = songs.mapNotNull { it.song.thumbnailUrl }.distinct()
        List(3) { i -> if (all.isEmpty()) null else all[((turn * 3 + i) % all.size).toInt()] }
    }

    val scope = rememberCoroutineScope()
    val open = remember { Animatable(0f) }
    val jelly = spring<Float>(dampingRatio = 0.32f, stiffness = 320f)
    val source = remember { MutableInteractionSource() }
    val hovered by source.collectIsHoveredAsState()
    LaunchedEffect(hovered) { open.animateTo(if (hovered) 0.7f else 0f, jelly) }
    val bob = rememberInfiniteTransition(label = "bob").animateFloat(
        -1f, 1f, infiniteRepeatable(tween(2600, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "bob",
    )

    Box(
        Modifier
            .size(size)
            .hoverable(source)
            // watches the finger without consuming it, so the card's own tap and long press still work
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    scope.launch { open.animateTo(1f, jelly) }
                    val up = waitForUpOrCancellation()
                    scope.launch {
                        if (up != null) open.animateTo(1.4f, spring(stiffness = 900f))
                        open.animateTo(0f, jelly)
                    }
                }
            }
            .graphicsLayer {
                scaleX = 1f + open.value * 0.04f
                scaleY = 1f - open.value * 0.05f
            }
            .clip(RoundedCornerShape(size * 0.12f))
            .background(Brush.verticalGradient(listOf(Color(0xFF3A3A40), Color(0xFF1C1C20)))),
    ) {
        Covers(urls, size, { open.value }, { bob.value })
        Box(Modifier.fillMaxSize().clip(Pocket)) {
            // a blurred copy of the covers behind reads as frosted glass (Android 12 and up)
            val canBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
            if (canBlur) Covers(urls, size, { open.value }, { bob.value }, Modifier.blur(16.dp))
            Box(
                Modifier.fillMaxSize().background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF9A9AA2).copy(alpha = if (canBlur) 0.42f else 0.82f),
                            Color(0xFF45454C).copy(alpha = if (canBlur) 0.68f else 0.94f),
                        ),
                    ),
                ),
            )
        }
        Box(Modifier.fillMaxSize().glassEdge(Pocket))
        Box(
            Modifier.align(Alignment.BottomEnd).padding(size * 0.08f).size(size * 0.22f)
                .clip(CircleShape).background(Color(0xCC202024)).glassEdge(CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(painterResource(R.drawable.music_note), null, tint = Color.White, modifier = Modifier.size(size * 0.12f))
        }
    }
}

@Composable
private fun Covers(
    urls: List<String?>,
    size: Dp,
    open: () -> Float,
    bob: () -> Float,
    modifier: Modifier = Modifier,
) {
    Box(modifier.fillMaxSize()) {
        // sides first so the middle cover sits on top
        listOf(0 to -1f, 2 to 1f, 1 to 0f).forEach { (i, side) ->
            Box(
                Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = size * 0.09f)
                    .size(width = size * 0.46f, height = size * 0.60f)
                    .graphicsLayer {
                        val v = open()
                        val wave = bob() * if (side == 0f) -1f else 1f
                        translationX = side * size.toPx() * (0.23f + 0.06f * v)
                        translationY = (if (side == 0f) -0.09f * v else 0.06f) * size.toPx() + wave * 2.5.dp.toPx()
                        rotationZ = side * (12f + 9f * v) + wave * 1.5f
                    }
                    .clip(RoundedCornerShape(size * 0.07f))
                    .background(Color(0xFFD8D8DC))
                    .padding(2.dp)
                    .clip(RoundedCornerShape(size * 0.06f))
                    .background(Color(0xFF2A2A2E)),
            ) {
                Crossfade(urls[i], animationSpec = tween(800), label = "cover") { url ->
                    AsyncImage(url, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                }
            }
        }
    }
}
