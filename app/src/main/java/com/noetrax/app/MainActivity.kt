package com.noetrax.app

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.media.AudioManager
import android.media.ToneGenerator
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

private val Void = Color(0xFF050609)
private val Panel = Color(0xFF10131B)
private val Panel2 = Color(0xFF171B25)
private val Blood = Color(0xFFE51B32)
private val Gold = Color(0xFFE4BE70)
private val Blue = Color(0xFF78BFFF)
private val Green = Color(0xFF59D6A2)
private val Muted = Color(0xFF9AA4B5)
private val Line = Color(0xFF2A303D)

class MainActivity : ComponentActivity() {
    private var resumeVersion by mutableIntStateOf(0)

    override fun onResume() {
        super.onResume()
        resumeVersion++
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(5, 6, 9)
        window.navigationBarColor = android.graphics.Color.rgb(5, 6, 9)
        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                MaterialTheme(colorScheme = darkColorScheme(primary = Gold, secondary = Blood, background = Void, surface = Panel)) {
                    FirebaseGate { NoetraxApp(resumeVersion) }
                }
            }
        }
    }
}

private data class Module(val title: String, val subtitle: String, val icon: androidx.compose.ui.graphics.vector.ImageVector, val state: String)

private val modules = listOf(
    Module("التطبيقات المتصلة", "مصادر الإشعارات والصلاحيات", Icons.Default.Apps, "محلي"),
    Module("الرسائل والإشعارات", "مركز الأحداث الواردة", Icons.Default.Markunread, "محلي"),
    Module("مساعد NOETRAX", "واجهة المساعد الذكي", Icons.Default.AutoAwesome, "غير مفعّل"),
    Module("صحتي", "ربط نظام الطريق إلى صحتي", Icons.Default.MedicalServices, "يتطلب API"),
    Module("واتساب", "قنوات واتساب الرسمية", Icons.Default.Chat, "يتطلب API"),
    Module("شام كاش", "مراجعة طلبات الدفع والتجديد", Icons.Default.AccountBalanceWallet, "يتطلب تحقق"),
    Module("العمليات المعلقة", "طلبات محلية مشفّرة ومراجعتها", Icons.Default.PendingActions, "محلي"),
    Module("سجل النشاط", "الأحداث المحفوظة على الجهاز", Icons.Default.History, "محلي"),
    Module("الأمان والصلاحيات", "حالة وصول الإشعارات والبيانات", Icons.Default.Security, "محلي")
)

@Composable
private fun NoetraxApp(permissionVersion: Int) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("noetrax_preferences", Context.MODE_PRIVATE) }
    var page by remember { mutableStateOf("الرئيسية") }
    var intro by remember { mutableStateOf(!prefs.getBoolean("intro_seen", false) || prefs.getBoolean("replay_intro", false)) }
    var soundEnabled by remember { mutableStateOf(prefs.getBoolean("sound_enabled", true)) }
    var soundVolume by remember { mutableFloatStateOf(prefs.getInt("sound_volume", 80).toFloat()) }
    var repeatIntro by remember { mutableStateOf(prefs.getBoolean("replay_intro", false)) }
    var emergencyStopped by remember { mutableStateOf(prefs.getBoolean("emergency_stopped", false)) }

    BackHandler(enabled = intro || page != "الرئيسية") {
        if (intro) {
            intro = false
            prefs.edit().putBoolean("intro_seen", true).apply()
        } else page = "الرئيسية"
    }

    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF090B11), Void, Color(0xFF08090D))))) {
        Canvas(Modifier.fillMaxSize()) {
            val step = 54.dp.toPx()
            var x = 0f
            while (x <= size.width) {
                drawLine(Color(0xFFB98A3B).copy(alpha = 0.045f), androidx.compose.ui.geometry.Offset(x, 0f), androidx.compose.ui.geometry.Offset(x, size.height), 1.dp.toPx())
                x += step
            }
            var y = 0f
            while (y <= size.height) {
                drawLine(Color(0xFFB98A3B).copy(alpha = 0.035f), androidx.compose.ui.geometry.Offset(0f, y), androidx.compose.ui.geometry.Offset(size.width, y), 1.dp.toPx())
                y += step
            }
            drawCircle(Color(0xFFE5171F).copy(alpha = 0.06f), radius = size.minDimension * 0.34f, center = androidx.compose.ui.geometry.Offset(size.width, size.height * 0.22f), style = Stroke(width = 1.dp.toPx()))
        }
        if (intro) {
            Awakening(soundEnabled, soundVolume.toInt()) {
                intro = false
                prefs.edit().putBoolean("intro_seen", true).apply()
            }
        } else {
            Column(Modifier.fillMaxSize()) {
                TopBar(onHome = { page = "الرئيسية" }, onSettings = { page = "الإعدادات" })
                if (emergencyStopped) {
                    Surface(color = Color(0xFF4B1720), modifier = Modifier.fillMaxWidth()) {
                        Text("وضع التوقف المحلي مفعّل — لا توجد مهام آلية تعمل", color = Color.White, modifier = Modifier.padding(12.dp), textAlign = TextAlign.Center, fontSize = 12.sp)
                    }
                }
                when (page) {
                    "الرئيسية" -> Dashboard(permissionVersion, emergencyStopped, { emergencyStopped = !emergencyStopped; prefs.edit().putBoolean("emergency_stopped", emergencyStopped).apply() }, { page = it })
                    "التطبيقات المتصلة" -> ConnectedAppsScreen(permissionVersion) { page = "الرئيسية" }
                    "الرسائل والإشعارات" -> NotificationCenterScreen(permissionVersion) { page = "الرئيسية" }
                    "الإعدادات" -> SettingsScreen(soundEnabled, { soundEnabled = it; prefs.edit().putBoolean("sound_enabled", it).apply() }, soundVolume, { soundVolume = it; prefs.edit().putInt("sound_volume", it.toInt()).apply() }, repeatIntro, { repeatIntro = it; prefs.edit().putBoolean("replay_intro", it).apply() }, { intro = true })
                    "الأمان والصلاحيات" -> PermissionScreen(permissionVersion) { page = "الرئيسية" }
                    "سجل النشاط" -> NotificationCenterScreen(permissionVersion) { page = "الرئيسية" }
                    "العمليات المعلقة" -> PendingOperationsScreen(permissionVersion, emergencyStopped) { page = "الرئيسية" }
                    else -> ModuleScreen(page) { page = "الرئيسية" }
                }
            }
        }
    }
}

@Composable
private fun BrandMark(markSize: androidx.compose.ui.unit.Dp) {
    Box(
        Modifier.size(markSize).clip(RoundedCornerShape(markSize * 0.22f))
            .background(Brush.linearGradient(listOf(Color(0xFF29151B), Color(0xFF0C1018), Color(0xFF21190F))))
            .border(1.dp, Gold.copy(alpha = 0.72f), RoundedCornerShape(markSize * 0.22f)),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text("N", color = Gold, fontSize = (markSize.value * 0.55f).sp, fontWeight = FontWeight.Black, lineHeight = (markSize.value * 0.62f).sp)
            Box(Modifier.width(markSize * 0.46f).height(2.dp).background(Blood))
        }
    }
}

@Composable
private fun TopBar(onHome: () -> Unit, onSettings: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        BrandMark(44.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text("NOETRAX", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Black, letterSpacing = 3.sp)
            Text("BEYOND INTELLIGENCE  •  BEYOND LIMITS", color = Gold, fontSize = 8.sp, letterSpacing = 1.1.sp)
        }
        IconButton(onClick = onHome) { Icon(Icons.Default.Home, contentDescription = "الرئيسية", tint = Gold) }
        IconButton(onClick = onSettings) { Icon(Icons.Default.Tune, contentDescription = "الإعدادات", tint = Muted) }
    }
}

@Composable
private fun Awakening(soundEnabled: Boolean, soundVolume: Int, onSkip: () -> Unit) {
    var phase by remember { mutableIntStateOf(0) }
    val transition = rememberInfiniteTransition(label = "awakening")
    val pulse by transition.animateFloat(initialValue = 0.88f, targetValue = 1.12f, animationSpec = infiniteRepeatable(tween(1500, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "pulse")
    val ring by transition.animateFloat(initialValue = 0.72f, targetValue = 1.18f, animationSpec = infiniteRepeatable(tween(2200, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "ring")
    val tone = remember(soundVolume) { ToneGenerator(AudioManager.STREAM_MUSIC, soundVolume.coerceIn(0, 100)) }
    DisposableEffect(tone) { onDispose { tone.release() } }
    LaunchedEffect(Unit) {
        if (soundEnabled) tone.startTone(ToneGenerator.TONE_PROP_BEEP2, 350)
        repeat(6) { i ->
            delay(2200)
            phase = i + 1
            if (soundEnabled) tone.startTone(if (i % 2 == 0) ToneGenerator.TONE_PROP_ACK else ToneGenerator.TONE_PROP_BEEP2, 320)
        }
        delay(1800)
        onSkip()
    }
    Box(Modifier.fillMaxSize().background(Brush.radialGradient(listOf(Color(0xFF281019), Void), radius = 900f)), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val center = androidx.compose.ui.geometry.Offset(size.width / 2f, size.height / 2f - 30.dp.toPx())
            val base = size.minDimension * 0.31f
            drawCircle(Blood.copy(alpha = 0.10f), radius = base * ring, center = center, style = Stroke(width = 2.dp.toPx()))
            drawCircle(Gold.copy(alpha = 0.13f), radius = base * 1.2f, center = center, style = Stroke(width = 1.dp.toPx()))
        }
        Column(Modifier.fillMaxWidth().padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.scale(pulse)) { BrandMark(220.dp) }
            Spacer(Modifier.height(38.dp))
            Text("NOETRAX", color = Color.White, fontSize = 36.sp, fontWeight = FontWeight.Black, letterSpacing = 5.sp)
            Text("BEYOND INTELLIGENCE  •  BEYOND LIMITS", color = Gold, fontSize = 9.sp, letterSpacing = 1.sp)
            Spacer(Modifier.height(26.dp))
            Text(
                when (phase) {
                    0 -> "تهيئة النواة الرقمية"
                    1 -> "فحص الأنظمة المحلية"
                    2 -> "تحميل واجهة القيادة"
                    3 -> "مزامنة الوحدات المتاحة"
                    4 -> "التحقق من الصلاحيات"
                    else -> "النظام جاهز — بانتظار ربط الخدمات"
                },
                color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                repeat(6) { index -> Box(Modifier.size(if (phase >= index) 8.dp else 6.dp).clip(CircleShape).background(if (phase >= index) Blood else Line)) }
            }
            Spacer(Modifier.height(26.dp))
            Text("ما كان مستحيلاً… كان ينتظر مَن يجرؤ على صنعه.", color = Muted, fontSize = 11.sp, textAlign = TextAlign.Center)
        }
        TextButton(onClick = onSkip, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 20.dp)) { Text("تخطي المقدمة", color = Gold) }
    }
}

@Composable
private fun Dashboard(permissionVersion: Int, stopped: Boolean, onStop: () -> Unit, onOpen: (String) -> Unit) {
    val context = LocalContext.current
    val enabled = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")?.contains(context.packageName) == true
    val revision by LocalEventStore.revision.collectAsState()
    val eventCount = remember(revision) { LocalEventStore.read(context).length() }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("مركز القيادة", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                Text("لوحة التحكم المركزية", color = Muted, fontSize = 12.sp)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("LOCAL CORE", color = Gold, fontSize = 9.sp, letterSpacing = 1.5.sp)
                Text("الإصدار 0.2", color = Muted, fontSize = 10.sp)
            }
        }
        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth().border(1.dp, Gold.copy(alpha = 0.25f), RoundedCornerShape(24.dp))) {
            Box(Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(Color(0xFF21141B), Panel, Color(0xFF111923)))).padding(18.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(10.dp).background(if (stopped) Blood else Green, CircleShape))
                        Spacer(Modifier.width(8.dp))
                        Text(if (stopped) "النظام متوقف محلياً" else "النواة المحلية تعمل", color = if (stopped) Blood else Green, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Spacer(Modifier.weight(1f))
                        Text("NOETRAX CORE", color = Gold, fontSize = 9.sp, letterSpacing = 1.sp)
                    }
                    Text("كل شيء تحت السيطرة.", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    Text("إدارة المصادر والأحداث والصلاحيات من مكان واحد. لا يتم عرض أي تكامل خارجي على أنه متصل قبل التحقق منه.", color = Muted, fontSize = 12.sp, lineHeight = 19.sp)
                    Button(onClick = onStop, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = if (stopped) Green else Blood), shape = RoundedCornerShape(13.dp)) {
                        Icon(Icons.Default.PowerSettingsNew, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(if (stopped) "استئناف الحالة المحلية" else "إيقاف طارئ")
                    }
                }
            }
        }
        Text("مؤشرات النظام", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MetricCard("الإشعارات", eventCount.toString(), Icons.Default.Notifications, Modifier.weight(1f))
            MetricCard("الصلاحية", if (enabled) "مفعّلة" else "مطلوبة", Icons.Default.Security, Modifier.weight(1f), if (enabled) Green else Gold)
            MetricCard("التكاملات", "0 متصل", Icons.Default.Hub, Modifier.weight(1f), Blood)
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("وحدات التحكم", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Text("9 وحدات", color = Muted, fontSize = 10.sp)
        }
        modules.forEach { module ->
            Card(modifier = Modifier.fillMaxWidth().clickable {
                onOpen(when (module.title) { "التطبيقات المتصلة" -> "التطبيقات المتصلة"; "الرسائل والإشعارات" -> "الرسائل والإشعارات"; "الأمان والصلاحيات" -> "الأمان والصلاحيات"; "سجل النشاط" -> "سجل النشاط"; else -> module.title })
            }, colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(17.dp)) {
                Row(Modifier.fillMaxWidth().padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(Panel2), contentAlignment = Alignment.Center) { Icon(module.icon, contentDescription = null, tint = Gold, modifier = Modifier.size(22.dp)) }
                    Spacer(Modifier.width(13.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(module.title, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        Text(module.subtitle, color = Muted, fontSize = 10.sp)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(module.state, color = if (module.state == "محلي") Green else Gold, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        Icon(Icons.Default.ChevronLeft, contentDescription = null, tint = Muted)
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun MetricCard(label: String, value: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier = Modifier, tint: Color = Gold) {
    Card(modifier = modifier, colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(19.dp))
            Text(value, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Text(label, color = Muted, fontSize = 10.sp)
        }
    }
}

@Composable
private fun SectionHeader(title: String, onBack: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack) { Icon(Icons.Default.ArrowForward, contentDescription = "رجوع", tint = Gold) }
        Text(title, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun ModuleScreen(title: String, onBack: () -> Unit) {
    val detail = when (title) {
        "مساعد NOETRAX" -> "واجهة المساعد قيد التطوير. لا يوجد حالياً نموذج ذكاء اصطناعي أو خادم متصل، لذلك لن نعرض محادثة وهمية أو ردوداً مصطنعة."
        "صحتي" -> "لا يوجد اتصال بخادم الطريق إلى صحتي حالياً. الربط الحقيقي يحتاج واجهة API موثقة وموافقة مالك النظام ومفاتيح تحفظ على خادم آمن."
        "واتساب" -> "لا يوجد اتصال بواجهة WhatsApp Business Platform. قراءة إشعارات الهاتف لا تعادل تكاملاً رسمياً ولا تسمح بإرسال الرسائل أو الرد عليها."
        "شام كاش" -> "لا توجد واجهة تحقق رسمية موصولة. لا يمكن اعتماد دفعة أو تجديد اشتراك تلقائياً اعتماداً على صورة أو إشعار غير موثّق."
        "العمليات المعلقة" -> "طلبات محلية مشفّرة يمكنك إنشاؤها ومراجعتها والموافقة عليها أو رفضها. الموافقة تسجّل قراراً محلياً فقط ولا تنفّذ أي إجراء خارجي."
        else -> "هذه الوحدة تعرض حالتها الفعلية. لا يوجد اتصال خارجي مفعّل لها حالياً."
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp), verticalArrangement = Arrangement.spacedBy(15.dp)) {
        SectionHeader(title, onBack)
        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(22.dp)) {
            Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Icon(Icons.Default.Hub, contentDescription = null, tint = Gold, modifier = Modifier.size(32.dp))
                Text("حالة الاتصال: غير متصل", color = Gold, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Text(detail, color = Muted, fontSize = 13.sp, lineHeight = 22.sp)
                HorizontalDivider(color = Line)
                Text("لن يتم تفعيل زر إجراء لا يملك اتصالاً حقيقياً أو صلاحية موثقة.", color = Color.White, fontSize = 12.sp)
            }
        }
        OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text("العودة إلى مركز القيادة") }
    }
}

@Composable
private fun ConnectedAppsScreen(permissionVersion: Int, onBack: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("noetrax_preferences", Context.MODE_PRIVATE) }
    val allowed = remember { mutableStateListOf<String>().apply { addAll(prefs.getStringSet("allowed_notification_packages", emptySet())?.toList().orEmpty().sorted()) } }
    var packageInput by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }
    val enabled = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")?.contains(context.packageName) == true
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SectionHeader("التطبيقات المتصلة", onBack)
        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(20.dp)) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = if (enabled) Green else Gold)
                    Spacer(Modifier.width(8.dp))
                    Text(if (enabled) "وصول الإشعارات مفعّل" else "وصول الإشعارات غير مفعّل", color = if (enabled) Green else Gold, fontWeight = FontWeight.Bold)
                }
                Text("هذه ميزة قراءة محلية للإشعارات التي يسمح بها التطبيق المصدر. ليست ربطاً رسمياً مع واتساب أو أي خدمة أخرى.", color = Muted, fontSize = 12.sp, lineHeight = 19.sp)
                Button(onClick = { openNotificationSettings(context) }, modifier = Modifier.fillMaxWidth()) { Text("إعداد صلاحية قراءة الإشعارات") }
                if (!enabled) {
                    Text("إذا منع Android التفعيل، افتح معلومات تطبيق NOETRAX من إعدادات الهاتف، ثم قائمة ⋮ واختر السماح بالإعدادات المقيّدة (Allow restricted settings)، وبعدها ارجع وفعّل صلاحية الإشعارات.", color = Gold, fontSize = 11.sp, lineHeight = 18.sp)
                    OutlinedButton(onClick = { context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + context.packageName))) }, modifier = Modifier.fillMaxWidth()) { Text("فتح معلومات تطبيق NOETRAX") }
                }
            }
        }
        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(20.dp)) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text("مصادر الإشعارات المسموح بها", color = Color.White, fontWeight = FontWeight.Bold)
                Text("أدخل اسم الحزمة الحقيقي للتطبيق الذي تريد السماح له. لا تضف أسماء تجريبية.", color = Muted, fontSize = 11.sp)
                OutlinedTextField(value = packageInput, onValueChange = { packageInput = it.trim(); validationError = null }, modifier = Modifier.fillMaxWidth(), label = { Text("اسم الحزمة") }, placeholder = { Text("مثال: com.whatsapp") }, singleLine = true, keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.None))
                validationError?.let { Text(it, color = Blood, fontSize = 12.sp) }
                Button(onClick = {
                    val candidate = packageInput.trim()
                    val valid = Regex("^[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z][A-Za-z0-9_]*)+$").matches(candidate)
                    when {
                        !valid -> validationError = "اسم الحزمة غير صحيح."
                        candidate == context.packageName -> validationError = "لا يمكن إضافة NOETRAX كمصدر لنفسه."
                        allowed.contains(candidate) -> validationError = "هذا المصدر موجود مسبقاً."
                        else -> {
                            allowed.add(candidate)
                            prefs.edit().putStringSet("allowed_notification_packages", allowed.toSet()).apply()
                            packageInput = ""
                            validationError = null
                        }
                    }
                }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.Add, contentDescription = null); Spacer(Modifier.width(8.dp)); Text("إضافة مصدر") }
            }
        }
        Text("المصادر المسموح بها: " + allowed.size, color = Color.White, fontWeight = FontWeight.Bold)
        if (allowed.isEmpty()) Text("لا توجد مصادر مضافة. لن يحفظ NOETRAX إشعارات تطبيقات أخرى.", color = Muted, fontSize = 12.sp)
        allowed.toList().forEach { name ->
            Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(13.dp)) {
                Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Apps, contentDescription = null, tint = Blue)
                    Spacer(Modifier.width(10.dp))
                    Text(name, color = Color.White, modifier = Modifier.weight(1f), fontSize = 12.sp)
                    IconButton(onClick = { allowed.remove(name); prefs.edit().putStringSet("allowed_notification_packages", allowed.toSet()).apply() }) { Icon(Icons.Default.DeleteOutline, contentDescription = "إزالة", tint = Blood) }
                }
            }
        }
    }
}

@Composable
private fun PermissionScreen(permissionVersion: Int, onBack: () -> Unit) {
    val context = LocalContext.current
    val enabled = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")?.contains(context.packageName) == true
    Column(Modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SectionHeader("الأمان والصلاحيات", onBack)
        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(20.dp)) {
            Column(Modifier.fillMaxWidth().padding(17.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Icon(Icons.Default.Security, contentDescription = null, tint = Gold, modifier = Modifier.size(32.dp))
                Text(if (enabled) "صلاحية الإشعارات مفعّلة" else "صلاحية الإشعارات تحتاج تفعيل", color = if (enabled) Green else Gold, fontWeight = FontWeight.Bold)
                Text("NOETRAX لا يستطيع تجاوز حماية Android. إذا ظهرت رسالة منع الوصول على جهازك، اسمح بالإعدادات المقيّدة من معلومات التطبيق ثم فعّل خدمة قراءة الإشعارات يدوياً.", color = Muted, fontSize = 12.sp, lineHeight = 20.sp)
                Button(onClick = { openNotificationSettings(context) }, modifier = Modifier.fillMaxWidth()) { Text("فتح إعدادات الإشعارات") }
                OutlinedButton(onClick = { context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + context.packageName))) }, modifier = Modifier.fillMaxWidth()) { Text("معلومات التطبيق") }
            }
        }
        Text("التخزين المحلي مشفّر باستخدام Android Keystore. لا يوجد خادم خارجي متصل في هذا الإصدار.", color = Muted, fontSize = 12.sp, lineHeight = 19.sp)
    }
}

private fun openNotificationSettings(context: Context) {
    try {
        context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: Exception) {
        context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}

@Composable
private fun NotificationCenterScreen(permissionVersion: Int, onBack: () -> Unit) {
    val context = LocalContext.current
    val revision by LocalEventStore.revision.collectAsState()
    val enabled = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")?.contains(context.packageName) == true
    val events = remember(revision) { LocalEventStore.read(context) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeader("الرسائل والإشعارات", onBack)
        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp)) {
            Column(Modifier.fillMaxWidth().padding(15.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(if (enabled) "خدمة قراءة الإشعارات مفعّلة" else "خدمة قراءة الإشعارات غير مفعّلة", color = if (enabled) Green else Gold, fontWeight = FontWeight.Bold)
                Text("يظهر هنا فقط ما يصل فعلياً إلى خدمة Android من المصادر التي سمحت بها. قد لا يظهر محتوى الرسالة إذا أخفاه التطبيق المصدر.", color = Muted, fontSize = 11.sp, lineHeight = 18.sp)
                OutlinedButton(onClick = { openNotificationSettings(context) }, modifier = Modifier.fillMaxWidth()) { Text("إعداد الصلاحية") }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("الأحداث المحفوظة: " + events.length(), color = Color.White, fontWeight = FontWeight.Bold)
            TextButton(onClick = { LocalEventStore.clear(context) }) { Text("مسح السجل", color = Blood) }
        }
        if (events.length() == 0) Text("لا توجد أحداث بعد. فعّل الصلاحية وأضف مصدراً مسموحاً.", color = Muted, fontSize = 12.sp)
        for (index in events.length() - 1 downTo 0) {
            val event = events.optJSONObject(index) ?: continue
            Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(14.dp)) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(17.dp)) {
        Text("الإعدادات", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp)) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) { Text("صوت المقدمة", color = Color.White); Switch(checked = sound, onCheckedChange = onSound) }
                Text("مستوى صوت المؤثرات: " + volume.toInt() + "%", color = Muted, fontSize = 11.sp)
                Slider(value = volume, onValueChange = onVolume, valueRange = 0f..100f, enabled = sound)
                HorizontalDivider(color = Line)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) { Text("عرض المقدمة عند كل فتح", color = Color.White); Switch(checked = repeatIntro, onCheckedChange = onRepeat) }
                OutlinedButton(onClick = onIntro, modifier = Modifier.fillMaxWidth()) { Text("تشغيل المقدمة الآن") }
            }
        }
        Text("ملاحظة: الصوت الحالي نغمات إلكترونية مولّدة من الجهاز، وليس ملف المؤثرات السينمائية النهائي.", color = Muted, fontSize = 11.sp, lineHeight = 18.sp)
    }
}

