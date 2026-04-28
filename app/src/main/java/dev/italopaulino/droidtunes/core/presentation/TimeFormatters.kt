package dev.italopaulino.droidtunes.core.presentation

import java.util.Locale
import java.util.concurrent.TimeUnit

private const val SECONDS_PER_MINUTE = 60

fun Long.formatDuration(): String {
    val minutes = TimeUnit.MILLISECONDS.toMinutes(this)
    val seconds = TimeUnit.MILLISECONDS.toSeconds(this) % SECONDS_PER_MINUTE
    return String.format(Locale.getDefault(), "%d:%02d", minutes, seconds)
}
