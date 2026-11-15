package com.noetrax.app

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val HubPanel = Color(0xFF10131B)
private val HubGold = Color(0xFFE4BE70)
private val HubRed = Color(0xFFE51B32)
private val HubMuted = Color(0xFF9AA4B5)
private val HubGreen = Color(0xFF59D6A2)

@Composable
fun IntegrationModuleScreen(title: String, permissionVersion: Int, onBack: () -> Unit) {
    val context = LocalContext.current
    // Recompose after returning from Android permission settings.
    @Suppress("UNUSED_VARIABLE") val permissionRefresh = permissionVersion
    val icon = when (title) {
        "واتساب" -> Icons.Default.Chat
        "صحتي" -> Icons.Default.MedicalServices
        "شام كاش" -> Icons.Default.AccountBalanceWallet
        "مساعد NOETRAX" -> Icons.Default.AutoAwesome
        else -> Icons.Default.Security
    }
    val status = when (title) {
        "واتساب" -> "تطبيق الهاتف: تشغيل مباشر متاح إذا كان مثبتاً • Cloud API: غير مربوط"
        "صحتي" -> "فتح التطبيق: متاح إذا كان مثبتاً • API: يحتاج مواصفات ربط من مالك صحتي"
        "شام كاش" -> "طلب واجهة API الرسمية: متاح • التحقق الآلي: غير مفعّل"
        "مساعد NOETRAX" -> "المساعد الذكي: غير مفعّل — لا يوجد مزود AI أو مفتاح خادم"
        else -> "غير متصل"
    }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        androidx.compose.foundation.layout.Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onBack) {
                Icon(Icons.Default.ArrowForward, contentDescription = null, tint = HubGold)
                Text(" رجوع", color = HubGold)
            }
            Text(title, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }
        Card(
            colors = CardDefaults.cardColors(containerColor = HubPanel),
            shape = RoundedCornerShape(22.dp)
        ) {
            Column(
                Modifier.fillMaxWidth().padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.Start
            ) {
                Icon(icon, contentDescription = null, tint = HubGold)
                Text("الحالة الحالية", color = HubMuted, fontSize = 11.sp)
                Text(status, color = HubGold, fontSize = 14.sp, fontWeight = FontWeight.Bold, lineHeight = 22.sp)
                HorizontalDivider(color = Color(0xFF2A303D))
                when (title) {
                    "واتساب" -> WhatsAppActions(context)
                    "صحتي" -> SehatiActions(context)
                    "شام كاش" -> ShamCashActions(context)
                    "مساعد NOETRAX" -> AssistantChatScreen(context)
                    else -> Text("لا توجد وظيفة خارجية موصولة لهذه الوحدة.", color = HubMuted)
                }
            }
        }
        OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
            Text("العودة إلى مركز القيادة")
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun WhatsAppActions(context: Context) {
    val prefs = context.getSharedPreferences("noetrax_preferences", Context.MODE_PRIVATE)
    val notificationAccessEnabled = android.provider.Settings.Secure.getString(
        context.contentResolver, "enabled_notification_listeners"
    )?.contains(context.packageName) == true
    val packageName = "com.whatsapp.w4b"
    val allowed = prefs.getStringSet("allowed_notification_packages", emptySet())?.toMutableSet() ?: mutableSetOf()
    val isAllowed = packageName in allowed
    Text(
        if (isAllowed) "WhatsApp Business مضاف كمصدر إشعارات" else "WhatsApp Business غير مضاف كمصدر إشعارات",
        color = if (isAllowed) HubGreen else Color.White,
        fontWeight = FontWeight.Bold
    )
    Text(
        if (notificationAccessEnabled) "صلاحية Android: مفعّلة" else "صلاحية Android: تحتاج موافقتك من إعدادات الهاتف",
        color = if (notificationAccessEnabled) HubGreen else HubGold,
        fontSize = 12.sp
    )
    Text(
        "بعد الضغط، سيُسمح لـ NOETRAX بحفظ الإشعارات التي يعرضها Android من WhatsApp Business محلياً وبشكل مشفّر. لا يقرأ التطبيق سجل المحادثات ولا يتجاوز إعدادات الخصوصية.",
        color = HubMuted, fontSize = 12.sp, lineHeight = 20.sp
    )
    Button(
        onClick = {
            val updated = prefs.getStringSet("allowed_notification_packages", emptySet())?.toMutableSet() ?: mutableSetOf()
            updated.add(packageName)
            prefs.edit().putStringSet("allowed_notification_packages", updated).apply()
            try {
                context.startActivity(Intent(android.provider.Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            } catch (_: Exception) {
                context.startActivity(Intent(android.provider.Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
        },
        modifier = Modifier.fillMaxWidth()
    ) { Text(if (isAllowed) "فتح إعداد صلاحية قراءة الإشعارات" else "إضافة WhatsApp Business وفتح الصلاحية") }
    OutlinedButton(
        onClick = {
            try {
                context.startActivity(Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + context.packageName)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            } catch (_: Exception) { }
        },
        modifier = Modifier.fillMaxWidth()
    ) { Text("فتح إعدادات NOETRAX") }

    Text("تشغيل WhatsApp Business من الهاتف", color = Color.White, fontWeight = FontWeight.Bold)
    Text(
        "هذا يفتح التطبيق المثبّت فقط. لا يمنح NOETRAX صلاحية قراءة المحادثات أو إرسالها تلقائياً؛ لذلك لن نعرضه كتكامل API.",
        color = HubMuted, fontSize = 12.sp, lineHeight = 20.sp
    )
    Button(
        onClick = {
            if (!launchInstalledApp(context, "com.whatsapp.w4b")) {
                openExternal(context, "https://www.whatsapp.com/business/")
            }
        },
        modifier = Modifier.fillMaxWidth()
    ) { Text("فتح WhatsApp Business") }
    OutlinedButton(
        onClick = { openExternal(context, "https://developers.facebook.com/apps/") },
        modifier = Modifier.fillMaxWidth()
    ) { Text("فتح Meta for Developers") }
    OutlinedButton(
        onClick = { openExternal(context, "https://developers.facebook.com/docs/whatsapp/cloud-api/") },
        modifier = Modifier.fillMaxWidth()
    ) { Text("توثيق WhatsApp Cloud API") }
    Text(
        "للتكامل الحقيقي نحتاج حساب Meta Business موثّقاً، رقم WhatsApp Business مؤهلاً، إعداد Webhook، ومخدماً يحفظ Access Token خارج APK.",
        color = HubGold, fontSize = 11.sp, lineHeight = 19.sp
    )
}

@Composable
private fun SehatiActions(context: Context) {
    Text("الربط مع الطريق إلى صحتي", color = Color.White, fontWeight = FontWeight.Bold)
    Text(
        "يمكن فتح نسخة صحتي الموجودة على الهاتف. أما التحكم ببياناتها أو إرسال أوامر إليها فيحتاج واجهة API موثقة أو خدمة وسيطة مصرحاً بها من مالك المشروع.",
        color = HubMuted, fontSize = 12.sp, lineHeight = 20.sp
    )
    Button(
        onClick = {
            if (!launchInstalledApp(context, "com.sehati.app")) {
                openExternal(context, "https://github.com/esraalmasre448-bit/sehati-app")
            }
        },
        modifier = Modifier.fillMaxWidth()
    ) { Text("فتح تطبيق الطريق إلى صحتي") }
    OutlinedButton(
        onClick = { openExternal(context, "https://github.com/esraalmasre448-bit/sehati-app") },
        modifier = Modifier.fillMaxWidth()
    ) { Text("فتح مستودع صحتي") }
    Text(
        "لن نقرأ Firestore الخاص بصحتي مباشرة من NOETRAX ولن نضع Service Account أو مفاتيح Firebase داخل التطبيق.",
        color = HubGold, fontSize = 11.sp, lineHeight = 19.sp
    )
}

@Composable
private fun ShamCashActions(context: Context) {
    Text("واجهة شام كاش الرسمية", color = Color.White, fontWeight = FontWeight.Bold)
    Text(
        "قناة شام كاش الرسمية أعلنت عن طلب API عبر موقعها. افتح الطلب من الرابط الرسمي، وبعد الموافقة استلم التوثيق وبيانات الربط. لن نستخدم وسيط API غير رسمي لتأكيد أموالك.",
        color = HubMuted, fontSize = 12.sp, lineHeight = 20.sp
    )
    Button(
        onClick = { openExternal(context, "https://shamcash.sy/ar/apiRequest") },
        modifier = Modifier.fillMaxWidth()
    ) { Text("طلب API من شام كاش الرسمي") }
    OutlinedButton(
        onClick = { openExternal(context, "https://shamcash.sy/ar") },
        modifier = Modifier.fillMaxWidth()
    ) { Text("موقع شام كاش الرسمي") }
    Text(
        "بعد منح API سنربط التحقق عبر الخادم، مع مطابقة رقم العملية والمبلغ والعملة والحساب ومنع اعتماد العملية مرتين. لا تُدخل مفتاح API داخل NOETRAX.",
        color = HubGold, fontSize = 11.sp, lineHeight = 19.sp
    )
}

@Composable
private fun AssistantInfo() {
    Text("مساعد NOETRAX", color = Color.White, fontWeight = FontWeight.Bold)
    Text(
        "واجهة المساعد لا يجوز أن تدّعي الذكاء أو تعطي ردوداً وهمية. تشغيل نموذج حقيقي يحتاج اختيار مزود AI، ومفتاحاً محفوظاً في خادم آمن، وحدود استخدام وتكلفة واضحة.",
        color = HubMuted, fontSize = 12.sp, lineHeight = 21.sp
    )
    Text(
        "لم يتم إنشاء اتصال AI تجريبي أو تخزين أي مفتاح داخل APK.",
        color = HubGold, fontSize = 11.sp
    )
}

private fun launchInstalledApp(context: Context, packageName: String): Boolean {
    val intent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return false
    return try {
        context.startActivity(intent)
        true
    } catch (_: Exception) {
        false
    }
}

private fun openExternal(context: Context, url: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    } catch (_: Exception) {
        // No false success message is shown if Android cannot open the link.
    }
}
