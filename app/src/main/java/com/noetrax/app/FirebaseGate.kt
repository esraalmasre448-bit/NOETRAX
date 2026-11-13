package com.noetrax.app

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material3.MaterialTheme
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
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore

private val AuthBackground = Color(0xFF050609)
private val AuthPanel = Color(0xFF10131B)
private val AuthGold = Color(0xFFE4BE70)
private val AuthRed = Color(0xFFE51B32)
private val AuthMuted = Color(0xFF9AA4B5)

@Composable
fun FirebaseGate(content: @Composable () -> Unit) {
    val auth = remember { FirebaseAuth.getInstance() }
    var user by remember { mutableStateOf(auth.currentUser) }
    DisposableEffect(auth) {
        val listener = FirebaseAuth.AuthStateListener { user = it.currentUser }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }
    if (user != null) {
        content()
    } else {
        FirebaseAccountScreen(auth)
    }
}

@Composable
private fun FirebaseAccountScreen(auth: FirebaseAuth) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var displayName by remember { mutableStateOf("") }
    var registerMode by remember { mutableStateOf(false) }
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
                    contentDescription = "NOETRAX",
                    modifier = Modifier.size(92.dp)
                )
                Text("NOETRAX", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Black, letterSpacing = 3.sp)
                Text("BEYOND INTELLIGENCE  •  BEYOND LIMITS", color = AuthGold, fontSize = 8.sp, letterSpacing = 1.sp)
                Text("حسابك للوصول إلى مركز القيادة", color = AuthMuted, fontSize = 12.sp)
                Text(
                    if (registerMode) "إنشاء حساب جديد" else "تسجيل الدخول",
                    color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold
                )
                if (registerMode) {
                    OutlinedTextField(
                        value = displayName,
                        onValueChange = { displayName = it.take(60); error = null },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("الاسم") },
                        singleLine = true
                    )
                }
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
                                error = "أدخل بريداً إلكترونياً صحيحاً."
                            password.length < 6 ->
                                error = "كلمة المرور يجب أن تكون 6 أحرف على الأقل."
                            registerMode && displayName.isBlank() ->
                                error = "اكتب اسمك أولاً."
                            else -> {
                                busy = true
                                error = null
                                message = null
                                val task = if (registerMode) {
                                    auth.createUserWithEmailAndPassword(cleanEmail, password)
                                } else {
                                    auth.signInWithEmailAndPassword(cleanEmail, password)
                                }
                                task.addOnCompleteListener { result ->
                                    busy = false
                                    if (result.isSuccessful) {
                                        val current = auth.currentUser
                                        if (registerMode && current != null) {
                                            val profile = hashMapOf(
                                                "uid" to current.uid,
                                                "email" to (current.email ?: cleanEmail),
                                                "displayName" to displayName.trim(),
                                                "photoUrl" to "",
                                                "createdAt" to FieldValue.serverTimestamp(),
                                                "updatedAt" to FieldValue.serverTimestamp()
                                            )
                                            FirebaseFirestore.getInstance()
                                                .collection("users").document(current.uid)
                                                .set(profile)
                                                .addOnFailureListener { exception ->
                                                    message = "تم إنشاء الحساب، لكن تعذّر حفظ الملف الشخصي: " +
                                                        (exception.localizedMessage ?: "خطأ غير معروف")
                                                }
                                        }
                                    } else {
                                        error = when (result.exception) {
                                            is com.google.firebase.auth.FirebaseAuthInvalidUserException,
                                            is com.google.firebase.auth.FirebaseAuthInvalidCredentialsException ->
                                                "البريد أو كلمة المرور غير صحيحة."
                                            is com.google.firebase.auth.FirebaseAuthUserCollisionException ->
                                                "هذا البريد مسجّل مسبقاً. جرّب تسجيل الدخول."
                                            else -> result.exception?.localizedMessage ?: "تعذّر إكمال العملية."
                                        }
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
                    else Text(if (registerMode) "إنشاء الحساب" else "دخول", fontWeight = FontWeight.Bold)
                }
                if (!registerMode) {
                    TextButton(
                        onClick = {
                            val cleanEmail = email.trim()
                            if (!android.util.Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
                                error = "أدخل بريدك الإلكتروني أولاً لإرسال رابط الاستعادة."
                                message = null
                            } else {
                                busy = true
                                error = null
                                message = null
                                auth.sendPasswordResetEmail(cleanEmail)
                                    .addOnCompleteListener { result ->
                                        busy = false
                                        if (result.isSuccessful) {
                                            message = "إذا كان البريد مسجلاً، سيصلك رابط إعادة تعيين كلمة المرور."
                                        } else {
                                            error = "تعذّر إرسال رابط الاستعادة. تحقق من الاتصال وحاول مجدداً."
                                        }
                                    }
                            }
                        },
                        enabled = !busy
                    ) {
                        Text("نسيت كلمة المرور؟ إرسال رابط الاستعادة", color = AuthGold)
                    }
                }
                TextButton(
                    onClick = {
                        registerMode = !registerMode
                        error = null
                        message = null
                    },
                    enabled = !busy
                ) {
                    Text(
                        if (registerMode) "لديك حساب؟ سجّل الدخول" else "ليس لديك حساب؟ أنشئ حساباً",
                        color = AuthGold
                    )
                }
                Text(
                    "تُستخدم بيانات الدخول عبر Firebase Authentication.",
                    color = AuthMuted, fontSize = 10.sp
                )
            }
        }
    }
}
