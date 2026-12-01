package com.noetrax.app

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.provider.MediaStore
import android.provider.Settings
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.service.voice.VoiceInteractionSession
import android.graphics.Color
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import com.google.android.gms.tasks.Task
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import java.util.Locale

/**
 * Voice surface shown only after the owner explicitly invokes the Android assistant.
 * The microphone is never kept open in the background. Voice requests are sent to
 * the configured WORM GPT Worker. A tiny foreground-action allowlist requires a tap confirmation.
 */
class NoetraxVoiceInteractionSession(private val appContext: Context) :
    VoiceInteractionSession(appContext) {

    private val sessionScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var statusView: TextView? = null
    private var actionButton: Button? = null
    private var pendingAction: VoiceDeviceAction? = null
    private var speechRecognizer: SpeechRecognizer? = null
    private var textToSpeech: TextToSpeech? = null
    private var pendingStart = false
    private var conversationId: String? = null

    override fun onCreateContentView(): View {
        textToSpeech = TextToSpeech(appContext) { result ->
            if (result == TextToSpeech.SUCCESS) {
                textToSpeech?.setLanguage(Locale("ar"))
            }
        }

        val layout = LinearLayout(appContext).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(40, 56, 40, 56)
            setBackgroundColor(Color.rgb(12, 14, 22))
        }
        val title = TextView(appContext).apply {
            text = "رَنيماترونيكس"
            setTextColor(Color.WHITE)
            textSize = 25f
            gravity = Gravity.CENTER
        }
        val status = TextView(appContext).apply {
            text = "المساعد جاهز. ناديتني من Android؛ احكي وأنا برد عليك."
            setTextColor(Color.rgb(228, 190, 112))
            textSize = 16f
            gravity = Gravity.CENTER
            setPadding(0, 28, 0, 28)
        }
        statusView = status
        val confirmActionButton = Button(appContext).apply {
            visibility = View.GONE
            setOnClickListener { performPendingAction() }
        }
        actionButton = confirmActionButton
        val listenButton = Button(appContext).apply {
            text = "إعادة الاستماع"
            setOnClickListener { startListening() }
        }
        val note = TextView(appContext).apply {
            text = "أوامر فتح التطبيقات والإعدادات تحتاج ضغط تأكيد منك. لا أنفّذ حذفاً أو إرسالاً أو تغييرات حساسة تلقائياً."
            setTextColor(Color.LTGRAY)
            textSize = 12f
            gravity = Gravity.CENTER
            setPadding(0, 22, 0, 0)
        }
        layout.addView(title)
        layout.addView(status)
        layout.addView(confirmActionButton)
        layout.addView(listenButton)
        layout.addView(note)

        if (pendingStart) {
            layout.post { startListening() }
            pendingStart = false
        }
        return layout
    }

    override fun onShow(args: Bundle?, showFlags: Int) {
        super.onShow(args, showFlags)
        if (statusView == null) pendingStart = true else statusView?.post { startListening() }
    }

    override fun onHide() {
        speechRecognizer?.cancel()
        pendingAction = null
        actionButton?.visibility = View.GONE
        super.onHide()
    }

    private fun performPendingAction() {
        val action = pendingAction ?: return
        val status = statusView ?: return
        val intent = when (action.id) {
            "OPEN_SETTINGS" -> Intent(Settings.ACTION_SETTINGS)
            "OPEN_CAMERA" -> Intent(MediaStore.ACTION_IMAGE_CAPTURE)
            "OPEN_WHATSAPP" -> appLaunchIntent("com.whatsapp")
            "OPEN_WHATSAPP_BUSINESS" -> appLaunchIntent("com.whatsapp.w4b")
            "OPEN_SEHATI" -> appLaunchIntent("com.sehati.app")
            else -> null
        }
        pendingAction = null
        actionButton?.visibility = View.GONE
        if (intent == null) {
            status.text = "التطبيق المطلوب غير مثبت أو لا يوفر شاشة تشغيل."
            return
        }
        try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            appContext.startActivity(intent)
            status.text = "تم فتح ${action.label}."
        } catch (error: Exception) {
            status.text = "تعذّر ${action.label}: ${error.message ?: "رفض Android فتحه"}"
        }
    }

    private fun appLaunchIntent(packageName: String): Intent? =
        appContext.packageManager.getLaunchIntentForPackage(packageName)

    private fun startListening() {
        val status = statusView ?: return
        if (appContext.checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            status.text = "فعّل إذن الميكروفون من التطبيق أولاً، ثم استدعِ المساعد من جديد."
            return
        }
        if (!WormAiClient.isConfigured(appContext)) {
            status.text = "افتح التطبيق واضبط اتصال WORM GPT وكلمة مرور الخادم أولاً."
            return
        }
        if (!SpeechRecognizer.isRecognitionAvailable(appContext)) {
            status.text = "خدمة التعرف على الكلام غير متاحة على هذا الهاتف."
            return
        }

        try {
            if (speechRecognizer == null) {
                speechRecognizer = SpeechRecognizer.createSpeechRecognizer(appContext).apply {
                    setRecognitionListener(object : RecognitionListener {
                        override fun onReadyForSpeech(params: Bundle?) {
                            statusView?.text = "سامعتك… احكي الآن"
                        }

                        override fun onBeginningOfSpeech() {
                            statusView?.text = "عم اسمعك…"
                        }

                        override fun onRmsChanged(rmsdB: Float) = Unit
                        override fun onBufferReceived(buffer: ByteArray?) = Unit
                        override fun onEndOfSpeech() {
                            statusView?.text = "وصلني صوتك، عم جهّز الرد…"
                        }

                        override fun onError(error: Int) {
                            statusView?.text = when (error) {
                                SpeechRecognizer.ERROR_NO_MATCH,
                                SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "ما التقطت كلام واضح. اضغط إعادة الاستماع."
                                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "إذن الميكروفون غير ممنوح."
                                else -> "تعذّر التعرف على الكلام ($error). اضغط إعادة الاستماع."
                            }
                        }

                        override fun onResults(results: Bundle?) {
                            val spoken = results
                                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                                ?.firstOrNull()
                                ?.trim()
                                .orEmpty()
                            if (spoken.isBlank()) {
                                statusView?.text = "ما وصلني كلام واضح. جرّب مرة ثانية."
                                return
                            }
                            val deviceAction = VoiceDeviceAction.parse(spoken)
                            if (deviceAction != null) {
                                pendingAction = deviceAction
                                actionButton?.apply {
                                    text = "تأكيد ${deviceAction.label}"
                                    visibility = View.VISIBLE
                                }
                                statusView?.text = "طلبتَ: ${deviceAction.label}\\nلن يحدث شيء قبل ضغط زر التأكيد."
                                return
                            }
                            pendingAction = null
                            actionButton?.visibility = View.GONE
                            statusView?.text = "أنت: $spoken\\nعم اسأل ورم جيبتي…"
                            sessionScope.launch {
                                val database = NoetraxDatabase()
                                var historyReady = true
                                var chatId = conversationId
                                try {
                                    if (chatId == null) {
                                        chatId = database.createConversation("محادثة صوتية").awaitVoice().id
                                        conversationId = chatId
                                    }
                                    database.addMessage(chatId!!, "user", spoken).awaitVoice()
                                } catch (_: Exception) {
                                    historyReady = false
                                }

                                try {
                                    val reply = WormAiClient.ask(appContext, spoken).answer
                                    if (historyReady && chatId != null) {
                                        try {
                                            database.addMessage(chatId!!, "assistant", reply).awaitVoice()
                                        } catch (_: Exception) {
                                            historyReady = false
                                        }
                                    }
                                    val display = if (historyReady) reply else "$reply\n\nملاحظة: تعذّر حفظ هذه المحادثة في سجل Firestore."
                                    statusView?.text = display
                                    textToSpeech?.speak(reply, TextToSpeech.QUEUE_FLUSH, null, "raneem-reply")
                                } catch (error: Exception) {
                                    val message = error.message ?: "تعذّر الاتصال بورم جيبتي."
                                    statusView?.text = message
                                    textToSpeech?.speak(message, TextToSpeech.QUEUE_FLUSH, null, "raneem-error")
                                }
                            }
                        }

                        override fun onPartialResults(partialResults: Bundle?) = Unit
                        override fun onEvent(eventType: Int, params: Bundle?) = Unit
                    })
                }
            }

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale("ar").toLanguageTag())
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "ar")
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            }
            status.text = "عم افتح الميكروفون…"
            speechRecognizer?.startListening(intent)
        } catch (error: Exception) {
            status.text = error.message ?: "تعذّر تشغيل الميكروفون."
        }
    }

    override fun onDestroy() {
        speechRecognizer?.destroy()
        speechRecognizer = null
        textToSpeech?.stop()
        textToSpeech?.shutdown()
        textToSpeech = null
        sessionScope.cancel()
        super.onDestroy()
    }
}

private suspend fun <T> Task<T>.awaitVoice(): T = suspendCancellableCoroutine { continuation ->
    addOnCompleteListener { task ->
        if (task.isSuccessful) {
            @Suppress("UNCHECKED_CAST")
            continuation.resume(task.result as T)
        } else {
            continuation.resumeWithException(task.exception ?: IllegalStateException("تعذّر حفظ سجل الصوت"))
        }
    }
}
