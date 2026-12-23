package com.aethryon.launcher.domain

import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/** Password-based AES-256-GCM for backups. Format: MAGIC | salt(16) | iv(12) | ciphertext+tag. */
object Crypto {
    private val MAGIC = "AETHBK1".toByteArray()
    private const val ITER = 120_000

    fun isEncrypted(b: ByteArray) = b.size > MAGIC.size + 28 && b.copyOfRange(0, MAGIC.size).contentEquals(MAGIC)

    fun encrypt(plain: ByteArray, password: CharArray): ByteArray {
        val rnd = SecureRandom()
        val salt = ByteArray(16).also { rnd.nextBytes(it) }
        val iv = ByteArray(12).also { rnd.nextBytes(it) }
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.ENCRYPT_MODE, key(password, salt), GCMParameterSpec(128, iv))
        return MAGIC + salt + iv + c.doFinal(plain)
    }

    /** Returns null for a wrong password or damaged data. */
    fun decrypt(data: ByteArray, password: CharArray): ByteArray? = try {
        if (!isEncrypted(data)) null else {
            val o = MAGIC.size
            val salt = data.copyOfRange(o, o + 16)
            val iv = data.copyOfRange(o + 16, o + 28)
            val c = Cipher.getInstance("AES/GCM/NoPadding")
            c.init(Cipher.DECRYPT_MODE, key(password, salt), GCMParameterSpec(128, iv))
            c.doFinal(data, o + 28, data.size - o - 28)
        }
    } catch (e: Exception) { null }

    private fun key(password: CharArray, salt: ByteArray): SecretKeySpec {
        val spec = PBEKeySpec(password, salt, ITER, 256)
        val f = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        return SecretKeySpec(f.generateSecret(spec).encoded, "AES")
    }
}
