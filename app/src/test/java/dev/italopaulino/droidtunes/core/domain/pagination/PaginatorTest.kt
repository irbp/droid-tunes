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
        val limit = Paginator.calculateApiLimit(offset = 20, pageSize = 20, maxApiLimit = 200)

        assertThat(limit).isEqualTo(40)
    }

    @Test
    fun `calculateApiLimit respects maxApiLimit`() {
        val limit = Paginator.calculateApiLimit(offset = 190, pageSize = 20, maxApiLimit = 200)

        assertThat(limit).isEqualTo(200)
    }

    @Test
    fun `calculateApiLimit with zero offset`() {
        val limit = Paginator.calculateApiLimit(offset = 0, pageSize = 20, maxApiLimit = 200)

        assertThat(limit).isEqualTo(20)
    }

    @Test
    fun `extractPage returns correct slice`() {
        val items = (1..10).toList()

        val result = Paginator.extractPage(
            allItems = items,
            offset = 2,
            limit = 3,
            totalAvailable = 10,
            maxApiLimit = 200,
        )

        assertThat(result.items).isEqualTo(listOf(3, 4, 5))
        assertThat(result.hasMorePages).isTrue()
    }

    @Test
    fun `extractPage last page has no more pages`() {
        val items = (1..10).toList()

        val result = Paginator.extractPage(
            allItems = items,
            offset = 8,
            limit = 5,
            totalAvailable = 10,
            maxApiLimit = 200,
        )

        assertThat(result.items).isEqualTo(listOf(9, 10))
        assertThat(result.hasMorePages).isFalse()
    }

    @Test
    fun `extractPage empty when offset exceeds items`() {
        val items = (1..5).toList()

        val result = Paginator.extractPage(
            allItems = items,
            offset = 10,
            limit = 5,
            totalAvailable = 5,
            maxApiLimit = 200,
        )

        assertThat(result.items).isEmpty()
        assertThat(result.hasMorePages).isFalse()
    }

    @Test
    fun `extractPage hasMorePages when more available than returned`() {
        val items = (1..20).toList()

        val result = Paginator.extractPage(
            allItems = items,
            offset = 0,
            limit = 10,
            totalAvailable = 50,
            maxApiLimit = 200,
        )

        assertThat(result.items).hasSize(10)
        assertThat(result.hasMorePages).isTrue()
    }

    @Test
    fun `extractPage hasMorePages false when total equals offset plus items`() {
        val items = (1..20).toList()

        val result = Paginator.extractPage(
            allItems = items,
            offset = 0,
            limit = 20,
            totalAvailable = 20,
            maxApiLimit = 200,
        )

        assertThat(result.items).hasSize(20)
        assertThat(result.hasMorePages).isFalse()
    }

    @Test
    fun `extractPage hasMorePages false when offset reaches maxApiLimit`() {
        val items = (1..200).toList()

        val result = Paginator.extractPage(
            allItems = items,
            offset = 200,
            limit = 20,
            totalAvailable = 300,
            maxApiLimit = 200,
        )

        assertThat(result.items).isEmpty()
        assertThat(result.hasMorePages).isFalse()
    }

    @Test
    fun `extractPage hasMorePages false when offset exceeds maxApiLimit`() {
        val items = (1..200).toList()

        val result = Paginator.extractPage(
            allItems = items,
            offset = 220,
            limit = 20,
            totalAvailable = 300,
            maxApiLimit = 200,
        )

        assertThat(result.items).isEmpty()
        assertThat(result.hasMorePages).isFalse()
    }

    @Test
    fun `extractPage with partial data and more total available respects maxApiLimit`() {
        val items = (1..200).toList()

        val result = Paginator.extractPage(
            allItems = items,
            offset = 190,
            limit = 20,
            totalAvailable = 300,
            maxApiLimit = 200,
        )

        assertThat(result.items).isEqualTo(listOf(191, 192, 193, 194, 195, 196, 197, 198, 199, 200))
        assertThat(result.hasMorePages).isFalse()
    }
}
