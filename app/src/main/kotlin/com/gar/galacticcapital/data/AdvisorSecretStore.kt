package com.gar.galacticcapital.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import java.security.MessageDigest
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** Credentials are scoped to a slot and endpoint and stored independently of its snapshot. */
class AdvisorSecretStore(context: Context) {
    private val preferences = context.getSharedPreferences("advisor_secrets", Context.MODE_PRIVATE)

    private fun preferenceName(slotId: String, endpoint: String): String =
        Base64.encodeToString(MessageDigest.getInstance("SHA-256").digest("$slotId\u0000$endpoint".toByteArray()), Base64.NO_WRAP)

    fun write(slotId: String, endpoint: String, secret: String) {
        val name = preferenceName(slotId, endpoint)
        val editor = preferences.edit()
        if (secret.isBlank()) {
            check(editor.remove(name).commit())
            return
        }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key())
        cipher.updateAAD(name.toByteArray())
        val encoded = Base64.encodeToString(cipher.iv + cipher.doFinal(secret.toByteArray()), Base64.NO_WRAP)
        check(editor.putString(name, encoded).commit())
    }

    fun read(slotId: String, endpoint: String): String {
        val name = preferenceName(slotId, endpoint)
        val encoded = preferences.getString(name, null) ?: return ""
        val bytes = Base64.decode(encoded, Base64.NO_WRAP)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, bytes.copyOfRange(0, 12)))
        cipher.updateAAD(name.toByteArray())
        return cipher.doFinal(bytes, 12, bytes.size - 12).toString(Charsets.UTF_8)
    }

    private fun key(): SecretKey {
        val alias = "galactic_capital_advisor"
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        return store.getKey(alias, null) as? SecretKey ?: KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore"
        ).apply {
            init(KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .build())
        }.generateKey()
    }
}
