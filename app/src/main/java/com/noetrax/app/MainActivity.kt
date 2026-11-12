package com.noetrax.app

import android.os.Bundle
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.media.AudioManager
import android.media.ToneGenerator
import androidx.compose.ui.platform.LocalContext
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

private val Void = Color(0xFF08090D)
private val Panel = Color(0xFF151923)
private val Blood = Color(0xFFE5172B)
private val Gold = Color(0xFFD8B66A)
private val Blue = Color(0xFF68B8FF)
private val Green = Color(0xFF5DD6A2)
private val Muted = Color(0xFF9AA3B2)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(8, 9, 13)
        window.navigationBarColor = android.graphics.Color.rgb(8, 9, 13)
        setContent { MaterialTheme(colorScheme = darkColorScheme(primary = Gold, background = Void, surface = Panel)) { NoetraxApp() } }
    }
}

private val destinations = listOf("التطبيقات المتصلة", "إضافة تطبيق", "الرسائل والطلبات", "التحويلات والتجديدات", "العمليات المعلقة", "سجل العمليات", "الأمان والصلاحيات", "الأخطاء والتنبيهات", "الإعدادات")

@Composable
private fun NoetraxApp() {
    var intro by remember { mutableStateOf(true) }
    var page by remember { mutableStateOf("الرئيسية") }
    var emergencyStopped by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("noetrax_preferences", Context.MODE_PRIVATE) }
    var soundEnabled by remember { mutableStateOf(prefs.getBoolean("sound_enabled", true)) }
    var soundVolume by remember { mutableFloatStateOf(prefs.getInt("sound_volume", 80).toFloat()) }
    var replayIntro by remember { mutableStateOf(prefs.getBoolean("replay_intro", false)) }
    LaunchedEffect(Unit) { if (!replayIntro && prefs.getBoolean("intro_seen", false)) intro = false else { delay(15000); intro = false; prefs.edit().putBoolean("intro_seen", true).apply() } }
    BackHandler(enabled = page != "الرئيسية" || intro) { if (intro) intro = false else page = "الرئيسية" }
    Box(Modifier.fillMaxSize().background(Void)) {
        if (intro) Awakening(soundEnabled, soundVolume.toInt(), onSkip = { intro = false }) else Column(Modifier.fillMaxSize()) {
            TopBar(onHome = { page = "الرئيسية" })
            if (emergencyStopped) Surface(color = Color(0xFF45131A), modifier = Modifier.fillMaxWidth()) {
                Text("الإيقاف الطارئ مفعّل — لا توجد عمليات آلية محلية قيد التشغيل", color = Color.White, modifier = Modifier.padding(12.dp), textAlign = TextAlign.Center, fontSize = 12.sp)
            }
            when (page) {
                "الرئيسية" -> Dashboard(emergencyStopped, { emergencyStopped = !emergencyStopped }, { page = it })
                "الإعدادات" -> SettingsScreen(soundEnabled, { soundEnabled = it; prefs.edit().putBoolean("sound_enabled", it).apply() }, soundVolume, { soundVolume = it; prefs.edit().putInt("sound_volume", it.toInt()).apply() }, replayIntro, { replayIntro = it; prefs.edit().putBoolean("replay_intro", it).apply() }, { intro = true })
                "الرسائل والطلبات" -> NotificationCenterScreen { page = "الرئيسية" }
                "التطبيقات المتصلة", "إضافة تطبيق" -> ConnectedAppsScreen { page = "الرئيسية" }
                else -> ModuleScreen(page) { page = "الرئيسية" }
            }
        }
    }
}

@Composable
private fun TopBar(onHome: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Column {
            Text("NOETRAX", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
            Text("BEYOND INTELLIGENCE · BEYOND LIMITS", color = Gold, fontSize = 9.sp, letterSpacing = 1.sp)
        }
        IconButton(onClick = onHome) { Icon(Icons.Default.Home, contentDescription = "الرئيسية", tint = Gold) }
    }
}

@Composable
private fun Awakening(soundEnabled: Boolean, soundVolume: Int, onSkip: () -> Unit) {
    var phase by remember { mutableIntStateOf(0) }
    val tone = remember { ToneGenerator(AudioManager.STREAM_MUSIC, soundVolume.coerceIn(0, 100)) }
    DisposableEffect(tone) { onDispose { tone.release() } }
    LaunchedEffect(soundEnabled, soundVolume) { if (soundEnabled) tone.startTone(ToneGenerator.TONE_PROP_BEEP2, 260); repeat(5) { index -> delay(2200); phase++; if (soundEnabled) tone.startTone(if (index % 2 == 0) ToneGenerator.TONE_PROP_ACK else ToneGenerator.TONE_PROP_BEEP, 220) } }
    Box(Modifier.fillMaxSize().background(Void), contentAlignment = Alignment.Center) {
        Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Box(Modifier.fillMaxWidth().height(300.dp).background(Color(0xFF10131B), RoundedCornerShape(28.dp)), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("N", color = Gold, fontSize = 92.sp, fontWeight = FontWeight.Black)
                    Text(if (phase < 2) "SYSTEM STANDBY" else if (phase < 4) "NEURAL NETWORK ONLINE" else "NOETRAX AWAKENED", color = Blood, fontSize = 12.sp, letterSpacing = 2.sp)
                    Text("●  ●  ●", color = if (phase >= 3) Blood else Muted, fontSize = 24.sp)
                }
            }
            Spacer(Modifier.height(26.dp))
            Text("NOETRAX", color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.Black, letterSpacing = 4.sp)
            Text("BEYOND INTELLIGENCE · BEYOND LIMITS", color = Gold, fontSize = 10.sp, textAlign = TextAlign.Center)
            Spacer(Modifier.height(24.dp))
            Text("ما كان مستحيلاً… كان ينتظر مَن يجرؤ على صنعه.", color = Color.White, fontSize = 17.sp, textAlign = TextAlign.Center, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(10.dp))
            Text("العقل الرقمي الخارق", color = Gold, fontSize = 14.sp)
        }
        TextButton(onClick = onSkip, modifier = Modifier.align(Alignment.BottomEnd).padding(18.dp)) { Text("تخطي", color = Color.White) }
    }
}

@Composable
private fun Dashboard(stopped: Boolean, onStop: () -> Unit, onOpen: (String) -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("مركز القيادة", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(20.dp)) {
            Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(9.dp).background(if (stopped) Blood else Gold, CircleShape))
                    Spacer(Modifier.width(8.dp))
                    Text(if (stopped) "الإيقاف الطارئ مفعّل" else "العقل الرقمي — الوضع المحلي", color = if (stopped) Blood else Gold, fontWeight = FontWeight.Bold)
                }
                Text("لا توجد تكاملات خارجية موصولة حالياً", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text("هذه الحالة تعكس نسخة التطبيق الحالية فقط. لا يتم استقبال رسائل أو تنفيذ تحويلات أو تجديد اشتراكات دون إعداد وربط موثوق.", color = Muted, fontSize = 12.sp, lineHeight = 19.sp)
            }
        }
        Button(onClick = onStop, colors = ButtonDefaults.buttonColors(containerColor = if (stopped) Green else Blood), modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
            Icon(Icons.Default.PowerSettingsNew, contentDescription = null); Spacer(Modifier.width(8.dp)); Text(if (stopped) "إلغاء الإيقاف الطارئ المحلي" else "إيقاف طارئ")
        }
        Text("الوحدات", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        destinations.forEachIndexed { index, name ->
            Card(modifier = Modifier.fillMaxWidth().clickable { onOpen(name) }, colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(15.dp)) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(when(index) { 0 -> Icons.Default.Apps; 1 -> Icons.Default.AddCircle; 2 -> Icons.Default.Markunread; 3 -> Icons.Default.Payments; 4 -> Icons.Default.PendingActions; 5 -> Icons.Default.History; 6 -> Icons.Default.Security; 7 -> Icons.Default.Warning; else -> Icons.Default.Settings }, contentDescription = null, tint = if (index == 7) Blood else Blue)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(name, color = Color.White, fontWeight = FontWeight.SemiBold)
                        Text(if (index == 8) "الصوت والمقدمة والتفضيلات المحلية" else "واجهة الحالة — التكامل غير موصول", color = Muted, fontSize = 11.sp)
                    }
                    Icon(Icons.Default.ChevronLeft, contentDescription = null, tint = Gold)
                }
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun ModuleScreen(title: String, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        TextButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = null); Text("رجوع") }
        Text(title, color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp)) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("غير موصول حالياً", color = Gold, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Text("هذه الشاشة لا تدّعي وجود اتصال أو بيانات فعلية. يلزم إعداد التكامل الرسمي والصلاحيات والخادم قبل تفعيل وظائف هذه الوحدة.", color = Muted, fontSize = 13.sp, lineHeight = 21.sp)
                Text("لن يتم تنفيذ أي إجراء مالي أو إرسال رسالة من هذه الشاشة في وضعها الحالي.", color = Color.White, fontSize = 12.sp)
            }
        }
    }
}


@Composable
private fun ConnectedAppsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("noetrax_preferences", Context.MODE_PRIVATE) }
    val allowed = remember {
        mutableStateListOf<String>().apply {
            addAll(prefs.getStringSet("allowed_notification_packages", emptySet())?.toList().orEmpty().sorted())
        }
    }
    var packageInput by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        TextButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = null); Text("رجوع") }
        Text("التطبيقات المتصلة", color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Bold)
        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp)) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text("تحكم صريح بمصادر الإشعارات", color = Gold, fontWeight = FontWeight.Bold)
                Text("لا يحفظ NOETRAX إشعارات أي تطبيق تلقائياً. أضف معرّف الحزمة للتطبيق الذي تسمح له يدوياً. عند ترك القائمة فارغة لن تُحفظ إشعارات التطبيقات.", color = Muted, fontSize = 12.sp, lineHeight = 19.sp)
                OutlinedTextField(
                    value = packageInput,
                    onValueChange = { packageInput = it.trim(); validationError = null },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("معرّف الحزمة (Package name)") },
                    placeholder = { Text("مثال: com.example.app") },
                    singleLine = true
                )
                validationError?.let { Text(it, color = Blood, fontSize = 12.sp) }
                Button(onClick = {
                    val candidate = packageInput.trim()
                    val valid = Regex("^[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z][A-Za-z0-9_]*)+$").matches(candidate)
                    when {
                        !valid -> validationError = "اكتب معرّف حزمة صحيحاً مثل com.example.app"
                        allowed.contains(candidate) -> validationError = "هذا التطبيق موجود مسبقاً"
                        else -> {
                            allowed.add(candidate)
                            prefs.edit().putStringSet("allowed_notification_packages", allowed.toSet()).apply()
                            packageInput = ""
                            validationError = null
                        }
                    }
                }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.Add, contentDescription = null); Spacer(Modifier.width(8.dp)); Text("السماح لهذا التطبيق") }
                OutlinedButton(onClick = { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }, modifier = Modifier.fillMaxWidth()) {
                    Text("فتح إعدادات صلاحية الوصول للإشعارات")
                }
            }
        }
        Text("مصادر مسموح بها: " + allowed.size, color = Color.White, fontWeight = FontWeight.Bold)
        if (allowed.isEmpty()) Text("القائمة فارغة — لا يتم حفظ إشعارات أي تطبيق.", color = Muted)
        allowed.toList().forEach { packageName ->
            Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(12.dp)) {
                Row(Modifier.fillMaxWidth().padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Apps, contentDescription = null, tint = Blue)
                    Spacer(Modifier.width(10.dp))
                    Text(packageName, color = Color.White, modifier = Modifier.weight(1f), fontSize = 13.sp)
                    IconButton(onClick = {
                        allowed.remove(packageName)
                        prefs.edit().putStringSet("allowed_notification_packages", allowed.toSet()).apply()
                    }) { Icon(Icons.Default.Delete, contentDescription = "إزالة", tint = Blood) }
                }
            }
        }
    }
}

@Composable
private fun NotificationCenterScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val revision by LocalEventStore.revision.collectAsState()
    val enabled = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")?.contains(context.packageName) == true
    val events = remember(revision) { LocalEventStore.read(context) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        TextButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = null); Text("رجوع") }
        Text("الرسائل والإشعارات", color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Bold)
        Card(colors = CardDefaults.cardColors(containerColor = Panel)) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(if (enabled) "صلاحية الإشعارات مفعّلة" else "صلاحية الإشعارات غير مفعّلة", color = if (enabled) Green else Gold, fontWeight = FontWeight.Bold)
                Text("يعرض NOETRAX محتوى الإشعار الذي يتيحه التطبيق المرسل فقط. إذا أخفى واتساب معاينة الرسالة فلن يستطيع NOETRAX استخراج نصها.", color = Muted, fontSize = 12.sp, lineHeight = 18.sp)
                Button(onClick = { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }, modifier = Modifier.fillMaxWidth()) { Text("فتح إعدادات صلاحية الإشعارات") }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("عدد الأحداث المحفوظة: " + events.length(), color = Color.White, fontWeight = FontWeight.Bold)
            TextButton(onClick = { LocalEventStore.clear(context) }) { Text("مسح السجل", color = Blood) }
        }
        if (events.length() == 0) Text("لا توجد إشعارات محفوظة حتى الآن.", color = Muted)
        for (index in events.length() - 1 downTo 0) {
            val event = events.optJSONObject(index) ?: continue
            Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(14.dp)) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(event.optString("title", "إشعار"), color = Color.White, fontWeight = FontWeight.Bold)
                    Text(event.optString("body"), color = Muted, fontSize = 13.sp)
                    Text(event.optString("app"), color = Blue, fontSize = 10.sp)
                    Text(java.text.DateFormat.getDateTimeInstance().format(java.util.Date(event.optLong("time"))), color = Muted, fontSize = 10.sp)
                }
            }
        }
    }
}

@Composable
private fun SettingsScreen(sound: Boolean, onSound: (Boolean) -> Unit, volume: Float, onVolume: (Float) -> Unit, repeatIntro: Boolean, onRepeat: (Boolean) -> Unit, onIntro: () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
        Text("الإعدادات", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) { Text("أصوات الاستيقاظ الإلكترونية", color = Color.White); Switch(checked = sound, onCheckedChange = onSound) }
        Text("مستوى صوت المؤثرات: " + volume.toInt() + "%", color = Muted)
        Slider(value = volume, onValueChange = onVolume, valueRange = 0f..100f, enabled = sound)
        Text("المؤثرات الحالية نغمات إلكترونية مولّدة من Android، وليست المؤثرات السينمائية الأصلية النهائية.", color = Muted, fontSize = 12.sp)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) { Text("عرض المقدمة عند كل فتح", color = Color.White); Switch(checked = repeatIntro, onCheckedChange = onRepeat) }
        OutlinedButton(onClick = onIntro, modifier = Modifier.fillMaxWidth()) { Text("معاينة شاشة الاستيقاظ") }
    }
}
