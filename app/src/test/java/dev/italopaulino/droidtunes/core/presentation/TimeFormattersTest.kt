package dev.italopaulino.droidtunes.core.presentation

import assertk.assertThat
import assertk.assertions.isEqualTo
import org.junit.Test

class TimeFormattersTest {
    @Test
    fun `zero milliseconds formats as 0-00`() {
        assertThat(0L.formatDuration()).isEqualTo("0:00")
    }

    @Test
    fun `499 milliseconds rounds down to 0-00`() {
        assertThat(499L.formatDuration()).isEqualTo("0:00")
    }

    @Test
    fun `500 milliseconds rounds up to 0-01`() {
        assertThat(500L.formatDuration()).isEqualTo("0:01")
    }

    @Test
    fun `999 milliseconds rounds up to 0-01`() {
        assertThat(999L.formatDuration()).isEqualTo("0:01")
    }

    @Test
    fun `1000 milliseconds formats as 0-01`() {
        assertThat(1000L.formatDuration()).isEqualTo("0:01")
    }

    @Test
    fun `1499 milliseconds rounds down to 0-01`() {
        assertThat(1499L.formatDuration()).isEqualTo("0:01")
    }

    @Test
    fun `1500 milliseconds rounds up to 0-02`() {
        assertThat(1500L.formatDuration()).isEqualTo("0:02")
    }

    @Test
    fun `59000 milliseconds formats as 0-59`() {
        assertThat(59000L.formatDuration()).isEqualTo("0:59")
    }

    @Test
    fun `59500 milliseconds rounds up to 1-00`() {
        assertThat(59500L.formatDuration()).isEqualTo("1:00")
    }

    @Test
    fun `60000 milliseconds formats as 1-00`() {
        assertThat(60000L.formatDuration()).isEqualTo("1:00")
    }

    @Test
    fun `60500 milliseconds rounds up to 1-01`() {
        assertThat(60500L.formatDuration()).isEqualTo("1:01")
    }

    @Test
    fun `negative milliseconds formats as 0-00`() {
        assertThat((-100L).formatDuration()).isEqualTo("0:00")
    }

    @Test
    fun `large duration formats correctly`() {
        assertThat(3661500L.formatDuration()).isEqualTo("61:02")
    }
}
