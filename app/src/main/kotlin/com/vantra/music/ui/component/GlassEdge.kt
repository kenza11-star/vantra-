package com.vantra.music.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

/** A thin rim of light, brightest at the top, so a surface reads as glass. Costs no blur. */
fun Modifier.glassEdge(shape: Shape): Modifier = border(
    1.dp,
    Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.16f), Color.White.copy(alpha = 0.02f))),
    shape,
)

/** Glass card with a faint orange light from the top left. */
fun Modifier.warmGlass(shape: Shape): Modifier = background(
    Brush.linearGradient(listOf(Color(0x33FF7A1A), Color(0x17FFFFFF), Color(0x0DFFFFFF))),
    shape,
).glassEdge(shape)
