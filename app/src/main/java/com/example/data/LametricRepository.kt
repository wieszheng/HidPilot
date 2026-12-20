package com.example.data

import android.content.Context
import android.util.JsonReader
import android.util.JsonToken
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.FileInputStream
import java.io.InputStreamReader
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.zip.GZIPInputStream

enum class LametricTypeFilter(val label: String) {
    ALL("全部"),
    GIF("动态 GIF"),
    PNG("静态 PNG")
}

data class LametricStats(
    val ready: Boolean = false,
    val totalIcons: Int = 0,
    val pngCount: Int = 0,
    val gifCount: Int = 0,
    val shardCount: Int = 3,
    val totalPayloadBytes: Long = 0L,
    val updatedAt: String? = null
)

data class LametricCatalogItem(
    val id: Int,
    val title: String,
    val isGif: Boolean,
    val category: String? = null
)

data class LametricIndexRecord(
    val id: Int,
    val shard: Int,
    val mediaType: Int,
    val offset: Long,
    val length: Int
)

data class LametricIconBinary(
    val id: Int,
    val bytes: ByteArray,
    val mediaType: Int,
    val contentType: String
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is LametricIconBinary) return false
        return id == other.id && mediaType == other.mediaType && bytes.contentEquals(other.bytes)
    }

    override fun hashCode(): Int = 31 * (31 * id + mediaType) + bytes.contentHashCode()
}

data class LametricSearchPage(
    val stats: LametricStats,
    val total: Int,
    val page: Int,
    val pageSize: Int,
    val totalPages: Int,
    val items: List<LametricCatalogItem>
)

/**
 * Offline-first repository backed by bundled APK assets under `assets/lametric/`:
 * - `manifest.json`
 * - `catalog.json.gz` (74,230 items)
 * - `index.bin` (sorted 16-byte binary search records)
 * - `pack_00.bin` .. `pack_02.bin` (uncompressed in APK for O(1) FileChannel byte-range reads)
 */
class LametricRepository(context: Context) {

    companion object {
        const val ASSET_DIR = "lametric"
        const val RECORD_SIZE = 16

        fun binarySearchIndex(indexBytes: ByteArray, targetId: Int): LametricIndexRecord? {
            val entryCount = indexBytes.size / RECORD_SIZE
            if (entryCount <= 0) return null
            val buf = ByteBuffer.wrap(indexBytes).order(ByteOrder.LITTLE_ENDIAN)
            val targetU = targetId.toLong() and 0xFFFFFFFFL

            var lo = 0
            var hi = entryCount - 1
            var foundIdx = -1
            while (lo <= hi) {
                val mid = (lo + hi) ushr 1
                val midId = buf.getInt(mid * RECORD_SIZE).toLong() and 0xFFFFFFFFL
                if (midId == targetU) {
                    foundIdx = mid
                    break
                }
                if (midId < targetU) lo = mid + 1 else hi = mid - 1
            }
            if (foundIdx < 0) return null

            val base = foundIdx * RECORD_SIZE
            val shard = buf.getShort(base + 4).toInt() and 0xFFFF
            val mediaType = buf.get(base + 6).toInt() and 0xFF
            val offset = buf.getInt(base + 8).toLong() and 0xFFFFFFFFL
            val length = buf.getInt(base + 12)
            if (length <= 0) return null

            return LametricIndexRecord(
                id = targetId,
                shard = shard,
                mediaType = mediaType,
                offset = offset,
                length = length
            )
        }

        fun parseCompactCatalogJson(jsonBytes: ByteArray): List<LametricCatalogItem> {
            val isGzip = jsonBytes.size >= 2 &&
                jsonBytes[0] == 0x1f.toByte() &&
                jsonBytes[1] == 0x8b.toByte()
            val rawStream = ByteArrayInputStream(jsonBytes)
            val decodedStream = if (isGzip) GZIPInputStream(rawStream) else rawStream
            val out = ArrayList<LametricCatalogItem>(75_000)

            JsonReader(InputStreamReader(decodedStream, Charsets.UTF_8)).use { reader ->
                reader.beginArray()
                while (reader.hasNext()) {
                    var id = 0
                    var title = ""
                    var isGif = false
                    var category: String? = null
                    reader.beginObject()
                    while (reader.hasNext()) {
                        when (reader.nextName()) {
                            "id" -> id = reader.nextInt()
                            "t" -> title = reader.nextString()
                            "y" -> isGif = reader.nextInt() == 1
                            "c" -> {
                                if (reader.peek() == JsonToken.NULL) {
                                    reader.nextNull()
                                } else {
                                    category = reader.nextString()
                                }
                            }
                            else -> reader.skipValue()
                        }
                    }
                    reader.endObject()
                    if (id > 0) {
                        out += LametricCatalogItem(
                            id = id,
                            title = title,
                            isGif = isGif,
                            category = category
                        )
                    }
                }
                reader.endArray()
            }
            return out
        }
    }

    private val appContext = context.applicationContext
    private val loadMutex = Mutex()
    private val indexMutex = Mutex()

    @Volatile
    private var cachedStats: LametricStats? = null

    @Volatile
    private var cachedCatalog: List<LametricCatalogItem>? = null

    private data class FilteredCatalogCache(
        val query: String,
        val typeFilter: LametricTypeFilter,
        val items: List<LametricCatalogItem>
    )

    @Volatile
    private var cachedFiltered: FilteredCatalogCache? = null

    @Volatile
    private var cachedIndexBytes: ByteArray? = null

    private val iconMemoryCache = LruCache<Int, LametricIconBinary>(300)
    private val frameMemoryCache = LruCache<String, List<NciRawFrame>>(300)

    suspend fun ensureLoaded(forceRefresh: Boolean = false): Pair<LametricStats, List<LametricCatalogItem>> {
        if (!forceRefresh) {
            val s = cachedStats
            val c = cachedCatalog
            if (s != null && c != null && s.ready) return s to c
        }
        return loadMutex.withLock {
            if (!forceRefresh) {
                val s = cachedStats
                val c = cachedCatalog
                if (s != null && c != null && s.ready) return@withLock s to c
            }
            withContext(Dispatchers.IO) {
                val assets = appContext.assets
                val manifestBytes = assets.open("$ASSET_DIR/manifest.json").use { it.readBytes() }
                val catalogGzBytes = assets.open("$ASSET_DIR/catalog.gz.bin").use { it.readBytes() }

                val catalog = parseCompactCatalogJson(catalogGzBytes)
                val manifestJson = JSONObject(String(manifestBytes, Charsets.UTF_8))
                val pngCount = catalog.count { !it.isGif }
                val gifCount = catalog.size - pngCount
                val stats = LametricStats(
                    ready = catalog.isNotEmpty(),
                    totalIcons = manifestJson.optInt("totalDownloaded", catalog.size),
                    pngCount = manifestJson.optInt("pngCount", pngCount),
                    gifCount = manifestJson.optInt("gifCount", gifCount),
                    shardCount = manifestJson.optInt("shardCount", 3),
                    totalPayloadBytes = manifestJson.optLong("totalPayloadBytes", 0L),
                    updatedAt = manifestJson.optString("updatedAt").takeIf { it.isNotBlank() }
                )

                cachedStats = stats
                cachedCatalog = catalog
                cachedFiltered = null
                stats to catalog
            }
        }
    }

    suspend fun search(
        query: String,
        typeFilter: LametricTypeFilter,
        page: Int = 1,
        pageSize: Int = 36
    ): LametricSearchPage = withContext(Dispatchers.Default) {
        val (stats, catalog) = ensureLoaded()
        val qNorm = query.trim().lowercase().removePrefix("#")
        val existingCache = cachedFiltered
        val filtered = if (
            existingCache != null &&
            existingCache.query == qNorm &&
            existingCache.typeFilter == typeFilter
        ) {
            existingCache.items
        } else {
            val typeFiltered = when (typeFilter) {
                LametricTypeFilter.ALL -> catalog
                LametricTypeFilter.GIF -> catalog.filter { it.isGif }
                LametricTypeFilter.PNG -> catalog.filter { !it.isGif }
            }
            val computed = if (qNorm.isEmpty()) {
                typeFiltered
            } else {
                val isNumeric = qNorm.all { it.isDigit() }
                val exact = ArrayList<LametricCatalogItem>()
                val others = ArrayList<LametricCatalogItem>()
                for (item in typeFiltered) {
                    val idStr = item.id.toString()
                    if (isNumeric && idStr == qNorm) {
                        exact += item
                    } else if (
                        idStr.contains(qNorm) ||
                        item.title.lowercase().contains(qNorm) ||
                        (item.category?.lowercase()?.contains(qNorm) == true)
                    ) {
                        others += item
                    }
                }
                if (exact.isNotEmpty()) exact + others else others
            }
            cachedFiltered = FilteredCatalogCache(qNorm, typeFilter, computed)
            computed
        }

        val total = filtered.size
        val safePageSize = pageSize.coerceIn(1, 120)
        val totalPages = ((total + safePageSize - 1) / safePageSize).coerceAtLeast(1)
        val safePage = page.coerceIn(1, totalPages)
        val start = (safePage - 1) * safePageSize
        val end = (start + safePageSize).coerceAtMost(total)

        LametricSearchPage(
            stats = stats,
            total = total,
            page = safePage,
            pageSize = safePageSize,
            totalPages = totalPages,
            items = if (start < end) ArrayList(filtered.subList(start, end)) else emptyList()
        )
    }

    suspend fun fetchIconBinary(targetId: Int): LametricIconBinary? {
        iconMemoryCache.get(targetId)?.let { return it }

        return withContext(Dispatchers.IO) {
            val indexBytes = ensureIndexBytes()
            val rec = binarySearchIndex(indexBytes, targetId) ?: return@withContext null
            val shardPath = "$ASSET_DIR/pack_${rec.shard.toString().padStart(2, '0')}.bin"
            val payload = readAssetRange(shardPath, rec.offset, rec.length) ?: return@withContext null

            val binary = LametricIconBinary(
                id = targetId,
                bytes = payload,
                mediaType = rec.mediaType,
                contentType = mediaTypeToMime(rec.mediaType)
            )
            iconMemoryCache.put(targetId, binary)
            binary
        }
    }

    suspend fun getDecodedFrames(
        targetId: Int,
        width: Int = 8,
        height: Int = 8,
        maxFrames: Int = 60
    ): List<NciRawFrame>? {
        val key = "${targetId}_${width}x${height}"
        frameMemoryCache.get(key)?.let { return it }
        val bin = fetchIconBinary(targetId) ?: return null
        return withContext(Dispatchers.Default) {
            val frames = NciConverter.decodeImageBytesToFrames(
                bytes = bin.bytes,
                mediaTypeHint = bin.mediaType,
                targetW = width,
                targetH = height,
                maxFrames = maxFrames
            )
            frameMemoryCache.put(key, frames)
            frames
        }
    }

    private suspend fun ensureIndexBytes(): ByteArray {
        cachedIndexBytes?.let { return it }
        return indexMutex.withLock {
            cachedIndexBytes?.let { return@withLock it }
            val bytes = appContext.assets.open("$ASSET_DIR/index.bin").use { it.readBytes() }
            cachedIndexBytes = bytes
            bytes
        }
    }

    private fun readAssetRange(assetPath: String, offset: Long, length: Int): ByteArray? {
        if (length <= 0) return null
        val assets = appContext.assets
        // Fast O(1) FileChannel seek directly into uncompressed APK asset
        val fdBytes = runCatching {
            assets.openFd(assetPath).use { afd ->
                FileInputStream(afd.fileDescriptor).channel.use { ch ->
                    val buffer = ByteBuffer.allocate(length)
                    var pos = afd.startOffset + offset
                    while (buffer.hasRemaining()) {
                        val n = ch.read(buffer, pos)
                        if (n <= 0) break
                        pos += n
                    }
                    if (buffer.position() == length) buffer.array() else null
                }
            }
        }.getOrNull()
        if (fdBytes != null) return fdBytes

        // Stream fallback (e.g. JVM / Robolectric asset loader)
        return runCatching {
            assets.open(assetPath).use { input ->
                var remaining = offset
                while (remaining > 0) {
                    val skipped = input.skip(remaining)
                    if (skipped <= 0) {
                        if (input.read() == -1) return@use null
                        remaining--
                    } else {
                        remaining -= skipped
                    }
                }
                val out = ByteArray(length)
                var readTotal = 0
                while (readTotal < length) {
                    val n = input.read(out, readTotal, length - readTotal)
                    if (n <= 0) break
                    readTotal += n
                }
                if (readTotal == length) out else null
            }
        }.getOrNull()
    }

    private fun mediaTypeToMime(mediaType: Int): String = when (mediaType) {
        2 -> "image/gif"
        3 -> "image/webp"
        else -> "image/png"
    }
}
