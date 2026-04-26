package dev.italopaulino.droidtunes.feature.album.presentation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable

fun NavGraphBuilder.albumGraph(onNavigateBack: () -> Unit) {
    composable<AlbumRoute> {
        AlbumRoot(onNavigateBack = onNavigateBack)
    }
}
