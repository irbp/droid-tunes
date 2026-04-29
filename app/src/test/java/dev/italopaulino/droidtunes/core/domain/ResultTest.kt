package dev.italopaulino.droidtunes.core.domain

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isNull
import org.junit.Test

class ResultTest {
    @Test
    fun `map transforms success value`() {
        // Given
        val result = Result.Success(1)

        // When
        val mapped = result.map { it * 2 }

        // Then
        assertThat(mapped).isEqualTo(Result.Success(2))
    }

    @Test
    fun `map preserves error`() {
        // Given
        val error = DataError.Network.BAD_REQUEST
        val result = Result.Error(error)

        // When
        val mapped = result.map { it }

        // Then
        assertThat(mapped).isEqualTo(Result.Error(error))
    }

    @Test
    fun `onSuccess executes action on success`() {
        // Given
        var captured: Int? = null
        val result = Result.Success(42)

        // When
        result.onSuccess { captured = it }

        // Then
        assertThat(captured).isEqualTo(42)
    }

    @Test
    fun `onSuccess does nothing on error`() {
        // Given
        var captured: DataError? = null
        val result = Result.Error(DataError.Network.BAD_REQUEST)

        // When
        result.onSuccess { captured = it as DataError }

        // Then
        assertThat(captured).isNull()
    }

    @Test
    fun `onFailure executes action on error`() {
        // Given
        var captured: DataError? = null
        val result = Result.Error(DataError.Network.BAD_REQUEST)

        // When
        result.onFailure { captured = it }

        // Then
        assertThat(captured).isEqualTo(DataError.Network.BAD_REQUEST)
    }

    @Test
    fun `onFailure does nothing on success`() {
        // Given
        var captured: DataError? = null
        val result = Result.Success(42)

        // When
        result.onFailure { captured = it }

        // Then
        assertThat(captured).isNull()
    }

    @Test
    fun `asEmptyResult discards success data`() {
        // Given
        val result = Result.Success(42)

        // When
        val empty = result.asEmptyResult()

        // Then
        assertThat(empty).isEqualTo(Result.Success(Unit))
    }

    @Test
    fun `asEmptyResult preserves error`() {
        // Given
        val error = DataError.Network.SERVER_ERROR
        val result = Result.Error(error)

        // When
        val empty = result.asEmptyResult()

        // Then
        assertThat(empty).isEqualTo(Result.Error(error))
    }
}
