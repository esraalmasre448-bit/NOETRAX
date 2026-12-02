package com.noetrax.app

import android.content.Context
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.firestore.DocumentSnapshot
import java.security.MessageDigest

private val DataPanel = Color(0xFF10131B)
private val DataGold = Color(0xFFE4BE70)
private val DataMuted = Color(0xFF9AA4B5)
private val DataRed = Color(0xFFE51B32)

@Composable
fun DatabaseWorkspaceScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val database = remember { NoetraxDatabase() }
    val artifactStorage = remember { NoetraxArtifactStorage() }
    val tasks = remember { mutableStateListOf<DocumentSnapshot>() }
    val approvals = remember { mutableStateListOf<DocumentSnapshot>() }
    val projects = remember { mutableStateListOf<DocumentSnapshot>() }
    val artifacts = remember { mutableStateListOf<DocumentSnapshot>() }
    var taskTitle by remember { mutableStateOf("") }
    var taskObjective by remember { mutableStateOf("") }
    var projectName by remember { mutableStateOf("") }
    var projectPlatform by remember { mutableStateOf("Android") }
    var status by remember { mutableStateOf("يتم الاتصال بقاعدة البيانات…") }
    var uploadingArtifact by remember { mutableStateOf(false) }
    var artifactToDelete by remember { mutableStateOf<DocumentSnapshot?>(null) }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null && !uploadingArtifact) {
            uploadingArtifact = true
            status = "جارٍ فحص الملف ورفعه بشكل خاص…"
            Thread {
                try {
                    val resolver = context.contentResolver
                    val displayName = resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                        ?.use { cursor ->
                            if (cursor.moveToFirst()) cursor.getString(0) else null
                        }?.takeIf { it.isNotBlank() } ?: "artifact.bin"
                    val detectedMime = resolver.getType(uri) ?: "application/octet-stream"
                    val mimeType = detectedMime.takeIf {
                        Regex("^(application|audio|font|image|message|model|multipart|text|video)/[A-Za-z0-9.+-]+$").matches(it)
                    } ?: "application/octet-stream"
                    val digest = MessageDigest.getInstance("SHA-256")
                    var totalBytes = 0L
                    resolver.openInputStream(uri)?.use { input ->
                        val buffer = ByteArray(8192)
                        while (true) {
                            val count = input.read(buffer)
                            if (count < 0) break
                            totalBytes += count
                            require(totalBytes <= 20L * 1024L * 1024L) { "حجم الملف يتجاوز الحد المسموح 20 MB" }
                            digest.update(buffer, 0, count)
                        }
                    } ?: error("تعذر قراءة الملف المحدد")
                    require(totalBytes > 0L) { "الملف فارغ" }
                    val sha256 = digest.digest().joinToString("") { "%02x".format(it.toInt() and 0xff) }
                    artifactStorage.upload(uri, displayName, mimeType, totalBytes, sha256)
                        .addOnSuccessListener {
                            uploadingArtifact = false
                            status = "تم رفع الملف وحفظ بياناته بشكل خاص"
                        }
                        .addOnFailureListener { error ->
                            uploadingArtifact = false
                            status = "فشل رفع الملف: ${error.localizedMessage ?: "خطأ غير معروف"}"
                        }
                } catch (error: Exception) {
                    Handler(Looper.getMainLooper()).post {
                        uploadingArtifact = false
                        status = "تعذر تجهيز الملف: ${error.localizedMessage ?: "خطأ غير معروف"}"
                    }
                }
            }.start()
        }
    }

    DisposableEffect(database) {
        val taskListener = database.listenTasks(
            onChange = { tasks.clear(); tasks.addAll(it); status = "اتصال قاعدة البيانات يعمل" },
            onError = { status = "خطأ تحميل المهام: ${it.localizedMessage ?: "غير معروف"}" }
        )
        val approvalListener = database.listenApprovals(
            onChange = { approvals.clear(); approvals.addAll(it) },
            onError = { status = "خطأ تحميل طلبات الموافقة: ${it.localizedMessage ?: "غير معروف"}" }
        )
        val projectListener = database.listenProjects(
            onChange = { projects.clear(); projects.addAll(it) },
            onError = { status = "خطأ تحميل المشاريع: ${it.localizedMessage ?: "غير معروف"}" }
        )
        val artifactListener = database.listenArtifacts(
            onChange = { artifacts.clear(); artifacts.addAll(it) },
            onError = { status = "خطأ تحميل الملفات: ${it.localizedMessage ?: "غير معروف"}" }
        )
        onDispose { taskListener.remove(); approvalListener.remove(); projectListener.remove(); artifactListener.remove() }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("مساحة البيانات", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            OutlinedButton(onClick = onBack) { Text("رجوع") }
        }
        Card(colors = CardDefaults.cardColors(containerColor = DataPanel), shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("حالة Firestore", color = DataGold, fontWeight = FontWeight.Bold)
                Text(status, color = DataMuted, fontSize = 12.sp)
                Text("هذه الشاشة تحفظ وتقرأ المهام والمشاريع لحساب المالك المسجل فقط.", color = DataMuted, fontSize = 11.sp)
            }
        }
        Card(colors = CardDefaults.cardColors(containerColor = DataPanel), shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text("إنشاء مهمة", color = DataGold, fontWeight = FontWeight.Bold)
                OutlinedTextField(taskTitle, { taskTitle = it.take(100) }, Modifier.fillMaxWidth(), label = { Text("عنوان المهمة") }, singleLine = true)
                OutlinedTextField(taskObjective, { taskObjective = it.take(1200) }, Modifier.fillMaxWidth(), label = { Text("وصف المطلوب") }, minLines = 2)
                Button(
                    onClick = {
                        status = "جارٍ حفظ المهمة…"
                        database.createTask(taskTitle.trim(), taskObjective.trim(), "worm-gpt", "1", mapOf("origin" to "database_workspace"), requiresApproval = true)
                            .addOnSuccessListener { taskTitle = ""; taskObjective = ""; status = "تم حفظ المهمة وهي بانتظار موافقتك" }
                            .addOnFailureListener { status = "فشل حفظ المهمة: ${it.localizedMessage ?: "خطأ غير معروف"}" }
                    },
                    enabled = taskTitle.isNotBlank() && taskObjective.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("حفظ المهمة للمراجعة") }
            }
        }
        Text("طلبات الموافقة المعلّقة (${approvals.size})", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
        if (approvals.isEmpty()) Text("لا توجد طلبات تنتظر قرارك.", color = DataMuted, fontSize = 12.sp)
        approvals.forEach { approval ->
            Card(colors = CardDefaults.cardColors(containerColor = DataPanel), shape = RoundedCornerShape(13.dp)) {
                Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text(approval.getString("actionSummary").orEmpty(), color = Color.White, fontWeight = FontWeight.Bold)
                    Text(approval.getString("targetSummary").orEmpty(), color = DataMuted, fontSize = 11.sp)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                status = "جارٍ اعتماد الطلب…"
                                database.decideApproval(approval.id, true)
                                    .addOnSuccessListener { status = "تمت الموافقة، وسينتقل السجل إلى قائمة الانتظار" }
                                    .addOnFailureListener { status = "تعذّرت الموافقة: ${it.localizedMessage ?: "خطأ غير معروف"}" }
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("موافقة") }
                        OutlinedButton(
                            onClick = {
                                status = "جارٍ رفض الطلب…"
                                database.decideApproval(approval.id, false)
                                    .addOnSuccessListener { status = "تم رفض الطلب وإلغاء المهمة المرتبطة" }
                                    .addOnFailureListener { status = "تعذّر الرفض: ${it.localizedMessage ?: "خطأ غير معروف"}" }
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("رفض") }
                    }
                }
            }
        }
        Card(colors = CardDefaults.cardColors(containerColor = DataPanel), shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text("إضافة مشروع", color = DataGold, fontWeight = FontWeight.Bold)
                OutlinedTextField(projectName, { projectName = it.take(100) }, Modifier.fillMaxWidth(), label = { Text("اسم المشروع") }, singleLine = true)
                OutlinedTextField(projectPlatform, { projectPlatform = it.take(40) }, Modifier.fillMaxWidth(), label = { Text("المنصة") }, singleLine = true)
                Button(
                    onClick = {
                        status = "جارٍ حفظ المشروع…"
                        database.saveProject(null, projectName.trim(), projectPlatform.trim(), "ACTIVE")
                            .addOnSuccessListener { projectName = ""; status = "تم حفظ المشروع" }
                            .addOnFailureListener { status = "فشل حفظ المشروع: ${it.localizedMessage ?: "خطأ غير معروف"}" }
                    },
                    enabled = projectName.isNotBlank() && projectPlatform.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("حفظ المشروع") }
            }
        }
        Text("المهام المحفوظة (${tasks.size})", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
        if (tasks.isEmpty()) Text("لا توجد مهام محفوظة.", color = DataMuted, fontSize = 12.sp)
        tasks.forEach { item ->
            Card(colors = CardDefaults.cardColors(containerColor = DataPanel), shape = RoundedCornerShape(13.dp)) {
                Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(item.getString("title").orEmpty(), color = Color.White, fontWeight = FontWeight.Bold)
                    Text(item.getString("objective").orEmpty(), color = DataMuted, fontSize = 11.sp)
                    Text("الحالة: ${item.getString("status").orEmpty()}", color = DataGold, fontSize = 11.sp)
                }
            }
        }
        Text("المشاريع المحفوظة (${projects.size})", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
        if (projects.isEmpty()) Text("لا توجد مشاريع محفوظة.", color = DataMuted, fontSize = 12.sp)
        projects.forEach { item ->
            Card(colors = CardDefaults.cardColors(containerColor = DataPanel), shape = RoundedCornerShape(13.dp)) {
                Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(item.getString("name").orEmpty(), color = Color.White, fontWeight = FontWeight.Bold)
                    Text(item.getString("platform").orEmpty() + " • " + item.getString("status").orEmpty(), color = DataGold, fontSize = 11.sp)
                }
            }
        }
        Text("الملفات الخاصة المحفوظة (${artifacts.size})", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
        Button(
            onClick = { filePicker.launch(arrayOf("*/*")) },
            enabled = !uploadingArtifact,
            modifier = Modifier.fillMaxWidth()
        ) { Text(if (uploadingArtifact) "جارٍ رفع الملف…" else "اختيار ملف ورفعه بأمان") }
        if (artifacts.isEmpty()) Text("لا توجد ملفات مرفوعة بعد.", color = DataMuted, fontSize = 12.sp)
        artifacts.forEach { item ->
            Card(colors = CardDefaults.cardColors(containerColor = DataPanel), shape = RoundedCornerShape(13.dp)) {
                Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(item.getString("name").orEmpty(), color = Color.White, fontWeight = FontWeight.Bold)
                    Text(item.getString("mimeType").orEmpty() + " • " + ((item.getLong("sizeBytes") ?: 0L) / 1024L) + " KB", color = DataGold, fontSize = 11.sp)
                    Text("SHA-256: " + item.getString("sha256").orEmpty(), color = DataMuted, fontSize = 9.sp)
                    OutlinedButton(
                        onClick = { artifactToDelete = item },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("حذف الملف") }
                }
            }
        }
        artifactToDelete?.let { selected ->
            AlertDialog(
                onDismissRequest = { artifactToDelete = null },
                title = { Text("حذف الملف؟") },
                text = { Text("سيُحذف الملف الخاص وبياناته من حسابك. لا يمكن التراجع عن ذلك.") },
                confirmButton = {
                    Button(onClick = {
                        val storagePath = selected.getString("storagePath")
                        if (storagePath.isNullOrBlank()) {
                            status = "تعذر الحذف: مسار الملف غير موجود"
                            artifactToDelete = null
                        } else {
                            status = "جارٍ حذف الملف…"
                            artifactStorage.delete(selected.id, storagePath)
                                .addOnSuccessListener {
                                    status = "تم حذف الملف وبياناته"
                                    artifactToDelete = null
                                }
                                .addOnFailureListener { error ->
                                    status = "فشل حذف الملف: ${error.localizedMessage ?: "خطأ غير معروف"}"
                                    artifactToDelete = null
                                }
                        }
                    }) { Text("تأكيد الحذف") }
                },
                dismissButton = {
                    OutlinedButton(onClick = { artifactToDelete = null }) { Text("إلغاء") }
                }
            )
        }
        Spacer(Modifier.height(18.dp))
    }
}
