package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.hidPilotDataStore: DataStore<Preferences> by preferencesDataStore(name = "hid_pilot_prefs")

class AppPreferences(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val BT_ADDRESS = stringPreferencesKey("target_bt_address")
        val BT_NAME = stringPreferencesKey("target_bt_name")
        val INPUT_DESCRIPTOR = stringPreferencesKey("target_input_descriptor")
        val INPUT_NAME = stringPreferencesKey("target_input_name")
        val INPUT_VENDOR_ID = intPreferencesKey("target_input_vendor_id")
        val INPUT_PRODUCT_ID = intPreferencesKey("target_input_product_id")
        val LAST_BONDED_FINGERPRINT = stringPreferencesKey("last_bonded_fingerprint")
    }

    val themeMode: Flow<ThemeMode> = context.hidPilotDataStore.data.map { prefs ->
        val raw = prefs[Keys.THEME_MODE]
        ThemeMode.entries.firstOrNull { it.name == raw } ?: ThemeMode.FOLLOW_SYSTEM
    }

    val savedTargetSelection: Flow<SavedTargetSelection> = context.hidPilotDataStore.data.map { prefs ->
        SavedTargetSelection(
            btAddress = prefs[Keys.BT_ADDRESS],
            btName = prefs[Keys.BT_NAME],
            inputDescriptor = prefs[Keys.INPUT_DESCRIPTOR],
            inputName = prefs[Keys.INPUT_NAME],
            inputVendorId = prefs[Keys.INPUT_VENDOR_ID],
            inputProductId = prefs[Keys.INPUT_PRODUCT_ID],
        )
    }

    val lastBondedFingerprint: Flow<String?> = context.hidPilotDataStore.data.map { prefs ->
        prefs[Keys.LAST_BONDED_FINGERPRINT]
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.hidPilotDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.name
        }
    }

    suspend fun saveBondedTarget(address: String, name: String) {
        context.hidPilotDataStore.edit { prefs ->
            prefs[Keys.BT_ADDRESS] = address
            prefs[Keys.BT_NAME] = name
        }
    }

    suspend fun saveAssociatedInputDevice(device: ExternalInputDeviceInfo) {
        context.hidPilotDataStore.edit { prefs ->
            prefs[Keys.INPUT_DESCRIPTOR] = device.descriptor
            prefs[Keys.INPUT_NAME] = device.name
            prefs[Keys.INPUT_VENDOR_ID] = device.vendorId
            prefs[Keys.INPUT_PRODUCT_ID] = device.productId
        }
    }

    suspend fun clearTargetSelections() {
        context.hidPilotDataStore.edit { prefs ->
            prefs.remove(Keys.BT_ADDRESS)
            prefs.remove(Keys.BT_NAME)
            prefs.remove(Keys.INPUT_DESCRIPTOR)
            prefs.remove(Keys.INPUT_NAME)
            prefs.remove(Keys.INPUT_VENDOR_ID)
            prefs.remove(Keys.INPUT_PRODUCT_ID)
        }
    }

    suspend fun setLastBondedFingerprint(fingerprint: String) {
        context.hidPilotDataStore.edit { prefs ->
            prefs[Keys.LAST_BONDED_FINGERPRINT] = fingerprint
        }
    }
}
