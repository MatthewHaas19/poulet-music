package com.maxrave.simpmusic.ui.screen.player.content

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.maxrave.common.Config.MAIN_PLAYER
import com.maxrave.domain.data.model.streams.YouTubeWatchEndpoint
import com.maxrave.domain.mediaservice.handler.RepeatState
import com.maxrave.domain.mediaservice.player.WAVEFORM_BARS_PER_SECOND
import com.maxrave.simpmusic.Platform
import com.maxrave.simpmusic.expect.ui.MediaPlayerViewWithSubtitle
import com.maxrave.simpmusic.expect.ui.toImageBitmap
import com.maxrave.simpmusic.extension.LeftToRight
import com.maxrave.simpmusic.extension.elapsedLabel
import com.maxrave.simpmusic.extension.getScreenSizeInfo
import com.maxrave.simpmusic.extension.isElementVisible
import com.maxrave.simpmusic.extension.lengthLabel
import com.maxrave.simpmusic.getPlatform
import com.maxrave.simpmusic.ui.component.rememberHolderPainter
import com.maxrave.simpmusic.ui.icon.CommentOutline
import com.maxrave.simpmusic.ui.icon.Fullscreen
import com.maxrave.simpmusic.ui.icon.Headphones
import com.maxrave.simpmusic.ui.icon.Info
import com.maxrave.simpmusic.ui.icon.MoreVert
import com.maxrave.simpmusic.ui.icon.PlaylistAdd
import com.maxrave.simpmusic.ui.icon.QueueMusic
import com.maxrave.simpmusic.ui.icon.SimpIcons
import com.maxrave.simpmusic.ui.screen.player.content.applemusic.AudioOutputSheetHost
import com.maxrave.simpmusic.ui.screen.player.content.nuit.NuitCoverButton
import com.maxrave.simpmusic.ui.screen.player.content.nuit.NuitMixButton
import com.maxrave.simpmusic.ui.screen.player.content.nuit.NuitTimes
import com.maxrave.simpmusic.ui.screen.player.content.nuit.NuitTitleRow
import com.maxrave.simpmusic.ui.screen.player.content.nuit.NuitTransport
import com.maxrave.simpmusic.ui.screen.player.content.nuit.NuitWaveform
import com.maxrave.simpmusic.ui.screen.player.content.nuit.nuitWaveform
import com.maxrave.simpmusic.ui.theme.typo
import com.maxrave.simpmusic.viewModel.SoundCloudPlayerViewModel
import com.maxrave.simpmusic.viewModel.UIEvent
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import simpmusic.composeapp.generated.resources.Res
import simpmusic.composeapp.generated.resources.audio_output
import simpmusic.composeapp.generated.resources.comments
import simpmusic.composeapp.generated.resources.more
import simpmusic.composeapp.generated.resources.nuit_close_to

// The room the controls take under the cover, until they have been measured.
private val INFO_GUESS = 400.dp
private val COVER_MIN = 200.dp

/**
 * Poulet Music's own player: the cover runs to the screen's edges, the seek bar is the song's outline,
 * and a mix of close songs is one tap away.
 *
 * A canvas (the looping video some songs have) is left out on purpose, the cover is the picture here.
 * Lyrics, artist and description are the Material style's cards, below the fold.
 */
@Composable
fun NowPlayingContentNuit(
    state: NowPlayingContentState,
    actions: NowPlayingContentActions,
    // Only its waveform: this style asks for no comments.
    viewModel: SoundCloudPlayerViewModel = koinViewModel(),
) {
    val colors = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val screenHeight = getScreenSizeInfo().hDP.dp
    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val videoId = state.videoId
    val showsVideo = state.screenData.isVideo && state.shouldShowVideo
    var showOutputSheet by rememberSaveable { mutableStateOf(false) }
    var infoHeightPx by remember { mutableIntStateOf(0) }

    LaunchedEffect(videoId) { if (!videoId.isNullOrBlank()) viewModel.loadWaveform(videoId) }

    BoxWithConstraints(Modifier.background(colors.background)) {
        val infoHeight = if (infoHeightPx > 0) with(density) { infoHeightPx.toDp() } else INFO_GUESS
        val coverHeight =
            if (showsVideo) {
                topInset + 64.dp + maxWidth / state.videoAspectRatio.coerceAtLeast(1f)
            } else {
                // The cover takes what the controls leave, and stays close to a square.
                minOf(maxWidth * 1.1f, screenHeight - infoHeight).coerceAtLeast(COVER_MIN)
            }
        Column(
            Modifier
                .verticalScroll(state.mainScrollState, enabled = state.isExpanded)
                .heightIn(min = screenHeight),
        ) {
            Box(Modifier.fillMaxWidth().height(coverHeight)) {
                CoverPager(state, actions, showsVideo)
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(top = topInset + 8.dp, start = 16.dp, end = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    NuitCoverButton(state.dismissIcon, contentDescription = null, onClick = actions.onDismiss)
                    NuitCoverButton(SimpIcons.MoreVert, contentDescription = stringResource(Res.string.more), onClick = actions.onShowMoreSheet)
                }
            }
            Column(
                Modifier
                    .onSizeChanged { infoHeightPx = it.height }
                    .padding(start = 24.dp, end = 24.dp, top = 22.dp, bottom = 12.dp),
            ) {
                NuitTitleRow(
                    title = state.screenData.nowPlayingTitle,
                    artist = state.screenData.artistName,
                    explicit = state.screenData.isExplicit,
                    liked = state.controllerState.isLiked,
                    onArtist = actions.onNavigateToArtist,
                    onLike = { actions.onUIEvent(UIEvent.ToggleLike) },
                )
                Spacer(Modifier.height(14.dp))
                SeekWaveform(state, actions, viewModel)
                NuitTimes(
                    elapsed = state.timelineState.elapsedLabel(state.sliderValue / 100f),
                    length = state.timelineState.lengthLabel(),
                ) {
                    CrossfadeLabel(
                        crossfading = state.timelineState.isCrossfading,
                        outgoingCover = state.outgoingCover,
                        incomingCover = state.incomingCover,
                        style = typo().bodyMedium,
                        light = state.crossfadeLight,
                    )
                }
                // On a computer the player bar stays on screen and already holds these.
                if (getPlatform() != Platform.Desktop) {
                    Spacer(Modifier.height(10.dp))
                    NuitTransport(
                        controls = state.controllerState,
                        loading = state.timelineState.loading,
                        onUIEvent = actions.onUIEvent,
                    )
                }
                if (!videoId.isNullOrBlank()) {
                    val mixName = stringResource(Res.string.nuit_close_to, state.screenData.nowPlayingTitle)
                    Spacer(Modifier.height(18.dp))
                    NuitMixButton(
                        onClick = {
                            viewModel.playFromEndpoint(YouTubeWatchEndpoint(videoId = videoId, playlistId = "RDAMVM$videoId"), mixName)
                        },
                    )
                }
                Spacer(Modifier.height(6.dp))
                Tools(state, actions, onOutput = { showOutputSheet = true })
            }
            ExpressiveBelowTheFold(state = state, actions = actions)
        }
        ExpressiveCollapsedToolbar(state = state, actions = actions)
    }

    if (showOutputSheet) {
        AudioOutputSheetHost(
            castState = state.castState,
            onDismiss = { showOutputSheet = false },
        )
    }
}

/** On its own, so that the song moving on redraws the bar and nothing beside it. */
@Composable
private fun SeekWaveform(
    state: NowPlayingContentState,
    actions: NowPlayingContentActions,
    viewModel: SoundCloudPlayerViewModel,
) {
    val waveform by viewModel.waveform.collectAsStateWithLifecycle()
    val bars = waveform?.takeIf { it.videoId == state.videoId }?.bars
    val expected = (state.timelineState.total / 1000f * WAVEFORM_BARS_PER_SECOND).toInt().coerceIn(0, 100_000)
    val levels = remember(bars, expected) { nuitWaveform(bars, expected) }
    LeftToRight {
        NuitWaveform(
            levels = levels,
            fraction = state.sliderHandover.shown(state.sliderValue / 100f),
            onSeek = actions.onSliderChange,
            onSeekFinished = actions.onSliderChangeFinished,
            modifier =
                Modifier.isElementVisible {
                    actions.onToolbarVisibilityChange(!it && state.isExpanded && state.mainScrollState.value > 0)
                },
        )
    }
}

/** The covers of the queue, side by side: swiping moves to the next song. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CoverPager(
    state: NowPlayingContentState,
    actions: NowPlayingContentActions,
    showsVideo: Boolean,
) = LeftToRight {
    HorizontalPager(
        state = state.artworkPagerState,
        modifier =
            Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(bottomStart = 44.dp, bottomEnd = 44.dp)),
        beyondViewportPageCount = 1,
        userScrollEnabled = state.controllerState.repeatState !is RepeatState.One && state.artworkQueue.isNotEmpty(),
        key = { index -> "artwork_${state.artworkQueue.getOrNull(index)?.videoId.orEmpty()}_$index" },
    ) { page ->
        if (page != state.currentOrderIndex) {
            val track = state.artworkQueue.getOrNull(page) ?: return@HorizontalPager
            CoverImage(url = track.thumbnails?.maxByOrNull { it.width * it.height }?.url, title = track.title)
            return@HorizontalPager
        }
        Box(Modifier.fillMaxSize()) {
            // maxresdefault.jpg is missing for plenty of videos, hqdefault.jpg never is.
            var url by remember(state.screenData.thumbnailURL) { mutableStateOf(state.screenData.thumbnailURL) }
            // Loaded under a video too: the shell takes the sheets' colours from it.
            CoverImage(
                url = url,
                title = state.screenData.nowPlayingTitle,
                actions = actions,
                onError = {
                    val fallback = url?.replace("maxresdefault", "hqdefault")
                    if (fallback != null && fallback != url) url = fallback
                },
            )
            if (showsVideo) {
                Box(Modifier.fillMaxSize().background(Color.Black)) {
                    Box(
                        Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .aspectRatio(state.videoAspectRatio.coerceAtLeast(1f)),
                    ) {
                        MediaPlayerViewWithSubtitle(
                            playerName = MAIN_PLAYER,
                            modifier = Modifier.align(Alignment.Center),
                            shouldShowSubtitle = true,
                            shouldPip = false,
                            shouldScaleDownSubtitle = true,
                            timelineState = state.timelineState,
                            lyricsData = state.screenData.lyricsData?.lyrics,
                            translatedLyricsData = state.screenData.lyricsData?.translatedLyrics?.first,
                            isInPipMode = state.isInPipMode,
                            mainTextStyle = typo().bodyLarge,
                            translatedTextStyle = typo().bodyMedium,
                        )
                    }
                    NuitCoverButton(
                        icon = SimpIcons.Fullscreen,
                        contentDescription = null,
                        modifier = Modifier.align(Alignment.BottomEnd).padding(end = 20.dp, bottom = 20.dp),
                        onClick = actions.onEnterFullscreenVideo,
                    )
                }
            }
        }
    }
}

@Composable
private fun CoverImage(
    url: String?,
    title: String,
    actions: NowPlayingContentActions? = null,
    onError: () -> Unit = {},
) {
    AsyncImage(
        model =
            ImageRequest
                .Builder(LocalPlatformContext.current)
                .data(url)
                .diskCachePolicy(CachePolicy.ENABLED)
                .diskCacheKey(url + "BIGGER")
                .crossfade(300)
                .build(),
        contentDescription = title,
        contentScale = ContentScale.Crop,
        placeholder = rememberHolderPainter(),
        error = rememberHolderPainter(),
        onSuccess = { actions?.onArtworkBitmap?.invoke(it.result.image.toImageBitmap()) },
        onError = { onError() },
        modifier = Modifier.fillMaxSize(),
    )
}

/** What one reaches for less often: output, playlist, queue, comments, details. */
@Composable
private fun Tools(
    state: NowPlayingContentState,
    actions: NowPlayingContentActions,
    onOutput: () -> Unit,
) = LeftToRight {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Tool(SimpIcons.Headphones, stringResource(Res.string.audio_output), active = state.castState.isRemote, onClick = onOutput)
        Tool(SimpIcons.PlaylistAdd, null, onClick = actions.onShowAddToPlaylist)
        Tool(SimpIcons.QueueMusic, null, onClick = actions.onShowQueue)
        Tool(SimpIcons.CommentOutline, stringResource(Res.string.comments), onClick = actions.onShowComments)
        Tool(SimpIcons.Info, null, onClick = actions.onShowInfo)
    }
}

@Composable
private fun Tool(
    icon: ImageVector,
    contentDescription: String?,
    active: Boolean = false,
    onClick: () -> Unit,
) {
    IconButton(onClick = onClick, modifier = Modifier.size(48.dp)) {
        Icon(
            icon,
            contentDescription = contentDescription,
            tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp),
        )
    }
}
