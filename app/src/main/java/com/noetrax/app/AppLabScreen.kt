package com.noetrax.app

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private val AppLabPanel = Color(0xFF10131B)
private val AppLabGold = Color(0xFFE4BE70)
private val AppLabMuted = Color(0xFF9AA4B5)
private val AppLabRed = Color(0xFFE51B32)
private val AppLabGreen = Color(0xFF59D6A2)

@Composable
fun AppLabScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val store = remember { LocalProjectStore(File(context.filesDir, "noetrax_projects")) }
    val projects = remember { mutableStateListOf<LocalProject>() }
    var selectedProject by remember { mutableStateOf<LocalProject?>(null) }
    var projectMenu by remember { mutableStateOf(false) }
    var importName by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("اختر مشروعاً لتصديره كأرشيف ZIP أو استورد أرشيف مشروع مصدر.") }
    var isError by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }

    fun refresh() {
        projects.clear()
        projects.addAll(store.listProjects())
        selectedProject = selectedProject?.let { current -> projects.firstOrNull { it.id == current.id } }
            ?: projects.firstOrNull()
    }

    val exportPicker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        val project = selectedProject
        if (uri != null && project != null) {
            scope.launch {
                busy = true
                try {
                    val output = context.contentResolver.openOutputStream(uri) ?: error("تعذّر فتح وجهة التصدير.")
                    withContext(Dispatchers.IO) { store.exportProjectZip(project.id, output) }
                    status = "تم تصدير المشروع " + project.name + " كأرشيف ZIP."
                    isError = false
                } catch (error: Exception) {
                    status = error.message ?: "تعذّر تصدير المشروع."
                    isError = true
                } finally {
                    busy = false
                }
            }
        }
    }

    val importPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                busy = true
                try {
                    val imported = withContext(Dispatchers.IO) {
                        val input = context.contentResolver.openInputStream(uri) ?: error("تعذّر قراءة الأرشيف.")
                        input.use { store.importProjectZip(it, importName) }
                    }
                    refresh()
                    selectedProject = imported
                    status = "تم استيراد المشروع وفحص مسارات الأرشيف وحدود الحجم."
                    isError = false
                } catch (error: Exception) {
                    status = error.message ?: "تعذّر استيراد الأرشيف."
                    isError = true
                } finally {
                    busy = false
                }
            }
        }
    }

    LaunchedEffect(Unit) { refresh() }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) {
                Icon(Icons.Default.ArrowForward, contentDescription = null, tint = AppLabGold)
                Text(" رجوع", color = AppLabGold)
            }
            Spacer(Modifier.weight(1f))
            Text("APP LAB", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Black)
            Icon(Icons.Default.Code, contentDescription = null, tint = AppLabGold)
        }

        Card(colors = CardDefaults.cardColors(containerColor = AppLabPanel), shape = RoundedCornerShape(18.dp)) {
            Column(Modifier.fillMaxWidth().padding(15.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("أرشفة مشاريع المصدر", color = AppLabGold, fontWeight = FontWeight.Bold)
                Text(
                    "صدّر مشروع DEV STUDIO كملف ZIP أو استورد مشروعاً من الهاتف. يتحقق المستورد من مسارات الملفات ويمنع Zip Slip ويضع حدوداً لحجم الأرشيف والملفات.",
                    color = AppLabMuted, fontSize = 12.sp, lineHeight = 19.sp
                )
                Text("المشروع الحالي", color = AppLabMuted, fontSize = 11.sp)
                TextButton(onClick = { projectMenu = true }, enabled = projects.isNotEmpty()) {
                    Text(selectedProject?.name ?: "لا توجد مشاريع", color = AppLabGold)
                }
                DropdownMenu(expanded = projectMenu, onDismissRequest = { projectMenu = false }) {
                    projects.forEach { project ->
                        DropdownMenuItem(
                            text = { Text(project.name + " • " + project.language) },
                            onClick = { selectedProject = project; projectMenu = false }
                        )
                    }
                }
                OutlinedButton(
                    onClick = { selectedProject?.let { exportPicker.launch(it.name.replace(Regex("[^A-Za-z0-9._-]"), "_") + ".zip") } },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !busy && selectedProject != null
                ) { Text("تصدير المشروع إلى ZIP") }
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = AppLabPanel), shape = RoundedCornerShape(18.dp)) {
            Column(Modifier.fillMaxWidth().padding(15.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("استيراد مشروع", color = AppLabGold, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = importName,
                    onValueChange = { importName = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("اسم المشروع المستورد") },
                    singleLine = true
                )
                Button(
                    onClick = { importPicker.launch(arrayOf("application/zip", "application/x-zip-compressed", "*/*")) },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !busy && importName.isNotBlank()
                ) {
                    Icon(Icons.Default.FileOpen, contentDescription = null)
                    Text("  اختيار أرشيف ZIP")
                }
                Text(
                    "الحدود: 25 ميغابايت للأرشيف المضغوط، 20 ميغابايت بعد فك الضغط، 1000 ملف، و1 ميغابايت لكل ملف.",
                    color = AppLabMuted, fontSize = 10.sp, lineHeight = 16.sp
                )
            }
        }

        if (busy) Text("جارٍ معالجة الأرشيف…", color = AppLabGold, fontSize = 12.sp)
        Text(status, color = if (isError) AppLabRed else AppLabGreen, fontSize = 11.sp, lineHeight = 17.sp)
        Text(
            "هذه الوحدة تستورد وتصدّر ملفات المصدر فقط. لا تشغّل الشيفرة ولا تبني APK أو توقّعه.",
            color = AppLabMuted, fontSize = 10.sp, lineHeight = 16.sp
        )
    }
}
