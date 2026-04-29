package dev.italopaulino.droidtunes.core.network.ktor

import assertk.assertThat
import assertk.assertions.isEqualTo
import org.junit.Test

class ConstructRouteTest {
    @Test
    fun `constructRoute with https url returns unchanged`() {
        // Given
        val route = "https://api.example.com/test"

        // When
        val result = constructRoute(route)

        // Then
        assertThat(result).isEqualTo("https://api.example.com/test")
    }

    @Test
    fun `constructRoute with http url returns unchanged`() {
        // Given
        val route = "http://api.example.com/test"

        // When
        val result = constructRoute(route)

        // Then
        assertThat(result).isEqualTo("http://api.example.com/test")
    }

    @Test
    fun `constructRoute with leading slash prepends base url`() {
        // Given
        val route = "/search"

        // When
        val result = constructRoute(route)

        // Then
        assertThat(result).isEqualTo("https://itunes.apple.com/search")
    }

    @Test
    fun `constructRoute without leading slash prepends base url and slash`() {
        // Given
        val route = "search"

        // When
        val result = constructRoute(route)

        // Then
        assertThat(result).isEqualTo("https://itunes.apple.com/search")
    }
}
