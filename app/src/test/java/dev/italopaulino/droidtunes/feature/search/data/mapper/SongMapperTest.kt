package dev.italopaulino.droidtunes.feature.search.data.mapper

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isNull
import dev.italopaulino.droidtunes.core.testing.fixtures.aSong
import dev.italopaulino.droidtunes.feature.search.testing.fixtures.aSongDto
import dev.italopaulino.droidtunes.feature.search.testing.fixtures.aSongEntity
import org.junit.Test

class SongMapperTest {
    @Test
    fun `dto to domain maps all fields`() {
        // Given
        val dto = aSongDto(
            trackId = 123L,
            trackName = "Song Name",
            collectionId = 456L,
            trackNumber = 3,
        )

        // When
        val domain = dto.toSong()

        // Then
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
        // Given
        val entity = aSongEntity(
            trackId = 456L,
            trackName = "Track",
            artistName = "Singer",
            collectionName = "Collection",
            collectionId = 789L,
            artworkUrlSmall = "https://artwork.com/200.jpg",
            artworkUrlLarge = "https://artwork.com/600.jpg",
            previewUrl = "https://preview.com/track.mp3",
            trackTimeMillis = 300_000,
            trackNumber = 2,
        )

        // When
        val domain = entity.toSong()

        // Then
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
    fun `domain to entity maps all fields`() {
        // Given
        val song = aSong(
            trackId = 789L,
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

        // When
        val entity = song.toEntity()

        // Then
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
        assertThat(entity.lastPlayedAt).isNull()
    }

    @Test
    fun `dto to entity roundtrip preserves all fields`() {
        // Given
        val dto = aSongDto(
            trackId = 999L,
            trackName = "Roundtrip",
            collectionId = 111L,
            previewUrl = "https://preview.com/999.mp3",
            trackTimeMillis = 500_000L,
            trackNumber = 4,
        )

        // When
        val entity = dto.toSong().toEntity()

        // Then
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
    }
}
