package com.noetrax.app

import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

private val Void = Color(0xFF08090D)
private val Panel = Color(0xFF141720)
private val Blood = Color(0xFFE5172B)
private val Gold = Color(0xFFD8B66A)
private val Ice = Color(0xFF68B8FF)
private val Mint = Color(0xFF5DD6A2)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(8, 9, 13)
        window.navigationBarColor = android.graphics.Color.rgb(8, 9, 13)
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = Void) {
                    NoetraxRoot()
                }
            }
        }
    }
}

@Composable
private fun NoetraxRoot() {
    var showIntro by remember { mutableStateOf(true) }
    var selectedTab by remember { mutableStateOf("الرئيسية") }

    LaunchedEffect(Unit) {
        delay(4200)
        showIntro = false
    }

    Box(Modifier.fillMaxSize()) {
        Dashboard(selectedTab = selectedTab, onSelect = { selectedTab = it })
        AnimatedVisibility(
            visible = showIntro,
            enter = fadeIn(tween(350)),
            exit = fadeOut(tween(700))
        ) {
            AwakeningScreen(onSkip = { showIntro = false })
        }
    }
}

@Composable
private fun AwakeningScreen(onSkip: () -> Unit) {
    val transition = rememberInfiniteTransition(label = "awakening")
    val pulse by transition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(950, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF090A10), Color(0xFF180B12), Void)))
            .clickable { onSkip() },
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.size(270.dp)) {
            val center = this.center
            for (i in 0..4) {
                drawCircle(
                    color = Blood.copy(alpha = 0.13f - i * 0.018f),
                    radius = size.minDimension * (0.27f + i * 0.085f),
                    center = center,
                    style = Stroke(width = 1.2.dp.toPx())
                )
            }
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Blood.copy(alpha = 0.30f), Color.Transparent),
                    center = center,
                    radius = size.minDimension * 0.43f
                ),
                radius = size.minDimension * 0.43f,
                center = center
            )
            val points = listOf(
                0.5f to 0.12f, 0.25f to 0.32f, 0.75f to 0.32f,
                0.18f to 0.60f, 0.82f to 0.60f, 0.5f to 0.86f
            )
            points.forEachIndexed { index, point ->
                val p = androidx.compose.ui.geometry.Offset(size.width * point.first, size.height * point.second)
                drawCircle(Blood.copy(alpha = 0.75f), radius = 4.dp.toPx(), center = p)
                if (index > 0) {
                    val previous = points[index - 1]
                    drawLine(
                        Blood.copy(alpha = 0.36f),
                        androidx.compose.ui.geometry.Offset(size.width * previous.first, size.height * previous.second),
                        p,
                        strokeWidth = 1.5.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("N", color = Gold, fontSize = 68.sp, fontWeight = FontWeight.Black, modifier = Modifier.scale(pulse))
            Spacer(Modifier.height(12.dp))
            Text("NOETRAX", color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 5.sp)
            Spacer(Modifier.height(12.dp))
            Text(
                "BEYOND INTELLIGENCE · BEYOND LIMITS",
                color = Gold,
                fontSize = 10.sp,
                letterSpacing = 1.5.sp,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(26.dp))
            Text("ما كان مستحيلاً… كان ينتظر مَن يجرؤ على صنعه.", color = Color.LightGray, fontSize = 13.sp, textAlign = TextAlign.Center)
            Spacer(Modifier.height(42.dp))
            Text("اضغط للمتابعة", color = Color.Gray, fontSize = 12.sp)
        }
        Text(
            "تخطي",
            color = Color.White.copy(alpha = 0.72f),
            modifier = Modifier.align(Alignment.BottomEnd).padding(24.dp).clickable { onSkip() }
        )
    }
}

@Composable
private fun Dashboard(selectedTab: String, onSelect: (String) -> Unit) {
    Column(
        Modifier.fillMaxSize().background(Void).padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Column {
                Text("NOETRAX", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
                Text("العقل الرقمي الخارق", color = Gold, fontSize = 12.sp)
            }
            Box(Modifier.size(42.dp).border(1.dp, Gold.copy(alpha = 0.55f), CircleShape), contentAlignment = Alignment.Center) {
                Icon(Icons.Default.Security, contentDescription = "الأمان", tint = Gold)
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = Panel),
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(9.dp).background(Mint, CircleShape))
                    Text(" النظام جاهز محلياً", color = Mint, fontSize = 12.sp)
                }
                Text("مرحباً بك في NOETRAX", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                Text("لوحة التحكم المركزية — المرحلة التأسيسية", color = Color.LightGray, fontSize = 12.sp)
            }
        }

        Text("مركز التحكم", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        val items = listOf(
            Triple("التطبيقات المتصلة", "إدارة الربط والصلاحيات", Icons.Default.Apps),
            Triple("العمليات والسجل", "متابعة الأحداث والطلبات", Icons.Default.History),
            Triple("الأمان والحماية", "إعدادات الخصوصية والحماية", Icons.Default.Security),
            Triple("الإعدادات", "الصوت والمظهر والتفضيلات", Icons.Default.Settings)
        )
        items.forEach { item ->
            Card(
                colors = CardDefaults.cardColors(containerColor = Panel),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().clickable { onSelect(item.first) }
            ) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(item.third, contentDescription = null, tint = if (selectedTab == item.first) Gold else Ice, modifier = Modifier.size(27.dp))
                    Column(Modifier.weight(1f).padding(start = 14.dp)) {
                        Text(item.first, color = Color.White, fontWeight = FontWeight.SemiBold)
                        Text(item.second, color = Color.Gray, fontSize = 11.sp)
                    }
                    Text("‹", color = Gold, fontSize = 24.sp)
                }
            }
        }

        Spacer(Modifier.weight(1f))
        Text(
            if (selectedTab == "الرئيسية") "BEYOND INTELLIGENCE · BEYOND LIMITS" else selectedTab,
            color = Gold.copy(alpha = 0.75f),
            fontSize = 10.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
