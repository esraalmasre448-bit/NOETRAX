package com.noetrax.app

import android.service.voice.VoiceInteractionService

/**
 * System entry point for RANEEMATRONIX when the owner selects it as the
 * Android assistant. Android and device firmware control actual hotword
 * availability; this service does not secretly keep the microphone open.
 */
class NoetraxVoiceInteractionService : VoiceInteractionService()
