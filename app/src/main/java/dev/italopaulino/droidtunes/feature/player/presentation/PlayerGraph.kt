package dev.italopaulino.droidtunes.feature.player.presentation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.navDeepLink

fun NavGraphBuilder.playerGraph(
    onNavigateBack: () -> Unit,
    onNavigateToAlbum: (Long) -> Unit,
) {
    composable<PlayerRoute>(
        deepLinks = listOf(
            navDeepLink<PlayerRoute>(basePath = "droidtunes://player"),
        ),
    ) {
        PlayerRoot(
            onNavigateBack = onNavigateBack,
            onNavigateToAlbum = onNavigateToAlbum,
        )
    }
}
