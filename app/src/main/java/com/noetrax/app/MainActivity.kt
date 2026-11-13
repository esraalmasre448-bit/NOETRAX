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
        Canvas(Modifier.matchParentSize()) {
            drawLine(Blood, androidx.compose.ui.geometry.Offset(size.width * 0.08f, size.height * 0.73f), androidx.compose.ui.geometry.Offset(size.width * 0.94f, size.height * 0.25f), (markSize.value * 0.026f).dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
            drawCircle(Gold, (markSize.value * 0.025f).dp.toPx(), androidx.compose.ui.geometry.Offset(size.width * 0.91f, size.height * 0.27f))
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
private fun HologramBrain(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "brain_hologram")
    val pulse by transition.animateFloat(0.92f, 1.06f, infiniteRepeatable(tween(1250, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "brain_pulse")
    val spin by transition.animateFloat(0f, 360f, infiniteRepeatable(tween(9000), RepeatMode.Restart), label = "brain_orbit")
    Canvas(modifier) {
        val cx = size.width / 2f
        val cy = size.height * 0.46f
        val unit = size.minDimension * 0.31f * pulse
        val glow = Blood.copy(alpha = 0.16f)
        drawCircle(glow, unit * 1.48f, androidx.compose.ui.geometry.Offset(cx, cy))
        drawCircle(Color(0xFF5BCBFF).copy(alpha = 0.12f), unit * 1.18f, androidx.compose.ui.geometry.Offset(cx, cy))
        // Two illuminated hemispheres form a stylized neural core.
        drawCircle(Color(0xFF55C9FF).copy(alpha = 0.24f), unit * 0.78f, androidx.compose.ui.geometry.Offset(cx - unit * 0.40f, cy), style = Stroke(width = 3.dp.toPx()))
        drawCircle(Color(0xFFFF3150).copy(alpha = 0.24f), unit * 0.78f, androidx.compose.ui.geometry.Offset(cx + unit * 0.40f, cy), style = Stroke(width = 3.dp.toPx()))
        drawCircle(Color(0xFF8EDCFF).copy(alpha = 0.85f), unit * 0.58f, androidx.compose.ui.geometry.Offset(cx - unit * 0.40f, cy), style = Stroke(width = 1.4.dp.toPx()))
        drawCircle(Color(0xFFFF6375).copy(alpha = 0.85f), unit * 0.58f, androidx.compose.ui.geometry.Offset(cx + unit * 0.40f, cy), style = Stroke(width = 1.4.dp.toPx()))
        val nodes = listOf(
            -0.78f to -0.28f, -0.52f to -0.66f, -0.18f to -0.82f, 0.18f to -0.82f,
            0.52f to -0.66f, 0.78f to -0.28f, -0.72f to 0.30f, -0.42f to 0.62f,
            -0.12f to 0.78f, 0.22f to 0.76f, 0.54f to 0.56f, 0.74f to 0.25f
        )
        nodes.forEachIndexed { index, node ->
            val p = androidx.compose.ui.geometry.Offset(cx + node.first * unit, cy + node.second * unit)
            val next = nodes[(index + 1) % nodes.size]
            val q = androidx.compose.ui.geometry.Offset(cx + next.first * unit, cy + next.second * unit)
            val tint = if (node.first < 0f) Color(0xFF65D7FF) else Color(0xFFFF5368)
            drawLine(tint.copy(alpha = 0.62f), p, q, strokeWidth = 1.3.dp.toPx())
            drawCircle(tint, 3.2.dp.toPx(), p)
        }
        drawLine(Gold.copy(alpha = 0.55f), androidx.compose.ui.geometry.Offset(cx, cy - unit * 1.05f), androidx.compose.ui.geometry.Offset(cx, cy + unit * 1.06f), 1.dp.toPx())
        val orbitRadius = unit * 1.32f
        val angle = Math.toRadians(spin.toDouble())
        val orbitPoint = androidx.compose.ui.geometry.Offset(cx + kotlin.math.cos(angle).toFloat() * orbitRadius, cy + kotlin.math.sin(angle).toFloat() * orbitRadius * 0.42f)
        drawCircle(Gold, 4.dp.toPx(), orbitPoint)
        drawCircle(Blood.copy(alpha = 0.55f), unit * 1.28f, androidx.compose.ui.geometry.Offset(cx, cy), style = Stroke(width = 1.dp.toPx()))
        drawLine(Gold.copy(alpha = 0.8f), androidx.compose.ui.geometry.Offset(cx - unit * 0.82f, cy + unit * 1.22f), androidx.compose.ui.geometry.Offset(cx + unit * 0.82f, cy + unit * 1.22f), 2.dp.toPx())
    }
}

@Composable
private fun Awakening(soundEnabled: Boolean, soundVolume: Int, onSkip: () -> Unit) {
    var phase by remember { mutableIntStateOf(0) }
    val transition = rememberInfiniteTransition(label = "awakening")
    val pulse by transition.animateFloat(initialValue = 0.94f, targetValue = 1.04f, animationSpec = infiniteRepeatable(tween(1500, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "pulse")
    val tone = remember(soundVolume) { ToneGenerator(AudioManager.STREAM_MUSIC, soundVolume.coerceIn(0, 100)) }
    DisposableEffect(tone) { onDispose { tone.release() } }
    LaunchedEffect(Unit) {
        if (soundEnabled) tone.startTone(ToneGenerator.TONE_PROP_BEEP2, 350)
        repeat(6) { i ->
            delay(1800)
            phase = i + 1
            if (soundEnabled) tone.startTone(if (i % 2 == 0) ToneGenerator.TONE_PROP_ACK else ToneGenerator.TONE_PROP_BEEP2, 320)
        }
        delay(1400)
        onSkip()
    }
    Box(Modifier.fillMaxSize().background(Brush.radialGradient(listOf(Color(0xFF32101A), Void, Color(0xFF050609)), radius = 1000f)), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val center = androidx.compose.ui.geometry.Offset(size.width / 2f, size.height * 0.43f)
            val radius = size.minDimension * 0.34f
            drawCircle(Blood.copy(alpha = 0.13f), radius, center, style = Stroke(width = 2.dp.toPx()))
            drawCircle(Gold.copy(alpha = 0.11f), radius * 1.18f, center, style = Stroke(width = 1.dp.toPx()))
            drawLine(Blood.copy(alpha = 0.25f), androidx.compose.ui.geometry.Offset(0f, center.y + radius * 1.35f), androidx.compose.ui.geometry.Offset(size.width, center.y + radius * 1.35f), 1.dp.toPx())
        }
        Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(270.dp).scale(pulse)) { HologramBrain(Modifier.fillMaxSize()) }
            Spacer(Modifier.height(4.dp))
            BrandMark(78.dp)
            Spacer(Modifier.height(18.dp))
            Text("NOETRAX", color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.Black, letterSpacing = 5.sp)
            Text("BEYOND INTELLIGENCE  •  BEYOND LIMITS", color = Gold, fontSize = 9.sp, letterSpacing = 1.sp)
            Spacer(Modifier.height(24.dp))
            Text(
                when (phase) {
                    0 -> "إيقاظ النواة الذكية"
                    1 -> "فحص الأنظمة المحلية"
                    2 -> "تهيئة مركز القيادة"
                    3 -> "مزامنة الوحدات المتاحة"
                    4 -> "التحقق من الصلاحيات"
                    else -> "النظام جاهز — بانتظار ربط الخدمات"
                },
                color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(13.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                repeat(6) { index -> Box(Modifier.size(if (phase >= index) 8.dp else 6.dp).clip(CircleShape).background(if (phase >= index) Blood else Line)) }
            }
            Spacer(Modifier.height(20.dp))
            Text("ذكاء يتجاوز الحدود", color = Muted, fontSize = 11.sp, textAlign = TextAlign.Center)
        }
        TextButton(onClick = onSkip, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 16.dp)) { Text("تخطي المقدمة", color = Gold) }
    }
}

@Composable
private fun Dashboard(permissionVersion: Int, stopped: Boolean, onStop: () -> Unit, onOpen: (String) -> Unit) {
    val context = LocalContext.current
    val enabled = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")?.contains(context.packageName) == true
    val revision by LocalEventStore.revision.collectAsState()
    val eventCount = remember(revision) { LocalEventStore.read(context).length() }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(15.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("مركز القيادة", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Black)
                Text("منظومة NOETRAX الذكية", color = Muted, fontSize = 11.sp)
            }
            Surface(color = Color(0xFF211820), shape = RoundedCornerShape(30.dp), border = androidx.compose.foundation.BorderStroke(1.dp, Gold.copy(alpha = 0.45f))) {
                Row(Modifier.padding(horizontal = 11.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(7.dp).background(if (stopped) Blood else Green, CircleShape))
                    Spacer(Modifier.width(6.dp))
                    Text(if (stopped) "متوقف" else "نشط محلياً", color = if (stopped) Blood else Green, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(25.dp), modifier = Modifier.fillMaxWidth().border(1.dp, Blood.copy(alpha = 0.55f), RoundedCornerShape(25.dp))) {
            Box(Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(Color(0xFF2B1019), Color(0xFF11131B), Color(0xFF1B1720)))).padding(15.dp)) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    HologramBrain(Modifier.fillMaxWidth().height(145.dp))
                    Text("NOETRAX CORE", color = Gold, fontSize = 10.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
                    Text("كل شيء تحت السيطرة.", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Black)
                    Text("مركز موحّد لمراقبة الوحدات والإشعارات والعمليات المحلية.", color = Muted, fontSize = 11.sp, textAlign = TextAlign.Center, lineHeight = 18.sp)
                    Button(onClick = onStop, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = if (stopped) Green else Blood), shape = RoundedCornerShape(13.dp)) {
                        Icon(Icons.Default.PowerSettingsNew, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(if (stopped) "استئناف النظام المحلي" else "إيقاف طارئ")
                    }
                }
            }
        }
        Text("مؤشرات النظام", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MetricCard("الإشعارات", eventCount.toString(), Icons.Default.Notifications, Modifier.weight(1f))
            MetricCard("الصلاحية", if (enabled) "مفعّلة" else "مطلوبة", Icons.Default.Security, Modifier.weight(1f), if (enabled) Green else Gold)
            MetricCard("التكاملات", "0 متصل", Icons.Default.Hub, Modifier.weight(1f), Blood)
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("وحدات NOETRAX", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Black, modifier = Modifier.weight(1f))
            Text("9 وحدات", color = Gold, fontSize = 10.sp)
        }
        modules.chunked(2).forEach { pair ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                pair.forEach { module ->
                    Card(
                        modifier = Modifier.weight(1f).height(148.dp).clickable {
                            onOpen(when (module.title) {
                                "التطبيقات المتصلة" -> "التطبيقات المتصلة"
                                "الرسائل والإشعارات" -> "الرسائل والإشعارات"
                                "الأمان والصلاحيات" -> "الأمان والصلاحيات"
                                "سجل النشاط" -> "سجل النشاط"
                                else -> module.title
                            })
                        }.border(1.dp, Gold.copy(alpha = 0.22f), RoundedCornerShape(19.dp)),
                        colors = CardDefaults.cardColors(containerColor = Panel),
                        shape = RoundedCornerShape(19.dp)
                    ) {
                        Column(Modifier.fillMaxSize().padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                            Box(Modifier.size(52.dp).clip(CircleShape).background(Brush.radialGradient(listOf(Color(0xFF3B1721), Color(0xFF11131A)))).border(1.dp, Blood.copy(alpha = 0.7f), CircleShape), contentAlignment = Alignment.Center) {
                                Icon(module.icon, contentDescription = null, tint = Gold, modifier = Modifier.size(25.dp))
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(module.title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp, textAlign = TextAlign.Center, maxLines = 1)
                            Spacer(Modifier.height(3.dp))
                            Text(module.subtitle, color = Muted, fontSize = 9.sp, textAlign = TextAlign.Center, maxLines = 2, lineHeight = 13.sp)
                            Spacer(Modifier.height(5.dp))
                            Text(module.state, color = if (module.state == "محلي") Green else Gold, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        Spacer(Modifier.height(18.dp))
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

