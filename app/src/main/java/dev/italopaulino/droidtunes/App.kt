package dev.italopaulino.droidtunes

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.rememberNavController
import dev.italopaulino.droidtunes.di.appModule
import dev.italopaulino.droidtunes.feature.album.navigation.AlbumRoute
import dev.italopaulino.droidtunes.feature.album.navigation.albumGraph
import dev.italopaulino.droidtunes.feature.player.navigation.PlayerRoute
import dev.italopaulino.droidtunes.feature.player.navigation.playerGraph
import dev.italopaulino.droidtunes.feature.songs.navigation.SongsGraphRoute
import dev.italopaulino.droidtunes.feature.songs.navigation.songsGraph
import dev.italopaulino.droidtunes.ui.theme.DroidTunesTheme
import org.koin.compose.KoinApplication
import org.koin.dsl.koinConfiguration

private fun NavController.navigateToPlayer(
    collectionId: Long,
    trackId: Long,
) {
    navigate(PlayerRoute(collectionId, trackId, forceRestart = true)) {
        popUpTo<PlayerRoute> { inclusive = true }
        launchSingleTop = true
    }
}

@Composable
fun App(modifier: Modifier = Modifier) {
    KoinApplication(
        configuration = koinConfiguration {
            modules(appModule)
        },
    ) {
        DroidTunesTheme {
            val navController = rememberNavController()

            NavHost(
                navController = navController,
                startDestination = SongsGraphRoute,
                modifier = modifier,
                enterTransition = {
                    slideIntoContainer(
                        AnimatedContentTransitionScope.SlideDirection.Left,
                        animationSpec = tween(300),
                    )
                },
                exitTransition = {
                    slideOutOfContainer(
                        AnimatedContentTransitionScope.SlideDirection.Left,
                        animationSpec = tween(300),
                    )
                },
                popEnterTransition = {
                    slideIntoContainer(
                        AnimatedContentTransitionScope.SlideDirection.Right,
                        animationSpec = tween(300),
                    )
                },
                popExitTransition = {
                    slideOutOfContainer(
                        AnimatedContentTransitionScope.SlideDirection.Right,
                        animationSpec = tween(300),
                    )
                },
            ) {
                songsGraph(
                    onNavigateToPlayer = { collectionId, trackId ->
                        navController.navigateToPlayer(collectionId, trackId)
                    },
                    onNavigateToAlbum = { collectionId ->
                        navController.navigate(AlbumRoute(collectionId))
                    },
                )
                albumGraph(
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateToPlayer = { collectionId, trackId ->
                        navController.navigateToPlayer(collectionId, trackId)
                    },
                )
                playerGraph(
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateToAlbum = { collectionId ->
                        navController.navigate(AlbumRoute(collectionId))
                    },
                )
            }
        }
    }
}
