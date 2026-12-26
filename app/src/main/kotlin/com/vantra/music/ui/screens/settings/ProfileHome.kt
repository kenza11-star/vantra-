package com.vantra.music.ui.screens.settings

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.vantra.music.R
import com.vantra.music.ui.component.pressBounce
import com.vantra.music.utils.StreakInfo

private val Silver = Brush.linearGradient(listOf(Color(0xFFF6F6F8), Color(0xFFB9B9BF), Color(0xFFD9D9DE)))
private val Ink = Color(0xFF09090A)

/** The profile page. The flip-and-scratch ID card lives one tap away, behind [onRecap]. */
@Composable
internal fun ProfileHome(
    name: String,
    photo: Any?,
    cardNumber: String,
    joinedText: String,
    totalMs: Long,
    streak: StreakInfo,
    onRecover: () -> Unit,
    updateAvailable: Boolean,
    onEdit: () -> Unit,
    onRecap: () -> Unit,
    onStats: () -> Unit,
    onVersion: () -> Unit,
    onDeveloper: () -> Unit,
    onSettings: () -> Unit,
) {
    Column(
        Modifier.fillMaxSize().background(Color(0xFF08080A)).statusBarsPadding()
            .verticalScroll(rememberScrollState()).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            Modifier.fillMaxWidth().aspectRatio(366f / 452f).clip(RoundedCornerShape(38.dp))
                .background(Brush.radialGradient(listOf(Color(0xFFF2F2F4), Color(0xFF77777E), Color(0xFF1B1B1F)))),
        ) {
            Text(
                name.take(1).lowercase(), color = Color.Black.copy(alpha = 0.2f), fontSize = 220.sp,
                fontWeight = FontWeight.ExtraBold, modifier = Modifier.align(Alignment.Center).padding(bottom = 80.dp),
            )
            if (photo != null) AsyncImage(photo, "Foto profil", Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.45f to Color.Transparent, 1f to Color(0xEB000000))))
            Column(Modifier.align(Alignment.BottomStart).padding(20.dp)) {
                Pill("● ${streak.current} hari streak", Color(0x33FFFFFF), Color.White)
                Row(Modifier.clickable(onClick = onEdit), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        name, color = Color.White, fontSize = 46.sp, fontWeight = FontWeight.ExtraBold,
                        maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false),
                    )
                    Icon(painterResource(R.drawable.edit), "Ubah nama", tint = Color.White, modifier = Modifier.padding(start = 10.dp).size(22.dp))
                }
                Row(Modifier.clickable(onClick = onEdit), verticalAlignment = Alignment.CenterVertically) {
                    Text("$joinedText  |  USR#$cardNumber", color = Color(0xFFC4C4CA), fontSize = 12.sp)
                    Icon(painterResource(R.drawable.edit), "Ubah nomor", tint = Color(0xFFC4C4CA), modifier = Modifier.padding(start = 8.dp).size(14.dp))
                }
                Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Pill("Ubah foto & profil", Color.White, Color.Black, Modifier.weight(1f), onEdit)
                    Pill("Lihat statistik", Color(0x22FFFFFF), Color.White, Modifier.weight(1f), onStats)
                }
            }
        }

        Row(Modifier.height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            val minutes = totalMs / 60_000
            Column(
                Modifier.weight(1.2f).fillMaxHeight().silver().clickable(onClick = onStats).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("Didengar", color = Ink)
                Column {
                    Figure("${minutes / 60}", "jam")
                    Figure("${minutes % 60}", "mnt")
                }
                Text("Sepanjang waktu", color = Ink, fontSize = 12.sp)
            }
            Column(
                Modifier.weight(1f).fillMaxHeight().silver(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
            ) {
                ChromeFlame()
                Pill("Terpanjang ${streak.longest} hari", Ink, Color.White)
            }
        }

        Column(Modifier.fillMaxWidth().silver().clickable(onClick = onRecap).padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Rekap bulananmu", color = Ink, fontWeight = FontWeight.Bold, fontSize = 17.sp, modifier = Modifier.weight(1f))
                Pill("Balik & gosok", Ink, Color.White, onClick = onRecap)
            }
            Canvas(Modifier.padding(top = 14.dp).fillMaxWidth().height(40.dp)) {
                var x = 0f
                var i = 0
                val widths = intArrayOf(3, 1, 5, 2)
                while (x < size.width) {
                    val w = widths[i % widths.size].dp.toPx()
                    drawRect(Ink, Offset(x, 0f), Size(w.coerceAtMost(size.width - x), size.height))
                    x += w + 2.dp.toPx()
                    i++
                }
            }
        }

        StreakTile(streak, onRecover)

        Row(
            Modifier.fillMaxWidth().clip(CircleShape).background(Color(0xFF050506)).padding(12.dp),
            horizontalArrangement = Arrangement.SpaceAround,
        ) {
            Dock(R.drawable.stats, "Statistik", true, onStats)
            Dock(R.drawable.person, "Developer", false, onDeveloper)
            Dock(R.drawable.info, "Versi dan tentang", updateAvailable, onVersion)
            Dock(R.drawable.settings, "Pengaturan", false, onSettings)
        }
        if (updateAvailable) Pill("Update tersedia", Color.White, Color.Black, Modifier.fillMaxWidth(), onVersion)
        // room for the mini player and the bottom bar
        Spacer(Modifier.height(170.dp))
    }
}

private fun Modifier.silver(): Modifier = clip(RoundedCornerShape(30.dp)).background(Silver)
    .border(1.5.dp, Color.White, RoundedCornerShape(30.dp))

@Composable
private fun Figure(value: String, unit: String) = Row(verticalAlignment = Alignment.Bottom) {
    Text(value, color = Ink, fontSize = 52.sp, lineHeight = 52.sp, fontWeight = FontWeight.ExtraBold)
    Text(unit, color = Ink, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 2.dp, bottom = 8.dp))
}

@Composable
private fun Pill(text: String, bg: Color, fg: Color, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null) {
    Text(
        text, color = fg, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center,
        modifier = modifier.clip(CircleShape).background(bg)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick).padding(vertical = 6.dp) else Modifier)
            .padding(horizontal = 14.dp, vertical = 8.dp),
    )
}

@Composable
private fun Dock(icon: Int, label: String, lit: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.size(52.dp).clip(CircleShape).background(if (lit) Color.White else Color(0xFF232327)).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(painterResource(icon), label, tint = if (lit) Color.Black else Color.White, modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun ChromeFlame() {
    val float by rememberInfiniteTransition(label = "flame").animateFloat(
        0f, 1f, infiniteRepeatable(tween(3000), RepeatMode.Reverse), label = "flame",
    )
    Canvas(
        Modifier.size(width = 96.dp, height = 112.dp).graphicsLayer {
            translationY = -8.dp.toPx() * float
            rotationZ = 3f * float
        },
    ) {
        val outer = PathParser().parsePathString("M13 0c1 7 9 9 9 17a10 10 0 01-20 0c0-4 2-7 5-9 0 3 1 5 3 5 3-3 1-8 3-13z").toPath()
        val inner = PathParser().parsePathString("M13 12c0 4 5 5 5 9.5a6 5.5 0 01-12 0c0-3 3-3 3-5 3 3 3-1 4-4.5z").toPath()
        val chrome = Brush.linearGradient(
            0f to Color.White, 0.3f to Color(0xFF3C3C42), 0.48f to Color(0xFFFAFAFA),
            0.68f to Color(0xFF111114), 1f to Color(0xFFDCDCE0), start = Offset.Zero, end = Offset(24f, 28f),
        )
        scale(size.width / 24f, size.height / 28f, pivot = Offset.Zero) {
            drawPath(outer, chrome)
            drawPath(inner, chrome)
            drawPath(inner, Color.White, style = androidx.compose.ui.graphics.drawscope.Stroke(0.5f))
        }
    }
}

@Composable
private fun StreakTile(info: StreakInfo, onRecover: () -> Unit) {
    val next = info.next
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(30.dp)).background(Color(0xFF17171A)).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("${info.current} hari", color = Color.White, fontSize = 40.sp, fontWeight = FontWeight.ExtraBold)
                Text(
                    when {
                        !info.listenedToday -> "Dengerin hari ini biar apinya nggak padam."
                        next != null -> "${info.daysToNext} hari lagi menuju api ${next.label}."
                        else -> "Api tertinggi. Kamu legenda."
                    },
                    color = Color(0xFFC4C4CA), fontSize = 13.sp,
                )
            }
            Canvas(Modifier.padding(start = 12.dp).size(80.dp)) {
                drawCircle(Brush.sweepGradient(listOf(Color.White, Color(0xFF44444A), Color(0xFFEEEEEE), Color(0xFF222226), Color.White)))
                for (ring in 1..3) drawCircle(Color(0x55000000), radius = size.minDimension * (0.18f + ring * 0.08f), style = androidx.compose.ui.graphics.drawscope.Stroke(1.dp.toPx()))
                drawCircle(Ink, radius = size.minDimension * 0.17f)
                drawCircle(Color(0xFFDDDDDD), radius = 3.dp.toPx())
            }
        }
        Box(Modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(Color(0xFF333338))) {
            Box(Modifier.fillMaxWidth(info.progress.coerceIn(0.03f, 1f)).fillMaxHeight().background(Color.White))
        }
        Text("Pemulihan minggu ini: ${info.chancesLeft}", color = Color(0xFFA6A6AC), fontSize = 12.sp)
        if (info.gray && info.chancesLeft > 0) Pill("Pulihkan streak", Color.White, Color.Black, Modifier.fillMaxWidth(), onRecover)
    }
}
