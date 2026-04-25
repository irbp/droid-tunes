package dev.italopaulino.droidtunes.core.presentation

import dev.italopaulino.droidtunes.R
import dev.italopaulino.droidtunes.core.domain.DataError

@Suppress("CyclomaticComplexMethod")
fun DataError.toUiText(): UiText =
    when (this) {
        DataError.Network.BAD_REQUEST -> UiText.StringResource(R.string.error_unknown)
        DataError.Network.REQUEST_TIMEOUT -> UiText.StringResource(R.string.error_request_timeout)
        DataError.Network.UNAUTHORIZED -> UiText.StringResource(R.string.error_unknown)
        DataError.Network.FORBIDDEN -> UiText.StringResource(R.string.error_unknown)
        DataError.Network.NOT_FOUND -> UiText.StringResource(R.string.error_unknown)
        DataError.Network.CONFLICT -> UiText.StringResource(R.string.error_unknown)
        DataError.Network.TOO_MANY_REQUESTS -> UiText.StringResource(R.string.error_unknown)
        DataError.Network.NO_INTERNET -> UiText.StringResource(R.string.error_no_internet)
        DataError.Network.PAYLOAD_TOO_LARGE -> UiText.StringResource(R.string.error_unknown)
        DataError.Network.SERVER_ERROR -> UiText.StringResource(R.string.error_server)
        DataError.Network.SERVICE_UNAVAILABLE -> UiText.StringResource(R.string.error_server)
        DataError.Network.SERIALIZATION -> UiText.StringResource(R.string.error_unknown)
        DataError.Network.UNKNOWN -> UiText.StringResource(R.string.error_unknown)
        DataError.Local.DISK_FULL -> UiText.StringResource(R.string.error_disk_full)
        DataError.Local.NOT_FOUND -> UiText.StringResource(R.string.error_unknown)
        DataError.Local.UNKNOWN -> UiText.StringResource(R.string.error_unknown)
    }
