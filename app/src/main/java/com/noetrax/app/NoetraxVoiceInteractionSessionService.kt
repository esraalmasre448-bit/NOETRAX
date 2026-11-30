package com.noetrax.app

import android.service.voice.VoiceInteractionSession
import android.service.voice.VoiceInteractionSessionService

class NoetraxVoiceInteractionSessionService : VoiceInteractionSessionService() {
    override fun onNewSession(args: android.os.Bundle?): VoiceInteractionSession {
        return NoetraxVoiceInteractionSession(this)
    }
}
