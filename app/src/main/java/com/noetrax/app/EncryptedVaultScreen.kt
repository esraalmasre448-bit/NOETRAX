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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONObject
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import java.util.UUID
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private val VaultPanel = Color(0xFF10131B)
private val VaultGold = Color(0xFFE4BE70)
private val VaultMuted = Color(0xFF9AA4B5)
private val VaultRed = Color(0xFFE51B32)
private val VaultGreen = Color(0xFF59D6A2)

private data class VaultEntry(val id: String, val label: String, val secret: String)

private class EncryptedVaultStore(context: Context) {
    private val prefs = context.getSharedPreferences("noetrax_encrypted_vault_v1", Context.MODE_PRIVATE)

    fun readAll(): List<VaultEntry> = prefs.all.keys
        .filter { it.startsWith("entry_") }
        .sorted()
        .map { key ->
            val id = key.removePrefix("entry_")
            val encoded = prefs.getString(key, null) ?: error("سجل خزنة تالف")
            val json = JSONObject(decrypt(encoded))
            VaultEntry(id, json.getString("label"), json.getString("secret"))
        }

    fun save(label: String, secret: String) {
        require(label.isNotBlank()) { "أدخل اسماً للسجل." }
        require(secret.isNotBlank()) { "أدخل القيمة السرية." }
        val id = UUID.randomUUID().toString()
        val payload = JSONObject().put("label", label.trim()).put("secret", secret).toString()
        val encrypted = encrypt(payload)
        check(prefs.edit().putString("entry_" + id, encrypted).commit()) {
            "تعذّر حفظ السجل المشفّر على الجهاز."
        }
    }

    fun delete(id: String) {
        check(prefs.edit().remove("entry_" + id).commit()) { "تعذّر حذف السجل." }
    }

    private fun secretKey(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val alias = "raneematronix_local_vault_aes_gcm_v1"
        (keyStore.getKey(alias, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(
            KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .setKeySize(256)
                .build()
        )
        return generator.generateKey()
    }

    private fun encrypt(plainText: String): String {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, secretKey())
        val encrypted = cipher.doFinal(plainText.toByteArray(StandardCharsets.UTF_8))
        return Base64.encodeToString(cipher.iv + encrypted, Base64.NO_WRAP)
    }

    private fun decrypt(encoded: String): String {
        val combined = Base64.decode(encoded, Base64.NO_WRAP)
        require(combined.size > 12) { "بيانات السجل المشفّر غير صالحة." }
        val iv = combined.copyOfRange(0, 12)
        val ciphertext = combined.copyOfRange(12, combined.size)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, secretKey(), GCMParameterSpec(128, iv))
        return String(cipher.doFinal(ciphertext), StandardCharsets.UTF_8)
    }
}

@Composable
fun EncryptedVaultScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val store = remember { EncryptedVaultStore(context.applicationContext) }
    val entries = remember { mutableStateListOf<VaultEntry>() }
    val revealed = remember { mutableStateListOf<String>() }
    var label by remember { mutableStateOf("") }
    var secret by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("الأسرار تُشفّر محلياً باستخدام AES-256-GCM ومفتاح محفوظ داخل Android Keystore.") }
    var isError by remember { mutableStateOf(false) }

    fun refresh() {
        try {
            entries.clear()
            entries.addAll(store.readAll())
            status = "تم تحميل " + entries.size + " سجل مشفّر من هذا الجهاز."
            isError = false
        } catch (error: Exception) {
            status = "تعذّر فتح الخزنة: " + (error.message ?: "خطأ تشفير أو مفتاح غير متاح")
            isError = true
        }
    }

    LaunchedEffect(Unit) { refresh() }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(onClick = onBack) { Text("رجوع") }
            Spacer(Modifier.weight(1f))
            Text("الخزنة المشفّرة", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Bold)
            Icon(Icons.Default.Lock, contentDescription = null, tint = VaultGold)
        }

        Card(colors = CardDefaults.cardColors(containerColor = VaultPanel), shape = RoundedCornerShape(18.dp)) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("تخزين محلي محمي", color = VaultGold, fontWeight = FontWeight.Bold)
                Text(
                    "كل سجل يُشفّر قبل حفظه. المفتاح غير قابل للتصدير من Android Keystore. لا تُرفع محتويات الخزنة إلى Firebase أو WORM GPT، ولا تُزامن تلقائياً بين الأجهزة.",
                    color = VaultMuted, fontSize = 12.sp, lineHeight = 19.sp
                )
                OutlinedTextField(
                    value = label, onValueChange = { label = it },
                    modifier = Modifier.fillMaxWidth(), label = { Text("اسم السجل (مثلاً: مفتاح API)") }, singleLine = true
                )
                OutlinedTextField(
                    value = secret, onValueChange = { secret = it },
                    modifier = Modifier.fillMaxWidth(), label = { Text("القيمة السرية") },
                    visualTransformation = PasswordVisualTransformation()
                )
                Button(
                    onClick = {
                        try {
                            store.save(label, secret)
                            label = ""
                            secret = ""
                            refresh()
                            status = "تم حفظ السجل مشفّراً على هذا الجهاز."
                            isError = false
                        } catch (error: Exception) {
                            status = error.message ?: "تعذّر حفظ السجل."
                            isError = true
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Icon(Icons.Default.Lock, contentDescription = null); Text("  حفظ مشفّر") }
                Text(status, color = if (isError) VaultRed else VaultGreen, fontSize = 11.sp, lineHeight = 17.sp)
            }
        }

        Text("السجلات المحفوظة: " + entries.size, color = Color.White, fontWeight = FontWeight.Bold)
        if (entries.isEmpty()) Text("الخزنة فارغة. أضف أول سجل سري أعلاه.", color = VaultMuted, fontSize = 12.sp)
        entries.forEach { entry ->
            Card(colors = CardDefaults.cardColors(containerColor = VaultPanel), shape = RoundedCornerShape(15.dp)) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(entry.label, color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        IconButton(onClick = {
                            if (entry.id in revealed) revealed.remove(entry.id) else revealed.add(entry.id)
                        }) {
                            Icon(
                                if (entry.id in revealed) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = "إظهار أو إخفاء القيمة", tint = VaultGold
                            )
                        }
                        IconButton(onClick = {
                            try {
                                store.delete(entry.id)
                                revealed.remove(entry.id)
                                refresh()
                            } catch (error: Exception) {
                                status = error.message ?: "تعذّر حذف السجل."
                                isError = true
                            }
                        }) { Icon(Icons.Default.DeleteOutline, contentDescription = "حذف السجل", tint = VaultRed) }
                    }
                    Text(
                        if (entry.id in revealed) entry.secret else "••••••••••••",
                        color = if (entry.id in revealed) VaultGold else VaultMuted, fontSize = 13.sp
                    )
                }
            }
        }
        Text(
            "تنبيه: حذف السجل يزيل نسخته المحلية المشفّرة. إعادة ضبط التطبيق أو مسح بياناته قد يؤدي إلى فقدان مفتاح التشفير والسجلات. احتفظ بنسخة آمنة خارج التطبيق إذا كانت هذه الأسرار لا يمكن تعويضها.",
            color = VaultMuted, fontSize = 10.sp, lineHeight = 16.sp
        )
    }
}
