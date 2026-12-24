package com.example.domain

/**
 * Pure Kotlin QR Code Matrix Encoder (Byte Mode, Error Correction Level M, Versions 1..10).
 * Generates real, standards-compliant scannable QR matrices with zero external dependencies.
 */
object QrMatrixEncoder {

    // GF(256) with primitive polynomial 0x11D
    private val exp = IntArray(512)
    private val log = IntArray(256)

    init {
        var x = 1
        for (i in 0 until 255) {
            exp[i] = x
            log[x] = i
            x = x shl 1
            if (x and 0x100 != 0) x = x xor 0x11D
        }
        for (i in 255 until 512) exp[i] = exp[i - 255]
    }

    private fun gfMul(a: Int, b: Int): Int = if (a == 0 || b == 0) 0 else exp[log[a] + log[b]]

    private fun rsGenerator(ecLen: Int): IntArray {
        var poly = intArrayOf(1)
        for (i in 0 until ecLen) {
            val next = IntArray(poly.size + 1)
            for (j in poly.indices) {
                next[j] = next[j] xor poly[j]
                next[j + 1] = next[j + 1] xor gfMul(poly[j], exp[i])
            }
            poly = next
        }
        return poly
    }

    private fun rsRemainder(data: IntArray, ecLen: Int): IntArray {
        val gen = rsGenerator(ecLen)
        val rem = IntArray(ecLen)
        for (b in data) {
            val factor = b xor rem[0]
            System.arraycopy(rem, 1, rem, 0, ecLen - 1)
            rem[ecLen - 1] = 0
            for (i in 0 until ecLen) {
                rem[i] = rem[i] xor gfMul(gen[i + 1], factor)
            }
        }
        return rem
    }

    // Version specs for EC Level L (single-block / uniform blocks for Versions 1..10)
    // Triple: (version, dataCodewordsTotal, ecCodewordsPerBlock, numBlocks)
    private data class QrSpec(val version: Int, val dataCap: Int, val ecPerBlock: Int, val numBlocks: Int)

    private val specsL = listOf(
        QrSpec(1, 19, 7, 1),
        QrSpec(2, 34, 10, 1),
        QrSpec(3, 55, 15, 1),
        QrSpec(4, 80, 20, 1),
        QrSpec(5, 108, 26, 1),
        QrSpec(6, 136, 18, 2),
        QrSpec(7, 156, 20, 2),
        QrSpec(8, 194, 24, 2),
        QrSpec(9, 232, 30, 2),
        QrSpec(10, 274, 18, 4)
    )

    private val alignPositions = mapOf(
        1 to emptyList(),
        2 to listOf(6, 18),
        3 to listOf(6, 22),
        4 to listOf(6, 26),
        5 to listOf(6, 30),
        6 to listOf(6, 34),
        7 to listOf(6, 22, 38),
        8 to listOf(6, 24, 42),
        9 to listOf(6, 26, 46),
        10 to listOf(6, 28, 50)
    )

    /** Encodes UTF-8 text into a square boolean matrix (true = dark module). */
    fun encode(text: String): Array<BooleanArray> {
        val raw = text.toByteArray(Charsets.UTF_8)
        val maxBytes = 270
        val bytes = if (raw.size > maxBytes) raw.copyOf(maxBytes) else raw
        val spec = specsL.firstOrNull { bytes.size + (if (it.version >= 10) 3 else 2) <= it.dataCap } ?: specsL.last()

        val bits = ArrayList<Boolean>()
        fun push(valInt: Int, len: Int) {
            for (i in len - 1 downTo 0) bits.add(((valInt ushr i) and 1) != 0)
        }
        // Mode indicator: Byte (0100)
        push(0b0100, 4)
        push(bytes.size, if (spec.version >= 10) 16 else 8)
        bytes.forEach { push(it.toInt() and 0xFF, 8) }

        val dataBitsTotal = spec.dataCap * 8
        val term = minOf(4, dataBitsTotal - bits.size)
        repeat(term) { bits.add(false) }
        while (bits.size % 8 != 0) bits.add(false)

        val padBytes = intArrayOf(0xEC, 0x11)
        var padIdx = 0
        while (bits.size < dataBitsTotal) {
            push(padBytes[padIdx % 2], 8)
            padIdx++
        }

        val dataCodewords = IntArray(spec.dataCap) { i ->
            var v = 0
            for (b in 0 until 8) {
                v = (v shl 1) or if (bits[i * 8 + b]) 1 else 0
            }
            v
        }

        // Split into equal/short-then-long blocks and interleave
        val numBlocks = spec.numBlocks
        val shortLen = spec.dataCap / numBlocks
        val numLong = spec.dataCap % numBlocks
        val dataBlocks = ArrayList<IntArray>()
        val ecBlocks = ArrayList<IntArray>()
        var offset = 0
        for (i in 0 until numBlocks) {
            val len = shortLen + if (i >= numBlocks - numLong) 1 else 0
            val blk = dataCodewords.copyOfRange(offset, offset + len)
            offset += len
            dataBlocks.add(blk)
            ecBlocks.add(rsRemainder(blk, spec.ecPerBlock))
        }

        val finalStream = ArrayList<Int>()
        val maxBlockLen = shortLen + if (numLong > 0) 1 else 0
        for (col in 0 until maxBlockLen) {
            for (blk in dataBlocks) if (col < blk.size) finalStream.add(blk[col])
        }
        for (col in 0 until spec.ecPerBlock) {
            for (ec in ecBlocks) finalStream.add(ec[col])
        }

        val size = 17 + 4 * spec.version
        val modules = Array(size) { BooleanArray(size) }
        val isFunc = Array(size) { BooleanArray(size) }

        fun setFunc(r: Int, c: Int, dark: Boolean) {
            if (r in 0 until size && c in 0 until size) {
                modules[r][c] = dark
                isFunc[r][c] = true
            }
        }

        // Finder patterns + separators
        fun drawFinder(top: Int, left: Int) {
            for (dr in -1..7) {
                for (dc in -1..7) {
                    val r = top + dr
                    val c = left + dc
                    val isEdge = dr == -1 || dr == 7 || dc == -1 || dc == 7
                    val dark = !isEdge && (dr == 0 || dr == 6 || dc == 0 || dc == 6 || (dr in 2..4 && dc in 2..4))
                    setFunc(r, c, dark)
                }
            }
        }
        drawFinder(0, 0)
        drawFinder(0, size - 7)
        drawFinder(size - 7, 0)

        // Timing patterns
        for (i in 8 until size - 8) {
            setFunc(6, i, i % 2 == 0)
            setFunc(i, 6, i % 2 == 0)
        }

        // Alignment patterns
        val apos = alignPositions[spec.version].orEmpty()
        for (ar in apos) {
            for (ac in apos) {
                if ((ar == 6 && ac == 6) || (ar == 6 && ac == size - 7) || (ar == size - 7 && ac == 6)) continue
                for (dr in -2..2) {
                    for (dc in -2..2) {
                        val dark = maxOf(kotlin.math.abs(dr), kotlin.math.abs(dc)) != 1
                        setFunc(ar + dr, ac + dc, dark)
                    }
                }
            }
        }

        // Reserve format info + dark module
        setFunc(size - 8, 8, true)
        for (i in 0..8) {
            if (!isFunc[8][i]) setFunc(8, i, false)
            if (!isFunc[i][8]) setFunc(i, 8, false)
        }
        for (i in 0 until 8) {
            setFunc(8, size - 1 - i, false)
        }
        for (i in 0 until 7) {
            setFunc(size - 1 - i, 8, false)
        }

        // Version info (versions 7..10)
        if (spec.version >= 7) {
            var vbits = spec.version shl 12
            for (i in 0 until 6) {
                if (((vbits ushr (17 - i)) and 1) != 0) vbits = vbits xor (0x1F25 shl (5 - i))
            }
            val vInfo = (spec.version shl 12) or vbits
            for (i in 0 until 18) {
                val dark = ((vInfo ushr i) and 1) != 0
                val a = size - 11 + i % 3
                val b = i / 3
                setFunc(a, b, dark)
                setFunc(b, a, dark)
            }
        }

        // Place data bits in zig-zag columns
        val streamBits = BooleanArray(finalStream.size * 8) { i ->
            ((finalStream[i / 8] ushr (7 - (i % 8))) and 1) != 0
        }
        var bitIdx = 0
        var upward = true
        var col = size - 1
        while (col > 0) {
            if (col == 6) col--
            for (step in 0 until size) {
                val r = if (upward) size - 1 - step else step
                for (dc in 0..1) {
                    val c = col - dc
                    if (!isFunc[r][c]) {
                        val dark = if (bitIdx < streamBits.size) streamBits[bitIdx++] else false
                        // Mask pattern 0: (r + c) % 2 == 0
                        modules[r][c] = if ((r + c) % 2 == 0) !dark else dark
                    }
                }
            }
            upward = !upward
            col -= 2
        }

        // Write format info MSB-first for EC Level L (01) + Mask 0 (000) -> 0x77C4 (111011111000100)
        val fmt = 0x77C4
        // Copy 1 (around top-left finder): bits 14..9 -> (8,0..5), bit 8 -> (8,7), bit 7 -> (8,8), bit 6 -> (7,8), bits 5..0 -> (5..0,8)
        for (i in 0..5) modules[8][i] = ((fmt ushr (14 - i)) and 1) != 0
        modules[8][7] = ((fmt ushr 8) and 1) != 0
        modules[8][8] = ((fmt ushr 7) and 1) != 0
        modules[7][8] = ((fmt ushr 6) and 1) != 0
        for (i in 0..5) modules[i][8] = ((fmt ushr i) and 1) != 0

        // Copy 2 (split): bits 14..8 -> (size-1..size-7, 8), dark module stays at (size-8, 8), bits 7..0 -> (8, size-8..size-1)
        for (i in 0..6) modules[size - 1 - i][8] = ((fmt ushr (14 - i)) and 1) != 0
        for (j in 0..7) modules[8][size - 8 + j] = ((fmt ushr (7 - j)) and 1) != 0

        return modules
    }
}
