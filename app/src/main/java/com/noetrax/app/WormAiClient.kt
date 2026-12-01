package com.noetrax.app

import android.content.Context
import android.net.Uri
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

data class WormAgentReport(val agent: String, val result: String? = null, val error: String? = null)
data class WormReply(
    val answer: String,
    val delegatedTo: List<String> = emptyList(),
    val fileName: String? = null,
    val analysisStatus: String? = null,
    val agentReports: List<WormAgentReport> = emptyList(),
    val sha256: String? = null,
    val status: String? = null,
    val synthesisError: String? = null
)

object WormAiClient {
    private const val PREFS = "worm_gpt_private_settings"
    private const val KEY_ALIAS = "worm_gpt_owner_password_v1"
    private const val MAX_FILE_BYTES = 20 * 1024 * 1024
    private const val DEFAULT_ENDPOINT = "https://worm-gpt-gateway.esraalmasre448.workers.dev"

    fun endpoint(context: Context): String = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("endpoint", null)?.takeIf { it.isNotBlank() } ?: DEFAULT_ENDPOINT
    fun isConfigured(context: Context): Boolean = endpoint(context).startsWith("https://") &&
        !context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("password", null).isNullOrBlank()

    fun saveSettings(context: Context, endpoint: String, password: String) {
        val normalized = endpoint.trim().trimEnd('/')
        require(normalized.startsWith("https://")) { "رابط الخادم يجب أن يبدأ بـ https://" }
        require(password.length >= 32) { "كلمة المرور يجب أن تكون عشوائية وطولها 32 محرفاً على الأقل" }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key())
        val encrypted = cipher.doFinal(password.toByteArray(Charsets.UTF_8))
        val packed = Base64.encodeToString(cipher.iv, Base64.NO_WRAP) + ":" + Base64.encodeToString(encrypted, Base64.NO_WRAP)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("endpoint", normalized).putString("password", packed).apply()
    }

    private fun password(context: Context): String {
        val packed = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("password", null) ?: error("أدخل بيانات اتصال ورم جيبتي أولاً")
        val parts = packed.split(":", limit = 2)
        require(parts.size == 2) { "بيانات الدخول المحفوظة غير صالحة" }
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

    suspend fun ask(context: Context, message: String, preferredAgents: List<String> = emptyList()): WormReply = withContext(Dispatchers.IO) {
        require(message.isNotBlank()) { "اكتب أمراً أولاً" }
        val roles = org.json.JSONArray()
        preferredAgents.distinct().take(3).forEach { roles.put(it) }
        val response = request(context, "/chat", "application/json; charset=utf-8") { out ->
            out.write(JSONObject().put("message", message).put("agents", roles).toString().toByteArray(Charsets.UTF_8))
        }
        WormReply(
            response.optString("answer").ifBlank { "لم يصل رد من ورم جيبتي" },
            response.optJSONArray("delegatedTo")?.let { a -> (0 until a.length()).map { a.optString(it) } }.orEmpty(),
            agentReports = response.optJSONArray("agentResults")?.let { a ->
                (0 until a.length()).mapNotNull { index ->
                    a.optJSONObject(index)?.let { item ->
                        WormAgentReport(
                            agent = item.optString("agent"),
                            result = item.optString("result").takeIf { it.isNotBlank() },
                            error = item.optString("error").takeIf { it.isNotBlank() }
                        )
                    }
                }
            }.orEmpty(),
            status = response.optString("status").takeIf { it.isNotBlank() },
            synthesisError = response.optString("synthesisError").takeIf { it.isNotBlank() }
        )
    }

    suspend fun analyzeFile(context: Context, uri: Uri, prompt: String): WormReply = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val name = queryDisplayName(context, uri) ?: "uploaded-file"
        val mime = resolver.getType(uri) ?: "application/octet-stream"
        val bytes = resolver.openInputStream(uri)?.use { input ->
            val output = java.io.ByteArrayOutputStream()
            val buffer = ByteArray(64 * 1024)
            var total = 0
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                total += count
                require(total <= MAX_FILE_BYTES) { "حجم الملف أكبر من 20 ميغابايت في هذا الإصدار" }
                output.write(buffer, 0, count)
            }
            output.toByteArray()
        } ?: error("تعذر قراءة الملف من الهاتف")
        require(bytes.isNotEmpty()) { "الملف فارغ" }
        val boundary = "WormBoundary" + System.currentTimeMillis().toString()
        val response = request(context, "/analyze", "multipart/form-data; boundary=$boundary") { out ->
            fun part(value: String) = out.write(value.toByteArray(Charsets.UTF_8))
            part("--$boundary\r\n")
            part("Content-Disposition: form-data; name=\"message\"\r\n\r\n")
            part(prompt.ifBlank { "حلّل هذا الملف بالتفصيل واذكر حدود التحليل." } + "\r\n")
            part("--$boundary\r\n")
            part("Content-Disposition: form-data; name=\"file\"; filename=\"${name.replace("\"", "_")}\"\r\n")
            part("Content-Type: $mime\r\n\r\n")
            out.write(bytes)
            part("\r\n--$boundary--\r\n")
        }
        WormReply(
            response.optString("answer").ifBlank { "لم يصل تحليل للملف" },
            response.optJSONArray("delegatedTo")?.let { a -> (0 until a.length()).map { a.optString(it) } }.orEmpty(),
            response.optString("fileName").takeIf { it.isNotBlank() },
            response.optString("analysisStatus").takeIf { it.isNotBlank() },
            sha256 = response.optString("sha256").takeIf { it.isNotBlank() }
        )
    }

    suspend fun testConnection(context: Context): String = withContext(Dispatchers.IO) {
        val base = endpoint(context)
        require(base.startsWith("https://")) { "احفظ رابط الخادم أولاً" }
        val connection = (URL("$base/health").openConnection() as HttpURLConnection).apply { connectTimeout = 10000; readTimeout = 10000 }
        try {
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (status !in 200..299) error("الخادم غير متاح ($status)")
            val health = JSONObject(body.ifBlank { "{}" })
            require(health.optBoolean("ok", false)) { "وصلنا إلى العنوان، لكن فحص صحة خدمة WORM GPT لم ينجح" }
            require(health.optString("service").isNotBlank()) { "استجابة الخادم لا تتضمن هوية الخدمة" }
            if (!health.optBoolean("modelConfigured", false)) error("الخادم يعمل لكن مفتاح نموذج الذكاء غير مضبوط")
            val modelTest = request(context, "/test", "application/json; charset=utf-8") { out ->
                out.write(JSONObject().put("challenge", "WORM_CONNECTION_TEST").toString().toByteArray(Charsets.UTF_8))
            }
            require(modelTest.optBoolean("ok", false) && modelTest.optBoolean("modelResponded", false)) {
                modelTest.optString("error").ifBlank { "الخادم متصل لكن نموذج الذكاء لم يجتز اختبار الاستجابة الفعلية" }
            }
            "الخادم ونموذج الذكاء استجابا فعلياً"
        } finally { connection.disconnect() }
    }

    private suspend fun request(context: Context, path: String, contentType: String, writeBody: (java.io.OutputStream) -> Unit): JSONObject = withContext(Dispatchers.IO) {
        val base = endpoint(context)
        require(base.startsWith("https://")) { "احفظ رابط خادم ورم جيبتي أولاً" }
        val connection = (URL("$base$path").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"; connectTimeout = 20000; readTimeout = 120000; doOutput = true
            setRequestProperty("Content-Type", contentType)
            setRequestProperty("x-worm-owner-password", password(context))
            setChunkedStreamingMode(64 * 1024)
        }
        try {
            connection.outputStream.use(writeBody)
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            val payload = JSONObject(text.ifBlank { "{}" })
            if (status !in 200..299) error(payload.optString("error").ifBlank { "فشل الطلب ($status)" })
            payload
        } finally { connection.disconnect() }
    }

    private fun queryDisplayName(context: Context, uri: Uri): String? = try {
        context.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }
    } catch (_: Exception) { null }
}
