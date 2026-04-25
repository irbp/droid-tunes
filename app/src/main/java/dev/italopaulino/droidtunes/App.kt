package dev.italopaulino.droidtunes

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import dev.italopaulino.droidtunes.di.appModule
import dev.italopaulino.droidtunes.feature.search.presentation.SearchRoot
import dev.italopaulino.droidtunes.navigation.SearchRoute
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
            val snackbarHostState = remember { SnackbarHostState() }

            Scaffold(
                modifier = modifier.fillMaxSize(),
                snackbarHost = { SnackbarHost(snackbarHostState) },
            ) { innerPadding ->
                NavHost(
                    navController = navController,
                    startDestination = SearchRoute,
                    modifier = Modifier.padding(innerPadding),
                ) {
                    composable<SearchRoute> {
                        SearchRoot(
                            onNavigateToPlayer = { /* TODO */ },
                        )
                    }
                }
            }
        }
    }
}
