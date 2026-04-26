package dev.italopaulino.droidtunes.feature.album.data.mapper

import assertk.assertThat
import assertk.assertions.isEqualTo
import dev.italopaulino.droidtunes.feature.album.data.dto.AlbumDto
import dev.italopaulino.droidtunes.feature.album.data.entity.AlbumEntity
import dev.italopaulino.droidtunes.feature.album.domain.model.Album
import org.junit.Test

class AlbumMapperTest {
    @Test
    fun `dto to domain maps all fields`() {
        val dto = AlbumDto(
            collectionId = 123,
            collectionName = "Album Name",
            artistName = "Artist",
            artworkUrlSmall = "https://artwork.com/100x100bb.jpg",
            trackCount = 10,
            releaseDate = "2024-01-01",
            primaryGenreName = "Pop",
        )

        val domain = dto.toAlbum()

        assertThat(domain.collectionId).isEqualTo(123)
        assertThat(domain.collectionName).isEqualTo("Album Name")
        assertThat(domain.artistName).isEqualTo("Artist")
        assertThat(domain.artworkUrlSmall).isEqualTo("https://artwork.com/100x100bb.jpg")
        assertThat(domain.artworkUrlLarge).isEqualTo("https://artwork.com/600x600bb.jpg")
        assertThat(domain.trackCount).isEqualTo(10)
        assertThat(domain.releaseDate).isEqualTo("2024-01-01")
        assertThat(domain.primaryGenreName).isEqualTo("Pop")
    }

    @Test
    fun `entity to domain maps all fields`() {
        val entity = AlbumEntity(
            collectionId = 456,
            collectionName = "Entity Album",
            artistName = "Singer",
            artworkUrlSmall = "https://artwork.com/200.jpg",
            artworkUrlLarge = "https://artwork.com/600.jpg",
            trackCount = 12,
            releaseDate = "2023-06-15",
            primaryGenreName = "Rock",
        )

        val domain = entity.toAlbum()

        assertThat(domain.collectionId).isEqualTo(456)
        assertThat(domain.collectionName).isEqualTo("Entity Album")
        assertThat(domain.artistName).isEqualTo("Singer")
        assertThat(domain.artworkUrlSmall).isEqualTo("https://artwork.com/200.jpg")
        assertThat(domain.artworkUrlLarge).isEqualTo("https://artwork.com/600.jpg")
        assertThat(domain.trackCount).isEqualTo(12)
        assertThat(domain.releaseDate).isEqualTo("2023-06-15")
        assertThat(domain.primaryGenreName).isEqualTo("Rock")
    }

    @Test
    fun `domain to entity maps all fields`() {
        val album = Album(
            collectionId = 789,
            collectionName = "My Album",
            artistName = "My Artist",
            artworkUrlSmall = "https://artwork.com/300.jpg",
            artworkUrlLarge = "https://artwork.com/600.jpg",
            trackCount = 8,
            releaseDate = "2022-12-01",
            primaryGenreName = "Jazz",
        )

        val entity = album.toEntity()

        assertThat(entity.collectionId).isEqualTo(789)
        assertThat(entity.collectionName).isEqualTo("My Album")
        assertThat(entity.artistName).isEqualTo("My Artist")
        assertThat(entity.artworkUrlSmall).isEqualTo("https://artwork.com/300.jpg")
        assertThat(entity.artworkUrlLarge).isEqualTo("https://artwork.com/600.jpg")
        assertThat(entity.trackCount).isEqualTo(8)
        assertThat(entity.releaseDate).isEqualTo("2022-12-01")
        assertThat(entity.primaryGenreName).isEqualTo("Jazz")
    }
}
