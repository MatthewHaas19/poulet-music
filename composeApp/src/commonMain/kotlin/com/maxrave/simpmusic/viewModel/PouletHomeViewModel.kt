package com.maxrave.simpmusic.viewModel

import androidx.lifecycle.viewModelScope
import com.maxrave.common.Config
import com.maxrave.common.LOCAL_PLAYLIST_ID
import com.maxrave.domain.data.entities.SongEntity
import com.maxrave.domain.data.model.browse.album.Track
import com.maxrave.domain.data.model.streams.YouTubeWatchEndpoint
import com.maxrave.domain.extension.now
import com.maxrave.domain.mediaservice.handler.PlaylistType
import com.maxrave.domain.mediaservice.handler.QueueData
import com.maxrave.domain.repository.ImportProgress
import com.maxrave.domain.repository.ImportRepository
import com.maxrave.domain.repository.LocalPlaylistRepository
import com.maxrave.domain.repository.PlaylistRepository
import com.maxrave.domain.repository.SongRepository
import com.maxrave.domain.utils.Resource
import com.maxrave.domain.utils.toTrack
import com.maxrave.logger.LogLevel
import com.maxrave.simpmusic.viewModel.base.BaseViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import simpmusic.composeapp.generated.resources.Res
import simpmusic.composeapp.generated.resources.error
import simpmusic.composeapp.generated.resources.nuit_saved_as_playlist
import simpmusic.composeapp.generated.resources.playlist_is_empty

/** A playlist as Home shows it. [localId] for the app's own, [youTubeId] for one saved from YouTube. */
data class HomePlaylist(
    val title: String,
    val cover: String?,
    val songs: Int? = null,
    val author: String? = null,
    val localId: Long? = null,
    val youTubeId: String? = null,
)

/** Songs the listener does not have yet. [closeTo]: none of them is by [artist]. */
data class SuggestionRow(
    val artist: String,
    val closeTo: Boolean,
    val tracks: List<Track>,
)

data class PouletHomeState(
    val loading: Boolean = true,
    val loadingSuggestions: Boolean = false,
    val playlists: List<HomePlaylist> = emptyList(),
    val suggestions: List<SuggestionRow> = emptyList(),
    val mostPlayed: List<Track> = emptyList(),
)

/**
 * Poulet Music's Home: what the listener keeps, and songs close to it. Nothing here needs a Google
 * account: the library is the local database, and the suggestions are YouTube Music's radio of one
 * of the listener's own songs, minus what they already have.
 */
class PouletHomeViewModel(
    private val localPlaylistRepository: LocalPlaylistRepository,
    private val playlistRepository: PlaylistRepository,
    private val songRepository: SongRepository,
    private val importRepository: ImportRepository,
) : BaseViewModel() {
    private val _state = MutableStateFlow(PouletHomeState())
    val state: StateFlow<PouletHomeState> = _state.asStateFlow()

    private var refreshJob: Job? = null

    // The seeds the rows on screen came from: coming back to Home must not ask YouTube again.
    private var shownSeeds: List<String> = emptyList()

    /** Reads the library again. Suggestions are only asked anew when [force]d or when the seeds changed. */
    fun refresh(force: Boolean = false) {
        refreshJob?.cancel()
        refreshJob =
            viewModelScope.launch {
                val local = localPlaylistRepository.getAllLocalPlaylists().firstOrNull().orEmpty()
                val saved = playlistRepository.getLikedPlaylists().firstOrNull().orEmpty()
                val mostPlayed = songRepository.getMostPlayedSongs().firstOrNull().orEmpty()
                // A playlist made by hand has no cover: its first song lends it one.
                val firstSongs = local.filter { it.thumbnail == null }.mapNotNull { it.tracks?.firstOrNull() }.distinct()
                val covers =
                    songRepository
                        .getSongsByListVideoId(firstSongs)
                        .firstOrNull()
                        .orEmpty()
                        .associate { it.videoId to it.thumbnails }
                val playlists =
                    local.sortedByDescending { it.inLibrary }.map {
                        HomePlaylist(
                            title = it.title,
                            cover = it.thumbnail ?: covers[it.tracks?.firstOrNull()],
                            songs = it.tracks?.size ?: 0,
                            localId = it.id,
                        )
                    } +
                        saved.map {
                            HomePlaylist(title = it.title, cover = it.thumbnails, author = it.author, youTubeId = it.id)
                        }
                _state.update {
                    it.copy(loading = false, playlists = playlists, mostPlayed = mostPlayed.take(MOST_PLAYED_SHOWN).map { song -> song.toTrack() })
                }

                val kept =
                    local
                        .flatMap { it.tracks.orEmpty() }
                        .distinct()
                        // SQLite takes a limited number of ids per query.
                        .chunked(500)
                        .flatMap { ids -> songRepository.getSongsByListVideoId(ids).firstOrNull().orEmpty() }
                val liked = songRepository.getLikedSongs().firstOrNull().orEmpty()
                suggest((kept + liked).distinctBy { it.videoId }, force)
            }
    }

    private suspend fun suggest(
        library: List<SongEntity>,
        force: Boolean,
    ) {
        // A forced refresh moves on to other songs, otherwise pulling would bring the same rows back.
        val day = now().dayOfYear + if (force) ++forced else forced
        val seeds = seedsOfTheDay(favouriteArtists(library), day).map { it to it.songOfTheDay(day) }
        val seedIds = seeds.map { (_, song) -> song.videoId }
        if (!force && seedIds == shownSeeds && _state.value.suggestions.isNotEmpty()) return
        if (seeds.isEmpty()) {
            _state.update { it.copy(suggestions = emptyList(), loadingSuggestions = false) }
            return
        }
        _state.update { it.copy(loadingSuggestions = true) }
        val rows =
            coroutineScope {
                seeds
                    .mapIndexed { index, (artist, song) ->
                        async {
                            val radio = songRepository.getRelatedData(song.videoId).firstOrNull()
                            if (radio !is Resource.Success) log("No radio for ${song.videoId}: ${radio?.message}", LogLevel.WARN)
                            SuggestionRow(
                                artist = artist.name,
                                closeTo = index > 0,
                                tracks =
                                    newTracks(
                                        radio = radio?.data?.first.orEmpty(),
                                        library = library,
                                        without = artist.name.takeIf { index > 0 },
                                    ),
                            )
                        }
                    }.awaitAll()
            }
        // Two seeds can lead to the same song; it stays in the first row only.
        val seen = HashSet<String>()
        val shown = rows.map { row -> row.copy(tracks = row.tracks.filter { seen.add(it.videoId) }) }.filter { it.tracks.isNotEmpty() }
        if (shown.isNotEmpty()) shownSeeds = seedIds
        _state.update { it.copy(loadingSuggestions = false, suggestions = shown.ifEmpty { it.suggestions }) }
    }

    private var forced = 0

    fun playPlaylist(playlist: HomePlaylist) {
        val localId = playlist.localId
        if (localId == null) {
            playlist.youTubeId?.let { playFromEndpoint(YouTubeWatchEndpoint(playlistId = it), playlist.title) }
            return
        }
        viewModelScope.launch {
            val ids = localPlaylistRepository.getPlaylistRows(localId).map { it.songId }
            val tracks =
                songRepository
                    .getSongsByListVideoId(ids)
                    .firstOrNull()
                    .orEmpty()
                    .map { it.toTrack() }
            if (tracks.isEmpty()) {
                makeToast(getString(Res.string.playlist_is_empty))
            } else {
                play(tracks, tracks.first(), LOCAL_PLAYLIST_ID + localId, playlist.title, PlaylistType.LOCAL_PLAYLIST)
            }
        }
    }

    /** Plays [tracks] from [first] on; once they run out the player goes on with close songs. */
    fun playRow(
        tracks: List<Track>,
        first: Track,
        name: String,
    ) = play(tracks, first, "RDAMVM${first.videoId}", name, PlaylistType.RADIO)

    private fun play(
        tracks: List<Track>,
        first: Track,
        playlistId: String,
        name: String,
        type: PlaylistType,
    ) {
        setQueueData(
            QueueData.Data(
                listTracks = tracks,
                firstPlayedTrack = first,
                playlistId = playlistId,
                playlistName = name,
                playlistType = type,
                continuation = null,
            ),
        )
        loadMediaItem(first, Config.PLAYLIST_CLICK, tracks.indexOf(first).coerceAtLeast(0))
    }

    /** A mix of songs close to this one. */
    fun startMix(
        videoId: String,
        name: String,
    ) = playFromEndpoint(YouTubeWatchEndpoint(videoId = videoId, playlistId = "RDAMVM$videoId"), name)

    /** Keeps a row of suggestions as a playlist of its own. */
    fun saveAsPlaylist(
        name: String,
        tracks: List<Track>,
    ) {
        viewModelScope.launch {
            importRepository.createPlaylist(name, tracks).collect { progress ->
                when (progress) {
                    is ImportProgress.Success -> {
                        makeToast(getString(Res.string.nuit_saved_as_playlist))
                        refresh()
                    }

                    is ImportProgress.Error -> makeToast(getString(Res.string.error))

                    else -> Unit
                }
            }
        }
    }

    private companion object {
        const val MOST_PLAYED_SHOWN = 8
    }
}
