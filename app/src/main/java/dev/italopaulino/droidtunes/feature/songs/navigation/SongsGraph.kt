package dev.italopaulino.droidtunes.feature.songs.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.navigation
import dev.italopaulino.droidtunes.feature.songs.presentation.SongsRoot

fun NavGraphBuilder.songsGraph(
    onNavigateToPlayer: (Long, Long) -> Unit,
    onNavigateToAlbum: (Long) -> Unit,
) {
    navigation<SongsGraphRoute>(startDestination = SongsRoute) {
        composable<SongsRoute> {
            SongsRoot(
                onNavigateToPlayer = { song ->
                    onNavigateToPlayer(song.collectionId, song.trackId)
                },
                onNavigateToAlbum = onNavigateToAlbum,
            )
        }
    }
}
