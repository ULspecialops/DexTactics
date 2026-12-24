package com.example.ui.components

import android.app.ActivityManager
import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import coil.imageLoader
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.size.Precision
import com.example.domain.artworkUrlFor
import java.util.Collections

/**
 * Shared pixel-crisp sprite request builder & RAM-aware prefetch pipeline.
 *
 * - Normalizes memory cache keys into size buckets so identical sprites shown in lists,
 *   Living Dex grids, Battle HUDs, and Locator sheets share cache entries cleanly.
 * - Prefetches upcoming rows ahead of scroll without flooding low-RAM devices.
 */
object SpriteRequestFactory {

    enum class SizeBucket(val px: Int, val tag: String) {
        ICON(96, "s96"),
        CARD(160, "s160"),
        STAGE(256, "s256")
    }

    private val recentlyEnqueued: MutableSet<String> =
        Collections.synchronizedSet(LinkedHashSet<String>())

    private const val MAX_TRACKED_PREFETCH = 240

    fun isLowRamDevice(context: Context): Boolean {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        return runCatching { am?.isLowRamDevice ?: false }.getOrDefault(false)
    }

    fun cacheKeyFor(pokemonId: Int, shiny: Boolean, bucket: SizeBucket): String =
        "pk_${pokemonId}_${if (shiny) "sh" else "nm"}_${bucket.tag}"

    fun buildRequest(
        context: Context,
        pokemonId: Int,
        shiny: Boolean = false,
        bucket: SizeBucket = SizeBucket.ICON
    ): ImageRequest {
        val url = artworkUrlFor(pokemonId, shiny)
        val key = cacheKeyFor(pokemonId, shiny, bucket)
        return ImageRequest.Builder(context)
            .data(url)
            .memoryCacheKey(key)
            .diskCacheKey("pk_disk_${pokemonId}_${if (shiny) "sh" else "nm"}")
            .size(bucket.px)
            .precision(Precision.INEXACT)
            .crossfade(false)
            .memoryCachePolicy(CachePolicy.ENABLED)
            .diskCachePolicy(CachePolicy.ENABLED)
            .build()
    }

    /**
     * Non-blocking background prefetch for upcoming Dex rows, Battle parties, or Tile encounters.
     */
    fun prefetchIds(
        context: Context,
        pokemonIds: Collection<Int>,
        shiny: Boolean = false,
        bucket: SizeBucket = SizeBucket.ICON
    ) {
        if (pokemonIds.isEmpty()) return
        val maxBatch = if (isLowRamDevice(context)) 8 else 24
        val loader = context.imageLoader
        var count = 0
        for (id in pokemonIds) {
            if (id <= 0) continue
            if (count >= maxBatch) break
            val key = cacheKeyFor(id, shiny, bucket)
            val shouldEnqueue = synchronized(recentlyEnqueued) {
                if (recentlyEnqueued.contains(key)) {
                    false
                } else {
                    if (recentlyEnqueued.size >= MAX_TRACKED_PREFETCH) {
                        val iter = recentlyEnqueued.iterator()
                        if (iter.hasNext()) {
                            iter.next()
                            iter.remove()
                        }
                    }
                    recentlyEnqueued.add(key)
                    true
                }
            }
            if (!shouldEnqueue) continue
            loader.enqueue(buildRequest(context, id, shiny, bucket))
            count++
        }
    }

    fun clearPrefetchTracker() {
        recentlyEnqueued.clear()
    }
}

@Composable
fun rememberSpriteRequest(
    pokemonId: Int,
    shiny: Boolean = false,
    bucket: SpriteRequestFactory.SizeBucket = SpriteRequestFactory.SizeBucket.ICON
): ImageRequest {
    val context = LocalContext.current
    return remember(context, pokemonId, shiny, bucket) {
        SpriteRequestFactory.buildRequest(context, pokemonId, shiny, bucket)
    }
}
