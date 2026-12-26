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

/** A rounded card with a half circle bitten out of each side at the tear line. */
private object TicketShape : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline = with(density) {
        val card = Path().apply { addRoundRect(RoundRect(0f, 0f, size.width, size.height, CornerRadius(34.dp.toPx()))) }
        val y = size.height - 97.dp.toPx()
        val r = 19.dp.toPx()
        val bites = Path().apply {
            addOval(Rect(Offset(0f, y), r))
            addOval(Rect(Offset(size.width, y), r))
        }
        Outline.Generic(Path().apply { op(card, bites, PathOperation.Difference) })
    }
}

@Composable
private fun Label(top: String, big: String, end: Boolean = false, size: Int = 18) =
    Column(horizontalAlignment = if (end) Alignment.End else Alignment.Start) {
        Text(top, color = Color(0xFF7A7A80), fontSize = 11.sp)
        Text(big, color = Ink, fontSize = size.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }

@Composable
private fun Dashes(modifier: Modifier) = Canvas(modifier.height(2.dp)) {
    drawLine(Color(0xFF9A9AA0), Offset(0f, center.y), Offset(size.width, center.y), 2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f)))
}

/** The month as a boarding pass floating in 3D, with a holographic strip to scratch. */
@Composable
internal fun BoxScope.Ticket(lines: List<String>?, name: String, onDismiss: () -> Unit, onRevealed: () -> Unit) {
    val flip = remember { Animatable(180f) }
    val scan = remember { Animatable(0f) }
    val coat = remember { Animatable(1f) }
    var scanned by remember { mutableStateOf(false) }
    var revealed by remember { mutableStateOf(false) }
    val strokes = remember { Path() }
    val visited = remember { mutableSetOf<Int>() }
    var moves by remember { mutableIntStateOf(0) }
    val haptics = LocalHapticFeedback.current
    val t by rememberInfiniteTransition(label = "float").animateFloat(
        0f, 1f, infiniteRepeatable(tween(6000, easing = LinearEasing)), label = "float",
    )
    LaunchedEffect(Unit) {
        flip.animateTo(0f, spring(dampingRatio = 0.65f, stiffness = 45f))
        scan.animateTo(1f, tween(1500, easing = FastOutSlowInEasing))
        scanned = true
    }
    LaunchedEffect(revealed) {
        if (!revealed) return@LaunchedEffect
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        coat.animateTo(0f, tween(900))
        delay(1400)
        onRevealed()
    }
    val today = LocalDate.now()
    val month = today.month.getDisplayName(java.time.format.TextStyle.SHORT, Locale("id")).uppercase()
    Column(Modifier.align(Alignment.Center).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Column(
            Modifier
                .graphicsLayer {
                    val a = t * 2f * PI.toFloat()
                    rotationY = flip.value + sin(a) * 8f
                    rotationX = sin(a * 2f) * 4f
                    translationY = sin(a) * 9.dp.toPx()
                    cameraDistance = 14f * density
                    shadowElevation = 40.dp.toPx()
                    shape = TicketShape
                    clip = true
                    spotShadowColor = Color.White
                }
                .background(Brush.verticalGradient(listOf(Color.White, Color(0xFFE9E9EE))))
                .padding(start = 22.dp, end = 22.dp, top = 22.dp, bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("DARI ○", color = Ink, fontSize = 11.sp)
                Dashes(Modifier.weight(1f))
                Text("♫", color = Ink, fontSize = 22.sp)
                Dashes(Modifier.weight(1f))
                Text("● KE", color = Ink, fontSize = 11.sp)
            }
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Label("Awal bulan", "01 $month", size = 30)
                Text("Rekap", color = Color.White, fontSize = 12.sp, modifier = Modifier.background(Ink, androidx.compose.foundation.shape.CircleShape).padding(horizontal = 14.dp, vertical = 6.dp))
                Label("Akhir bulan", "${today.lengthOfMonth()} $month", end = true, size = 30)
            }
            Box(Modifier.fillMaxWidth().height(176.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(18.dp)).background(Ink)) {
                Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                    if (lines == null) Text("Rekap belum tersedia.\nDengerin lagu lagi, ya.", color = Color.White, textAlign = TextAlign.Center)
                    else lines.forEach { Text(it, color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Bold) }
                }
                if (lines != null && coat.value > 0f) Canvas(
                    Modifier.fillMaxSize()
                        .graphicsLayer {
                            alpha = coat.value
                            scaleX = 2f - coat.value
                            scaleY = scaleX
                            compositingStrategy = CompositingStrategy.Offscreen
                        }
                        .pointerInput(scanned) {
                            if (scanned) detectDragGestures(onDragStart = { strokes.moveTo(it.x, it.y) }) { change, _ ->
                                change.consume()
                                val at = change.position
                                strokes.lineTo(at.x, at.y)
                                moves++
                                val col = (at.x / size.width * 6).toInt()
                                val row = (at.y / size.height * 4).toInt()
                                if (col in 0..5 && row in 0..3) visited.add(row * 6 + col)
                                if (visited.size >= 11) revealed = true
                            }
                        },
                ) {
                    moves // redraws as the finger moves
                    val x = (t * 3f % 1f) * size.width * 2f - size.width / 2f
                    drawRect(Brush.linearGradient(listOf(Color(0xFF8E8E96), Color(0xFFB8C6E8), Color(0xFFF4F4F6), Color(0xFFE3C9E6), Color(0xFF8E8E96)), Offset(x - size.width, 0f), Offset(x + size.width, size.height)))
                    for (i in 0..24) drawLine(Color(0x22000000), Offset(i * 16.dp.toPx(), 0f), Offset(i * 16.dp.toPx() - size.height, size.height), 1.dp.toPx())
                    drawPath(strokes, Color.Black, style = Stroke(46.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round), blendMode = BlendMode.Clear)
                }
            }
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                Label("Pendengar", name)
                Label("Status", if (!scanned) "Memindai…" else if (revealed) "Terbuka" else "Gosok", end = true)
            }
            Dashes(Modifier.fillMaxWidth())
            Canvas(Modifier.padding(top = 4.dp).fillMaxWidth().height(56.dp)) {
                DrawScope_bars(this)
                if (!scanned) drawRect(Color(0xFFFF7A1A), Offset(scan.value * (size.width - 4.dp.toPx()), 0f), Size(4.dp.toPx(), size.height))
            }
        }
        PillButton("Tutup", false, Modifier.padding(top = 30.dp), onDismiss)
    }
}
