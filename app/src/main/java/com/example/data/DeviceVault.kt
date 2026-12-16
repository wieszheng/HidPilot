package com.example.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private val Context.cuckooDataStore: DataStore<Preferences> by preferencesDataStore(name = "cuckoo_vault")

class DeviceVault(private val context: Context) {

    private object Keys {
        val ACTIVE_HOSTNAME = stringPreferencesKey("active_hostname")
        val SAVED_DEVICES_JSON = stringPreferencesKey("saved_devices_json")
        val THEME_PRESET = stringPreferencesKey("theme_preset")
        val DARK_APPEARANCE = booleanPreferencesKey("dark_appearance")
        val OPAQUE_CARDS = booleanPreferencesKey("opaque_cards")
        val TEMPLATES_JSON = stringPreferencesKey("templates_json")
        fun tokenKey(hostname: String) = stringPreferencesKey("token_enc_$hostname")
    }

    val themePreset: Flow<ThemePreset> = context.cuckooDataStore.data.map { prefs ->
        val raw = prefs[Keys.THEME_PRESET]
        if (raw != null) {
            runCatching { ThemePreset.valueOf(raw) }.getOrDefault(ThemePreset.BREEZE)
        } else if (prefs[Keys.DARK_APPEARANCE] == true) {
            ThemePreset.TWILIGHT
        } else {
            ThemePreset.BREEZE
        }
    }

    val darkAppearance: Flow<Boolean> = themePreset.map { it == ThemePreset.TWILIGHT }

    val opaqueCardsFallback: Flow<Boolean> = context.cuckooDataStore.data.map { prefs ->
        prefs[Keys.OPAQUE_CARDS] ?: false
    }

    val activeHostname: Flow<String?> = context.cuckooDataStore.data.map { prefs ->
        prefs[Keys.ACTIVE_HOSTNAME]
    }

    val savedDevices: Flow<List<SavedDevice>> = context.cuckooDataStore.data.map { prefs ->
        parseDevices(prefs[Keys.SAVED_DEVICES_JSON])
    }

    val templates: Flow<List<NotificationTemplate>> = context.cuckooDataStore.data.map { prefs ->
        val raw = prefs[Keys.TEMPLATES_JSON]
        if (raw.isNullOrBlank()) {
            listOf(
                NotificationTemplate(1L, "喝水提醒", "water"),
                NotificationTemplate(2L, "快递到了", "parcel"),
                NotificationTemplate(3L, "10分钟后开会", "meeting")
            )
        } else {
            parseTemplates(raw)
        }
    }

    suspend fun setThemePreset(preset: ThemePreset) {
        context.cuckooDataStore.edit {
            it[Keys.THEME_PRESET] = preset.name
            it[Keys.DARK_APPEARANCE] = preset == ThemePreset.TWILIGHT
        }
    }

    suspend fun setDarkAppearance(enabled: Boolean) {
        setThemePreset(if (enabled) ThemePreset.TWILIGHT else ThemePreset.BREEZE)
    }

    suspend fun setOpaqueCardsFallback(enabled: Boolean) {
        context.cuckooDataStore.edit { it[Keys.OPAQUE_CARDS] = enabled }
    }

    suspend fun setActiveHostname(hostname: String?) {
        context.cuckooDataStore.edit { prefs ->
            if (hostname.isNullOrBlank()) prefs.remove(Keys.ACTIVE_HOSTNAME)
            else prefs[Keys.ACTIVE_HOSTNAME] = hostname
        }
    }

    suspend fun upsertDevice(device: SavedDevice) {
        context.cuckooDataStore.edit { prefs ->
            val current = parseDevices(prefs[Keys.SAVED_DEVICES_JSON]).toMutableList()
            val idx = current.indexOfFirst { it.hostname == device.hostname }
            if (idx >= 0) current[idx] = device else current.add(0, device)
            prefs[Keys.SAVED_DEVICES_JSON] = serializeDevices(current)
            prefs[Keys.ACTIVE_HOSTNAME] = device.hostname
        }
    }

    suspend fun removeDevice(hostname: String) {
        context.cuckooDataStore.edit { prefs ->
            val updated = parseDevices(prefs[Keys.SAVED_DEVICES_JSON]).filterNot { it.hostname == hostname }
            prefs[Keys.SAVED_DEVICES_JSON] = serializeDevices(updated)
            prefs.remove(Keys.tokenKey(hostname))
            if (prefs[Keys.ACTIVE_HOSTNAME] == hostname) {
                if (updated.isNotEmpty()) prefs[Keys.ACTIVE_HOSTNAME] = updated.first().hostname
                else prefs.remove(Keys.ACTIVE_HOSTNAME)
            }
        }
    }

    suspend fun saveToken(hostname: String, token: String?) {
        context.cuckooDataStore.edit { prefs ->
            if (token.isNullOrBlank()) {
                prefs.remove(Keys.tokenKey(hostname))
            } else {
                val encrypted = encryptString(token)
                prefs[Keys.tokenKey(hostname)] = encrypted
            }
        }
    }

    suspend fun getToken(hostname: String): String? {
        val prefs = context.cuckooDataStore.data.first()
        val encrypted = prefs[Keys.tokenKey(hostname)] ?: return null
        return decryptString(encrypted)
    }

    suspend fun addTemplate(template: NotificationTemplate) {
        context.cuckooDataStore.edit { prefs ->
            val list = parseTemplates(prefs[Keys.TEMPLATES_JSON]).toMutableList()
            list.add(0, template.copy(id = System.currentTimeMillis()))
            prefs[Keys.TEMPLATES_JSON] = serializeTemplates(list.take(10))
        }
    }

    private fun getOrCreateAesKey(): SecretKey? {
        return runCatching {
            val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
            val existing = ks.getKey("cuckoo_token_key", null) as? SecretKey
            if (existing != null) return existing

            val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
            gen.init(
                KeyGenParameterSpec.Builder(
                    "cuckoo_token_key",
                    KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
                )
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .build()
            )
            gen.generateKey()
        }.getOrNull()
    }

    private fun encryptString(plain: String): String {
        val key = getOrCreateAesKey() ?: return Base64.encodeToString(plain.toByteArray(), Base64.NO_WRAP)
        return runCatching {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, key)
            val iv = cipher.iv
            val enc = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
            val combined = ByteArray(1 + iv.size + enc.size)
            combined[0] = iv.size.toByte()
            System.arraycopy(iv, 0, combined, 1, iv.size)
            System.arraycopy(enc, 0, combined, 1 + iv.size, enc.size)
            Base64.encodeToString(combined, Base64.NO_WRAP)
        }.getOrDefault(Base64.encodeToString(plain.toByteArray(), Base64.NO_WRAP))
    }

    private fun decryptString(encoded: String): String? {
        val raw = runCatching { Base64.decode(encoded, Base64.NO_WRAP) }.getOrNull() ?: return null
        val key = getOrCreateAesKey() ?: return String(raw, Charsets.UTF_8)
        return runCatching {
            val ivLen = raw[0].toInt() and 0xFF
            val iv = raw.copyOfRange(1, 1 + ivLen)
            val data = raw.copyOfRange(1 + ivLen, raw.size)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
            String(cipher.doFinal(data), Charsets.UTF_8)
        }.getOrNull() ?: runCatching { String(raw, Charsets.UTF_8) }.getOrNull()
    }

    private fun serializeDevices(list: List<SavedDevice>): String {
        val arr = JSONArray()
        list.forEach { dev ->
            arr.put(JSONObject().apply {
                put("hostname", dev.hostname)
                put("displayName", dev.displayName)
                put("lastIp", dev.lastIp)
                put("firmwareVersion", dev.firmwareVersion)
                put("lastSeenAtMillis", dev.lastSeenAtMillis)
                put("apiTokenSet", dev.apiTokenSet)
                dev.cachedDisplay?.let { d ->
                    put("display", JSONObject().apply {
                        put("brightness", d.brightness)
                        put("actualBrightness", d.actualBrightness)
                        put("power", d.power)
                        put("timeFormat", d.timeFormat)
                        put("dateFormat", d.dateFormat)
                        put("showWeekday", d.showWeekday)
                        put("appDurationMs", d.appDurationMs)
                        put("transition", d.transition)
                        put("transitionMs", d.transitionMs)
                        put("nightMode", d.nightMode)
                        put("nightBrightness", d.nightBrightness)
                        put("nightStartHour", d.nightStartHour)
                        put("nightEndHour", d.nightEndHour)
                        put("autoBrightness", d.autoBrightness)
                        put("gamma", d.gamma.toDouble())
                    })
                }
            })
        }
        return arr.toString()
    }

    private fun parseDevices(raw: String?): List<SavedDevice> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val dispObj = o.optJSONObject("display")
                    val cachedDisplay = dispObj?.let { d ->
                        DisplayConfig(
                            brightness = d.optInt("brightness", 64),
                            actualBrightness = d.optInt("actualBrightness", 64),
                            power = d.optBoolean("power", true),
                            timeFormat = d.optString("timeFormat", "HH:mm"),
                            dateFormat = d.optString("dateFormat", "MM-DD"),
                            showWeekday = d.optBoolean("showWeekday", true),
                            appDurationMs = d.optInt("appDurationMs", 7000),
                            transition = d.optString("transition", "slide"),
                            transitionMs = d.optInt("transitionMs", 450),
                            nightMode = d.optBoolean("nightMode", false),
                            nightBrightness = d.optInt("nightBrightness", 8),
                            nightStartHour = d.optInt("nightStartHour", 23),
                            nightEndHour = d.optInt("nightEndHour", 7),
                            autoBrightness = d.optBoolean("autoBrightness", false),
                            gamma = d.optDouble("gamma", 2.2).toFloat()
                        )
                    }
                    add(
                        SavedDevice(
                            hostname = o.getString("hostname"),
                            displayName = o.optString("displayName", o.getString("hostname")),
                            lastIp = o.optString("lastIp", ""),
                            firmwareVersion = o.optString("firmwareVersion", "0.1.0"),
                            lastSeenAtMillis = o.optLong("lastSeenAtMillis", 0L),
                            apiTokenSet = o.optBoolean("apiTokenSet", false),
                            cachedDisplay = cachedDisplay
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun serializeTemplates(list: List<NotificationTemplate>): String {
        val arr = JSONArray()
        list.forEach { t ->
            arr.put(JSONObject().apply {
                put("id", t.id)
                put("text", t.text)
                put("name", t.name)
                put("durationMs", t.durationMs)
                put("hold", t.hold)
                put("priority", t.priority)
                t.colorHex?.let { put("colorHex", it) }
            })
        }
        return arr.toString()
    }

    private fun parseTemplates(raw: String?): List<NotificationTemplate> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        NotificationTemplate(
                            id = o.optLong("id", i.toLong()),
                            text = o.optString("text"),
                            name = o.optString("name"),
                            durationMs = o.optInt("durationMs", 5000),
                            hold = o.optBoolean("hold", false),
                            priority = o.optString("priority", "normal"),
                            colorHex = o.optString("colorHex").takeIf { it.isNotBlank() }
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}
