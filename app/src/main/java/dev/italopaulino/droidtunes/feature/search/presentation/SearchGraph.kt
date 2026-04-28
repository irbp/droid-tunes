package dev.italopaulino.droidtunes.feature.search.presentation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.navigation

fun NavGraphBuilder.searchGraph(
    onNavigateToPlayer: (Long, Long) -> Unit,
    onNavigateToAlbum: (Long) -> Unit,
) {
    navigation<SearchGraphRoute>(startDestination = SearchRoute) {
        composable<SearchRoute> {
            SearchRoot(
                onNavigateToPlayer = { song ->
                    onNavigateToPlayer(song.collectionId, song.trackId)
                },
                onNavigateToAlbum = onNavigateToAlbum,
            )
        }
    }
}
