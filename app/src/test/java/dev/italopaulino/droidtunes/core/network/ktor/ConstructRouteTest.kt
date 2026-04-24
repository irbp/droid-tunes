package dev.italopaulino.droidtunes.core.network.ktor

import assertk.assertThat
import assertk.assertions.isEqualTo
import org.junit.Test

class ConstructRouteTest {

    @Test
    fun `constructRoute with https url returns unchanged`() {
        val route = "https://api.example.com/test"

        val result = constructRoute(route)

        assertThat(result).isEqualTo("https://api.example.com/test")
    }

    @Test
    fun `constructRoute with http url returns unchanged`() {
        val route = "http://api.example.com/test"

        val result = constructRoute(route)

        assertThat(result).isEqualTo("http://api.example.com/test")
    }

    @Test
    fun `constructRoute with leading slash prepends base url`() {
        val route = "/search"

        val result = constructRoute(route)

        assertThat(result).isEqualTo("https://itunes.apple.com/search")
    }

    @Test
    fun `constructRoute without leading slash prepends base url and slash`() {
        val route = "search"

        val result = constructRoute(route)

        assertThat(result).isEqualTo("https://itunes.apple.com/search")
    }
}
