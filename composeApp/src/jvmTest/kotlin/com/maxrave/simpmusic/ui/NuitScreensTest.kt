package com.maxrave.simpmusic.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.maxrave.domain.data.model.browse.album.Track
import com.maxrave.domain.data.model.importdata.ImportResult
import com.maxrave.domain.data.model.searchResult.songs.Artist
import com.maxrave.domain.data.model.searchResult.songs.Thumbnail
import com.maxrave.domain.mediaservice.handler.ControlState
import com.maxrave.domain.mediaservice.handler.RepeatState
import com.maxrave.domain.repository.ImportProgress
import com.maxrave.simpmusic.ui.component.BottomNavScreen
import com.maxrave.simpmusic.ui.component.NuitBottomBarContent
import com.maxrave.simpmusic.ui.component.NuitMiniPlayer
import com.maxrave.simpmusic.ui.screen.home.ImportActions
import com.maxrave.simpmusic.ui.screen.home.ImportContent
import com.maxrave.simpmusic.ui.screen.home.PouletHomeActions
import com.maxrave.simpmusic.ui.screen.home.PouletHomeContent
import com.maxrave.simpmusic.ui.screen.player.content.nuit.NuitMixButton
import com.maxrave.simpmusic.ui.screen.player.content.nuit.NuitTimes
import com.maxrave.simpmusic.ui.screen.player.content.nuit.NuitTitleRow
import com.maxrave.simpmusic.ui.screen.player.content.nuit.NuitTransport
import com.maxrave.simpmusic.ui.screen.player.content.nuit.NuitWaveform
import com.maxrave.simpmusic.ui.screen.player.content.nuit.nuitWaveform
import com.maxrave.simpmusic.ui.theme.AppTheme
import com.maxrave.simpmusic.viewModel.HomePlaylist
import com.maxrave.simpmusic.viewModel.MissingSongSearch
import com.maxrave.simpmusic.viewModel.PouletHomeState
import com.maxrave.simpmusic.viewModel.SuggestionRow
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.EncodedImageFormat
import java.awt.Color
import java.awt.GradientPaint
import java.awt.image.BufferedImage
import java.io.File
import java.util.Locale
import javax.imageio.ImageIO
import kotlin.math.abs
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * Draws the Nuit screens without an app, a player or a network, and leaves the pictures in
 * build/nuit for a look. Fails when a screen cannot be drawn or comes out in other colours.
 */
class NuitScreensTest {
    private val out = File("build/nuit").apply { mkdirs() }

    /** A made-up cover: two colours, no one's artwork. */
    private fun cover(seed: Int): String {
        val file = File(out, "pochettes/$seed.png")
        if (!file.exists()) {
            file.parentFile.mkdirs()
            val image = BufferedImage(300, 300, BufferedImage.TYPE_INT_RGB)
            val g = image.createGraphics()
            g.paint = GradientPaint(0f, 0f, Color.getHSBColor(seed * 0.137f, 0.55f, 0.85f), 300f, 300f, Color.getHSBColor(seed * 0.137f + 0.2f, 0.7f, 0.4f))
            g.fillRect(0, 0, 300, 300)
            g.dispose()
            ImageIO.write(image, "png", file)
        }
        return file.toURI().toString()
    }

    private fun track(
        n: Int,
        title: String = "Titre numéro $n",
        artist: String = "Artiste $n",
    ) = Track(
        album = null,
        artists = listOf(Artist(null, artist)),
        duration = "3:0${n % 10}",
        durationSeconds = 180,
        isAvailable = true,
        isExplicit = false,
        likeStatus = null,
        thumbnails = listOf(Thumbnail(300, cover(n), 300)),
        title = title,
        videoId = "v$n",
        videoType = null,
        category = null,
        feedbackTokens = null,
        resultType = null,
    )

    private val home =
        PouletHomeState(
            loading = false,
            playlists =
                listOf(
                    HomePlaylist("Poulet", cover(1), songs = 34, localId = 1),
                    HomePlaylist("Trajet du matin", cover(2), songs = 50, localId = 2),
                    HomePlaylist("Une playlist au nom vraiment très long pour voir", cover(3), author = "Quelqu'un", youTubeId = "x"),
                ),
            suggestions =
                listOf(
                    SuggestionRow("Artiste préféré", closeTo = false, tracks = List(8) { track(it + 4) }),
                    SuggestionRow("Autre artiste", closeTo = true, tracks = List(8) { track(it + 12) }),
                ),
            mostPlayed = List(4) { track(it + 20) },
        )

    private fun shoot(
        name: String,
        width: Int,
        height: Int,
        content: @Composable () -> Unit,
    ) {
        Locale.setDefault(Locale.FRANCE)
        val density = 1.5f
        val scene =
            ImageComposeScene((width * density).toInt(), (height * density).toInt(), Density(density)) {
                AppTheme(liquidGlassEnabled = false, titleMarquee = false) {
                    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) { content() }
                }
            }
        try {
            // The covers load on other threads: give them a second of frames to land and fade in.
            var image = scene.render(0)
            for (frame in 1..40) {
                Thread.sleep(25)
                image = scene.render(frame * 25_000_000L)
            }
            File(out, "$name.png").writeBytes(image.encodeToData(EncodedImageFormat.PNG)!!.bytes)
            val corner = Bitmap.makeFromImage(image).getColor(image.width - 2, image.height / 2) and 0xFFFFFF
            val page = 0x170A1C
            val off = listOf(16, 8, 0).maxOf { abs(((corner shr it) and 0xFF) - ((page shr it) and 0xFF)) }
            assertTrue(off <= 2, "$name: the page is ${corner.toString(16)}")
        } finally {
            scene.close()
        }
    }

    @Composable
    private fun Phone(content: @Composable () -> Unit) {
        content()
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
            NuitBottomBarContent(
                tabs = listOf(BottomNavScreen.Home, BottomNavScreen.Search, BottomNavScreen.Library),
                selected = BottomNavScreen.Home.ordinal,
                onSelect = {},
            ) {
                NuitMiniPlayer(
                    title = "Un titre en cours",
                    artist = "Son artiste",
                    cover = cover(5),
                    isPlaying = true,
                    loading = false,
                    progress = { 0.4f },
                    onPlayPause = {},
                    onNext = {},
                    onPrevious = {},
                    onClose = {},
                    onClick = {},
                    modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 12.dp),
                )
            }
        }
    }

    @Test
    fun homeOnAPhone() =
        shoot("accueil-telephone", 390, 844) {
            Phone { PouletHomeContent(home, PouletHomeActions()) }
        }

    @Test
    fun theWholeHomeOnAPhone() =
        shoot("accueil-telephone-entier", 390, 1700) { PouletHomeContent(home, PouletHomeActions()) }

    @Test
    fun homeOnAComputer() =
        shoot("accueil-pc", 1100, 1000) { PouletHomeContent(home, PouletHomeActions()) }

    @Test
    fun homeBeforeAnyImport() =
        shoot("accueil-vide", 390, 844) {
            Phone { PouletHomeContent(PouletHomeState(loading = false), PouletHomeActions()) }
        }

    @Test
    fun import() {
        val result = ImportResult(playlistsCreated = 1, songsImported = 33, skippedEntries = 0, notFound = 1, missing = listOf("Titre rare · Artiste"), playlistIds = listOf(1))
        shoot("importer", 390, 700) { ImportContent(null, null, emptySet(), ImportActions()) }
        shoot("importer-en-cours", 390, 700) { ImportContent(ImportProgress.Matching(12, 34), null, emptySet(), ImportActions()) }
        shoot("importer-erreur", 390, 700) { ImportContent(ImportProgress.Error("Ce lien ne peut pas être lu."), null, emptySet(), ImportActions()) }
        shoot("importer-fini", 390, 844) {
            ImportContent(
                ImportProgress.Success(result),
                MissingSongSearch("Titre rare · Artiste", List(3) { track(it + 30) }),
                emptySet(),
                ImportActions(),
            )
        }
    }

    @Test
    fun playerControls() =
        shoot("lecteur", 390, 844) {
            Column {
                AsyncImage(
                    model = cover(6),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().height(400.dp).clip(RoundedCornerShape(bottomStart = 44.dp, bottomEnd = 44.dp)),
                )
                Column(Modifier.padding(horizontal = 24.dp, vertical = 22.dp)) {
                    NuitTitleRow("Un titre en cours", "Son artiste", explicit = true, liked = true, onArtist = {}, onLike = {})
                    Spacer(Modifier.height(14.dp))
                    NuitWaveform(
                        levels = nuitWaveform(FloatArray(250) { 0.55f + 0.4f * sin(it / 9f) * sin(it / 31f) }, expected = 250),
                        fraction = 0.35f,
                        onSeek = {},
                        onSeekFinished = {},
                    )
                    NuitTimes("1:10", "3:20")
                    Spacer(Modifier.height(10.dp))
                    NuitTransport(
                        ControlState(
                            isPlaying = true,
                            isShuffle = true,
                            repeatState = RepeatState.None,
                            isLiked = true,
                            isNextAvailable = true,
                            isPreviousAvailable = false,
                            isCrossfading = false,
                            volume = 1f,
                        ),
                        loading = false,
                        onUIEvent = {},
                    )
                    Spacer(Modifier.height(18.dp))
                    NuitMixButton(onClick = {})
                }
            }
        }
}
