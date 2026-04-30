package dev.italopaulino.droidtunes.feature.album.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import dev.italopaulino.droidtunes.feature.album.presentation.AlbumRoot

fun NavGraphBuilder.albumGraph(
    onNavigateBack: () -> Unit,
    onNavigateToPlayer: (Long, Long) -> Unit,
) {
    composable<AlbumRoute> {
        AlbumRoot(
            onNavigateBack = onNavigateBack,
            onNavigateToPlayer = onNavigateToPlayer,
        )
    }
}
