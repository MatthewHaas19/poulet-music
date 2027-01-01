package com.maxrave.simpmusic.ui.screen.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.maxrave.domain.data.model.browse.album.Track
import com.maxrave.domain.utils.connectArtists
import com.maxrave.domain.utils.toListName
import com.maxrave.domain.utils.toSongEntity
import com.maxrave.simpmusic.expect.ui.DesktopMiniPlayerClearance
import com.maxrave.simpmusic.expect.ui.VerticalScrollBar
import com.maxrave.simpmusic.extension.mouseDragScroll
import com.maxrave.simpmusic.ui.component.EndOfPage
import com.maxrave.simpmusic.ui.component.NowPlayingBottomSheet
import com.maxrave.simpmusic.ui.component.rememberHolderPainter
import com.maxrave.simpmusic.ui.icon.Add
import com.maxrave.simpmusic.ui.icon.ArrowForwardIos
import com.maxrave.simpmusic.ui.icon.MoreVert
import com.maxrave.simpmusic.ui.icon.PlayArrow
import com.maxrave.simpmusic.ui.icon.PlaylistAdd
import com.maxrave.simpmusic.ui.icon.Settings
import com.maxrave.simpmusic.ui.icon.SimpIcons
import com.maxrave.simpmusic.ui.navigation.destination.home.DiscoverDestination
import com.maxrave.simpmusic.ui.navigation.destination.home.HomeDestination
import com.maxrave.simpmusic.ui.navigation.destination.home.ImportDestination
import com.maxrave.simpmusic.ui.navigation.destination.home.SettingsDestination
import com.maxrave.simpmusic.ui.navigation.destination.list.LocalPlaylistDestination
import com.maxrave.simpmusic.ui.navigation.destination.list.PlaylistDestination
import com.maxrave.simpmusic.ui.theme.ArtworkShape
import com.maxrave.simpmusic.ui.theme.scaledSp
import com.maxrave.simpmusic.ui.theme.typo
import com.maxrave.simpmusic.viewModel.HomePlaylist
import com.maxrave.simpmusic.viewModel.PouletHomeState
import com.maxrave.simpmusic.viewModel.PouletHomeViewModel
import com.maxrave.simpmusic.viewModel.SharedViewModel
import com.maxrave.simpmusic.viewModel.SuggestionRow
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import simpmusic.composeapp.generated.resources.Res
import simpmusic.composeapp.generated.resources.liked_songs_count
import simpmusic.composeapp.generated.resources.more
import simpmusic.composeapp.generated.resources.nuit_because
import simpmusic.composeapp.generated.resources.nuit_close_to
import simpmusic.composeapp.generated.resources.nuit_discover
import simpmusic.composeapp.generated.resources.nuit_discover_description
import simpmusic.composeapp.generated.resources.nuit_empty_text
import simpmusic.composeapp.generated.resources.nuit_empty_title
import simpmusic.composeapp.generated.resources.nuit_import_playlist
import simpmusic.composeapp.generated.resources.nuit_most_played
import simpmusic.composeapp.generated.resources.nuit_play
import simpmusic.composeapp.generated.resources.nuit_play_named
import simpmusic.composeapp.generated.resources.nuit_save_as_playlist
import simpmusic.composeapp.generated.resources.nuit_your_playlists
import simpmusic.composeapp.generated.resources.settings

/** What Home can do. Apart from the screen, so the page can be drawn without a player or a database. */
class PouletHomeActions(
    val onImport: () -> Unit = {},
    val onSettings: () -> Unit = {},
    val onDiscover: () -> Unit = {},
    val onOpenPlaylist: (HomePlaylist) -> Unit = {},
    val onPlayPlaylist: (HomePlaylist) -> Unit = {},
    val onPlay: (tracks: List<Track>, first: Track, name: String) -> Unit = { _, _, _ -> },
    val onSave: (name: String, tracks: List<Track>) -> Unit = { _, _ -> },
    val onMore: (Track) -> Unit = {},
)

/** Poulet Music's Home: the listener's playlists, then songs close to what they play. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PouletHomeScreen(
    navController: NavController,
    onScrolling: (onTop: Boolean) -> Unit = {},
    viewModel: PouletHomeViewModel = koinViewModel(),
    sharedViewModel: SharedViewModel = koinInject(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val reloadDestination by sharedViewModel.reloadDestination.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    var sheetTrack by remember { mutableStateOf<Track?>(null) }

    // Entering Home again reads the library again: an import or a new playlist shows straight away.
    LaunchedEffect(Unit) { viewModel.refresh() }
    LaunchedEffect(listState) {
        snapshotFlow { listState.firstVisibleItemIndex <= 1 }.collect { onScrolling(it) }
    }
    // Tapping the Home tab while on Home: back to the top, or other suggestions once there.
    LaunchedEffect(reloadDestination) {
        if (reloadDestination == HomeDestination::class) {
            if (listState.firstVisibleItemIndex > 0) listState.animateScrollToItem(0) else viewModel.refresh(force = true)
            sharedViewModel.reloadDestinationDone()
        }
    }

    sheetTrack?.let { track ->
        NowPlayingBottomSheet(
            onDismiss = { sheetTrack = null },
            song = track.toSongEntity(),
            navController = navController,
        )
    }

    PullToRefreshBox(
        isRefreshing = false,
        onRefresh = { viewModel.refresh(force = true) },
    ) {
        PouletHomeContent(
            state = state,
            listState = listState,
            actions =
                remember(viewModel, navController) {
                    PouletHomeActions(
                        onImport = { navController.navigate(ImportDestination) },
                        onSettings = { navController.navigate(SettingsDestination) },
                        onDiscover = { navController.navigate(DiscoverDestination) },
                        onOpenPlaylist = { playlist ->
                            playlist.localId?.let { navController.navigate(LocalPlaylistDestination(it)) }
                                ?: playlist.youTubeId?.let { navController.navigate(PlaylistDestination(it)) }
                        },
                        onPlayPlaylist = viewModel::playPlaylist,
                        onPlay = viewModel::playRow,
                        onSave = viewModel::saveAsPlaylist,
                        onMore = { sheetTrack = it },
                    )
                },
        )
    }
}

@Composable
fun PouletHomeContent(
    state: PouletHomeState,
    actions: PouletHomeActions,
    listState: LazyListState = rememberLazyListState(),
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth >= 600.dp
        val side = if (wide) 32.dp else 20.dp
        val columns = if (maxWidth >= 840.dp) 2 else 1
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(28.dp),
        ) {
            item(key = "header") {
                HomeHeader(
                    actions = actions,
                    modifier =
                        Modifier
                            .windowInsetsPadding(WindowInsets.statusBars)
                            .padding(start = side, end = side - 8.dp, top = 16.dp),
                )
            }
            if (state.playlists.isEmpty() && !state.loading) {
                item(key = "empty") { EmptyLibrary(actions.onImport, Modifier.padding(horizontal = side)) }
            } else if (wide) {
                item(key = "playlists") {
                    Column(
                        Modifier.padding(horizontal = side),
                        verticalArrangement = Arrangement.spacedBy(20.dp),
                    ) {
                        state.playlists.chunked(columns).forEach { line ->
                            Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                                line.forEach { playlist -> WidePlaylistCard(playlist, actions, Modifier.weight(1f)) }
                                repeat(columns - line.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }
                }
            } else {
                item(key = "playlists") {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = side),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        items(state.playlists) { playlist -> BigPlaylistCard(playlist, actions) }
                    }
                }
            }
            items(state.suggestions, key = { "suggestions_${it.artist}" }) { row ->
                val title = row.title()
                TrackSection(
                    title = title,
                    tracks = row.tracks,
                    wide = wide,
                    side = side,
                    actions = actions,
                    onSave = { actions.onSave(title, row.tracks) },
                )
            }
            if (state.loadingSuggestions && state.suggestions.isEmpty()) {
                item(key = "loading") {
                    Box(Modifier.fillMaxWidth().height(160.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                }
            }
            if (state.mostPlayed.isNotEmpty()) {
                item(key = "most_played") {
                    TrackSection(
                        title = stringResource(Res.string.nuit_most_played),
                        tracks = state.mostPlayed,
                        wide = wide,
                        side = side,
                        actions = actions,
                        onSave = null,
                    )
                }
            }
            item(key = "discover") { DiscoverCard(actions.onDiscover, Modifier.padding(horizontal = side)) }
            item(key = "end") { EndOfPage() }
        }
        VerticalScrollBar(scrollState = listState, modifier = Modifier.padding(bottom = DesktopMiniPlayerClearance))
    }
}

@Composable
internal fun SuggestionRow.title(): String = stringResource(if (closeTo) Res.string.nuit_close_to else Res.string.nuit_because, artist)

@Composable
private fun HomeHeader(
    actions: PouletHomeActions,
    modifier: Modifier = Modifier,
) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = stringResource(Res.string.nuit_your_playlists),
            style = typo().titleLarge.copy(fontSize = scaledSp(28)),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = actions.onSettings, modifier = Modifier.size(48.dp)) {
            Icon(
                SimpIcons.Settings,
                contentDescription = stringResource(Res.string.settings),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Box(
            modifier =
                Modifier
                    .padding(horizontal = 4.dp)
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .clickable(onClick = actions.onImport),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                SimpIcons.Add,
                contentDescription = stringResource(Res.string.nuit_import_playlist),
                tint = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun Cover(
    url: String?,
    modifier: Modifier,
) {
    AsyncImage(
        model =
            ImageRequest
                .Builder(LocalPlatformContext.current)
                .data(url)
                .crossfade(300)
                .build(),
        contentDescription = null,
        placeholder = rememberHolderPainter(square = true),
        error = rememberHolderPainter(square = true),
        contentScale = ContentScale.Crop,
        modifier = modifier,
    )
}

@Composable
private fun HomePlaylist.subtitle(): String = songs?.let { pluralStringResource(Res.plurals.liked_songs_count, it, it) } ?: author.orEmpty()

/** The phone's playlist card: the cover first, its play button on it, the name under it. */
@Composable
private fun BigPlaylistCard(
    playlist: HomePlaylist,
    actions: PouletHomeActions,
) {
    Column(Modifier.width(268.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(
            Modifier
                .size(268.dp)
                .clip(RoundedCornerShape(32.dp))
                .clickable { actions.onOpenPlaylist(playlist) },
        ) {
            Cover(playlist.cover, Modifier.fillMaxSize())
            Box(
                modifier =
                    Modifier
                        .align(Alignment.BottomEnd)
                        .padding(14.dp)
                        .size(58.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.background)
                        .clickable { actions.onPlayPlaylist(playlist) },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    SimpIcons.PlayArrow,
                    contentDescription = stringResource(Res.string.nuit_play_named, playlist.title),
                    tint = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.size(30.dp),
                )
            }
        }
        Column {
            Text(
                text = playlist.title,
                style = typo().titleLarge.copy(fontSize = scaledSp(22)),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(text = playlist.subtitle(), style = typo().bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** The PC's playlist card: a raised panel, the cover on the left, the play button spelled out. */
@Composable
private fun WidePlaylistCard(
    playlist: HomePlaylist,
    actions: PouletHomeActions,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier =
            modifier
                .clip(RoundedCornerShape(32.dp))
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .clickable { actions.onOpenPlaylist(playlist) }
                .padding(18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Cover(playlist.cover, Modifier.size(152.dp).clip(RoundedCornerShape(22.dp)))
        Column(Modifier.weight(1f)) {
            Text(
                text = playlist.title,
                style = typo().titleLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(text = playlist.subtitle(), style = typo().bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(14.dp))
            Row(
                modifier =
                    Modifier
                        .height(44.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(MaterialTheme.colorScheme.onBackground)
                        .clickable { actions.onPlayPlaylist(playlist) }
                        .padding(start = 14.dp, end = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(SimpIcons.PlayArrow, contentDescription = null, tint = MaterialTheme.colorScheme.background)
                Text(
                    text = stringResource(Res.string.nuit_play),
                    style = typo().labelSmall,
                    color = MaterialTheme.colorScheme.background,
                )
            }
        }
    }
}

/** A titled group of songs: a list on a phone, a row of covers where there is room. */
@Composable
private fun TrackSection(
    title: String,
    tracks: List<Track>,
    wide: Boolean,
    side: Dp,
    actions: PouletHomeActions,
    onSave: (() -> Unit)?,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            Modifier.fillMaxWidth().padding(start = side, end = side - 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                style = typo().titleMedium.copy(fontSize = scaledSp(19)),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (onSave != null) {
                IconButton(onClick = onSave) {
                    Icon(
                        SimpIcons.PlaylistAdd,
                        contentDescription = stringResource(Res.string.nuit_save_as_playlist),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            IconButton(onClick = { actions.onPlay(tracks, tracks.first(), title) }) {
                Icon(
                    SimpIcons.PlayArrow,
                    contentDescription = stringResource(Res.string.nuit_play_named, title),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
        if (wide) {
            val rowState = rememberLazyListState()
            LazyRow(
                state = rowState,
                contentPadding = PaddingValues(horizontal = side),
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                modifier = Modifier.mouseDragScroll(rowState),
            ) {
                items(tracks) { track -> TrackTile(track, onPlay = { actions.onPlay(tracks, track, title) }, onMore = { actions.onMore(track) }) }
            }
        } else {
            Column(Modifier.padding(start = side, end = side - 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                tracks.take(PHONE_ROWS).forEach { track ->
                    TrackLine(track, onPlay = { actions.onPlay(tracks, track, title) }, onMore = { actions.onMore(track) })
                }
            }
        }
    }
}

private fun Track.artistLine(): String = artists.toListName().connectArtists()

private fun Track.cover(): String? = thumbnails?.lastOrNull()?.url

@Composable
private fun TrackTile(
    track: Track,
    onPlay: () -> Unit,
    onMore: () -> Unit,
) {
    Column(
        Modifier
            .width(148.dp)
            .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp, bottomStart = 8.dp, bottomEnd = 8.dp))
            .combinedClickable(onClick = onPlay, onLongClick = onMore),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Cover(track.cover(), Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(22.dp)))
        Column {
            Text(text = track.title, style = typo().titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(text = track.artistLine(), style = typo().bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun TrackLine(
    track: Track,
    onPlay: () -> Unit,
    onMore: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(ArtworkShape)
            .combinedClickable(onClick = onPlay, onLongClick = onMore),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Cover(track.cover(), Modifier.size(52.dp).clip(ArtworkShape))
        Column(Modifier.weight(1f)) {
            Text(
                text = track.title,
                style = typo().titleSmall.copy(fontSize = scaledSp(15)),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(text = track.artistLine(), style = typo().bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        IconButton(onClick = onMore) {
            Icon(SimpIcons.MoreVert, contentDescription = stringResource(Res.string.more), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun EmptyLibrary(
    onImport: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(32.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(text = stringResource(Res.string.nuit_empty_title), style = typo().titleLarge)
        Text(text = stringResource(Res.string.nuit_empty_text), style = typo().bodyMedium)
        Spacer(Modifier.height(8.dp))
        Button(onClick = onImport, shape = RoundedCornerShape(20.dp), modifier = Modifier.height(52.dp)) {
            Text(
                text = stringResource(Res.string.nuit_import_playlist),
                style = typo().labelSmall,
                color = MaterialTheme.colorScheme.onPrimary,
            )
        }
    }
}

/** The way to YouTube Music's own feed, which used to be the whole of Home. */
@Composable
private fun DiscoverCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(text = stringResource(Res.string.nuit_discover), style = typo().titleSmall.copy(fontSize = scaledSp(15)))
            Text(text = stringResource(Res.string.nuit_discover_description), style = typo().bodyMedium)
        }
        Icon(
            SimpIcons.ArrowForwardIos,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
        )
    }
}

private const val PHONE_ROWS = 5
