package com.example.util

import android.util.Base64
import org.json.JSONObject
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * AES-256-GCM local backup encryption keyed to the user's private Talqent Hash ID.
 * Exports a portable self-contained JSON envelope (.tqb) with zero external dependencies.
 */
object BackupCryptoHelper {

    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val IV_LEN = 12
    private const val TAG_BITS = 128

    private fun deriveKey(hashId: String): SecretKeySpec {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("talqent-backup-v1:${hashId.trim().uppercase()}".toByteArray(StandardCharsets.UTF_8))
        return SecretKeySpec(digest, "AES")
    }

    fun encrypt(plainJson: String, hashId: String): String {
        val iv = ByteArray(IV_LEN).also { SecureRandom().nextBytes(it) }
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, deriveKey(hashId), GCMParameterSpec(TAG_BITS, iv))
        val ciphertext = cipher.doFinal(plainJson.toByteArray(StandardCharsets.UTF_8))
        return JSONObject().apply {
            put("app", "Talqent")
            put("format", "tqb-v1")
            put("createdAtMs", System.currentTimeMillis())
            put("iv", Base64.encodeToString(iv, Base64.NO_WRAP))
            put("payload", Base64.encodeToString(ciphertext, Base64.NO_WRAP))
        }.toString(2)
    }

    fun decrypt(envelopeRaw: String, hashId: String): Result<String> = runCatching {
        val obj = JSONObject(envelopeRaw)
        require(obj.optString("app") == "Talqent" && obj.optString("format") == "tqb-v1") {
            "Unrecognized backup file format."
        }
        val iv = Base64.decode(obj.getString("iv"), Base64.NO_WRAP)
        val payload = Base64.decode(obj.getString("payload"), Base64.NO_WRAP)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, deriveKey(hashId), GCMParameterSpec(TAG_BITS, iv))
        String(cipher.doFinal(payload), StandardCharsets.UTF_8)
    }
}
