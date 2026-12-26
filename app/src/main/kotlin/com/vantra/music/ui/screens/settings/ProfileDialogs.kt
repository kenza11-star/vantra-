package com.vantra.music.ui.screens.settings

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.vantra.music.ui.component.pressBounce
import kotlinx.coroutines.delay

private val Chrome = listOf(Color(0xFFF6F6F8), Color(0xFFB9B9BF), Color(0xFFD9D9DE))
private val Black = Color(0xFF09090A)

@Composable
private fun Overlay(onDismiss: () -> Unit, content: @Composable BoxScope.() -> Unit) =
    Dialog(onDismiss, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Box(Modifier.fillMaxSize().background(Color(0xE6000000)), content = content)
    }

@Composable
private fun PillButton(text: String, solid: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    Text(
        text, color = if (solid) Black else Color.White, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
        modifier = modifier.pressBounce(source, 0.94f).clip(CircleShape)
            .background(if (solid) Color.White else Color(0xFF232327))
            .clickable(source, null, onClick = onClick).padding(horizontal = 22.dp, vertical = 15.dp),
    )
}

@Composable
private fun Field(label: String, value: String, keyboard: KeyboardType, onChange: (String) -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Color(0xFF17171A))
            .border(1.dp, Color(0xFF34343A), RoundedCornerShape(22.dp)).padding(horizontal = 18.dp, vertical = 12.dp),
    ) {
        Text(label, color = Color(0xFF9A9AA0), fontSize = 12.sp)
        BasicTextField(
            value, onChange, singleLine = true, modifier = Modifier.fillMaxWidth(),
            textStyle = TextStyle(color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.SemiBold),
            cursorBrush = SolidColor(Color.White),
            keyboardOptions = KeyboardOptions(keyboardType = keyboard),
        )
    }
}

@Composable
internal fun EditProfileDialog(
    name: String,
    number: String,
    onPickPhoto: () -> Unit,
    onSave: (String, String) -> Unit,
    onDismiss: () -> Unit,
) {
    var newName by remember { mutableStateOf(name) }
    var newNumber by remember { mutableStateOf(number) }
    val slide = remember { Animatable(1f) }
    LaunchedEffect(Unit) { slide.animateTo(0f, spring(dampingRatio = 0.75f, stiffness = 300f)) }
    Overlay(onDismiss) {
        Column(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().imePadding()
                .graphicsLayer { translationY = slide.value * size.height }
                .clip(RoundedCornerShape(topStart = 38.dp, topEnd = 38.dp)).background(Black)
                .border(1.dp, Color(0xFF2A2A2F), RoundedCornerShape(topStart = 38.dp, topEnd = 38.dp))
                .navigationBarsPadding().padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Ubah profil", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
            Field("Nama", newName, KeyboardType.Text) { newName = it.take(30) }
            Field("Nomor user", newNumber, KeyboardType.Number) { v -> newNumber = v.filter(Char::isDigit).take(11) }
            PillButton("Ganti foto", false, Modifier.fillMaxWidth(), onPickPhoto)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                PillButton("Batal", false, Modifier.weight(1f), onDismiss)
                PillButton("Simpan", true, Modifier.weight(1f)) { onSave(newName.trim(), newNumber) }
            }
        }
    }
}

private fun DrawScope.barcode() {
    var x = 0f
    var i = 0
    val widths = intArrayOf(3, 1, 5, 2)
    while (x < size.width) {
        val w = widths[i++ % 4].dp.toPx()
        drawRect(Black, Offset(x, 0f), Size(w.coerceAtMost(size.width - x), size.height))
        x += w + 2.dp.toPx()
    }
}

/** Ticket flips in, its barcode is scanned, the coating is rubbed off, then the month plays as slides. */
@Composable
internal fun ScratchRecapDialog(lines: List<String>?, onDismiss: () -> Unit) {
    var story by remember { mutableStateOf(false) }
    Overlay(onDismiss) {
        if (story && lines != null) Story(lines, onDismiss) else Ticket(lines, onDismiss) { story = true }
    }
}

@Composable
private fun BoxScope.Ticket(lines: List<String>?, onDismiss: () -> Unit, onRevealed: () -> Unit) {
    val flip = remember { Animatable(180f) }
    val scan = remember { Animatable(0f) }
    val coat = remember { Animatable(1f) }
    var scanned by remember { mutableStateOf(false) }
    var revealed by remember { mutableStateOf(false) }
    val strokes = remember { Path() }
    val visited = remember { mutableSetOf<Int>() }
    var moves by remember { mutableIntStateOf(0) }
    val haptics = LocalHapticFeedback.current
    LaunchedEffect(Unit) {
        flip.animateTo(0f, spring(dampingRatio = 0.62f, stiffness = 120f))
        scan.animateTo(1f, tween(1100, easing = FastOutSlowInEasing))
        scanned = true
    }
    LaunchedEffect(revealed) {
        if (!revealed) return@LaunchedEffect
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        coat.animateTo(0f, tween(650))
        delay(700)
        onRevealed()
    }
    Column(
        Modifier.align(Alignment.Center).padding(24.dp)
            .graphicsLayer { rotationY = flip.value; cameraDistance = 14f * density }
            .clip(RoundedCornerShape(36.dp)).background(Brush.linearGradient(Chrome)).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Rekap bulananmu", color = Black, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
        Canvas(Modifier.fillMaxWidth().height(56.dp)) {
            barcode()
            if (!scanned) drawRect(Color(0xFFFF7A1A), Offset(scan.value * (size.width - 4.dp.toPx()), -6.dp.toPx()), Size(4.dp.toPx(), size.height + 12.dp.toPx()))
        }
        Box(Modifier.fillMaxWidth().height(210.dp).clip(RoundedCornerShape(24.dp)).background(Black)) {
            Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                if (lines == null) Text("Rekap belum tersedia.\nDengerin lagu lagi, ya.", color = Color.White, textAlign = TextAlign.Center)
                else lines.forEach { Text(it, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold) }
            }
            if (lines != null && coat.value > 0f) Canvas(
                Modifier.fillMaxSize()
                    .graphicsLayer {
                        alpha = coat.value
                        scaleX = 2f - coat.value
                        scaleY = 2f - coat.value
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
                drawRect(Brush.linearGradient(listOf(Color(0xFF55555C), Color(0xFFE4E4E8), Color(0xFF6E6E76), Color(0xFFCFCFD4))))
                drawPath(strokes, Color.Black, style = Stroke(46.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round), blendMode = BlendMode.Clear)
            }
        }
        Text(
            if (!scanned) "Memindai barcode…" else if (lines != null) "Gosok dengan jarimu" else "",
            color = Black, fontWeight = FontWeight.SemiBold, modifier = Modifier.align(Alignment.CenterHorizontally),
        )
        PillButton("Tutup", false, Modifier.fillMaxWidth(), onDismiss)
    }
}

@Composable
private fun BoxScope.Story(lines: List<String>, onDismiss: () -> Unit) {
    var page by remember { mutableIntStateOf(0) }
    val progress = remember { Animatable(0f) }
    val enter = remember { Animatable(0f) }
    val count = remember { Animatable(0f) }
    val last = lines.size
    val value = lines.getOrNull(page)?.substringBefore(' ')?.toFloatOrNull() ?: 0f
    val spin by rememberInfiniteTransition(label = "spin").animateFloat(0f, 360f, infiniteRepeatable(tween(9000, easing = LinearEasing)), label = "spin")
    LaunchedEffect(page) {
        enter.snapTo(0f)
        enter.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = 200f))
    }
    LaunchedEffect(page) {
        count.snapTo(0f)
        count.animateTo(value, tween(1100, easing = FastOutSlowInEasing))
    }
    LaunchedEffect(page) {
        progress.snapTo(0f)
        progress.animateTo(1f, tween(3400, easing = LinearEasing))
        if (page < last) page++
    }
    Canvas(Modifier.align(Alignment.Center).size(340.dp).graphicsLayer { rotationZ = spin; alpha = 0.35f }) {
        for (ring in 1..5) drawCircle(Brush.sweepGradient(Chrome + Color.Transparent + Chrome), radius = size.minDimension / 2 * ring / 5, style = Stroke(2.dp.toPx()))
    }
    Box(Modifier.fillMaxSize().clickable(remember { MutableInteractionSource() }, null) { if (page < last) page++ })
    Row(Modifier.statusBarsPadding().padding(16.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        for (i in 0..last) Box(Modifier.weight(1f).height(4.dp).clip(CircleShape).background(Color(0xFF34343A))) {
            Box(Modifier.fillMaxWidth(if (i < page) 1f else if (i == page) progress.value else 0f).fillMaxHeight().background(Color.White))
        }
    }
    Column(
        Modifier.align(Alignment.Center).padding(28.dp).graphicsLayer {
            alpha = enter.value.coerceIn(0f, 1f)
            scaleX = 0.7f + 0.3f * enter.value
            scaleY = 0.7f + 0.3f * enter.value
            translationY = (1f - enter.value) * 90.dp.toPx()
        },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (page < last) {
            Text("Bulan ini", color = Color(0xFF9A9AA0))
            Text("${count.value.toInt()}", color = Color.White, fontSize = 96.sp, fontWeight = FontWeight.ExtraBold)
            Text(lines[page].substringAfter(' '), color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.SemiBold)
        } else {
            Text("Ringkasanmu", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold)
            lines.forEach {
                Text(
                    it, color = Black, fontSize = 22.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().clip(CircleShape).background(Brush.linearGradient(Chrome)).padding(14.dp),
                )
            }
            PillButton("Selesai", true, Modifier.fillMaxWidth(), onDismiss)
        }
    }
}
