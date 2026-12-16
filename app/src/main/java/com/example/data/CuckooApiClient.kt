package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit
import javax.net.SocketFactory

class CuckooApiClient(
    private val onLog: (ApiLogEntry) -> Unit = {}
) {
    private val writeMutex = Mutex()
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val octetMediaType = "application/octet-stream".toMediaType()

    private val defaultClient = OkHttpClient.Builder()
        .connectTimeout(3, TimeUnit.SECONDS)
        .readTimeout(3, TimeUnit.SECONDS)
        .writeTimeout(5, TimeUnit.SECONDS)
        .build()

    private fun clientFor(socketFactory: SocketFactory?): OkHttpClient {
        return if (socketFactory == null) {
            defaultClient
        } else {
            defaultClient.newBuilder().socketFactory(socketFactory).build()
        }
    }

    private fun baseUrl(host: String): String {
        val clean = host.trim().removePrefix("http://").removePrefix("https://").trimEnd('/')
        return "http://$clean"
    }

    private suspend fun executeRaw(
        host: String,
        path: String,
        method: String,
        token: String?,
        body: okhttp3.RequestBody? = null,
        socketFactory: SocketFactory? = null,
        retryGet: Boolean = (method == "GET")
    ): String = withContext(Dispatchers.IO) {
        val url = "${baseUrl(host)}$path"
        val builder = Request.Builder().url(url).method(method, body)
        if (!token.isNullOrBlank() && path.startsWith("/api/v1")) {
            builder.header("X-Auth-Token", token)
        }
        val req = builder.build()
        val client = clientFor(socketFactory)

        var lastError: IOException? = null
        val attempts = if (retryGet) 2 else 1
        for (attempt in 1..attempts) {
            try {
                client.newCall(req).execute().use { resp ->
                    val text = resp.body?.string().orEmpty()
                    onLog(
                        ApiLogEntry(
                            timestampMillis = System.currentTimeMillis(),
                            method = method,
                            path = path,
                            statusCode = resp.code,
                            message = if (resp.isSuccessful) "OK" else text.take(120)
                        )
                    )
                    if (resp.isSuccessful) {
                        return@withContext text
                    }
                    throw parseApiException(resp.code, text)
                }
            } catch (e: IOException) {
                lastError = e
                if (attempt == attempts) {
                    onLog(
                        ApiLogEntry(
                            timestampMillis = System.currentTimeMillis(),
                            method = method,
                            path = path,
                            statusCode = -1,
                            message = e.message ?: "Network error"
                        )
                    )
                    throw ApiException(-1, "networkError", e.message ?: "网络连接失败或超时")
                }
            }
        }
        throw ApiException(-1, "networkError", lastError?.message ?: "网络异常")
    }

    private suspend fun executeSerializedWrite(
        host: String,
        path: String,
        method: String,
        token: String?,
        body: okhttp3.RequestBody?,
        socketFactory: SocketFactory? = null
    ): String = writeMutex.withLock {
        executeRaw(host, path, method, token, body, socketFactory, retryGet = false)
    }

    private fun parseApiException(statusCode: Int, raw: String): ApiException {
        return try {
            val root = JSONObject(raw)
            val err = root.optJSONObject("error")
            val code = err?.optString("code")?.ifBlank { "http_$statusCode" } ?: "http_$statusCode"
            val msg = err?.optString("message")?.ifBlank { "请求失败 ($statusCode)" } ?: "请求失败 ($statusCode)"
            val field = err?.optString("field")?.takeIf { it.isNotBlank() }
            ApiException(statusCode, code, msg, field)
        } catch (_: Exception) {
            val defaultMsg = when (statusCode) {
                401 -> "访问令牌无效或未提供 (401)"
                404 -> "目标资源不存在 (404)"
                409 -> "队列已满或资源冲突 (409)"
                413 -> "文件体积超出 32 KB 上限 (413)"
                else -> "请求失败 ($statusCode)"
            }
            ApiException(statusCode, "http_$statusCode", defaultMsg)
        }
    }

    suspend fun getCapabilities(host: String, token: String?): CapabilitiesInfo {
        val obj = JSONObject(executeRaw(host, "/api/v1/capabilities", "GET", token))
        val transitionsArr = obj.optJSONArray("transitions")
        val transitions = buildList {
            if (transitionsArr != null) {
                for (i in 0 until transitionsArr.length()) {
                    add(transitionsArr.getString(i))
                }
            }
        }.ifEmpty { listOf("slide", "wave", "fade") }

        val timeArr = obj.optJSONArray("timeFormats")
        val timeFormats = buildList {
            if (timeArr != null) {
                for (i in 0 until timeArr.length()) add(timeArr.getString(i))
            }
        }.ifEmpty { listOf("HH:mm", "HH:mm:ss", "h:mmA", "h:mm", "HH mm", "24h", "12h") }

        val dateArr = obj.optJSONArray("dateFormats")
        val dateFormats = buildList {
            if (dateArr != null) {
                for (i in 0 until dateArr.length()) add(dateArr.getString(i))
            }
        }.ifEmpty { listOf("MM-DD", "DD.MM", "MM/DD", "YYYY-MM-DD") }

        return CapabilitiesInfo(
            transitions = transitions,
            maxIcons = obj.optInt("maxIcons", 32),
            authEnabled = obj.optBoolean("authEnabled", false),
            timeFormats = timeFormats,
            dateFormats = dateFormats
        )
    }

    suspend fun getVersion(host: String, token: String?): String {
        val obj = JSONObject(executeRaw(host, "/api/v1/version", "GET", token))
        return obj.optString("version", "0.1.0")
    }

    suspend fun getDevice(host: String, token: String?): DeviceInfo {
        val obj = JSONObject(executeRaw(host, "/api/v1/device", "GET", token))
        return DeviceInfo(
            id = obj.optString("id", ""),
            hostname = obj.optString("hostname", obj.optString("id", "")),
            ip = obj.optString("ip", host),
            apIp = obj.optString("apIp", "192.168.4.1"),
            rssi = obj.optInt("rssi", 0),
            uptimeSec = obj.optLong("uptimeSec", 0L),
            freeHeap = obj.optLong("freeHeap", 0L),
            ntpTz = obj.optString("ntpTz", ""),
            ntpServer = obj.optString("ntpServer", ""),
            firmwareVersion = obj.optString("version", "")
        )
    }

    suspend fun getScreen(host: String, token: String?): List<Int> {
        val obj = JSONObject(executeRaw(host, "/api/v1/display/screen", "GET", token))
        val arr = obj.optJSONArray("pixels") ?: return List(256) { 0 }
        return List(256) { idx -> arr.optInt(idx, 0) }
    }

    suspend fun getDisplay(host: String, token: String?): DisplayConfig {
        val obj = JSONObject(executeRaw(host, "/api/v1/display", "GET", token))
        return DisplayConfig(
            brightness = obj.optInt("brightness", 64),
            actualBrightness = obj.optInt("actualBrightness", obj.optInt("brightness", 64)),
            power = obj.optBoolean("power", true),
            timeFormat = obj.optString("timeFormat", "HH:mm"),
            dateFormat = obj.optString("dateFormat", "MM-DD"),
            showWeekday = obj.optBoolean("showWeekday", true),
            textColor = obj.optString("textColor").takeIf { it.isNotBlank() && it != "null" },
            appDurationMs = obj.optInt("appDurationMs", 7000),
            transition = obj.optString("transition", "slide"),
            transitionDir = obj.optString("transitionDir", "left"),
            transitionMs = obj.optInt("transitionMs", 450),
            nightMode = obj.optBoolean("nightMode", false),
            nightBrightness = obj.optInt("nightBrightness", 8),
            nightStartHour = obj.optInt("nightStartHour", 23),
            nightEndHour = obj.optInt("nightEndHour", 7),
            autoBrightness = obj.optBoolean("autoBrightness", false),
            ldrRaw = obj.optInt("ldrRaw", 0),
            ldrAdcDark = obj.optInt("ldrAdcDark", 200),
            ldrAdcBright = obj.optInt("ldrAdcBright", 3400),
            ldrGamma = obj.optDouble("ldrGamma", 2.2).toFloat(),
            ldrSmoothingMs = obj.optInt("ldrSmoothingMs", 800),
            gamma = obj.optDouble("gamma", 2.2).toFloat()
        )
    }

    suspend fun patchDisplay(host: String, token: String?, dirtyFields: Map<String, Any?>) {
        val json = JSONObject()
        dirtyFields.forEach { (k, v) -> json.put(k, v ?: JSONObject.NULL) }
        executeSerializedWrite(
            host,
            "/api/v1/display",
            "PATCH",
            token,
            json.toString().toRequestBody(jsonMediaType)
        )
    }

    suspend fun getApps(host: String, token: String?): List<AppSlot> {
        val obj = JSONObject(executeRaw(host, "/api/v1/apps", "GET", token))
        val activeName = obj.optString("active", "")
        val arr = obj.optJSONArray("apps") ?: JSONArray()
        return buildList {
            for (i in 0 until arr.length()) {
                val item = arr.getJSONObject(i)
                val name = item.optString("name")
                val settingsObj = item.optJSONObject("settings")
                val settingsMap = buildMap<String, String?> {
                    if (settingsObj != null) {
                        val keys = settingsObj.keys()
                        while (keys.hasNext()) {
                            val k = keys.next()
                            put(k, if (settingsObj.isNull(k)) null else settingsObj.optString(k))
                        }
                    }
                }
                add(
                    AppSlot(
                        name = name,
                        description = item.optString("description", appDescriptionFallback(name)),
                        enabled = item.optBoolean("enabled", true),
                        durationMs = if (item.isNull("durationMs")) null else item.optInt("durationMs"),
                        icon = item.optString("icon").takeIf { it.isNotBlank() && it != "null" },
                        defaultIcon = item.optString("defaultIcon").takeIf { it.isNotBlank() && it != "null" },
                        isActive = name == activeName,
                        settings = settingsMap
                    )
                )
            }
        }
    }

    suspend fun putAppsOrder(host: String, token: String?, order: List<String>, disabled: List<String>) {
        val obj = JSONObject().apply {
            put("order", JSONArray(order))
            put("disabled", JSONArray(disabled))
        }
        executeSerializedWrite(host, "/api/v1/apps/order", "PUT", token, obj.toString().toRequestBody(jsonMediaType))
    }

    suspend fun putAppEnabled(host: String, token: String?, name: String, enabled: Boolean) {
        val obj = JSONObject().put("enabled", enabled)
        executeSerializedWrite(host, "/api/v1/apps/$name/enabled", "PUT", token, obj.toString().toRequestBody(jsonMediaType))
    }

    suspend fun putAppDuration(host: String, token: String?, name: String, durationMs: Int?) {
        val obj = JSONObject().put("durationMs", durationMs ?: JSONObject.NULL)
        executeSerializedWrite(host, "/api/v1/apps/$name/duration", "PUT", token, obj.toString().toRequestBody(jsonMediaType))
    }

    suspend fun putAppIcon(host: String, token: String?, name: String, iconName: String?) {
        val obj = JSONObject().put("icon", iconName ?: JSONObject.NULL)
        executeSerializedWrite(host, "/api/v1/apps/$name/icon", "PUT", token, obj.toString().toRequestBody(jsonMediaType))
    }

    suspend fun putActiveApp(host: String, token: String?, name: String) {
        val obj = JSONObject().put("name", name)
        executeSerializedWrite(host, "/api/v1/apps/active", "PUT", token, obj.toString().toRequestBody(jsonMediaType))
    }

    suspend fun postNextApp(host: String, token: String?) {
        executeSerializedWrite(host, "/api/v1/apps/next", "POST", token, "{}".toRequestBody(jsonMediaType))
    }

    suspend fun postPreviousApp(host: String, token: String?) {
        executeSerializedWrite(host, "/api/v1/apps/previous", "POST", token, "{}".toRequestBody(jsonMediaType))
    }

    suspend fun getAppSettings(host: String, token: String?, name: String): Map<String, String?> {
        val obj = JSONObject(executeRaw(host, "/api/v1/apps/$name/settings", "GET", token))
        return buildMap {
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                put(k, if (obj.isNull(k)) null else obj.optString(k))
            }
        }
    }

    suspend fun patchAppSettings(host: String, token: String?, name: String, settings: Map<String, Any?>) {
        val obj = JSONObject()
        settings.forEach { (k, v) -> obj.put(k, v ?: JSONObject.NULL) }
        executeSerializedWrite(host, "/api/v1/apps/$name/settings", "PATCH", token, obj.toString().toRequestBody(jsonMediaType))
    }

    suspend fun getIcons(host: String, token: String?): List<IconItem> {
        val obj = JSONObject(executeRaw(host, "/api/v1/icons", "GET", token))
        val out = mutableListOf<IconItem>()
        fun parseList(arr: JSONArray?, builtin: Boolean) {
            if (arr == null) return
            for (i in 0 until arr.length()) {
                val item = arr.getJSONObject(i)
                out += IconItem(
                    name = item.optString("name"),
                    builtin = builtin,
                    width = item.optInt("width", 8),
                    height = item.optInt("height", 8),
                    frames = item.optInt("frames", 1),
                    frameMs = item.optInt("frameMs", 100),
                    vartime = item.optBoolean("vartime", false),
                    format = item.optString("format", "NCI2")
                )
            }
        }
        parseList(obj.optJSONArray("stored"), builtin = false)
        parseList(obj.optJSONArray("builtin"), builtin = true)
        return out
    }

    suspend fun putIconBytes(host: String, token: String?, name: String, nciBytes: ByteArray) {
        executeSerializedWrite(
            host,
            "/api/v1/icons/$name",
            "PUT",
            token,
            nciBytes.toRequestBody(octetMediaType)
        )
    }

    suspend fun deleteIcon(host: String, token: String?, name: String) {
        executeSerializedWrite(host, "/api/v1/icons/$name", "DELETE", token, null)
    }

    suspend fun getNotifications(host: String, token: String?): NotificationsState {
        val obj = JSONObject(executeRaw(host, "/api/v1/notifications", "GET", token))
        fun parseNotif(item: JSONObject): NotificationItem {
            return NotificationItem(
                id = item.optString("id", ""),
                name = item.optString("name", ""),
                text = item.optString("text", ""),
                durationMs = item.optInt("durationMs", 5000),
                hold = item.optBoolean("hold", false),
                priority = item.optString("priority", "normal"),
                ageMs = item.optLong("ageMs", 0L),
                ttlMs = item.optLong("ttlMs", 0L),
                textColor = item.optString("textColor").takeIf { it.isNotBlank() && it != "null" }
            )
        }
        val activeObj = obj.optJSONObject("active")
        val queueArr = obj.optJSONArray("queue")
        val queue = buildList {
            if (queueArr != null) {
                for (i in 0 until queueArr.length()) add(parseNotif(queueArr.getJSONObject(i)))
            }
        }
        return NotificationsState(
            active = activeObj?.let(::parseNotif),
            queue = queue,
            maxQueueSize = obj.optInt("maxQueue", 6)
        )
    }

    suspend fun postNotification(host: String, token: String?, item: NotificationItem) {
        val obj = JSONObject().apply {
            put("text", item.text)
            if (item.name.isNotBlank()) put("name", item.name)
            put("durationMs", item.durationMs)
            put("hold", item.hold)
            put("priority", item.priority)
            if (item.ttlMs > 0) put("ttlMs", item.ttlMs)
            if (!item.textColor.isNullOrBlank()) put("textColor", item.textColor)
        }
        executeSerializedWrite(host, "/api/v1/notifications", "POST", token, obj.toString().toRequestBody(jsonMediaType))
    }

    suspend fun deleteActiveNotification(host: String, token: String?) {
        executeSerializedWrite(host, "/api/v1/notifications/active", "DELETE", token, null)
    }

    suspend fun deleteNotificationQueue(host: String, token: String?, name: String? = null) {
        val path = if (name.isNullOrBlank()) "/api/v1/notifications/queue" else "/api/v1/notifications/queue?name=$name"
        executeSerializedWrite(host, path, "DELETE", token, null)
    }

    suspend fun getWeather(host: String, token: String?): WeatherState {
        val obj = JSONObject(executeRaw(host, "/api/v1/apps/Weather", "GET", token))
        val wIconsObj = obj.optJSONObject("icons")
        val wIcons = buildMap<String, String?> {
            if (wIconsObj != null) {
                val keys = wIconsObj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    put(k, if (wIconsObj.isNull(k)) null else wIconsObj.optString(k))
                }
            }
        }
        return WeatherState(
            temp = if (obj.has("temp") && !obj.isNull("temp")) obj.optDouble("temp") else null,
            code = if (obj.has("code") && !obj.isNull("code")) obj.optInt("code") else null,
            text = obj.optString("text").takeIf { it.isNotBlank() && it != "null" },
            windSpeed = if (obj.has("windSpeed") && !obj.isNull("windSpeed")) obj.optDouble("windSpeed") else null,
            windGust = if (obj.has("windGust") && !obj.isNull("windGust")) obj.optDouble("windGust") else null,
            windDeg = if (obj.has("windDeg") && !obj.isNull("windDeg")) obj.optInt("windDeg") else null,
            source = obj.optString("source", "none"),
            updatedAgoSec = if (obj.has("updatedAgoSec") && !obj.isNull("updatedAgoSec")) obj.optLong("updatedAgoSec") else null,
            lastFetchOk = if (obj.has("lastFetchOk") && !obj.isNull("lastFetchOk")) obj.optBoolean("lastFetchOk") else null,
            lastError = obj.optString("lastError").takeIf { it.isNotBlank() && it != "null" },
            lat = obj.optDouble("lat", 0.0),
            lon = obj.optDouble("lon", 0.0),
            autoUpdate = obj.optBoolean("autoUpdate", false),
            intervalMin = obj.optInt("intervalMin", 10),
            weatherIcons = wIcons
        )
    }

    suspend fun putWeatherConfig(host: String, token: String?, lat: Double, lon: Double, autoUpdate: Boolean, intervalMin: Int) {
        val obj = JSONObject().apply {
            put("lat", lat)
            put("lon", lon)
            put("autoUpdate", autoUpdate)
            put("intervalMin", intervalMin)
        }
        executeSerializedWrite(host, "/api/v1/apps/Weather/config", "PUT", token, obj.toString().toRequestBody(jsonMediaType))
    }

    suspend fun putWeatherData(
        host: String,
        token: String?,
        temp: Double?,
        code: Int?,
        text: String?,
        windSpeed: Double? = null
    ) {
        val obj = JSONObject().apply {
            if (temp != null) put("temp", temp)
            if (code != null) put("code", code)
            if (!text.isNullOrBlank()) put("text", text)
            if (windSpeed != null) put("windSpeed", windSpeed)
        }
        executeSerializedWrite(host, "/api/v1/apps/Weather/data", "PUT", token, obj.toString().toRequestBody(jsonMediaType))
    }

    suspend fun postWeatherRefresh(host: String, token: String?) {
        executeSerializedWrite(host, "/api/v1/apps/Weather/refresh", "POST", token, "{}".toRequestBody(jsonMediaType))
    }

    suspend fun putWeatherIcons(host: String, token: String?, icons: Map<String, String?>) {
        val obj = JSONObject()
        icons.forEach { (k, v) -> obj.put(k, v ?: JSONObject.NULL) }
        executeSerializedWrite(host, "/api/v1/apps/Weather/icons", "PUT", token, obj.toString().toRequestBody(jsonMediaType))
    }

    suspend fun getWindIcons(host: String, token: String?): Map<String, String?> {
        val obj = JSONObject(executeRaw(host, "/api/v1/apps/Wind/icons", "GET", token))
        return buildMap {
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                put(k, if (obj.isNull(k)) null else obj.optString(k))
            }
        }
    }

    suspend fun putWindIcons(host: String, token: String?, icons: Map<String, String?>) {
        val obj = JSONObject()
        icons.forEach { (k, v) -> obj.put(k, v ?: JSONObject.NULL) }
        executeSerializedWrite(host, "/api/v1/apps/Wind/icons", "PUT", token, obj.toString().toRequestBody(jsonMediaType))
    }

    suspend fun getSystemAuthSet(host: String, token: String?): Boolean {
        val obj = JSONObject(executeRaw(host, "/api/v1/system", "GET", token))
        return obj.optBoolean("apiTokenSet", false)
    }

    suspend fun putSystemAuth(host: String, currentToken: String?, enabled: Boolean, newToken: String?) {
        val obj = JSONObject().apply {
            put("authEnabled", enabled)
            if (!newToken.isNullOrBlank()) put("apiToken", newToken)
        }
        executeSerializedWrite(host, "/api/v1/system", "PUT", currentToken, obj.toString().toRequestBody(jsonMediaType))
    }

    suspend fun scanApWifi(apHost: String = "192.168.4.1", socketFactory: SocketFactory?): List<ProvisioningWifiNetwork> {
        val raw = executeRaw(apHost, "/scan", "GET", null, socketFactory = socketFactory)
        val arr = JSONArray(raw)
        return buildList {
            for (i in 0 until arr.length()) {
                val item = arr.getJSONObject(i)
                val ssid = item.optString("ssid")
                if (ssid.isNotBlank()) {
                    add(
                        ProvisioningWifiNetwork(
                            ssid = ssid,
                            rssi = item.optInt("rssi", -70),
                            secured = item.optString("encryption", "WPA2").uppercase() != "OPEN"
                        )
                    )
                }
            }
        }.sortedByDescending { it.rssi }
    }

    suspend fun connectApWifi(
        apHost: String = "192.168.4.1",
        ssid: String,
        password: String,
        socketFactory: SocketFactory?
    ) {
        val obj = JSONObject().apply {
            put("ssid", ssid)
            put("password", password)
        }
        executeSerializedWrite(
            apHost,
            "/connect",
            "POST",
            null,
            obj.toString().toRequestBody(jsonMediaType),
            socketFactory = socketFactory
        )
    }

    suspend fun restartDevice(host: String) {
        executeSerializedWrite(host, "/restart", "GET", null, null)
    }

    suspend fun uploadFirmware(host: String, token: String?, firmwareBytes: ByteArray) {
        val body = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart(
                "firmware",
                "firmware.bin",
                firmwareBytes.toRequestBody(octetMediaType)
            )
            .build()
        executeSerializedWrite(host, "/update", "POST", token, body)
    }

    private fun appDescriptionFallback(name: String): String = when (name) {
        "Time" -> "时钟 · 5 种格式"
        "Date" -> "日期 + 星期条"
        "Cuckoo" -> "全屏动画图标"
        "Counter" -> "按键计数器"
        "Weather" -> "天气图标 + 温度"
        "Countdown" -> "目标时刻倒计时"
        "Wind" -> "风速 / 风向"
        else -> "轮换应用"
    }
}
