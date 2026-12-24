package com.example.domain

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Pure Kotlin deterministic multi-floor procedural Dungeon & Cave generator.
 * Connects rooms with guaranteed traversable corridors, populates chests, traps,
 * healing springs, stairs down (B1F → B3F), and a Boss/Shrine guardian chamber.
 */
enum class DungeonTheme(
    val label: String,
    val voidColor: Long,
    val wallColor: Long,
    val floorColor: Long,
    val accentColor: Long
) {
    CAVE("Rock Cave", 0xFF0E1117, 0xFF3B3632, 0xFF7B7065, 0xFFF59E0B),
    RUINS("Old Ruins", 0xFF14110B, 0xFF53493A, 0xFFA8987D, 0xFFD97706),
    VICTORY_ROAD("Victory Road", 0xFF0F131A, 0xFF333B48, 0xFF6B7280, 0xFFEAB308),
    VOLCANO("Magma Cave", 0xFF190A08, 0xFF4F1D19, 0xFF7F342A, 0xFFFB923C),
    ICE_CAVERN("Ice Cave", 0xFF091522, 0xFF284F6D, 0xFF7CB7D9, 0xFF38BDF8),
    SHRINE("Old Shrine", 0xFF110C21, 0xFF3B2C59, 0xFF7E6AA8, 0xFFFDE047)
}

enum class DungeonTile(val label: String, val walkable: Boolean) {
    VOID("Stone", false),
    WALL("Wall", false),
    FLOOR("Room", true),
    CORRIDOR("Path", true),
    ENTRANCE("Entrance", true),
    STAIRS_DOWN("Stairs Down", true),
    STAIRS_UP("Stairs Up", true),
    CHEST("Item Box", true),
    TRAP("Floor Trap", true),
    SPRING("Rest Spring", true),
    SHRINE("Stone Altar", true),
    BOSS("Boss Room", true),
    LOCKED_DOOR("Locked Door", false),
    KEY_PEDESTAL("Floor Key", true),
    BOULDER("Boulder", false),
    SWITCH("Switch", true),
    CRUMBLE_FLOOR("Cracked Tile", true)
}

data class DungeonRoom(
    val id: Int,
    val x: Int,
    val y: Int,
    val w: Int,
    val h: Int,
    val kind: String
) {
    val cx: Int get() = x + w / 2
    val cy: Int get() = y + h / 2
}

data class DungeonFloor(
    val floorNumber: Int, // 1 = B1F, 2 = B2F, 3 = B3F
    val label: String,
    val width: Int,
    val height: Int,
    val tiles: Array<DungeonTile>,
    val rooms: List<DungeonRoom>,
    val entranceX: Int,
    val entranceY: Int,
    val exitX: Int,
    val exitY: Int,
    val theme: DungeonTheme,
    val bossSpeciesId: Int,
    val bossName: String,
    val bossLevel: Int,
    val lootTable: Map<Int, String> // tileIdx -> loot name
) {
    fun inBounds(x: Int, y: Int): Boolean = x in 0 until width && y in 0 until height
    fun index(x: Int, y: Int): Int = y * width + x
    fun tileAt(x: Int, y: Int): DungeonTile = if (inBounds(x, y)) tiles[index(x, y)] else DungeonTile.VOID
    fun setTile(x: Int, y: Int, tile: DungeonTile) {
        if (inBounds(x, y)) tiles[index(x, y)] = tile
    }

    override fun equals(other: Any?): Boolean =
        other is DungeonFloor && floorNumber == other.floorNumber && label == other.label &&
            width == other.width && height == other.height && tiles.contentEquals(other.tiles)

    override fun hashCode(): Int = 31 * floorNumber + tiles.contentHashCode()
}

data class GeneratedDungeon(
    val pinId: String,
    val name: String,
    val theme: DungeonTheme,
    val floors: List<DungeonFloor>
)

object DungeonGenerator {

    private val lootNames = listOf(
        "Max Revive", "Full Restore", "Rare Candy", "PP Up", "Nugget",
        "Escape Rope", "Ultra Ball ×3", "Tera Shard ×5", "Star Piece", "Ability Capsule"
    )

    fun themeFor(pin: TtrpgPin, biome: TtrpgBiome): DungeonTheme = when {
        pin.category == TtrpgPinCategory.SHRINE -> DungeonTheme.SHRINE
        pin.category == TtrpgPinCategory.LEAGUE || biome == TtrpgBiome.VICTORY_PASS -> DungeonTheme.VICTORY_ROAD
        biome == TtrpgBiome.VOLCANIC_CALDERA -> DungeonTheme.VOLCANO
        biome == TtrpgBiome.SNOW_ALPINE || biome == TtrpgBiome.TUNDRA -> DungeonTheme.ICE_CAVERN
        biome == TtrpgBiome.ANCIENT_RUINS -> DungeonTheme.RUINS
        else -> DungeonTheme.CAVE
    }

    fun generateDungeon(
        pin: TtrpgPin,
        region: TtrpgRegion,
        allPokemon: List<PokemonSummary>,
        allowedGens: Set<Int>
    ): GeneratedDungeon {
        val theme = themeFor(pin, region.biomeAt(pin.tileX, pin.tileY))
        val floorCount = when (pin.category) {
            TtrpgPinCategory.SHRINE -> 2
            TtrpgPinCategory.LEAGUE -> 2
            else -> 3
        }
        val biome = region.biomeAt(pin.tileX, pin.tileY)
        val table = PokemonEcologyEngine.buildEncounterTable(
            allPokemon = allPokemon,
            biome = biome,
            regionMinLevel = pin.recommendedLevel.coerceAtLeast(8),
            regionMaxLevel = (pin.recommendedLevel + 14).coerceAtMost(90),
            tileDifficulty = 0.8f,
            allowedGens = allowedGens,
            seed = region.seed xor pin.id.hashCode().toLong()
        )
        val linkedBossId = pin.linkedPokemonIds.firstOrNull()
        val fallbackBoss = table.lastOrNull { it.rarityLabel == "Secret" || it.rarityLabel == "Rare" } ?: table.firstOrNull()
        val bossSpeciesId = linkedBossId ?: fallbackBoss?.pokemonId ?: 248
        val bossName = allPokemon.firstOrNull { it.id == bossSpeciesId }?.displayName
            ?: fallbackBoss?.displayName
            ?: "Guardian"

        val floors = (1..floorCount).map { floorNum ->
            generateFloor(
                seed = region.seed xor (pin.id.hashCode().toLong() * 31L) xor (floorNum * 9973L),
                floorNumber = floorNum,
                isLastFloor = floorNum == floorCount,
                theme = theme,
                bossSpeciesId = bossSpeciesId,
                bossName = bossName,
                bossLevel = (pin.recommendedLevel + floorNum * 4).coerceIn(10, 95)
            )
        }
        return GeneratedDungeon(
            pinId = pin.id,
            name = pin.title,
            theme = theme,
            floors = floors
        )
    }

    fun generateFloor(
        seed: Long,
        floorNumber: Int,
        isLastFloor: Boolean,
        theme: DungeonTheme,
        bossSpeciesId: Int,
        bossName: String,
        bossLevel: Int,
        width: Int = 26,
        height: Int = 18
    ): DungeonFloor {
        var rng = BattleRngState(seed)
        val tiles = Array(width * height) { DungeonTile.VOID }
        val rooms = mutableListOf<DungeonRoom>()
        val targetRooms = (5 + floorNumber).coerceAtMost(8)

        var attempts = 0
        while (rooms.size < targetRooms && attempts < 140) {
            attempts++
            val (rwRaw, n1) = rng.nextInt(4)
            val (rhRaw, n2) = rng.nextInt(3)
            val rw = 3 + rwRaw // 3..6
            val rh = 3 + rhRaw // 3..5
            val maxX = (width - rw - 2).coerceAtLeast(1)
            val maxY = (height - rh - 2).coerceAtLeast(1)
            val (rxRaw, n3) = rng.nextInt(maxX)
            val (ryRaw, n4) = rng.nextInt(maxY)
            rng = n4
            val rx = 1 + rxRaw
            val ry = 1 + ryRaw
            val overlaps = rooms.any { o ->
                rx < o.x + o.w + 1 && rx + rw + 1 > o.x && ry < o.y + o.h + 1 && ry + rh + 1 > o.y
            }
            if (!overlaps) {
                rooms += DungeonRoom(rooms.size, rx, ry, rw, rh, "Chamber")
            }
        }

        // Guaranteed fallback layout if tight random packing yielded < 2 rooms
        if (rooms.size < 2) {
            rooms.clear()
            rooms += DungeonRoom(0, 2, 3, 5, 4, "Entry")
            rooms += DungeonRoom(1, 10, 8, 5, 4, "Hall")
            rooms += DungeonRoom(2, 18, 11, 5, 4, "Back Room")
        }

        fun setTile(x: Int, y: Int, t: DungeonTile) {
            if (x in 0 until width && y in 0 until height) tiles[y * width + x] = t
        }
        fun tileAt(x: Int, y: Int): DungeonTile =
            if (x in 0 until width && y in 0 until height) tiles[y * width + x] else DungeonTile.VOID

        // Carve rooms
        rooms.forEach { r ->
            for (y in r.y until r.y + r.h) {
                for (x in r.x until r.x + r.w) {
                    setTile(x, y, DungeonTile.FLOOR)
                }
            }
        }

        // Guarantee full connectivity by carving L-corridors between consecutive rooms
        val ordered = rooms.sortedBy { it.cx + it.cy * 0.35f }
        for (i in 0 until ordered.size - 1) {
            val a = ordered[i]
            val b = ordered[i + 1]
            var cx = a.cx
            var cy = a.cy
            val stepX = if (b.cx >= cx) 1 else -1
            while (cx != b.cx) {
                if (tileAt(cx, cy) == DungeonTile.VOID) setTile(cx, cy, DungeonTile.CORRIDOR)
                cx += stepX
            }
            val stepY = if (b.cy >= cy) 1 else -1
            while (cy != b.cy) {
                if (tileAt(cx, cy) == DungeonTile.VOID) setTile(cx, cy, DungeonTile.CORRIDOR)
                cy += stepY
            }
        }

        // Surround carved spaces with crisp stone walls
        for (y in 0 until height) {
            for (x in 0 until width) {
                if (tileAt(x, y) != DungeonTile.VOID) continue
                var nearOpen = false
                for (dy in -1..1) {
                    for (dx in -1..1) {
                        val nb = tileAt(x + dx, y + dy)
                        if (nb != DungeonTile.VOID && nb != DungeonTile.WALL) {
                            nearOpen = true
                        }
                    }
                }
                if (nearOpen) setTile(x, y, DungeonTile.WALL)
            }
        }

        val entry = ordered.first()
        val finalRoom = ordered.last()
        setTile(entry.cx, entry.cy, if (floorNumber == 1) DungeonTile.ENTRANCE else DungeonTile.STAIRS_UP)
        setTile(finalRoom.cx, finalRoom.cy, if (isLastFloor) DungeonTile.BOSS else DungeonTile.STAIRS_DOWN)

        val lootTable = mutableMapOf<Int, String>()
        ordered.drop(1).dropLast(1).forEachIndexed { idx, room ->
            when (idx % 5) {
                0 -> {
                    setTile(room.cx, room.cy, DungeonTile.CHEST)
                    val (lIdx, next) = rng.nextInt(lootNames.size)
                    rng = next
                    lootTable[room.cy * width + room.cx] = lootNames[lIdx]
                }
                1 -> setTile(room.cx, room.cy, DungeonTile.KEY_PEDESTAL)
                2 -> setTile(room.cx, room.cy, DungeonTile.TRAP)
                3 -> {
                    setTile(room.cx, room.cy, DungeonTile.SWITCH)
                    if (room.w >= 4 && room.cx + 1 < room.x + room.w) {
                        setTile(room.cx + 1, room.cy, DungeonTile.BOULDER)
                    }
                }
                else -> {
                    setTile(room.cx, room.cy, if (theme == DungeonTheme.SHRINE) DungeonTile.SHRINE else DungeonTile.SPRING)
                }
            }
            if (idx == 0 && room.h >= 4 && room.cy + 1 < room.y + room.h) {
                setTile(room.cx, room.cy + 1, DungeonTile.CRUMBLE_FLOOR)
            }
        }
        val hasKey = tiles.any { it == DungeonTile.KEY_PEDESTAL }
        if (hasKey) {
            val doorCandidates = listOf(
                finalRoom.x - 1 to finalRoom.cy,
                finalRoom.cx to finalRoom.y - 1,
                finalRoom.x + finalRoom.w to finalRoom.cy,
                finalRoom.cx to finalRoom.y + finalRoom.h
            )
            for ((dx, dy) in doorCandidates) {
                if (tileAt(dx, dy) == DungeonTile.CORRIDOR) {
                    setTile(dx, dy, DungeonTile.LOCKED_DOOR)
                    break
                }
            }
        }

        return DungeonFloor(
            floorNumber = floorNumber,
            label = "B${floorNumber}F",
            width = width,
            height = height,
            tiles = tiles,
            rooms = ordered,
            entranceX = entry.cx,
            entranceY = entry.cy,
            exitX = finalRoom.cx,
            exitY = finalRoom.cy,
            theme = theme,
            bossSpeciesId = bossSpeciesId,
            bossName = bossName,
            bossLevel = bossLevel,
            lootTable = lootTable
        )
    }

    /** Reveals circular fog around a player tile inside a dungeon floor. */
    fun revealFloorFog(fog: BooleanArray, width: Int, height: Int, cx: Int, cy: Int, radius: Int = 3): BooleanArray {
        val next = fog.copyOf()
        val r2 = radius * radius
        for (y in max(0, cy - radius)..min(height - 1, cy + radius)) {
            for (x in max(0, cx - radius)..min(width - 1, cx + radius)) {
                val dx = x - cx
                val dy = y - cy
                if (dx * dx + dy * dy <= r2) {
                    next[y * width + x] = true
                }
            }
        }
        return next
    }

    /** Simple BFS connectivity verification used by tests and generator sanity checks. */
    fun isConnected(floor: DungeonFloor): Boolean {
        val visited = BooleanArray(floor.width * floor.height)
        val queue = ArrayDeque<Pair<Int, Int>>()
        queue.add(floor.entranceX to floor.entranceY)
        visited[floor.index(floor.entranceX, floor.entranceY)] = true
        while (queue.isNotEmpty()) {
            val (x, y) = queue.removeFirst()
            if (x == floor.exitX && y == floor.exitY) return true
            for ((dx, dy) in listOf(1 to 0, -1 to 0, 0 to 1, 0 to -1)) {
                val nx = x + dx
                val ny = y + dy
                if (!floor.inBounds(nx, ny)) continue
                val idx = floor.index(nx, ny)
                val nextTile = floor.tileAt(nx, ny)
                if (!visited[idx] && (nextTile.walkable || nextTile == DungeonTile.LOCKED_DOOR)) {
                    visited[idx] = true
                    queue.add(nx to ny)
                }
            }
        }
        return false
    }
}
