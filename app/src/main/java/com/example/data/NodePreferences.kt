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
    val username: String = "oxyz",
    val instanceTag: String = "my-node.local",
    val bio: String = "Running a sovereign zero-server mesh node.",
    val avatarPreset: String = "NODE_SPHERE",
    val avatarLocalPath: String = "",
    val glowColorHex: String = "#00F0FF",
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
    val hasCompletedOnboarding: Boolean = false,
    val soundFxEnabled: Boolean = true,
    val reduceAnimations: Boolean = false,
) {
    val fullFederatedHandle: String
        get() {
            val cleanUser = username.trim().removePrefix("@").ifBlank { "node" }
            val cleanInstance = instanceTag.trim().removePrefix("@").ifBlank { "my-node.local" }
            return "@$cleanUser@$cleanInstance"
        }
}

class NodePreferences(private val context: Context) {

    private object Keys {
        val NODE_ID = stringPreferencesKey("node_id")
        val DISPLAY_NAME = stringPreferencesKey("display_name")
        val HANDLE = stringPreferencesKey("handle")
        val USERNAME = stringPreferencesKey("username")
        val INSTANCE_TAG = stringPreferencesKey("instance_tag")
        val BIO = stringPreferencesKey("bio")
        val AVATAR_PRESET = stringPreferencesKey("avatar_preset")
        val AVATAR_LOCAL_PATH = stringPreferencesKey("avatar_local_path")
        val GLOW_COLOR_HEX = stringPreferencesKey("glow_color_hex")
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
        val HAS_COMPLETED_ONBOARDING = booleanPreferencesKey("has_completed_onboarding")
        val SOUND_FX_ENABLED = booleanPreferencesKey("sound_fx_enabled")
        val REDUCE_ANIMATIONS = booleanPreferencesKey("reduce_animations")
    }

    val configFlow: Flow<NodeConfig> = context.oxyzDataStore.data.map { prefs ->
        val rawHandle = prefs[Keys.HANDLE] ?: "@oxyz.local"
        val fallbackUser = rawHandle.removePrefix("@").substringBefore("@").substringBefore(".").ifBlank { "oxyz" }
        NodeConfig(
            nodeId = prefs[Keys.NODE_ID].orEmpty(),
            displayName = prefs[Keys.DISPLAY_NAME] ?: "Pulse Node",
            handle = rawHandle,
            username = prefs[Keys.USERNAME] ?: fallbackUser,
            instanceTag = prefs[Keys.INSTANCE_TAG] ?: "my-node.local",
            bio = prefs[Keys.BIO] ?: "Running a sovereign zero-server mesh node.",
            avatarPreset = prefs[Keys.AVATAR_PRESET] ?: "NODE_SPHERE",
            avatarLocalPath = prefs[Keys.AVATAR_LOCAL_PATH].orEmpty(),
            glowColorHex = prefs[Keys.GLOW_COLOR_HEX] ?: "#00F0FF",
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
            hasCompletedOnboarding = prefs[Keys.HAS_COMPLETED_ONBOARDING] ?: false,
            soundFxEnabled = prefs[Keys.SOUND_FX_ENABLED] ?: true,
            reduceAnimations = prefs[Keys.REDUCE_ANIMATIONS] ?: false,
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
            if (prefs[Keys.USERNAME] == null) prefs[Keys.USERNAME] = nodeId
            if (prefs[Keys.INSTANCE_TAG] == null) prefs[Keys.INSTANCE_TAG] = "my-node.local"
            if (prefs[Keys.HANDLE] == null) prefs[Keys.HANDLE] = "@${nodeId}@my-node.local"
        }
        return configFlow.first()
    }

    suspend fun updateIdentity(displayName: String, handle: String) {
        val cleanName = displayName.trim().ifBlank { "Pulse Node" }
        val cleanHandle = handle.trim().let { if (it.startsWith("@")) it else "@$it" }
        val user = cleanHandle.removePrefix("@").substringBefore("@").ifBlank { "node" }
        val inst = if (cleanHandle.removePrefix("@").contains("@")) {
            cleanHandle.removePrefix("@").substringAfter("@").ifBlank { "my-node.local" }
        } else {
            "my-node.local"
        }
        context.oxyzDataStore.edit { prefs ->
            prefs[Keys.DISPLAY_NAME] = cleanName
            prefs[Keys.HANDLE] = cleanHandle
            prefs[Keys.USERNAME] = user
            prefs[Keys.INSTANCE_TAG] = inst
        }
    }

    suspend fun saveFullProfile(
        displayName: String,
        username: String,
        instanceTag: String,
        bio: String,
        avatarPreset: String,
        avatarLocalPath: String,
        glowColorHex: String,
    ) {
        val cleanName = displayName.trim().ifBlank { "Pulse Node" }
        val cleanUser = username.trim().removePrefix("@").replace(Regex("[^a-zA-Z0-9._-]"), "").lowercase().ifBlank { "node" }
        val cleanInst = instanceTag.trim().removePrefix("@").replace(Regex("[^a-zA-Z0-9.-]"), "").lowercase().ifBlank { "my-node.local" }
        val cleanBio = bio.trim().ifBlank { "Running a sovereign zero-server mesh node." }
        val federated = "@$cleanUser@$cleanInst"
        context.oxyzDataStore.edit { prefs ->
            prefs[Keys.DISPLAY_NAME] = cleanName
            prefs[Keys.USERNAME] = cleanUser
            prefs[Keys.INSTANCE_TAG] = cleanInst
            prefs[Keys.HANDLE] = federated
            prefs[Keys.BIO] = cleanBio
            prefs[Keys.AVATAR_PRESET] = avatarPreset
            prefs[Keys.AVATAR_LOCAL_PATH] = avatarLocalPath
            prefs[Keys.GLOW_COLOR_HEX] = glowColorHex
            prefs[Keys.HAS_COMPLETED_ONBOARDING] = true
        }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.oxyzDataStore.edit { prefs -> prefs[Keys.HAS_COMPLETED_ONBOARDING] = completed }
    }

    suspend fun updateSoundFxEnabled(enabled: Boolean) {
        context.oxyzDataStore.edit { prefs -> prefs[Keys.SOUND_FX_ENABLED] = enabled }
    }

    suspend fun updateReduceAnimations(enabled: Boolean) {
        context.oxyzDataStore.edit { prefs -> prefs[Keys.REDUCE_ANIMATIONS] = enabled }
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
