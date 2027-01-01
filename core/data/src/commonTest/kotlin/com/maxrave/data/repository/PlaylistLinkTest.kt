package com.maxrave.data.repository

import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/** Reading a pasted Spotify or YouTube link, and Spotify's public player page. */
class PlaylistLinkTest {
    private val json = Json { ignoreUnknownKeys = true }
    private val id = "abcdefghijKLMNOPQR0123"

    @Test
    fun `every shape of Spotify link is read`() {
        val playlist = PlaylistLink.Spotify("playlist", id)
        assertEquals(playlist, parsePlaylistLink("https://open.spotify.com/playlist/$id"))
        assertEquals(playlist, parsePlaylistLink("  open.spotify.com/intl-fr/playlist/$id?si=abc&pi=1 "))
        assertEquals(playlist, parsePlaylistLink("Écoute ça : https://open.spotify.com/playlist/$id?si=abc"))
        assertEquals(playlist, parsePlaylistLink("spotify:playlist:$id"))
        assertEquals(PlaylistLink.Spotify("album", id), parsePlaylistLink("https://open.spotify.com/album/$id"))
    }

    @Test
    fun `a YouTube playlist is told apart from a mix`() {
        assertEquals(PlaylistLink.YouTubePlaylist("PLabc_-123"), parsePlaylistLink("https://www.youtube.com/playlist?list=PLabc_-123&si=x"))
        assertEquals(PlaylistLink.YouTubePlaylist("PLabc"), parsePlaylistLink("regarde youtube.com/playlist?list=PLabc"))
        assertEquals(PlaylistLink.YouTubePlaylist("OLAK5uy_x"), parsePlaylistLink("https://music.youtube.com/playlist?list=OLAK5uy_x"))
        assertEquals(PlaylistLink.YouTubePlaylist("RDCLAK5uy_x"), parsePlaylistLink("https://music.youtube.com/playlist?list=RDCLAK5uy_x"))
        assertEquals(
            PlaylistLink.YouTubeMix("RDaaaaaaaaaaa", "aaaaaaaaaaa"),
            parsePlaylistLink("https://youtube.com/playlist?list=RDaaaaaaaaaaa&playnext=1&si=x"),
        )
        assertEquals(
            PlaylistLink.YouTubeMix("RDAMVMaaaaaaaaaaa", "bbbbbbbbbbb"),
            parsePlaylistLink("https://music.youtube.com/watch?v=bbbbbbbbbbb&list=RDAMVMaaaaaaaaaaa"),
        )
        assertEquals(
            PlaylistLink.YouTubeMix("RDaaaaaaaaaaa", "ccccccccccc"),
            parsePlaylistLink("https://youtu.be/ccccccccccc?list=RDaaaaaaaaaaa"),
        )
    }

    @Test
    fun `anything else is refused`() {
        assertNull(parsePlaylistLink(""))
        assertNull(parsePlaylistLink("bonjour"))
        assertNull(parsePlaylistLink("https://open.spotify.com/track/$id"))
        assertNull(parsePlaylistLink("https://www.youtube.com/watch?v=aaaaaaaaaaa"))
        assertNull(parsePlaylistLink("https://example.com/playlist?list=PLabc"))
        assertNull(parsePlaylistLink("https://notyoutube.com/playlist?list=PLabc"))
    }

    @Test
    fun `the Spotify page becomes a playlist in order`() {
        val tracks =
            """{"uri":"spotify:track:1","title":"Un","subtitle":"Alpha,\u00a0Beta","isExplicit":true,"duration":196101,"entityType":"track"},
               {"uri":"spotify:episode:9","title":"Podcast","subtitle":"Radio","duration":900000,"entityType":"episode"},
               {"uri":"spotify:track:2","title":"Deux","subtitle":"Tyler, The Creator","isExplicit":false,"duration":60499,"entityType":"track"},
               {"uri":"spotify:track:1","title":"Un","subtitle":"Alpha,\u00a0Beta","isExplicit":true,"duration":196101,"entityType":"track"}"""
        val data = assertNotNull(parseSpotifyEmbed(page(tracks), json))
        assertEquals(listOf("Un", "Deux"), data.songs.map { it.title })
        assertEquals(listOf("Alpha", "Beta"), data.songs[0].artistName)
        assertEquals(listOf("Tyler, The Creator"), data.songs[1].artistName)
        assertEquals(listOf(196, 60), data.songs.map { it.durationSeconds })
        assertEquals(listOf(true, false), data.songs.map { it.isExplicit })
        val playlist = data.playlists.single()
        assertEquals("Ma liste", playlist.title)
        assertEquals("https://img/640", playlist.thumbnail)
        assertEquals(listOf("spotify:track:1", "spotify:track:2", "spotify:track:1"), playlist.keys)
    }

    @Test
    fun `a page without tracks is refused`() {
        assertNull(parseSpotifyEmbed("<html>404</html>", json))
        assertNull(parseSpotifyEmbed(page(""), json))
        assertNull(parseSpotifyEmbed("""<script id="__NEXT_DATA__" type="application/json">{oops</script>""", json))
    }

    private fun page(tracks: String) =
        """<html><script id="__NEXT_DATA__" type="application/json">{"props":{"pageProps":{"state":{"data":{"entity":{"name":"Ma liste",""" +
            """"coverArt":{"sources":[{"width":64,"url":"https://img/64"},{"width":640,"url":"https://img/640"}]},"trackList":[$tracks]}}}}}}</script></html>"""
}
