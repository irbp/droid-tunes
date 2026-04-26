package dev.italopaulino.droidtunes.feature.search.presentation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.navigation

fun NavGraphBuilder.searchGraph(onNavigateToPlayer: (String) -> Unit) {
    navigation<SearchGraphRoute>(startDestination = SearchRoute) {
        composable<SearchRoute> {
            SearchRoot(
                onNavigateToPlayer = { songUi ->
                    onNavigateToPlayer(songUi.trackId.toString())
                },
            )
        }
    }
}
