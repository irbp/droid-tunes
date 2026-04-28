package dev.italopaulino.droidtunes.feature.player.presentation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable

fun NavGraphBuilder.playerGraph(onNavigateBack: () -> Unit) {
    composable<PlayerRoute> {
        PlayerRoot(onNavigateBack = onNavigateBack)
    }
}
