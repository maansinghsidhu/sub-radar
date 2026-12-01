package io.appfactory.subradar.domain.engine

import io.appfactory.subradar.domain.model.SubRadarBackupPayload
import io.appfactory.subradar.domain.model.SubRadarEncryptedVault
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.security.GeneralSecurityException
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

class VaultDecryptionException(message: String, cause: Throwable? = null) : Exception(message, cause)

private data class DecodedEnvelopeBytes(
    val iterations: Int,
    val salt: ByteArray,
    val iv: ByteArray,
    val ciphertext: ByteArray,
)

/**
 * AES-256-GCM + PBKDF2WithHmacSHA256 local encrypted vault encoder/decoder.
 * Works identically on Android (API 26+) and pure JVM tests with zero external dependencies.
 */
object VaultCryptoEngine {
    private const val KEY_DERIVATION_ALGO = "PBKDF2WithHmacSHA256"
    private const val CIPHER_ALGO = "AES/GCM/NoPadding"
    private const val SALT_BYTES = 16
    private const val IV_BYTES = 12
    private const val KEY_BITS = 256
    private const val GCM_TAG_BITS = 128
    private const val DEFAULT_ITERATIONS = 120_000
    private const val MIN_PASSWORD_LENGTH = 6

    private val json =
        Json {
            prettyPrint = false
            ignoreUnknownKeys = true
            encodeDefaults = true
        }

    fun encrypt(payload: SubRadarBackupPayload, password: String, iterations: Int = DEFAULT_ITERATIONS): String {
        require(password.length >= MIN_PASSWORD_LENGTH) {
            "Vault password must be at least $MIN_PASSWORD_LENGTH characters."
        }
        val random = SecureRandom()
        val salt = ByteArray(SALT_BYTES).also { random.nextBytes(it) }
        val iv = ByteArray(IV_BYTES).also { random.nextBytes(it) }
        val key = deriveAesKey(password, salt, iterations)

        val plaintextBytes = json.encodeToString(payload).encodeToByteArray()
        val cipher = Cipher.getInstance(CIPHER_ALGO)
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        val ciphertext = cipher.doFinal(plaintextBytes)

        val encoder = Base64.getEncoder()
        val envelope =
            SubRadarEncryptedVault(
                version = 1,
                kdf = KEY_DERIVATION_ALGO,
                iterations = iterations,
                saltBase64 = encoder.encodeToString(salt),
                ivBase64 = encoder.encodeToString(iv),
                ciphertextBase64 = encoder.encodeToString(ciphertext),
            )
        return json.encodeToString(envelope)
    }

    fun decrypt(encryptedVaultJson: String, password: String): SubRadarBackupPayload {
        val decoded = parseEnvelopeBytes(encryptedVaultJson)
        val plaintext = decryptBytes(decoded, password)
        return decodePayload(plaintext)
    }

    private fun decryptBytes(decoded: DecodedEnvelopeBytes, password: String): ByteArray {
        if (password.isBlank()) {
            throw VaultDecryptionException("Password cannot be empty.")
        }
        val key = deriveAesKey(password, decoded.salt, decoded.iterations)
        return try {
            val cipher = Cipher.getInstance(CIPHER_ALGO)
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, decoded.iv))
            cipher.doFinal(decoded.ciphertext)
        } catch (err: GeneralSecurityException) {
            throw VaultDecryptionException("Wrong vault password or tampered backup file.", err)
        }
    }

    private fun decodePayload(plaintext: ByteArray): SubRadarBackupPayload = runCatching {
        json.decodeFromString<SubRadarBackupPayload>(plaintext.decodeToString())
    }.getOrElse { err ->
        throw VaultDecryptionException("Decrypted vault data could not be parsed.", err)
    }

    private fun parseEnvelopeBytes(encryptedVaultJson: String): DecodedEnvelopeBytes = runCatching {
        val envelope = json.decodeFromString<SubRadarEncryptedVault>(encryptedVaultJson)
        val decoder = Base64.getDecoder()
        DecodedEnvelopeBytes(
            iterations = envelope.iterations,
            salt = decoder.decode(envelope.saltBase64),
            iv = decoder.decode(envelope.ivBase64),
            ciphertext = decoder.decode(envelope.ciphertextBase64),
        )
    }.getOrElse { err ->
        throw VaultDecryptionException("Invalid or corrupted SubRadar vault file.", err)
    }

    private fun deriveAesKey(password: String, salt: ByteArray, iterations: Int): SecretKeySpec {
        val factory = SecretKeyFactory.getInstance(KEY_DERIVATION_ALGO)
        val spec = PBEKeySpec(password.toCharArray(), salt, iterations, KEY_BITS)
        val keyBytes = factory.generateSecret(spec).encoded
        spec.clearPassword()
        return SecretKeySpec(keyBytes, "AES")
    }
}
