package dev.italopaulino.droidtunes.feature.search.data.mapper

import assertk.assertThat
import assertk.assertions.isEqualTo
import dev.italopaulino.droidtunes.core.domain.model.Song
import dev.italopaulino.droidtunes.feature.search.data.dto.SongDto
import dev.italopaulino.droidtunes.feature.search.data.entity.SongEntity
import org.junit.Test

class SongMapperTest {
    @Test
    fun `dto to domain maps all fields`() {
        val dto = SongDto(
            trackId = 123,
            trackName = "Song Name",
            artistName = "Artist",
            collectionName = "Album",
            collectionId = 456L,
            artworkUrlSmall = "https://artwork.com/100x100bb.jpg",
            previewUrl = "https://preview.com/song.mp3",
            trackTimeMillis = 200_000,
            trackNumber = 3,
        )

        val domain = dto.toSong()

        assertThat(domain.trackId).isEqualTo(123)
        assertThat(domain.trackName).isEqualTo("Song Name")
        assertThat(domain.artistName).isEqualTo("Artist")
        assertThat(domain.collectionName).isEqualTo("Album")
        assertThat(domain.collectionId).isEqualTo(456L)
        assertThat(domain.artworkUrlSmall).isEqualTo("https://artwork.com/100x100bb.jpg")
        assertThat(domain.artworkUrlLarge).isEqualTo("https://artwork.com/600x600bb.jpg")
        assertThat(domain.previewUrl).isEqualTo("https://preview.com/song.mp3")
        assertThat(domain.trackTimeMillis).isEqualTo(200_000)
        assertThat(domain.trackNumber).isEqualTo(3)
    }

    @Test
    fun `entity to domain maps all fields`() {
        val entity = SongEntity(
            trackId = 456,
            trackName = "Track",
            artistName = "Singer",
            collectionName = "Collection",
            collectionId = 789L,
            artworkUrlSmall = "https://artwork.com/200.jpg",
            artworkUrlLarge = "https://artwork.com/600.jpg",
            previewUrl = "https://preview.com/track.mp3",
            trackTimeMillis = 300_000,
            trackNumber = 2,
            searchQuery = "query",
        )

        val domain = entity.toSong()

        assertThat(domain.trackId).isEqualTo(456)
        assertThat(domain.trackName).isEqualTo("Track")
        assertThat(domain.artistName).isEqualTo("Singer")
        assertThat(domain.collectionName).isEqualTo("Collection")
        assertThat(domain.collectionId).isEqualTo(789L)
        assertThat(domain.artworkUrlSmall).isEqualTo("https://artwork.com/200.jpg")
        assertThat(domain.artworkUrlLarge).isEqualTo("https://artwork.com/600.jpg")
        assertThat(domain.previewUrl).isEqualTo("https://preview.com/track.mp3")
        assertThat(domain.trackTimeMillis).isEqualTo(300_000)
        assertThat(domain.trackNumber).isEqualTo(2)
    }

    @Test
    fun `domain to entity maps all fields and includes search query`() {
        val song = Song(
            trackId = 789,
            trackName = "My Song",
            artistName = "My Artist",
            collectionName = "My Album",
            collectionId = 999L,
            artworkUrlSmall = "https://artwork.com/300.jpg",
            artworkUrlLarge = "https://artwork.com/600.jpg",
            previewUrl = "https://preview.com/my.mp3",
            trackTimeMillis = 400_000,
            trackNumber = 1,
        )

        val entity = song.toEntity("my search")

        assertThat(entity.trackId).isEqualTo(789)
        assertThat(entity.trackName).isEqualTo("My Song")
        assertThat(entity.artistName).isEqualTo("My Artist")
        assertThat(entity.collectionName).isEqualTo("My Album")
        assertThat(entity.collectionId).isEqualTo(999L)
        assertThat(entity.artworkUrlSmall).isEqualTo("https://artwork.com/300.jpg")
        assertThat(entity.artworkUrlLarge).isEqualTo("https://artwork.com/600.jpg")
        assertThat(entity.previewUrl).isEqualTo("https://preview.com/my.mp3")
        assertThat(entity.trackTimeMillis).isEqualTo(400_000)
        assertThat(entity.trackNumber).isEqualTo(1)
        assertThat(entity.searchQuery).isEqualTo("my search")
    }

    @Test
    fun `dto to entity roundtrip preserves all fields`() {
        val dto = SongDto(
            trackId = 999,
            trackName = "Roundtrip",
            artistName = "Artist",
            collectionName = "Album",
            collectionId = 111L,
            artworkUrlSmall = "https://artwork.com/100x100bb.jpg",
            previewUrl = "https://preview.com/999.mp3",
            trackTimeMillis = 500_000,
            trackNumber = 4,
        )

        val entity = dto.toSong().toEntity("query")

        assertThat(entity.trackId).isEqualTo(999)
        assertThat(entity.trackName).isEqualTo("Roundtrip")
        assertThat(entity.artistName).isEqualTo("Artist")
        assertThat(entity.collectionName).isEqualTo("Album")
        assertThat(entity.collectionId).isEqualTo(111L)
        assertThat(entity.artworkUrlSmall).isEqualTo("https://artwork.com/100x100bb.jpg")
        assertThat(entity.artworkUrlLarge).isEqualTo("https://artwork.com/600x600bb.jpg")
        assertThat(entity.previewUrl).isEqualTo("https://preview.com/999.mp3")
        assertThat(entity.trackTimeMillis).isEqualTo(500_000)
        assertThat(entity.trackNumber).isEqualTo(4)
        assertThat(entity.searchQuery).isEqualTo("query")
    }
}
