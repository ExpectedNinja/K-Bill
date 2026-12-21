package com.kbill.app.util

/**
 * Pure-Kotlin ISO 18004 QR Code matrix generator (Versions 1..10, Byte mode, ECC Level L).
 * Zero external dependencies — renders crisp scannable QR matrices for UPI & Customer QR dialogs.
 */
object QrCodeGenerator {

    private data class VersionInfo(
        val version: Int,
        val size: Int,
        val totalCodewords: Int,
        val ecCodewordsPerBlock: Int,
        val numBlocksGroup1: Int,
        val dataCodewordsGroup1: Int,
        val numBlocksGroup2: Int = 0,
        val dataCodewordsGroup2: Int = 0,
        val alignmentCenters: IntArray = intArrayOf()
    ) {
        val totalDataCodewords: Int
            get() = numBlocksGroup1 * dataCodewordsGroup1 + numBlocksGroup2 * dataCodewordsGroup2
        val byteCapacity: Int
            get() = ((totalDataCodewords * 8 - (4 + if (version <= 9) 8 else 16)) / 8).coerceAtLeast(0)
    }

    // Standard QR ECC Level L parameters for Versions 1..10
    private val VERSIONS = listOf(
        VersionInfo(1, 21, 26, 7, 1, 19, 0, 0, intArrayOf()),
        VersionInfo(2, 25, 44, 10, 1, 34, 0, 0, intArrayOf(6, 18)),
        VersionInfo(3, 29, 70, 15, 1, 55, 0, 0, intArrayOf(6, 22)),
        VersionInfo(4, 33, 100, 20, 1, 80, 0, 0, intArrayOf(6, 26)),
        VersionInfo(5, 37, 134, 26, 1, 108, 0, 0, intArrayOf(6, 30)),
        VersionInfo(6, 41, 172, 18, 2, 68, 0, 0, intArrayOf(6, 34)),
        VersionInfo(7, 45, 196, 20, 2, 78, 0, 0, intArrayOf(6, 22, 38)),
        VersionInfo(8, 49, 242, 24, 2, 97, 0, 0, intArrayOf(6, 24, 42)),
        VersionInfo(9, 53, 292, 30, 2, 116, 0, 0, intArrayOf(6, 26, 46)),
        VersionInfo(10, 57, 346, 18, 2, 68, 2, 69, intArrayOf(6, 28, 50))
    )

    // GF(256) tables with primitive polynomial 0x11D
    private val GF_EXP = IntArray(512)
    private val GF_LOG = IntArray(256)

    init {
        var x = 1
        for (i in 0 until 255) {
            GF_EXP[i] = x
            GF_LOG[x] = i
            x = x shl 1
            if (x and 0x100 != 0) x = x xor 0x11D
        }
        for (i in 255 until 512) {
            GF_EXP[i] = GF_EXP[i - 255]
        }
    }

    private fun gfMul(a: Int, b: Int): Int {
        if (a == 0 || b == 0) return 0
        return GF_EXP[GF_LOG[a] + GF_LOG[b]]
    }

    private fun rsGeneratorPoly(degree: Int): IntArray {
        var poly = intArrayOf(1)
        for (i in 0 until degree) {
            val next = IntArray(poly.size + 1)
            val root = GF_EXP[i]
            for (j in poly.indices) {
                next[j] = next[j] xor poly[j]
                next[j + 1] = next[j + 1] xor gfMul(poly[j], root)
            }
            poly = next
        }
        return poly
    }

    private fun rsComputeRemainder(data: IntArray, ecLen: Int): IntArray {
        val gen = rsGeneratorPoly(ecLen)
        val res = IntArray(ecLen)
        for (b in data) {
            val factor = b xor res[0]
            System.arraycopy(res, 1, res, 0, ecLen - 1)
            res[ecLen - 1] = 0
            if (factor != 0) {
                for (i in 0 until ecLen) {
                    res[i] = res[i] xor gfMul(gen[i + 1], factor)
                }
            }
        }
        return res
    }

    /**
     * Generates a square boolean matrix where `true` = dark module, `false` = light module.
     * Supports UTF-8 strings up to 271 bytes (Version 10 Level L).
     */
    fun encode(text: String): Array<BooleanArray> {
        val bytes = text.toByteArray(Charsets.UTF_8)
        val info = VERSIONS.firstOrNull { bytes.size <= it.byteCapacity }
            ?: VERSIONS.last()

        val payloadBytes = if (bytes.size <= info.byteCapacity) {
            bytes
        } else {
            bytes.copyOf(info.byteCapacity)
        }

        // 1. Encode data bits (Byte mode = 0100)
        val bits = mutableListOf<Int>()
        fun appendBits(value: Int, count: Int) {
            for (i in count - 1 downTo 0) {
                bits.add((value ushr i) and 1)
            }
        }
        appendBits(0b0100, 4)
        appendBits(payloadBytes.size, if (info.version <= 9) 8 else 16)
        for (b in payloadBytes) {
            appendBits(b.toInt() and 0xFF, 8)
        }

        val totalDataBits = info.totalDataCodewords * 8
        val terminatorLen = minOf(4, totalDataBits - bits.size)
        repeat(terminatorLen) { bits.add(0) }
        while (bits.size % 8 != 0) bits.add(0)

        var padToggle = true
        while (bits.size < totalDataBits) {
            appendBits(if (padToggle) 0xEC else 0x11, 8)
            padToggle = !padToggle
        }

        val dataCodewords = IntArray(info.totalDataCodewords) { idx ->
            var v = 0
            for (b in 0 until 8) {
                v = (v shl 1) or bits[idx * 8 + b]
            }
            v
        }

        // 2. Split into blocks & compute ECC
        val blocksData = mutableListOf<IntArray>()
        val blocksEcc = mutableListOf<IntArray>()
        var offset = 0
        repeat(info.numBlocksGroup1) {
            val block = dataCodewords.copyOfRange(offset, offset + info.dataCodewordsGroup1)
            offset += info.dataCodewordsGroup1
            blocksData.add(block)
            blocksEcc.add(rsComputeRemainder(block, info.ecCodewordsPerBlock))
        }
        repeat(info.numBlocksGroup2) {
            val block = dataCodewords.copyOfRange(offset, offset + info.dataCodewordsGroup2)
            offset += info.dataCodewordsGroup2
            blocksData.add(block)
            blocksEcc.add(rsComputeRemainder(block, info.ecCodewordsPerBlock))
        }

        // 3. Interleave data + ECC codewords
        val allCodewords = mutableListOf<Int>()
        val maxDataLen = maxOf(info.dataCodewordsGroup1, info.dataCodewordsGroup2)
        for (i in 0 until maxDataLen) {
            for (block in blocksData) {
                if (i < block.size) allCodewords.add(block[i])
            }
        }
        for (i in 0 until info.ecCodewordsPerBlock) {
            for (ecc in blocksEcc) {
                allCodewords.add(ecc[i])
            }
        }

        // 4. Build matrix & function patterns
        val n = info.size
        val modules = Array(n) { BooleanArray(n) }
        val isFunction = Array(n) { BooleanArray(n) }

        fun setFunctionModule(x: Int, y: Int, dark: Boolean) {
            if (x in 0 until n && y in 0 until n) {
                modules[y][x] = dark
                isFunction[y][x] = true
            }
        }

        fun drawFinder(cx: Int, cy: Int) {
            for (dy in -4..4) {
                for (dx in -4..4) {
                    val dist = maxOf(kotlin.math.abs(dx), kotlin.math.abs(dy))
                    val x = cx + dx
                    val y = cy + dy
                    if (x in 0 until n && y in 0 until n) {
                        setFunctionModule(x, y, dist != 2 && dist != 4)
                    }
                }
            }
        }

        drawFinder(3, 3)
        drawFinder(n - 4, 3)
        drawFinder(3, n - 4)

        // Timing patterns
        for (i in 8 until n - 8) {
            val dark = i % 2 == 0
            setFunctionModule(i, 6, dark)
            setFunctionModule(6, i, dark)
        }

        // Alignment patterns
        val centers = info.alignmentCenters
        for (cy in centers) {
            for (cx in centers) {
                if ((cx == 6 && cy == 6) ||
                    (cx == 6 && cy == n - 7) ||
                    (cx == n - 7 && cy == 6)
                ) continue
                for (dy in -2..2) {
                    for (dx in -2..2) {
                        val dist = maxOf(kotlin.math.abs(dx), kotlin.math.abs(dy))
                        setFunctionModule(cx + dx, cy + dy, dist != 1)
                    }
                }
            }
        }

        // Dark module
        setFunctionModule(8, n - 8, true)

        // Reserve format info cells
        for (i in 0..8) {
            if (i != 6) {
                isFunction[8][i] = true
                isFunction[i][8] = true
            }
        }
        for (i in n - 8 until n) {
            isFunction[8][i] = true
        }
        for (i in n - 7 until n) {
            isFunction[i][8] = true
        }

        // Reserve version info for version >= 7
        if (info.version >= 7) {
            val rem = versionInfoBits(info.version)
            for (i in 0 until 18) {
                val bit = ((rem ushr i) and 1) != 0
                val a = n - 11 + i % 3
                val b = i / 3
                setFunctionModule(a, b, bit)
                setFunctionModule(b, a, bit)
            }
        }

        // 5. Place data bits in zig-zag
        val rawBits = BooleanArray(allCodewords.size * 8)
        for (i in allCodewords.indices) {
            val cw = allCodewords[i]
            for (b in 0 until 8) {
                rawBits[i * 8 + b] = ((cw ushr (7 - b)) and 1) != 0
            }
        }

        var bitIndex = 0
        var upward = true
        var right = n - 1
        while (right >= 1) {
            if (right == 6) right--
            for (vert in 0 until n) {
                val y = if (upward) n - 1 - vert else vert
                for (j in 0..1) {
                    val x = right - j
                    if (!isFunction[y][x]) {
                        val dark = if (bitIndex < rawBits.size) rawBits[bitIndex++] else false
                        modules[y][x] = dark
                    }
                }
            }
            upward = !upward
            right -= 2
        }

        // 6. Pick best mask (0..7)
        var bestMask = 0
        var bestPenalty = Int.MAX_VALUE
        for (mask in 0..7) {
            val candidate = Array(n) { y -> modules[y].clone() }
            applyMask(candidate, isFunction, mask)
            applyFormatBits(candidate, mask)
            val penalty = computePenalty(candidate)
            if (penalty < bestPenalty) {
                bestPenalty = penalty
                bestMask = mask
            }
        }

        applyMask(modules, isFunction, bestMask)
        applyFormatBits(modules, bestMask)
        return modules
    }

    private fun versionInfoBits(version: Int): Int {
        var rem = version
        for (i in 0 until 12) {
            rem = (rem shl 1) xor ((rem ushr 11) * 0x1F25)
        }
        return (version shl 12) or rem
    }

    private fun applyMask(modules: Array<BooleanArray>, isFunction: Array<BooleanArray>, mask: Int) {
        val n = modules.size
        for (y in 0 until n) {
            for (x in 0 until n) {
                if (isFunction[y][x]) continue
                val invert = when (mask) {
                    0 -> (x + y) % 2 == 0
                    1 -> y % 2 == 0
                    2 -> x % 3 == 0
                    3 -> (x + y) % 3 == 0
                    4 -> (y / 2 + x / 3) % 2 == 0
                    5 -> ((x * y) % 2 + (x * y) % 3) == 0
                    6 -> (((x * y) % 2 + (x * y) % 3) % 2) == 0
                    else -> (((x + y) % 2 + (x * y) % 3) % 2) == 0
                }
                if (invert) modules[y][x] = !modules[y][x]
            }
        }
    }

    private fun applyFormatBits(modules: Array<BooleanArray>, mask: Int) {
        val n = modules.size
        // ECC Level L = 01
        val data = (0b01 shl 3) or mask
        var rem = data
        for (i in 0 until 10) {
            rem = (rem shl 1) xor ((rem ushr 9) * 0x537)
        }
        val bits = ((data shl 10) or rem) xor 0x5412

        for (i in 0..5) modules[8][i] = ((bits ushr i) and 1) != 0
        modules[8][7] = ((bits ushr 6) and 1) != 0
        modules[8][8] = ((bits ushr 7) and 1) != 0
        modules[7][8] = ((bits ushr 8) and 1) != 0
        for (i in 9..14) modules[14 - i][8] = ((bits ushr i) and 1) != 0

        for (i in 0..7) modules[n - 1 - i][8] = ((bits ushr i) and 1) != 0
        for (i in 8..14) modules[8][n - 15 + i] = ((bits ushr i) and 1) != 0
    }

    private fun computePenalty(modules: Array<BooleanArray>): Int {
        val n = modules.size
        var penalty = 0

        // Rule 1: 5+ consecutive same-color modules in row or column
        for (y in 0 until n) {
            var runColor = modules[y][0]
            var runLen = 1
            for (x in 1 until n) {
                if (modules[y][x] == runColor) {
                    runLen++
                } else {
                    if (runLen >= 5) penalty += 3 + (runLen - 5)
                    runColor = modules[y][x]
                    runLen = 1
                }
            }
            if (runLen >= 5) penalty += 3 + (runLen - 5)
        }
        for (x in 0 until n) {
            var runColor = modules[0][x]
            var runLen = 1
            for (y in 1 until n) {
                if (modules[y][x] == runColor) {
                    runLen++
                } else {
                    if (runLen >= 5) penalty += 3 + (runLen - 5)
                    runColor = modules[y][x]
                    runLen = 1
                }
            }
            if (runLen >= 5) penalty += 3 + (runLen - 5)
        }

        // Rule 2: 2x2 blocks
        for (y in 0 until n - 1) {
            for (x in 0 until n - 1) {
                val c = modules[y][x]
                if (modules[y][x + 1] == c && modules[y + 1][x] == c && modules[y + 1][x + 1] == c) {
                    penalty += 3
                }
            }
        }
        return penalty
    }
}
