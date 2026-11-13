package com.noetrax.app

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.security.KeyStore
import java.util.Date
import java.util.UUID
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private const val OP_PREFS = "noetrax_secure_operations"
private const val OP_DATA = "encrypted_operations"
private const val OP_KEY_ALIAS = "noetrax_operations_aes_v1"

data class LocalOperation(
    val id: String,
    val title: String,
    val details: String,
    val status: String,
    val createdAt: Long,
    val reviewedAt: Long
)

/**
 * Encrypted local request queue. Approval here records a local decision only;
 * it never sends messages, moves money, or changes a remote account.
 */
object LocalOperationStore {
    private val _revision = MutableStateFlow(0L)
    val revision: StateFlow<Long> get() = _revision

    private fun encryptionKey(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (keyStore.getKey(OP_KEY_ALIAS, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(
            KeyGenParameterSpec.Builder(
                OP_KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build()
        )
        return generator.generateKey()
    }

    @Synchronized
    fun read(context: Context): List<LocalOperation> {
        val packed = context.getSharedPreferences(OP_PREFS, Context.MODE_PRIVATE)
            .getString(OP_DATA, null) ?: return emptyList()
        return try {
            val parts = packed.split(":", limit = 2)
            require(parts.size == 2)
            val iv = Base64.decode(parts[0], Base64.NO_WRAP)
            val encrypted = Base64.decode(parts[1], Base64.NO_WRAP)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, encryptionKey(), GCMParameterSpec(128, iv))
            val array = JSONArray(String(cipher.doFinal(encrypted), Charsets.UTF_8))
            buildList {
                for (index in 0 until array.length()) {
                    val item = array.optJSONObject(index) ?: continue
                    add(
                        LocalOperation(
                            id = item.optString("id"),
                            title = item.optString("title"),
                            details = item.optString("details"),
                            status = item.optString("status", "PENDING"),
                            createdAt = item.optLong("createdAt"),
                            reviewedAt = item.optLong("reviewedAt")
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    @Synchronized
    fun create(context: Context, title: String, details: String): Boolean {
        val cleanTitle = title.trim().take(90)
        val cleanDetails = details.trim().take(700)
        if (cleanTitle.isBlank()) return false
        val updated = read(context).toMutableList()
        updated.add(
            LocalOperation(
                id = UUID.randomUUID().toString(),
                title = cleanTitle,
                details = cleanDetails,
                status = "PENDING",
                createdAt = System.currentTimeMillis(),
                reviewedAt = 0L
            )
        )
        save(context, updated.takeLast(200))
        return true
    }

    @Synchronized
    fun decide(context: Context, id: String, approve: Boolean): Boolean {
        val current = read(context).toMutableList()
        val index = current.indexOfFirst { it.id == id && it.status == "PENDING" }
        if (index < 0) return false
        current[index] = current[index].copy(
            status = if (approve) "APPROVED_LOCAL" else "REJECTED",
            reviewedAt = System.currentTimeMillis()
        )
        save(context, current)
        return true
    }

    @Synchronized
    private fun save(context: Context, operations: List<LocalOperation>) {
        val array = JSONArray()
        operations.forEach { operation ->
            array.put(
                JSONObject()
                    .put("id", operation.id)
                    .put("title", operation.title)
                    .put("details", operation.details)
                    .put("status", operation.status)
                    .put("createdAt", operation.createdAt)
                    .put("reviewedAt", operation.reviewedAt)
            )
        }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, encryptionKey())
        val encrypted = cipher.doFinal(array.toString().toByteArray(Charsets.UTF_8))
        val packed = Base64.encodeToString(cipher.iv, Base64.NO_WRAP) + ":" +
            Base64.encodeToString(encrypted, Base64.NO_WRAP)
        context.getSharedPreferences(OP_PREFS, Context.MODE_PRIVATE)
            .edit().putString(OP_DATA, packed).apply()
        _revision.value = _revision.value + 1L
    }
}

@Composable
fun PendingOperationsScreen(permissionVersion: Int, emergencyStopped: Boolean, onBack: () -> Unit) {
    val context = LocalContext.current
    val revision by LocalOperationStore.revision.collectAsState()
    val operations = remember(revision) { LocalOperationStore.read(context).reversed() }
    var title by remember { mutableStateOf("") }
    var details by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    val pendingCount = operations.count { it.status == "PENDING" }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("العمليات المعلّقة", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            OutlinedButton(onClick = onBack) { Text("رجوع") }
        }
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF10131B)),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(Modifier.fillMaxWidth().padding(15.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("قائمة مراجعة محلية مشفّرة", color = Color(0xFFE4BE70), fontWeight = FontWeight.Bold)
                Text(
                    "أنشئ طلباً محلياً ثم وافق عليه أو ارفضه. الموافقة تحفظ قرارك داخل الهاتف فقط ولا تنفّذ أي إجراء على صحتي أو واتساب أو شام كاش.",
                    color = Color(0xFF9AA4B5), fontSize = 12.sp, lineHeight = 18.sp
                )
                Text("طلبات بانتظار المراجعة: $pendingCount", color = Color.White, fontWeight = FontWeight.SemiBold)
            }
        }
        OutlinedTextField(
            value = title,
            onValueChange = { title = it.take(90); error = null },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("عنوان الطلب") },
            singleLine = true,
            enabled = !emergencyStopped
        )
        OutlinedTextField(
            value = details,
            onValueChange = { details = it.take(700) },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("التفاصيل (اختياري)") },
            minLines = 2,
            enabled = !emergencyStopped
        )
        error?.let { Text(it, color = Color(0xFFE51B32), fontSize = 12.sp) }
        Button(
            onClick = {
                if (title.isBlank()) {
                    error = "اكتب عنوان الطلب أولاً."
                } else if (LocalOperationStore.create(context, title, details)) {
                    title = ""
                    details = ""
                    error = null
                } else {
                    error = "تعذّر حفظ الطلب محلياً."
                }
            },
            enabled = !emergencyStopped && title.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE51B32))
        ) {
            Text("إضافة إلى قائمة المراجعة")
        }
        if (emergencyStopped) {
            Text("التوقف الطارئ مفعّل: تم تعطيل إضافة الطلبات واعتمادها حتى استئناف النظام.", color = Color(0xFFE4BE70), fontSize = 12.sp)
        }
        Spacer(Modifier.height(2.dp))
        Text("سجل الطلبات", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
        if (operations.isEmpty()) {
            Text("لا توجد طلبات محفوظة بعد.", color = Color(0xFF9AA4B5), fontSize = 12.sp)
        }
        operations.forEach { operation ->
            val (statusLabel, statusColor) = when (operation.status) {
                "APPROVED_LOCAL" -> "موافق عليه محلياً" to Color(0xFF59D6A2)
                "REJECTED" -> "مرفوض" to Color(0xFFE51B32)
                else -> "بانتظار المراجعة" to Color(0xFFE4BE70)
            }
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF10131B)),
                shape = RoundedCornerShape(15.dp)
            ) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text(operation.title, color = Color.White, fontWeight = FontWeight.Bold)
                    if (operation.details.isNotBlank()) {
                        Text(operation.details, color = Color(0xFF9AA4B5), fontSize = 12.sp, lineHeight = 18.sp)
                    }
                    Text(statusLabel, color = statusColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "أُنشئ: " + java.text.DateFormat.getDateTimeInstance().format(Date(operation.createdAt)) +
                            if (operation.reviewedAt > 0L) " • تمت المراجعة: " + java.text.DateFormat.getDateTimeInstance().format(Date(operation.reviewedAt)) else "",
                        color = Color(0xFF7F899A), fontSize = 10.sp
                    )
                    if (operation.status == "PENDING") {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { LocalOperationStore.decide(context, operation.id, true) },
                                enabled = !emergencyStopped,
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF236C52))
                            ) { Text("موافقة محلية") }
                            OutlinedButton(
                                onClick = { LocalOperationStore.decide(context, operation.id, false) },
                                enabled = !emergencyStopped,
                                modifier = Modifier.weight(1f)
                            ) { Text("رفض") }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}
