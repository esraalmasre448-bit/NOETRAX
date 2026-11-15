package com.noetrax.app

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

object NoetraxAiClient {
    private const val PREFS = "noetrax_ai_settings"
    private const val KEY_ALIAS = "noetrax_ai_password_aes_v1"

    fun endpoint(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("worker_url", "").orEmpty()

    fun saveEndpoint(context: Context, workerUrl: String) {
        val normalized = workerUrl.trim().trimEnd('/')
        require(normalized.startsWith("https://")) { "يجب أن يبدأ رابط الخادم بـ https://" }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("worker_url", normalized).apply()
    }

    fun hasSavedPassword(context: Context): Boolean =
        !context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("owner_password", null).isNullOrBlank()

    fun saveSettings(context: Context, workerUrl: String, ownerPassword: String) {
        val normalized = workerUrl.trim().trimEnd('/')
        require(normalized.startsWith("https://")) { "يجب أن يبدأ رابط الخادم بـ https://" }
        require(ownerPassword.length >= 20) { "كلمة مرور الخادم يجب أن تكون 20 محرفاً على الأقل" }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key())
        val encrypted = cipher.doFinal(ownerPassword.toByteArray(Charsets.UTF_8))
        val packed = Base64.encodeToString(cipher.iv, Base64.NO_WRAP) + ":" + Base64.encodeToString(encrypted, Base64.NO_WRAP)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString("worker_url", normalized).putString("owner_password", packed).apply()
    }

    private fun ownerPassword(context: Context): String {
        val packed = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("owner_password", null)
            ?: error("أدخل كلمة مرور الخادم أولاً")
        val parts = packed.split(":", limit = 2)
        require(parts.size == 2) { "إعداد كلمة المرور غير صالح" }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, Base64.decode(parts[0], Base64.NO_WRAP)))
        return String(cipher.doFinal(Base64.decode(parts[1], Base64.NO_WRAP)), Charsets.UTF_8)
    }

    private fun key(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(KeyGenParameterSpec.Builder(KEY_ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setRandomizedEncryptionRequired(true).build())
        return generator.generateKey()
    }

    suspend fun ask(context: Context, message: String): String = withContext(Dispatchers.IO) {
        val base = endpoint(context)
        require(base.startsWith("https://")) { "احفظ رابط خادم NOETRAX أولاً" }
        val connection = (URL("$base/chat").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"; connectTimeout = 15000; readTimeout = 45000; doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("x-noetrax-owner-password", ownerPassword(context))
        }
        try {
            connection.outputStream.use { it.write(JSONObject().put("message", message).toString().toByteArray(Charsets.UTF_8)) }
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val response = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            val json = JSONObject(response.ifBlank { "{}" })
            if (status !in 200..299) error(json.optString("error").ifBlank { "تعذر الاتصال بالخادم ($status)" })
            json.optString("answer").takeIf { it.isNotBlank() } ?: error("لم يصل رد من المساعد")
        } finally { connection.disconnect() }
    }

    suspend fun testConnection(context: Context): String = withContext(Dispatchers.IO) {
        val base = endpoint(context)
        require(base.startsWith("https://")) { "احفظ رابط خادم NOETRAX أولاً" }
        val connection = (URL("$base/health").openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"; connectTimeout = 10000; readTimeout = 10000
        }
        try {
            if (connection.responseCode !in 200..299) error("الخادم غير متاح (${connection.responseCode})")
            "الخادم متصل"
        } finally { connection.disconnect() }
    }
}
