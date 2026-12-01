package com.noetrax.app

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
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.ListenerRegistration

private val DbPanel = Color(0xFF10131B)
private val DbGold = Color(0xFFE4BE70)
private val DbMuted = Color(0xFF9AA4B5)
private val DbRed = Color(0xFFE51B32)
private val DbGreen = Color(0xFF59D6A2)

private data class DbRecord(
    val id: String,
    val title: String,
    val detail: String,
    val status: String
)

@Composable
fun DatabaseDashboardScreen(onBack: () -> Unit) {
    val database = remember { NoetraxDatabase() }
    val workspaces = remember { mutableStateListOf<DbRecord>() }
    val tasks = remember { mutableStateListOf<DbRecord>() }
    val projects = remember { mutableStateListOf<DbRecord>() }
    val artifacts = remember { mutableStateListOf<DbRecord>() }
    val connectedSources = remember { mutableStateListOf<String>() }
    var errors by remember { mutableStateOf<Map<String, String>>(emptyMap()) }

    fun acceptSnapshot(source: String, docs: List<DocumentSnapshot>, target: MutableList<DbRecord>) {
        target.clear()
        target.addAll(mapRecords(source, docs))
        if (source !in connectedSources) connectedSources.add(source)
        errors = errors - source
    }

    fun acceptError(source: String, error: Exception) {
        connectedSources.remove(source)
        errors = errors + (source to (error.localizedMessage ?: "تعذّر الاتصال بقاعدة البيانات"))
    }

    DisposableEffect(database) {
        val registrations = mutableListOf<ListenerRegistration>()
        try {
            registrations += database.listenWorkspaces(
                { docs -> acceptSnapshot("مساحات العمل", docs, workspaces) },
                { error -> acceptError("مساحات العمل", error) }
            )
            registrations += database.listenTasks(
                { docs -> acceptSnapshot("المهام", docs, tasks) },
                { error -> acceptError("المهام", error) }
            )
            registrations += database.listenProjects(
                { docs -> acceptSnapshot("المشاريع", docs, projects) },
                { error -> acceptError("المشاريع", error) }
            )
            registrations += database.listenArtifacts(
                { docs -> acceptSnapshot("الملفات", docs, artifacts) },
                { error -> acceptError("الملفات", error) }
            )
        } catch (error: Exception) {
            errors = errors + ("التهيئة" to (error.localizedMessage ?: "تعذّر بدء مراقبة Firestore"))
        }
        onDispose { registrations.forEach { it.remove() } }
    }

    val isConnected = connectedSources.size == 4 && errors.isEmpty()

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) {
                Icon(Icons.Default.ArrowForward, contentDescription = null, tint = DbGold)
                Text(" رجوع", color = DbGold)
            }
            Spacer(Modifier.weight(1f))
            Text("DATABASE AI", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Black)
            Icon(Icons.Default.Storage, contentDescription = null, tint = DbGold)
        }

        Card(colors = CardDefaults.cardColors(containerColor = DbPanel), shape = RoundedCornerShape(18.dp)) {
            Column(Modifier.fillMaxWidth().padding(15.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        if (isConnected) Icons.Default.CloudDone else Icons.Default.ErrorOutline,
                        contentDescription = null,
                        tint = if (isConnected) DbGreen else DbGold
                    )
                    Text(
                        if (isConnected) "اتصال Firestore نشط" else "جارٍ الاتصال أو توجد صلاحيات ناقصة",
                        color = if (isConnected) DbGreen else DbGold,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    "هذه لوحة قراءة مباشرة لبيانات المالك: مساحات العمل والمهام والمشاريع وبيانات الملفات. لا تعرض أسرار الخزنة ولا تعدّل السجلات.",
                    color = DbMuted, fontSize = 11.sp, lineHeight = 17.sp
                )
                Text(
                    "المصادر المتصلة: " + connectedSources.size + " / 4",
                    color = Color.White, fontSize = 11.sp
                )
            }
        }

        errors.forEach { (source, message) ->
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF2A151B)), shape = RoundedCornerShape(12.dp)) {
                Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("تعذّر قراءة " + source, color = DbRed, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    Text(message, color = Color.White, fontSize = 10.sp, lineHeight = 15.sp)
                    if (message.contains("PERMISSION_DENIED", ignoreCase = true)) {
                        Text("تحقق من نشر firestore.rules للمشروع الصحيح ومن تسجيل دخول حساب المالك.", color = DbMuted, fontSize = 10.sp)
                    }
                }
            }
        }

        DbSection("مساحات العمل", workspaces)
        DbSection("المهام", tasks)
        DbSection("المشاريع", projects)
        DbSection("الملفات المحفوظة", artifacts)

        Text(
            "تحديث تلقائي عبر Firestore listeners. هذه الشاشة لا تثبت أن قواعد الأمان منشورة؛ نجاح الاختبارات المحلية وحده لا ينشر القواعد إلى مشروع Firebase.",
            color = DbMuted, fontSize = 10.sp, lineHeight = 16.sp
        )
    }
}

@Composable
private fun DbSection(title: String, records: List<DbRecord>) {
    Card(colors = CardDefaults.cardColors(containerColor = DbPanel), shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.fillMaxWidth().padding(13.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(title, color = DbGold, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Text(records.size.toString(), color = DbMuted, fontSize = 11.sp)
            }
            if (records.isEmpty()) {
                Text("لا توجد سجلات ظاهرة حالياً.", color = DbMuted, fontSize = 10.sp)
            } else {
                records.take(8).forEach { record ->
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(record.title, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        Text(record.detail, color = DbMuted, fontSize = 10.sp)
                        if (record.status.isNotBlank()) Text(record.status, color = DbGreen, fontSize = 10.sp)
                    }
                }
            }
        }
    }
}

private fun mapRecords(source: String, documents: List<DocumentSnapshot>): List<DbRecord> =
    documents.map { doc ->
        when (source) {
            "مساحات العمل" -> DbRecord(
                doc.id,
                doc.getString("name") ?: "مساحة بلا اسم",
                doc.getString("kind") ?: "نوع غير محدد",
                doc.getString("status") ?: ""
            )
            "المهام" -> DbRecord(
                doc.id,
                doc.getString("title") ?: "مهمة بلا عنوان",
                doc.getString("objective") ?: doc.getString("agentId") ?: "",
                doc.getString("status") ?: ""
            )
            "المشاريع" -> DbRecord(
                doc.id,
                doc.getString("name") ?: "مشروع بلا اسم",
                doc.getString("platform") ?: "",
                doc.getString("status") ?: ""
            )
            else -> DbRecord(
                doc.id,
                doc.getString("name") ?: "ملف بلا اسم",
                (doc.getString("mimeType") ?: "نوع غير محدد") + " • " + (doc.getLong("sizeBytes") ?: 0L) + " bytes",
                "محفوظ"
            )
        }
    }
