package com.example.engine

/**
 * Self-contained ISO/IEC 18004 QR Code (Byte Mode, Error Correction Level L, Versions 1..6)
 * matrix generator so LAN URLs render as scannable QR codes on a Compose Canvas without external dependencies.
 */
object QrCodeGenerator {

    private data class VersionSpec(
        val version: Int,
        val size: Int,
        val totalCodewords: Int,
        val ecCodewords: Int,
        val alignmentCenters: IntArray
    )

    private val SPECS = listOf(
        VersionSpec(1, 21, 26, 7, intArrayOf()),
        VersionSpec(2, 25, 44, 10, intArrayOf(6, 18)),
        VersionSpec(3, 29, 70, 15, intArrayOf(6, 22)),
        VersionSpec(4, 33, 100, 20, intArrayOf(6, 26)),
        VersionSpec(5, 37, 134, 26, intArrayOf(6, 30)),
        VersionSpec(6, 41, 172, 36, intArrayOf(6, 34))
    )

    fun encode(text: String): Array<BooleanArray> {
        val payload = text.toByteArray(Charsets.UTF_8)
        val spec = SPECS.firstOrNull { payload.size + 3 <= it.totalCodewords - it.ecCodewords }
            ?: SPECS.last()
        val dataCapacity = spec.totalCodewords - spec.ecCodewords
        val trimmedPayload = if (payload.size > dataCapacity - 3) {
            payload.copyOf(dataCapacity - 3)
        } else {
            payload
        }

        val dataCodewords = buildDataCodewords(trimmedPayload, dataCapacity)
        val ecCodewords = computeReedSolomon(dataCodewords, spec.ecCodewords)
        val allCodewords = dataCodewords + ecCodewords

        val size = spec.size
        val modules = Array(size) { BooleanArray(size) }
        val isFunction = Array(size) { BooleanArray(size) }

        placeFinderPattern(modules, isFunction, 0, 0)
        placeFinderPattern(modules, isFunction, size - 7, 0)
        placeFinderPattern(modules, isFunction, 0, size - 7)
        placeTimingPatterns(modules, isFunction, size)
        placeAlignmentPatterns(modules, isFunction, spec.alignmentCenters, size)

        // Dark module
        modules[size - 8][8] = true
        isFunction[size - 8][8] = true

        reserveFormatAreas(isFunction, size)
        placeDataBits(modules, isFunction, allCodewords, size)
        applyMask0(modules, isFunction, size)
        placeFormatBits(modules, size)

        return modules
    }

    private fun buildDataCodewords(payload: ByteArray, capacity: Int): IntArray {
        val bits = ArrayList<Int>(capacity * 8)
        fun appendBits(value: Int, len: Int) {
            for (i in len - 1 downTo 0) {
                bits.add((value ushr i) and 1)
            }
        }
        // Byte mode indicator (0100) + 8-bit character count
        appendBits(0b0100, 4)
        appendBits(payload.size, 8)
        for (b in payload) {
            appendBits(b.toInt() and 0xFF, 8)
        }
        // Terminator up to 4 zero bits
        val maxBits = capacity * 8
        repeat(minOf(4, maxBits - bits.size)) { bits.add(0) }
        while (bits.size % 8 != 0) bits.add(0)

        val result = IntArray(capacity)
        val byteCount = bits.size / 8
        for (i in 0 until byteCount) {
            var v = 0
            for (b in 0 until 8) {
                v = (v shl 1) or bits[i * 8 + b]
            }
            result[i] = v
        }
        val padBytes = intArrayOf(0xEC, 0x11)
        for (i in byteCount until capacity) {
            result[i] = padBytes[(i - byteCount) % 2]
        }
        return result
    }

    private fun computeReedSolomon(data: IntArray, degree: Int): IntArray {
        val exp = IntArray(512)
        val log = IntArray(256)
        var x = 1
        for (i in 0 until 255) {
            exp[i] = x
            log[x] = i
            x = x shl 1
            if (x and 0x100 != 0) x = x xor 0x11D
        }
        for (i in 255 until 512) exp[i] = exp[i - 255]

        fun gfMul(a: Int, b: Int): Int = if (a == 0 || b == 0) 0 else exp[log[a] + log[b]]

        var gen = intArrayOf(1)
        for (i in 0 until degree) {
            val next = IntArray(gen.size + 1)
            val root = exp[i]
            for (j in gen.indices) {
                next[j] = next[j] xor gen[j]
                next[j + 1] = next[j + 1] xor gfMul(gen[j], root)
            }
            gen = next
        }

        val rem = IntArray(degree)
        for (b in data) {
            val factor = b xor rem[0]
            System.arraycopy(rem, 1, rem, 0, degree - 1)
            rem[degree - 1] = 0
            for (i in 0 until degree) {
                rem[i] = rem[i] xor gfMul(gen[i + 1], factor)
            }
        }
        return rem
    }

    private fun placeFinderPattern(
        modules: Array<BooleanArray>,
        isFunction: Array<BooleanArray>,
        row: Int,
        col: Int
    ) {
        val size = modules.size
        for (dr in -1..7) {
            for (dc in -1..7) {
                val r = row + dr
                val c = col + dc
                if (r in 0 until size && c in 0 until size) {
                    val isBorder = dr in 0..6 && (dc == 0 || dc == 6) ||
                        dc in 0..6 && (dr == 0 || dr == 6)
                    val isInner = dr in 2..4 && dc in 2..4
                    modules[r][c] = isBorder || isInner
                    isFunction[r][c] = true
                }
            }
        }
    }

    private fun placeTimingPatterns(
        modules: Array<BooleanArray>,
        isFunction: Array<BooleanArray>,
        size: Int
    ) {
        for (i in 8 until size - 8) {
            val bit = (i % 2 == 0)
            if (!isFunction[6][i]) {
                modules[6][i] = bit
                isFunction[6][i] = true
            }
            if (!isFunction[i][6]) {
                modules[i][6] = bit
                isFunction[i][6] = true
            }
        }
    }

    private fun placeAlignmentPatterns(
        modules: Array<BooleanArray>,
        isFunction: Array<BooleanArray>,
        centers: IntArray,
        size: Int
    ) {
        for (cr in centers) {
            for (cc in centers) {
                if ((cr == 6 && cc == 6) ||
                    (cr == 6 && cc == size - 7) ||
                    (cr == size - 7 && cc == 6)
                ) continue
                for (dr in -2..2) {
                    for (dc in -2..2) {
                        val r = cr + dr
                        val c = cc + dc
                        modules[r][c] = (maxOf(kotlin.math.abs(dr), kotlin.math.abs(dc)) != 1)
                        isFunction[r][c] = true
                    }
                }
            }
        }
    }

    private fun reserveFormatAreas(isFunction: Array<BooleanArray>, size: Int) {
        for (i in 0..8) {
            if (i != 6) {
                isFunction[8][i] = true
                isFunction[i][8] = true
            }
        }
        for (i in 0..7) {
            isFunction[8][size - 1 - i] = true
            isFunction[size - 1 - i][8] = true
        }
    }

    private fun placeDataBits(
        modules: Array<BooleanArray>,
        isFunction: Array<BooleanArray>,
        codewords: IntArray,
        size: Int
    ) {
        var bitIdx = 0
        val totalBits = codewords.size * 8
        var right = size - 1
        var upward = true
        while (right >= 1) {
            if (right == 6) right--
            for (i in 0 until size) {
                val r = if (upward) size - 1 - i else i
                for (j in 0..1) {
                    val c = right - j
                    if (!isFunction[r][c]) {
                        val bit = if (bitIdx < totalBits) {
                            ((codewords[bitIdx / 8] ushr (7 - (bitIdx % 8))) and 1) != 0
                        } else {
                            false
                        }
                        modules[r][c] = bit
                        bitIdx++
                    }
                }
            }
            upward = !upward
            right -= 2
        }
    }

    private fun applyMask0(
        modules: Array<BooleanArray>,
        isFunction: Array<BooleanArray>,
        size: Int
    ) {
        for (r in 0 until size) {
            for (c in 0 until size) {
                if (!isFunction[r][c] && (r + c) % 2 == 0) {
                    modules[r][c] = !modules[r][c]
                }
            }
        }
    }

    private fun placeFormatBits(modules: Array<BooleanArray>, size: Int) {
        // Precomputed 15-bit format string for Error Correction Level L (01) + Mask 0 (000) -> 0x77C4
        val formatBits = 0x77C4
        fun bit(i: Int): Boolean = ((formatBits ushr i) and 1) != 0

        for (i in 0..5) modules[8][i] = bit(i)
        modules[8][7] = bit(6)
        modules[8][8] = bit(7)
        modules[7][8] = bit(8)
        for (i in 9..14) modules[14 - i][8] = bit(i)

        for (i in 0..7) modules[8][size - 1 - i] = bit(i)
        for (i in 8..14) modules[size - 15 + i][8] = bit(i)
    }
}
