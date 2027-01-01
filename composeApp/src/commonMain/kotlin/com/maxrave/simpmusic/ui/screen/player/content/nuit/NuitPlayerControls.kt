package com.maxrave.simpmusic.ui.screen.player.content.nuit

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.MarqueeAnimationMode
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.maxrave.domain.mediaservice.handler.ControlState
import com.maxrave.domain.mediaservice.handler.RepeatState
import com.maxrave.simpmusic.extension.LeftToRight
import com.maxrave.simpmusic.extension.titleMarquee
import com.maxrave.simpmusic.ui.component.ExplicitBadge
import com.maxrave.simpmusic.ui.component.heartBurst
import com.maxrave.simpmusic.ui.component.rememberHeartBurstState
import com.maxrave.simpmusic.ui.icon.Favorite
import com.maxrave.simpmusic.ui.icon.FavoriteBorder
import com.maxrave.simpmusic.ui.icon.Pause
import com.maxrave.simpmusic.ui.icon.PlayArrow
import com.maxrave.simpmusic.ui.icon.Repeat
import com.maxrave.simpmusic.ui.icon.RepeatOne
import com.maxrave.simpmusic.ui.icon.Shuffle
import com.maxrave.simpmusic.ui.icon.SimpIcons
import com.maxrave.simpmusic.ui.icon.SkipNext
import com.maxrave.simpmusic.ui.icon.SkipPrevious
import com.maxrave.simpmusic.ui.icon.TipsAndUpdates
import com.maxrave.simpmusic.ui.theme.scaledSp
import com.maxrave.simpmusic.ui.theme.typo
import com.maxrave.simpmusic.viewModel.UIEvent
import org.jetbrains.compose.resources.stringResource
import simpmusic.composeapp.generated.resources.Res
import simpmusic.composeapp.generated.resources.favorite
import simpmusic.composeapp.generated.resources.nuit_mix
import simpmusic.composeapp.generated.resources.nuit_play

/** Title, artist and the heart. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun NuitTitleRow(
    title: String,
    artist: String,
    explicit: Boolean,
    liked: Boolean,
    onArtist: () -> Unit,
    onLike: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = typo().titleLarge.copy(fontSize = scaledSp(30)),
                maxLines = 1,
                modifier =
                    Modifier
                        .titleMarquee(iterations = Int.MAX_VALUE, animationMode = MarqueeAnimationMode.Immediately)
                        .focusable(),
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (explicit) ExplicitBadge(Modifier.size(18.dp))
                Text(
                    text = artist,
                    style = typo().bodyLarge.copy(fontSize = scaledSp(16), color = MaterialTheme.colorScheme.onSurfaceVariant),
                    maxLines = 1,
                    modifier =
                        Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(onClick = onArtist)
                            .titleMarquee(iterations = Int.MAX_VALUE, animationMode = MarqueeAnimationMode.Immediately),
                )
            }
        }
        val burst = rememberHeartBurstState()
        IconButton(
            onClick = {
                // On the tap that likes, never on the state: a liked song coming up is no new like.
                if (!liked) burst.fire()
                onLike()
            },
            modifier = Modifier.size(52.dp).heartBurst(burst),
        ) {
            Icon(
                imageVector = if (liked) SimpIcons.Favorite else SimpIcons.FavoriteBorder,
                contentDescription = stringResource(Res.string.favorite),
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(30.dp),
            )
        }
    }
}

/** Elapsed and total time under the waveform, with room for a word between them. */
@Composable
internal fun NuitTimes(
    elapsed: String,
    length: String,
    modifier: Modifier = Modifier,
    between: @Composable () -> Unit = {},
) = LeftToRight {
    Row(modifier.fillMaxWidth()) {
        Text(text = elapsed, style = typo().bodyMedium, modifier = Modifier.weight(1f))
        between()
        Text(text = length, style = typo().bodyMedium, textAlign = TextAlign.Right, modifier = Modifier.weight(1f))
    }
}

/** Shuffle, previous, the big pink play button, next, repeat. */
@Composable
internal fun NuitTransport(
    controls: ControlState,
    loading: Boolean,
    onUIEvent: (UIEvent) -> Unit,
    modifier: Modifier = Modifier,
) = LeftToRight {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        TransportButton(SimpIcons.Shuffle, active = controls.isShuffle, small = true) { onUIEvent(UIEvent.Shuffle) }
        TransportButton(SimpIcons.SkipPrevious, enabled = controls.isPreviousAvailable) { onUIEvent(UIEvent.Previous) }
        Box(
            modifier =
                Modifier
                    .size(76.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(colors.primary)
                    .clickable(enabled = !loading) { onUIEvent(UIEvent.PlayPause) },
            contentAlignment = Alignment.Center,
        ) {
            if (loading) {
                CircularProgressIndicator(Modifier.size(28.dp), color = colors.onPrimary, strokeWidth = 3.dp)
            } else {
                Icon(
                    imageVector = if (controls.isPlaying) SimpIcons.Pause else SimpIcons.PlayArrow,
                    contentDescription = stringResource(Res.string.nuit_play),
                    tint = colors.onPrimary,
                    modifier = Modifier.size(40.dp),
                )
            }
        }
        TransportButton(SimpIcons.SkipNext, enabled = controls.isNextAvailable) { onUIEvent(UIEvent.Next) }
        TransportButton(
            icon = if (controls.repeatState is RepeatState.One) SimpIcons.RepeatOne else SimpIcons.Repeat,
            active = controls.repeatState !is RepeatState.None,
            small = true,
        ) { onUIEvent(UIEvent.Repeat) }
    }
}

@Composable
private fun TransportButton(
    icon: ImageVector,
    enabled: Boolean = true,
    active: Boolean = false,
    small: Boolean = false,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val tint =
        when {
            active -> colors.primary
            small -> colors.onSurfaceVariant
            else -> colors.onBackground
        }
    IconButton(onClick = onClick, enabled = enabled, modifier = Modifier.size(if (small) 48.dp else 56.dp)) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (enabled) tint else tint.copy(alpha = 0.35f),
            modifier = Modifier.size(if (small) 24.dp else 38.dp),
        )
    }
}

/** Starts a queue of songs close to the one playing. */
@Composable
internal fun NuitMixButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier
            .fillMaxWidth()
            .height(54.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
    ) {
        Icon(SimpIcons.TipsAndUpdates, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
        Text(
            text = stringResource(Res.string.nuit_mix),
            style = typo().titleSmall.copy(fontSize = scaledSp(15)),
            maxLines = 1,
        )
    }
}

/** A round button that sits on the cover, dark so it reads over any picture. */
@Composable
internal fun NuitCoverButton(
    icon: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Box(
        modifier =
            modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.background.copy(alpha = 0.72f))
                .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = contentDescription, tint = MaterialTheme.colorScheme.onBackground)
    }
}
