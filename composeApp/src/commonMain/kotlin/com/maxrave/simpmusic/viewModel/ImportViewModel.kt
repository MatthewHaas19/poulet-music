package com.maxrave.simpmusic.viewModel

import androidx.lifecycle.viewModelScope
import com.eygraber.uri.Uri
import com.maxrave.domain.data.model.browse.album.Track
import com.maxrave.domain.repository.ImportProgress
import com.maxrave.domain.repository.ImportRepository
import com.maxrave.domain.repository.LocalPlaylistRepository
import com.maxrave.domain.repository.SearchRepository
import com.maxrave.domain.utils.LocalResource
import com.maxrave.domain.utils.toSongEntity
import com.maxrave.domain.utils.toTrack
import com.maxrave.logger.LogLevel
import com.maxrave.simpmusic.viewModel.base.BaseViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import simpmusic.composeapp.generated.resources.Res
import simpmusic.composeapp.generated.resources.error
import simpmusic.composeapp.generated.resources.import_invalid_file
import simpmusic.composeapp.generated.resources.import_invalid_link

/** A song the import could not find, being looked for by hand. [results] is null while searching. */
data class MissingSongSearch(
    val song: String,
    val results: List<Track>? = null,
)

/**
 * Drives an import of a file produced by the SimpMusic web converter.
 *
 * The picked file is read here rather than in the repository because only the app module knows
 * what a picked file is: a content Uri on Android, a plain path on Desktop. [readPickedFile] opens
 * either, the same way restoreNative opens a backup.
 */
class ImportViewModel(
    private val importRepository: ImportRepository,
    private val searchRepository: SearchRepository,
    private val localPlaylistRepository: LocalPlaylistRepository,
) : BaseViewModel() {
    private val _importState: MutableStateFlow<ImportProgress?> = MutableStateFlow(null)

    /** `null` while idle; otherwise the latest step of the running or finished import. */
    val importState: StateFlow<ImportProgress?> = _importState.asStateFlow()

    private val _missingSearch: MutableStateFlow<MissingSongSearch?> = MutableStateFlow(null)
    val missingSearch: StateFlow<MissingSongSearch?> = _missingSearch.asStateFlow()

    private val _chosen: MutableStateFlow<Set<String>> = MutableStateFlow(emptySet())

    /** The missing songs the user has found by hand since. */
    val chosen: StateFlow<Set<String>> = _chosen.asStateFlow()

    private var importJob: Job? = null
    private var searchJob: Job? = null

    fun import(uri: Uri) {
        importJob?.cancel()
        importJob =
            viewModelScope.launch {
                _importState.value = ImportProgress.Preparing
                val invalidFileMessage = getString(Res.string.import_invalid_file)
                val json =
                    withContext(Dispatchers.IO) {
                        runCatching { readPickedFile(uri).decodeToString() }
                    }.getOrElse { throwable ->
                        log("import: cannot read picked file - ${throwable.message}", LogLevel.WARN)
                        _importState.value = ImportProgress.Error(invalidFileMessage)
                        return@launch
                    }
                importRepository.import(json, invalidFileMessage).collect { progress ->
                    _importState.value = progress
                }
            }
    }

    /** Creates a playlist from a pasted Spotify or YouTube link. */
    fun importLink(link: String) {
        importJob?.cancel()
        importJob =
            viewModelScope.launch {
                importRepository.importLink(link, getString(Res.string.import_invalid_link)).collect { progress ->
                    _importState.value = progress
                }
            }
    }

    /** Back to idle, which is what dismisses the progress/result dialog. */
    fun dismiss() {
        importJob?.cancel()
        importJob = null
        _importState.value = null
        closeMissing()
        _chosen.value = emptySet()
    }

    /** Looks a missing song up, loosely this time: the user picks, so near misses are welcome. */
    fun searchMissing(song: String) {
        searchJob?.cancel()
        _missingSearch.value = MissingSongSearch(song)
        searchJob =
            viewModelScope.launch {
                val query = song.replace(" · ", " ")
                val songs = searchRepository.getSearchDataSong(query).firstOrNull()?.data.orEmpty().map { it.toTrack() }
                val videos = searchRepository.getSearchDataVideo(query).firstOrNull()?.data.orEmpty().map { it.toTrack() }
                _missingSearch.value = MissingSongSearch(song, (songs.take(4) + videos.take(3)).distinctBy { it.videoId })
            }
    }

    fun closeMissing() {
        searchJob?.cancel()
        _missingSearch.value = null
    }

    /** Adds [track] at the end of the playlist just imported, in the place of [song]. */
    fun chooseMissing(
        song: String,
        track: Track,
    ) {
        val playlistId = (_importState.value as? ImportProgress.Success)?.result?.playlistIds?.firstOrNull() ?: return
        closeMissing()
        viewModelScope.launch {
            localPlaylistRepository
                .addTrackToLocalPlaylist(
                    id = playlistId,
                    song = track.toSongEntity(),
                    successMessage = "",
                    updatedYtMessage = "",
                    errorMessage = getString(Res.string.error),
                ).collect { result ->
                    when (result) {
                        is LocalResource.Success -> _chosen.update { it + song }
                        is LocalResource.Error -> makeToast(getString(Res.string.error))
                        else -> Unit
                    }
                }
        }
    }
}
