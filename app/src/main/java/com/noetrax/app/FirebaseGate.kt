package com.noetrax.app

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.auth.FirebaseAuth

private val AuthBackground = Color(0xFF050609)
private val AuthPanel = Color(0xFF10131B)
private val AuthGold = Color(0xFFE4BE70)
private val AuthRed = Color(0xFFE51B32)
private val AuthMuted = Color(0xFF9AA4B5)
private const val OWNER_UID = "ZZK2wGHUDmUXDcZlilVbEkeJj5v2"

@Composable
fun FirebaseGate(content: @Composable () -> Unit) {
    val auth = remember { FirebaseAuth.getInstance() }
    var user by remember { mutableStateOf(auth.currentUser?.takeIf { it.uid == OWNER_UID }) }
    DisposableEffect(auth) {
        val listener = FirebaseAuth.AuthStateListener { state ->
            val signedInUser = state.currentUser
            if (signedInUser != null && signedInUser.uid != OWNER_UID) {
                user = null
                auth.signOut()
            } else {
                user = signedInUser
            }
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }
    if (user != null) content() else FirebaseAccountScreen(auth)
}

@Composable
private fun FirebaseAccountScreen(auth: FirebaseAuth) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    Box(
        Modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(Color(0xFF170D13), AuthBackground, Color(0xFF080B12)))
        ),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth().padding(22.dp),
            color = AuthPanel,
            shape = RoundedCornerShape(24.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, AuthGold.copy(alpha = 0.28f))
        ) {
            Column(
                Modifier.fillMaxWidth().padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(13.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_noetrax_launcher),
                    contentDescription = "RANEEMATRONIX",
                    modifier = Modifier.size(92.dp)
                )
                Text("RANEEMATRONIX", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Black, letterSpacing = 3.sp)
                Text("BEYOND INTELLIGENCE  •  BEYOND LIMITS", color = AuthGold, fontSize = 8.sp, letterSpacing = 1.sp)
                Text("لوحة القيادة الشخصية — دخول المالك فقط", color = AuthMuted, fontSize = 12.sp)
                Text("تسجيل الدخول", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)

                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it.trim(); error = null; message = null },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("البريد الإلكتروني") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it; error = null; message = null },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("كلمة المرور") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
                )
                error?.let { Text(it, color = AuthRed, fontSize = 12.sp) }
                message?.let { Text(it, color = AuthGold, fontSize = 12.sp) }

                Button(
                    onClick = {
                        val cleanEmail = email.trim()
                        when {
                            !android.util.Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches() ->
                                error = "أدخل بريد المالك الإلكتروني الصحيح."
                            password.length < 6 ->
                                error = "تحقق من كلمة المرور."
                            else -> {
                                busy = true
                                error = null
                                message = null
                                auth.signInWithEmailAndPassword(cleanEmail, password)
                                    .addOnCompleteListener { result ->
                                        busy = false
                                        if (!result.isSuccessful) {
                                            error = "تعذّر تسجيل الدخول. تحقق من بيانات المالك وحاول مجدداً."
                                        } else if (auth.currentUser?.uid != OWNER_UID) {
                                            auth.signOut()
                                            error = "هذا الحساب غير مخوّل للدخول إلى RANEEMATRONIX."
                                        }
                                    }
                            }
                        }
                    },
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AuthRed),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    if (busy) CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp)
                    else Text("دخول إلى مركز القيادة", fontWeight = FontWeight.Bold)
                }

                TextButton(
                    onClick = {
                        val cleanEmail = email.trim()
                        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
                            error = "أدخل بريد المالك أولاً لإرسال رابط الاستعادة."
                            message = null
                        } else {
                            busy = true
                            error = null
                            message = null
                            auth.sendPasswordResetEmail(cleanEmail).addOnCompleteListener { result ->
                                busy = false
                                if (result.isSuccessful) {
                                    message = "إذا كان البريد مسجلاً، سيصلك رابط إعادة تعيين كلمة المرور."
                                } else {
                                    error = "تعذّر إرسال رابط الاستعادة. حاول مجدداً."
                                }
                            }
                        }
                    },
                    enabled = !busy
                ) {
                    Text("نسيت كلمة المرور؟", color = AuthGold)
                }
                Text(
                    "الوصول مخصص لحساب المالك. لا يوجد تسجيل عام أو إنشاء حساب من التطبيق.",
                    color = AuthMuted, fontSize = 10.sp
                )
            }
        }
    }
}
