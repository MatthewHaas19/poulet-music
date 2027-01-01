package com.maxrave.data.repository

import com.maxrave.domain.data.model.importdata.LinkImportData
import com.maxrave.domain.data.model.importdata.LinkImportPlaylist
import com.maxrave.domain.data.model.importdata.LinkImportSong
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.longOrNull

/** What a pasted link points at. */
internal sealed interface PlaylistLink {
    /** [kind] is `playlist` or `album`, the word Spotify uses in the link itself. */
    data class Spotify(
        val kind: String,
        val id: String,
    ) : PlaylistLink

    data class YouTubePlaylist(
        val playlistId: String,
    ) : PlaylistLink

    /** A generated mix. It has no page of its own: YouTube only gives it as a queue. */
    data class YouTubeMix(
        val playlistId: String,
        val videoId: String?,
    ) : PlaylistLink
}

private val SPOTIFY_LINK =
    Regex("""(?:open\.spotify\.com/(?:intl-[a-z-]+/)?(?:embed/)?|spotify:)(playlist|album)[/:]([A-Za-z0-9]{22})""", RegexOption.IGNORE_CASE)
private val YOUTUBE_HOST = Regex("""(?:^|[/.\s])(?:youtube\.com|youtu\.be)/""", RegexOption.IGNORE_CASE)
private val YOUTUBE_LIST = Regex("""[?&]list=([A-Za-z0-9_-]+)""")
private val YOUTUBE_VIDEO = Regex("""(?:[?&]v=|youtu\.be/)([A-Za-z0-9_-]{11})(?![A-Za-z0-9_-])""")
private val MIX_SEED = Regex("""^RD(?:AMVM|MM)?([A-Za-z0-9_-]{11})$""")

/** YouTube Music's own editorial playlists also start with RD, but they have a page like any other. */
private const val EDITORIAL_PREFIX = "RDCLAK"

/** How many tracks Spotify puts in the public player page, however long the playlist is. */
internal const val SPOTIFY_EMBED_LIMIT = 100

/** Reads a Spotify or YouTube link out of pasted text, or null when it holds neither. */
internal fun parsePlaylistLink(text: String): PlaylistLink? {
    SPOTIFY_LINK.find(text)?.let { match ->
        return PlaylistLink.Spotify(kind = match.groupValues[1].lowercase(), id = match.groupValues[2])
    }
    if (!YOUTUBE_HOST.containsMatchIn(text)) return null
    val playlistId = YOUTUBE_LIST.find(text)?.groupValues?.get(1) ?: return null
    if (!playlistId.startsWith("RD") || playlistId.startsWith(EDITORIAL_PREFIX)) {
        return PlaylistLink.YouTubePlaylist(playlistId)
    }
    val videoId =
        YOUTUBE_VIDEO.find(text)?.groupValues?.get(1)
            ?: MIX_SEED.find(playlistId)?.groupValues?.get(1)
    return PlaylistLink.YouTubeMix(playlistId, videoId)
}

/**
 * Turns Spotify's public player page (`open.spotify.com/embed/...`) into the data of a link file.
 *
 * The page carries its tracks as JSON in a `__NEXT_DATA__` script, readable without an account. Null
 * when that JSON is missing or holds no track, which is also what a private playlist looks like.
 */
internal fun parseSpotifyEmbed(
    html: String,
    json: Json,
): LinkImportData? {
    val raw =
        html
            .substringAfter("id=\"__NEXT_DATA__\"", "")
            .substringAfter('>', "")
            .substringBefore("</script>", "")
    if (raw.isBlank()) return null
    val entity =
        runCatching { json.parseToJsonElement(raw) }
            .getOrNull()
            .at("props", "pageProps", "state", "data", "entity") ?: return null
    val songs =
        (entity.at("trackList") as? JsonArray)
            .orEmpty()
            .mapNotNull { track ->
                val key = track.text("uri") ?: return@mapNotNull null
                val title = track.text("title")?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                // Podcast episodes can sit in a playlist; there is no song to look for.
                if ((track.text("entityType") ?: "track") != "track") return@mapNotNull null
                LinkImportSong(
                    key = key,
                    title = title,
                    // Artists are joined with a comma and a no-break space, so a comma inside a name
                    // ("Tyler, The Creator") stays with its name.
                    artistName = track.text("subtitle")?.split(",\u00A0")?.map { it.trim() }?.filter { it.isNotEmpty() },
                    durationSeconds = (((track.at("duration") as? JsonPrimitive)?.longOrNull ?: 0L) + 500L).div(1000L).toInt(),
                    isExplicit = (track.at("isExplicit") as? JsonPrimitive)?.booleanOrNull ?: false,
                )
            }
    if (songs.isEmpty()) return null
    val cover =
        (entity.at("coverArt", "sources") as? JsonArray)
            .orEmpty()
            .maxByOrNull { (it.at("width") as? JsonPrimitive)?.longOrNull ?: 0L }
            ?.text("url")
    return LinkImportData(
        songs = songs.distinctBy { it.key },
        playlists =
            listOf(
                LinkImportPlaylist(
                    title = entity.text("name") ?: entity.text("title") ?: "Spotify",
                    thumbnail = cover,
                    keys = songs.map { it.key },
                ),
            ),
    )
}

private fun JsonElement?.at(vararg path: String): JsonElement? = path.fold(this) { element, name -> (element as? JsonObject)?.get(name) }

private fun JsonElement?.text(name: String): String? = (at(name) as? JsonPrimitive)?.contentOrNull
