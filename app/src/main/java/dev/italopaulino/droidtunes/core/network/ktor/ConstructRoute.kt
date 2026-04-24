package dev.italopaulino.droidtunes.core.network.ktor

import dev.italopaulino.droidtunes.BuildConfig

fun constructRoute(route: String): String {
    return when {
        route.startsWith("http://") || route.startsWith("https://") -> route
        route.startsWith("/") -> BuildConfig.BASE_URL + route
        else -> BuildConfig.BASE_URL + "/$route"
    }
}
