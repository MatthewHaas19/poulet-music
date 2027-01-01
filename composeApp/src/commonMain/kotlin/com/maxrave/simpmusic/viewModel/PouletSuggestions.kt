package com.maxrave.simpmusic.viewModel

import com.maxrave.domain.data.entities.SongEntity
import com.maxrave.domain.data.model.browse.album.Track

/** An artist of the library, with the songs of theirs it holds. */
internal data class FavouriteArtist(
    val name: String,
    val songs: List<SongEntity>,
)

/** The library's artists, the ones it leans on first: a song kept and a listen count the same. */
internal fun favouriteArtists(songs: List<SongEntity>): List<FavouriteArtist> =
    songs
        .filter { !it.artistName?.firstOrNull().isNullOrBlank() }
        .groupBy {
            it.artistName
                .orEmpty()
                .first()
                .trim()
        }.map { (name, theirs) -> FavouriteArtist(name, theirs) }
        .sortedByDescending { artist -> artist.songs.size + artist.songs.sumOf { it.totalPlayTime } }

/**
 * The artists today's suggestions start from: the favourite one always, then others among the next
 * ones, which turn with [day] so that Home is not the same every morning.
 */
internal fun seedsOfTheDay(
    artists: List<FavouriteArtist>,
    day: Int,
    count: Int = 3,
): List<FavouriteArtist> {
    if (artists.size <= count) return artists
    val others = artists.drop(1).take(SEED_POOL)
    val start = day.mod(others.size)
    return listOf(artists.first()) + (others.drop(start) + others.take(start)).take(count - 1)
}

/** The song of this artist the suggestions are asked from, another one each day. */
internal fun FavouriteArtist.songOfTheDay(day: Int): SongEntity = songs[day.mod(songs.size)]

/**
 * What of YouTube's radio is really new: nothing already in the library, under another video id
 * either, and nothing twice. [without] leaves out an artist altogether, for "close to" rows.
 */
internal fun newTracks(
    radio: List<Track>,
    library: List<SongEntity>,
    without: String? = null,
    max: Int = 12,
): List<Track> {
    val knownIds = library.mapTo(HashSet()) { it.videoId }
    val seen = library.mapTo(HashSet()) { songKey(it.title, it.artistName?.firstOrNull()) }
    return radio
        .filter { track ->
            track.videoId !in knownIds &&
                (without == null || track.artists.orEmpty().none { it.name.trim().equals(without, ignoreCase = true) }) &&
                seen.add(songKey(track.title, track.artists?.firstOrNull()?.name))
        }.take(max)
}

// "Abîmé (Clip officiel)" and "Abîmé" are the same song to the listener.
private fun songKey(
    title: String,
    artist: String?,
): String = (title.substringBefore('(').substringBefore('[') + "|" + artist.orEmpty()).lowercase().filter { it.isLetterOrDigit() || it == '|' }

private const val SEED_POOL = 6
