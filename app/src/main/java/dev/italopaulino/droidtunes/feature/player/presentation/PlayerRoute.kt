package dev.italopaulino.droidtunes.feature.player.presentation

import kotlinx.serialization.Serializable

@Serializable
data class PlayerRoute(
    val collectionId: Long,
    val trackId: Long,
)
