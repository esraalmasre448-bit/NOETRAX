package com.noetrax.app

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale

private val AssistantBg = Color(0xFF050609)
private val AssistantPanel = Color(0xFF10131B)
private val AssistantRed = Color(0xFFE51B32)
private val AssistantGold = Color(0xFFE4BE70)
private val AssistantMuted = Color(0xFF9AA4B5)
private val AssistantGreen = Color(0xFF59D6A2)

private data class AssistantMessage(val text: String, val fromUser: Boolean)

@Composable
fun AssistantScreen(onNavigate: (String) -> Unit) {
    val context = LocalContext.current
    val messages = remember {
        mutableStateListOf(
            AssistantMessage("أنا نواة NOETRAX المحلية. أستطيع حالياً تنفيذ أوامر الجهاز والتطبيقات والإشعارات المسموح بها، وسأوضح لك بصراحة إذا كانت أي خدمة تحتاج ربطاً إضافياً.", false)
        )
    }
    var input by remember { mutableStateOf("") }
    var listeningError by remember { mutableStateOf<String?>(null) }
    val speechEngine = remember(context) { TextToSpeech(context, null) }
    DisposableEffect(speechEngine) {
        speechEngine.language = Locale("ar")
        onDispose { speechEngine.stop(); speechEngine.shutdown() }
    }

    fun respond(command: String) {
        val clean = command.trim()
        if (clean.isBlank()) return
        messages.add(AssistantMessage(clean, true))
        val normalized = clean.lowercase(Locale("ar"))
        val response = when {
            normalized.contains("اقرأ") && (normalized.contains("إشعار") || normalized.contains("رسائل")) -> {
                val events = LocalEventStore.read(context)
                if (events.length() == 0) {
                    "ما في إشعارات محفوظة حالياً. فعّل صلاحية قراءة الإشعارات وأضف التطبيقات المسموح بها أولاً."
                } else {
                    val latest = (events.length() - 1 downTo maxOf(0, events.length() - 3)).mapNotNull { index ->
                        events.optJSONObject(index)?.let { item ->
                            val title = item.optString("title").ifBlank { "إشعار" }
                            val body = item.optString("body")
                            "$title: $body"
                        }
                    }
                    "آخر الإشعارات المحفوظة: " + latest.joinToString("، ")
                }
            }
            normalized.contains("واتساب") -> {
                if (launchBusinessApp(context, "com.whatsapp.w4b")) "فتحت WhatsApp Business. قراءة المحادثات والرد الآلي الكامل يحتاجان إعداد قناة رسمية أو صلاحيات إضافية متاحة من أندرويد."
                else "ما لقيت WhatsApp Business مثبتاً على الجهاز."
            }
            normalized.contains("صحتي") -> {
                if (launchBusinessApp(context, "com.sehati.app")) "فتحت تطبيق الطريق إلى صحتي." else "ما لقيت تطبيق الطريق إلى صحتي مثبتاً على الجهاز."
            }
            normalized.contains("شام كاش") -> {
                onNavigate("شام كاش")
                "فتحت وحدة شام كاش. لا أؤكد أي حوالة قبل التحقق من مصدر موثوق ورقم العملية والمبلغ."
            }
            normalized.contains("اشتراك") || normalized.contains("تجديد") -> {
                onNavigate("اشتراكات الأطباء")
                "فتحت وحدة اشتراكات الأطباء. اعتماد التجديد المالي يحتاج تحققاً موثوقاً من الحوالة."
            }
            normalized.contains("طبيب") || normalized.contains("أطباء") -> {
                onNavigate("واتساب")
                "فتحت وحدة التواصل مع الأطباء. إرسال ردود تلقائية يتطلب ربط واتساب الرسمي، ولا أرسل رسالة من دون قناة مخوّلة."
            }
            normalized.contains("إشعار") || normalized.contains("رسائل") -> {
                onNavigate("الرسائل والإشعارات")
                "فتحت مركز الإشعارات المحفوظة محلياً."
            }
            normalized.contains("صلاح") || normalized.contains("أمان") -> {
                onNavigate("الأمان والصلاحيات")
                "فتحت مركز الأمان والصلاحيات."
            }
            normalized.contains("إعداد") -> {
                onNavigate("الإعدادات")
                "فتحت إعدادات NOETRAX."
            }
            normalized.contains("تطبيقات") -> {
                onNavigate("التطبيقات المتصلة")
                "فتحت التطبيقات المتصلة."
            }
            normalized.contains("مساعدة") || normalized.contains("ماذا تستطيع") -> {
                "أستطيع فتح واتساب الأعمال وصحتي، قراءة الإشعارات التي سمحت بها، وفتح وحدات شام كاش والاشتراكات والأمان. أما الذكاء التوليدي العام والمهام السحابية فتحتاج محركاً آمناً لم يتم ربطه بعد."
            }
            else -> "فهمت طلبك، لكن هذا الأمر ليس ضمن الأوامر المحلية المفعّلة بعد. أستطيع فتح التطبيقات وقراءة الإشعارات والوصول إلى وحدات النظام."
        }
        messages.add(AssistantMessage(response, false))
        speechEngine.speak(response, TextToSpeech.QUEUE_FLUSH, null, "noetrax-response")
        input = ""
    }

    val voiceLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        listeningError = null
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!spoken.isNullOrBlank()) respond(spoken)
        } else {
            listeningError = "لم يصلني صوت واضح. جرّب مرة ثانية."
        }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("مساعد NOETRAX", color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Black)
                Text("المساعد الصوتي ومحرّك الأوامر المحلي", color = AssistantMuted, fontSize = 11.sp)
            }
            Box(
                Modifier.size(48.dp).clip(CircleShape)
                    .background(Brush.radialGradient(listOf(Color(0xFF5A1827), AssistantPanel))),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.AutoAwesome, contentDescription = "NOETRAX AI", tint = AssistantGold, modifier = Modifier.size(25.dp))
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = AssistantPanel),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(Color(0xFF29101A), AssistantPanel, Color(0xFF15131A)))).padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Box(
                    Modifier.size(94.dp).clip(CircleShape)
                        .background(Brush.radialGradient(listOf(Color(0xFF6A1C2B), Color(0xFF15131A))))
                        .then(Modifier),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.SmartToy, contentDescription = null, tint = AssistantGold, modifier = Modifier.size(48.dp))
                }
                Text("NOETRAX CORE", color = AssistantGold, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                Text("أنا جاهز لأوامرك", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Black)
                Text("تحدث أو اكتب أمرك. التنفيذ محلي ومحدود بالصلاحيات التي منحتها.", color = AssistantMuted, fontSize = 11.sp, textAlign = TextAlign.Center, lineHeight = 18.sp)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.GraphicEq, contentDescription = null, tint = AssistantGreen, modifier = Modifier.size(16.dp))
                    Text("محرك الأوامر المحلي جاهز", color = AssistantGreen, fontSize = 10.sp)
                }
            }
        }

        Text("أوامر سريعة", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("اقرأ آخر الإشعارات", "افتح واتساب الأعمال", "افتح الطريق إلى صحتي", "افتح اشتراكات الأطباء").forEach { command ->
                OutlinedButton(onClick = { respond(command) }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(13.dp)) {
                    Text(command, modifier = Modifier.weight(1f), textAlign = TextAlign.Start, color = Color.White, fontSize = 12.sp)
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = AssistantGold, modifier = Modifier.size(17.dp))
                }
            }
        }

        Text("المحادثة", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        messages.forEach { message ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = if (message.fromUser) Arrangement.Start else Arrangement.End) {
                Surface(
                    color = if (message.fromUser) Color(0xFF35151F) else AssistantPanel,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(0.9f)
                ) {
                    Text(message.text, color = Color.White, fontSize = 12.sp, lineHeight = 19.sp, modifier = Modifier.padding(13.dp))
                }
            }
        }

        listeningError?.let { Text(it, color = AssistantRed, fontSize = 11.sp) }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("اكتب أمرك لـ NOETRAX") },
                singleLine = true,
                shape = RoundedCornerShape(15.dp)
            )
            IconButton(
                onClick = {
                    try {
                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                            .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar")
                            .putExtra(RecognizerIntent.EXTRA_PROMPT, "احكي أمرك لـ NOETRAX")
                        voiceLauncher.launch(intent)
                    } catch (_: Exception) {
                        listeningError = "خدمة التعرف على الصوت غير متاحة على الجهاز."
                    }
                }
            ) { Icon(Icons.Default.Mic, contentDescription = "تحدث", tint = AssistantGold) }
            IconButton(onClick = { respond(input) }, enabled = input.isNotBlank()) {
                Icon(Icons.Default.Send, contentDescription = "إرسال", tint = AssistantRed)
            }
        }
        Text("تنبيه: هذه النسخة تنفّذ أوامر محلية محددة؛ لم يتم ربط نموذج محادثة سحابي أو تكاملات الدفع الرسمية بعد.", color = AssistantMuted, fontSize = 10.sp, lineHeight = 17.sp)
        Spacer(Modifier.height(14.dp))
    }
}

private fun launchBusinessApp(context: Context, packageName: String): Boolean {
    val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return false
    return try {
        context.startActivity(launchIntent)
        true
    } catch (_: Exception) {
        false
    }
}
