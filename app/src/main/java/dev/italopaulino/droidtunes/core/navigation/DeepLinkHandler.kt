package dev.italopaulino.droidtunes.core.navigation

import android.net.Uri
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

class DeepLinkHandler {
    private val _deepLinks = MutableSharedFlow<Uri>(extraBufferCapacity = 1)
    val deepLinks: SharedFlow<Uri> = _deepLinks.asSharedFlow()

    fun handle(uri: Uri) {
        _deepLinks.tryEmit(uri)
    }
}
