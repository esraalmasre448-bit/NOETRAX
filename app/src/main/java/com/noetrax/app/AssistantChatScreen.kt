package com.noetrax.app

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

private val AiPanel = Color(0xFF10131B)
private val AiGold = Color(0xFFE4BE70)
private val AiMuted = Color(0xFF9AA4B5)
private val AiGreen = Color(0xFF59D6A2)
private val AiRed = Color(0xFFE51B32)

@Composable
fun AssistantChatScreen(context: Context) {
    val scope = rememberCoroutineScope()
    var endpoint by remember { mutableStateOf(NoetraxAiClient.endpoint(context)) }
    var password by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var answer by remember { mutableStateOf("بعد نشر خادم NOETRAX الآمن، اكتب سؤالك هنا.") }
    var status by remember { mutableStateOf("الخادم غير مُعدّ بعد") }
    var busy by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("مساعد NOETRAX الذكي", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Text("اتصال خاص عبر خادم وسيط. مفتاح Gemini لا يدخل التطبيق أبداً.", color = AiMuted, fontSize = 12.sp)
        Card(colors = CardDefaults.cardColors(containerColor = AiPanel)) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text("إعداد الخادم الآمن", color = AiGold, fontWeight = FontWeight.Bold)
                OutlinedTextField(value = endpoint, onValueChange = { endpoint = it },
                    modifier = Modifier.fillMaxWidth(), label = { Text("رابط Cloudflare Worker") },
                    placeholder = { Text("https://اسم-الخادم.workers.dev") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri))
                OutlinedTextField(value = password, onValueChange = { password = it },
                    modifier = Modifier.fillMaxWidth(), label = { Text("كلمة مرور NOETRAX للخادم") },
                    placeholder = { Text("أدخل كلمة المرور السرية التي ستنشئها للخادم") },
                    singleLine = true, visualTransformation = PasswordVisualTransformation())
                Button(onClick = {
                    try {
                        if (password.isNotBlank()) NoetraxAiClient.saveSettings(context, endpoint, password)
                        else NoetraxAiClient.saveEndpoint(context, endpoint)
                        password = ""
                        status = if (NoetraxAiClient.hasSavedPassword(context)) "تم حفظ الإعدادات محلياً بشكل مشفّر" else "تم حفظ الرابط؛ كلمة مرور الخادم ما زالت مطلوبة"
                    } catch (error: Exception) { status = error.message ?: "تعذر حفظ الإعدادات" }
                }, modifier = Modifier.fillMaxWidth()) { Text("حفظ إعدادات الاتصال") }
                OutlinedButton(onClick = {
                    scope.launch {
                        busy = true
                        status = try { NoetraxAiClient.testConnection(context) } catch (error: Exception) { error.message ?: "فشل الاتصال" }
                        busy = false
                    }
                }, modifier = Modifier.fillMaxWidth(), enabled = !busy && endpoint.startsWith("https://")) {
                    Text("اختبار وصول الخادم")
                }
                Text(status, color = if (status.contains("متصل") || status.contains("مشفّر")) AiGreen else AiGold, fontSize = 11.sp)
            }
        }
        Card(colors = CardDefaults.cardColors(containerColor = AiPanel)) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("المحادثة", color = AiGold, fontWeight = FontWeight.Bold)
                OutlinedTextField(value = message, onValueChange = { message = it },
                    modifier = Modifier.fillMaxWidth(), label = { Text("اكتب سؤالك") },
                    placeholder = { Text("كيف أساعدك؟") }, minLines = 3, maxLines = 6)
                Button(onClick = {
                    scope.launch {
                        busy = true
                        answer = try {
                            if (endpoint != NoetraxAiClient.endpoint(context)) NoetraxAiClient.saveEndpoint(context, endpoint)
                            NoetraxAiClient.ask(context, message.trim())
                        } catch (error: Exception) { error.message ?: "تعذر الحصول على رد" }
                        if (answer.isNotBlank()) message = ""
                        busy = false
                    }
                }, modifier = Modifier.fillMaxWidth(), enabled = !busy && message.isNotBlank() &&
                    endpoint.startsWith("https://") && NoetraxAiClient.hasSavedPassword(context)) {
                    if (busy) CircularProgressIndicator(color = Color.White, modifier = Modifier.height(18.dp))
                    else Text("إرسال إلى Gemini")
                }
                Text(answer, color = Color.White, fontSize = 14.sp, lineHeight = 22.sp)
            }
        }
        Text("تنبيه: المساعد لا ينفّذ تحويلات مالية ولا يرسل رسائل واتساب تلقائياً. أي عملية خارجية تحتاج تكاملاً رسمياً وصلاحية مستقلة.", color = AiMuted, fontSize = 11.sp)
        Spacer(Modifier.height(12.dp))
    }
}
