package com.maxrave.simpmusic.viewModel

import com.maxrave.domain.data.entities.SongEntity
import com.maxrave.domain.utils.toTrack
import kotlin.test.Test
import kotlin.test.assertEquals

class PouletSuggestionsTest {
    private fun song(
        id: String,
        artist: String?,
        title: String = "Titre $id",
        plays: Long = 0,
    ) = SongEntity(
        videoId = id,
        artistName = artist?.let { listOf(it) },
        duration = "3:00",
        durationSeconds = 180,
        isAvailable = true,
        isExplicit = false,
        likeStatus = "INDIFFERENT",
        title = title,
        videoType = "",
        category = null,
        resultType = null,
        totalPlayTime = plays,
    )

    @Test
    fun theMostPresentArtistComesFirstAndListensCount() {
        val library = listOf(song("1", "A"), song("2", "A"), song("3", "B"), song("4", "C", plays = 5), song("5", null))
        assertEquals(listOf("C", "A", "B"), favouriteArtists(library).map { it.name })
    }

    @Test
    fun theFavouriteStaysAndTheOthersTurn() {
        val artists = favouriteArtists(('A'..'F').flatMapIndexed { i, name -> List(10 - i) { song("$name$it", "$name") } })
        assertEquals(listOf("A", "B", "C"), seedsOfTheDay(artists, 0).map { it.name })
        assertEquals(listOf("A", "C", "D"), seedsOfTheDay(artists, 1).map { it.name })
        assertEquals(listOf("A", "F", "B"), seedsOfTheDay(artists, 4).map { it.name })
        assertEquals(emptyList(), seedsOfTheDay(emptyList(), 3))
    }

    @Test
    fun whatIsAlreadyKeptIsNotSuggested() {
        val library = listOf(song("1", "A", "Abîmé"))
        val radio =
            listOf(
                song("1", "A", "Abîmé"),
                song("2", "A", "Abîmé (Clip officiel)"),
                song("3", "A", "Autre"),
                song("4", "B", "Nouveau"),
                song("5", "B", "Nouveau"),
            ).map { it.toTrack() }
        assertEquals(listOf("3", "4"), newTracks(radio, library).map { it.videoId })
        assertEquals(listOf("4"), newTracks(radio, library, without = "a").map { it.videoId })
    }
}
