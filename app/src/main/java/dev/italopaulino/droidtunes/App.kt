package dev.italopaulino.droidtunes

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.rememberNavController
import dev.italopaulino.droidtunes.di.appModule
import dev.italopaulino.droidtunes.feature.album.presentation.AlbumRoute
import dev.italopaulino.droidtunes.feature.album.presentation.albumGraph
import dev.italopaulino.droidtunes.feature.search.presentation.SearchGraphRoute
import dev.italopaulino.droidtunes.feature.search.presentation.searchGraph
import dev.italopaulino.droidtunes.ui.theme.DroidTunesTheme
import org.koin.compose.KoinApplication
import org.koin.dsl.koinConfiguration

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
                startDestination = SearchGraphRoute,
                modifier = modifier,
            ) {
                searchGraph(
                    onNavigateToPlayer = { /* TODO */ },
                    onNavigateToAlbum = { collectionId ->
                        navController.navigate(AlbumRoute(collectionId))
                    },
                )
                albumGraph(
                    onNavigateBack = { navController.popBackStack() },
                )
            }
        }
    }
}
