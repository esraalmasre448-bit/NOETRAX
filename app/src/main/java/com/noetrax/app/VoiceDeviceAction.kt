package com.noetrax.app

/**
 * Small allowlist of low-risk, foreground Android actions.
 * Parsing never launches anything; the voice session must obtain a tap confirmation.
 */
internal data class VoiceDeviceAction(val id: String, val label: String) {
    companion object {
        fun parse(spoken: String): VoiceDeviceAction? {
            val command = spoken.trim()
                .lowercase()
                .replace('أ', 'ا')
                .replace('إ', 'ا')
                .replace('آ', 'ا')
                .replace('ى', 'ي')
                .replace(Regex("[\\u064B-\\u065F\\u0670]"), "")
                .replace(Regex("[،,.!؟?]+"), " ")
                .replace(Regex("\\s+"), " ")
            val targets = mapOf(
                "افتح الاعدادات" to VoiceDeviceAction("OPEN_SETTINGS", "فتح إعدادات الهاتف"),
                "افتح اعدادات الهاتف" to VoiceDeviceAction("OPEN_SETTINGS", "فتح إعدادات الهاتف"),
                "افتح واتساب" to VoiceDeviceAction("OPEN_WHATSAPP", "فتح واتساب"),
                "افتح واتساب بزنس" to VoiceDeviceAction("OPEN_WHATSAPP_BUSINESS", "فتح واتساب للأعمال"),
                "افتح صحتي" to VoiceDeviceAction("OPEN_SEHATI", "فتح تطبيق الطريق الصحي"),
                "افتح الطريق الصحي" to VoiceDeviceAction("OPEN_SEHATI", "فتح تطبيق الطريق الصحي"),
                "افتح الكاميرا" to VoiceDeviceAction("OPEN_CAMERA", "فتح الكاميرا")
            )
            return targets[command]
        }
    }
}
