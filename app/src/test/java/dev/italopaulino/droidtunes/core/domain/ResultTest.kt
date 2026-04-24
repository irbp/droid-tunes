package dev.italopaulino.droidtunes.core.domain

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isNull
import org.junit.Test

class ResultTest {

    @Test
    fun `map transforms success value`() {
        val result = Result.Success(1).map { it * 2 }

        assertThat(result).isEqualTo(Result.Success(2))
    }

    @Test
    fun `map preserves error`() {
        val error = DataError.Network.BAD_REQUEST
        val result = Result.Error(error).map { it }

        assertThat(result).isEqualTo(Result.Error(error))
    }

    @Test
    fun `onSuccess executes action on success`() {
        var captured: Int? = null
        val result = Result.Success(42)

        result.onSuccess { captured = it }

        assertThat(captured).isEqualTo(42)
    }

    @Test
    fun `onSuccess does nothing on error`() {
        var captured: DataError? = null
        val result = Result.Error(DataError.Network.BAD_REQUEST)

        result.onSuccess { captured = it as DataError }

        assertThat(captured).isNull()
    }

    @Test
    fun `onFailure executes action on error`() {
        var captured: DataError? = null
        val result = Result.Error(DataError.Network.BAD_REQUEST)

        result.onFailure { captured = it }

        assertThat(captured).isEqualTo(DataError.Network.BAD_REQUEST)
    }

    @Test
    fun `onFailure does nothing on success`() {
        var captured: DataError? = null
        val result = Result.Success(42)

        result.onFailure { captured = it }

        assertThat(captured).isNull()
    }

    @Test
    fun `asEmptyResult discards success data`() {
        val result = Result.Success(42).asEmptyResult()

        assertThat(result).isEqualTo(Result.Success(Unit))
    }

    @Test
    fun `asEmptyResult preserves error`() {
        val error = DataError.Network.SERVER_ERROR
        val result = Result.Error(error).asEmptyResult()

        assertThat(result).isEqualTo(Result.Error(error))
    }
}
