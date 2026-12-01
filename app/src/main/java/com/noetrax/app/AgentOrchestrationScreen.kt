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
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import kotlinx.coroutines.launch

private val AgentPanel = Color(0xFF10131B)
private val AgentGold = Color(0xFFE4BE70)
private val AgentMuted = Color(0xFF9AA4B5)
private val AgentRed = Color(0xFFE51B32)
private val AgentGreen = Color(0xFF59D6A2)

private val agentOptions = listOf(
    "DEV AI" to "تطوير التطبيقات وهندسة البرمجيات",
    "CYBER AI" to "تحليل أمني دفاعي ومراجعة مصرح بها",
    "SECURITY AI" to "الخصوصية والأذونات وحماية البيانات",
    "APP LAB AI" to "تحليل التطبيقات ومشاريع المصدر",
    "DATABASE AI" to "تصميم البيانات وقواعدها",
    "GAME AI" to "منطق الألعاب والأنظمة التفاعلية",
    "ROBOTICS AI" to "الروبوتات والتحكم المصرح",
    "RESEARCH AI" to "البحث والتحقق من المعلومات",
    "DATA AI" to "تحليل البيانات والأنماط",
    "SUHRIM AI" to "التخطيط والتنسيق متعدد التخصصات"
)

@Composable
fun AgentOrchestrationScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val selectedAgents = remember { mutableStateListOf<String>() }
    var task by remember { mutableStateOf("") }
    var reply by remember { mutableStateOf<WormReply?>(null) }
    var status by remember { mutableStateOf("اختر حتى ثلاثة وكلاء، أو اترك الاختيار فارغاً ليحددهم WORM GPT تلقائياً.") }
    var busy by remember { mutableStateOf(false) }
    var isError by remember { mutableStateOf(false) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) {
                Icon(Icons.Default.ArrowForward, contentDescription = null, tint = AgentGold)
                Text(" رجوع", color = AgentGold)
            }
            Spacer(Modifier.weight(1f))
            Text("AGENT COMMAND", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Black)
            Icon(Icons.Default.Groups, contentDescription = null, tint = AgentGold)
        }

        Card(colors = CardDefaults.cardColors(containerColor = AgentPanel), shape = RoundedCornerShape(18.dp)) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("توجيه الوكلاء", color = AgentGold, fontWeight = FontWeight.Bold)
                Text(
                    "حدد حتى ثلاثة وكلاء لتنفيذ مراجعات متوازية، ثم يجمع WORM GPT تقاريرهم. إذا لم تحدد أحداً، يختار WORM GPT التخصصات المناسبة تلقائياً.",
                    color = AgentMuted, fontSize = 12.sp, lineHeight = 18.sp
                )
                agentOptions.forEach { option ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = option.first in selectedAgents,
                            onCheckedChange = { checked ->
                                if (checked && option.first !in selectedAgents) {
                                    if (selectedAgents.size < 3) selectedAgents.add(option.first)
                                    else {
                                        status = "الحد الأقصى ثلاثة وكلاء في المهمة الواحدة."
                                        isError = true
                                    }
                                } else if (!checked) {
                                    selectedAgents.remove(option.first)
                                    isError = false
                                }
                            }
                        )
                        Column(Modifier.weight(1f)) {
                            Text(option.first, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            Text(option.second, color = AgentMuted, fontSize = 10.sp)
                        }
                    }
                }
                Text("الوكلاء المحددون: " + selectedAgents.size + " / 3", color = AgentGold, fontSize = 11.sp)
                OutlinedTextField(
                    value = task,
                    onValueChange = { task = it },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 4,
                    maxLines = 8,
                    label = { Text("المهمة أو السؤال") }
                )
                Button(
                    onClick = {
                        if (task.isBlank()) {
                            status = "اكتب المهمة أولاً."
                            isError = true
                        } else {
                            busy = true
                            reply = null
                            status = "جارٍ توزيع المهمة واستدعاء الوكلاء…"
                            isError = false
                            val chosen = selectedAgents.toList()
                            scope.launch {
                                try {
                                    reply = WormAiClient.ask(context, task.trim(), chosen)
                                    when (reply?.status) {
                                        "partial" -> {
                                            status = "اكتملت جزئياً: بعض الوكلاء أو مرحلة تجميع التقارير تعثّرت. راجع التقارير والأخطاء."
                                            isError = true
                                        }
                                        "failed" -> {
                                            status = "فشلت المهمة: لم ينتج أي وكيل تقريراً صالحاً."
                                            isError = true
                                        }
                                        else -> {
                                            status = "اكتملت الاستجابة. راجع تقارير الوكلاء والخلاصة."
                                            isError = false
                                        }
                                    }
                                } catch (error: Exception) {
                                    status = error.message ?: "تعذّر تنفيذ التنسيق."
                                    isError = true
                                } finally {
                                    busy = false
                                }
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !busy
                ) { Text("إرسال إلى WORM GPT") }
                if (busy) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CircularProgressIndicator(color = AgentGold)
                        Text("الوكلاء يعملون بالتوازي…", color = AgentGold, fontSize = 11.sp)
                    }
                }
                Text(status, color = if (isError) AgentRed else AgentGreen, fontSize = 11.sp, lineHeight = 17.sp)
            }
        }

        reply?.let { result ->
            Card(colors = CardDefaults.cardColors(containerColor = AgentPanel), shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Text("الوكلاء الذين استُدعوا", color = AgentGold, fontWeight = FontWeight.Bold)
                    Text(result.delegatedTo.joinToString(" • ").ifBlank { "لم يُرجع الخادم أسماء وكلاء" }, color = Color.White, fontSize = 11.sp)
                    result.agentReports.forEach { report ->
                        Text(report.agent, color = AgentGold, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        Text(report.result ?: report.error ?: "لم يصل تقرير من هذا الوكيل.", color = if (report.error != null) AgentRed else Color.White, fontSize = 11.sp, lineHeight = 17.sp)
                    }
                    if (result.status == "partial") {
                        Text("تنبيه: النتيجة جزئية وليست إنجازاً كاملاً.", color = AgentRed, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    }
                    result.synthesisError?.let { Text("خطأ التجميع: $it", color = AgentRed, fontSize = 10.sp) }
                    Text("خلاصة WORM GPT", color = AgentGold, fontWeight = FontWeight.Bold)
                    Text(result.answer, color = Color.White, fontSize = 12.sp, lineHeight = 19.sp)
                }
            }
        }

        Text(
            "ملاحظة تقنية: هذه أدوار تخصصية متعددة تستدعي النموذج المهيأ نفسه، وليست عشرة مزودات ذكاء اصطناعي مستقلة. لا تنفّذ الوكلاء إجراءات على الهاتف أو خدمات خارجية إلا عبر أدوات موصولة وصلاحيات صريحة.",
            color = AgentMuted, fontSize = 10.sp, lineHeight = 16.sp
        )
    }
}
