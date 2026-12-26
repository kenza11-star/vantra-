package com.vantra.music.ui.screens.settings

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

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
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ubah profil") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(newName, { newName = it.take(30) }, label = { Text("Nama") }, singleLine = true)
                OutlinedTextField(newNumber, { v -> newNumber = v.filter(Char::isDigit).take(11) }, label = { Text("Nomor user") }, singleLine = true)
                OutlinedButton(onPickPhoto, Modifier.fillMaxWidth()) { Text("Ganti foto") }
            }
        },
        confirmButton = { TextButton({ onSave(newName.trim(), newNumber) }) { Text("Simpan") } },
        dismissButton = { TextButton(onDismiss) { Text("Batal") } },
    )
}

/** This month's numbers under a silver coating that the finger rubs off. */
@Composable
internal fun ScratchRecapDialog(lines: List<String>?, onDismiss: () -> Unit) {
    val strokes = remember { Path() }
    var moves by remember { mutableIntStateOf(0) }
    val visited = remember { mutableSetOf<Int>() }
    var revealed by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Rekap bulananmu") },
        confirmButton = { TextButton(onDismiss) { Text("Tutup") } },
        text = {
            Box(Modifier.fillMaxWidth().height(200.dp).clip(RoundedCornerShape(20.dp)).background(Color(0xFF111113))) {
                Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                    if (lines == null) Text("Rekap belum tersedia. Dengerin lagu lagi, ya.", Modifier.padding(16.dp), color = Color.White)
                    else lines.forEach { Text(it, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold) }
                }
                if (lines != null && !revealed) Canvas(
                    Modifier.fillMaxSize()
                        .graphicsLayer(compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen)
                        .pointerInput(Unit) {
                            detectDragGestures(onDragStart = { strokes.moveTo(it.x, it.y) }) { change, _ ->
                                change.consume()
                                val at = change.position
                                strokes.lineTo(at.x, at.y)
                                moves++
                                val col = (at.x / size.width * 6).toInt()
                                val row = (at.y / size.height * 4).toInt()
                                if (col in 0..5 && row in 0..3) visited.add(row * 6 + col)
                                if (visited.size >= 12) revealed = true
                            }
                        },
                ) {
                    moves // redraw on every move
                    drawRect(Brush.linearGradient(listOf(Color(0xFFF6F6F8), Color(0xFF8E8E95), Color(0xFFD9D9DE)), Offset.Zero, Offset(size.width, size.height)))
                    drawPath(strokes, Color.Black, style = Stroke(44.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round), blendMode = BlendMode.Clear)
                }
            }
        },
    )
}
