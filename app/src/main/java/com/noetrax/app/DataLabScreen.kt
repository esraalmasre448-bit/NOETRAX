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
import androidx.compose.material.icons.filled.Analytics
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
import java.io.ByteArrayOutputStream

private val DataPanel = Color(0xFF10131B)
private val DataGold = Color(0xFFE4BE70)
private val DataMuted = Color(0xFF9AA4B5)
private val DataRed = Color(0xFFE51B32)
private val DataGreen = Color(0xFF59D6A2)
private const val MAX_CSV_BYTES = 10 * 1024 * 1024

@Composable
fun DataLabScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedName by remember { mutableStateOf("") }
    var report by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("اختر ملف CSV لتحليله محلياً على الجهاز.") }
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
                    if (!name.endsWith(".csv", ignoreCase = true) &&
                        mime !in setOf("text/csv", "application/csv", "application/vnd.ms-excel")
                    ) error("الملف المحدد ليس CSV.")
                    selectedName = name.ifBlank { "CSV محدد" }
                    status = "جارٍ قراءة البيانات وحساب الإحصاءات…"
                    val csv = withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.use { input ->
                            val output = ByteArrayOutputStream()
                            val buffer = ByteArray(16 * 1024)
                            var total = 0
                            while (true) {
                                val count = input.read(buffer)
                                if (count < 0) break
                                total += count
                                require(total <= MAX_CSV_BYTES) { "حجم CSV يتجاوز 10 ميغابايت." }
                                output.write(buffer, 0, count)
                            }
                            String(output.toByteArray(), Charsets.UTF_8)
                        } ?: error("تعذّرت قراءة الملف.")
                    }
                    report = withContext(Dispatchers.Default) { CsvDataAnalyzer.analyze(csv) }
                    status = "اكتمل التحليل محلياً. لم تُرفع البيانات إلى أي خادم."
                    isError = false
                } catch (error: Exception) {
                    status = error.message ?: "تعذّر تحليل ملف CSV."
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
                Icon(Icons.Default.ArrowForward, contentDescription = null, tint = DataGold)
                Text(" رجوع", color = DataGold)
            }
            Spacer(Modifier.weight(1f))
            Text("DATA LAB", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Black)
            Icon(Icons.Default.Analytics, contentDescription = null, tint = DataGold)
        }

        Card(colors = CardDefaults.cardColors(containerColor = DataPanel), shape = RoundedCornerShape(18.dp)) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
                Text("تحليل CSV محلي", color = DataGold, fontWeight = FontWeight.Bold)
                Text(
                    "يحسب عدد الصفوف والأعمدة والقيم الفارغة والفريدة، ويستخرج الحد الأدنى والأعلى والمتوسط للأعمدة الرقمية. يدعم الخلايا المقتبسة والفواصل والأسطر داخل الاقتباس.",
                    color = DataMuted, fontSize = 12.sp, lineHeight = 19.sp
                )
                Button(
                    onClick = { picker.launch(arrayOf("*/*")) },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !busy
                ) {
                    Icon(Icons.Default.FileOpen, contentDescription = null)
                    Text("  اختيار ملف CSV")
                }
                if (busy) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CircularProgressIndicator(color = DataGold)
                        Text("جارٍ التحليل…", color = DataGold, fontSize = 11.sp)
                    }
                }
                if (selectedName.isNotBlank()) Text("الملف: " + selectedName, color = Color.White, fontSize = 11.sp)
                Text(status, color = if (isError) DataRed else DataGreen, fontSize = 11.sp, lineHeight = 17.sp)
            }
        }

        if (report.isNotBlank()) {
            Card(colors = CardDefaults.cardColors(containerColor = DataPanel), shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.fillMaxWidth().padding(15.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("نتائج التحليل", color = DataGold, fontWeight = FontWeight.Bold)
                    Text(report, color = Color.White, fontSize = 11.sp, lineHeight = 17.sp)
                }
            }
        }

        OutlinedButton(
            onClick = {
                selectedName = ""
                report = ""
                status = "اختر ملف CSV جديداً."
                isError = false
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = !busy && report.isNotBlank()
        ) { Text("مسح النتائج") }

        Text(
            "التحليل وصفي فقط. لا تُحفظ البيانات ولا تُرسل إلى WORM GPT أو Firebase. الحد الأقصى للملف 10 ميغابايت و50,000 صف و200 عمود.",
            color = DataMuted, fontSize = 10.sp, lineHeight = 16.sp
        )
    }
}
