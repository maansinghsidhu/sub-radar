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

enum class VaultErrorReason {
    EMPTY_PASSWORD,
    WRONG_PASSWORD_OR_TAMPERED,
    TOO_LARGE,
    CORRUPT_FILE,
}

class VaultDecryptionException(
    message: String,
    cause: Throwable? = null,
    val reason: VaultErrorReason = VaultErrorReason.CORRUPT_FILE,
) : Exception(message, cause)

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
    private const val MIN_ITERATIONS = 1_000
    private const val MAX_ITERATIONS = 1_000_000
    private const val MIN_SALT_BYTES = 8
    private const val MAX_SALT_BYTES = 64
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
        require(iterations in MIN_ITERATIONS..MAX_ITERATIONS) {
            "Vault iterations must be between $MIN_ITERATIONS and $MAX_ITERATIONS."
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
            throw VaultDecryptionException("Password cannot be empty.", reason = VaultErrorReason.EMPTY_PASSWORD)
        }
        return runCatching {
            val key = deriveAesKey(password, decoded.salt, decoded.iterations)
            val cipher = Cipher.getInstance(CIPHER_ALGO)
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, decoded.iv))
            cipher.doFinal(decoded.ciphertext)
        }.getOrElse { err ->
            val (msg, reason) =
                when (err) {
                    is GeneralSecurityException ->
                        "Wrong vault password or tampered backup file." to VaultErrorReason.WRONG_PASSWORD_OR_TAMPERED
                    is OutOfMemoryError ->
                        "Vault file is too large to decrypt." to VaultErrorReason.TOO_LARGE
                    else -> "Invalid or corrupted SubRadar vault file." to VaultErrorReason.CORRUPT_FILE
                }
            throw VaultDecryptionException(msg, err, reason)
        }
    }

    private fun decodePayload(plaintext: ByteArray): SubRadarBackupPayload = runCatching {
        json.decodeFromString<SubRadarBackupPayload>(plaintext.decodeToString())
    }.getOrElse { err ->
        throw VaultDecryptionException(
            "Decrypted vault data could not be parsed.",
            err,
            VaultErrorReason.CORRUPT_FILE,
        )
    }

    @Suppress("TooGenericExceptionCaught")
    private fun parseEnvelopeBytes(encryptedVaultJson: String): DecodedEnvelopeBytes = try {
        val envelope = json.decodeFromString<SubRadarEncryptedVault>(encryptedVaultJson)
        require(envelope.version == 1) { "Unsupported vault version: ${envelope.version}" }
        require(envelope.kdf == KEY_DERIVATION_ALGO) { "Unsupported vault KDF: ${envelope.kdf}" }
        require(envelope.iterations in MIN_ITERATIONS..MAX_ITERATIONS) {
            "Invalid KDF iteration count: ${envelope.iterations}"
        }
        val decoder = Base64.getDecoder()
        val salt = decoder.decode(envelope.saltBase64)
        val iv = decoder.decode(envelope.ivBase64)
        val ciphertext = decoder.decode(envelope.ciphertextBase64)
        require(salt.size in MIN_SALT_BYTES..MAX_SALT_BYTES) { "Invalid salt length: ${salt.size}" }
        require(iv.size == IV_BYTES) { "Invalid IV length: ${iv.size}" }
        require(ciphertext.isNotEmpty()) { "Empty vault ciphertext." }
        DecodedEnvelopeBytes(
            iterations = envelope.iterations,
            salt = salt,
            iv = iv,
            ciphertext = ciphertext,
        )
    } catch (err: IllegalArgumentException) {
        throw VaultDecryptionException("Invalid or corrupted SubRadar vault file.", err, VaultErrorReason.CORRUPT_FILE)
    } catch (err: OutOfMemoryError) {
        throw VaultDecryptionException("Vault file is too large to decrypt.", err, VaultErrorReason.TOO_LARGE)
    } catch (err: Exception) {
        throw VaultDecryptionException("Invalid or corrupted SubRadar vault file.", err, VaultErrorReason.CORRUPT_FILE)
    }

    private fun deriveAesKey(password: String, salt: ByteArray, iterations: Int): SecretKeySpec {
        val factory = SecretKeyFactory.getInstance(KEY_DERIVATION_ALGO)
        val spec = PBEKeySpec(password.toCharArray(), salt, iterations, KEY_BITS)
        val keyBytes = factory.generateSecret(spec).encoded
        spec.clearPassword()
        return SecretKeySpec(keyBytes, "AES")
    }
}
