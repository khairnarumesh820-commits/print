package com.example.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

object PrintSetuCrypto {
    // Matches studio.js LICENSE_SIGNING_SECRET & computeDirectLicenseKey() prefix ("DIRECT|")
    const val DEFAULT_SIGNING_SECRET = "SAGAR_PATANE_CSC_2026_UMESH_7057540433_PRO_LOCK"

    fun sha256HexUpper(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return buildString(digest.size * 2) {
            for (b in digest) {
                append(((b.toInt() ushr 4) and 0xF).toString(16).uppercase(Locale.US))
                append((b.toInt() and 0xF).toString(16).uppercase(Locale.US))
            }
        }
    }

    fun makeDirectKey(expYmd: String, pin: String, customSecret: String = ""): String {
        val cleanPin = pin.trim()
        val mask = "F" // passport + pvc + printExport + aiApi
        val pFlag = if (cleanPin.isNotEmpty()) "1" else "0"
        val secret = customSecret.trim().ifBlank { DEFAULT_SIGNING_SECRET }
        val hash = sha256HexUpper("DIRECT|$expYmd|$mask|$pFlag|$cleanPin|$secret").take(8)
        return "SAGAR-D-$expYmd-$mask$pFlag-$hash"
    }

    fun todayYmd(): String {
        val sdf = SimpleDateFormat("yyyyMMdd", Locale.US)
        return sdf.format(Date())
    }

    fun addDaysYmd(baseYmd: String?, days: Int): String {
        val cal = Calendar.getInstance()
        val s = baseYmd?.takeIf { it.length == 8 && it.all(Char::isDigit) } ?: todayYmd()
        cal.set(
            s.substring(0, 4).toInt(),
            s.substring(4, 6).toInt() - 1,
            s.substring(6, 8).toInt(),
            0, 0, 0
        )
        cal.add(Calendar.DAY_OF_YEAR, days)
        return SimpleDateFormat("yyyyMMdd", Locale.US).format(cal.time)
    }

    fun fmtYmd(ymd: String?): String {
        return if (ymd != null && ymd.length == 8 && ymd.all(Char::isDigit)) {
            "${ymd.substring(6, 8)}/${ymd.substring(4, 6)}/${ymd.substring(0, 4)}"
        } else {
            "--"
        }
    }

    fun nowLabelEnIn(): String {
        return SimpleDateFormat("dd/MM/yyyy, hh:mm:ss a", Locale("en", "IN")).format(Date())
    }

    fun safeKey(key: String): String = key.replace(Regex("[.#$\\[\\]/]"), "_")

    fun normMob(raw: String): String {
        var digits = raw.filter(Char::isDigit)
        if (digits.length == 12 && digits.startsWith("91")) digits = digits.drop(2)
        if (digits.length == 11 && digits.startsWith("0")) digits = digits.drop(1)
        return if (digits.length == 10) digits else ""
    }

    fun formatRupees(amount: Double): String {
        val rounded = Math.round(amount)
        return if (amount % 1.0 == 0.0) "₹$rounded" else String.format(Locale("en", "IN"), "₹%.2f", amount)
    }
}

/**
 * Hardware-backed AES-256-GCM vault using Android Keystore so APP_ADMIN_TOKEN
 * and custom signing secrets are never persisted in plain text.
 */
class KeystoreVault(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    fun putSecret(key: String, value: String) {
        if (value.isBlank()) {
            prefs.edit().remove(key).apply()
            return
        }
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val iv = cipher.iv
        val ciphertext = cipher.doFinal(value.toByteArray(Charsets.UTF_8))
        val encoded = Base64.encodeToString(iv, Base64.NO_WRAP) + ":" +
            Base64.encodeToString(ciphertext, Base64.NO_WRAP)
        prefs.edit().putString(key, encoded).apply()
    }

    fun getSecret(key: String): String {
        val raw = prefs.getString(key, null) ?: return ""
        return runCatching {
            val parts = raw.split(":")
            if (parts.size != 2) return ""
            val iv = Base64.decode(parts[0], Base64.NO_WRAP)
            val ciphertext = Base64.decode(parts[1], Base64.NO_WRAP)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
            String(cipher.doFinal(ciphertext), Charsets.UTF_8)
        }.getOrDefault("")
    }

    fun clearAll() {
        prefs.edit().clear().apply()
    }

    companion object {
        private const val PREFS_NAME = "ps_admin_secure_vault"
        private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
        private const val KEY_ALIAS = "printsetu_admin_aes_key"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"

        const val KEY_ADMIN_TOKEN = "admin_token"
        const val KEY_SIGNING_SECRET = "custom_signing_secret"
    }
}
