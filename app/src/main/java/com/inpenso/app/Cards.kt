package com.inpenso.app

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.compose.ui.graphics.Color
import java.security.KeyStore
import java.util.UUID
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

enum class CardNetwork(val raw: String, val label: String) {
    VISA("visa", "Visa"),
    MASTERCARD("mastercard", "Mastercard"),
    RUPAY("rupay", "RuPay");

    companion object {
        fun from(raw: String?): CardNetwork = values().firstOrNull { it.raw == raw } ?: VISA
    }
}

/** Look of a bank's card (colors only - no trademarked logos are bundled). */
data class BankStyle(
    val id: String,
    val name: String,
    val shortName: String,
    val monogram: String,
    val start: Color,
    val end: Color,
    val accent: Color
)

val bankStyles: List<BankStyle> = listOf(
    BankStyle("hdfc", "HDFC Bank", "HDFC Bank", "H", Color(0xFF0A2E66), Color(0xFF1F63B8), Color(0xFFE31E24)),
    BankStyle("sbi", "State Bank of India", "SBI", "S", Color(0xFF1B4F9C), Color(0xFF3DA5E0), Color(0xFFFFFFFF)),
    BankStyle("union", "Union Bank of India", "Union Bank", "U", Color(0xFFD0112B), Color(0xFF7D0A1F), Color(0xFF1E4FA3)),
    BankStyle("icici", "ICICI Bank", "ICICI Bank", "I", Color(0xFFF58220), Color(0xFFB02A30), Color(0xFFFFFFFF)),
    BankStyle("axis", "Axis Bank", "Axis Bank", "A", Color(0xFF9A1B4F), Color(0xFF4F0B2C), Color(0xFFFFFFFF)),
    BankStyle("other", "Other Bank", "My Bank", "B", Color(0xFFA64DDB), Color(0xFF6A1FB0), Color(0xFFFFD764))
)

fun bankStyleFor(id: String): BankStyle = bankStyles.firstOrNull { it.id == id } ?: bankStyles.last()

data class BankCard(
    val id: String = UUID.randomUUID().toString(),
    val bankId: String,
    val holder: String,
    val number: String,      // digits only
    val expiry: String,      // "MM/YY"
    val network: String,
    val balance: Double?,
    val addedMillis: Long = System.currentTimeMillis()
) {
    val last4: String get() = number.takeLast(4)
    val groupedNumber: String get() = groupCardNumber(number)
}

fun groupCardNumber(digits: String): String = digits.chunked(4).joinToString(" ")

/**
 * Card data is encrypted with an AES-256-GCM key that lives in the Android Keystore
 * (the key never leaves the secure hardware / system keystore).
 */
object CardCrypto {
    private const val ALIAS = "inpenso_cards_key"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"

    private fun key(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore")
        ks.load(null)
        val existing = ks.getKey(ALIAS, null)
        if (existing is SecretKey) return existing
        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        gen.init(
            KeyGenParameterSpec.Builder(
                ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return gen.generateKey()
    }

    fun encrypt(plain: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key())
        val iv = cipher.iv
        val cipherText = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(iv + cipherText, Base64.NO_WRAP)
    }

    fun decrypt(encoded: String): String? {
        return try {
            val all = Base64.decode(encoded, Base64.NO_WRAP)
            val iv = all.copyOfRange(0, 12)
            val cipherText = all.copyOfRange(12, all.size)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, iv))
            String(cipher.doFinal(cipherText), Charsets.UTF_8)
        } catch (e: Exception) {
            null
        }
    }
}
