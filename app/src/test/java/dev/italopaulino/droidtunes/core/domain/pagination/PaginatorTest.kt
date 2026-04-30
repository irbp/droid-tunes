package dev.italopaulino.droidtunes.core.domain.pagination

import assertk.assertThat
import assertk.assertions.hasSize
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isTrue
import org.junit.Test

class PaginatorTest {
    @Test
    fun `calculateApiLimit returns offset plus pageSize`() {
        // When
        val limit = Paginator.calculateApiLimit(offset = 20, pageSize = 20, maxApiLimit = 200)

        // Then
        assertThat(limit).isEqualTo(40)
    }

    @Test
    fun `calculateApiLimit respects maxApiLimit`() {
        // When
        val limit = Paginator.calculateApiLimit(offset = 190, pageSize = 20, maxApiLimit = 200)

        // Then
        assertThat(limit).isEqualTo(200)
    }

    @Test
    fun `calculateApiLimit with zero offset`() {
        // When
        val limit = Paginator.calculateApiLimit(offset = 0, pageSize = 20, maxApiLimit = 200)

        // Then
        assertThat(limit).isEqualTo(20)
    }

    @Test
    fun `extractPage returns correct slice`() {
        // Given
        val items = (1..10).toList()

        // When
        val result = Paginator.extractPage(
            allItems = items,
            offset = 2,
            limit = 3,
            totalAvailable = 10,
            maxApiLimit = 200,
        )

        // Then
        assertThat(result.items).isEqualTo(listOf(3, 4, 5))
        assertThat(result.hasMorePages).isTrue()
    }

    @Test
    fun `extractPage last page has no more pages`() {
        // Given
        val items = (1..10).toList()

        // When
        val result = Paginator.extractPage(
            allItems = items,
            offset = 8,
            limit = 5,
            totalAvailable = 10,
            maxApiLimit = 200,
        )

        // Then
        assertThat(result.items).isEqualTo(listOf(9, 10))
        assertThat(result.hasMorePages).isFalse()
    }

    @Test
    fun `extractPage empty when offset exceeds items`() {
        // Given
        val items = (1..5).toList()

        // When
        val result = Paginator.extractPage(
            allItems = items,
            offset = 10,
            limit = 5,
            totalAvailable = 5,
            maxApiLimit = 200,
        )

        // Then
        assertThat(result.items).isEmpty()
        assertThat(result.hasMorePages).isFalse()
    }

    @Test
    fun `extractPage hasMorePages when more available than returned`() {
        // Given
        val items = (1..20).toList()

        // When
        val result = Paginator.extractPage(
            allItems = items,
            offset = 0,
            limit = 10,
            totalAvailable = 50,
            maxApiLimit = 200,
        )

        // Then
        assertThat(result.items).hasSize(10)
        assertThat(result.hasMorePages).isTrue()
    }

    @Test
    fun `extractPage hasMorePages false when total equals offset plus items`() {
        // Given
        val items = (1..20).toList()

        // When
        val result = Paginator.extractPage(
            allItems = items,
            offset = 0,
            limit = 20,
            totalAvailable = 20,
            maxApiLimit = 200,
        )

        // Then
        assertThat(result.items).hasSize(20)
        assertThat(result.hasMorePages).isFalse()
    }

    @Test
    fun `extractPage hasMorePages false when offset reaches maxApiLimit`() {
        // Given
        val items = (1..200).toList()

        // When
        val result = Paginator.extractPage(
            allItems = items,
            offset = 200,
            limit = 20,
            totalAvailable = 300,
            maxApiLimit = 200,
        )

        // Then
        assertThat(result.items).isEmpty()
        assertThat(result.hasMorePages).isFalse()
    }

    @Test
    fun `extractPage hasMorePages false when offset exceeds maxApiLimit`() {
        // Given
        val items = (1..200).toList()

        // When
        val result = Paginator.extractPage(
            allItems = items,
            offset = 220,
            limit = 20,
            totalAvailable = 300,
            maxApiLimit = 200,
        )

        // Then
        assertThat(result.items).isEmpty()
        assertThat(result.hasMorePages).isFalse()
    }

    @Test
    fun `extractPage with partial data and more total available respects maxApiLimit`() {
        // Given
        val items = (1..200).toList()

        // When
        val result = Paginator.extractPage(
            allItems = items,
            offset = 190,
            limit = 20,
            totalAvailable = 300,
            maxApiLimit = 200,
        )

        // Then
        assertThat(result.items).isEqualTo(listOf(191, 192, 193, 194, 195, 196, 197, 198, 199, 200))
        assertThat(result.hasMorePages).isFalse()
    }
}
