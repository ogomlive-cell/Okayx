package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.crypto.CryptoEngine
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.oxyzDataStore by preferencesDataStore(name = "oxyz_node_prefs")

data class NodeConfig(
    val nodeId: String = "",
    val displayName: String = "Pulse Node",
    val handle: String = "@oxyz.local",
    val fingerprint: String = "",
    val channelKeyBase64: String = "",
    val speedLimitKbps: Int = 256, // 0 = unlimited
    val wifiOnlySync: Boolean = false,
    val autoSyncEnabled: Boolean = true,
    val lanServerEnabled: Boolean = true,
    val lanServerPort: Int = 8787,
    val lanPublicPreview: Boolean = true,
    val relayUrl: String = "",
    val seededWelcome: Boolean = false,
)

class NodePreferences(private val context: Context) {

    private object Keys {
        val NODE_ID = stringPreferencesKey("node_id")
        val DISPLAY_NAME = stringPreferencesKey("display_name")
        val HANDLE = stringPreferencesKey("handle")
        val FINGERPRINT = stringPreferencesKey("fingerprint")
        val CHANNEL_KEY = stringPreferencesKey("channel_key")
        val SPEED_LIMIT_KBPS = intPreferencesKey("speed_limit_kbps")
        val WIFI_ONLY_SYNC = booleanPreferencesKey("wifi_only_sync")
        val AUTO_SYNC_ENABLED = booleanPreferencesKey("auto_sync_enabled")
        val LAN_SERVER_ENABLED = booleanPreferencesKey("lan_server_enabled")
        val LAN_SERVER_PORT = intPreferencesKey("lan_server_port")
        val LAN_PUBLIC_PREVIEW = booleanPreferencesKey("lan_public_preview")
        val RELAY_URL = stringPreferencesKey("relay_url")
        val SEEDED_WELCOME = booleanPreferencesKey("seeded_welcome")
    }

    val configFlow: Flow<NodeConfig> = context.oxyzDataStore.data.map { prefs ->
        NodeConfig(
            nodeId = prefs[Keys.NODE_ID].orEmpty(),
            displayName = prefs[Keys.DISPLAY_NAME] ?: "Pulse Node",
            handle = prefs[Keys.HANDLE] ?: "@oxyz.local",
            fingerprint = prefs[Keys.FINGERPRINT].orEmpty(),
            channelKeyBase64 = prefs[Keys.CHANNEL_KEY].orEmpty(),
            speedLimitKbps = prefs[Keys.SPEED_LIMIT_KBPS] ?: 256,
            wifiOnlySync = prefs[Keys.WIFI_ONLY_SYNC] ?: false,
            autoSyncEnabled = prefs[Keys.AUTO_SYNC_ENABLED] ?: true,
            lanServerEnabled = prefs[Keys.LAN_SERVER_ENABLED] ?: true,
            lanServerPort = prefs[Keys.LAN_SERVER_PORT] ?: 8787,
            lanPublicPreview = prefs[Keys.LAN_PUBLIC_PREVIEW] ?: true,
            relayUrl = prefs[Keys.RELAY_URL].orEmpty(),
            seededWelcome = prefs[Keys.SEEDED_WELCOME] ?: false,
        )
    }

    suspend fun ensureInitialized(): NodeConfig {
        val current = configFlow.first()
        if (current.nodeId.isNotBlank() && current.channelKeyBase64.isNotBlank()) {
            return current
        }
        val fp = if (current.fingerprint.isBlank()) CryptoEngine.generateNodeIdentityFingerprint() else current.fingerprint
        val nodeId = if (current.nodeId.isBlank()) "node_${fp.take(8).lowercase()}" else current.nodeId
        val key = if (current.channelKeyBase64.isBlank()) CryptoEngine.generateChannelKeyBase64() else current.channelKeyBase64
        context.oxyzDataStore.edit { prefs ->
            prefs[Keys.NODE_ID] = nodeId
            prefs[Keys.FINGERPRINT] = fp
            prefs[Keys.CHANNEL_KEY] = key
            if (prefs[Keys.DISPLAY_NAME] == null) prefs[Keys.DISPLAY_NAME] = "Node ${fp.take(4)}"
            if (prefs[Keys.HANDLE] == null) prefs[Keys.HANDLE] = "@${nodeId}.local"
        }
        return configFlow.first()
    }

    suspend fun updateIdentity(displayName: String, handle: String) {
        val cleanName = displayName.trim().ifBlank { "Pulse Node" }
        val cleanHandle = handle.trim().let { if (it.startsWith("@")) it else "@$it" }
        context.oxyzDataStore.edit { prefs ->
            prefs[Keys.DISPLAY_NAME] = cleanName
            prefs[Keys.HANDLE] = cleanHandle
        }
    }

    suspend fun updateSpeedLimit(kbps: Int) {
        context.oxyzDataStore.edit { prefs -> prefs[Keys.SPEED_LIMIT_KBPS] = kbps.coerceIn(0, 4096) }
    }

    suspend fun updateWifiOnly(enabled: Boolean) {
        context.oxyzDataStore.edit { prefs -> prefs[Keys.WIFI_ONLY_SYNC] = enabled }
    }

    suspend fun updateAutoSync(enabled: Boolean) {
        context.oxyzDataStore.edit { prefs -> prefs[Keys.AUTO_SYNC_ENABLED] = enabled }
    }

    suspend fun updateLanServerEnabled(enabled: Boolean) {
        context.oxyzDataStore.edit { prefs -> prefs[Keys.LAN_SERVER_ENABLED] = enabled }
    }

    suspend fun updateLanPublicPreview(enabled: Boolean) {
        context.oxyzDataStore.edit { prefs -> prefs[Keys.LAN_PUBLIC_PREVIEW] = enabled }
    }

    suspend fun updateRelayUrl(url: String) {
        context.oxyzDataStore.edit { prefs -> prefs[Keys.RELAY_URL] = url.trim() }
    }

    suspend fun updateChannelKey(newKeyBase64: String) {
        context.oxyzDataStore.edit { prefs -> prefs[Keys.CHANNEL_KEY] = newKeyBase64.trim() }
    }

    suspend fun markWelcomeSeeded() {
        context.oxyzDataStore.edit { prefs -> prefs[Keys.SEEDED_WELCOME] = true }
    }
}
