package dev.italopaulino.droidtunes.core.cache

import android.content.Context
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache

object MediaCache {
    private const val MAX_CACHE_BYTES = 100L * 1024 * 1024 // 100 MB
    private const val CACHE_DIR_NAME = "exoplayer"

    @Volatile
    private var instance: SimpleCache? = null

    fun getInstance(context: Context): SimpleCache =
        instance ?: synchronized(this) {
            instance ?: createCache(context.applicationContext).also { instance = it }
        }

    private fun createCache(context: Context): SimpleCache {
        val cacheDir = context.cacheDir.resolve(CACHE_DIR_NAME)
        if (!cacheDir.exists()) {
            cacheDir.mkdirs()
        }
        val evictor = LeastRecentlyUsedCacheEvictor(MAX_CACHE_BYTES)
        val databaseProvider = StandaloneDatabaseProvider(context)
        return SimpleCache(cacheDir, evictor, databaseProvider)
    }

    fun release() {
        synchronized(this) {
            instance?.release()
            instance = null
        }
    }
}
