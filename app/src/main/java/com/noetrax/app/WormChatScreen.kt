package com.noetrax.app

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.suspendCancellableCoroutine
import com.google.android.gms.tasks.Task
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import java.security.MessageDigest

private val WormViolet = Color(0xFFB56CFF)
private val WormGold = Color(0xFFE4BE70)
private val WormPanel = Color(0xFF10131B)
private val WormMuted = Color(0xFF9AA4B5)

@Composable
fun WormChatScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var endpoint by remember { mutableStateOf(WormAiClient.endpoint(context)) }
    var password by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf(if (WormAiClient.isConfigured(context)) "إعداد الاتصال محفوظ محلياً" else "الخادم يحتاج إعداداً أولياً") }
    var response by remember { mutableStateOf("أنا ورم جيبتي. لا تنتظر مني مجاملة؛ أعطني مهمة تستحق التنفيذ.") }
    var delegated by remember { mutableStateOf(emptyList<String>()) }
    var agentReports by remember { mutableStateOf(emptyList<WormAgentReport>()) }
    var fileHash by remember { mutableStateOf("") }
    var selectedFile by remember { mutableStateOf<Uri?>(null) }
    var selectedName by remember { mutableStateOf("") }
    var apkReport by remember { mutableStateOf("") }
    var filePrompt by remember { mutableStateOf("افحص الملف واشرح محتواه ومخاطره وما يمكن فعله به.") }
    val database = remember { NoetraxDatabase() }
    var conversationId by remember { mutableStateOf<String?>(null) }
    var historyStatus by remember { mutableStateOf("سجل المحادثة السحابي جاهز") }
    var artifactStorageStatus by remember { mutableStateOf("الملفات لا تُحفظ سحابياً إلا عند اختيارك ذلك") }

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        // Never show a previous APK's report after the user selects a different file.
        apkReport = ""
        selectedFile = uri
        selectedName = uri?.let { wormDisplayName(context, it) }.orEmpty()
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("رجوع", color = WormGold) }
            Spacer(Modifier.weight(1f))
            Text("WORM GPT", color = WormViolet, fontSize = 21.sp, fontWeight = FontWeight.Black)
        }
        Card(colors = CardDefaults.cardColors(containerColor = WormPanel), shape = RoundedCornerShape(22.dp)) {
            Column(
                Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(Color(0xFF27132F), Color(0xFF15111D), Color(0xFF301019)))).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("😈 ورم جيبتي", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Black)
                Text("القائد الأعلى • يوزّع المهام على العقول المتخصصة ويراجع نتائجها", color = WormViolet, fontSize = 12.sp)
                Text("شخصية جريئة، ناقدة، ومباشرة. لا يدّعي تنفيذ شيء قبل تأكيده.", color = WormMuted, fontSize = 11.sp)
                Text("تنبيه خصوصية: رسائلك وملفاتك تُرسل إلى Google Gemini عبر الخادم. لا تستخدم المفتاح المجاني مع معلومات حساسة.", color = WormGold, fontSize = 10.sp, lineHeight = 16.sp)
            }
        }
        Card(colors = CardDefaults.cardColors(containerColor = WormPanel), shape = RoundedCornerShape(18.dp)) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text("اتصال المحرك الخاص", color = WormGold, fontWeight = FontWeight.Bold)
                OutlinedTextField(value = endpoint, onValueChange = { endpoint = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Worker HTTPS URL") }, singleLine = true)
                OutlinedTextField(value = password, onValueChange = { password = it }, modifier = Modifier.fillMaxWidth(), label = { Text("كلمة مرور الخادم السرية") }, visualTransformation = PasswordVisualTransformation(), singleLine = true)
                Button(
                    onClick = {
                        try {
                            WormAiClient.saveSettings(context, endpoint, password)
                            password = ""
                            status = "تم حفظ الاتصال مشفّراً على الجهاز"
                        } catch (error: Exception) { status = error.message ?: "تعذر حفظ الإعدادات" }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = endpoint.startsWith("https://") && password.length >= 32
                ) { Text("حفظ الإعدادات") }
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            busy = true
                            status = try { WormAiClient.testConnection(context) } catch (error: Exception) { error.message ?: "فشل الاتصال" }
                            busy = false
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !busy && endpoint.startsWith("https://")
                ) { Text("اختبار الخادم") }
                Text(status, color = if (status.contains("متصل") || status.contains("مشفّراً")) Color(0xFF59D6A2) else WormGold, fontSize = 11.sp)
            }
        }
        Card(colors = CardDefaults.cardColors(containerColor = WormPanel), shape = RoundedCornerShape(18.dp)) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("أوامر القائد", color = WormGold, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = message, onValueChange = { message = it },
                    modifier = Modifier.fillMaxWidth(), label = { Text("اكتب المهمة أو الأمر") },
                    placeholder = { Text("مثلاً: حلّل هذا المشروع ووزّع المهام على DEV وSECURITY...") },
                    minLines = 3, maxLines = 6
                )
                Button(
                    onClick = {
                        scope.launch {
                            busy = true
                            try {
                                val promptText = message.trim()
                                val conversation = conversationId ?: database.createConversation("محادثة ورم جيبتي").awaitResult().id.also { conversationId = it }
                                database.addMessage(conversation, "user", promptText).awaitResult()
                                val result = WormAiClient.ask(context, promptText)
                                database.addMessage(conversation, "assistant", result.answer).awaitResult()
                                historyStatus = "تم حفظ السؤال والرد في سجل المحادثة" 
                                response = result.answer
                                delegated = result.delegatedTo
                                agentReports = result.agentReports
                                fileHash = ""
                                message = ""
                            } catch (error: Exception) { response = error.message ?: "تعذر تنفيذ الطلب" }
                            busy = false
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !busy && message.isNotBlank() && WormAiClient.isConfigured(context)
                ) {
                    if (busy) CircularProgressIndicator(modifier = Modifier.height(18.dp), color = Color.White)
                    else { Icon(Icons.Default.Send, contentDescription = null); Text("  أرسل الأمر إلى ورم جيبتي") }
                }
            }
        }
        Card(colors = CardDefaults.cardColors(containerColor = WormPanel), shape = RoundedCornerShape(18.dp)) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("مختبر الصور والملفات والفيديو", color = WormGold, fontWeight = FontWeight.Bold)
                Text("اختر الملف بنفسك من منتقي Android (حتى 20 MB). سيُرسل إلى Google Gemini عبر الخادم لتحليله؛ لا ترسل كلمات مرور أو بيانات شديدة الحساسية. لا يتم الوصول إلى بقية ملفات الهاتف.", color = WormGold, fontSize = 11.sp, lineHeight = 18.sp)
                OutlinedButton(onClick = { filePicker.launch(arrayOf("*/*")) }, modifier = Modifier.fillMaxWidth(), enabled = !busy) {
                    Icon(Icons.Default.AttachFile, contentDescription = null)
                    Text(if (selectedName.isBlank()) "اختيار صورة / فيديو / ملف / APK" else "الملف: $selectedName")
                }
                OutlinedTextField(value = filePrompt, onValueChange = { filePrompt = it }, modifier = Modifier.fillMaxWidth(), label = { Text("ماذا تريد من ورم أن يفعل بالملف؟") }, minLines = 2)
                Button(
                    onClick = {
                        val uri = selectedFile ?: return@Button
                        scope.launch {
                            busy = true
                            artifactStorageStatus = "جارٍ حفظ نسخة خاصة…"
                            try {
                                val (sizeBytes, sha256) = withContext(Dispatchers.IO) {
                                    wormFingerprint(context, uri)
                                }
                                val mimeType = context.contentResolver.getType(uri) ?: "application/octet-stream"
                                val record = NoetraxArtifactStorage().upload(
                                    uri = uri,
                                    displayName = selectedName.ifBlank { "artifact.bin" },
                                    mimeType = mimeType,
                                    sizeBytes = sizeBytes,
                                    sha256 = sha256
                                ).awaitResult()
                                artifactStorageStatus = "حُفظ الملف بشكل خاص في Firebase Storage وربطت بياناته بقاعدة Firestore • ${record.id}"
                            } catch (error: Exception) {
                                artifactStorageStatus = error.message ?: "تعذر حفظ الملف"
                            }
                            busy = false
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !busy && selectedFile != null
                ) { Text("حفظ نسخة خاصة في قاعدة البيانات") }
                Text(artifactStorageStatus, color = WormMuted, fontSize = 10.sp, lineHeight = 16.sp)
                Button(
                    onClick = {
                        val uri = selectedFile ?: return@Button
                        scope.launch {
                            busy = true
                            try {
                                val result = WormAiClient.analyzeFile(context, uri, filePrompt)
                                response = result.answer
                                delegated = result.delegatedTo
                                agentReports = result.agentReports
                                fileHash = result.sha256.orEmpty()
                                status = result.analysisStatus ?: "اكتمل التحليل"
                                selectedFile = null
                                selectedName = ""
                            } catch (error: Exception) { response = error.message ?: "فشل تحليل الملف" }
                            busy = false
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !busy && selectedFile != null && WormAiClient.isConfigured(context)
                ) { Text("إرسال الملف للتحليل") }
                if (selectedName.endsWith(".apk", ignoreCase = true)) {
                    ListItem(
                        headlineContent = { Text("تحليل APK ساكن محلي", color = WormGold) },
                        supportingContent = { Text("قراءة Manifest والأذونات والأنشطة والخدمات والمستقبلات والمزوّدات دون تثبيت APK أو تشغيله.", color = WormMuted) },
                        leadingContent = { Icon(Icons.Default.Warning, contentDescription = null, tint = WormGold) }
                    )
                    Button(
                        onClick = {
                            val uri = selectedFile ?: return@Button
                            scope.launch {
                                busy = true
                                apkReport = try {
                                    withContext(Dispatchers.IO) { ApkStaticAnalyzer.inspect(context, uri) }
                                } catch (error: Exception) {
                                    "فشل التحليل الساكن: ${error.message ?: "خطأ غير معروف"}"
                                }
                                busy = false
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !busy && selectedFile != null
                    ) { Text("فحص Manifest والأذونات محلياً") }
                    if (apkReport.isNotBlank()) {
                        Text(apkReport, color = Color.White, fontSize = 10.sp, lineHeight = 16.sp)
                    }
                }
            }
        }
        Card(colors = CardDefaults.cardColors(containerColor = WormPanel), shape = RoundedCornerShape(18.dp)) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("تقرير ورم جيبتي", color = WormViolet, fontWeight = FontWeight.Bold)
                if (delegated.isNotEmpty()) Text("العقول المكلّفة: " + delegated.joinToString(" • "), color = WormGold, fontSize = 11.sp)
                if (fileHash.isNotBlank()) Text("SHA-256: $fileHash", color = WormGold, fontSize = 10.sp, lineHeight = 16.sp)
                Text(historyStatus, color = WormGold, fontSize = 10.sp)
                Text(response, color = Color.White, fontSize = 13.sp, lineHeight = 21.sp)
                agentReports.forEach { report ->
                    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1D28)), shape = RoundedCornerShape(12.dp)) {
                        Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(report.agent, color = WormViolet, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            Text(report.result ?: report.error ?: "لم يصل تقرير من هذا العقل", color = WormMuted, fontSize = 11.sp, lineHeight = 18.sp)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(20.dp))
    }
}

private fun wormFingerprint(context: android.content.Context, uri: Uri): Pair<Long, String> {
    val digest = MessageDigest.getInstance("SHA-256")
    var totalBytes = 0L
    val input = context.contentResolver.openInputStream(uri)
        ?: throw IllegalStateException("تعذر فتح الملف المحدد")
    input.use { stream ->
        val buffer = ByteArray(8192)
        while (true) {
            val read = stream.read(buffer)
            if (read < 0) break
            totalBytes += read
            require(totalBytes <= 20L * 1024L * 1024L) { "حجم الملف يتجاوز الحد المسموح 20 MB" }
            digest.update(buffer, 0, read)
        }
    }
    require(totalBytes > 0L) { "الملف فارغ" }
    val hash = digest.digest().joinToString("") { byte ->
        (byte.toInt() and 0xff).toString(16).padStart(2, '0')
    }
    return totalBytes to hash
}

private fun wormDisplayName(context: android.content.Context, uri: Uri): String? = try {
    context.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)
        ?.use { if (it.moveToFirst()) it.getString(0) else null }
} catch (_: Exception) { null }

private suspend fun <T> Task<T>.awaitResult(): T = suspendCancellableCoroutine { continuation ->
    addOnCompleteListener { task ->
        if (task.isSuccessful) {
            @Suppress("UNCHECKED_CAST")
            continuation.resume(task.result as T)
        } else {
            continuation.resumeWithException(task.exception ?: IllegalStateException("فشلت عملية الحفظ في Firestore"))
        }
    }
}
