package com.noetrax.app

import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File

private val DevPanel = Color(0xFF10131B)
private val DevGold = Color(0xFFE4BE70)
private val DevMuted = Color(0xFF9AA4B5)
private val DevRed = Color(0xFFE51B32)
private val DevGreen = Color(0xFF59D6A2)

@Composable
fun DevStudioScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val store = remember { LocalProjectStore(File(context.filesDir, "noetrax_projects")) }
    val projects = remember { mutableStateListOf<LocalProject>() }
    val files = remember { mutableStateListOf<String>() }
    var selectedProject by remember { mutableStateOf<LocalProject?>(null) }
    var selectedFile by remember { mutableStateOf("") }
    var projectName by remember { mutableStateOf("") }
    var language by remember { mutableStateOf("Kotlin") }
    var languageMenu by remember { mutableStateOf(false) }
    var newFileName by remember { mutableStateOf("") }
    var source by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("مشاريعك وملفات المصدر تُحفظ داخل مساحة التطبيق الخاصة على هذا الجهاز.") }
    var isError by remember { mutableStateOf(false) }

    fun reloadProjects() {
        try {
            projects.clear()
            projects.addAll(store.listProjects())
            isError = false
        } catch (error: Exception) {
            status = error.message ?: "تعذّر تحميل المشاريع."
            isError = true
        }
    }

    fun openProject(project: LocalProject) {
        selectedProject = project
        selectedFile = ""
        source = ""
        files.clear()
        try {
            files.addAll(store.listFiles(project.id))
            status = "تم فتح المشروع: " + project.name
            isError = false
        } catch (error: Exception) {
            status = error.message ?: "تعذّر فتح المشروع."
            isError = true
        }
    }

    fun openFile(path: String) {
        val project = selectedProject ?: return
        try {
            source = store.readFile(project.id, path)
            selectedFile = path
            status = "تم فتح الملف: " + path
            isError = false
        } catch (error: Exception) {
            status = error.message ?: "تعذّرت قراءة الملف."
            isError = true
        }
    }

    LaunchedEffect(Unit) { reloadProjects() }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(onClick = onBack) { Text("رجوع") }
            Spacer(Modifier.weight(1f))
            Text("DEV STUDIO", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Black)
            Icon(Icons.Default.Code, contentDescription = null, tint = DevGold)
        }

        Card(colors = CardDefaults.cardColors(containerColor = DevPanel), shape = RoundedCornerShape(18.dp)) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text("مشروع جديد", color = DevGold, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = projectName, onValueChange = { projectName = it },
                    modifier = Modifier.fillMaxWidth(), label = { Text("اسم المشروع") }, singleLine = true
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("لغة البداية: ", color = DevMuted, fontSize = 12.sp)
                    TextButton(onClick = { languageMenu = true }) { Text(language, color = DevGold) }
                    DropdownMenu(expanded = languageMenu, onDismissRequest = { languageMenu = false }) {
                        listOf("Kotlin", "Python", "Java", "JavaScript", "HTML/CSS").forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option) },
                                onClick = { language = option; languageMenu = false }
                            )
                        }
                    }
                }
                Button(
                    onClick = {
                        try {
                            val project = store.createProject(projectName, language)
                            projectName = ""
                            reloadProjects()
                            openProject(project)
                            status = "تم إنشاء المشروع محلياً مع ملف بداية."
                            isError = false
                        } catch (error: Exception) {
                            status = error.message ?: "تعذّر إنشاء المشروع."
                            isError = true
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Icon(Icons.Default.CreateNewFolder, contentDescription = null); Text("  إنشاء مشروع") }
            }
        }

        Text("مشاريعي (" + projects.size + ")", color = Color.White, fontWeight = FontWeight.Bold)
        if (projects.isEmpty()) Text("لا توجد مشاريع بعد. أنشئ مشروعك الأول.", color = DevMuted, fontSize = 12.sp)
        projects.forEach { project ->
            Card(
                modifier = Modifier.fillMaxWidth().clickable { openProject(project) },
                colors = CardDefaults.cardColors(containerColor = if (selectedProject?.id == project.id) Color(0xFF24202A) else DevPanel),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(Modifier.fillMaxWidth().padding(12.dp)) {
                    Text(project.name, color = Color.White, fontWeight = FontWeight.Bold)
                    Text(project.language + " • " + filesLabel(project.createdAt), color = DevMuted, fontSize = 10.sp)
                }
            }
        }

        selectedProject?.let { project ->
            Card(colors = CardDefaults.cardColors(containerColor = DevPanel), shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Text("ملفات " + project.name, color = DevGold, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = newFileName, onValueChange = { newFileName = it },
                        modifier = Modifier.fillMaxWidth(), label = { Text("مسار ملف جديد، مثل src/Feature.kt") }, singleLine = true
                    )
                    OutlinedButton(
                        onClick = {
                            try {
                                store.saveFile(project.id, newFileName, "")
                                val created = newFileName.trim()
                                newFileName = ""
                                files.clear()
                                files.addAll(store.listFiles(project.id))
                                openFile(created)
                                status = "تم إنشاء الملف."
                                isError = false
                            } catch (error: Exception) {
                                status = error.message ?: "تعذّر إنشاء الملف."
                                isError = true
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("إنشاء ملف فارغ") }
                    if (files.isEmpty()) Text("لا توجد ملفات مصدر.", color = DevMuted, fontSize = 11.sp)
                    files.forEach { path ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                path,
                                color = if (path == selectedFile) DevGold else Color.White,
                                modifier = Modifier.weight(1f).clickable { openFile(path) },
                                fontSize = 12.sp
                            )
                            IconButton(onClick = {
                                try {
                                    store.deleteFile(project.id, path)
                                    files.clear()
                                    files.addAll(store.listFiles(project.id))
                                    if (selectedFile == path) {
                                        selectedFile = ""
                                        source = ""
                                    }
                                    status = "تم حذف الملف."
                                    isError = false
                                } catch (error: Exception) {
                                    status = error.message ?: "تعذّر حذف الملف."
                                    isError = true
                                }
                            }) { Icon(Icons.Default.DeleteOutline, contentDescription = "حذف الملف", tint = DevRed) }
                        }
                    }
                }
            }

            if (selectedFile.isNotBlank()) {
                Card(colors = CardDefaults.cardColors(containerColor = DevPanel), shape = RoundedCornerShape(18.dp)) {
                    Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        Text(selectedFile, color = DevGold, fontWeight = FontWeight.Bold)
                        OutlinedTextField(
                            value = source, onValueChange = { source = it },
                            modifier = Modifier.fillMaxWidth(), minLines = 12, maxLines = 24,
                            label = { Text("محرر الشيفرة") }
                        )
                        Button(
                            onClick = {
                                try {
                                    store.saveFile(project.id, selectedFile, source)
                                    status = "تم حفظ التعديلات محلياً."
                                    isError = false
                                } catch (error: Exception) {
                                    status = error.message ?: "تعذّر حفظ الملف."
                                    isError = true
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Icon(Icons.Default.Save, contentDescription = null); Text("  حفظ الملف") }
                    }
                }
            }
        }

        Text(
            status,
            color = if (isError) DevRed else DevGreen,
            fontSize = 11.sp,
            lineHeight = 17.sp
        )
        Text(
            "حدود هذه المرحلة: إنشاء المشاريع وتحرير ملفات المصدر وحفظها محلياً فقط. لا يتم تشغيل الشيفرة أو بناء APK أو تثبيت تطبيقات من داخل هذه الشاشة.",
            color = DevMuted, fontSize = 10.sp, lineHeight = 16.sp
        )
        Spacer(Modifier.height(8.dp))
    }
}

private fun filesLabel(timestamp: Long): String =
    java.text.DateFormat.getDateInstance().format(java.util.Date(timestamp))
