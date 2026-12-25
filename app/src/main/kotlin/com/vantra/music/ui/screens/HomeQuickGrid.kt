package com.vantra.music.ui.screens

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.vantra.music.db.entities.Song
import com.vantra.music.ui.component.glassEdge
import com.vantra.music.ui.component.pressBounce

/** Spotify-style shortcuts: two columns of recent songs, one tap to play. */
@Composable
internal fun HomeQuickGrid(songs: List<Song>, currentId: String?, onPlay: (Song) -> Unit) {
    Column(
        Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        songs.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pair.forEach { song ->
                    val source = remember(song.id) { MutableInteractionSource() }
                    val shape = RoundedCornerShape(10.dp)
                    Row(
                        Modifier
                            .weight(1f)
                            .height(56.dp)
                            .pressBounce(source, 0.95f)
                            .clip(shape)
                            .background(Color.White.copy(alpha = 0.08f))
                            .glassEdge(shape)
                            .clickable(source, LocalIndication.current) { onPlay(song) },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AsyncImage(
                            model = song.song.thumbnailUrl,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(56.dp),
                        )
                        Text(
                            song.song.title,
                            color = if (song.id == currentId) MaterialTheme.colorScheme.primary else Color.White,
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp),
                        )
                    }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}
