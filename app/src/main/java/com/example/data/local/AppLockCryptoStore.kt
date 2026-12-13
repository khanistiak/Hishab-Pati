package com.example.data.local

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Locale
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec

/**
 * Built-in bilingual security questions used for PIN recovery.
 * Stored references use stable string [id] values; user answers are never stored in plaintext.
 */
enum class AppLockSecurityQuestion(
    val id: String,
    val en: String,
    val bn: String
) {
    CHILDHOOD_NICKNAME(
        id = "childhood_nickname",
        en = "What was your childhood nickname?",
        bn = "ছোটবেলায় আপনার ডাকনাম কী ছিল?"
    ),
    FIRST_SCHOOL(
        id = "first_school",
        en = "What was the name of your first school?",
        bn = "আপনার প্রথম স্কুলের নাম কী ছিল?"
    ),
    FAVORITE_FOOD(
        id = "favorite_food",
        en = "What is your favorite childhood food?",
        bn = "ছোটবেলায় আপনার সবচেয়ে প্রিয় খাবার কী ছিল?"
    ),
    BIRTH_CITY(
        id = "birth_city",
        en = "In which city or town were you born?",
        bn = "আপনি কোন শহর বা এলাকায় জন্মগ্রহণ করেছেন?"
    ),
    FIRST_PET_OR_FAVORITE_ANIMAL(
        id = "favorite_animal",
        en = "What was the name of your first pet or favorite animal?",
        bn = "আপনার প্রথম পোষা প্রাণী বা প্রিয় প্রাণীর নাম কী?"
    ),
    BEST_CHILDHOOD_FRIEND(
        id = "childhood_friend",
        en = "What is the name of your best childhood friend?",
        bn = "ছোটবেলার সবচেয়ে কাছের বন্ধুর নাম কী?"
    );

    fun label(isBangla: Boolean): String = if (isBangla) bn else en

    companion object {
        fun fromId(id: String): AppLockSecurityQuestion? = entries.firstOrNull { it.id == id }
    }
}

/**
 * Hardware/Android Keystore-backed AES-256 GCM credential store for App Lock PINs
 * and Security Question recovery answers.
 *
 * Security design:
 * - Master key lives inside AndroidKeyStore (AES-256, GCM, no padding, randomized IVs).
 * - Every PIN and every individual security question answer gets a unique 128-bit SecureRandom salt.
 * - Credentials are stretched via PBKDF2WithHmacSHA256 (120,000 iterations, 256-bit output).
 * - Derived records are authenticated and encrypted with AES-256 GCM + field-scoped AAD before storage.
 * - Comparisons use constant-time MessageDigest.isEqual with no short-circuiting.
 */
object AppLockCryptoStore {
    private const val PREFS_NAME = "hishab_pati_extended_settings"
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val KEYSTORE_ALIAS = "hishab_pati_app_lock_aes256_gcm_v1"
    private const val AES_GCM_TRANSFORMATION = "AES/GCM/NoPadding"
    private const val GCM_TAG_BITS = 128

    private const val KEY_PIN_ENCRYPTED_V2 = "appLockPinEncryptedV2"
    private const val KEY_SEC_QUESTIONS_ENCRYPTED_V1 = "appLockSecurityQuestionsEncryptedV1"

    // Legacy v1 keys (read-only for transparent auto-migration to AES-256 GCM)
    private const val LEGACY_KEY_PIN_HASH = "appLockPinHash"
    private const val LEGACY_KEY_PIN_SALT = "appLockPinSalt"
    private const val LEGACY_PIN_KDF_ITERATIONS = 10_000

    private const val AAD_PIN_RECORD = "hishab_pati:app_lock:pin:v2"
    private const val AAD_SEC_QUESTIONS_RECORD = "hishab_pati:app_lock:secq:v1"

    private const val KDF_ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val KDF_ITERATIONS = 120_000
    private const val KDF_KEY_BITS = 256
    private const val SALT_BYTES = 16
    const val REQUIRED_QUESTION_COUNT = 2
    const val MIN_ANSWER_LENGTH = 2

    private val secureRandom = SecureRandom()

    private fun getOrCreateMasterKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(KEYSTORE_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEYSTORE_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setRandomizedEncryptionRequired(true)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    private fun encryptAesGcm(plaintext: ByteArray, aad: String): String {
        val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateMasterKey())
        cipher.updateAAD(aad.toByteArray(Charsets.UTF_8))
        val iv = cipher.iv
        val ciphertext = cipher.doFinal(plaintext)
        val ivB64 = Base64.encodeToString(iv, Base64.NO_WRAP)
        val cipherB64 = Base64.encodeToString(ciphertext, Base64.NO_WRAP)
        return "$ivB64:$cipherB64"
    }

    private fun decryptAesGcm(encodedPayload: String, aad: String): ByteArray? {
        val parts = encodedPayload.split(":")
        if (parts.size != 2) return null
        return try {
            val iv = Base64.decode(parts[0], Base64.NO_WRAP)
            val ciphertext = Base64.decode(parts[1], Base64.NO_WRAP)
            val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
            val gcmSpec = GCMParameterSpec(GCM_TAG_BITS, iv)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateMasterKey(), gcmSpec)
            cipher.updateAAD(aad.toByteArray(Charsets.UTF_8))
            cipher.doFinal(ciphertext)
        } catch (_: Exception) {
            null
        }
    }

    private fun deriveSaltedHash(secret: String, salt: ByteArray, iterations: Int = KDF_ITERATIONS): ByteArray {
        val chars = secret.toCharArray()
        val spec = PBEKeySpec(chars, salt, iterations, KDF_KEY_BITS)
        return try {
            val factory = SecretKeyFactory.getInstance(KDF_ALGORITHM)
            factory.generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
            chars.fill('\u0000')
        }
    }

    private fun normalizeAnswer(raw: String): String {
        return raw
            .trim()
            .lowercase(Locale.ROOT)
            .replace(Regex("\\s+"), " ")
    }

    // =========================================================================
    // PIN Management (AES-256 GCM + Per-Record Salt + PBKDF2-HMAC-SHA256)
    // =========================================================================

    fun hasAppLockPin(context: Context): Boolean {
        return try {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val hasV2 = !prefs.getString(KEY_PIN_ENCRYPTED_V2, null).isNullOrBlank()
            if (hasV2) return true
            !prefs.getString(LEGACY_KEY_PIN_HASH, null).isNullOrBlank() &&
                !prefs.getString(LEGACY_KEY_PIN_SALT, null).isNullOrBlank()
        } catch (_: Exception) {
            false
        }
    }

    fun saveAppLockPin(context: Context, pin: String): Boolean {
        if (pin.length != 4 || !pin.all { it in '0'..'9' }) return false
        return try {
            val salt = ByteArray(SALT_BYTES).also { secureRandom.nextBytes(it) }
            val derivedHash = deriveSaltedHash(pin, salt, KDF_ITERATIONS)
            val json = JSONObject().apply {
                put("v", 2)
                put("iter", KDF_ITERATIONS)
                put("salt", Base64.encodeToString(salt, Base64.NO_WRAP))
                put("hash", Base64.encodeToString(derivedHash, Base64.NO_WRAP))
            }.toString()
            val encryptedBlob = encryptAesGcm(json.toByteArray(Charsets.UTF_8), AAD_PIN_RECORD)
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit()
                .putString(KEY_PIN_ENCRYPTED_V2, encryptedBlob)
                .remove(LEGACY_KEY_PIN_HASH)
                .remove(LEGACY_KEY_PIN_SALT)
                .apply()
            true
        } catch (_: Exception) {
            false
        }
    }

    fun verifyAppLockPin(context: Context, pin: String): Boolean {
        if (pin.length != 4 || !pin.all { it in '0'..'9' }) return false
        return try {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val encryptedV2 = prefs.getString(KEY_PIN_ENCRYPTED_V2, null)
            if (!encryptedV2.isNullOrBlank()) {
                val decryptedBytes = decryptAesGcm(encryptedV2, AAD_PIN_RECORD) ?: return false
                val obj = JSONObject(String(decryptedBytes, Charsets.UTF_8))
                val iterations = obj.optInt("iter", KDF_ITERATIONS).coerceAtLeast(10_000)
                val salt = Base64.decode(obj.getString("salt"), Base64.NO_WRAP)
                val expectedHash = Base64.decode(obj.getString("hash"), Base64.NO_WRAP)
                val actualHash = deriveSaltedHash(pin, salt, iterations)
                return MessageDigest.isEqual(expectedHash, actualHash)
            }

            // Transparent migration path for legacy v1 salted PBKDF2 PINs
            val legacySaltB64 = prefs.getString(LEGACY_KEY_PIN_SALT, null) ?: return false
            val legacyHashB64 = prefs.getString(LEGACY_KEY_PIN_HASH, null) ?: return false
            val legacySalt = Base64.decode(legacySaltB64, Base64.NO_WRAP)
            val expectedLegacyHash = Base64.decode(legacyHashB64, Base64.NO_WRAP)
            val actualLegacyHash = deriveSaltedHash(pin, legacySalt, LEGACY_PIN_KDF_ITERATIONS)
            val matched = MessageDigest.isEqual(expectedLegacyHash, actualLegacyHash)
            if (matched) {
                // Upgrade immediately to Android Keystore AES-256 GCM + 120k PBKDF2
                saveAppLockPin(context, pin)
            }
            matched
        } catch (_: Exception) {
            false
        }
    }

    fun clearAppLockPin(context: Context) {
        try {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit()
                .remove(KEY_PIN_ENCRYPTED_V2)
                .remove(LEGACY_KEY_PIN_HASH)
                .remove(LEGACY_KEY_PIN_SALT)
                .apply()
        } catch (_: Exception) {
        }
    }

    // =========================================================================
    // Security Questions Management (AES-256 GCM + Per-Answer Unique Salts)
    // =========================================================================

    fun hasSecurityQuestions(context: Context): Boolean {
        return getSecurityQuestionIds(context).size >= REQUIRED_QUESTION_COUNT
    }

    fun getSecurityQuestionIds(context: Context): List<String> {
        return try {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val encrypted = prefs.getString(KEY_SEC_QUESTIONS_ENCRYPTED_V1, null) ?: return emptyList()
            val decryptedBytes = decryptAesGcm(encrypted, AAD_SEC_QUESTIONS_RECORD) ?: return emptyList()
            val root = JSONObject(String(decryptedBytes, Charsets.UTF_8))
            val arr = root.optJSONArray("questions") ?: return emptyList()
            val ids = mutableListOf<String>()
            for (i in 0 until arr.length()) {
                val qid = arr.optJSONObject(i)?.optString("qid").orEmpty()
                if (qid.isNotBlank() && AppLockSecurityQuestion.fromId(qid) != null) {
                    ids.add(qid)
                }
            }
            ids
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveSecurityQuestions(context: Context, questionAnswerPairs: List<Pair<String, String>>): Boolean {
        val distinctValid = questionAnswerPairs
            .filter { (qid, ans) ->
                AppLockSecurityQuestion.fromId(qid) != null && normalizeAnswer(ans).length >= MIN_ANSWER_LENGTH
            }
            .distinctBy { it.first }
        if (distinctValid.size < REQUIRED_QUESTION_COUNT) return false

        return try {
            val arr = JSONArray()
            distinctValid.take(REQUIRED_QUESTION_COUNT).forEach { (qid, rawAnswer) ->
                val normalized = normalizeAnswer(rawAnswer)
                val salt = ByteArray(SALT_BYTES).also { secureRandom.nextBytes(it) }
                val derivedHash = deriveSaltedHash(normalized, salt, KDF_ITERATIONS)
                arr.put(
                    JSONObject().apply {
                        put("qid", qid)
                        put("iter", KDF_ITERATIONS)
                        put("salt", Base64.encodeToString(salt, Base64.NO_WRAP))
                        put("hash", Base64.encodeToString(derivedHash, Base64.NO_WRAP))
                    }
                )
            }
            val payload = JSONObject().apply {
                put("v", 1)
                put("questions", arr)
            }.toString()
            val encryptedBlob = encryptAesGcm(payload.toByteArray(Charsets.UTF_8), AAD_SEC_QUESTIONS_RECORD)
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit()
                .putString(KEY_SEC_QUESTIONS_ENCRYPTED_V1, encryptedBlob)
                .apply()
            true
        } catch (_: Exception) {
            false
        }
    }

    fun verifySecurityAnswers(context: Context, answersByQuestionId: Map<String, String>): Boolean {
        return try {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val encrypted = prefs.getString(KEY_SEC_QUESTIONS_ENCRYPTED_V1, null) ?: return false
            val decryptedBytes = decryptAesGcm(encrypted, AAD_SEC_QUESTIONS_RECORD) ?: return false
            val root = JSONObject(String(decryptedBytes, Charsets.UTF_8))
            val arr = root.optJSONArray("questions") ?: return false
            if (arr.length() < REQUIRED_QUESTION_COUNT) return false

            // Evaluate every stored question without short-circuiting to prevent partial-match leakage
            var allMatched = true
            for (i in 0 until arr.length()) {
                val item = arr.optJSONObject(i) ?: return false
                val qid = item.optString("qid")
                val iterations = item.optInt("iter", KDF_ITERATIONS).coerceAtLeast(10_000)
                val salt = Base64.decode(item.getString("salt"), Base64.NO_WRAP)
                val expectedHash = Base64.decode(item.getString("hash"), Base64.NO_WRAP)
                val providedNormalized = normalizeAnswer(answersByQuestionId[qid].orEmpty())
                val actualHash = deriveSaltedHash(providedNormalized, salt, iterations)
                val matched = providedNormalized.length >= MIN_ANSWER_LENGTH &&
                    MessageDigest.isEqual(expectedHash, actualHash)
                if (!matched) {
                    allMatched = false
                }
            }
            allMatched
        } catch (_: Exception) {
            false
        }
    }

    fun clearSecurityQuestions(context: Context) {
        try {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit()
                .remove(KEY_SEC_QUESTIONS_ENCRYPTED_V1)
                .apply()
        } catch (_: Exception) {
        }
    }
}
