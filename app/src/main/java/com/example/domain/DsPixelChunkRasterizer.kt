package com.example.domain

/**
 * Direct zero-allocation Gen 4/5 DS 16×16 pixel-blit chunk rasterizer.
 *
 * Writes straight into a caller-supplied flat ARGB IntArray (256×256 px max per 16×16-tile chunk)
 * so Android can flush an entire chunk in ONE Bitmap.setPixels() call with ZERO Canvas.drawPath
 * overhead. Compose scales the chunk on GPU with FilterQuality.None for razor-sharp DS pixels.
 */
object DsPixelChunkRasterizer {
    const val TILE = DsPixelSpriteAtlas.TILE // 16
    private val ALL_BIOMES: Array<TtrpgBiome> = TtrpgBiome.entries.toTypedArray()
    private const val MAX_PIN_GRID_POOL = 4
    private val pinGridLock = Any()
    private val pinGridPool = ArrayDeque<Array<TtrpgPin?>>(MAX_PIN_GRID_POOL)

    private fun acquirePinGrid(size: Int): Array<TtrpgPin?> {
        synchronized(pinGridLock) {
            val iter = pinGridPool.iterator()
            while (iter.hasNext()) {
                val g = iter.next()
                if (g.size >= size) {
                    iter.remove()
                    g.fill(null, 0, size)
                    return g
                }
            }
        }
        return arrayOfNulls(size)
    }

    private fun releasePinGrid(grid: Array<TtrpgPin?>?) {
        if (grid == null) return
        grid.fill(null)
        synchronized(pinGridLock) {
            if (pinGridPool.size < MAX_PIN_GRID_POOL) {
                pinGridPool.addLast(grid)
            }
        }
    }

    fun trimCaches() {
        synchronized(pinGridLock) { pinGridPool.clear() }
    }

    /** Precomputes fixed non-ramp sprite symbol colors once per chunk to avoid per-pixel applyLighting calls. */
    private fun buildSpriteLut(
        timeOfDay: TimeOfDay,
        allowNightWindowGlow: Boolean,
        darkTheme: Boolean,
        season: WorldSeason
    ): IntArray {
        val lut = IntArray(128)
        val isNight = timeOfDay == TimeOfDay.NIGHT
        lut['T'.code] = DsPixelPalettes.applyLighting(DsPixelPalettes.trunkLight, timeOfDay, darkTheme)
        lut['t'.code] = DsPixelPalettes.applyLighting(DsPixelPalettes.trunkDark, timeOfDay, darkTheme)
        lut['W'.code] = if (season == WorldSeason.WINTER) {
            DsPixelPalettes.applyLighting(DsPixelPalettes.rgb(242, 248, 255), timeOfDay, darkTheme)
        } else {
            DsPixelPalettes.applyLighting(DsPixelPalettes.rgb(248, 246, 238), timeOfDay, darkTheme)
        }
        lut['G'.code] = if (isNight && allowNightWindowGlow) {
            DsPixelPalettes.windowNightGlow
        } else {
            DsPixelPalettes.applyLighting(DsPixelPalettes.windowDay, timeOfDay, darkTheme)
        }
        lut['R'.code] = DsPixelPalettes.applyLighting(DsPixelPalettes.rgb(212, 56, 56), timeOfDay, darkTheme)
        lut['r'.code] = DsPixelPalettes.applyLighting(DsPixelPalettes.rgb(148, 34, 38), timeOfDay, darkTheme)
        lut['Y'.code] = if (isNight && allowNightWindowGlow) {
            DsPixelPalettes.rgb(252, 212, 82)
        } else {
            DsPixelPalettes.applyLighting(DsPixelPalettes.rgb(242, 194, 58), timeOfDay, darkTheme)
        }
        lut['C'.code] = if (isNight && allowNightWindowGlow) {
            DsPixelPalettes.rgb(104, 232, 246)
        } else {
            DsPixelPalettes.applyLighting(DsPixelPalettes.rgb(68, 196, 232), timeOfDay, darkTheme)
        }
        lut['k'.code] = DsPixelPalettes.groundShadow
        return lut
    }

    /** Alpha-composites src over opaque dst pixel cleanly without allocations. */
    private fun blendOver(dst: Int, src: Int): Int {
        val sa = (src ushr 24) and 0xFF
        if (sa == 0) return dst
        if (sa >= 250) return src or (0xFF shl 24)
        val inv = 255 - sa
        val dr = (dst ushr 16) and 0xFF
        val dg = (dst ushr 8) and 0xFF
        val db = dst and 0xFF
        val sr = (src ushr 16) and 0xFF
        val sg = (src ushr 8) and 0xFF
        val sb = src and 0xFF
        val rr = (sr * sa + dr * inv) / 255
        val rg = (sg * sa + dg * inv) / 255
        val rb = (sb * sa + db * inv) / 255
        return (0xFF shl 24) or (rr shl 16) or (rg shl 8) or rb
    }

    /** Stamps a 16×16 glyph into outPixels at tile origin (tx, ty) using precomputed chunk sprite LUT. */
    private fun stampGlyph(
        out: IntArray,
        outW: Int,
        tileOffX: Int,
        tileOffY: Int,
        glyph: DsPixelSpriteAtlas.Glyph,
        ramp: DsRamp,
        spriteLut: IntArray
    ) {
        val codes = glyph.codes
        for (py in 0 until TILE) {
            val rowOff = (tileOffY + py) * outW + tileOffX
            val gRow = py * TILE
            for (px in 0 until TILE) {
                val c = codes[gRow + px]
                if (c != 0.toByte()) {
                    val col = when (c.toInt().toChar()) {
                        'O' -> ramp.outline
                        'S' -> ramp.shadow
                        'B' -> ramp.base
                        'H' -> ramp.highlight
                        'A' -> ramp.accent
                        else -> spriteLut[c.toInt() and 0x7F]
                    }
                    if (col != 0) {
                        out[rowOff + px] = blendOver(out[rowOff + px], col)
                    }
                }
            }
        }
    }

    fun rasterizeSurfaceChunk(
        out: IntArray,
        region: TtrpgRegion,
        waterDist: IntArray,
        pins: List<TtrpgPin>,
        sx: Int,
        sy: Int,
        ex: Int,
        ey: Int,
        season: WorldSeason,
        timeOfDay: TimeOfDay,
        darkTheme: Boolean,
        foamFrame: Int,
        allowNightWindowGlow: Boolean,
        drawProps: Boolean,
        drawLandmarks: Boolean
    ) {
        val chunkTilesW = ex - sx
        val outW = chunkTilesW * TILE
        val w = region.width
        val h = region.height

        // Precompute ramps once per chunk (zero allocations inside tile loop!)
        val ramps = Array(ALL_BIOMES.size) { i ->
            DsPixelPalettes.biomeRamp(ALL_BIOMES[i], season, darkTheme, timeOfDay)
        }
        val waterBands = DsPixelPalettes.waterBands(season, darkTheme, timeOfDay)
        val foamBright = DsPixelPalettes.applyLighting(DsPixelPalettes.foam, timeOfDay, darkTheme)
        val foamSoft = DsPixelPalettes.applyLighting(DsPixelPalettes.foamSoft, timeOfDay, darkTheme)
        val lakeBank = DsPixelPalettes.applyLighting(
            DsPixelPalettes.rgb(196, 174, 134),
            timeOfDay,
            darkTheme
        )
        val lakeBase = DsPixelPalettes.applyLighting(
            DsPixelPalettes.rgb(58, 178, 224),
            timeOfDay,
            darkTheme
        )
        val lakeDeep = DsPixelPalettes.applyLighting(
            DsPixelPalettes.rgb(34, 132, 188),
            timeOfDay,
            darkTheme
        )
        val riverMain = DsPixelPalettes.applyLighting(DsPixelPalettes.riverMid, timeOfDay, darkTheme)
        val riverDeep = DsPixelPalettes.applyLighting(DsPixelPalettes.riverDeep, timeOfDay, darkTheme)
        val riverSparkle = DsPixelPalettes.applyLighting(DsPixelPalettes.riverSparkle, timeOfDay, darkTheme)
        val roadOutline = DsPixelPalettes.applyLighting(DsPixelPalettes.roadOutline, timeOfDay, darkTheme)
        val roadEdge = DsPixelPalettes.applyLighting(DsPixelPalettes.roadEdge, timeOfDay, darkTheme)
        val roadCenter = DsPixelPalettes.applyLighting(DsPixelPalettes.roadCenter, timeOfDay, darkTheme)
        val bridgeRail = DsPixelPalettes.applyLighting(DsPixelPalettes.bridgeRail, timeOfDay, darkTheme)
        val bridgePlank = DsPixelPalettes.applyLighting(DsPixelPalettes.bridgePlank, timeOfDay, darkTheme)
        val bridgeLight = DsPixelPalettes.applyLighting(DsPixelPalettes.bridgeLight, timeOfDay, darkTheme)
        val cliffRim = DsPixelPalettes.applyLighting(DsPixelPalettes.cliffTopRim, timeOfDay, darkTheme)
        val cliffLight = DsPixelPalettes.applyLighting(DsPixelPalettes.cliffRockLight, timeOfDay, darkTheme)
        val cliffMid = DsPixelPalettes.applyLighting(DsPixelPalettes.cliffRockMid, timeOfDay, darkTheme)
        val cliffDark = DsPixelPalettes.applyLighting(DsPixelPalettes.cliffRockDark, timeOfDay, darkTheme)
        val cliffShadow = DsPixelPalettes.applyLighting(DsPixelPalettes.cliffShadow, timeOfDay, darkTheme)
        val spriteLut = buildSpriteLut(timeOfDay, allowNightWindowGlow, darkTheme, season)
        val lavaGlow = DsPixelPalettes.rgb(255, 132, 36)
        val lavaCore = DsPixelPalettes.rgb(255, 214, 92)
        val showLavaGlow = timeOfDay == TimeOfDay.DUSK || timeOfDay == TimeOfDay.NIGHT || darkTheme
        val foamShift = if (foamFrame and 1 == 1) 1 else 0

        // Pooled pin grid lookup for current chunk tiles (zero alloc per chunk!)
        var pinGrid: Array<TtrpgPin?>? = null
        try {
            if (drawLandmarks && pins.isNotEmpty()) {
                val chunkTilesH = ey - sy
                val grid = acquirePinGrid(chunkTilesW * chunkTilesH)
                pinGrid = grid
                for (i in pins.indices) {
                    val p = pins[i]
                    if (p.tileX in sx until ex && p.tileY in sy until ey) {
                        grid[(p.tileY - sy) * chunkTilesW + (p.tileX - sx)] = p
                    }
                }
            }

            val seed = region.seed
            for (ty in sy until ey) {
                val oy = (ty - sy) * TILE
                for (tx in sx until ex) {
                val ox = (tx - sx) * TILE
                val biome = region.biomeAt(tx, ty)
                val hVal = DsPixelPalettes.hash256(tx, ty, seed)
                val idx = ty * w + tx
                val ramp = ramps[biome.ordinal]

                if (biome.isWater) {
                    val d = waterDist[idx]
                    val primary = when {
                        biome == TtrpgBiome.FRESHWATER_LAKE -> lakeBase
                        d <= 1 -> waterBands[0]
                        d == 2 -> waterBands[1]
                        d == 3 -> waterBands[2]
                        else -> waterBands[3]
                    }
                    val deeper = when {
                        biome == TtrpgBiome.FRESHWATER_LAKE -> lakeDeep
                        d <= 1 -> waterBands[1]
                        d == 2 -> waterBands[2]
                        else -> waterBands[3]
                    }
                    val nLand = !region.biomeAt(tx, ty - 1).isWater
                    val sLand = !region.biomeAt(tx, ty + 1).isWater
                    val wLand = !region.biomeAt(tx - 1, ty).isWater
                    val eLand = !region.biomeAt(tx + 1, ty).isWater
                    val nD = if (ty > 0) waterDist[(ty - 1) * w + tx] else d
                    val sD = if (ty < h - 1) waterDist[(ty + 1) * w + tx] else d
                    val wD = if (tx > 0) waterDist[ty * w + (tx - 1)] else d
                    val eD = if (tx < w - 1) waterDist[ty * w + (tx + 1)] else d

                    for (py in 0 until TILE) {
                        val rowOff = (oy + py) * outW + ox
                        for (px in 0 until TILE) {
                            var col = primary
                            // Bayer 2x2 retro dither transition toward deeper ocean neighbor
                            val bayer = DsPixelPalettes.bayer2x2(px, py)
                            val ditherEdge =
                                (nD > d && py < 4 && bayer >= py) ||
                                    (sD > d && py >= 12 && bayer >= (15 - py)) ||
                                    (wD > d && px < 4 && bayer >= px) ||
                                    (eD > d && px >= 12 && bayer >= (15 - px))
                            if (ditherEdge) col = deeper

                            // Animated 2-frame pixel water shimmer lines
                            val sparkleRow = (py + (hVal and 7)) and 15
                            if ((sparkleRow == 4 && px in (3 + foamShift)..(6 + foamShift) && (hVal and 1) == 0) ||
                                (sparkleRow == 11 && px in (9 - foamShift)..(12 - foamShift) && (hVal and 3) == 1)
                            ) {
                                col = if (d <= 1 || biome == TtrpgBiome.FRESHWATER_LAKE) foamSoft else waterBands[0]
                            }

                            // Crisp symmetric 2-frame white DS coastal shoreline foam hugging adjacent land!
                            val foamBand = 2 + foamShift
                            val onFoam =
                                (nLand && py < foamBand) ||
                                    (sLand && py >= TILE - foamBand) ||
                                    (wLand && px < foamBand) ||
                                    (eLand && px >= TILE - foamBand)
                            if (onFoam) {
                                col = if ((nLand && py == 0) || (wLand && px == 0) || (sLand && py == TILE - 1) || (eLand && px == TILE - 1)) {
                                    foamBright
                                } else if (((px + py + foamShift) and 1) == 0) {
                                    foamBright
                                } else {
                                    foamSoft
                                }
                            }
                            out[rowOff + px] = col
                        }
                    }
                    // Optional freshwater lily pad
                    if (drawProps && biome == TtrpgBiome.FRESHWATER_LAKE && hVal > 210) {
                        val cy = oy + 6
                        val cx = ox + 6
                        out[cy * outW + cx] = ramp.highlight
                        out[cy * outW + cx + 1] = ramp.highlight
                        out[(cy + 1) * outW + cx] = ramp.base
                        out[(cy + 1) * outW + cx + 1] = ramp.accent
                    }
                    continue
                }

                // --- LAND TILE BASE with 3 micro-variants + 4-neighbor dithered biome blending ---
                val nB = region.biomeAt(tx, ty - 1)
                val sB = region.biomeAt(tx, ty + 1)
                val wB = region.biomeAt(tx - 1, ty)
                val eB = region.biomeAt(tx + 1, ty)
                val nL = !nB.isWater
                val sL = !sB.isWater
                val wL = !wB.isWater
                val eL = !eB.isWater
                val elev = region.elevationAt(tx, ty)
                val nElev = region.elevationAt(tx, (ty - 1).coerceAtLeast(0))
                val sElev = region.elevationAt(tx, (ty + 1).coerceAtMost(h - 1))
                val wElev = region.elevationAt((tx - 1).coerceAtLeast(0), ty)
                val eElev = region.elevationAt((tx + 1).coerceAtMost(w - 1), ty)
                val nRamp = ramps[nB.ordinal]
                val sRamp = ramps[sB.ordinal]
                val wRamp = ramps[wB.ordinal]
                val eRamp = ramps[eB.ordinal]
                val isUrban = biome == TtrpgBiome.URBAN_METRO
                val isPier = biome == TtrpgBiome.HARBOR_PIER

                // Subtle hillshade shift baked into base tone
                val slope = ((elev - eElev) + (elev - sElev)) * 0.004f
                val shadeMul = (1f + slope.coerceIn(-0.14f, 0.14f))
                val baseTone = DsPixelPalettes.shade(ramp.base, shadeMul)
                val hiTone = DsPixelPalettes.shade(ramp.highlight, shadeMul)
                val shTone = DsPixelPalettes.shade(ramp.shadow, shadeMul)

                for (py in 0 until TILE) {
                    val rowOff = (oy + py) * outW + ox
                    for (px in 0 until TILE) {
                        var col = baseTone
                        // Pixel micro-texture variants per biome (grass blades, sand ripples, stone grid)
                        when (biome) {
                            TtrpgBiome.GRASSLAND, TtrpgBiome.MEADOW_FLOWER, TtrpgBiome.HIGHLAND_HILLS -> {
                                val gHash = DsPixelPalettes.hash256(tx * 16 + px, ty * 16 + py, seed xor 0x993L)
                                if ((px + py * 3 + (hVal and 3)) % 11 == 0 && py < 14 && px < 14) col = hiTone
                                else if (gHash < 22) col = shTone
                                else if (biome == TtrpgBiome.MEADOW_FLOWER && gHash > 246) col = ramp.accent
                            }
                            TtrpgBiome.DESERT_DUNES, TtrpgBiome.BEACH_COAST -> {
                                val wave = ((py + (px / 4)) and 7)
                                if (wave == 1 && ((px + hVal) and 3) != 0) col = hiTone
                                else if (wave == 5 && ((px + hVal) and 1) == 0) col = shTone
                            }
                            TtrpgBiome.URBAN_METRO -> {
                                if (py == 0 || py == 8 || px == 0 || px == 8) col = shTone
                                else if (py == 1 || px == 1) col = hiTone
                            }
                            TtrpgBiome.ANCIENT_RUINS, TtrpgBiome.VICTORY_PASS -> {
                                if (py % 8 == 0 || (px + (py / 8) * 4) % 8 == 0) col = shTone
                                else if (py % 8 == 1) col = hiTone
                            }
                            TtrpgBiome.SNOW_ALPINE, TtrpgBiome.TUNDRA -> {
                                val sHash = DsPixelPalettes.hash256(tx * 16 + px, ty * 16 + py, seed xor 0xA11L)
                                if (sHash > 236) col = hiTone
                                else if (sHash < 28) col = shTone
                            }
                            else -> {
                                val tHash = DsPixelPalettes.hash256(tx * 16 + px, ty * 16 + py, seed xor 0x337L)
                                if (tHash > 230) col = hiTone
                                else if (tHash < 28) col = shTone
                            }
                        }

                        // Dithered biome-edge transitions (organic HGSS pixel borders!)
                        if (!isUrban && !isPier) {
                            val bayer = DsPixelPalettes.bayer2x2(px, py)
                            if (nL && nB != biome && nB != TtrpgBiome.URBAN_METRO && py < 3 && bayer >= py) col = nRamp.base
                            if (sL && sB != biome && sB != TtrpgBiome.URBAN_METRO && py >= 13 && bayer >= (15 - py)) col = sRamp.base
                            if (wL && wB != biome && wB != TtrpgBiome.URBAN_METRO && px < 3 && bayer >= px) col = wRamp.base
                            if (eL && eB != biome && eB != TtrpgBiome.URBAN_METRO && px >= 13 && bayer >= (15 - px)) col = eRamp.base
                        }

                        // Rounded corner clipping into sea foam (or soft sandy/muddy bank for inland lakes)
                        val cutNW = !nL && !wL && ((px == 0 && py < 2) || (py == 0 && px < 2))
                        val cutNE = !nL && !eL && ((px == 15 && py < 2) || (py == 0 && px >= 14))
                        val cutSW = !sL && !wL && ((px == 0 && py >= 14) || (py == 15 && px < 2))
                        val cutSE = !sL && !eL && ((px == 15 && py >= 14) || (py == 15 && px >= 14))
                        if (cutNW || cutNE || cutSW || cutSE) {
                            val isLakeCorner =
                                (cutNW && (nB == TtrpgBiome.FRESHWATER_LAKE || wB == TtrpgBiome.FRESHWATER_LAKE)) ||
                                    (cutNE && (nB == TtrpgBiome.FRESHWATER_LAKE || eB == TtrpgBiome.FRESHWATER_LAKE)) ||
                                    (cutSW && (sB == TtrpgBiome.FRESHWATER_LAKE || wB == TtrpgBiome.FRESHWATER_LAKE)) ||
                                    (cutSE && (sB == TtrpgBiome.FRESHWATER_LAKE || eB == TtrpgBiome.FRESHWATER_LAKE))
                            col = if (isLakeCorner) lakeBank else foamBright
                        } else if (!nL && py == 0) {
                            col = hiTone // sunlit coast lip
                        } else if (!sL && py == 15) {
                            col = ramp.outline // crisp grounded shoreline edge
                        } else if (!sL && py >= 13) {
                            col = shTone // earthy beach drop bank
                        }

                        out[rowOff + px] = col
                    }
                }

                // Special Harbor timber plank texture
                if (isPier) {
                    stampGlyph(out, outW, ox, oy, DsPixelSpriteAtlas.PIER_PLANK, ramp, spriteLut)
                }

                // Volcanic caldera ember cracks glow warmly at dusk/night (zero alloc!)
                if (biome == TtrpgBiome.VOLCANIC_CALDERA && elev >= 64 && (hVal and 3) != 0) {
                    val pulseShift = foamFrame and 1
                    val g1 = if (showLavaGlow) lavaCore else lavaGlow
                    val g2 = lavaGlow
                    out[(oy + 6 + pulseShift) * outW + ox + 6] = g1
                    out[(oy + 6 + pulseShift) * outW + ox + 7] = g2
                    out[(oy + 7 + pulseShift) * outW + ox + 7] = g1
                    if ((hVal and 1) == 0) {
                        out[(oy + 9 - pulseShift) * outW + ox + 9] = g2
                        out[(oy + 9 - pulseShift) * outW + ox + 10] = g1
                    }
                }

                // --- 3-PART AUTHENTIC DS VERTICAL CLIFFS on steep elevation drops ---
                val cliffThreshold = 12
                val hasSouthCliff = sL && elev - sElev >= cliffThreshold
                if (hasSouthCliff) {
                    // South-facing 5px striated rock cliff wall + top sunlit rim
                    for (px in 0 until TILE) {
                        val rockStripe = ((tx * 16 + px) and 3)
                        out[(oy + 11) * outW + ox + px] = cliffRim
                        out[(oy + 12) * outW + ox + px] = cliffDark
                        out[(oy + 13) * outW + ox + px] = if (rockStripe == 0) cliffLight else cliffMid
                        out[(oy + 14) * outW + ox + px] = if (rockStripe == 2) cliffDark else cliffMid
                        out[(oy + 15) * outW + ox + px] = cliffShadow
                    }
                }
                if (eL && elev - eElev >= cliffThreshold) {
                    for (py in 0 until TILE) {
                        out[(oy + py) * outW + ox + 13] = cliffRim
                        out[(oy + py) * outW + ox + 14] = if ((py and 3) == 0) cliffLight else cliffMid
                        out[(oy + py) * outW + ox + 15] = cliffShadow
                    }
                }
                if (nL && elev - nElev >= cliffThreshold) {
                    for (px in 0 until TILE) {
                        out[oy * outW + ox + px] = cliffRim
                    }
                }
                if (wL && elev - wElev >= cliffThreshold) {
                    for (py in 0 until TILE) {
                        out[(oy + py) * outW + ox] = cliffRim
                    }
                }

                // --- PIXEL RIVERS (stepped cyan channels + deep banks + sparkle dashes + cliff waterfalls) ---
                val river = region.riverAt(tx, ty)
                if (river > 0) {
                    val rw = if (river >= 2) 3 else 2
                    val c = 7
                    val hasE = tx + 1 < w && (region.riverAt(tx + 1, ty) > 0 || region.biomeAt(tx + 1, ty).isWater)
                    val hasW = tx > 0 && (region.riverAt(tx - 1, ty) > 0 || region.biomeAt(tx - 1, ty).isWater)
                    val hasS = ty + 1 < h && (region.riverAt(tx, ty + 1) > 0 || region.biomeAt(tx, ty + 1).isWater)
                    val hasN = ty > 0 && (region.riverAt(tx, ty - 1) > 0 || region.biomeAt(tx, ty - 1).isWater)
                    fun paintRiverRect(x0: Int, y0: Int, x1: Int, y1: Int) {
                        for (py in y0.coerceAtLeast(0)..y1.coerceAtMost(15)) {
                            val rowOff = (oy + py) * outW + ox
                            for (px in x0.coerceAtLeast(0)..x1.coerceAtMost(15)) {
                                val edge = px == x0 || px == x1 || py == y0 || py == y1
                                out[rowOff + px] = when {
                                    edge -> riverDeep
                                    ((px + py + foamShift * 2) and 7) == 0 -> riverSparkle
                                    else -> riverMain
                                }
                            }
                        }
                    }
                    paintRiverRect(c - rw, c - rw, c + rw, c + rw)
                    if (hasE) paintRiverRect(c, c - rw, 15, c + rw)
                    if (hasW) paintRiverRect(0, c - rw, c, c + rw)
                    if (hasS) paintRiverRect(c - rw, c, c + rw, 15)
                    if (hasN) paintRiverRect(c - rw, 0, c + rw, c)

                    // Smooth inner diagonal bevel fill for organic HGSS bends
                    if (hasE && hasS) paintRiverRect(c, c, c + rw + 1, c + rw + 1)
                    if (hasW && hasS) paintRiverRect(c - rw - 1, c, c, c + rw + 1)
                    if (hasE && hasN) paintRiverRect(c, c - rw - 1, c + rw + 1, c)
                    if (hasW && hasN) paintRiverRect(c - rw - 1, c - rw - 1, c, c)

                    // Animated cascading DS pixel waterfall curtain when river drops down a south cliff!
                    val isWaterfallDrop = (sL && elev - sElev >= cliffThreshold) || (!sL && elev - sElev >= cliffThreshold - 4)
                    if (isWaterfallDrop && hasS) {
                        val wfShift = (foamFrame and 3)
                        for (py in 10..15) {
                            val rowOff = (oy + py) * outW + ox
                            for (px in (c - rw)..(c + rw)) {
                                val sideEdge = (px == c - rw || px == c + rw)
                                out[rowOff + px] = when {
                                    py == 15 -> foamBright // Plunge mist spray
                                    py == 10 -> riverSparkle // Lip crest
                                    sideEdge -> riverDeep
                                    ((py + wfShift + (px and 1)) and 2) == 0 -> foamBright
                                    else -> riverMain
                                }
                            }
                        }
                    }
                }

                // --- PIXEL ROADS & WOODEN BRIDGES ---
                val road = region.roadAt(tx, ty)
                if (road > 0) {
                    val isBridge = road == 2
                    val rEdge = if (isBridge) bridgeRail else roadOutline
                    val rMid = if (isBridge) bridgePlank else roadEdge
                    val rCore = if (isBridge) bridgeLight else roadCenter
                    fun paintRoadSeg(x0: Int, y0: Int, x1: Int, y1: Int, horiz: Boolean) {
                        for (py in y0.coerceAtLeast(0)..y1.coerceAtMost(15)) {
                            val rowOff = (oy + py) * outW + ox
                            for (px in x0.coerceAtLeast(0)..x1.coerceAtMost(15)) {
                                val dist = if (horiz) kotlin.math.abs(py - 7) else kotlin.math.abs(px - 7)
                                out[rowOff + px] = when {
                                    dist >= 2 -> rEdge
                                    isBridge && (((if (horiz) px else py) and 1) == 0) -> rMid
                                    dist == 1 -> rMid
                                    else -> rCore
                                }
                            }
                        }
                    }
                    val rHasE = tx + 1 < w && region.roadAt(tx + 1, ty) > 0
                    val rHasW = tx > 0 && region.roadAt(tx - 1, ty) > 0
                    val rHasS = ty + 1 < h && region.roadAt(tx, ty + 1) > 0
                    val rHasN = ty > 0 && region.roadAt(tx, ty - 1) > 0
                    paintRoadSeg(6, 6, 9, 9, true)
                    if (rHasE) paintRoadSeg(7, 5, 15, 9, true)
                    if (rHasW) paintRoadSeg(0, 5, 7, 9, true)
                    if (rHasS) paintRoadSeg(5, 7, 9, 15, false)
                    if (rHasN) paintRoadSeg(5, 0, 9, 7, false)
                    // Soft corner fillet pixels for curved DS route junctions
                    if (rHasE && rHasS) {
                        out[(oy + 10) * outW + ox + 10] = rMid
                        out[(oy + 10) * outW + ox + 11] = rEdge
                        out[(oy + 11) * outW + ox + 10] = rEdge
                    }
                    if (rHasW && rHasS) {
                        out[(oy + 10) * outW + ox + 4] = rMid
                        out[(oy + 10) * outW + ox + 3] = rEdge
                        out[(oy + 11) * outW + ox + 4] = rEdge
                    }
                    if (rHasE && rHasN) {
                        out[(oy + 4) * outW + ox + 10] = rMid
                        out[(oy + 4) * outW + ox + 11] = rEdge
                        out[(oy + 3) * outW + ox + 10] = rEdge
                    }
                    if (rHasW && rHasN) {
                        out[(oy + 4) * outW + ox + 4] = rMid
                        out[(oy + 4) * outW + ox + 3] = rEdge
                        out[(oy + 3) * outW + ox + 4] = rEdge
                    }
                }

                // --- HANDCRAFTED 16×16 BIOME PROPS & LANDMARKS ---
                val pinHere = pinGrid?.get((ty - sy) * chunkTilesW + (tx - sx))
                if (pinHere != null) {
                    val glyph = DsPixelSpriteAtlas.landmarkGlyphFor(pinHere.category)
                    stampGlyph(out, outW, ox, oy, glyph, ramp, spriteLut)
                    // Animated 2-frame warm hearth/chimney smoke pixels over towns, gyms & camps
                    if (pinHere.category == TtrpgPinCategory.TOWN ||
                        pinHere.category == TtrpgPinCategory.CITY ||
                        pinHere.category == TtrpgPinCategory.GYM
                    ) {
                        val smokeCol = if (darkTheme) DsPixelPalettes.rgb(186, 198, 214) else DsPixelPalettes.rgb(236, 242, 248)
                        val sx1 = ox + 11 + (foamFrame and 1)
                        val sy1 = oy + (2 - (foamFrame and 1)).coerceAtLeast(0)
                        out[sy1 * outW + sx1.coerceAtMost(outW - 1)] = smokeCol
                        if (sy1 + 1 < (ey - sy) * TILE) {
                            out[(sy1 + 1) * outW + (sx1 - 1).coerceAtLeast(0)] = smokeCol
                        }
                    }
                } else if (drawProps && road == 0 && river == 0 && !isPier && !hasSouthCliff) {
                    val propGlyph = pickPropGlyph(biome, hVal, season)
                    if (propGlyph != null) {
                        // Gentle 1px wind sway for meadow flowers on alternating foam frames
                        val sway = if (biome == TtrpgBiome.MEADOW_FLOWER && (hVal and 3) == 0 && foamFrame and 1 == 1) 1 else 0
                        stampGlyph(out, outW, (ox + sway).coerceAtMost(outW - TILE), oy, propGlyph, ramp, spriteLut)
                    }
                }
            }
        }
        } finally {
            releasePinGrid(pinGrid)
        }
    }

    private fun pickPropGlyph(biome: TtrpgBiome, h: Int, season: WorldSeason): DsPixelSpriteAtlas.Glyph? = when (biome) {
        TtrpgBiome.TEMPERATE_FOREST -> if (h < 225) {
            if (season == WorldSeason.WINTER && h % 2 == 0) DsPixelSpriteAtlas.TREE_PINE else DsPixelSpriteAtlas.TREE_DECIDUOUS
        } else null
        TtrpgBiome.JUNGLE -> if (h < 215) {
            if (h % 3 == 0) DsPixelSpriteAtlas.TREE_PALM else DsPixelSpriteAtlas.TREE_DECIDUOUS
        } else null
        TtrpgBiome.GRASSLAND -> when {
            h > 236 -> DsPixelSpriteAtlas.TREE_DECIDUOUS
            h in 180..198 -> DsPixelSpriteAtlas.FLOWERS_CLUSTER
            else -> null
        }
        TtrpgBiome.MEADOW_FLOWER -> if (h > 125) DsPixelSpriteAtlas.FLOWERS_CLUSTER else null
        TtrpgBiome.SWAMP_MARSH -> if (h > 145) DsPixelSpriteAtlas.SWAMP_REEDS else null
        TtrpgBiome.DESERT_DUNES -> if (h > 208) DsPixelSpriteAtlas.DESERT_CACTUS else null
        TtrpgBiome.BEACH_COAST -> if (h > 230) DsPixelSpriteAtlas.TREE_PALM else null
        TtrpgBiome.BADLANDS_CANYON -> if (h > 195) DsPixelSpriteAtlas.MOUNTAIN_PEAK else null
        TtrpgBiome.HIGHLAND_HILLS -> if (h > 210) DsPixelSpriteAtlas.TREE_PINE else null
        TtrpgBiome.MOUNTAIN_PEAK -> if (h > 90) DsPixelSpriteAtlas.MOUNTAIN_PEAK else null
        TtrpgBiome.VOLCANIC_CALDERA -> if (h > 120) DsPixelSpriteAtlas.VOLCANO_VENT else null
        TtrpgBiome.TUNDRA -> if (h > 195) DsPixelSpriteAtlas.TREE_PINE else null
        TtrpgBiome.SNOW_ALPINE -> when {
            h > 180 -> DsPixelSpriteAtlas.SNOW_CRYSTAL
            h > 120 -> DsPixelSpriteAtlas.MOUNTAIN_PEAK
            else -> null
        }
        TtrpgBiome.ANCIENT_RUINS -> if (h > 155) DsPixelSpriteAtlas.RUIN_PILLAR else null
        TtrpgBiome.URBAN_METRO -> if (h > 150) DsPixelSpriteAtlas.URBAN_BLOCK else null
        TtrpgBiome.VICTORY_PASS -> if (h > 175) DsPixelSpriteAtlas.RUIN_PILLAR else null
        else -> null
    }

    /** Crisp pixel-art Sky Layer chunk (fluffy pixel clouds, wind currents, floating islands, storm squalls). */
    /** Crisp pixel-art Sky Layer chunk (delegates to MultiLayerPixelRasterizer). */
    fun rasterizeSkyChunk(
        out: IntArray,
        dl: DerivedLayerMap,
        seed: Long,
        sx: Int,
        sy: Int,
        ex: Int,
        ey: Int,
        darkTheme: Boolean,
        foamFrame: Int
    ) = MultiLayerPixelRasterizer.rasterizeEnhancedSkyChunk(
        out = out,
        dl = dl,
        seed = seed,
        sx = sx,
        sy = sy,
        ex = ex,
        ey = ey,
        darkTheme = darkTheme,
        animFrame = foamFrame
    )

    /** Crisp pixel-art Underground Layer chunk (delegates to MultiLayerPixelRasterizer with optional lantern lighting). */
    fun rasterizeUndergroundChunk(
        out: IntArray,
        dl: DerivedLayerMap,
        seed: Long,
        sx: Int,
        sy: Int,
        ex: Int,
        ey: Int,
        darkTheme: Boolean,
        animFrame: Int = 0,
        lanternTileX: Int = -1,
        lanternTileY: Int = -1
    ) = MultiLayerPixelRasterizer.rasterizeEnhancedUndergroundChunk(
        out = out,
        dl = dl,
        seed = seed,
        sx = sx,
        sy = sy,
        ex = ex,
        ey = ey,
        darkTheme = darkTheme,
        animFrame = animFrame,
        lanternTileX = lanternTileX,
        lanternTileY = lanternTileY
    )
}
