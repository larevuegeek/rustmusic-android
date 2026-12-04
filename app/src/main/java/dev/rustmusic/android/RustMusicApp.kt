package dev.rustmusic.android

import android.app.Application
import android.content.Context
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.disk.DiskCache
import coil3.disk.directory
import coil3.memory.MemoryCache
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import coil3.request.crossfade
import dev.rustmusic.android.data.ApiClient
import dev.rustmusic.android.data.Repository
import dev.rustmusic.android.data.SessionStore
import dev.rustmusic.android.playback.PlayerConnection

/** Les objets partagés de l'application (pas de framework d'injection : il y en a peu). */
class AppContainer(context: Context) {
    val store = SessionStore(context)
    val client = ApiClient(store)
    val repository = Repository(client, store)
    val player = PlayerConnection(context, repository, client, store)
}

class RustMusicApp : Application(), SingletonImageLoader.Factory {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }

    override fun newImageLoader(context: PlatformContext): ImageLoader =
        ImageLoader.Builder(context)
            .components { add(OkHttpNetworkFetcherFactory(callFactory = { container.client.http })) }
            .memoryCache { MemoryCache.Builder().maxSizePercent(context, 0.25).build() }
            .diskCache {
                DiskCache.Builder()
                    .directory(context.cacheDir.resolve("covers"))
                    .maxSizeBytes(256L * 1024 * 1024)
                    .build()
            }
            .crossfade(true)
            .build()
}

val Context.app: AppContainer get() = (applicationContext as RustMusicApp).container
