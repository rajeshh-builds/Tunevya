package echo.music.iad1tya.lyrics

import android.content.Context
import android.util.Log
import android.util.LruCache
import dagger.hilt.android.qualifiers.ApplicationContext
import echo.music.iad1tya.constants.FetchFasterLyricsKey
import echo.music.iad1tya.constants.LyricsProviderOrderKey
import echo.music.iad1tya.db.entities.LyricsEntity.Companion.LYRICS_NOT_FOUND
import echo.music.iad1tya.models.MediaMetadata
import echo.music.iad1tya.playback.LyricsWithProvider
import echo.music.iad1tya.utils.NetworkConnectivityObserver
import echo.music.iad1tya.utils.dataStore
import echo.music.iad1tya.utils.reportException
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

class LyricsHelper
@Inject
constructor(
  @ApplicationContext private val context: Context,
  private val networkConnectivity: NetworkConnectivityObserver,
) {

  private suspend fun resolveLyricsProviders(): List<LyricsProvider> {
    val prefs = runCatching { context.dataStore.data.first() }.getOrNull()
    val savedOrder = prefs?.get(LyricsProviderOrderKey).orEmpty()
    val orderedNames =
      if (savedOrder.isNotBlank()) {
        val custom = LyricsProviderRegistry.deserializeProviderOrder(savedOrder)
        val missing = LyricsProviderRegistry.getDefaultProviderOrder().filter { it !in custom }
        custom + missing
      } else {
        listOf(
          "LrcLib",
          "BetterLyrics",
          "SimpMusic",
          "Kugou",
          "YouTubeSubtitle",
          "YouTubeMusic",
          "YouLyPlus",
          "Paxsenix",
          "Unison",
        )
      }
    return orderedNames
      .mapNotNull { LyricsProviderRegistry.getProviderByName(it) }
      .filter { provider -> runCatching { provider.isEnabled(context) }.getOrDefault(false) }
  }

  private val cache = LruCache<String, List<LyricsResult>>(MAX_CACHE_SIZE)
  private var currentLyricsJob: Job? = null

  suspend fun getLyrics(mediaMetadata: MediaMetadata): LyricsWithProvider {
    currentLyricsJob?.cancel()

    val cached = cache.get(mediaMetadata.id)?.firstOrNull()
    if (cached != null && cached.lyrics.isNotBlank() && cached.lyrics != LYRICS_NOT_FOUND) {
      return LyricsWithProvider(cached.lyrics, cached.providerName)
    }

    val isNetworkAvailable =
      try {
        networkConnectivity.isCurrentlyConnected()
      } catch (e: Exception) {
        true
      }

    if (!isNetworkAvailable) {
      Log.w("TunevyaLyrics", "No network while fetching lyrics for '${mediaMetadata.title}'")
      return LyricsWithProvider(LYRICS_NOT_FOUND, "Unknown")
    }

    val providers = resolveLyricsProviders()
    if (providers.isEmpty()) {
      Log.w("TunevyaLyrics", "No enabled lyrics providers")
      return LyricsWithProvider(LYRICS_NOT_FOUND, "Unknown")
    }

    val fetchFaster = runCatching { context.dataStore.data.first()[FetchFasterLyricsKey] }.getOrNull() ?: true
    val artistStr = mediaMetadata.artists.joinToString { it.name }
    Log.i("TunevyaLyrics", "Fetching lyrics for '${mediaMetadata.title}' by '$artistStr' (providers=${providers.size}, fast=$fetchFaster)")

    return coroutineScope {
      currentLyricsJob = coroutineContext[Job]
      val channel = Channel<LyricsWithProvider?>(providers.size)
      providers.forEach { provider ->
        launch {
          val fetched =
            withTimeoutOrNull(4_500L) {
              try {
                val res =
                  provider.getLyrics(
                    mediaMetadata.id,
                    mediaMetadata.title,
                    artistStr,
                    mediaMetadata.duration,
                    mediaMetadata.album?.title,
                  )
                res.getOrElse { err ->
                  Log.w("TunevyaLyrics", "${provider.name} failed: ${err.message}")
                  reportException(err)
                  null
                }
              } catch (e: Exception) {
                Log.w("TunevyaLyrics", "${provider.name} threw: ${e.message}")
                reportException(e)
                null
              }
            }
          if (!fetched.isNullOrBlank() && fetched != LYRICS_NOT_FOUND) {
            Log.i("TunevyaLyrics", "${provider.name} returned ${fetched.length} chars (synced=${fetched.trimStart().startsWith("[")})")
            channel.send(LyricsWithProvider(fetched, provider.name))
          } else {
            channel.send(null)
          }
        }
      }

      var responses = 0
      val receivedUnsynced = mutableListOf<LyricsWithProvider>()

      while (responses < providers.size) {
        val result = channel.receive()
        responses++
        if (result != null) {
          val isSynced = result.lyrics?.trimStart()?.startsWith("[") == true
          if (isSynced) {
            coroutineContext.cancelChildren()
            return@coroutineScope result
          } else {
            receivedUnsynced.add(result)
          }
        }
      }
      val fallback = receivedUnsynced.firstOrNull()
      if (fallback != null) {
        Log.i("TunevyaLyrics", "Using unsynced lyrics from ${fallback.providerName}")
        return@coroutineScope fallback
      }
      Log.w("TunevyaLyrics", "No lyrics found for '${mediaMetadata.title}'")
      return@coroutineScope LyricsWithProvider(LYRICS_NOT_FOUND, "Unknown")
    }
  }

  suspend fun getAllLyrics(
    mediaId: String,
    songTitle: String,
    songArtists: String,
    duration: Int,
    album: String? = null,
    callback: (LyricsResult) -> Unit,
  ) {
    currentLyricsJob?.cancel()

    val cacheKey = "$songArtists-$songTitle".replace(" ", "")
    cache.get(cacheKey)?.let { results ->
      results.forEach { callback(it) }
      return
    }

    val isNetworkAvailable =
      try {
        networkConnectivity.isCurrentlyConnected()
      } catch (e: Exception) {
        true
      }

    if (!isNetworkAvailable) {
      return
    }

    val allResult = java.util.concurrent.CopyOnWriteArrayList<LyricsResult>()
    val providers = resolveLyricsProviders()
    currentLyricsJob =
      CoroutineScope(SupervisorJob()).launch {
        val jobs =
          providers.mapNotNull { provider ->
            if (provider.isEnabled(context)) {
              launch {
                try {
                  provider.getAllLyrics(mediaId, songTitle, songArtists, duration, album) { lyrics
                    ->
                    val result = LyricsResult(provider.name, lyrics)
                    allResult += result
                    callback(result)
                  }
                } catch (e: Exception) {
                  reportException(e)
                }
              }
            } else null
          }
        jobs.forEach { it.join() }
        cache.put(cacheKey, allResult.toList())
      }

    currentLyricsJob?.join()
  }

  fun cancelCurrentLyricsJob() {
    currentLyricsJob?.cancel()
    currentLyricsJob = null
  }

  companion object {
    private const val MAX_CACHE_SIZE = 3
  }
}

data class LyricsResult(
  val providerName: String,
  val lyrics: String,
)
