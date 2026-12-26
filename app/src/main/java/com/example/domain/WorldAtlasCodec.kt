package com.example.domain

import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.util.zip.Deflater
import java.util.zip.Inflater

/**
 * Portable JSON export/import codec for saved TTRPG World Atlases.
 * Supports:
 * - `dextactics-atlas-v2`: DEFLATE + Base64 compressed payload (2-4x smaller than raw JSON, API 1+ safe).
 * - `dextactics-atlas-v1`: Legacy uncompressed RLE-grid JSON (100% backward compatible on import).
 */
object WorldAtlasCodec {
    private const val FORMAT_VERSION_V1 = "dextactics-atlas-v1"
    private const val FORMAT_VERSION_V2 = "dextactics-atlas-v2"
    private const val B64 = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"
    private const val MAX_INFLATED_BYTES = 16 * 1024 * 1024 // 16 MB zip-bomb safety cap
    private const val MAX_REGION_DIM = 512
    private const val MAX_REGION_PIXELS = MAX_REGION_DIM * MAX_REGION_DIM
    private const val MAX_REGIONS = 64
    private const val MAX_TOTAL_PIXELS = 4 * 1024 * 1024
    private val B64_DECODE_TABLE = IntArray(128) { -1 }.apply {
        B64.forEachIndexed { idx, ch -> this[ch.code] = idx }
    }

    /** Exports world in compact DEFLATE-compressed `dextactics-atlas-v2` envelope by default. */
    fun exportWorld(world: TtrpgWorld, compressed: Boolean = true): String {
        val rawJson = buildWorldJson(world, compact = compressed)
        if (!compressed) return rawJson
        val rawBytes = rawJson.toByteArray(Charsets.UTF_8)
        val deflated = deflate(rawBytes)
        val envelope = JSONObject()
        envelope.put("format", FORMAT_VERSION_V2)
        envelope.put("encoding", "deflate-b64")
        envelope.put("rawBytes", rawBytes.size)
        envelope.put("data", base64Encode(deflated))
        return envelope.toString()
    }

    /** Exports uncompressed `dextactics-atlas-v1` JSON for debugging or legacy tools. */
    fun exportWorldLegacyJson(world: TtrpgWorld): String = buildWorldJson(world, compact = false)

    fun encodeDossier(dossier: LocationDossier?): String =
        dossier?.let { dossierToJson(it).toString() }.orEmpty()

    fun decodeDossier(raw: String): LocationDossier? {
        if (raw.isBlank()) return null
        return runCatching { dossierFromJson(JSONObject(raw)) }.getOrNull()
    }

    private fun dossierToJson(dossier: LocationDossier): JSONObject {
        val obj = JSONObject()
        obj.put("leaderName", dossier.leaderName)
        obj.put("leaderTitle", dossier.leaderTitle)
        obj.put("badgeName", dossier.badgeName)
        obj.put("leaderQuote", dossier.leaderQuote)
        obj.put("flavorText", dossier.flavorText)
        obj.put("services", JSONArray(dossier.services.map { it.name }))
        val teamArr = JSONArray()
        dossier.leaderTeam.forEach { slot ->
            teamArr.put(JSONObject().apply {
                put("pokemonId", slot.pokemonId)
                put("displayName", slot.displayName)
                put("level", slot.level)
                put("role", slot.role)
            })
        }
        obj.put("leaderTeam", teamArr)
        return obj
    }

    private fun dossierFromJson(obj: JSONObject): LocationDossier {
        val svcsArr = obj.optJSONArray("services")
        val services = buildList {
            if (svcsArr != null) {
                for (i in 0 until svcsArr.length()) {
                    runCatching { TownService.valueOf(svcsArr.getString(i)) }.getOrNull()?.let { add(it) }
                }
            }
        }
        val teamArr = obj.optJSONArray("leaderTeam")
        val team = buildList {
            if (teamArr != null) {
                for (i in 0 until teamArr.length()) {
                    val s = teamArr.getJSONObject(i)
                    val pokeId = s.getInt("pokemonId")
                    add(
                        LeaderPokemonSlot(
                            pokemonId = pokeId,
                            displayName = s.optString("displayName", "#$pokeId"),
                            level = s.optInt("level", 25).coerceIn(1, 100),
                            role = s.optString("role", "Partner")
                        )
                    )
                }
            }
        }
        return LocationDossier(
            leaderName = obj.optString("leaderName", ""),
            leaderTitle = obj.optString("leaderTitle", ""),
            badgeName = obj.optString("badgeName", ""),
            leaderQuote = obj.optString("leaderQuote", ""),
            leaderTeam = team,
            services = services,
            flavorText = obj.optString("flavorText", "")
        )
    }

    private fun buildWorldJson(world: TtrpgWorld, compact: Boolean): String {
        val root = JSONObject()
        root.put("format", FORMAT_VERSION_V1)
        root.put("id", world.id)
        root.put("name", world.name)
        root.put("seed", world.seed)
        root.put("sizePreset", world.sizePreset.name)
        root.put("allowedGenerations", JSONArray(world.allowedGenerations.sorted()))
        root.put("gmNotes", world.gmNotes)
        root.put("createdAt", world.createdAt)
        root.put("updatedAt", world.updatedAt)

        val regionsArr = JSONArray()
        world.regions.forEach { r ->
            val obj = JSONObject()
            obj.put("id", r.id)
            obj.put("worldId", r.worldId)
            obj.put("orderIndex", r.orderIndex)
            obj.put("name", r.name)
            obj.put("seed", r.seed)
            obj.put("width", r.width)
            obj.put("height", r.height)
            obj.put("climate", r.climate.name)
            obj.put("minLevel", r.minLevel)
            obj.put("maxLevel", r.maxLevel)
            obj.put("atlasX", r.atlasX.toDouble())
            obj.put("atlasY", r.atlasY.toDouble())
            obj.put("biomes", GridLayerCodec.encode(r.biomes))
            obj.put("elevations", GridLayerCodec.encode(r.elevations))
            obj.put("rivers", GridLayerCodec.encode(r.rivers))
            obj.put("roads", GridLayerCodec.encode(r.roads))
            obj.put("fogOfWar", GridLayerCodec.encode(r.fogOfWar))
            obj.put("partyX", r.partyX)
            obj.put("partyY", r.partyY)
            obj.put("namingCulture", r.namingCulture.name)
            obj.put("silhouette", r.silhouette.name)
            val routesArr = JSONArray()
            r.routeLabels.forEach { rl ->
                routesArr.put(JSONObject().apply {
                    put("number", rl.number)
                    put("name", rl.name)
                    put("isSea", rl.isSea)
                    put("tileX", rl.tileX)
                    put("tileY", rl.tileY)
                })
            }
            obj.put("routeLabels", routesArr)
            regionsArr.put(obj)
        }
        root.put("regions", regionsArr)

        val linksArr = JSONArray()
        world.links.forEach { l ->
            linksArr.put(JSONObject().apply {
                put("fromRegionId", l.fromRegionId)
                put("toRegionId", l.toRegionId)
                put("linkType", l.linkType)
            })
        }
        root.put("links", linksArr)

        val pinsArr = JSONArray()
        world.pins.forEach { p ->
            pinsArr.put(JSONObject().apply {
                put("id", p.id)
                put("regionId", p.regionId)
                put("tileX", p.tileX)
                put("tileY", p.tileY)
                put("category", p.category.name)
                put("title", p.title)
                put("specialtyType", p.specialtyType?.apiName ?: "")
                put("recommendedLevel", p.recommendedLevel)
                put("linkedPokemonIds", JSONArray(p.linkedPokemonIds))
                put("note", p.note)
                put("discovered", p.discovered)
                p.dossier?.let { put("dossier", dossierToJson(it)) }
            })
        }
        root.put("pins", pinsArr)
        return if (compact) root.toString() else root.toString(2)
    }

    fun importWorld(jsonText: String): Result<TtrpgWorld> = runCatching {
        val outer = JSONObject(jsonText)
        val outerFormat = outer.optString("format")
        val root = when (outerFormat) {
            FORMAT_VERSION_V2 -> {
                val encoded = outer.getString("data")
                val inflated = inflate(base64Decode(encoded))
                JSONObject(String(inflated, Charsets.UTF_8))
            }
            FORMAT_VERSION_V1 -> outer
            else -> throw IllegalArgumentException("Unsupported atlas format: $outerFormat")
        }

        val worldId = root.getString("id")
        val preset = runCatching { RegionSizePreset.valueOf(root.optString("sizePreset", "STANDARD")) }
            .getOrDefault(RegionSizePreset.STANDARD)

        val gensArr = root.optJSONArray("allowedGenerations")
        val gens = buildSet {
            if (gensArr != null) {
                for (i in 0 until gensArr.length()) add(gensArr.getInt(i))
            }
        }.ifEmpty { (1..9).toSet() }

        val regions = mutableListOf<TtrpgRegion>()
        val regionsArr = root.getJSONArray("regions")
        require(regionsArr.length() in 0..MAX_REGIONS) {
            "Atlas region count (${regionsArr.length()}) exceeds limit ($MAX_REGIONS)"
        }
        var totalPixels = 0L
        for (i in 0 until regionsArr.length()) {
            val o = regionsArr.getJSONObject(i)
            val w = o.getInt("width")
            val h = o.getInt("height")
            require(w in 1..MAX_REGION_DIM && h in 1..MAX_REGION_DIM) {
                "Invalid region dimensions: ${w}x${h}"
            }
            val sizeLong = w.toLong() * h.toLong()
            require(sizeLong in 1L..MAX_REGION_PIXELS.toLong()) {
                "Invalid region pixel count: ${w}x${h}"
            }
            totalPixels += sizeLong
            require(totalPixels <= MAX_TOTAL_PIXELS.toLong()) {
                "Total atlas pixel count exceeds limit ($MAX_TOTAL_PIXELS)"
            }
            val size = sizeLong.toInt()
            val routeLabels = buildList {
                val rlArr = o.optJSONArray("routeLabels")
                if (rlArr != null) {
                    for (j in 0 until rlArr.length()) {
                        val ro = rlArr.getJSONObject(j)
                        add(
                            TtrpgRouteLabel(
                                number = ro.optInt("number", j + 1),
                                name = ro.optString("name", "Route ${j + 1}"),
                                isSea = ro.optBoolean("isSea", false),
                                tileX = ro.optInt("tileX", 0),
                                tileY = ro.optInt("tileY", 0)
                            )
                        )
                    }
                }
            }
            val fogRaw = o.optString("fogOfWar", "")
            val fogBytes = if (fogRaw.isNotEmpty()) GridLayerCodec.decode(fogRaw, size) else FogMask.allRevealed(size)
            regions += TtrpgRegion(
                id = o.getString("id"),
                worldId = o.optString("worldId", worldId),
                orderIndex = o.optInt("orderIndex", i),
                name = o.getString("name"),
                seed = o.getLong("seed"),
                width = w,
                height = h,
                climate = runCatching { RegionClimateBias.valueOf(o.optString("climate", "TEMPERATE")) }
                    .getOrDefault(RegionClimateBias.TEMPERATE),
                minLevel = o.optInt("minLevel", 3),
                maxLevel = o.optInt("maxLevel", 50),
                atlasX = o.optDouble("atlasX", 0.5).toFloat(),
                atlasY = o.optDouble("atlasY", 0.5).toFloat(),
                biomes = GridLayerCodec.decode(o.getString("biomes"), size),
                elevations = GridLayerCodec.decode(o.getString("elevations"), size),
                rivers = GridLayerCodec.decode(o.getString("rivers"), size),
                roads = GridLayerCodec.decode(o.getString("roads"), size),
                namingCulture = runCatching {
                    RegionNamingCulture.valueOf(o.optString("namingCulture", "NATURE_COMPOUND"))
                }.getOrDefault(RegionNamingCulture.NATURE_COMPOUND),
                silhouette = runCatching {
                    RegionSilhouette.valueOf(o.optString("silhouette", "CONTINENT_PENINSULA"))
                }.getOrDefault(RegionSilhouette.CONTINENT_PENINSULA),
                routeLabels = routeLabels,
                fogOfWar = fogBytes,
                partyX = o.optInt("partyX", w / 2).coerceIn(0, (w - 1).coerceAtLeast(0)),
                partyY = o.optInt("partyY", h / 2).coerceIn(0, (h - 1).coerceAtLeast(0))
            )
        }

        val links = mutableListOf<TtrpgRegionLink>()
        val linksArr = root.optJSONArray("links")
        if (linksArr != null) {
            for (i in 0 until linksArr.length()) {
                val o = linksArr.getJSONObject(i)
                links += TtrpgRegionLink(
                    fromRegionId = o.getString("fromRegionId"),
                    toRegionId = o.getString("toRegionId"),
                    linkType = o.optString("linkType", "Sea Lane")
                )
            }
        }

        val regionDimsById = HashMap<String, Pair<Int, Int>>(regions.size * 2)
        for (r in regions) {
            regionDimsById[r.id] = r.width to r.height
        }

        val pins = mutableListOf<TtrpgPin>()
        val pinsArr = root.optJSONArray("pins")
        if (pinsArr != null) {
            for (i in 0 until pinsArr.length()) {
                val o = pinsArr.getJSONObject(i)
                val regionId = o.getString("regionId")
                val dims = regionDimsById[regionId]
                val rawX = o.getInt("tileX")
                val rawY = o.getInt("tileY")
                val clampedX = if (dims != null) rawX.coerceIn(0, (dims.first - 1).coerceAtLeast(0)) else rawX.coerceAtLeast(0)
                val clampedY = if (dims != null) rawY.coerceIn(0, (dims.second - 1).coerceAtLeast(0)) else rawY.coerceAtLeast(0)
                val pokeArr = o.optJSONArray("linkedPokemonIds")
                val linkedIds = buildList {
                    if (pokeArr != null) {
                        for (j in 0 until pokeArr.length()) add(pokeArr.getInt(j))
                    }
                }
                val category = runCatching { TtrpgPinCategory.valueOf(o.optString("category", "GM_NOTE")) }
                    .getOrDefault(TtrpgPinCategory.GM_NOTE)
                val dossierObj = o.optJSONObject("dossier")
                pins += TtrpgPin(
                    id = o.getString("id"),
                    regionId = regionId,
                    tileX = clampedX,
                    tileY = clampedY,
                    category = category,
                    title = o.getString("title"),
                    specialtyType = PokeType.fromApi(o.optString("specialtyType", "")),
                    recommendedLevel = o.optInt("recommendedLevel", 10),
                    linkedPokemonIds = linkedIds,
                    note = o.optString("note", ""),
                    discovered = o.optBoolean("discovered", !category.secretByDefault),
                    dossier = dossierObj?.let { runCatching { dossierFromJson(it) }.getOrNull() }
                )
            }
        }

        TtrpgWorld(
            id = worldId,
            name = root.getString("name"),
            seed = root.getLong("seed"),
            sizePreset = preset,
            allowedGenerations = gens,
            gmNotes = root.optString("gmNotes", ""),
            createdAt = root.optLong("createdAt", System.currentTimeMillis()),
            updatedAt = root.optLong("updatedAt", System.currentTimeMillis()),
            regions = regions,
            links = links,
            pins = pins
        )
    }

    private fun deflate(input: ByteArray): ByteArray {
        val deflater = Deflater(Deflater.BEST_COMPRESSION)
        return try {
            deflater.setInput(input)
            deflater.finish()
            val out = ByteArrayOutputStream(input.size / 2 + 32)
            val buf = ByteArray(4096)
            while (!deflater.finished()) {
                val count = deflater.deflate(buf)
                if (count <= 0) break
                out.write(buf, 0, count)
            }
            out.toByteArray()
        } finally {
            deflater.end()
        }
    }

    private fun inflate(input: ByteArray): ByteArray {
        val inflater = Inflater()
        return try {
            inflater.setInput(input)
            val out = ByteArrayOutputStream((input.size * 3 + 64).coerceAtMost(MAX_INFLATED_BYTES))
            val buf = ByteArray(4096)
            var total = 0
            while (!inflater.finished()) {
                val count = inflater.inflate(buf)
                if (count == 0) {
                    if (inflater.finished()) break
                    throw IllegalArgumentException("Corrupted or truncated compressed atlas payload")
                }
                total += count
                if (total > MAX_INFLATED_BYTES) {
                    throw IllegalArgumentException("Compressed atlas exceeds $MAX_INFLATED_BYTES byte limit")
                }
                out.write(buf, 0, count)
            }
            out.toByteArray()
        } finally {
            inflater.end()
        }
    }

    private fun base64Encode(bytes: ByteArray): String {
        val sb = StringBuilder(((bytes.size + 2) / 3) * 4)
        var i = 0
        while (i < bytes.size) {
            val b0 = bytes[i].toInt() and 0xFF
            val b1 = if (i + 1 < bytes.size) bytes[i + 1].toInt() and 0xFF else 0
            val b2 = if (i + 2 < bytes.size) bytes[i + 2].toInt() and 0xFF else 0
            sb.append(B64[b0 ushr 2])
            sb.append(B64[((b0 and 0x03) shl 4) or (b1 ushr 4)])
            sb.append(if (i + 1 < bytes.size) B64[((b1 and 0x0F) shl 2) or (b2 ushr 6)] else '=')
            sb.append(if (i + 2 < bytes.size) B64[b2 and 0x3F] else '=')
            i += 3
        }
        return sb.toString()
    }

    private fun isB64Whitespace(ch: Char): Boolean =
        ch == '\n' || ch == '\r' || ch == ' ' || ch == '\t'

    private fun base64Decode(str: String): ByteArray {
        if (str.isEmpty()) return ByteArray(0)
        val len = str.length
        val out = ByteArrayOutputStream((len * 3) / 4)
        var i = 0
        while (true) {
            while (i < len && isB64Whitespace(str[i])) i++
            if (i >= len) break
            val ch0 = str[i++]
            while (i < len && isB64Whitespace(str[i])) i++
            require(i < len) { "Invalid Base64 length" }
            val ch1 = str[i++]
            while (i < len && isB64Whitespace(str[i])) i++
            require(i < len) { "Invalid Base64 length" }
            val ch2 = str[i++]
            while (i < len && isB64Whitespace(str[i])) i++
            require(i < len) { "Invalid Base64 length" }
            val ch3 = str[i++]

            val c0 = if (ch0.code < 128) B64_DECODE_TABLE[ch0.code] else -1
            val c1 = if (ch1.code < 128) B64_DECODE_TABLE[ch1.code] else -1
            val p2 = ch2 == '='
            val p3 = ch3 == '='
            require(!(p2 && !p3)) { "Invalid Base64 padding" }
            val c2 = if (p2) 0 else if (ch2.code < 128) B64_DECODE_TABLE[ch2.code] else -1
            val c3 = if (p3) 0 else if (ch3.code < 128) B64_DECODE_TABLE[ch3.code] else -1
            require(c0 >= 0 && c1 >= 0 && c2 >= 0 && c3 >= 0) { "Invalid Base64 character" }
            out.write((c0 shl 2) or (c1 ushr 4))
            if (!p2) out.write(((c1 and 0x0F) shl 4) or (c2 ushr 2))
            if (!p3) out.write(((c2 and 0x03) shl 6) or c3)
        }
        return out.toByteArray()
    }
}
