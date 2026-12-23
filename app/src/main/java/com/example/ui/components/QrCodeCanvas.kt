package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import java.nio.charset.StandardCharsets
import kotlin.math.abs

/**
 * Pure-Kotlin ISO/IEC 18004 QR Code matrix generator (Byte mode, ECC Level M, Versions 1..10).
 * Works completely offline with zero external dependencies.
 */
object QrCodeGenerator {

    private data class VersionSpec(
        val version: Int,
        val totalDataCodewords: Int,
        val ecCodewordsPerBlock: Int,
        val group1Blocks: Int,
        val group1DataCW: Int,
        val group2Blocks: Int,
        val group2DataCW: Int,
        val alignmentCenters: IntArray
    ) {
        val size: Int get() = 17 + 4 * version
        val charCountBits: Int get() = if (version <= 9) 8 else 16
        val maxBytes: Int get() = (totalDataCodewords * 8 - 4 - charCountBits) / 8
    }

    // Verified against ISO/IEC 18004 Table 9 for Error Correction Level M
    private val VERSION_SPECS = listOf(
        VersionSpec(1, 16, 10, 1, 16, 0, 0, intArrayOf()),
        VersionSpec(2, 28, 16, 1, 28, 0, 0, intArrayOf(6, 18)),
        VersionSpec(3, 44, 26, 1, 44, 0, 0, intArrayOf(6, 22)),
        VersionSpec(4, 64, 18, 2, 32, 0, 0, intArrayOf(6, 26)),
        VersionSpec(5, 86, 24, 2, 43, 0, 0, intArrayOf(6, 30)),
        VersionSpec(6, 108, 16, 4, 27, 0, 0, intArrayOf(6, 34)),
        VersionSpec(7, 124, 18, 4, 31, 0, 0, intArrayOf(6, 22, 38)),
        VersionSpec(8, 154, 22, 2, 38, 2, 39, intArrayOf(6, 24, 42)),
        VersionSpec(9, 182, 22, 3, 36, 2, 37, intArrayOf(6, 26, 46)),
        VersionSpec(10, 216, 26, 4, 43, 1, 44, intArrayOf(6, 28, 50))
    )

    // GF(256) log/antilog tables with primitive polynomial 0x11D
    private val gfExp = IntArray(512)
    private val gfLog = IntArray(256)

    init {
        var x = 1
        for (i in 0 until 255) {
            gfExp[i] = x
            gfLog[x] = i
            x = x shl 1
            if ((x and 0x100) != 0) x = x xor 0x11D
        }
        for (i in 255 until 512) {
            gfExp[i] = gfExp[i - 255]
        }
    }

    private fun gfMul(a: Int, b: Int): Int {
        if (a == 0 || b == 0) return 0
        return gfExp[gfLog[a] + gfLog[b]]
    }

    private fun rsGeneratorPoly(degree: Int): IntArray {
        var poly = intArrayOf(1)
        for (i in 0 until degree) {
            val next = IntArray(poly.size + 1)
            val root = gfExp[i]
            for (j in poly.indices) {
                next[j] = next[j] xor poly[j]
                next[j + 1] = next[j + 1] xor gfMul(poly[j], root)
            }
            poly = next
        }
        return poly
    }

    private fun rsComputeRemainder(data: IntArray, ecCount: Int): IntArray {
        val gen = rsGeneratorPoly(ecCount)
        val result = IntArray(ecCount)
        for (byte in data) {
            val factor = byte xor result[0]
            System.arraycopy(result, 1, result, 0, ecCount - 1)
            result[ecCount - 1] = 0
            for (i in 0 until ecCount) {
                result[i] = result[i] xor gfMul(gen[i + 1], factor)
            }
        }
        return result
    }

    /**
     * Generates a square boolean matrix (true = dark module) encoding [content] in UTF-8 Byte mode
     * with Error Correction Level M.
     */
    fun encode(content: String): Array<BooleanArray> {
        val rawBytes = content.toByteArray(StandardCharsets.UTF_8)
        val spec = VERSION_SPECS.firstOrNull { rawBytes.size <= it.maxBytes }
            ?: VERSION_SPECS.last()
        val dataBytes = if (rawBytes.size > spec.maxBytes) rawBytes.copyOf(spec.maxBytes) else rawBytes

        val dataCodewords = buildDataCodewords(dataBytes, spec)
        val finalStream = interleaveBlocksAndEc(dataCodewords, spec)

        val n = spec.size
        val baseModules = Array(n) { BooleanArray(n) }
        val isFunction = Array(n) { BooleanArray(n) }

        drawFunctionPatterns(baseModules, isFunction, spec)
        drawCodewords(baseModules, isFunction, finalStream, n)

        var bestMask = 0
        var bestPenalty = Int.MAX_VALUE
        var bestMatrix: Array<BooleanArray> = baseModules

        for (mask in 0 until 8) {
            val candidate = Array(n) { r -> baseModules[r].copyOf() }
            applyMask(candidate, isFunction, mask, n)
            drawFormatBits(candidate, mask, n)
            val penalty = computePenaltyScore(candidate, n)
            if (penalty < bestPenalty) {
                bestPenalty = penalty
                bestMask = mask
                bestMatrix = candidate
            }
        }
        // Ensure format bits are drawn cleanly for bestMask (already done above)
        drawFormatBits(bestMatrix, bestMask, n)
        return bestMatrix
    }

    private fun buildDataCodewords(data: ByteArray, spec: VersionSpec): IntArray {
        val bits = ArrayList<Int>(spec.totalDataCodewords * 8)

        fun appendBits(value: Int, length: Int) {
            for (i in length - 1 downTo 0) {
                bits.add((value ushr i) and 1)
            }
        }

        // Byte mode indicator: 0100
        appendBits(0b0100, 4)
        // Character count indicator
        appendBits(data.size, spec.charCountBits)
        // Data bytes
        for (b in data) {
            appendBits(b.toInt() and 0xFF, 8)
        }
        // Terminator (up to 4 zeros)
        val maxBits = spec.totalDataCodewords * 8
        val terminatorLen = minOf(4, maxBits - bits.size)
        repeat(terminatorLen) { bits.add(0) }
        // Pad to byte boundary
        while (bits.size % 8 != 0) bits.add(0)
        // Pad bytes alternating 0xEC, 0x11
        var padByte = 0xEC
        while (bits.size < maxBits) {
            appendBits(padByte, 8)
            padByte = if (padByte == 0xEC) 0x11 else 0xEC
        }

        val codewords = IntArray(spec.totalDataCodewords)
        for (i in codewords.indices) {
            var v = 0
            for (b in 0 until 8) {
                v = (v shl 1) or bits[i * 8 + b]
            }
            codewords[i] = v
        }
        return codewords
    }

    private fun interleaveBlocksAndEc(dataCodewords: IntArray, spec: VersionSpec): IntArray {
        val totalBlocks = spec.group1Blocks + spec.group2Blocks
        val dataBlocks = ArrayList<IntArray>(totalBlocks)
        val ecBlocks = ArrayList<IntArray>(totalBlocks)
        var offset = 0

        for (i in 0 until spec.group1Blocks) {
            val block = dataCodewords.copyOfRange(offset, offset + spec.group1DataCW)
            offset += spec.group1DataCW
            dataBlocks.add(block)
            ecBlocks.add(rsComputeRemainder(block, spec.ecCodewordsPerBlock))
        }
        for (i in 0 until spec.group2Blocks) {
            val block = dataCodewords.copyOfRange(offset, offset + spec.group2DataCW)
            offset += spec.group2DataCW
            dataBlocks.add(block)
            ecBlocks.add(rsComputeRemainder(block, spec.ecCodewordsPerBlock))
        }

        val out = IntArray(spec.totalDataCodewords + totalBlocks * spec.ecCodewordsPerBlock)
        var idx = 0
        val maxDataLen = maxOf(spec.group1DataCW, spec.group2DataCW)
        for (i in 0 until maxDataLen) {
            for (block in dataBlocks) {
                if (i < block.size) out[idx++] = block[i]
            }
        }
        for (i in 0 until spec.ecCodewordsPerBlock) {
            for (ec in ecBlocks) {
                out[idx++] = ec[i]
            }
        }
        return out
    }

    private fun drawFunctionPatterns(modules: Array<BooleanArray>, isFunc: Array<BooleanArray>, spec: VersionSpec) {
        val n = spec.size

        fun setFunc(r: Int, c: Int, dark: Boolean) {
            if (r in 0 until n && c in 0 until n) {
                modules[r][c] = dark
                isFunc[r][c] = true
            }
        }

        // Finder patterns + separators
        fun drawFinder(top: Int, left: Int) {
            for (dy in -1..7) {
                for (dx in -1..7) {
                    val r = top + dy
                    val c = left + dx
                    if (r !in 0 until n || c !in 0 until n) continue
                    val dark = when {
                        dy == -1 || dy == 7 || dx == -1 || dx == 7 -> false
                        dy == 0 || dy == 6 || dx == 0 || dx == 6 -> true
                        dy in 2..4 && dx in 2..4 -> true
                        else -> false
                    }
                    setFunc(r, c, dark)
                }
            }
        }

        drawFinder(0, 0)
        drawFinder(0, n - 7)
        drawFinder(n - 7, 0)

        // Timing patterns
        for (i in 8 until n - 8) {
            val dark = (i % 2 == 0)
            if (!isFunc[6][i]) setFunc(6, i, dark)
            if (!isFunc[i][6]) setFunc(i, 6, dark)
        }

        // Alignment patterns
        val centers = spec.alignmentCenters
        for (cy in centers) {
            for (cx in centers) {
                // Skip corners overlapping finder patterns
                if ((cy == 6 && cx == 6) ||
                    (cy == 6 && cx == n - 7) ||
                    (cy == n - 7 && cx == 6)
                ) continue
                for (dy in -2..2) {
                    for (dx in -2..2) {
                        val dist = maxOf(abs(dy), abs(dx))
                        setFunc(cy + dy, cx + dx, dist != 1)
                    }
                }
            }
        }

        // Reserve format information areas
        for (i in 0..8) {
            if (i != 6) {
                if (!isFunc[8][i]) setFunc(8, i, false)
                if (!isFunc[i][8]) setFunc(i, 8, false)
            }
        }
        for (i in 0 until 8) {
            if (!isFunc[8][n - 1 - i]) setFunc(8, n - 1 - i, false)
        }
        for (i in 0 until 7) {
            if (!isFunc[n - 1 - i][8]) setFunc(n - 1 - i, 8, false)
        }
        // Dark module
        setFunc(4 * spec.version + 9, 8, true)

        // Version information (versions >= 7)
        if (spec.version >= 7) {
            var rem = spec.version
            repeat(12) {
                rem = (rem shl 1) xor ((rem ushr 11) * 0x1F25)
            }
            val bits = (spec.version shl 12) or rem
            for (i in 0 until 18) {
                val dark = ((bits ushr i) and 1) != 0
                val a = n - 11 + (i % 3)
                val b = i / 3
                setFunc(a, b, dark)
                setFunc(b, a, dark)
            }
        }
    }

    private fun drawCodewords(modules: Array<BooleanArray>, isFunc: Array<BooleanArray>, data: IntArray, n: Int) {
        var bitIndex = 0
        val totalBits = data.size * 8
        var right = n - 1
        while (right >= 1) {
            if (right == 6) right = 5
            for (vert in 0 until n) {
                for (j in 0 until 2) {
                    val c = right - j
                    val upward = ((right + 1) and 2) == 0
                    val r = if (upward) n - 1 - vert else vert
                    if (!isFunc[r][c] && bitIndex < totalBits) {
                        val dark = ((data[bitIndex ushr 3] ushr (7 - (bitIndex and 7))) and 1) != 0
                        modules[r][c] = dark
                        bitIndex++
                    }
                }
            }
            right -= 2
        }
    }

    private fun applyMask(modules: Array<BooleanArray>, isFunc: Array<BooleanArray>, mask: Int, n: Int) {
        for (r in 0 until n) {
            for (c in 0 until n) {
                if (isFunc[r][c]) continue
                val invert = when (mask) {
                    0 -> (r + c) % 2 == 0
                    1 -> r % 2 == 0
                    2 -> c % 3 == 0
                    3 -> (r + c) % 3 == 0
                    4 -> ((r / 2) + (c / 3)) % 2 == 0
                    5 -> ((r * c) % 2) + ((r * c) % 3) == 0
                    6 -> (((r * c) % 2) + ((r * c) % 3)) % 2 == 0
                    7 -> (((r + c) % 2) + ((r * c) % 3)) % 2 == 0
                    else -> false
                }
                if (invert) modules[r][c] = !modules[r][c]
            }
        }
    }

    // Format info for ECC Level M (format indicator bits = 0b00)
    private fun drawFormatBits(modules: Array<BooleanArray>, mask: Int, n: Int) {
        val data = (0b00 shl 3) or mask
        var rem = data
        repeat(10) {
            rem = (rem shl 1) xor ((rem ushr 9) * 0x537)
        }
        val bits = ((data shl 10) or rem) xor 0x5412

        // First copy (around top-left finder)
        for (i in 0..5) modules[8][i] = ((bits ushr i) and 1) != 0
        modules[8][7] = ((bits ushr 6) and 1) != 0
        modules[8][8] = ((bits ushr 7) and 1) != 0
        modules[7][8] = ((bits ushr 8) and 1) != 0
        for (i in 9 until 15) modules[14 - i][8] = ((bits ushr i) and 1) != 0

        // Second copy (top-right and bottom-left)
        for (i in 0 until 8) modules[n - 1 - i][8] = ((bits ushr i) and 1) != 0
        for (i in 8 until 15) modules[8][n - 15 + i] = ((bits ushr i) and 1) != 0
        modules[n - 8][8] = true
    }

    private fun computePenaltyScore(m: Array<BooleanArray>, n: Int): Int {
        var score = 0
        // Rule 1: Runs of same color >= 5 in rows and columns
        for (r in 0 until n) {
            var runLen = 1
            for (c in 1 until n) {
                if (m[r][c] == m[r][c - 1]) {
                    runLen++
                    if (runLen == 5) score += 3 else if (runLen > 5) score += 1
                } else runLen = 1
            }
        }
        for (c in 0 until n) {
            var runLen = 1
            for (r in 1 until n) {
                if (m[r][c] == m[r - 1][c]) {
                    runLen++
                    if (runLen == 5) score += 3 else if (runLen > 5) score += 1
                } else runLen = 1
            }
        }
        // Rule 2: 2x2 blocks of same color
        for (r in 0 until n - 1) {
            for (c in 0 until n - 1) {
                val color = m[r][c]
                if (color == m[r][c + 1] && color == m[r + 1][c] && color == m[r + 1][c + 1]) {
                    score += 3
                }
            }
        }
        // Rule 3: Balance of dark modules
        var darkCount = 0
        for (r in 0 until n) {
            for (c in 0 until n) if (m[r][c]) darkCount++
        }
        val total = n * n
        val k = (abs(darkCount * 20 - total * 10) / total)
        score += k * 10
        return score
    }
}

/**
 * Reusable offline QR Code Compose Canvas with quiet zone on a crisp white backing card.
 */
@Composable
fun QrCodeCanvas(
    content: String,
    foregroundColor: Color = Color.Black,
    backgroundColor: Color = Color.White,
    quietZoneModules: Int = 2,
    contentDescriptionText: String = "QR Code",
    cornerRadius: Dp = 14.dp,
    modifier: Modifier = Modifier
) {
    val matrix = remember(content) {
        QrCodeGenerator.encode(content)
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(backgroundColor)
            .padding(6.dp)
            .semantics { contentDescription = contentDescriptionText }
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val moduleCount = matrix.size
            val totalCells = moduleCount + quietZoneModules * 2
            val cellW = size.width / totalCells.toFloat()
            val cellH = size.height / totalCells.toFloat()

            drawRect(color = backgroundColor)

            for (r in 0 until moduleCount) {
                val row = matrix[r]
                for (c in 0 until moduleCount) {
                    if (row[c]) {
                        drawRect(
                            color = foregroundColor,
                            topLeft = Offset(
                                x = (c + quietZoneModules) * cellW,
                                y = (r + quietZoneModules) * cellH
                            ),
                            size = Size(cellW + 0.5f, cellH + 0.5f)
                        )
                    }
                }
            }
        }
    }
}
