package com.maxrave.simpmusic.ui.screen.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import com.maxrave.domain.data.model.browse.album.Track
import com.maxrave.domain.data.model.importdata.ImportResult
import com.maxrave.domain.repository.ImportProgress
import com.maxrave.domain.utils.connectArtists
import com.maxrave.domain.utils.toListName
import com.maxrave.simpmusic.ui.component.EndOfPage
import com.maxrave.simpmusic.ui.component.rememberHolderPainter
import com.maxrave.simpmusic.ui.icon.CheckCircle
import com.maxrave.simpmusic.ui.icon.SimpIcons
import com.maxrave.simpmusic.ui.navigation.destination.home.ImportDestination
import com.maxrave.simpmusic.ui.navigation.destination.list.LocalPlaylistDestination
import com.maxrave.simpmusic.ui.theme.ArtworkShape
import com.maxrave.simpmusic.ui.theme.scaledSp
import com.maxrave.simpmusic.ui.theme.typo
import com.maxrave.simpmusic.viewModel.ImportViewModel
import com.maxrave.simpmusic.viewModel.MissingSongSearch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import simpmusic.composeapp.generated.resources.Res
import simpmusic.composeapp.generated.resources.import_link_label
import simpmusic.composeapp.generated.resources.import_progress_matching
import simpmusic.composeapp.generated.resources.import_progress_songs
import simpmusic.composeapp.generated.resources.import_result_cut
import simpmusic.composeapp.generated.resources.no_results_found
import simpmusic.composeapp.generated.resources.nuit_import_another
import simpmusic.composeapp.generated.resources.nuit_import_choose
import simpmusic.composeapp.generated.resources.nuit_import_create
import simpmusic.composeapp.generated.resources.nuit_import_done
import simpmusic.composeapp.generated.resources.nuit_import_found
import simpmusic.composeapp.generated.resources.nuit_import_hint
import simpmusic.composeapp.generated.resources.nuit_import_missing
import simpmusic.composeapp.generated.resources.nuit_import_playlist
import simpmusic.composeapp.generated.resources.nuit_import_reading
import simpmusic.composeapp.generated.resources.nuit_import_see
import simpmusic.composeapp.generated.resources.nuit_paste

/** What the Import page can do. Apart from the page, so it can be drawn without a repository. */
class ImportActions(
    val onImport: (link: String) -> Unit = {},
    val onSearchMissing: (song: String) -> Unit = {},
    val onCloseMissing: () -> Unit = {},
    val onChoose: (song: String, track: Track) -> Unit = { _, _ -> },
    val onOpenPlaylist: (id: Long) -> Unit = {},
    val onAnother: () -> Unit = {},
)

/** Paste a link, get a playlist. */
@Composable
fun ImportScreen(
    innerPadding: PaddingValues,
    navController: NavController,
    viewModel: ImportViewModel = koinViewModel(),
) {
    val progress by viewModel.importState.collectAsStateWithLifecycle()
    val search by viewModel.missingSearch.collectAsStateWithLifecycle()
    val chosen by viewModel.chosen.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize().padding(top = innerPadding.calculateTopPadding())) {
        SettingTopBar(
            onBack = { navController.navigateUp() },
            title = stringResource(Res.string.nuit_import_playlist),
            windowInsets = WindowInsets(0),
        )
        ImportContent(
            progress = progress,
            search = search,
            chosen = chosen,
            actions =
                ImportActions(
                    onImport = viewModel::importLink,
                    onSearchMissing = viewModel::searchMissing,
                    onCloseMissing = viewModel::closeMissing,
                    onChoose = viewModel::chooseMissing,
                    onOpenPlaylist = { id ->
                        // Back from the playlist goes Home, not to a finished import.
                        navController.navigate(LocalPlaylistDestination(id)) {
                            popUpTo<ImportDestination> { inclusive = true }
                        }
                    },
                    onAnother = viewModel::dismiss,
                ),
        )
    }
}

@Composable
fun ImportContent(
    progress: ImportProgress?,
    search: MissingSongSearch?,
    chosen: Set<String>,
    actions: ImportActions,
) {
    var link by rememberSaveable { mutableStateOf("") }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item(key = "form") {
            Column(
                Modifier.widthIn(max = 620.dp).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                if (progress is ImportProgress.Success) {
                    ImportDone(progress.result, search, chosen, actions) {
                        link = ""
                        actions.onAnother()
                    }
                } else {
                    LinkForm(
                        link = link,
                        onLinkChange = { link = it },
                        progress = progress,
                        onImport = { actions.onImport(link) },
                    )
                }
            }
        }
        item(key = "end") { EndOfPage(withoutCredit = true) }
    }
}

@Composable
private fun ColumnScope.LinkForm(
    link: String,
    onLinkChange: (String) -> Unit,
    progress: ImportProgress?,
    onImport: () -> Unit,
) {
    val running = progress != null && progress !is ImportProgress.Error
    val ready = link.isNotBlank() && !running
    val clipboard = LocalClipboardManager.current
    Text(text = stringResource(Res.string.nuit_import_hint), style = typo().bodyMedium)
    OutlinedTextField(
        value = link,
        onValueChange = onLinkChange,
        label = { Text(stringResource(Res.string.import_link_label)) },
        singleLine = true,
        enabled = !running,
        isError = progress is ImportProgress.Error,
        supportingText = (progress as? ImportProgress.Error)?.let { error -> { Text(error.message, color = MaterialTheme.colorScheme.error) } },
        trailingIcon =
            if (link.isEmpty() && !running) {
                {
                    TextButton(onClick = { clipboard.getText()?.text?.trim()?.let(onLinkChange) }, modifier = Modifier.padding(end = 8.dp)) {
                        Text(stringResource(Res.string.nuit_paste), color = MaterialTheme.colorScheme.primary)
                    }
                }
            } else {
                null
            },
        shape = RoundedCornerShape(20.dp),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Go),
        keyboardActions = KeyboardActions(onGo = { if (ready) onImport() }),
        modifier = Modifier.fillMaxWidth(),
    )
    when (progress) {
        is ImportProgress.Preparing -> Running(stringResource(Res.string.nuit_import_reading), null)

        is ImportProgress.Matching ->
            Running(
                stringResource(Res.string.import_progress_matching, progress.processed, progress.total),
                progress.processed.toFloat() / progress.total.coerceAtLeast(1),
            )

        is ImportProgress.Importing ->
            Running(
                stringResource(Res.string.import_progress_songs, progress.processed, progress.total),
                progress.processed.toFloat() / progress.total.coerceAtLeast(1),
            )

        else -> PinkButton(stringResource(Res.string.nuit_import_create), enabled = ready, onClick = onImport)
    }
}

@Composable
private fun Running(
    text: String,
    fraction: Float?,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(vertical = 8.dp)) {
        Text(text = text, style = typo().titleSmall)
        if (fraction == null) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        } else {
            LinearProgressIndicator(progress = { fraction }, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun ImportDone(
    result: ImportResult,
    search: MissingSongSearch?,
    chosen: Set<String>,
    actions: ImportActions,
    onAnother: () -> Unit,
) {
    val missing = result.missing.filter { it !in chosen }
    val total = result.songsImported + result.notFound
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Icon(
            SimpIcons.CheckCircle,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.tertiary,
            modifier = Modifier.size(36.dp),
        )
        Column {
            Text(text = stringResource(Res.string.nuit_import_done), style = typo().titleLarge)
            Text(
                text = stringResource(Res.string.nuit_import_found, result.songsImported + chosen.size, total),
                style = typo().bodyMedium,
            )
        }
    }
    if (result.cutAt > 0) {
        Text(text = stringResource(Res.string.import_result_cut, result.cutAt), style = typo().bodyMedium)
    }
    if (missing.isNotEmpty()) {
        Text(
            text = stringResource(Res.string.nuit_import_missing),
            style = typo().titleMedium,
            modifier = Modifier.padding(top = 8.dp),
        )
        missing.forEach { song ->
            MissingSong(song, search?.takeIf { it.song == song }, actions)
        }
    }
    result.playlistIds.firstOrNull()?.let { id ->
        PinkButton(stringResource(Res.string.nuit_import_see)) { actions.onOpenPlaylist(id) }
    }
    TextButton(onClick = onAnother, modifier = Modifier.fillMaxWidth().height(48.dp)) {
        Text(text = stringResource(Res.string.nuit_import_another), color = MaterialTheme.colorScheme.primary)
    }
}

/** A song that was not found, and once asked for, what YouTube Music has that comes near it. */
@Composable
private fun MissingSong(
    song: String,
    search: MissingSongSearch?,
    actions: ImportActions,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = song,
                style = typo().titleSmall.copy(fontSize = scaledSp(14)),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Button(onClick = { if (search == null) actions.onSearchMissing(song) else actions.onCloseMissing() }) {
                Text(stringResource(Res.string.nuit_import_choose), color = MaterialTheme.colorScheme.onPrimary)
            }
        }
        if (search == null) return@Column
        val results = search.results
        when {
            results == null ->
                Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }

            results.isEmpty() ->
                Text(
                    text = stringResource(Res.string.no_results_found),
                    style = typo().bodyMedium,
                    modifier = Modifier.padding(vertical = 8.dp),
                )

            else -> results.forEach { track -> Candidate(track) { actions.onChoose(song, track) } }
        }
    }
}

@Composable
private fun Candidate(
    track: Track,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(ArtworkShape)
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        AsyncImage(
            model = track.thumbnails?.lastOrNull()?.url,
            contentDescription = null,
            placeholder = rememberHolderPainter(square = true),
            error = rememberHolderPainter(square = true),
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(44.dp).clip(ArtworkShape),
        )
        Column(Modifier.weight(1f)) {
            Text(text = track.title, style = typo().titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                text = listOfNotNull(track.artists.toListName().connectArtists(), track.duration).joinToString(" · "),
                style = typo().bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun PinkButton(
    text: String,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth().height(58.dp),
    ) {
        Text(
            text = text,
            style = typo().titleSmall.copy(fontSize = scaledSp(16)),
            color = if (enabled) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
