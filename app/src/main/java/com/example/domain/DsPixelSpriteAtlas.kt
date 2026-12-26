package com.example.domain

/**
 * Pure Kotlin Gen 4/5 Nintendo DS 16×16 Pixel-Art Sprite & Tile Atlas.
 *
 * All glyphs are authored as crisp 16×16 ASCII pixel matrices compiled once into flat IntArrays
 * (~120 KB total memory, zero PNG bloat, 100% JVM-testable).
 *
 * Legend for glyph strings:
 *  '.' = transparent
 *  'O' = dark tinted outline
 *  'S' = core shadow
 *  'B' = base midtone
 *  'H' = sunlit highlight
 *  'A' = accent / blossom / magma / glowing eye
 *  'T' = trunk / timber brown light
 *  't' = trunk / timber brown dark
 *  'W' = pure crisp white / snow / sail
 *  'G' = window glass (glows warm gold at NIGHT!)
 *  'R' = enamel crimson (Poké Center / Gym roof / Torii)
 *  'r' = dark crimson shade
 *  'Y' = gold / brass (League crest / Campfire / Crown)
 *  'C' = cyan / crystal / orb
 *  'k' = soft ground drop shadow
 */
object DsPixelSpriteAtlas {
    const val TILE = 16
    const val PIXELS = TILE * TILE

    /** Compiled 16×16 glyph holding symbol chars as bytes (0 = transparent). */
    class Glyph(rows: Array<String>) {
        val codes = ByteArray(PIXELS)

        init {
            require(rows.size == TILE) { "Glyph must have $TILE rows, got ${rows.size}" }
            for (y in 0 until TILE) {
                val row = rows[y]
                require(row.length == TILE) { "Glyph row $y must have $TILE cols, got ${row.length}" }
                val base = y * TILE
                for (x in 0 until TILE) {
                    val ch = row[x]
                    codes[base + x] = if (ch == '.') 0 else ch.code.toByte()
                }
            }
        }
    }

    // --- Natural Biome Props (16×16 HGSS / BW style) ---

    val TREE_DECIDUOUS = Glyph(arrayOf(
        ".....OOOOOO.....",
        "...OOHHBBHHOO...",
        "..OHHBBBBBBHHO..",
        ".OHBBBBHBBBBBHO.",
        ".OBBBBHHBBBBBBO.",
        "OHBBBBBBBBBBBBSO",
        "OBBHHBBBBBBBSBSO",
        "OBBBBBBBSSBBBBSO",
        ".OSSBBSSSSBBSSO.",
        "..OSSSSSSSSSSO..",
        "...OOkOkkOkOO...",
        "....kOOTTOOk....",
        "....kOOTtOOk....",
        "....kOOttOOk....",
        "...kkOOttOOkk...",
        "....kkkkkkkk...."
    ))

    val TREE_PINE = Glyph(arrayOf(
        ".......OO.......",
        "......OHHO......",
        ".....OHBBHO.....",
        "....OOBBBBSO....",
        ".....OHBBHO.....",
        "....OHBBBBHO....",
        "...OBBBBBBSBO...",
        "..OOSBBBBBSSOO..",
        "....OBBBBBBO....",
        "...OHBBBBBBHO...",
        "..OBBBBBBBBBSO..",
        ".OSSSBBBBBBSSSO.",
        "..OOOOOTtOOOOO..",
        ".....kOTtOk.....",
        "....kkOTtOkk....",
        ".....kkkkkk....."
    ))

    val TREE_PALM = Glyph(arrayOf(
        "...OOOO..OOOO...",
        "..OHHBHOOOHBHO..",
        ".OHBBBSOOSBBBHO.",
        "OBBS..OAAO..SBBO",
        "OO...OOTTOO...OO",
        "....OHOTtOHO....",
        "...OBSOTtOSBO...",
        "...OO..Tt..OO...",
        ".......TT.......",
        "......kTt.......",
        "......kTT.......",
        "......kTt.......",
        "......kTTk......",
        ".....kkTtkk.....",
        "....kkkTTkkk....",
        "................"
    ))

    val FLOWERS_CLUSTER = Glyph(arrayOf(
        "................",
        "................",
        "...WW......AA...",
        "..WAAW....AYYA..",
        "...WW..OO..AA...",
        "......OSSO......",
        "......OSSO...WW.",
        "..AA..kOOk..WAAW",
        ".AYYA..kk....WW.",
        "..AA........kOOk",
        ".kOOk...AA...kk.",
        "..kk...AYYA.....",
        "........AA......",
        ".......kOOk.....",
        "........kk......",
        "................"
    ))

    val SWAMP_REEDS = Glyph(arrayOf(
        "................",
        "....O....O......",
        "...OAO..OAO.....",
        "...OSO..OSO..O..",
        "....O....O..OAO.",
        "....S..O.S..OSO.",
        "....S.OAO...O.O.",
        "....S.OSO..S..S.",
        "...S..S.S.SS.SS.",
        "..OSSSSSS.SSSS..",
        ".OBBHHBBBO.SSO..",
        ".OBBBHBBBO..k...",
        "..OSSSSSO..kkk..",
        "...kkkkk........",
        "................",
        "................"
    ))

    val DESERT_CACTUS = Glyph(arrayOf(
        "................",
        "......OOOO......",
        ".....OHBBHO.....",
        "..OO.OHBSHO.OO..",
        ".OBHOOHBSHOOHBO.",
        ".OBSOOHBSHOOSBO.",
        ".OBSOOOBSOOOSBO.",
        ".OSSSSOBSOSSSSO.",
        "..OOOOOBSOOOOO..",
        ".....OHBSHO.....",
        ".....OHBSHO.....",
        ".....OHBSHO.....",
        ".....OSSSSO.....",
        "....kkOOOOkk....",
        "....kkkkkkkk....",
        "................"
    ))

    val MOUNTAIN_PEAK = Glyph(arrayOf(
        ".......OO.......",
        "......OWWO......",
        ".....OWWWWO.....",
        "....OWWHHWWO....",
        "...OHWWHBBWWO...",
        "..OHHBBBBBBSSO..",
        ".OHBBBBSSBBBSSO.",
        ".OBBBSSSSSSBSBSO",
        "OHBBBSSSSSBBBSSO",
        "OBBHHSSSBBBBSSSO",
        "OBBBSSBBBBSSBBBO",
        "OSSSSBBBBSSBBBBO",
        "OOSSBBBBSSBBBSSO",
        ".OOOOOOOOOOOOOO.",
        "..kkkkkkkkkkkk..",
        "................"
    ))

    val VOLCANO_VENT = Glyph(arrayOf(
        "......AAAA......",
        ".....AYYYYA.....",
        "....OAAYYAAO....",
        "...OOAAAAAAOO...",
        "..OOBBAAAABBOO..",
        ".OBBSBBSSBBSBBO.",
        ".OBSBBSSBBSSBBO.",
        "OBSSBBASBBSBASSO",
        "OBBSSBASSBSSBBBO",
        "OBBBSSBBBBSSBBBO",
        "OSSSSBBBBSSBBBBO",
        "OOSSBBBBSSBBBSSO",
        ".OOOOOOOOOOOOOO.",
        "..kkkkkkkkkkkk..",
        "................",
        "................"
    ))

    val RUIN_PILLAR = Glyph(arrayOf(
        "................",
        "...OOOOOOOOOO...",
        "..OHHHHHHHHHHO..",
        "..OBBSSSSSSBSO..",
        "...OOHBSSBHOO...",
        "...OOHBSSBHOO...",
        "...OOHBSSBHAA...",
        "...OOHBSSBHOO...",
        "...OOHBSSBHAA...",
        "...OOHBSSBHOO...",
        "..OHHBBBBBBHHO..",
        "..OBBSSSSSSBBO..",
        "..OOOOOOOOOOOO..",
        "...kkkkkkkkkk...",
        "................",
        "................"
    ))

    val URBAN_BLOCK = Glyph(arrayOf(
        "..OOOOOOOOOOOO..",
        ".OHHHHHHHHHHHHO.",
        ".OBBBBBBBBBBBBSO",
        ".OBGGBBGGGBBGGBO",
        ".OBGGBBGGGBBGGBO",
        ".OBBBBBBBBBBBBSO",
        ".OBGGBBGGGBBGGBO",
        ".OBGGBBGGGBBGGBO",
        ".OBBBBBBBBBBBBSO",
        ".OBBBBOOOBBBBBSO",
        ".OBBBOGGGOBBBBSO",
        ".OBBBOGGGOBBBBSO",
        ".OSSSOOOOSSSBSSO",
        ".OOOOOOOOOOOOOO.",
        "..kkkkkkkkkkkk..",
        "................"
    ))

    val PIER_PLANK = Glyph(arrayOf(
        "OOOOtOOOOtOOOOtO",
        "TTTTtTTTTtTTTTtT",
        "BBBBtBBBBtBBBBtB",
        "tttttttttttttttt",
        "OOtOOOOtOOOOtOOO",
        "TTtTTTTtTTTTtTTT",
        "BBtBBBBtBBBBtBBB",
        "tttttttttttttttt",
        "OOOOtOOOOtOOOOtO",
        "TTTTtTTTTtTTTTtT",
        "BBBBtBBBBtBBBBtB",
        "tttttttttttttttt",
        "OOtOOOOtOOOOtOOO",
        "TTtTTTTtTTTTtTTT",
        "BBtBBBBtBBBBtBBB",
        "tttttttttttttttt"
    ))

    val SNOW_CRYSTAL = Glyph(arrayOf(
        "................",
        ".......OO.......",
        "......OCWO......",
        ".....OCWWCO.....",
        "....OCWWCCCO....",
        "...OCCWWCCCSO...",
        "...OCCCWCCCSO...",
        "....OCCCCCSO....",
        ".....OCCCSO.....",
        "......OCSO......",
        ".......OO.......",
        "......kkkk......",
        "................",
        "................",
        "................",
        "................"
    ))

    // --- Handcrafted 16×16 POI Landmarks (all 12 TtrpgPinCategory entries) ---

    val POI_TOWN = Glyph(arrayOf(
        "....OOOOOOOO....",
        "...ORRRRRRRRO...",
        "..ORRRWWWRRRRO..",
        ".ORRRWRRRWRRRRO.",
        "ORrrrrWWWRrrrrRO",
        "OOOOOOOOOOOOOOOO",
        ".OWWWWWWWWWWWWO.",
        ".OWGGWWOOOWGGWO.",
        ".OWGGWOGGGOGGWO.",
        ".OWWWWOGGGOWWWO.",
        ".OWWWWOGGGOWWWO.",
        ".OSSSSOOOOOSSSO.",
        ".OOOOOOOOOOOOOO.",
        "..kkkkkkkkkkkk..",
        "................",
        "................"
    ))

    val POI_CITY = Glyph(arrayOf(
        "......OOOOOO....",
        ".OOOO.OCCCCO....",
        "OCCCCOOGGGGOOOO.",
        "OGGGGOOCCCCOGGGO",
        "OCCCCOOGGGGOCGCO",
        "OGGGGOOCCCCOGGGO",
        "OCCCCOOGGGGOCGCO",
        "OGGGGOOCCCCOGGGO",
        "OCCCCOOGGGGOCGCO",
        "OGGGGOOCCCCOGGGO",
        "OCCCCOOGGGGOCGCO",
        "OSSOOOOOGGOOOSSO",
        "OOOOOOOOOOOOOOOO",
        ".kkkkkkkkkkkkkk.",
        "................",
        "................"
    ))

    val POI_GYM = Glyph(arrayOf(
        "....OOOOOOOO....",
        "..OORRRRRRRROO..",
        ".ORRRRRRRRRRRRO.",
        "ORRRRWWWWWWrrrRO",
        "OrrrrWWOOWWrrrRO",
        "OOOOOOOOOOOOOOOO",
        "OWWWWWWWWWWWWWWO",
        "OWGGOORRRROOGGWO",
        "OWGGOOWWWWOOGGWO",
        "OWWWWOOGGOOWWWWO",
        "OWWWWOGGGGOWWWWO",
        "OSSSSOOOOOOOSSSO",
        "OOOOOOOOOOOOOOOO",
        ".kkkkkkkkkkkkkk.",
        "................",
        "................"
    ))

    val POI_LEAGUE = Glyph(arrayOf(
        ".......OO.......",
        "......OYYO......",
        "..OO.OYYYYO.OO..",
        ".OYYOOWWWWOOYYO.",
        ".OYYOORRRROOYYO.",
        ".OYYOYYYYYYOYYO.",
        ".OOOOOOOOOOOOOO.",
        ".OWWWYYYYYYWWWO.",
        ".OWGGOYYYYOGGWO.",
        ".OWGGOOYYOOGGWO.",
        ".OWWWOOCCOOOWWO.",
        ".OSSSSOOOOOSSSO.",
        ".OOOOOOOOOOOOOO.",
        "..kkkkkkkkkkkk..",
        "................",
        "................"
    ))

    val POI_PORT = Glyph(arrayOf(
        "......OOOO......",
        ".....ORRRRO.....",
        ".....OWWWWO.....",
        ".....OYYYYO.....",
        ".....ORRRRO.....",
        ".....OWWWWO.....",
        ".....ORRRRO.....",
        ".OOOOOWWWOOOOOO.",
        "OTTTTTTTTTTTTTTO",
        "OBBBBBBBBBBBBBBO",
        "OtttOOttttOOtttO",
        "CCCCCCCCCCCCCCCC",
        "CCWWCCCCCCCCWWCC",
        "CCCCCCCCCCCCCCCC",
        "................",
        "................"
    ))

    val POI_DUNGEON = Glyph(arrayOf(
        "....OOOOOOOO....",
        "..OOBBBBBBBBOO..",
        ".OBBHHBBBBSSBBO.",
        "OBBHHBSSSSSBSSBO",
        "OBBBSSOOOOOSSBBO",
        "OBBSSOOOOOOOSSBO",
        "OBBSOOOOOOOOOSBO",
        "OBBSOOOOOOOOOSBO",
        "OBBSOOOOOOOOOSBO",
        "OBBSOOOOOOOOOSBO",
        "OSSSOTtOOtTOSSSO",
        "OOOOOOtOOtOOOOOO",
        "..kkkkOOOOkkkk..",
        "................",
        "................",
        "................"
    ))

    val POI_SHRINE = Glyph(arrayOf(
        "OOOOOOOOOOOOOOOO",
        "ORRRRRRRRRRRRRRO",
        ".OrrrrrrrrrrrrO.",
        "...OORRRRRROO...",
        "..O..ORrrRO..O..",
        "..O...OYYO...O..",
        "..OR..CCCC..RO..",
        "..OR.CWWWWC.RO..",
        "..OR.CWWWWC.RO..",
        "..OR..CCCC..RO..",
        "..OR........RO..",
        "..OR........RO..",
        ".OOrO......OOrO.",
        ".OOOOkkkkkkOOOO.",
        "................",
        "................"
    ))

    val POI_ROAMING = Glyph(arrayOf(
        ".......OO.......",
        "......OYYO......",
        ".....OYYYYO.....",
        "....OYWWWWYO....",
        "OOOOYWWCCWWYOOOO",
        ".OYYYWCCCCWYYYO.",
        "..OYYWWCCWWYYO..",
        "...OYYYYYYYYO...",
        "..OYYO.OO.OYYO..",
        "..OYO..kk..OYO..",
        "..OO........OO..",
        "................",
        "................",
        "................",
        "................",
        "................"
    ))

    val POI_CAMP = Glyph(arrayOf(
        "................",
        "......OO........",
        ".....OWWO.......",
        "....OWBBWO......",
        "...OWBBBBSO..O..",
        "..OWBBOBBSSO.AO.",
        ".OWBBOBBBSSOAYAO",
        "OWWWOOOOOSSOAYAO",
        "OOOOOOOOOOOOOAO.",
        ".kkkkkkkkkkk.kk.",
        "................",
        "................",
        "................",
        "................",
        "................",
        "................"
    ))

    val POI_QUEST = Glyph(arrayOf(
        "....OOOOOOOO....",
        "...OYYYYYYYYO...",
        "...OYWWWWWWYO...",
        "...OYWOYYOWYO...",
        "...OYWWYYWWYO...",
        "...OYWWWWWWYO...",
        "...OYWWYYWWYO...",
        "...OYWWWWWWYO...",
        "...OYYYYYYYYO...",
        "....OOOTtOOO....",
        "......OTtO......",
        "......OTtO......",
        ".....kkOOkk.....",
        "................",
        "................",
        "................"
    ))

    val POI_DANGER = Glyph(arrayOf(
        "....OOOOOOOO....",
        "..OORRRRRRRROO..",
        ".ORRRWWWWWWWRRO.",
        ".ORRWOOOOOOWRRO.",
        ".ORRWOWOOOWWRRO.",
        ".ORRWOOOOOOWRRO.",
        ".ORRRWWOOOWWRRO.",
        "..ORRWOWOWOWRO..",
        "..ORRRRRRRRRRO..",
        "...OORRRRRROO...",
        ".....OOOOOO.....",
        "......kkkk......",
        "................",
        "................",
        "................",
        "................"
    ))

    val POI_GM = Glyph(arrayOf(
        ".......OO.......",
        "......OCCO......",
        ".....OCWWCO.....",
        "....OCWWWWCO....",
        "...OCWWCCWWCO...",
        "...OCWWCCWWCO...",
        "....OCWWWWCO....",
        ".....OCWWCO.....",
        "......OCCO......",
        ".......OO.......",
        ".......OO.......",
        "......kkkk......",
        "................",
        "................",
        "................",
        "................"
    ))

    // --- Pixel Compass Rose (16×16 for HUD) ---

    val COMPASS_ROSE = Glyph(arrayOf(
        ".......RR.......",
        "......ORRO......",
        "......ORRO......",
        ".....ORWWRO.....",
        ".....ORrrRO.....",
        "....ORrrrrRO....",
        "..O.OSSSSSSO.O..",
        "OOOOOSSSSSSOOOOO",
        "OOOOOBBBBBBOOOOO",
        "..O.OBBBBBBO.O..",
        "....OBBBBBBO....",
        ".....OSSSSO.....",
        ".....OSSSSO.....",
        "......OSSO......",
        "......OSSO......",
        ".......OO......."
    ))

    fun landmarkGlyphFor(category: TtrpgPinCategory): Glyph = when (category) {
        TtrpgPinCategory.CITY -> POI_CITY
        TtrpgPinCategory.TOWN -> POI_TOWN
        TtrpgPinCategory.GYM -> POI_GYM
        TtrpgPinCategory.LEAGUE -> POI_LEAGUE
        TtrpgPinCategory.PORT -> POI_PORT
        TtrpgPinCategory.DUNGEON -> POI_DUNGEON
        TtrpgPinCategory.SHRINE -> POI_SHRINE
        TtrpgPinCategory.ROAMING -> POI_ROAMING
        TtrpgPinCategory.CAMP -> POI_CAMP
        TtrpgPinCategory.QUEST -> POI_QUEST
        TtrpgPinCategory.DANGER -> POI_DANGER
        TtrpgPinCategory.GM_NOTE -> POI_GM
    }

    /** Resolves a glyph symbol byte to an ARGB pixel using the active biome ramp & lighting. */
    fun resolvePixel(
        code: Byte,
        ramp: DsRamp,
        timeOfDay: TimeOfDay,
        allowNightWindowGlow: Boolean,
        darkTheme: Boolean,
        season: WorldSeason
    ): Int {
        val ch = code.toInt().toChar()
        val isNight = timeOfDay == TimeOfDay.NIGHT
        return when (ch) {
            'O' -> ramp.outline
            'S' -> ramp.shadow
            'B' -> ramp.base
            'H' -> ramp.highlight
            'A' -> ramp.accent
            'T' -> DsPixelPalettes.applyLighting(DsPixelPalettes.trunkLight, timeOfDay, darkTheme)
            't' -> DsPixelPalettes.applyLighting(DsPixelPalettes.trunkDark, timeOfDay, darkTheme)
            'W' -> if (season == WorldSeason.WINTER) {
                DsPixelPalettes.applyLighting(DsPixelPalettes.rgb(242, 248, 255), timeOfDay, darkTheme)
            } else {
                DsPixelPalettes.applyLighting(DsPixelPalettes.rgb(248, 246, 238), timeOfDay, darkTheme)
            }
            'G' -> if (isNight && allowNightWindowGlow) {
                DsPixelPalettes.windowNightGlow // unlit warm gold glow!
            } else {
                DsPixelPalettes.applyLighting(DsPixelPalettes.windowDay, timeOfDay, darkTheme)
            }
            'R' -> DsPixelPalettes.applyLighting(DsPixelPalettes.rgb(212, 56, 56), timeOfDay, darkTheme)
            'r' -> DsPixelPalettes.applyLighting(DsPixelPalettes.rgb(148, 34, 38), timeOfDay, darkTheme)
            'Y' -> if (isNight && allowNightWindowGlow) {
                DsPixelPalettes.rgb(252, 212, 82)
            } else {
                DsPixelPalettes.applyLighting(DsPixelPalettes.rgb(242, 194, 58), timeOfDay, darkTheme)
            }
            'C' -> if (isNight && allowNightWindowGlow) {
                DsPixelPalettes.rgb(104, 232, 246)
            } else {
                DsPixelPalettes.applyLighting(DsPixelPalettes.rgb(68, 196, 232), timeOfDay, darkTheme)
            }
            'k' -> DsPixelPalettes.groundShadow
            else -> 0
        }
    }

    /** Renders a standalone 16×16 ARGB IntArray for any POI landmark (for HUD/tests). */
    fun rasterizeLandmark(
        category: TtrpgPinCategory,
        season: WorldSeason = WorldSeason.SUMMER,
        timeOfDay: TimeOfDay = TimeOfDay.DAY,
        darkTheme: Boolean = false
    ): IntArray {
        val out = IntArray(PIXELS)
        val glyph = landmarkGlyphFor(category)
        val ramp = DsPixelPalettes.biomeRamp(TtrpgBiome.GRASSLAND, season, darkTheme, timeOfDay)
        for (i in 0 until PIXELS) {
            val code = glyph.codes[i]
            if (code != 0.toByte()) {
                out[i] = resolvePixel(code, ramp, timeOfDay, allowNightWindowGlow = true, darkTheme = darkTheme, season = season)
            }
        }
        return out
    }
}
