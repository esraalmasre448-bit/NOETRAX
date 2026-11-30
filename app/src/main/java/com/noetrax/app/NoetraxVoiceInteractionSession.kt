package com.noetrax.app

import android.content.Context
import android.graphics.Color
import android.service.voice.VoiceInteractionSession
import android.view.Gravity
import android.view.View
import android.widget.TextView

/**
 * Minimal assistant surface. Voice capture is not started in the background;
 * it will be added behind an explicit user invocation and microphone grant.
 */
class NoetraxVoiceInteractionSession(private val appContext: Context) :
    VoiceInteractionSession(appContext) {

    override fun onCreateContentView(): View {
        return TextView(appContext).apply {
            text = "رَنيماترونيكس\nالمساعد جاهز — افتح التطبيق للتحدث"
            setTextColor(Color.WHITE)
            textSize = 20f
            gravity = Gravity.CENTER
            setPadding(32, 48, 32, 48)
            setBackgroundColor(Color.rgb(12, 14, 22))
        }
    }
}
