package com.maxrave.simpmusic.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.maxrave.simpmusic.ui.icon.Pause
import com.maxrave.simpmusic.ui.icon.PlayArrow
import com.maxrave.simpmusic.ui.icon.SimpIcons
import com.maxrave.simpmusic.ui.icon.SkipNext
import com.maxrave.simpmusic.ui.theme.scaledSp
import com.maxrave.simpmusic.ui.theme.typo
import kotlin.math.abs
import org.jetbrains.compose.resources.stringResource
import simpmusic.composeapp.generated.resources.Res
import simpmusic.composeapp.generated.resources.nuit_play

/**
 * The phone's mini player: a pink bar with the song on it. A tap opens the player, a swipe to the
 * side changes song, a swipe down closes it.
 */
@Composable
fun NuitMiniPlayer(
    title: String,
    artist: String,
    cover: String?,
    isPlaying: Boolean,
    loading: Boolean,
    progress: () -> Float,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onClose: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val next by rememberUpdatedState(onNext)
    val previous by rememberUpdatedState(onPrevious)
    val close by rememberUpdatedState(onClose)
    var dragged by remember { mutableStateOf(Offset.Zero) }
    Box(
        modifier
            .fillMaxWidth()
            .height(64.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(colors.primary)
            .drawBehind {
                // How far the song is. Inside the bar: on its edge, a dark line would look like the page.
                val line = 2.dp.toPx()
                val start = Offset(18.dp.toPx(), size.height - 4.dp.toPx())
                val width = size.width - 2 * start.x
                drawLine(colors.onPrimary.copy(alpha = 0.2f), start, start.copy(x = start.x + width), line, StrokeCap.Round)
                drawLine(colors.onPrimary, start, start.copy(x = start.x + width * progress().coerceIn(0f, 1f)), line, StrokeCap.Round)
            }.clickable(onClick = onClick)
            .pointerInput(Unit) {
                val far = 56.dp.toPx()
                detectDragGestures(
                    onDragStart = { dragged = Offset.Zero },
                    onDragEnd = {
                        when {
                            abs(dragged.x) >= abs(dragged.y) && dragged.x <= -far -> next()
                            abs(dragged.x) >= abs(dragged.y) && dragged.x >= far -> previous()
                            dragged.y >= far && dragged.y > abs(dragged.x) -> close()
                        }
                    },
                ) { change, amount ->
                    change.consume()
                    dragged += amount
                }
            },
    ) {
        Row(
            Modifier.fillMaxSize().padding(start = 8.dp, end = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AsyncImage(
                model = cover,
                contentDescription = null,
                placeholder = rememberHolderPainter(square = true),
                error = rememberHolderPainter(square = true),
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(46.dp).clip(RoundedCornerShape(14.dp)),
            )
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = typo().titleSmall.copy(fontSize = scaledSp(15)),
                    color = colors.onPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = artist,
                    style = typo().bodySmall.copy(fontSize = scaledSp(12)),
                    color = colors.onPrimary.copy(alpha = 0.8f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row(Modifier.fillMaxHeight(), verticalAlignment = Alignment.CenterVertically) {
                if (loading) {
                    Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(Modifier.size(22.dp), color = colors.onPrimary, strokeWidth = 3.dp)
                    }
                } else {
                    MiniButton(if (isPlaying) SimpIcons.Pause else SimpIcons.PlayArrow, colors.onPrimary, stringResource(Res.string.nuit_play), onPlayPause)
                }
                MiniButton(SimpIcons.SkipNext, colors.onPrimary, null, onNext)
            }
        }
    }
}

@Composable
private fun MiniButton(
    icon: ImageVector,
    tint: Color,
    contentDescription: String?,
    onClick: () -> Unit,
) {
    IconButton(onClick = onClick, modifier = Modifier.size(48.dp)) {
        Icon(icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(30.dp))
    }
}
