package com.example.domain

import kotlin.math.floor

/**
 * Linear-time spatial-grid pin clustering engine (pure Kotlin, zero Android imports).
 * Collapses dense pins into crisp cluster badges at wide zoom levels and cleanly splits them
 * apart when zoomed in, avoiding O(n²) distance loops during camera pans.
 */
sealed class AtlasPinClusterItem {
    abstract val screenX: Float
    abstract val screenY: Float

    data class Single(
        val pin: TtrpgPin,
        override val screenX: Float,
        override val screenY: Float
    ) : AtlasPinClusterItem()

    data class Cluster(
        val id: String,
        val members: List<TtrpgPin>,
        val leadPin: TtrpgPin,
        override val screenX: Float,
        override val screenY: Float,
        val centerTileX: Float = if (members.isEmpty()) 0f else members.sumOf { it.tileX }.toFloat() / members.size,
        val centerTileY: Float = if (members.isEmpty()) 0f else members.sumOf { it.tileY }.toFloat() / members.size
    ) : AtlasPinClusterItem() {
        val count: Int get() = members.size
    }
}

object AtlasPinClusterer {

    /**
     * Groups visible pins into grid buckets of [cellPx] screen pixels.
     * When [scale] >= [splitThresholdScale], clustering automatically disables so every pin shows cleanly.
     */
    fun cluster(
        pins: List<TtrpgPin>,
        tileW: Float,
        tileH: Float,
        imgLeft: Float,
        imgTop: Float,
        scale: Float,
        cellPx: Float = 56f,
        splitThresholdScale: Float = 2.05f,
        selectedPinId: String? = null
    ): List<AtlasPinClusterItem> {
        if (pins.isEmpty()) return emptyList()
        if (scale >= splitThresholdScale || cellPx <= 1f || tileW <= 0f || tileH <= 0f) {
            return pins.map { pin ->
                AtlasPinClusterItem.Single(
                    pin = pin,
                    screenX = imgLeft + (pin.tileX + 0.5f) * tileW,
                    screenY = imgTop + (pin.tileY + 0.5f) * tileH
                )
            }
        }

        val buckets = LinkedHashMap<Long, MutableList<TtrpgPin>>(pins.size)
        val result = ArrayList<AtlasPinClusterItem>(pins.size)
        for (i in pins.indices) {
            val pin = pins[i]
            val sx = imgLeft + (pin.tileX + 0.5f) * tileW
            val sy = imgTop + (pin.tileY + 0.5f) * tileH
            // Keep selected pin unclustered so the active inspector target stays visible
            if (pin.id == selectedPinId || pin.category == TtrpgPinCategory.LEAGUE) {
                result.add(AtlasPinClusterItem.Single(pin, sx, sy))
                continue
            }
            val bx = floor(sx / cellPx).toInt()
            val by = floor(sy / cellPx).toInt()
            val key = (bx.toLong() shl 32) or (by.toLong() and 0xFFFFFFFFL)
            val list = buckets[key]
            if (list == null) {
                buckets[key] = mutableListOf(pin)
            } else {
                list.add(pin)
            }
        }

        buckets.forEach { (key, list) ->
            if (list.size == 1) {
                val pin = list[0]
                result.add(
                    AtlasPinClusterItem.Single(
                        pin = pin,
                        screenX = imgLeft + (pin.tileX + 0.5f) * tileW,
                        screenY = imgTop + (pin.tileY + 0.5f) * tileH
                    )
                )
            } else {
                var sumTileX = 0f
                var sumTileY = 0f
                var lead = list[0]
                for (m in list) {
                    sumTileX += m.tileX
                    sumTileY += m.tileY
                    if (categoryPriority(m.category) > categoryPriority(lead.category)) {
                        lead = m
                    }
                }
                val avgTileX = sumTileX / list.size
                val avgTileY = sumTileY / list.size
                result.add(
                    AtlasPinClusterItem.Cluster(
                        id = "cluster_$key",
                        members = list,
                        leadPin = lead,
                        screenX = imgLeft + (avgTileX + 0.5f) * tileW,
                        screenY = imgTop + (avgTileY + 0.5f) * tileH,
                        centerTileX = avgTileX,
                        centerTileY = avgTileY
                    )
                )
            }
        }
        return result
    }

    /**
     * World/tile-space clustering helper returning ONLY multi-pin [AtlasPinClusterItem.Cluster]
     * buckets (size >= 2), avoiding discarded [AtlasPinClusterItem.Single] wrapper allocations
     * when callers render unclustered pins independently.
     */
    fun clusterInTileSpace(
        pins: List<TtrpgPin>,
        cellTiles: Float,
        selectedPinId: String? = null
    ): List<AtlasPinClusterItem.Cluster> {
        if (pins.size < 2 || cellTiles <= 0f) return emptyList()
        val buckets = LinkedHashMap<Long, MutableList<TtrpgPin>>(pins.size)
        for (i in pins.indices) {
            val pin = pins[i]
            if (pin.id == selectedPinId || pin.category == TtrpgPinCategory.LEAGUE) continue
            val bx = floor((pin.tileX + 0.5f) / cellTiles).toInt()
            val by = floor((pin.tileY + 0.5f) / cellTiles).toInt()
            val key = (bx.toLong() shl 32) or (by.toLong() and 0xFFFFFFFFL)
            val list = buckets[key]
            if (list == null) {
                buckets[key] = mutableListOf(pin)
            } else {
                list.add(pin)
            }
        }
        val clusters = ArrayList<AtlasPinClusterItem.Cluster>()
        buckets.forEach { (key, list) ->
            if (list.size < 2) return@forEach
            var sumTileX = 0f
            var sumTileY = 0f
            var lead = list[0]
            for (m in list) {
                sumTileX += m.tileX
                sumTileY += m.tileY
                if (categoryPriority(m.category) > categoryPriority(lead.category)) {
                    lead = m
                }
            }
            val avgTileX = sumTileX / list.size
            val avgTileY = sumTileY / list.size
            clusters.add(
                AtlasPinClusterItem.Cluster(
                    id = "cluster_$key",
                    members = list,
                    leadPin = lead,
                    screenX = avgTileX + 0.5f,
                    screenY = avgTileY + 0.5f,
                    centerTileX = avgTileX,
                    centerTileY = avgTileY
                )
            )
        }
        return clusters
    }

    private fun categoryPriority(cat: TtrpgPinCategory): Int = when (cat) {
        TtrpgPinCategory.LEAGUE -> 10
        TtrpgPinCategory.GYM -> 9
        TtrpgPinCategory.CITY -> 8
        TtrpgPinCategory.TOWN -> 7
        TtrpgPinCategory.PORT -> 6
        TtrpgPinCategory.DUNGEON -> 5
        TtrpgPinCategory.SHRINE -> 4
        TtrpgPinCategory.CAMP -> 3
        else -> 1
    }
}
