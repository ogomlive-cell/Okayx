package com.example.crypto

import android.util.Base64
import java.io.File
import java.security.KeyPairGenerator
import java.security.MessageDigest
import java.security.SecureRandom
import java.security.spec.ECGenParameterSpec
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

data class EncryptedEnvelope(
    val ciphertextBase64: String,
    val ivBase64: String,
)

/**
 * Real AES-256-GCM end-to-end encryption & SHA-256 content addressing (CID)
 * for offline posts, videos, and peer-to-peer hotspot mesh distribution.
 */
object CryptoEngine {

    private const val AES_TRANSFORMATION = "AES/GCM/NoPadding"
    private const val GCM_TAG_LENGTH_BITS = 128
    private const val GCM_IV_LENGTH_BYTES = 12
    private const val KEY_LENGTH_BYTES = 32
    private val secureRandom = SecureRandom()

    fun generateChannelKeyBase64(): String {
        val bytes = ByteArray(KEY_LENGTH_BYTES)
        secureRandom.nextBytes(bytes)
        return Base64.encodeToString(bytes, Base64.NO_WRAP)
    }

    fun isValidChannelKey(base64Key: String): Boolean {
        return runCatching {
            val decoded = Base64.decode(base64Key.trim(), Base64.DEFAULT)
            decoded.size == KEY_LENGTH_BYTES
        }.getOrDefault(false)
    }

    fun generateNodeIdentityFingerprint(): String {
        return runCatching {
            val kpg = KeyPairGenerator.getInstance("EC")
            kpg.initialize(ECGenParameterSpec("secp256r1"), secureRandom)
            val keyPair = kpg.generateKeyPair()
            sha256Hex(keyPair.public.encoded).take(32).uppercase()
        }.getOrElse {
            val fallback = ByteArray(16)
            secureRandom.nextBytes(fallback)
            fallback.joinToString("") { "%02X".format(it) }
        }
    }

    fun keyFingerprint(keyBase64: String): String {
        return runCatching {
            val decoded = Base64.decode(keyBase64.trim(), Base64.DEFAULT)
            sha256Hex(decoded).take(12).uppercase().chunked(4).joinToString(":")
        }.getOrDefault("INVALID")
    }

    fun encryptText(plaintext: String, keyBase64: String): EncryptedEnvelope {
        val keyBytes = Base64.decode(keyBase64.trim(), Base64.DEFAULT)
        val secretKey = SecretKeySpec(keyBytes, "AES")
        val iv = ByteArray(GCM_IV_LENGTH_BYTES).also { secureRandom.nextBytes(it) }
        val cipher = Cipher.getInstance(AES_TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv))
        val ciphertext = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
        return EncryptedEnvelope(
            ciphertextBase64 = Base64.encodeToString(ciphertext, Base64.NO_WRAP),
            ivBase64 = Base64.encodeToString(iv, Base64.NO_WRAP),
        )
    }

    fun decryptText(ciphertextBase64: String, ivBase64: String, keyBase64: String): String? {
        return runCatching {
            val keyBytes = Base64.decode(keyBase64.trim(), Base64.DEFAULT)
            val secretKey = SecretKeySpec(keyBytes, "AES")
            val iv = Base64.decode(ivBase64, Base64.NO_WRAP)
            val ciphertext = Base64.decode(ciphertextBase64, Base64.NO_WRAP)
            val cipher = Cipher.getInstance(AES_TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv))
            String(cipher.doFinal(ciphertext), Charsets.UTF_8)
        }.getOrNull()
    }

    /**
     * Encrypts a local media file into an `.oxyz` cipher blob (12-byte IV prefix + AES-256-GCM body).
     */
    fun encryptFileToBlob(source: File, destination: File, keyBase64: String): Boolean {
        return runCatching {
            val keyBytes = Base64.decode(keyBase64.trim(), Base64.DEFAULT)
            val secretKey = SecretKeySpec(keyBytes, "AES")
            val iv = ByteArray(GCM_IV_LENGTH_BYTES).also { secureRandom.nextBytes(it) }
            val cipher = Cipher.getInstance(AES_TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv))
            source.inputStream().use { input ->
                destination.outputStream().use { output ->
                    output.write(iv)
                    val buffer = ByteArray(32 * 1024)
                    var read: Int
                    while (input.read(buffer).also { read = it } != -1) {
                        val encryptedChunk = cipher.update(buffer, 0, read)
                        if (encryptedChunk != null && encryptedChunk.isNotEmpty()) {
                            output.write(encryptedChunk)
                        }
                    }
                    val finalChunk = cipher.doFinal()
                    if (finalChunk != null && finalChunk.isNotEmpty()) {
                        output.write(finalChunk)
                    }
                }
            }
            true
        }.getOrDefault(false)
    }

    fun computeCid(authorId: String, timestamp: Long, contentBytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256")
        digest.update(authorId.toByteArray(Charsets.UTF_8))
        digest.update(timestamp.toString().toByteArray(Charsets.UTF_8))
        digest.update(contentBytes)
        return "oxz_" + digest.digest().joinToString("") { "%02x".format(it) }.take(24)
    }

    fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }
}
