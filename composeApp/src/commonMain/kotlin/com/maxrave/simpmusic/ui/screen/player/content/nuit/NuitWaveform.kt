package com.maxrave.simpmusic.ui.screen.player.content.nuit

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import simpmusic.composeapp.generated.resources.Res
import simpmusic.composeapp.generated.resources.nuit_waveform

internal const val NUIT_WAVEFORM_BARS = 48

/** What a bar shows while its part of the song has not been measured. */
internal const val NUIT_WAITING_LEVEL = 0.22f

/**
 * A track's loudness outline brought down to [count] bars, each 0..1.
 *
 * [bars] may be the start of an outline still being measured: [expected] is how many it will have, so
 * that what is known is drawn in its own place rather than stretched over the whole song.
 */
internal fun nuitWaveform(
    bars: FloatArray?,
    expected: Int,
    count: Int = NUIT_WAVEFORM_BARS,
): FloatArray {
    val known = bars ?: floatArrayOf()
    val size = maxOf(known.size, expected)
    val means =
        FloatArray(count) { index ->
            val from = index * size / count
            val to = maxOf(from + 1, (index + 1) * size / count).coerceAtMost(known.size)
            var sum = 0f
            for (i in from until to) sum += known[i]
            if (to > from) sum / (to - from) else 0f
        }
    val loudest = means.max()
    return FloatArray(count) { index ->
        val level = if (loudest > 0f) means[index] / loudest else 0f
        // Squared: songs are mastered loud, and their plain averages make an almost even comb.
        if (level > 0f) NUIT_WAITING_LEVEL + (1f - NUIT_WAITING_LEVEL) * level * level else NUIT_WAITING_LEVEL
    }
}

/**
 * The seek bar of the Nuit player: the song's own outline, pink up to where it has played.
 *
 * @param fraction where the song is, 0..1.
 * @param onSeek called with 0..100 while the finger moves, [onSeekFinished] once it lets go.
 */
@Composable
internal fun NuitWaveform(
    levels: FloatArray,
    fraction: Float,
    onSeek: (Float) -> Unit,
    onSeekFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val played = MaterialTheme.colorScheme.primary
    val rest = MaterialTheme.colorScheme.outlineVariant
    val seek by rememberUpdatedState(onSeek)
    val finished by rememberUpdatedState(onSeekFinished)
    val label = stringResource(Res.string.nuit_waveform)
    Canvas(
        modifier
            .fillMaxWidth()
            .height(72.dp)
            .semantics {
                contentDescription = label
                progressBarRangeInfo = ProgressBarRangeInfo(fraction.coerceIn(0f, 1f), 0f..1f)
                setProgress { target ->
                    seek(target.coerceIn(0f, 1f) * 100f)
                    finished()
                    true
                }
            }.pointerInput(Unit) {
                detectTapGestures { offset ->
                    seek((offset.x / size.width).coerceIn(0f, 1f) * 100f)
                    finished()
                }
            }.pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { offset -> seek((offset.x / size.width).coerceIn(0f, 1f) * 100f) },
                    onDragEnd = { finished() },
                    onDragCancel = { finished() },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        seek((change.position.x / size.width).coerceIn(0f, 1f) * 100f)
                    },
                )
            },
    ) {
        drawBars(levels, rest)
        clipRect(right = size.width * fraction.coerceIn(0f, 1f)) { drawBars(levels, played) }
    }
}

private fun DrawScope.drawBars(
    levels: FloatArray,
    color: Color,
) {
    val step = size.width / levels.size
    val width = step * 0.6f
    levels.forEachIndexed { index, level ->
        val height = size.height * level
        drawRoundRect(
            color = color,
            topLeft = Offset(index * step + (step - width) / 2, (size.height - height) / 2),
            size = Size(width, height),
            cornerRadius = CornerRadius(width / 2),
        )
    }
}
