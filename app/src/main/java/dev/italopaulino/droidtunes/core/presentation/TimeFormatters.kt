package dev.italopaulino.droidtunes.core.presentation

import java.util.Locale
import java.util.concurrent.TimeUnit

private const val SECONDS_PER_MINUTE = 60
private const val MILLISECONDS_HALF_SECOND = 500L

fun Long.formatDuration(): String {
    val roundedMs = this + MILLISECONDS_HALF_SECOND
    val minutes = TimeUnit.MILLISECONDS.toMinutes(roundedMs)
    val seconds = TimeUnit.MILLISECONDS.toSeconds(roundedMs) % SECONDS_PER_MINUTE
    return String.format(Locale.getDefault(), "%d:%02d", minutes, seconds)
}
