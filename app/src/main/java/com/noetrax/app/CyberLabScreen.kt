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
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val CyberPanel = Color(0xFF10131B)
private val CyberGold = Color(0xFFE4BE70)
private val CyberMuted = Color(0xFF9AA4B5)
private val CyberRed = Color(0xFFE51B32)
private val CyberGreen = Color(0xFF59D6A2)

@Composable
fun CyberLabScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedName by remember { mutableStateOf("") }
    var report by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("اختر ملف APK تملكه أو لديك تصريح بتحليله.") }
    var isError by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                busy = true
                report = ""
                try {
                    val mime = context.contentResolver.getType(uri).orEmpty()
                    val name = context.contentResolver.query(
                        uri,
                        arrayOf(android.provider.OpenableColumns.DISPLAY_NAME),
                        null,
                        null,
                        null
                    )?.use { cursor ->
                        if (cursor.moveToFirst()) cursor.getString(0).orEmpty() else ""
                    }.orEmpty()
                    if (!name.endsWith(".apk", ignoreCase = true) &&
                        mime != "application/vnd.android.package-archive"
                    ) {
                        error("الملف المحدد ليس APK.")
                    }
                    selectedName = name.ifBlank { "APK محدد" }
                    status = "جارٍ فحص Manifest ومكونات التطبيق دون تثبيته أو تشغيله…"
                    val result = withContext(Dispatchers.IO) { ApkStaticAnalyzer.inspect(context, uri) }
                    report = result
                    status = "اكتمل الفحص الساكن. راجع المؤشرات ولا تعتبرها حكماً نهائياً."
                    isError = false
                } catch (error: Exception) {
                    status = error.message ?: "تعذّر تحليل ملف APK."
                    isError = true
                } finally {
                    busy = false
                }
            }
        }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) {
                Icon(Icons.Default.ArrowForward, contentDescription = null, tint = CyberGold)
                Text(" رجوع", color = CyberGold)
            }
            Spacer(Modifier.weight(1f))
            Text("CYBER LAB", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Black)
            Icon(Icons.Default.BugReport, contentDescription = null, tint = CyberGold)
        }

        Card(colors = CardDefaults.cardColors(containerColor = CyberPanel), shape = RoundedCornerShape(18.dp)) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
                Text("تحليل APK ساكن محلي", color = CyberGold, fontWeight = FontWeight.Bold)
                Text(
                    "يقرأ اسم الحزمة والإصدار والأذونات ومكونات Android المصدّرة وإشارات المراجعة الأمنية. لا يثبّت الملف ولا يشغّله ولا يرسل محتواه إلى خادم خارجي.",
                    color = CyberMuted, fontSize = 12.sp, lineHeight = 19.sp
                )
                Button(
                    onClick = { picker.launch(arrayOf("*/*")) },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !busy
                ) {
                    Icon(Icons.Default.FileOpen, contentDescription = null)
                    Text("  اختيار ملف APK")
                }
                if (busy) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CircularProgressIndicator(color = CyberGold)
                        Text("جارٍ التحليل…", color = CyberGold, fontSize = 12.sp)
                    }
                }
                if (selectedName.isNotBlank()) {
                    Text("الملف: " + selectedName, color = Color.White, fontSize = 11.sp)
                }
                Text(status, color = if (isError) CyberRed else CyberGreen, fontSize = 11.sp, lineHeight = 17.sp)
            }
        }

        if (report.isNotBlank()) {
            Card(colors = CardDefaults.cardColors(containerColor = CyberPanel), shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.fillMaxWidth().padding(15.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("تقرير التحليل", color = CyberGold, fontWeight = FontWeight.Bold)
                    Text(report, color = Color.White, fontSize = 11.sp, lineHeight = 17.sp)
                }
            }
        }

        OutlinedButton(
            onClick = {
                selectedName = ""
                report = ""
                status = "اختر ملف APK جديداً لبدء الفحص."
                isError = false
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = !busy && report.isNotBlank()
        ) { Text("مسح التقرير") }

        Text(
            "حدود الفحص: لا يفك DEX ولا يحلل السلوك أثناء التشغيل ولا يثبت سلامة التطبيق. استخدمه فقط مع ملفات تملكها أو لديك تصريح بتحليلها.",
            color = CyberMuted, fontSize = 10.sp, lineHeight = 16.sp
        )
    }
}
