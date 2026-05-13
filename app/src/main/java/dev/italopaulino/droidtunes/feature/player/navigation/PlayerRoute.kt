package dev.italopaulino.droidtunes.feature.player.navigation

import kotlinx.serialization.Serializable

@Serializable
data class PlayerRoute(
    val collectionId: Long,
    val trackId: Long,
    val forceRestart: Boolean = false,
)
