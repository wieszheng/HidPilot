package com.example.data

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.ByteArrayOutputStream
import kotlin.math.roundToInt

data class NciRawFrame(
    val pixels: IntArray, // row-major width * height ARGB ints (0 = transparent)
    val delayMs: Int = 200
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is NciRawFrame) return false
        return delayMs == other.delayMs && pixels.contentEquals(other.pixels)
    }

    override fun hashCode(): Int = 31 * pixels.contentHashCode() + delayMs
}

data class NciBuildResult(
    val bytes: ByteArray,
    val width: Int,
    val height: Int,
    val frameCount: Int,
    val hasVarTime: Boolean,
    val headerFrameMs: Int,
    val frameDelays: List<Int>
)

object NciConverter {
    const val MAX_NCI_BYTES = 32 * 1024
    const val NCI2_FLAG_RGB565 = 0x01
    const val NCI2_FLAG_VARTIME = 0x02

    fun rgb565(r: Int, g: Int, b: Int): Int {
        return ((r and 0xF8) shl 8) or ((g and 0xFC) shl 3) or ((b and 0xF8) ushr 3)
    }

    fun normalizeFrameDelay(ms: Int?, fallback: Int = 200): Int {
        val raw = if (ms == null || ms <= 0) fallback else ms
        return raw.coerceIn(30, 65535)
    }

    fun decodeImageBytesToFrames(
        bytes: ByteArray,
        mediaTypeHint: Int? = null,
        targetW: Int = 8,
        targetH: Int = 8,
        maxFrames: Int = 60,
        overrideDelayMs: Int = 0
    ): List<NciRawFrame> {
        val w = targetW.coerceIn(1, 32)
        val h = targetH.coerceIn(1, 8)
        val isGif = mediaTypeHint == 2 || isGifHeader(bytes)
        if (isGif) {
            return decodeGifFrames(bytes, w, h, maxFrames, overrideDelayMs)
        }
        val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            ?: throw IllegalArgumentException("无法解码图标图像数据")
        return try {
            val scaled = if (bmp.width == w && bmp.height == h) {
                bmp
            } else {
                Bitmap.createScaledBitmap(bmp, w, h, false)
            }
            try {
                val argb = IntArray(w * h)
                scaled.getPixels(argb, 0, w, 0, 0, w, h)
                for (i in argb.indices) {
                    val alpha = (argb[i] ushr 24) and 0xFF
                    if (alpha < 64) {
                        argb[i] = 0
                    } else {
                        argb[i] = argb[i] or (0xFF shl 24)
                    }
                }
                val delay = if (overrideDelayMs > 0) overrideDelayMs else 200
                listOf(NciRawFrame(pixels = argb, delayMs = delay))
            } finally {
                if (scaled !== bmp) scaled.recycle()
            }
        } finally {
            bmp.recycle()
        }
    }

    fun buildNci2(
        frames: List<NciRawFrame>,
        width: Int = 8,
        height: Int = 8,
        overrideFrameMs: Int = 0
    ): NciBuildResult {
        require(width in 1..32) { "NCI2 宽度超出范围 (1..32): $width" }
        require(height in 1..8) { "NCI2 高度超出范围 (1..8): $height" }
        require(frames.isNotEmpty()) { "至少需要 1 帧图像" }

        val pixelsPerFrame = width * height
        val bytesPerFrameWithVar = pixelsPerFrame * 2 + 2
        val maxFitFrames = ((MAX_NCI_BYTES - 12) / bytesPerFrameWithVar).coerceIn(1, 60)
        val clampedFrames = frames.take(maxFitFrames)
        val fc = clampedFrames.size

        val fallbackDelay = if (overrideFrameMs > 0) overrideFrameMs else 200
        val delays = clampedFrames.map {
            normalizeFrameDelay(if (overrideFrameMs > 0) overrideFrameMs else it.delayMs, fallbackDelay)
        }
        val useVarTime = fc > 1 && delays.toSet().size > 1
        val flags = NCI2_FLAG_RGB565 or if (useVarTime) NCI2_FLAG_VARTIME else 0

        val headerFrameMs = if (!useVarTime) {
            if (overrideFrameMs == 0 && delays.firstOrNull() == 200) 0 else delays.first().coerceIn(30, 65535)
        } else {
            if (overrideFrameMs == 0) 0 else overrideFrameMs.coerceIn(30, 65535)
        }

        val delayTableBytes = if (useVarTime) fc * 2 else 0
        val pixelBytes = fc * pixelsPerFrame * 2
        val totalBytes = 12 + delayTableBytes + pixelBytes
        val out = ByteArray(totalBytes)

        out[0] = 'N'.code.toByte()
        out[1] = 'C'.code.toByte()
        out[2] = 'I'.code.toByte()
        out[3] = '2'.code.toByte()
        out[4] = width.toByte()
        out[5] = height.toByte()
        out[6] = fc.toByte()
        out[7] = flags.toByte()
        writeU16LE(out, 8, headerFrameMs)
        writeU16LE(out, 10, 0)

        var offset = 12
        if (useVarTime) {
            for (d in delays) {
                writeU16LE(out, offset, d)
                offset += 2
            }
        }

        for (frame in clampedFrames) {
            for (i in 0 until pixelsPerFrame) {
                val argb = frame.pixels.getOrElse(i) { 0 }
                val alpha = (argb ushr 24) and 0xFF
                val val565 = if (alpha < 64) {
                    0
                } else {
                    val r = (argb ushr 16) and 0xFF
                    val g = (argb ushr 8) and 0xFF
                    val b = argb and 0xFF
                    rgb565(r, g, b)
                }
                writeU16LE(out, offset, val565)
                offset += 2
            }
        }

        return NciBuildResult(
            bytes = out,
            width = width,
            height = height,
            frameCount = fc,
            hasVarTime = useVarTime,
            headerFrameMs = headerFrameMs,
            frameDelays = delays
        )
    }

    private fun writeU16LE(dst: ByteArray, offset: Int, value: Int) {
        dst[offset] = (value and 0xFF).toByte()
        dst[offset + 1] = ((value ushr 8) and 0xFF).toByte()
    }

    private fun isGifHeader(bytes: ByteArray): Boolean {
        return bytes.size >= 6 &&
            bytes[0] == 'G'.code.toByte() &&
            bytes[1] == 'I'.code.toByte() &&
            bytes[2] == 'F'.code.toByte()
    }

    private data class GifGce(
        val delayMs: Int = 100,
        val transparentIndex: Int? = null,
        val dispose: Int = 0
    )

    /**
     * Pure Kotlin GIF87a/89a LZW decoder with nearest-neighbor scaling to (targetW, targetH).
     * Mirrors src/utils/nciFormat.ts parseGif behavior across all Android API levels and JVM tests.
     */
    fun decodeGifFrames(
        b: ByteArray,
        targetW: Int,
        targetH: Int,
        maxFrames: Int = 60,
        overrideDelayMs: Int = 0
    ): List<NciRawFrame> {
        if (b.size < 14 || b[0] != 'G'.code.toByte() || b[1] != 'I'.code.toByte() || b[2] != 'F'.code.toByte()) {
            throw IllegalArgumentException("无效 GIF 文件头")
        }
        var p = 6
        fun u8(): Int = b[p++].toInt() and 0xFF
        fun u16(): Int {
            val lo = u8()
            val hi = u8()
            return lo or (hi shl 8)
        }

        fun readColorTable(count: Int): IntArray {
            val table = IntArray(count)
            for (i in 0 until count) {
                val r = u8()
                val g = u8()
                val bl = u8()
                table[i] = (0xFF shl 24) or (r shl 16) or (g shl 8) or bl
            }
            return table
        }

        fun readSubBlocks(): ByteArray {
            val out = ByteArrayOutputStream()
            while (p < b.size) {
                val len = u8()
                if (len == 0) break
                val safeLen = len.coerceAtMost(b.size - p)
                out.write(b, p, safeLen)
                p += safeLen
            }
            return out.toByteArray()
        }

        val sw = u16().coerceAtLeast(1)
        val sh = u16().coerceAtLeast(1)
        val packed = u8()
        u8() // bg color index
        u8() // pixel aspect ratio
        val gct = if ((packed and 0x80) != 0) {
            readColorTable(1 shl ((packed and 0x07) + 1))
        } else {
            IntArray(0)
        }

        var gce = GifGce()
        var screen = IntArray(sw * sh) // initialized to 0 (transparent)
        val frames = ArrayList<NciRawFrame>()

        while (p < b.size && frames.size < maxFrames) {
            val sep = u8()
            if (sep == 0x3B) break
            if (sep == 0x21) {
                if (p >= b.size) break
                val label = u8()
                if (label == 0xF9 && p < b.size) {
                    val blockSize = u8()
                    if (blockSize >= 4 && p + 3 < b.size) {
                        val pk = u8()
                        val delayCs = u16()
                        val tr = u8()
                        if (blockSize > 4) {
                            p = (p + (blockSize - 4)).coerceAtMost(b.size)
                        }
                        if (p < b.size) u8() // block terminator 0x00
                        val delayMs = if (overrideDelayMs > 0) {
                            overrideDelayMs
                        } else {
                            (delayCs * 10).let { if (it <= 0) 100 else it }.coerceAtLeast(30)
                        }
                        gce = GifGce(
                            delayMs = delayMs,
                            transparentIndex = if ((pk and 1) != 0) tr else null,
                            dispose = (pk ushr 2) and 0x07
                        )
                    } else {
                        readSubBlocks()
                    }
                } else {
                    readSubBlocks()
                }
                continue
            }
            if (sep != 0x2C) {
                if (frames.isNotEmpty()) break
                throw IllegalArgumentException("GIF 块格式不支持: 0x${sep.toString(16)}")
            }

            val ix = u16()
            val iy = u16()
            val iw = u16()
            val ih = u16()
            val ip = u8()
            val lct = if ((ip and 0x80) != 0) {
                readColorTable(1 shl ((ip and 0x07) + 1))
            } else {
                null
            }
            val interlaced = (ip and 0x40) != 0
            val ct = lct ?: gct
            val minCodeSize = u8().coerceIn(2, 11)
            val compressed = readSubBlocks()
            val indices = lzwDecode(minCodeSize, compressed, iw * ih)
            val prev = screen.copyOf()

            val rowOrder = if (interlaced) {
                ArrayList<Int>(ih).apply {
                    for ((start, step) in listOf(0 to 8, 4 to 8, 2 to 4, 1 to 2)) {
                        var y = start
                        while (y < ih) {
                            add(y)
                            y += step
                        }
                    }
                }
            } else {
                (0 until ih).toList()
            }

            var k = 0
            for (y in rowOrder) {
                for (x in 0 until iw) {
                    if (k >= indices.size) break
                    val ci = indices[k++]
                    val sx = ix + x
                    val sy = iy + y
                    if (sx in 0 until sw && sy in 0 until sh) {
                        val o = sy * sw + sx
                        if (gce.transparentIndex != null && ci == gce.transparentIndex) {
                            if (frames.isEmpty() || gce.dispose == 2) {
                                screen[o] = 0
                            }
                        } else if (ci in ct.indices) {
                            screen[o] = ct[ci]
                        }
                    }
                }
            }

            frames += scaleArgbNearest(screen, sw, sh, targetW, targetH, gce.delayMs)

            if (gce.dispose == 2) {
                for (y in iy until (iy + ih)) {
                    for (x in ix until (ix + iw)) {
                        if (x in 0 until sw && y in 0 until sh) {
                            screen[y * sw + x] = 0
                        }
                    }
                }
            } else if (gce.dispose == 3) {
                screen = prev
            }
            gce = GifGce()
        }
        return frames.ifEmpty {
            listOf(NciRawFrame(IntArray(targetW * targetH), 200))
        }
    }

    private fun scaleArgbNearest(
        src: IntArray,
        sw: Int,
        sh: Int,
        tw: Int,
        th: Int,
        delayMs: Int
    ): NciRawFrame {
        if (sw == tw && sh == th) {
            return NciRawFrame(pixels = src.copyOf(), delayMs = delayMs)
        }
        val out = IntArray(tw * th)
        for (y in 0 until th) {
            val sy = ((y + 0.5f) * sh / th).toInt().coerceIn(0, sh - 1)
            for (x in 0 until tw) {
                val sx = ((x + 0.5f) * sw / tw).toInt().coerceIn(0, sw - 1)
                out[y * tw + x] = src[sy * sw + sx]
            }
        }
        return NciRawFrame(pixels = out, delayMs = delayMs)
    }

    private fun lzwDecode(minCodeSize: Int, data: ByteArray, pixelCount: Int): IntArray {
        val clearCode = 1 shl minCodeSize
        val eoiCode = clearCode + 1
        var codeSize = minCodeSize + 1
        var nextCode = eoiCode + 1
        val maxTableSize = 4096
        val prefix = IntArray(maxTableSize)
        val suffix = IntArray(maxTableSize)
        val stack = IntArray(maxTableSize)

        fun resetDict() {
            codeSize = minCodeSize + 1
            nextCode = eoiCode + 1
            for (i in 0 until clearCode) {
                prefix[i] = -1
                suffix[i] = i
            }
        }
        resetDict()

        val out = IntArray(pixelCount)
        var outPos = 0
        var bitPos = 0
        val totalBits = data.size * 8

        fun readCode(): Int {
            if (bitPos + codeSize > totalBits) return eoiCode
            var code = 0
            for (i in 0 until codeSize) {
                val byteIdx = (bitPos + i) ushr 3
                val bitIdx = (bitPos + i) and 7
                if (((data[byteIdx].toInt() ushr bitIdx) and 1) != 0) {
                    code = code or (1 shl i)
                }
            }
            bitPos += codeSize
            return code
        }

        var oldCode = -1
        var firstChar = 0

        while (outPos < pixelCount) {
            val code = readCode()
            if (code == eoiCode) break
            if (code == clearCode) {
                resetDict()
                oldCode = -1
                continue
            }

            var inCode = code
            var stackTop = 0
            if (code >= nextCode) {
                if (oldCode == -1) break
                stack[stackTop++] = firstChar
                inCode = oldCode
            }
            while (inCode >= clearCode && inCode < maxTableSize && stackTop < maxTableSize) {
                stack[stackTop++] = suffix[inCode]
                inCode = prefix[inCode]
            }
            if (inCode < 0 || inCode >= clearCode) break
            firstChar = suffix[inCode]
            stack[stackTop++] = firstChar

            while (stackTop > 0 && outPos < pixelCount) {
                out[outPos++] = stack[--stackTop]
            }

            if (oldCode != -1 && nextCode < maxTableSize) {
                prefix[nextCode] = oldCode
                suffix[nextCode] = firstChar
                nextCode++
                if (nextCode == (1 shl codeSize) && codeSize < 12) {
                    codeSize++
                }
            }
            oldCode = code
        }
        return out
    }
}
