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
import androidx.compose.foundation.Image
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.layout.ContentScale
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
private val Blue = Color(0xFFB56CFF)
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
    Module("ورم جيبتي", "المحادثة وتحليل الملفات وتنسيق العقول", Icons.Default.AutoAwesome, "يتطلب إعداد الخادم"),
    Module("مساعد رَنيماترونيكس", "مساعد Android صوتي وردود WORM GPT عند الاستدعاء", Icons.Default.RecordVoiceOver, "صوتي"),
    Module("DEV STUDIO", "بيئة تطوير وبناء التطبيقات", Icons.Default.Code, "قيد البناء"),
    Module("CYBER LAB", "تحليل APK ساكن ومراجعة مؤشرات الأمان", Icons.Default.Shield, "فحص APK محلي"),
    Module("APP LAB", "استيراد وتصدير مشاريع المصدر", Icons.Default.Apps, "أرشفة ZIP"),
    Module("DATABASE AI", "مراقبة مساحات العمل والمهام والمشاريع والملفات", Icons.Default.Storage, "مراقبة حية"),
    Module("DATA LAB", "تحليل ملفات CSV وإحصاءات محلية", Icons.Default.Analytics, "تحليل محلي"),
    Module("RANEEMATRONIX AGENTS", "تنسيق الوكلاء واختيار التخصصات", Icons.Default.Hub, "تنسيق مباشر"),
    Module("العمليات المعلقة", "مراجعة المهام وقرارات الموافقة وسجل التنفيذ", Icons.Default.PendingActions, "مراجعة المالك"),
    Module("الخزنة المشفرة", "حفظ الأسرار محلياً بتشفير Android Keystore", Icons.Default.Lock, "تشفير محلي"),
    Module("مساحة البيانات", "حفظ ومراجعة مشاريع ومهام Firestore", Icons.Default.Storage, "اتصال مباشر"),
    Module("التطبيقات المتصلة", "إدارة مصادر الإشعارات المصرّح بها", Icons.Default.Apps, "محلي"),
    Module("الرسائل والإشعارات", "مركز الأحداث المحلية", Icons.Default.Markunread, "محلي"),
    Module("الأمان وسجل النشاط", "الصلاحيات والأحداث المحفوظة", Icons.Default.Security, "محلي")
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
                    "مساحة البيانات" -> DatabaseWorkspaceScreen { page = "الرئيسية" }
                    "الخزنة المشفرة" -> EncryptedVaultScreen { page = "الرئيسية" }
                    "DEV STUDIO" -> DevStudioScreen { page = "الرئيسية" }
                    "CYBER LAB" -> CyberLabScreen { page = "الرئيسية" }
                    "DATA LAB" -> DataLabScreen { page = "الرئيسية" }
                    "APP LAB" -> AppLabScreen { page = "الرئيسية" }
                    "DATABASE AI" -> DatabaseDashboardScreen { page = "الرئيسية" }
                    "RANEEMATRONIX AGENTS" -> AgentOrchestrationScreen { page = "الرئيسية" }
                    else -> ModuleScreen(page) { page = "الرئيسية" }
                }
            }
        }
    }
}

@Composable
private fun BrandMark(markSize: androidx.compose.ui.unit.Dp) {
    Image(
        painter = painterResource(id = R.drawable.raneematronix_external_logo),
        contentDescription = "RANEEMATRONIX",
        modifier = Modifier.size(markSize),
        contentScale = ContentScale.Fit
    )
}

@Composable
private fun TopBar(onHome: () -> Unit, onSettings: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        BrandMark(54.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text("RANEEMATRONIX", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Black, letterSpacing = 3.sp)
            Text("رَنيماترونيكس  •  BEYOND INTELLIGENCE", color = Blue, fontSize = 8.sp, letterSpacing = 1.1.sp)
        }
        IconButton(onClick = onHome) { Icon(Icons.Default.Home, contentDescription = "الرئيسية", tint = Gold) }
        IconButton(onClick = onSettings) { Icon(Icons.Default.Tune, contentDescription = "الإعدادات", tint = Muted) }
    }
}

@Composable
private fun HologramBrain(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "cinematic_neural_core")
    val pulse by transition.animateFloat(0.94f, 1.055f, infiniteRepeatable(tween(950, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "core_pulse")
    val travel by transition.animateFloat(0f, 1f, infiniteRepeatable(tween(2600, easing = androidx.compose.animation.core.LinearEasing), RepeatMode.Restart), label = "electron_travel")
    val orbit by transition.animateFloat(0f, 360f, infiniteRepeatable(tween(14000, easing = androidx.compose.animation.core.LinearEasing), RepeatMode.Restart), label = "ring_rotation")
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.43f
        val u = size.minDimension * 0.235f * pulse
        val red = Color(0xFFFF263F)
        val hot = Color(0xFFFF7180)
        val blue = Color(0xFFB56CFF)
        val gold = Color(0xFFFFD58A)
        val center = androidx.compose.ui.geometry.Offset(cx, cy)

        // Suspended reactor halo and rotating golden rings.
        drawCircle(Color(0xFF07111D), u * 2.05f, center)
        drawCircle(red.copy(alpha = 0.12f), u * 2.1f, center)
        drawArc(gold.copy(alpha = 0.86f), orbit, 225f, false,
            androidx.compose.ui.geometry.Offset(cx - u * 2.15f, cy - u * 1.7f),
            size = androidx.compose.ui.geometry.Size(u * 4.3f, u * 3.4f), style = Stroke(width = 2.dp.toPx()))
        drawArc(blue.copy(alpha = 0.6f), -orbit * 0.7f, 115f, false,
            androidx.compose.ui.geometry.Offset(cx - u * 1.82f, cy - u * 1.45f),
            size = androidx.compose.ui.geometry.Size(u * 3.64f, u * 2.9f), style = Stroke(width = 1.5.dp.toPx()))

        // Neural brain silhouette, built from glowing lobes and folded neural traces.
        drawCircle(Color(0xFF151A2A), u * 1.12f, center)
        drawCircle(red.copy(alpha = 0.24f), u * 1.1f, center, style = Stroke(width = 5.dp.toPx()))
        drawCircle(blue.copy(alpha = 0.30f), u * 0.94f, center, style = Stroke(width = 2.dp.toPx()))
        val folds = listOf(
            -0.82f to -0.25f, -0.67f to -0.63f, -0.34f to -0.86f, -0.05f to -0.62f,
            0.25f to -0.88f, 0.62f to -0.62f, 0.86f to -0.22f, 0.65f to 0.12f,
            0.82f to 0.43f, 0.43f to 0.68f, 0.12f to 0.88f, -0.22f to 0.76f,
            -0.57f to 0.61f, -0.84f to 0.25f
        )
        folds.forEachIndexed { i, p ->
            val q = folds[(i + 1) % folds.size]
            val a = androidx.compose.ui.geometry.Offset(cx + p.first * u, cy + p.second * u)
            val b = androidx.compose.ui.geometry.Offset(cx + q.first * u, cy + q.second * u)
            drawLine(if (i % 2 == 0) hot.copy(alpha = 0.82f) else blue.copy(alpha = 0.72f), a, b, 2.1.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
            drawCircle(if (i % 2 == 0) red else blue, 2.8.dp.toPx(), a)
        }
        drawLine(gold.copy(alpha = 0.8f), androidx.compose.ui.geometry.Offset(cx, cy - u), androidx.compose.ui.geometry.Offset(cx, cy + u), 1.2.dp.toPx())

        // Branching nerves / electrical tendrils streaming outward from the neural core.
        val branches = listOf(
            Triple(-0.72f, -0.45f, -1.72f), Triple(-0.9f, -0.05f, -1.95f),
            Triple(-0.72f, 0.42f, -1.7f), Triple(-0.38f, 0.82f, -1.1f),
            Triple(0.7f, -0.42f, 1.72f), Triple(0.9f, -0.02f, 1.95f),
            Triple(0.72f, 0.44f, 1.7f), Triple(0.38f, 0.82f, 1.1f)
        )
        branches.forEachIndexed { index, branch ->
            val sx = cx + branch.first * u
            val sy = cy + branch.second * u
            val ex = cx + branch.third * u
            val ey = cy + (branch.second * 1.8f + if (index % 2 == 0) -0.18f else 0.18f) * u
            val midX = (sx + ex) * 0.5f
            val midY = (sy + ey) * 0.5f + (if (index % 2 == 0) -1f else 1f) * u * 0.22f
            val tint = if (index % 2 == 0) red else blue
            val path = androidx.compose.ui.graphics.Path().apply {
                moveTo(sx, sy)
                cubicTo(sx + (ex - sx) * 0.25f, sy - u * 0.35f, midX, midY, ex, ey)
            }
            drawPath(path, tint.copy(alpha = 0.22f), style = Stroke(width = 8.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round))
            drawPath(path, tint.copy(alpha = 0.95f), style = Stroke(width = 1.8.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round))
            // Fine branching axons.
            for (twig in 0..2) {
                val tx = sx + (ex - sx) * (0.42f + twig * 0.16f)
                val ty = sy + (ey - sy) * (0.42f + twig * 0.16f)
                val direction = if ((index + twig) % 2 == 0) -1f else 1f
                drawLine(tint.copy(alpha = 0.8f),
                    androidx.compose.ui.geometry.Offset(tx, ty),
                    androidx.compose.ui.geometry.Offset(tx + direction * u * 0.28f, ty - u * (0.24f + twig * 0.08f)),
                    1.2.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
            }
            val t = (travel + index * 0.137f) % 1f
            val exx = sx + (ex - sx) * t
            val eyy = sy + (ey - sy) * t - kotlin.math.sin(t * Math.PI).toFloat() * u * 0.17f
            drawCircle(tint.copy(alpha = 0.35f), 9.dp.toPx(), androidx.compose.ui.geometry.Offset(exx, eyy))
            drawCircle(Color.White, 2.8.dp.toPx(), androidx.compose.ui.geometry.Offset(exx, eyy))
        }

        // Electrical sparks around the core.
        for (i in 0 until 18) {
            val angle = (i * 20.0 + orbit * (if (i % 2 == 0) 1 else -1) * 0.13) * Math.PI / 180.0
            val radius = u * (1.35f + (i % 3) * 0.2f)
            val x = cx + kotlin.math.cos(angle).toFloat() * radius
            val y = cy + kotlin.math.sin(angle).toFloat() * radius * 0.66f
            val flicker = if ((i % 4) / 4f < travel) 1f else 0.45f
            drawCircle(if (i % 2 == 0) red.copy(alpha = flicker) else gold.copy(alpha = flicker), (1.8f + (i % 3)) .dp.toPx(), androidx.compose.ui.geometry.Offset(x, y))
        }

        // Energy beam and reactor platform below the brain.
        val platformY = h * 0.91f
        drawLine(red.copy(alpha = 0.18f), androidx.compose.ui.geometry.Offset(cx, cy + u * 1.5f), androidx.compose.ui.geometry.Offset(cx, platformY), 13.dp.toPx())
        drawLine(red.copy(alpha = 0.92f), androidx.compose.ui.geometry.Offset(cx, cy + u * 1.4f), androidx.compose.ui.geometry.Offset(cx, platformY), 2.dp.toPx())
        drawArc(red.copy(alpha = 0.9f), 0f, 360f, false,
            androidx.compose.ui.geometry.Offset(cx - u * 1.8f, platformY - u * 0.24f),
            size = androidx.compose.ui.geometry.Size(u * 3.6f, u * 0.48f), style = Stroke(width = 4.dp.toPx()))
        drawArc(gold.copy(alpha = 0.65f), orbit, 240f, false,
            androidx.compose.ui.geometry.Offset(cx - u * 1.55f, platformY - u * 0.16f),
            size = androidx.compose.ui.geometry.Size(u * 3.1f, u * 0.32f), style = Stroke(width = 1.5.dp.toPx()))
        drawCircle(Color.White.copy(alpha = 0.9f), 4.dp.toPx(), androidx.compose.ui.geometry.Offset(cx, platformY))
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
            BrandMark(132.dp)
            Spacer(Modifier.height(18.dp))
            Text("RANEEMATRONIX", color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.Black, letterSpacing = 5.sp)
            Text("BEYOND INTELLIGENCE  •  BEYOND LIMITS", color = Gold, fontSize = 9.sp, letterSpacing = 1.sp)
            Spacer(Modifier.height(24.dp))
            Text(
                when (phase) {
                    0 -> "استدعاء رَنيماترونيكس…"
                    1 -> "إيقاظ النواة العصبية"
                    2 -> "فتح بوابة مركز القيادة"
                    3 -> "فحص الوحدات والأنظمة المحلية"
                    4 -> "تأمين الجلسة والتحقق من الصلاحيات"
                    5 -> "تهيئة مساحة العمل الخاصة بك"
                    else -> "تم الإقلاع — بانتظار أوامرك"
                },
                color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(13.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                repeat(6) { index -> Box(Modifier.size(if (phase >= index) 8.dp else 6.dp).clip(CircleShape).background(if (phase >= index) Blood else Line)) }
            }
            Spacer(Modifier.height(20.dp))
            Text("أنا رنيماترونيكس. فكرتك تبدأ هنا… والتنفيذ لا يُعلن قبل التحقق.", color = Muted, fontSize = 11.sp, textAlign = TextAlign.Center, lineHeight = 18.sp)
        }
        TextButton(onClick = onSkip, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 16.dp)) { Text("تخطي المقدمة", color = Gold) }
    }
}

@Composable
private fun Dashboard(permissionVersion: Int, stopped: Boolean, onStop: () -> Unit, onOpen: (String) -> Unit) {
    val context = LocalContext.current
    var moduleQuery by remember { mutableStateOf("") }
    val enabled = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")?.contains(context.packageName) == true
    val revision by LocalEventStore.revision.collectAsState()
    val eventCount = remember(revision) { LocalEventStore.read(context).length() }
    val prefs = remember { context.getSharedPreferences("noetrax_preferences", Context.MODE_PRIVATE) }
    val now = remember { System.currentTimeMillis() }
    val previousVisit = remember { prefs.getLong("last_dashboard_visit", 0L) }
    val welcomeName = remember { prefs.getString("owner_display_name", "صهيب") ?: "صهيب" }
    val hour = remember { java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY) }
    val dayPart = when (hour) {
        in 5..11 -> "صباح الخير"
        in 12..16 -> "يسعد مساك"
        in 17..21 -> "مساء النور"
        else -> "يا هلا بالسهران"
    }
    val welcomeLine = when {
        previousVisit == 0L -> "أول دخول إلك… خلّينا نبدأها بخطوة كبيرة."
        now - previousVisit < 6 * 60 * 60 * 1000L -> "رجعت بسرعة… أنا جاهزة نكمّل من وين وقفنا."
        now - previousVisit >= 24 * 60 * 60 * 1000L -> "اشتقت لعودتك. مساحة أفكارك ومشاريعك جاهزة."
        else -> "حلو رجوعك. خلّينا نحوّل فكرة اليوم لإنجاز."
    }
    SideEffect { prefs.edit().putLong("last_dashboard_visit", now).apply() }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(15.dp)) {
        Card(
            colors = CardDefaults.cardColors(containerColor = Panel),
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier.fillMaxWidth().border(1.dp, Blue.copy(alpha = 0.45f), RoundedCornerShape(22.dp))
        ) {
            Row(
                Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(Color(0xFF281323), Color(0xFF11131B), Color(0xFF1C1630)))).padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text("$dayPart، $welcomeName 👋", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Black)
                    Text(welcomeLine, color = Muted, fontSize = 11.sp, lineHeight = 17.sp)
                    Text("رَنيماترونيكس معك.", color = Gold, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    OutlinedButton(
                        onClick = { requestAssistantRole(context) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.RecordVoiceOver, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("تعيين رَنيم كمساعد الهاتف")
                    }
                    Text(
                        "اختيار المساعد يتم من Android. الاستيقاظ بكلمة «يا رنيم» يعتمد على دعم الجهاز والنظام، وليس مضموناً بمجرد التعيين.",
                        color = Muted, fontSize = 10.sp, lineHeight = 16.sp
                    )
                }
                Box(Modifier.size(54.dp).clip(CircleShape).background(Brush.radialGradient(listOf(Color(0xFF512052), Color(0xFF21101F)))).border(1.dp, Blue.copy(alpha = 0.8f), CircleShape), contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = "ترحيب", tint = Gold, modifier = Modifier.size(27.dp))
                }
            }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("مركز القيادة", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Black)
                Text("منظومة RANEEMATRONIX الذكية", color = Muted, fontSize = 11.sp)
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
                    Text("RANEEMATRONIX CORE", color = Gold, fontSize = 10.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
                    Text("العقل الذي يحوّل الفكرة إلى خطة.", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center)
                    Text("واجهة قيادة واحدة للوصول إلى المساعد والوحدات والأدوات المتاحة فعلياً على جهازك.", color = Muted, fontSize = 11.sp, textAlign = TextAlign.Center, lineHeight = 18.sp)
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
        Card(colors = CardDefaults.cardColors(containerColor = Panel2), shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth().border(1.dp, Blue.copy(alpha = 0.3f), RoundedCornerShape(20.dp))) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("ابدأ من هنا", color = Gold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text("اختر مسارك، وسأوضح لك ما هو متاح وما يحتاج إلى استكمال.", color = Muted, fontSize = 11.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { onOpen("ورم جيبتي") }, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = Blood), shape = RoundedCornerShape(12.dp)) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null); Spacer(Modifier.width(5.dp)); Text("WORM GPT", fontSize = 11.sp)
                    }
                    OutlinedButton(onClick = { onOpen("DEV STUDIO") }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp)) {
                        Icon(Icons.Default.Code, contentDescription = null); Spacer(Modifier.width(5.dp)); Text("DEV STUDIO", fontSize = 11.sp)
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("وحدات RANEEMATRONIX", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Black, modifier = Modifier.weight(1f))
            Text("${modules.size} وحدات", color = Gold, fontSize = 10.sp)
        }
        OutlinedTextField(value = moduleQuery, onValueChange = { moduleQuery = it }, modifier = Modifier.fillMaxWidth(), singleLine = true,
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = Gold) },
            placeholder = { Text("ابحث عن وحدة أو مختبر…", color = Muted) }, shape = RoundedCornerShape(15.dp),
            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Blood, unfocusedBorderColor = Line, focusedTextColor = Color.White, unfocusedTextColor = Color.White, cursorColor = Gold))
        val displayedModules = modules.map { module ->
            when (module.title) {
                "ورم جيبتي" -> module.copy(state = if (WormAiClient.isConfigured(context)) "إعداد محفوظ" else "يحتاج إعداد")
                "مساعد رَنيماترونيكس" -> module.copy(
                    state = if (context.checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) == android.content.pm.PackageManager.PERMISSION_GRANTED) "الميكروفون مفعّل" else "يحتاج إذن الميكروفون"
                )
                else -> module
            }
        }
        val visibleModules = displayedModules.filter { it.title.contains(moduleQuery.trim(), ignoreCase = true) || it.subtitle.contains(moduleQuery.trim(), ignoreCase = true) }
        if (visibleModules.isEmpty()) Text("ما لقيت وحدة بهذا الاسم. جرّب كلمة ثانية.", color = Muted, fontSize = 12.sp, modifier = Modifier.padding(12.dp))
        visibleModules.chunked(2).forEach { pair ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                pair.forEach { module ->
                    Card(
                        modifier = Modifier.weight(1f).height(148.dp).clickable {
                            onOpen(when (module.title) {
                                "التطبيقات المتصلة" -> "التطبيقات المتصلة"
                                "الرسائل والإشعارات" -> "الرسائل والإشعارات"
                                "الأمان وسجل النشاط" -> "الأمان والصلاحيات"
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
    if (title == "ورم جيبتي") WormChatScreen(onBack) else IntegrationModuleScreen(title, onBack)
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
                    Text("إذا منع Android التفعيل، افتح معلومات تطبيق RANEEMATRONIX من إعدادات الهاتف، ثم قائمة ⋮ واختر السماح بالإعدادات المقيّدة (Allow restricted settings)، وبعدها ارجع وفعّل صلاحية الإشعارات.", color = Gold, fontSize = 11.sp, lineHeight = 18.sp)
                    OutlinedButton(onClick = { context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + context.packageName))) }, modifier = Modifier.fillMaxWidth()) { Text("فتح معلومات تطبيق RANEEMATRONIX") }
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
                        candidate == context.packageName -> validationError = "لا يمكن إضافة RANEEMATRONIX كمصدر لنفسه."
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
        if (allowed.isEmpty()) Text("لا توجد مصادر مضافة. لن يحفظ RANEEMATRONIX إشعارات تطبيقات أخرى.", color = Muted, fontSize = 12.sp)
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
    val permissions = remember {
        buildList {
            add(android.Manifest.permission.CAMERA)
            add(android.Manifest.permission.RECORD_AUDIO)
            if (android.os.Build.VERSION.SDK_INT >= 33) {
                add(android.Manifest.permission.READ_MEDIA_IMAGES)
                add(android.Manifest.permission.READ_MEDIA_VIDEO)
                add(android.Manifest.permission.READ_MEDIA_AUDIO)
                if (android.os.Build.VERSION.SDK_INT >= 34) add("android.permission.READ_MEDIA_VISUAL_USER_SELECTED")
                add(android.Manifest.permission.POST_NOTIFICATIONS)
            } else add(android.Manifest.permission.READ_EXTERNAL_STORAGE)
        }.toTypedArray()
    }
    var permissionRefresh by remember(permissionVersion) { mutableIntStateOf(0) }
    val launcher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions()
    ) { permissionRefresh++ }
    val grantedCount = permissions.count { context.checkSelfPermission(it) == android.content.pm.PackageManager.PERMISSION_GRANTED }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SectionHeader("الأمان والصلاحيات", onBack)
        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(20.dp)) {
            Column(Modifier.fillMaxWidth().padding(17.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Icon(Icons.Default.Security, contentDescription = null, tint = Gold, modifier = Modifier.size(32.dp))
                Text("صلاحيات الصور والصوت والكاميرا", color = Color.White, fontWeight = FontWeight.Bold)
                Text("الحالة: $grantedCount من ${permissions.size} أذونات نظام ممنوحة", color = if (grantedCount == permissions.size) Green else Gold, fontSize = 12.sp)
                PermissionStatusRow("الكاميرا", android.Manifest.permission.CAMERA, permissionRefresh)
                PermissionStatusRow("الميكروفون وتسجيل الصوت", android.Manifest.permission.RECORD_AUDIO, permissionRefresh)
                if (android.os.Build.VERSION.SDK_INT >= 33) {
                    PermissionStatusRow("الصور", android.Manifest.permission.READ_MEDIA_IMAGES, permissionRefresh)
                    PermissionStatusRow("الفيديو", android.Manifest.permission.READ_MEDIA_VIDEO, permissionRefresh)
                    PermissionStatusRow("ملفات الصوت", android.Manifest.permission.READ_MEDIA_AUDIO, permissionRefresh)
                    if (android.os.Build.VERSION.SDK_INT >= 34) PermissionStatusRow("الصور المحددة فقط", "android.permission.READ_MEDIA_VISUAL_USER_SELECTED", permissionRefresh)
                    PermissionStatusRow("الإشعارات", android.Manifest.permission.POST_NOTIFICATIONS, permissionRefresh)
                } else PermissionStatusRow("الصور والوسائط", android.Manifest.permission.READ_EXTERNAL_STORAGE, permissionRefresh)
                Text("لن نصل إلى الصور أو نسجل الصوت من تلقاء أنفسنا. Android يعرض طلب الإذن، ويمكنك الرفض أو سحب الإذن لاحقاً من إعدادات الهاتف. اختيار الملفات عبر منتقي Android لا يحتاج إذن مكتبة عام.", color = Muted, fontSize = 11.sp, lineHeight = 18.sp)
                Button(onClick = { launcher.launch(permissions) }, modifier = Modifier.fillMaxWidth()) { Text("طلب أذونات الصور والصوت والكاميرا") }
                OutlinedButton(onClick = { context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + context.packageName))) }, modifier = Modifier.fillMaxWidth()) { Text("إدارة الأذونات من إعدادات الهاتف") }
            }
        }
        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(20.dp)) {
            Column(Modifier.fillMaxWidth().padding(17.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(if (enabled) "صلاحية الإشعارات الخاصة مفعّلة" else "خدمة قراءة الإشعارات تحتاج تفعيل يدوي", color = if (enabled) Green else Gold, fontWeight = FontWeight.Bold)
                Text("هذه صلاحية خاصة لا يمكن طلبها بنافذة عادية. افتح إعدادات Android وفعّل خدمة رَنيماترونيكس بنفسك.", color = Muted, fontSize = 12.sp, lineHeight = 19.sp)
                OutlinedButton(onClick = { openNotificationSettings(context) }, modifier = Modifier.fillMaxWidth()) { Text("فتح إعدادات الإشعارات") }
            }
        }
        Text("إعدادات اتصال WORM GPT وكلمة مرور الخادم تُحفظ محلياً بشكل مشفّر عبر Android Keystore. لا يُفتح الميكروفون إلا بعد منح الإذن واستدعاء المساعد.", color = Muted, fontSize = 12.sp, lineHeight = 19.sp)
    }
}

@Composable
private fun PermissionStatusRow(label: String, permission: String, refresh: Int) {
    val context = LocalContext.current
    val granted = remember(refresh) { context.checkSelfPermission(permission) == android.content.pm.PackageManager.PERMISSION_GRANTED }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = Color.White, fontSize = 12.sp)
        Text(if (granted) "مسموح" else "غير ممنوح", color = if (granted) Green else Gold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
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



private fun requestAssistantRole(context: Context) {
    try {
        if (android.os.Build.VERSION.SDK_INT >= 29) {
            val roleManager = context.getSystemService(Context.ROLE_SERVICE) as android.app.role.RoleManager
            if (roleManager.isRoleAvailable(android.app.role.RoleManager.ROLE_ASSISTANT)) {
                context.startActivity(roleManager.createRequestRoleIntent(android.app.role.RoleManager.ROLE_ASSISTANT))
            } else {
                context.startActivity(Intent(Settings.ACTION_VOICE_INPUT_SETTINGS))
            }
        } else {
            context.startActivity(Intent(Settings.ACTION_VOICE_INPUT_SETTINGS))
        }
    } catch (_: Exception) {
        try {
            context.startActivity(Intent(Settings.ACTION_SETTINGS))
        } catch (_: Exception) { }
    }
}
